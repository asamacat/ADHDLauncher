package com.example.adhdlauncher.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GlanceHeadlineKind {
    LOW_BATTERY,
    OVERUSE,
    EVENT,
    NIGHT_COUNTDOWN,
    ALARM_COUNTDOWN,
    NORMAL
}

data class GlanceHeadline(
    val kind: GlanceHeadlineKind,
    val text: String,
    val isWarning: Boolean = false
)

enum class GlanceChipReason {
    TRANSITION,
    AWAY,
    AUDIO,
    LEARNED
}

data class GlanceChip(
    val app: AppInfo,
    val reason: GlanceChipReason,
    val labelText: String
)

data class GlanceAppCandidates(
    val transitionApp: AppInfo? = null,
    val financeTopApp: AppInfo? = null,
    val mediaTopApp: AppInfo? = null,
    val learnedTopApp: AppInfo? = null
)

data class GlanceInputs(
    val nowMillis: Long,
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val nextAlarmTriggerMillis: Long? = null,
    val nextEventTitle: String? = null,
    val nextEventStartMillis: Long? = null,
    val isAwayFromHome: Boolean = false,
    val isAudioOutputConnected: Boolean = false,
    val overuseTopAppLabel: String? = null,
    val overuseMinutesToday: Int = 0,
    val envTriggersEnabled: Boolean = true,
    val calendarEnabled: Boolean = false,
    val countdownEnabled: Boolean = true,
    val overuseEnabled: Boolean = true,
    val transitionEnabled: Boolean = true,
    val calendarLookaheadMinutes: Int = 120,
    val countdownThresholdMinutes: Int = 30,
    val overuseThresholdMinutes: Int = 45,
    val nightTargetHour: Int = 23
)

data class UsageEventSample(
    val packageName: String,
    val isForegroundStart: Boolean,
    val timestampMillis: Long
)

object GlanceEngine {

