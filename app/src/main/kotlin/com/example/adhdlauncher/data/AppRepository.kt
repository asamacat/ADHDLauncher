package com.example.adhdlauncher.data

import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.adhdlauncher.ui.util.toThemedAndroidBitmapOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

class AppRepository(
    private val context: Context?,
    private val usagePrefs: SharedPreferences,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context) : this(
        context,
        context.getSharedPreferences("adhd_app_usage", Context.MODE_PRIVATE)
    )

    @Volatile
    var transitionWindowMinutes: Int = 30

    private val packageManager: PackageManager? = context?.packageManager
    private var cachedApps: List<AppInfo>? = null
    private var cachedIconStyle: IconStyle? = null

    private val usageComparator = compareByDescending<AppInfo> { it.launchCount }
        .thenByDescending { it.lastLaunchTime }
        .thenByDescending { it.systemUsageScore }
        .thenBy { it.label.lowercase() }

    private fun nowCalendar(): Calendar = Calendar.getInstance().apply {
        timeInMillis = nowProvider()
    }

    /**
     * 現在時刻のコンテキストバケットキー（時間帯 0..5 × 平日/休日）
     * ADHDユーザーの生活リズム（朝・昼・夕方・夜 × 平日・週末）に合わせて文脈スコアを記録・抽出する
     */
    private fun getContextBucketKey(hourBucket: Int, isWeekend: Boolean): String {
        val dayType = if (isWeekend) "wknd" else "wkdy"
        return "ctx_${dayType}_h${(hourBucket + 6) % 6}"
    }

    private fun getMonthBucketKey(monthZeroBased: Int): String {
        val m = ((monthZeroBased % 12) + 12) % 12 + 1
        return "ctx_m%02d".format(Locale.US, m)
    }

    private fun getCurrentContextBucketKey(): String {
        val cal = nowCalendar()
        val hourBucket = cal.get(Calendar.HOUR_OF_DAY) / 4 // 0..5 (4時間単位)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekend = (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY)
        return getContextBucketKey(hourBucket, isWeekend)
    }

    fun getContextBucketSignature(): String {
        val cal = nowCalendar()
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        val periodTag = when {
            dom <= 5 -> "bom"
            dom >= 25 -> "eom"
            else -> "mid"
        }
        return "${getCurrentContextBucketKey()}_m${cal.get(Calendar.MONTH)}_$periodTag"
    }

    /**
     * 時間帯の境界（例: 7:55 と 8:05）でスコアが急激に途切れないよう、
     * 現在バケット(×3) ＋ 前後バケット(×1) の平滑化コンテキストスコアを算出する
     */
    private fun computeSmoothedContextScore(packageName: String): Int {
        val cal = nowCalendar()
        val hourBucket = cal.get(Calendar.HOUR_OF_DAY) / 4
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekend = (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY)

        val currentKey = getContextBucketKey(hourBucket, isWeekend)
        val prevKey = getContextBucketKey(hourBucket - 1, isWeekend)
        val nextKey = getContextBucketKey(hourBucket + 1, isWeekend)

        val cur = usagePrefs.getInt("${currentKey}_$packageName", 0)
        val prev = usagePrefs.getInt("${prevKey}_$packageName", 0)
        val next = usagePrefs.getInt("${nextKey}_$packageName", 0)
        return cur * 3 + prev + next
    }

    /**
     * 月別（当月×2＋前後月×1）および月初（1〜5日）・月末（25日以降）のカレンダー文脈スコアを算出する
     */
    fun computeCalendarScore(packageName: String): Int {
        val cal = nowCalendar()
        val month0 = cal.get(Calendar.MONTH)
        val curM = usagePrefs.getInt("${getMonthBucketKey(month0)}_$packageName", 0)
        val prevM = usagePrefs.getInt("${getMonthBucketKey(month0 - 1)}_$packageName", 0)
        val nextM = usagePrefs.getInt("${getMonthBucketKey(month0 + 1)}_$packageName", 0)
        val monthSmoothed = curM * 2 + prevM + nextM

        val dom = cal.get(Calendar.DAY_OF_MONTH)
        val bomBonus = if (dom <= 5) usagePrefs.getInt("ctx_bom_$packageName", 0) * 3 else 0
        val eomBonus = if (dom >= 25) usagePrefs.getInt("ctx_eom_$packageName", 0) * 3 else 0
        return monthSmoothed + bomBonus + eomBonus
    }

    private fun querySystemUsageScores(): Map<String, Long> {
        return try {
            val usm = context?.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()
            val now = nowProvider()
            val aggregated = usm.queryAndAggregateUsageStats(
                now - 30L * 24 * 60 * 60 * 1000L,
                now
            ) ?: return emptyMap()
            val dayMs = 24L * 60 * 60 * 1000L
            aggregated.mapValues { (_, stats) ->
                val daysSinceUse = ((now - stats.lastTimeUsed).coerceAtLeast(0L) / dayMs).toInt()
                val recencyWeight = when {
                    daysSinceUse <= 1 -> 4L
                    daysSinceUse <= 7 -> 2L
                    else -> 1L
                }
                val minutes = stats.totalTimeInForeground / 60_000L
                minutes * recencyWeight + recencyWeight
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun iconCacheFile(ctx: Context, style: IconStyle, pkg: String, activityName: String, sourceDir: String?): File {
        val dir = File(ctx.cacheDir, "icon_cache/${style.name}")
        if (!dir.exists()) dir.mkdirs()
        val lastMod = if (!sourceDir.isNullOrBlank()) {
            runCatching { File(sourceDir).lastModified() }.getOrDefault(0L)
        } else 0L
        val safePkg = pkg.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val actHash = activityName.hashCode().toUInt().toString(16)
        return File(dir, "${safePkg}_${actHash}_${lastMod}.png")
    }

    private fun readCachedIcon(file: File): ImageBitmap? {
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCachedIcon(file: File, bitmap: Bitmap) {
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
            // キャッシュ書き込み失敗時はメモリ上のアイコンのみ利用して続行
        }
    }

    private fun cleanupStaleIconCache(ctx: Context, style: IconStyle, activeFileNames: Set<String>) {
        runCatching {
            val dir = File(ctx.cacheDir, "icon_cache/${style.name}")
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.endsWith(".png") && file.name !in activeFileNames) {
                    file.delete()
                }
            }
        }
    }

    private fun mergeIconsIntoCache(targetStyle: IconStyle, iconMap: Map<String, ImageBitmap>): List<AppInfo>? {
        if (cachedIconStyle != targetStyle) return null
        val current = cachedApps ?: return emptyList()
        val updated = current.map { app ->
            val key = "${app.packageName}:${app.activityName}"
            val bmp = iconMap[key]
            if (bmp != null) app.copy(iconBitmap = bmp) else app
        }
        if (cachedIconStyle != targetStyle) return null
        cachedApps = updated
        return updated
    }

    /**
     * 2段階＋並列ロード＋ディスクキャッシュによる高速アプリ一覧取得：
     * Phase 1: メタ情報＋キャッシュ済みアイコンを即座に返却してUI待機時間を最小化
     * Phase 2: 未キャッシュのアイコンをよく使う上位アプリから4並列で生成＆cacheDirへ保存し段階反映
     */
    suspend fun loadInstalledApps(
        forceRefresh: Boolean = false,
        iconStyle: IconStyle = IconStyle.MONOCHROME,
        onUpdate: (List<AppInfo>) -> Unit
    ): List<AppInfo> = withContext(Dispatchers.IO) {
        if (!forceRefresh && cachedApps != null && cachedIconStyle == iconStyle) {
            val hit = cachedApps!!
            withContext(Dispatchers.Main) { onUpdate(hit) }
            return@withContext hit
        }

        val ctx = context ?: return@withContext emptyList()
        val pm = packageManager ?: return@withContext emptyList()

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        AppCategoryClassifier.ensureLoaded(ctx)

        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val myPackageName = ctx.packageName
        val systemUsageMap = querySystemUsageScores()

        data class RawEntry(
            val resolveInfo: ResolveInfo,
            val cacheFile: File,
            val appInfo: AppInfo
        )

        val rawEntries = resolveInfos
            .filter { it.activityInfo.packageName != myPackageName }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val pkg = activityInfo.packageName
                val label = resolveInfo.loadLabel(pm).toString()
                val cacheFile = iconCacheFile(ctx, iconStyle, pkg, activityInfo.name, activityInfo.applicationInfo?.sourceDir)
                val cachedIcon = readCachedIcon(cacheFile)

                val customCatName = usagePrefs.getString("cat_$pkg", null)
                val category = if (customCatName != null) {
                    runCatching { AppCategory.valueOf(customCatName) }.getOrNull()
                        ?: AppCategoryClassifier.classify(pkg, label, activityInfo.applicationInfo)
                } else {
                    AppCategoryClassifier.classify(pkg, label, activityInfo.applicationInfo)
                }

                val isHidden = usagePrefs.getBoolean("hidden_$pkg", false)
                val count = usagePrefs.getInt("count_$pkg", usagePrefs.getInt(pkg, 0))
                val lastTime = usagePrefs.getLong("time_$pkg", 0L)
                val ctxScore = computeSmoothedContextScore(pkg)
                val sysScore = systemUsageMap[pkg] ?: 0L

                val appInfo = AppInfo(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = label,
                    iconBitmap = cachedIcon,
                    category = category,
                    launchCount = count,
                    lastLaunchTime = lastTime,
                    systemUsageScore = sysScore,
                    contextScore = ctxScore,
                    isHidden = isHidden
                )
                RawEntry(resolveInfo, cacheFile, appInfo)
            }
            .sortedWith(compareBy<RawEntry, AppInfo>(usageComparator) { it.appInfo })

        val initialApps = rawEntries.map { it.appInfo }
        cachedApps = initialApps
        cachedIconStyle = iconStyle
        withContext(Dispatchers.Main) { onUpdate(initialApps) }

        val activeCacheFileNames = rawEntries.map { it.cacheFile.name }.toSet()

        // Phase 2: 未キャッシュのアイコンのみ優先順（上位から）で4並列デコード＆ディスクキャッシュ化
        val missing = rawEntries.filter { it.appInfo.iconBitmap == null }
        if (missing.isEmpty()) {
            cleanupStaleIconCache(ctx, iconStyle, activeCacheFileNames)
            return@withContext initialApps
        }

        val semaphore = Semaphore(4)
        suspend fun decodeBatch(batch: List<RawEntry>): Map<String, ImageBitmap> = coroutineScope {
            batch.map { entry ->
                async(Dispatchers.Default) {
                    semaphore.withPermit {
                        if (cachedIconStyle != iconStyle) return@withPermit null
                        val bmp = entry.resolveInfo.loadIcon(pm).toThemedAndroidBitmapOrNull(iconStyle, 144)
                        if (bmp != null) {
                            writeCachedIcon(entry.cacheFile, bmp)
                            "${entry.appInfo.packageName}:${entry.appInfo.activityName}" to bmp.asImageBitmap()
                        } else {
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull().toMap()
        }

        // 先に上位24件（ハニカム・ドロワー「よく使う」表示分）を最優先で反映
        val priorityBatch = missing.take(24)
        val remainingBatch = missing.drop(24)

        val priorityIcons = decodeBatch(priorityBatch)
        var latestApps = if (priorityIcons.isNotEmpty()) {
            mergeIconsIntoCache(iconStyle, priorityIcons) ?: return@withContext cachedApps ?: initialApps
        } else {
            if (cachedIconStyle != iconStyle) return@withContext cachedApps ?: initialApps
            cachedApps ?: initialApps
        }
        withContext(Dispatchers.Main) {
            if (cachedIconStyle == iconStyle) onUpdate(latestApps)
        }

        if (remainingBatch.isNotEmpty() && cachedIconStyle == iconStyle) {
            val restIcons = decodeBatch(remainingBatch)
            if (restIcons.isNotEmpty()) {
                val merged = mergeIconsIntoCache(iconStyle, restIcons)
                if (merged != null) {
                    latestApps = merged
                    withContext(Dispatchers.Main) {
                        if (cachedIconStyle == iconStyle) onUpdate(latestApps)
                    }
                }
            }
        }

        cleanupStaleIconCache(ctx, iconStyle, activeCacheFileNames)
        latestApps
    }

    suspend fun getInstalledApps(
        forceRefresh: Boolean = false,
        iconStyle: IconStyle = IconStyle.MONOCHROME
    ): List<AppInfo> {
        var result: List<AppInfo> = emptyList()
        loadInstalledApps(forceRefresh = forceRefresh, iconStyle = iconStyle) { updated ->
            result = updated
        }
        return result
    }

    /**
     * Local Learning v2 ランキング：
     * 時間帯・曜日平滑化スコア(×3) ＋ 月別/月初/月末スコア(×2) ＋ 累計起動回数 ＋ 直近ブースト で順位付けし、
     * UsageStats の直近減衰スコアをタイブレーカーに使用する
     */
    fun rankAppsV2(
        apps: List<AppInfo>,
        excludePackages: Set<String> = emptySet()
    ): List<AppInfo> {
        val now = nowProvider()
        return apps
            .asSequence()
            .filter { !it.isHidden && it.packageName !in excludePackages }
            .map { app ->
                val freshCtx = computeSmoothedContextScore(app.packageName)
                val updated = if (freshCtx != app.contextScore) app.copy(contextScore = freshCtx) else app
                val calScore = computeCalendarScore(updated.packageName)
                val hoursSinceLaunch = if (updated.lastLaunchTime in 1L..now) {
                    (now - updated.lastLaunchTime) / 3_600_000L
                } else {
                    Long.MAX_VALUE
                }
                val recencyBonus = when {
                    hoursSinceLaunch <= 2L -> 3
                    hoursSinceLaunch <= 24L -> 1
                    else -> 0
                }
                val totalScore = updated.contextScore * 3 + calScore * 2 + updated.launchCount + recencyBonus
                Triple(updated, totalScore, calScore)
            }
            .sortedWith(
                compareByDescending<Triple<AppInfo, Int, Int>> { it.second }
                    .thenByDescending { it.first.contextScore }
                    .thenByDescending { it.third }
                    .thenByDescending { it.first.lastLaunchTime }
                    .thenByDescending { it.first.systemUsageScore }
                    .thenBy { it.first.label.lowercase() }
            )
            .map { it.first }
            .toList()
    }

    /**
     * 直前に起動したアプリから設定時間ウィンドウ内に連続起動されやすいアプリを1件返す（最低2回以上の遷移実績が必要）
     */
    fun getTransitionSuggestion(
        apps: List<AppInfo>,
        excludePackages: Set<String> = emptySet()
    ): AppInfo? {
        val lastPkg = usagePrefs.getString(KEY_LAST_PKG, null) ?: return null
        val lastTime = usagePrefs.getLong(KEY_LAST_PKG_TIME, 0L)
        val now = nowProvider()
        val windowMs = transitionWindowMinutes.coerceIn(1, 240) * 60_000L
        if (lastTime <= 0L || now < lastTime || (now - lastTime) > windowMs) return null

        val prefix = "trn_${lastPkg}__"
        return apps
            .asSequence()
            .filter { !it.isHidden && it.packageName != lastPkg && it.packageName !in excludePackages }
            .mapNotNull { app ->
                val count = usagePrefs.getInt("$prefix${app.packageName}", 0)
                if (count >= 2) app to count else null
            }
            .sortedWith(
                compareByDescending<Pair<AppInfo, Int>> { it.second }
                    .thenByDescending { computeSmoothedContextScore(it.first.packageName) }
                    .thenByDescending { it.first.launchCount }
                    .thenBy { it.first.label.lowercase() }
            )
            .firstOrNull()
            ?.first
    }

    /**
     * 画面タップ時のハニカム扇形ショートカット用：
     * ユーザーが固定したアプリ（最大4個・カメラ等）を先頭スロット（内側アーク）に確定配置し、
     * 残りの枠を Local Learning v2 上位アプリで補完する
     */
    fun getContextualTopApps(
        apps: List<AppInfo>,
        count: Int,
        pinnedPackages: List<String> = emptyList()
    ): List<AppInfo> {
        val visibleApps = apps.filter { !it.isHidden }

        val pinnedApps = pinnedPackages
            .mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
            .distinctBy { it.packageName }
            .map { app ->
                val freshCtx = computeSmoothedContextScore(app.packageName)
                if (freshCtx != app.contextScore) app.copy(contextScore = freshCtx) else app
            }
            .take(4)
        val pinnedSet = pinnedApps.map { it.packageName }.toSet()

        val dynamicApps = rankAppsV2(visibleApps, pinnedSet)

        return (pinnedApps + dynamicApps).take(count.coerceIn(1, 12))
    }

    fun launchApp(app: AppInfo): List<AppInfo> {
        val newCount = app.launchCount + 1
        val now = nowProvider()
        val cal = nowCalendar()
        val bucketKey = getCurrentContextBucketKey()
        val newCtxScore = usagePrefs.getInt("${bucketKey}_${app.packageName}", 0) + 1
        val monthKey = getMonthBucketKey(cal.get(Calendar.MONTH))
        val newMonthScore = usagePrefs.getInt("${monthKey}_${app.packageName}", 0) + 1
        val dom = cal.get(Calendar.DAY_OF_MONTH)

        val prevPkg = usagePrefs.getString(KEY_LAST_PKG, null)
        val prevTime = usagePrefs.getLong(KEY_LAST_PKG_TIME, 0L)
        val windowMs = transitionWindowMinutes.coerceIn(1, 240) * 60_000L

        val editor = usagePrefs.edit()
            .putInt("count_${app.packageName}", newCount)
            .putInt(app.packageName, newCount)
            .putLong("time_${app.packageName}", now)
            .putInt("${bucketKey}_${app.packageName}", newCtxScore)
            .putInt("${monthKey}_${app.packageName}", newMonthScore)
            .putString(KEY_LAST_PKG, app.packageName)
            .putLong(KEY_LAST_PKG_TIME, now)

        if (dom <= 5) {
            val newBom = usagePrefs.getInt("ctx_bom_${app.packageName}", 0) + 1
            editor.putInt("ctx_bom_${app.packageName}", newBom)
        } else if (dom >= 25) {
            val newEom = usagePrefs.getInt("ctx_eom_${app.packageName}", 0) + 1
            editor.putInt("ctx_eom_${app.packageName}", newEom)
        }

        if (!prevPkg.isNullOrBlank() && prevPkg != app.packageName && prevTime in 1L..now && (now - prevTime) <= windowMs) {
            val trnKey = "trn_${prevPkg}__${app.packageName}"
            editor.putInt(trnKey, usagePrefs.getInt(trnKey, 0) + 1)
        }

        editor.apply()

        val smoothedCtx = computeSmoothedContextScore(app.packageName)
        val updatedList = cachedApps?.map {
            if (it.packageName == app.packageName && it.activityName == app.activityName) {
                it.copy(launchCount = newCount, lastLaunchTime = now, contextScore = smoothedCtx)
            } else {
                it
            }
        }?.sortedWith(usageComparator) ?: emptyList()

        cachedApps = updatedList

        val ctx = context ?: return updatedList
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
            // アンインストール直後等で起動できない場合はキャッシュから除外してクラッシュを防ぐ
            val filtered = updatedList.filterNot { it.packageName == app.packageName && it.activityName == app.activityName }
            cachedApps = filtered
            return filtered
        }
        return updatedList
    }

    fun setAppCategory(packageName: String, category: AppCategory): List<AppInfo> {
        usagePrefs.edit().putString("cat_$packageName", category.name).apply()
        val updated = cachedApps?.map {
            if (it.packageName == packageName) {
                it.copy(category = category)
            } else {
                it
            }
        } ?: emptyList()
        cachedApps = updated
        return updated
    }

    fun setAppHidden(packageName: String, hidden: Boolean): List<AppInfo> {
        usagePrefs.edit().putBoolean("hidden_$packageName", hidden).apply()
        val updated = cachedApps?.map {
            if (it.packageName == packageName) {
                it.copy(isHidden = hidden)
            } else {
                it
            }
        } ?: emptyList()
        cachedApps = updated
        return updated
    }

    fun unhideAllApps(): List<AppInfo> {
        val editor = usagePrefs.edit()
        cachedApps?.forEach { app ->
            if (app.isHidden) {
                editor.remove("hidden_${app.packageName}")
            }
        }
        editor.apply()
        val updated = cachedApps?.map { it.copy(isHidden = false) } ?: emptyList()
        cachedApps = updated
        return updated
    }

    fun resetUsageHistory(): List<AppInfo> {
        usagePrefs.edit().clear().apply()
        val updated = cachedApps?.map {
            it.copy(launchCount = 0, lastLaunchTime = 0L, contextScore = 0, isHidden = false)
        }?.sortedWith(usageComparator) ?: emptyList()
        cachedApps = updated
        return updated
    }

    /**
     * 学習データ（起動回数・最終起動時刻・手動カテゴリ・非表示設定・時間帯コンテキストスコア）をJSONObjectへ書き出す
     */
    fun exportUsageData(): JSONObject {
        val json = JSONObject()
        val all = usagePrefs.all
        for ((key, value) in all) {
            if (!isValidUsageKey(key)) continue
            when (value) {
                is Boolean -> json.put(key, value)
                is Int -> json.put(key, value)
                is Long -> json.put(key, value)
                is Float -> json.put(key, value.toDouble())
                is String -> json.put(key, value)
            }
        }
        return json
    }

    /**
     * 学習データのJSONObjectを検証し、既存の usagePrefs を完全置換（クリア＆上書き）してキャッシュを無効化する
     * @return 復元されたエントリ数
     */
    fun importUsageData(json: JSONObject): Int {
        val keys = json.keys()
        val validEntries = mutableListOf<Pair<String, Any>>()

        while (keys.hasNext()) {
            val key = keys.next()
            if (!isValidUsageKey(key)) continue
            val value = json.opt(key) ?: continue
            if (value == JSONObject.NULL) continue
            validEntries.add(key to value)
        }

        val editor = usagePrefs.edit()
        editor.clear()
        var restoredCount = 0

        for ((key, value) in validEntries) {
            when {
                key.startsWith("time_") -> {
                    if (value is Number) {
                        editor.putLong(key, value.toLong())
                        restoredCount++
                    }
                }
                key.startsWith("cat_") -> {
                    val cat = (value as? String)?.let { name ->
                        runCatching { AppCategory.valueOf(name) }.getOrNull()
                    }
                    if (cat != null && cat != AppCategory.ALL) {
                        editor.putString(key, cat.name)
                        restoredCount++
                    }
                }
                key.startsWith("hidden_") -> {
                    if (value is Boolean) {
                        editor.putBoolean(key, value)
                        restoredCount++
                    }
                }
                key.startsWith("count_") || key.startsWith("ctx_") || key.startsWith("trn_") || isPackageLaunchCountKey(key) -> {
                    if (value is Number) {
                        editor.putInt(key, value.toInt())
                        restoredCount++
                    }
                }
            }
        }

        editor.apply()
        cachedApps = null
        return restoredCount
    }

    private fun isValidUsageKey(key: String): Boolean {
        if (key.isBlank()) return false
        return key.startsWith("count_") ||
            key.startsWith("time_") ||
            key.startsWith("cat_") ||
            key.startsWith("hidden_") ||
            key.startsWith("ctx_") ||
            key.startsWith("trn_") ||
            isPackageLaunchCountKey(key)
    }

    private fun isPackageLaunchCountKey(key: String): Boolean {
        return key.contains('.') &&
            !key.startsWith("key_") &&
            !key.startsWith("cat_label_")
    }

    companion object {
        private const val KEY_LAST_PKG = "last_pkg"
        private const val KEY_LAST_PKG_TIME = "last_pkg_time"
    }
}