    fun timeLabel(epochMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceAtLeast(0)
        val hours = clamped / 60
        val mins = clamped % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}時間${mins}分"
            hours > 0 -> "${hours}時間"
            else -> "${mins}分"
        }
    }

    fun minutesUntilHour(nowMillis: Long, targetHour: Int): Int {
        val normalizedHour = targetHour.coerceIn(0, 23)
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, normalizedHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        return ((target.timeInMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(0)
    }

    fun selectHeadline(inputs: GlanceInputs): GlanceHeadline {
        // 1. 低バッテリー警告
        if (inputs.batteryPercent != null && !inputs.isCharging && inputs.batteryPercent <= 15) {
            return GlanceHeadline(
                kind = GlanceHeadlineKind.LOW_BATTERY,
                text = "バッテリー ${inputs.batteryPercent}%・節電推奨",
                isWarning = true
            )
        }

        // 2. 当日使いすぎ警告
        if (inputs.overuseEnabled &&
            !inputs.overuseTopAppLabel.isNullOrBlank() &&
            inputs.overuseMinutesToday >= inputs.overuseThresholdMinutes
        ) {
            return GlanceHeadline(
                kind = GlanceHeadlineKind.OVERUSE,
                text = "${inputs.overuseTopAppLabel} 今日${formatMinutes(inputs.overuseMinutesToday)}使用",
                isWarning = true
            )
        }

        // 3. カレンダー直近予定（オプトイン）
        if (inputs.calendarEnabled &&
            !inputs.nextEventTitle.isNullOrBlank() &&
            inputs.nextEventStartMillis != null
        ) {
            val diffMin = ((inputs.nextEventStartMillis - inputs.nowMillis) / 60_000L).toInt()
            if (diffMin in 0..inputs.calendarLookaheadMinutes) {
                val suffix = if (diffMin == 0) "まもなく" else "あと${formatMinutes(diffMin)}"
                return GlanceHeadline(
                    kind = GlanceHeadlineKind.EVENT,
                    text = "${timeLabel(inputs.nextEventStartMillis)} ${inputs.nextEventTitle}（$suffix）",
                    isWarning = diffMin <= 15
                )
            }
        }

        // 4. 就寝前 / アラームカウントダウン
        if (inputs.countdownEnabled) {
            val nightDiff = minutesUntilHour(inputs.nowMillis, inputs.nightTargetHour)
            if (nightDiff in 1..inputs.countdownThresholdMinutes) {
                return GlanceHeadline(
                    kind = GlanceHeadlineKind.NIGHT_COUNTDOWN,
                    text = "${inputs.nightTargetHour}:00まで あと${formatMinutes(nightDiff)}",
                    isWarning = nightDiff <= 10
                )
            }
            val alarmMillis = inputs.nextAlarmTriggerMillis
            if (alarmMillis != null) {
                val alarmDiff = ((alarmMillis - inputs.nowMillis) / 60_000L).toInt()
                if (alarmDiff in 1..inputs.countdownThresholdMinutes) {
                    return GlanceHeadline(
                        kind = GlanceHeadlineKind.ALARM_COUNTDOWN,
                        text = "アラーム ${timeLabel(alarmMillis)}（あと${formatMinutes(alarmDiff)}）",
                        isWarning = alarmDiff <= 10
                    )
                }
            }
        }

        // 5. 通常ステータス
        val nextAlarm = inputs.nextAlarmTriggerMillis
        val normalText = when {
            nextAlarm != null && nextAlarm > inputs.nowMillis ->
                "次のアラーム ${timeLabel(nextAlarm)}"
            inputs.batteryPercent != null ->
                "バッテリー ${inputs.batteryPercent}%${if (inputs.isCharging) "（充電中）" else ""}"
            else ->
                "この時間帯の最適化"
        }
        return GlanceHeadline(
            kind = GlanceHeadlineKind.NORMAL,
            text = normalText,
            isWarning = false
        )
    }

    fun chipPrefix(reason: GlanceChipReason): String = when (reason) {
        GlanceChipReason.TRANSITION -> "次に →"
        GlanceChipReason.AWAY -> "外出先 →"
        GlanceChipReason.AUDIO -> "🎧"
        GlanceChipReason.LEARNED -> "この時間 →"
    }

    fun selectChip(inputs: GlanceInputs, candidates: GlanceAppCandidates): GlanceChip? {
        if (inputs.transitionEnabled && candidates.transitionApp != null) {
            val app = candidates.transitionApp
            return GlanceChip(app, GlanceChipReason.TRANSITION, "${chipPrefix(GlanceChipReason.TRANSITION)} ${app.label}")
        }
        if (inputs.envTriggersEnabled && inputs.isAwayFromHome && candidates.financeTopApp != null) {
            val app = candidates.financeTopApp
            return GlanceChip(app, GlanceChipReason.AWAY, "${chipPrefix(GlanceChipReason.AWAY)} ${app.label}")
        }
        if (inputs.envTriggersEnabled && inputs.isAudioOutputConnected && candidates.mediaTopApp != null) {
            val app = candidates.mediaTopApp
            return GlanceChip(app, GlanceChipReason.AUDIO, "${chipPrefix(GlanceChipReason.AUDIO)} ${app.label}")
        }
        val learned = candidates.learnedTopApp ?: return null
        return GlanceChip(learned, GlanceChipReason.LEARNED, "${chipPrefix(GlanceChipReason.LEARNED)} ${learned.label}")
    }

    /**
     * UsageEvents のフォアグラウンド遷移列から本日のアプリ別利用時間（分）を集計する
     * startOfDayMillis 以前の開始時刻は startOfDayMillis にクランプし、終了イベント未到達で現在も
     * フォアグラウンド中のセッションは nowMillis まで加算する
     */
    fun computeForegroundMinutesByPackage(
        events: List<UsageEventSample>,
        startOfDayMillis: Long,
        nowMillis: Long
    ): Map<String, Int> {
        if (nowMillis <= startOfDayMillis) return emptyMap()
        val totalsMs = mutableMapOf<String, Long>()
        val activeStartMs = mutableMapOf<String, Long>()

        for (event in events) {
            val ts = event.timestampMillis.coerceIn(startOfDayMillis, nowMillis)
            if (event.isForegroundStart) {
                if (!activeStartMs.containsKey(event.packageName)) {
                    activeStartMs[event.packageName] = ts
                }
            } else {
                val start = activeStartMs.remove(event.packageName) ?: continue
                val delta = (ts - start).coerceAtLeast(0L)
                if (delta > 0L) {
                    totalsMs[event.packageName] = (totalsMs[event.packageName] ?: 0L) + delta
                }
            }
        }

        for ((pkg, start) in activeStartMs) {
            val delta = (nowMillis - start).coerceAtLeast(0L)
            if (delta > 0L) {
                totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + delta
            }
        }

        return totalsMs
            .mapValues { (_, ms) -> (ms / 60_000L).toInt() }
            .filterValues { it > 0 }
    }
}
