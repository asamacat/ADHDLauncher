package com.example.adhdlauncher.ui.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.adhdlauncher.BuildConfig
import com.example.adhdlauncher.R
import com.example.adhdlauncher.data.AppRepository
import com.example.adhdlauncher.data.UpdateManager
import com.example.adhdlauncher.data.UpdateStatus
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adhdlauncher.data.AiProviderType
import com.example.adhdlauncher.data.AppCategory
import com.example.adhdlauncher.data.AppInfo
import com.example.adhdlauncher.data.ClockPosition
import com.example.adhdlauncher.data.DiscoverMode
import com.example.adhdlauncher.data.DisplayMode
import com.example.adhdlauncher.data.DrawerDefaultTab
import com.example.adhdlauncher.data.DrawerSortOrder
import com.example.adhdlauncher.data.GlanceDataSource
import com.example.adhdlauncher.data.Handedness
import com.example.adhdlauncher.data.IconStyle
import com.example.adhdlauncher.data.LauncherPreferences
import com.example.adhdlauncher.data.SearchProvider
import com.example.adhdlauncher.data.SettingsButtonAction
import com.example.adhdlauncher.data.WidgetHorizontalAlignment
import com.example.adhdlauncher.data.WidgetVerticalPosition
import com.example.adhdlauncher.ui.util.HexagonShape

enum class SettingsPage {
    ROOT,
    APPEARANCE,
    GESTURES,
    BACKUP,
    HOME_PAGE,
    DRAWER_PAGE,
    SEARCH_PAGE,
    FEED_DISCOVER,
    AI_INTEGRATION,
    APP_INFO
}

private val AccentCyan = Color(0xFF90CAF9)
private val AccentSage = Color(0xFF94A88B)

@Composable
fun SettingsScreen(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    appRepository: AppRepository? = null,
    initialPage: SettingsPage = SettingsPage.ROOT,
    updateManager: UpdateManager? = null,
    onPickWidget: () -> Unit = {},
    onConfigureWidget: () -> Unit = {},
    onRemoveWidget: () -> Unit = {},
    onToggleAppHidden: (AppInfo, Boolean) -> Unit,
    onResetUsageHistory: () -> Unit,
    onUnhideAllApps: () -> Unit,
    onRefreshApps: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveUpdateManager = updateManager ?: remember { UpdateManager(context, preferences) }
    val effectiveAppRepository = appRepository ?: remember { AppRepository(context) }
    var currentPage by remember(initialPage) { mutableStateOf(initialPage) }

    BackHandler {
        if (currentPage != SettingsPage.ROOT) {
            currentPage = SettingsPage.ROOT
        } else {
            onClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                fadeIn(animationSpec = tween(120)) togetherWith fadeOut(animationSpec = tween(90))
            },
            label = "SettingsNavigation"
        ) { page ->
            when (page) {
                SettingsPage.ROOT -> RootSettingsView(
                    preferences = preferences,
                    onNavigate = { currentPage = it },
                    onClose = onClose
                )
                SettingsPage.DRAWER_PAGE -> DrawerSettingsView(
                    apps = apps,
                    preferences = preferences,
                    onToggleAppHidden = onToggleAppHidden,
                    onUnhideAllApps = onUnhideAllApps,
                    onRefreshApps = onRefreshApps,
                    onBack = { currentPage = SettingsPage.ROOT },
                    onOpenAppearance = { currentPage = SettingsPage.APPEARANCE }
                )
                SettingsPage.HOME_PAGE -> HomeSettingsView(
                    apps = apps,
                    preferences = preferences,
                    onPickWidget = onPickWidget,
                    onConfigureWidget = onConfigureWidget,
                    onRemoveWidget = onRemoveWidget,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.APPEARANCE -> AppearanceSettingsView(
                    apps = apps,
                    preferences = preferences,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.GESTURES -> GestureSettingsView(
                    preferences = preferences,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.SEARCH_PAGE -> SearchSettingsView(
                    preferences = preferences,
                    onBack = { currentPage = SettingsPage.ROOT },
                    onOpenAppearance = { currentPage = SettingsPage.APPEARANCE }
                )
                SettingsPage.FEED_DISCOVER -> FeedDiscoverSettingsView(
                    preferences = preferences,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.AI_INTEGRATION -> AiIntegrationSettingsView(
                    apps = apps,
                    preferences = preferences,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.BACKUP -> BackupSettingsView(
                    preferences = preferences,
                    appRepository = effectiveAppRepository,
                    onResetUsageHistory = onResetUsageHistory,
                    onUnhideAllApps = onUnhideAllApps,
                    onRefreshApps = onRefreshApps,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
                SettingsPage.APP_INFO -> AppInfoSettingsView(
                    preferences = preferences,
                    updateManager = effectiveUpdateManager,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
            }
        }
    }
}

@Composable
private fun RootSettingsView(
    preferences: LauncherPreferences,
    onNavigate: (SettingsPage) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val customBackronym by preferences.customBackronym.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        // 独自ミニマルヘッダー（The Centering Arc アイコンバッジ採用）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AccentSage,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "ADHD Launcher Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "設定",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "ADHD Launcher v${BuildConfig.VERSION_NAME}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                    Text(
                        text = customBackronym,
                        fontSize = 10.sp,
                        color = AccentSage.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "閉じる",
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }
        }

        // 上部カード（利用頻度アクセス権限・システム同期）
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF14161B),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    try {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    } catch (_: Exception) {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "利用状況のアクセスを許可",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "よく使うアプリを優先表示・OSの使用状況と同期",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "基本設定",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentCyan.copy(alpha = 0.8f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        RootMenuItem(
            icon = Icons.Outlined.Image,
            title = "壁紙",
            subtitle = "システムの壁紙を変更",
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                } catch (_: Exception) {
                    onNavigate(SettingsPage.APPEARANCE)
                }
            }
        )
        RootMenuItem(
            icon = Icons.Outlined.Palette,
            title = "外観と省電力",
            subtitle = "Material You アイコン変換 / 時間帯スケジュール / True Black",
            onClick = { onNavigate(SettingsPage.APPEARANCE) }
        )
        RootMenuItem(
            icon = Icons.Outlined.TouchApp,
            title = "ジェスチャーと片手操作",
            subtitle = "各スワイプ動作のON/OFF・右利き/左利き配置",
            onClick = { onNavigate(SettingsPage.GESTURES) }
        )
        RootMenuItem(
            icon = Icons.Outlined.Restore,
            title = "データ管理とバックアップ",
            subtitle = "ファイル・共有・クリップボードでのバックアップと復元・初期化",
            onClick = { onNavigate(SettingsPage.BACKUP) }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.padding(vertical = 14.dp)
        )

        Text(
            text = "画面・連携設定",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentCyan.copy(alpha = 0.8f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        RootMenuItem(
            icon = Icons.Outlined.Home,
            title = "ホーム画面",
            subtitle = "タップ扇状展開・ウィジェット配置・自動フェード・時計",
            onClick = { onNavigate(SettingsPage.HOME_PAGE) }
        )
        RootMenuItem(
            icon = Icons.Outlined.Apps,
            title = "アプリ一覧（ドロワー）",
            subtitle = "下段優先配置・並び順・カテゴリー・隠したアプリ管理",
            onClick = { onNavigate(SettingsPage.DRAWER_PAGE) }
        )
        RootMenuItem(
            icon = Icons.Outlined.Search,
            title = "クイック検索",
            subtitle = "下スワイプ検索・よく使うアプリ表示数・検索エンジン",
            onClick = { onNavigate(SettingsPage.SEARCH_PAGE) }
        )
        RootMenuItem(
            icon = Icons.Outlined.DynamicFeed,
            title = "右スワイプフィード",
            subtitle = "ホーム右スワイプ動作・Google Discover連携",
            onClick = { onNavigate(SettingsPage.FEED_DISCOVER) }
        )
        RootMenuItem(
            icon = Icons.Outlined.AutoAwesome,
            title = "AI連携機能",
            subtitle = "Gemini / OpenAI互換API設定・未知アプリの自動分類",
            onClick = { onNavigate(SettingsPage.AI_INTEGRATION) }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.padding(vertical = 14.dp)
        )

        Text(
            text = "システム・アプリ情報",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentCyan.copy(alpha = 0.8f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        RootMenuItem(
            icon = Icons.Outlined.Info,
            title = "アプリ情報とアップデート",
            subtitle = "v${BuildConfig.VERSION_NAME} • 最新版を確認",
            onClick = { onNavigate(SettingsPage.APP_INFO) }
        )
        RootMenuItem(
            icon = Icons.Default.Smartphone,
            title = "デフォルトのホームアプリ設定",
            subtitle = "Androidの既定ホームアプリを切り替える",
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                } catch (_: Exception) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun RootMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(23.dp)
            )
            Spacer(modifier = Modifier.width(18.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * ドロワー設定サブ画面（非表示アプリの個別チェック管理ダイアログ付き）
 */
@Composable
private fun DrawerSettingsView(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    onToggleAppHidden: (AppInfo, Boolean) -> Unit,
    onUnhideAllApps: () -> Unit,
    onRefreshApps: () -> Unit,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit
) {
    val showCategoryBar by preferences.showCategoryBar.collectAsState()
    val stackFromBottom by preferences.stackFromBottom.collectAsState()
    val closeDrawerOnLaunch by preferences.closeDrawerOnLaunch.collectAsState()
    val autoOpenKeyboard by preferences.autoOpenKeyboard.collectAsState()
    val sortOrder by preferences.drawerSortOrder.collectAsState()
    val drawerDefaultTab by preferences.drawerDefaultTab.collectAsState()
    val columns by preferences.drawerColumns.collectAsState()
    val handedness by preferences.handedness.collectAsState()
    val categoryCustomNames by preferences.categoryCustomNames.collectAsState()
    val hiddenCategories by preferences.hiddenCategories.collectAsState()
    val categoryOrder by preferences.categoryOrder.collectAsState()

    var showGridPropertiesDialog by remember { mutableStateOf(false) }
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    var showCategoryManageDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<AppCategory?>(null) }
    var editingCategoryName by remember { mutableStateOf("") }
    var advancedExpanded by remember { mutableStateOf(true) }

    val hiddenAppsCount = remember(apps) { apps.count { it.isHidden } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(
            title = "アプリ一覧（ドロワー）",
            onBack = onBack,
            onOpenAppearance = onOpenAppearance
        )

        SubPageNavRow(
            icon = Icons.Default.Palette,
            title = "アプリアイコンの外観・色味",
            onClick = onOpenAppearance
        )

        SubPageNavRow(
            icon = Icons.Default.GridView,
            title = "並び順と列数（${sortOrder.label} / ${columns}列）",
            onClick = { showGridPropertiesDialog = true }
        )

        SubPageNavRow(
            icon = Icons.Default.Visibility,
            title = "隠したアプリの管理（現在 ${hiddenAppsCount}個）",
            onClick = { showHiddenAppsDialog = true }
        )

        SubPageNavRow(
            icon = Icons.Default.Category,
            title = "カテゴリータブの編集（名称変更・並び替え・非表示）",
            onClick = { showCategoryManageDialog = true }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { preferences.setShowCategoryBar(!showCategoryBar) }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Smartphone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "カテゴリーバー",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Switch(
                    checked = showCategoryBar,
                    onCheckedChange = { preferences.setShowCategoryBar(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF2979FF)
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text(
                    text = "アニメーション・操作",
                    fontSize = 16.sp,
                    color = Color.White
                )
                Text(
                    text = "超高速 (110ms) / 下スワイプで閉じる / 長押しでカテゴリ変更",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { advancedExpanded = !advancedExpanded }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "詳細設定",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.55f)
            )
            Icon(
                imageVector = if (advancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f)
            )
        }

        if (advancedExpanded) {
            CleanSwitchRow(
                title = "開くと同時にキーボードを表示",
                subtitle = "ドロワーを開いた瞬間に文字入力でアプリを即座に絞り込みます",
                checked = autoOpenKeyboard,
                onCheckedChange = { preferences.setAutoOpenKeyboard(it) }
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            CleanSwitchRow(
                title = "下段優先配置（片手操作）",
                subtitle = "よく使うアプリを親指が届きやすい画面下部（利き手側）から並べます",
                checked = stackFromBottom,
                onCheckedChange = { preferences.setStackFromBottom(it) }
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            CleanSwitchRow(
                title = "アプリ起動後にホームへ戻る",
                subtitle = "アプリを起動した際、ドロワーを閉じてホーム画面に戻ります",
                checked = closeDrawerOnLaunch,
                onCheckedChange = { preferences.setCloseDrawerOnLaunch(it) }
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Text(
                text = "ドロワーの初期タブ（最初に開くタブ）",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = AccentCyan,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            DrawerDefaultTab.values().forEach { tab ->
                CleanRadioRow(
                    title = tab.label,
                    subtitle = tab.description,
                    selected = (drawerDefaultTab == tab),
                    onClick = { preferences.setDrawerDefaultTab(tab) }
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    if (showGridPropertiesDialog) {
        AlertDialog(
            onDismissRequest = { showGridPropertiesDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("グリッドのプロパティ", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "並び順",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    DrawerSortOrder.values().forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    preferences.setDrawerSortOrder(order)
                                    onRefreshApps()
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (sortOrder == order),
                                onClick = {
                                    preferences.setDrawerSortOrder(order)
                                    onRefreshApps()
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = order.label, fontSize = 14.sp, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "グリッドの列数",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(4, 5).forEach { col ->
                            FilterChip(
                                selected = (columns == col),
                                onClick = { preferences.setDrawerColumns(col) },
                                label = { Text("${col}列") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGridPropertiesDialog = false }) {
                    Text("閉じる", color = AccentCyan)
                }
            }
        )
    }

    // 課題5: 非表示アプリの個別チェック管理ダイアログ
    if (showHiddenAppsDialog) {
        val sortedAllApps = remember(apps) {
            apps.sortedWith(compareByDescending<AppInfo> { it.isHidden }.thenBy { it.label.lowercase() })
        }
        AlertDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("非表示アプリの管理", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (hiddenAppsCount > 0) {
                        TextButton(onClick = onUnhideAllApps) {
                            Text("すべて解除", fontSize = 12.sp, color = AccentCyan)
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "チェックを入れたアプリはドロワーから非表示になります",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    sortedAllApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleAppHidden(app, !app.isHidden) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }
                            Checkbox(
                                checked = app.isHidden,
                                onCheckedChange = { onToggleAppHidden(app, it) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenAppsDialog = false }) {
                    Text("完了", color = AccentCyan)
                }
            }
        )
    }

    // カテゴリー管理ダイアログ（名称変更・並び替え・タブ表示ON/OFF）
    if (showCategoryManageDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryManageDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("カテゴリーの管理", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { preferences.resetCategoriesToDefault() }) {
                        Text("初期化", fontSize = 12.sp, color = AccentCyan)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "鉛筆アイコンで名称変更、上下矢印で並び替え、チェックでタブの表示/非表示を切り替えられます。",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    val nonAllCategories = categoryOrder.filter { it != AppCategory.ALL }
                    categoryOrder.forEach { cat ->
                        val label = categoryCustomNames[cat] ?: cat.displayName
                        val isAll = (cat == AppCategory.ALL)
                        val isVisible = cat !in hiddenCategories
                        val idxInNonAll = nonAllCategories.indexOf(cat)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = isVisible,
                                        enabled = !isAll,
                                        onCheckedChange = { checked ->
                                            preferences.setCategoryHidden(cat, !checked)
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White
                                        )
                                        if (label != cat.displayName) {
                                            Text(
                                                text = "標準: ${cat.displayName}",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isAll) {
                                        IconButton(
                                            onClick = { preferences.moveCategoryOrder(cat, moveUp = true) },
                                            enabled = idxInNonAll > 0,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowUp,
                                                contentDescription = "上へ",
                                                tint = if (idxInNonAll > 0) Color.White else Color.White.copy(alpha = 0.2f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { preferences.moveCategoryOrder(cat, moveUp = false) },
                                            enabled = idxInNonAll >= 0 && idxInNonAll < nonAllCategories.lastIndex,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "下へ",
                                                tint = if (idxInNonAll < nonAllCategories.lastIndex) Color.White else Color.White.copy(alpha = 0.2f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            editingCategoryName = label
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "名称変更",
                                            tint = AccentCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryManageDialog = false }) {
                    Text("完了", color = AccentCyan)
                }
            }
        )
    }

    // 個別カテゴリー名称変更ダイアログ
    editingCategory?.let { targetCat ->
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("カテゴリー名の変更", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "標準名: ${targetCat.displayName}（空欄で保存すると標準名に戻ります）",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = editingCategoryName,
                        onValueChange = { editingCategoryName = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) {
                    Text("キャンセル", color = Color.White.copy(alpha = 0.6f))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        preferences.setCategoryCustomName(targetCat, editingCategoryName)
                        editingCategory = null
                    }
                ) {
                    Text("保存", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * フィード・Google Discover 連携設定枠（サブ画面）
 */
@Composable
private fun FeedDiscoverSettingsView(
    preferences: LauncherPreferences,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val discoverMode by preferences.discoverMode.collectAsState()

    val isGoogleAppInstalled = remember {
        try {
            context.packageManager.getPackageInfo("com.google.android.googlequicksearchbox", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "右スワイプフィード", onBack = onBack)

        // ステータスカード
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF14161B),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DynamicFeed,
                        contentDescription = null,
                        tint = AccentSage,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isGoogleAppInstalled) "Googleアプリ検出済み（連携可能）" else "Googleアプリ未検出（ブラウザ起動にフォールバック）",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ホーム画面で左から右へスワイプした際に表示するフィード画面を選択できます。",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "右スワイプ時のフィード動作",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        DiscoverMode.values().forEach { mode ->
            CleanRadioRow(
                title = mode.label,
                subtitle = mode.description,
                selected = (discoverMode == mode),
                onClick = { preferences.setDiscoverMode(mode) }
            )
        }
    }
}

/**
 * AI API 連携設定枠（サブ画面）
 */
@Composable
private fun AiIntegrationSettingsView(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    onBack: () -> Unit
) {
    val providerType by preferences.aiProviderType.collectAsState()
    val apiKey by preferences.aiApiKey.collectAsState()
    val baseUrl by preferences.aiBaseUrl.collectAsState()
    val modelName by preferences.aiModelName.collectAsState()
    val autoCategorize by preferences.aiAutoCategorizeEnabled.collectAsState()
    val quickAnswer by preferences.aiQuickAnswerEnabled.collectAsState()

    var showKey by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "AI連携機能", onBack = onBack)

        Text(
            text = "AIプロバイダ選択",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        AiProviderType.values().forEach { type ->
            CleanRadioRow(
                title = type.label,
                subtitle = "標準モデル: ${type.defaultModel}",
                selected = (providerType == type),
                onClick = { preferences.setAiProviderType(type) }
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "外部AI APIキー設定（BYOK）",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Text(
            text = "※APIキーはお使いの端末内にのみ保存され、外部サーバへ送信されることはありません。",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { preferences.setAiApiKey(it) },
            label = { Text("API Key") },
            placeholder = { Text("AIza... または sk-...") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = "表示切替",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                focusedLabelColor = AccentCyan,
                unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { preferences.setAiBaseUrl(it) },
            label = { Text("エンドポイント URL") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                focusedLabelColor = AccentCyan,
                unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        )

        OutlinedTextField(
            value = modelName,
            onValueChange = { preferences.setAiModelName(it) },
            label = { Text("モデル名") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                focusedLabelColor = AccentCyan,
                unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 14.dp)
        )

        Text(
            text = "AI 連携機能",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = 6.dp)
        )

        CleanSwitchRow(
            title = "未知アプリのAI一括カテゴライズ",
            subtitle = "辞書にないアプリをインストールした際、AIで6カテゴリへ自動仕分けします",
            checked = autoCategorize,
            onCheckedChange = { preferences.setAiAutoCategorizeEnabled(it) }
        )

        CleanSwitchRow(
            title = "下スワイプ検索でのAIクイックアンサー",
            subtitle = "ブラウザを開かずに検索画面上でAIの簡潔な回答を表示します",
            checked = quickAnswer,
            onCheckedChange = { preferences.setAiQuickAnswerEnabled(it) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                testStatus = if (apiKey.isBlank()) {
                    "APIキーが未入力です（現在 ${apps.size} 個のアプリがローカルJSON辞書で分類済み）"
                } else {
                    "設定保存済み（${providerType.label} / モデル: $modelName）"
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentSage,
                contentColor = Color(0xFF14161B)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("設定を確認・未知アプリをスキャン", fontWeight = FontWeight.Bold)
        }

        testStatus?.let { msg ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = msg,
                fontSize = 12.sp,
                color = AccentCyan
            )
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}

/**
 * 添付画像2枚目（検索ページ設定）に準拠したサブ画面
 */
@Composable
private fun SearchSettingsView(
    preferences: LauncherPreferences,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit
) {
    val searchProvider by preferences.searchProvider.collectAsState()
    val includeHidden by preferences.searchIncludeHiddenApps.collectAsState()
    val startAppsCount by preferences.searchStartAppsCount.collectAsState()
    val webSuggest by preferences.searchWebSuggest.collectAsState()
    val playStore by preferences.searchPlayStore.collectAsState()

    var showProviderDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(
            title = "クイック検索",
            onBack = onBack,
            onOpenAppearance = onOpenAppearance
        )

        // 1. 検索プロバイダ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showProviderDialog = true }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Column {
                    Text(
                        text = "検索プロバイダ",
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = searchProvider.label,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f)
            )
        }

        // 2. 検索結果に非表示アプリを含める
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { preferences.setSearchIncludeHiddenApps(!includeHidden) }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "検索結果に非表示アプリを含める",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
            Switch(
                checked = includeHidden,
                onCheckedChange = { preferences.setSearchIncludeHiddenApps(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF2979FF)
                )
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 3. START SCREEN セクション（よく使うアプリの表示数 - / 4 / +）
        Text(
            text = "START SCREEN（下スワイプ初期表示）",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "よく使うアプリの表示数",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1C1D22),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { preferences.setSearchStartAppsCount(startAppsCount - 1) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "減らす",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = startAppsCount.toString(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1C1D22),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { preferences.setSearchStartAppsCount(startAppsCount + 1) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "増やす",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 4. 検索結果セクション
        Text(
            text = "検索結果",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        IconSwitchRow(
            icon = Icons.AutoMirrored.Filled.CallMade,
            title = "Webサジェストを使用する",
            subtitle = "検索キーワードに関するWeb検索ショートカットを表示",
            checked = webSuggest,
            onCheckedChange = { preferences.setSearchWebSuggest(it) }
        )

        IconSwitchRow(
            icon = Icons.Default.Shop,
            title = "Playストアでアプリを検索",
            subtitle = "未インストールのアプリをPlayストアで直接探す",
            checked = playStore,
            onCheckedChange = { preferences.setSearchPlayStore(it) }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showProviderDialog) {
        AlertDialog(
            onDismissRequest = { showProviderDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("検索プロバイダ", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    SearchProvider.values().forEach { provider ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    preferences.setSearchProvider(provider)
                                    showProviderDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (searchProvider == provider),
                                onClick = {
                                    preferences.setSearchProvider(provider)
                                    showProviderDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = provider.label, fontSize = 15.sp, color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProviderDialog = false }) {
                    Text("閉じる", color = AccentCyan)
                }
            }
        )
    }
}

@Composable
private fun HomeSettingsView(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    onPickWidget: () -> Unit,
    onConfigureWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clockPosition by preferences.clockPosition.collectAsState()
    val showAnchorMemo by preferences.showAnchorMemo.collectAsState()
    val showProactiveGlance by preferences.showProactiveGlance.collectAsState()
    val glanceEnvTriggersEnabled by preferences.glanceEnvTriggersEnabled.collectAsState()
    val glanceCalendarEnabled by preferences.glanceCalendarEnabled.collectAsState()
    val glanceCountdownEnabled by preferences.glanceCountdownEnabled.collectAsState()
    val glanceOveruseEnabled by preferences.glanceOveruseEnabled.collectAsState()
    val glanceTransitionEnabled by preferences.glanceTransitionEnabled.collectAsState()
    val transitionWindowMinutes by preferences.transitionWindowMinutes.collectAsState()
    val calendarLookaheadMinutes by preferences.calendarLookaheadMinutes.collectAsState()
    val countdownThresholdMinutes by preferences.countdownThresholdMinutes.collectAsState()
    val overuseThresholdMinutes by preferences.overuseThresholdMinutes.collectAsState()
    val homeWifiSsid by preferences.homeWifiSsid.collectAsState()
    val glanceDataSource = remember(context) { GlanceDataSource(context) }
    var homeWifiSsidInput by remember(homeWifiSsid) { mutableStateOf(homeWifiSsid) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            preferences.setGlanceCalendarEnabled(true)
            Toast.makeText(context, "カレンダー予定表示を有効にしました", Toast.LENGTH_SHORT).show()
        } else {
            preferences.setGlanceCalendarEnabled(false)
            Toast.makeText(context, "カレンダー権限が許可されなかったため無効のままにします", Toast.LENGTH_SHORT).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fineGranted) {
            val ssid = glanceDataSource.readCurrentWifiSsid()
            if (!ssid.isNullOrBlank()) {
                homeWifiSsidInput = ssid
                preferences.setHomeWifiSsid(ssid)
                Toast.makeText(context, "自宅Wi-Fiを「$ssid」に設定しました", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Wi-Fi SSIDを取得できませんでした（位置情報ONとWi-Fi接続を確認してください）", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Wi-Fi SSID取得には正確な位置情報の権限が必要です", Toast.LENGTH_SHORT).show()
        }
    }
    val honeycombEnabled by preferences.honeycombEnabled.collectAsState()
    val honeycombAppCount by preferences.honeycombAppCount.collectAsState()
    val honeycombInnerRadiusDp by preferences.honeycombInnerRadiusDp.collectAsState()
    val honeycombOuterRadiusDp by preferences.honeycombOuterRadiusDp.collectAsState()
    val pinnedHoneycombPackages by preferences.pinnedHoneycombPackages.collectAsState()
    val homeWidgetId by preferences.homeWidgetId.collectAsState()
    val homeWidgetHeightDp by preferences.homeWidgetHeightDp.collectAsState()
    val homeWidgetWidthPercent by preferences.homeWidgetWidthPercent.collectAsState()
    val homeWidgetVerticalPosition by preferences.homeWidgetVerticalPosition.collectAsState()
    val homeWidgetHorizontalAlignment by preferences.homeWidgetHorizontalAlignment.collectAsState()
    val homeWidgetVerticalOffsetDp by preferences.homeWidgetVerticalOffsetDp.collectAsState()
    val homeWidgetBgAlphaPercent by preferences.homeWidgetBgAlphaPercent.collectAsState()
    val homeWidgetCornerRadiusDp by preferences.homeWidgetCornerRadiusDp.collectAsState()
    val homeWidgetPaddingDp by preferences.homeWidgetPaddingDp.collectAsState()
    val homeWidgetScrollableTouch by preferences.homeWidgetScrollableTouch.collectAsState()
    val idleDimEnabled by preferences.idleDimEnabled.collectAsState()
    val idleDimDelaySec by preferences.idleDimDelaySec.collectAsState()
    val idleDimAlphaPercent by preferences.idleDimAlphaPercent.collectAsState()

    val activeWidgetLabel = remember(homeWidgetId) {
        if (homeWidgetId == -1) {
            null
        } else {
            try {
                val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(homeWidgetId)
                info?.loadLabel(context.packageManager)
            } catch (_: Exception) {
                null
            }
        }
    }

    var showPinnedAppsDialog by remember { mutableStateOf(false) }
    var pinnedSearchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "ホーム画面", onBack = onBack)

        // 1. 画面タップ時の扇形ショートカット
        Text(
            text = "画面タップ時の扇形ショートカット",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        CleanSwitchRow(
            title = "タップした場所にアプリを扇状展開",
            subtitle = "ホーム画面の空白をタップした位置に、よく使うアプリや固定アプリを扇状に展開して片手で素早く起動できます",
            checked = honeycombEnabled,
            onCheckedChange = { preferences.setHoneycombEnabled(it) }
        )

        if (honeycombEnabled) {
            NumericStepperRow(
                title = "扇状に展開するアプリ数",
                subtitle = "タップ位置の周囲に並べるアプリ数（最大12個、標準7個）",
                valueText = "${honeycombAppCount}個",
                onDecrement = { preferences.setHoneycombAppCount(honeycombAppCount - 1) },
                onIncrement = { preferences.setHoneycombAppCount(honeycombAppCount + 1) }
            )

            NumericStepperRow(
                title = "内側アーク半径 (${honeycombInnerRadiusDp}dp)",
                subtitle = "指元から内側1列目（1〜4番目）までの距離（80〜140dp、標準108dp）",
                valueText = "${honeycombInnerRadiusDp}dp",
                onDecrement = { preferences.setHoneycombInnerRadiusDp(honeycombInnerRadiusDp - 4) },
                onIncrement = { preferences.setHoneycombInnerRadiusDp(honeycombInnerRadiusDp + 4) }
            )

            NumericStepperRow(
                title = "外側アーク半径 (${honeycombOuterRadiusDp}dp)",
                subtitle = "指元から外側2列目（5番目以降）までの距離（140〜230dp、標準184dp）",
                valueText = "${honeycombOuterRadiusDp}dp",
                onDecrement = { preferences.setHoneycombOuterRadiusDp(honeycombOuterRadiusDp - 6) },
                onIncrement = { preferences.setHoneycombOuterRadiusDp(honeycombOuterRadiusDp + 6) }
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF14161B),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        pinnedSearchQuery = ""
                        showPinnedAppsDialog = true
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            tint = Color(0xFF80CBC4),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "タップ展開に固定するアプリ（現在 ${pinnedHoneycombPackages.size}/4個）",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Text(
                                text = "カメラやメモ等を内側スロットへ固定し、位置が変わらない筋肉記憶を保ちます",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.55f),
                                lineHeight = 16.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f)
                    )
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 2. 先まわり表示（At a Glance）・目的メモ（アンカー）の表示 ON/OFF
        Text(
            text = "先まわり表示（At a Glance）・目的メモ",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        CleanSwitchRow(
            title = "先まわり情報（At a Glance）を表示",
            subtitle = "時間帯学習・アプリ遷移・環境コンテキスト・アラーム等から今必要な1件を控えめに表示します",
            checked = showProactiveGlance,
            onCheckedChange = { preferences.setShowProactiveGlance(it) }
        )

        if (showProactiveGlance) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "At a Glance 詳細設定",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentCyan.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )

            CleanSwitchRow(
                title = "環境トリガー（外出・イヤホン接続）",
                subtitle = "外出時は決済・交通系を、イヤホン接続時はメディアアプリを優先表示します",
                checked = glanceEnvTriggersEnabled,
                onCheckedChange = { preferences.setGlanceEnvTriggersEnabled(it) }
            )

            CleanSwitchRow(
                title = "次の予定（カレンダー・オプトイン）",
                subtitle = "カレンダー権限を許可すると、直近の予定時刻とタイトルを1行表示します（既定OFF・端末内処理）",
                checked = glanceCalendarEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        preferences.setGlanceCalendarEnabled(false)
                    } else if (glanceDataSource.hasCalendarPermission()) {
                        preferences.setGlanceCalendarEnabled(true)
                    } else {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                }
            )

            CleanSwitchRow(
                title = "就寝前・アラーム前カウントダウン",
                subtitle = "23:00前や次回アラーム直前に残り時間を控えめに表示します",
                checked = glanceCountdownEnabled,
                onCheckedChange = { preferences.setGlanceCountdownEnabled(it) }
            )

            CleanSwitchRow(
                title = "使いすぎ控えめ通知（当日利用時間）",
                subtitle = "エンタメ・SNS等の利用がしきい値を超えると警告色でお知らせします（要 UsageStats 権限）",
                checked = glanceOveruseEnabled,
                onCheckedChange = { preferences.setGlanceOveruseEnabled(it) }
            )

            CleanSwitchRow(
                title = "次のアプリ遷移予測（A → B）",
                subtitle = "直前に開いたアプリから続けて起動しやすいアプリをチップで提案します",
                checked = glanceTransitionEnabled,
                onCheckedChange = { preferences.setGlanceTransitionEnabled(it) }
            )

            NumericStepperRow(
                title = "アプリ遷移予測の有効ウィンドウ (${transitionWindowMinutes}分)",
                subtitle = "直前アプリからの連続起動を関連付ける制限時間（5〜120分、標準30分）",
                valueText = "${transitionWindowMinutes}分",
                onDecrement = { preferences.setTransitionWindowMinutes(transitionWindowMinutes - 5) },
                onIncrement = { preferences.setTransitionWindowMinutes(transitionWindowMinutes + 5) }
            )

            if (glanceCalendarEnabled) {
                NumericStepperRow(
                    title = "カレンダー先読み時間 (${calendarLookaheadMinutes}分)",
                    subtitle = "現在時刻から何分先の予定まで表示するか（15〜480分、標準120分）",
                    valueText = "${calendarLookaheadMinutes}分",
                    onDecrement = { preferences.setCalendarLookaheadMinutes(calendarLookaheadMinutes - 15) },
                    onIncrement = { preferences.setCalendarLookaheadMinutes(calendarLookaheadMinutes + 15) }
                )
            }

            if (glanceCountdownEnabled) {
                NumericStepperRow(
                    title = "カウントダウン開始しきい値 (${countdownThresholdMinutes}分)",
                    subtitle = "目標時刻の何分前からカウントダウン表示するか（5〜120分、標準30分）",
                    valueText = "${countdownThresholdMinutes}分",
                    onDecrement = { preferences.setCountdownThresholdMinutes(countdownThresholdMinutes - 5) },
                    onIncrement = { preferences.setCountdownThresholdMinutes(countdownThresholdMinutes + 5) }
                )
            }

            if (glanceOveruseEnabled) {
                NumericStepperRow(
                    title = "使いすぎ通知しきい値 (${overuseThresholdMinutes}分)",
                    subtitle = "1日の利用時間がこの値以上でヘッドライン警告を表示（10〜240分、標準45分）",
                    valueText = "${overuseThresholdMinutes}分",
                    onDecrement = { preferences.setOveruseThresholdMinutes(overuseThresholdMinutes - 5) },
                    onIncrement = { preferences.setOveruseThresholdMinutes(overuseThresholdMinutes + 5) }
                )
            }

            if (glanceEnvTriggersEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = homeWifiSsidInput,
                    onValueChange = {
                        homeWifiSsidInput = it
                        preferences.setHomeWifiSsid(it)
                    },
                    label = { Text("自宅 Wi-Fi SSID（任意・端末内のみ保存）", fontSize = 12.sp) },
                    placeholder = { Text("未入力時はWi-Fi未接続を外出と判定", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = AccentCyan,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        if (glanceDataSource.hasFineLocationPermission()) {
                            val ssid = glanceDataSource.readCurrentWifiSsid()
                            if (!ssid.isNullOrBlank()) {
                                homeWifiSsidInput = ssid
                                preferences.setHomeWifiSsid(ssid)
                                Toast.makeText(context, "自宅Wi-Fiを「$ssid」に設定しました", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Wi-Fi SSIDを取得できませんでした（位置情報ONとWi-Fi接続を確認してください）", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("現在のWi-Fiを自宅に設定（正確な位置情報権限を使用）", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        CleanSwitchRow(
            title = "「今スマホを開いた目的メモ」を表示",
            subtitle = "ホーム画面下部に1行の目的メモ欄を表示します（オフにすると非表示になりスッキリします）",
            checked = showAnchorMemo,
            onCheckedChange = { preferences.setShowAnchorMemo(it) }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 3. ウィジェット配置・詳細カスタマイズ（一般的なホームアプリ並み）
        Text(
            text = "ホーム画面ウィジェット（KWGT・時計・予定等）",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Text(
            text = if (homeWidgetId != -1) {
                val labelText = if (!activeWidgetLabel.isNullOrBlank()) "$activeWidgetLabel " else ""
                "配置中: ${labelText}(ID: $homeWidgetId)"
            } else {
                "KWGT や Google At a Glance、カレンダー等のウィジェットを配置し、位置・幅・高さ・背景を細かく調整できます。"
            },
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickWidget,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentSage,
                    contentColor = Color(0xFF14161B)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (homeWidgetId == -1) "ウィジェットを選択" else "変更",
                    fontWeight = FontWeight.Bold
                )
            }

            if (homeWidgetId != -1) {
                OutlinedButton(
                    onClick = onConfigureWidget,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("内部設定", color = AccentCyan, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = onRemoveWidget,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("削除", color = Color(0xFFEF9A9A), fontSize = 13.sp)
                }
            }
        }

        if (homeWidgetId != -1) {
            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF14161B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = "配置エリア（縦位置）",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetVerticalPosition.values().forEach { pos ->
                            val selected = (homeWidgetVerticalPosition == pos)
                            val shortTitle = when (pos) {
                                WidgetVerticalPosition.TOP -> "上部"
                                WidgetVerticalPosition.CENTER -> "中央"
                                WidgetVerticalPosition.BOTTOM -> "下部"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AccentSage.copy(alpha = 0.24f) else Color(0xFF1D2028),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) AccentSage else Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { preferences.setHomeWidgetVerticalPosition(pos) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = shortTitle,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "水平揃え（横位置）",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetHorizontalAlignment.values().forEach { align ->
                            val selected = (homeWidgetHorizontalAlignment == align)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AccentCyan.copy(alpha = 0.2f) else Color(0xFF1D2028),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) AccentCyan else Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { preferences.setHomeWidgetHorizontalAlignment(align) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = align.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    NumericStepperRow(
                        title = "ウィジェット幅 (${homeWidgetWidthPercent}%)",
                        subtitle = "横幅の割合（40〜100%、5%刻み）",
                        valueText = "${homeWidgetWidthPercent}%",
                        onDecrement = { preferences.setHomeWidgetWidthPercent(homeWidgetWidthPercent - 5) },
                        onIncrement = { preferences.setHomeWidgetWidthPercent(homeWidgetWidthPercent + 5) }
                    )

                    NumericStepperRow(
                        title = "ウィジェット高さ (${homeWidgetHeightDp}dp)",
                        subtitle = "高さ調整（60〜520dp、10dp刻み）",
                        valueText = "${homeWidgetHeightDp}dp",
                        onDecrement = { preferences.setHomeWidgetHeightDp(homeWidgetHeightDp - 10) },
                        onIncrement = { preferences.setHomeWidgetHeightDp(homeWidgetHeightDp + 10) }
                    )

                    NumericStepperRow(
                        title = "上下位置の微調整 (${if (homeWidgetVerticalOffsetDp >= 0) "+$homeWidgetVerticalOffsetDp" else "$homeWidgetVerticalOffsetDp"}dp)",
                        subtitle = "縦位置の細かいオフセット（-120〜+200dp）",
                        valueText = "${homeWidgetVerticalOffsetDp}dp",
                        onDecrement = { preferences.setHomeWidgetVerticalOffsetDp(homeWidgetVerticalOffsetDp - 8) },
                        onIncrement = { preferences.setHomeWidgetVerticalOffsetDp(homeWidgetVerticalOffsetDp + 8) }
                    )

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    NumericStepperRow(
                        title = "背景カードの濃さ (${homeWidgetBgAlphaPercent}%)",
                        subtitle = "0%は完全透過、値を上げると半透明カードになります（0〜85%）",
                        valueText = "${homeWidgetBgAlphaPercent}%",
                        onDecrement = { preferences.setHomeWidgetBgAlphaPercent(homeWidgetBgAlphaPercent - 5) },
                        onIncrement = { preferences.setHomeWidgetBgAlphaPercent(homeWidgetBgAlphaPercent + 5) }
                    )

                    NumericStepperRow(
                        title = "角丸半径 (${homeWidgetCornerRadiusDp}dp)",
                        subtitle = "ウィジェット枠の角丸（0〜36dp）",
                        valueText = "${homeWidgetCornerRadiusDp}dp",
                        onDecrement = { preferences.setHomeWidgetCornerRadiusDp(homeWidgetCornerRadiusDp - 4) },
                        onIncrement = { preferences.setHomeWidgetCornerRadiusDp(homeWidgetCornerRadiusDp + 4) }
                    )

                    NumericStepperRow(
                        title = "内側余白 (${homeWidgetPaddingDp}dp)",
                        subtitle = "枠の内側の余白（0〜24dp）",
                        valueText = "${homeWidgetPaddingDp}dp",
                        onDecrement = { preferences.setHomeWidgetPaddingDp(homeWidgetPaddingDp - 2) },
                        onIncrement = { preferences.setHomeWidgetPaddingDp(homeWidgetPaddingDp + 2) }
                    )

                    CleanSwitchRow(
                        title = "ウィジェット内スクロール優先",
                        subtitle = "カレンダー予定やメモなどの縦スクロール時にホームのスワイプ誤爆を防ぎます",
                        checked = homeWidgetScrollableTouch,
                        onCheckedChange = { preferences.setHomeWidgetScrollableTouch(it) }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            preferences.resetHomeWidgetAppearance()
                            Toast.makeText(context, "ウィジェット見た目設定を標準に戻しました", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "ウィジェット見た目設定を標準に戻す",
                            fontSize = 12.sp,
                            color = AccentSage,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 4. 無操作時の半透明化（Idle Dimming）
        Text(
            text = "視覚ノイズ低減・省電力",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        CleanSwitchRow(
            title = "無操作時の自動フェード（刺激低減）",
            subtitle = "ホーム画面で${idleDimDelaySec}秒間操作がない場合、ウィジェットや時計を不透明度${idleDimAlphaPercent}%にフェードさせて視覚刺激を低減します",
            checked = idleDimEnabled,
            onCheckedChange = { preferences.setIdleDimEnabled(it) }
        )

        if (idleDimEnabled) {
            NumericStepperRow(
                title = "フェードまでの無操作秒数 (${idleDimDelaySec}秒)",
                subtitle = "2〜30秒（標準5秒）",
                valueText = "${idleDimDelaySec}秒",
                onDecrement = { preferences.setIdleDimDelaySec(idleDimDelaySec - 1) },
                onIncrement = { preferences.setIdleDimDelaySec(idleDimDelaySec + 1) }
            )

            NumericStepperRow(
                title = "フェード時の不透明度 (${idleDimAlphaPercent}%)",
                subtitle = "低いほど暗く控えめになります（5〜70%、標準24%）",
                valueText = "${idleDimAlphaPercent}%",
                onDecrement = { preferences.setIdleDimAlphaPercent(idleDimAlphaPercent - 5) },
                onIncrement = { preferences.setIdleDimAlphaPercent(idleDimAlphaPercent + 5) }
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // 5. 時計の表示位置
        Text(
            text = "内蔵時計の表示位置",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        ClockPosition.values().forEach { pos ->
            CleanRadioRow(
                title = pos.label,
                subtitle = pos.description,
                selected = (clockPosition == pos),
                onClick = { preferences.setClockPosition(pos) }
            )
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    if (showPinnedAppsDialog) {
        val selectableApps = remember(apps, pinnedHoneycombPackages, pinnedSearchQuery) {
            val base = apps.filter { !it.isHidden }
            val filtered = if (pinnedSearchQuery.isBlank()) {
                base
            } else {
                base.filter {
                    it.label.contains(pinnedSearchQuery, ignoreCase = true) ||
                        it.packageName.contains(pinnedSearchQuery, ignoreCase = true)
                }
            }
            filtered.sortedWith(
                compareByDescending<AppInfo> { it.packageName in pinnedHoneycombPackages }
                    .thenBy { it.label.lowercase() }
            )
        }

        AlertDialog(
            onDismissRequest = { showPinnedAppsDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = "タップ展開に固定するアプリ (${pinnedHoneycombPackages.size}/4)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "固定したアプリ（カメラ等）は常に内側アークの先頭に固定表示されます（最大4個）。",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pinnedSearchQuery,
                        onValueChange = { pinnedSearchQuery = it },
                        placeholder = { Text("アプリ名で絞り込み...", fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        selectableApps.forEach { app ->
                            val isPinned = app.packageName in pinnedHoneycombPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val ok = preferences.togglePinnedHoneycombPackage(app.packageName)
                                        if (!isPinned && !ok) {
                                            Toast.makeText(context, "固定できるのは最大4個までです", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isPinned,
                                    onCheckedChange = {
                                        val ok = preferences.togglePinnedHoneycombPackage(app.packageName)
                                        if (!isPinned && !ok) {
                                            Toast.makeText(context, "固定できるのは最大4個までです", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.4f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPinnedAppsDialog = false }) {
                    Text("完了", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (pinnedHoneycombPackages.isNotEmpty()) {
                    TextButton(onClick = { preferences.setPinnedHoneycombPackages(emptyList()) }) {
                        Text("すべて解除", color = Color(0xFFEF9A9A))
                    }
                }
            }
        )
    }
}

@Composable
private fun AppearanceSettingsView(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    onBack: () -> Unit
) {
    val displayMode by preferences.displayMode.collectAsState()
    val iconStyle by preferences.iconStyle.collectAsState()
    val scheduleStartHour by preferences.scheduleStartHour.collectAsState()
    val scheduleEndHour by preferences.scheduleEndHour.collectAsState()

    val previewApps = remember(apps) {
        apps.filter { !it.isHidden }.take(4)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "外観と省電力", onBack = onBack)

        Text(
            text = "アプリアイコンのカラー変換",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // 1. 実アプリのライブプレビューカード
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF101216),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "現在の適用イメージ",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AccentSage.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = iconStyle.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentSage,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (previewApps.isNotEmpty()) {
                        previewApps.forEach { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(64.dp)
                            ) {
                                val bmp = app.iconBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(HexagonShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(HexagonShape)
                                            .background(Color(0xFF282B33)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.label.take(1),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "アイコンスタイルをタップすると一覧・ハニカム全体へ即座に反映されます",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. 最上段：オリジナル（標準・カラー）フル幅カード
        val isOriginalSelected = (iconStyle == IconStyle.ORIGINAL)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isOriginalSelected) Color(0xFF1F242D) else Color(0xFF14161B),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (isOriginalSelected) 2.dp else 1.dp,
                    color = if (isOriginalSelected) AccentCyan else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable { preferences.setIconStyle(IconStyle.ORIGINAL) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // オリジナルを表すマルチカラー六角形バッジ
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(HexagonShape)
                        .background(Color(0xFF232732))
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), HexagonShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF5350)))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFFCA28)))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF66BB6A)))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF42A5F5)))
                        }
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = IconStyle.ORIGINAL.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "無変換",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = IconStyle.ORIGINAL.description,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        lineHeight = 16.sp
                    )
                }
                RadioButton(
                    selected = isOriginalSelected,
                    onClick = { preferences.setIconStyle(IconStyle.ORIGINAL) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = AccentCyan,
                        unselectedColor = Color.White.copy(alpha = 0.4f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Material You 単色トーン変換（視覚刺激の抑制）",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 3. 2列パレットカードグリッド（MONOCHROME〜ROSE の6スタイル）
        val materialStyles = IconStyle.values().filter { it != IconStyle.ORIGINAL }
        materialStyles.chunked(2).forEach { rowStyles ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowStyles.forEach { style ->
                    val isSelected = (iconStyle == style)
                    val bgColor = Color((0xFF000000L) or style.bgHex.toLong())
                    val fgColor = Color((0xFF000000L) or style.fgHex.toLong())
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) Color(0xFF1F242D) else Color(0xFF14161B),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 114.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) fgColor else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { preferences.setIconStyle(style) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(HexagonShape)
                                        .background(bgColor)
                                        .border(1.dp, fgColor.copy(alpha = 0.55f), HexagonShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(HexagonShape)
                                            .background(fgColor)
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = fgColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "適用中",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fgColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = style.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = style.description,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.55f),
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "背景・OLED省電力モード",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        DisplayMode.values().forEach { mode ->
            val dynamicSubtitle = if (mode == DisplayMode.AUTO_SCHEDULE) {
                "${scheduleStartHour}:00〜${scheduleEndHour}:00 は有機ELの画素を消灯する完全黒モードへ自動切替"
            } else {
                mode.description
            }
            CleanRadioRow(
                title = mode.label,
                subtitle = dynamicSubtitle,
                selected = (displayMode == mode),
                onClick = { preferences.setDisplayMode(mode) }
            )
        }

        if (displayMode == DisplayMode.AUTO_SCHEDULE) {
            Spacer(modifier = Modifier.height(6.dp))
            NumericStepperRow(
                title = "完全黒モード開始時刻 (${scheduleStartHour}:00)",
                subtitle = "夜間の自動切り替えを開始する時刻（0〜23時）",
                valueText = "${scheduleStartHour}:00",
                onDecrement = { preferences.setScheduleStartHour(scheduleStartHour - 1) },
                onIncrement = { preferences.setScheduleStartHour(scheduleStartHour + 1) }
            )
            NumericStepperRow(
                title = "完全黒モード終了時刻 (${scheduleEndHour}:00)",
                subtitle = "翌朝に壁紙表示へ戻す時刻（0〜23時）",
                valueText = "${scheduleEndHour}:00",
                onDecrement = { preferences.setScheduleEndHour(scheduleEndHour - 1) },
                onIncrement = { preferences.setScheduleEndHour(scheduleEndHour + 1) }
            )
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}

@Composable
private fun GestureSettingsView(
    preferences: LauncherPreferences,
    onBack: () -> Unit
) {
    val handedness by preferences.handedness.collectAsState()
    val settingsButtonAction by preferences.settingsButtonAction.collectAsState()
    val swipeUpDrawer by preferences.gestureSwipeUpDrawer.collectAsState()
    val swipeDownSearch by preferences.gestureSwipeDownSearch.collectAsState()
    val swipeDownCloseDrawer by preferences.gestureSwipeDownCloseDrawer.collectAsState()
    val doubleTapTrueBlack by preferences.gestureDoubleTapTrueBlack.collectAsState()
    val swipeThresholdDp by preferences.swipeThresholdDp.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "ジェスチャーと片手操作", onBack = onBack)

        Text(
            text = "ジェスチャー動作の有効 / 無効",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        CleanSwitchRow(
            title = "ホーム画面で上スワイプ",
            subtitle = "下から上へのスワイプでアプリドロワーを展開します",
            checked = swipeUpDrawer,
            onCheckedChange = { preferences.setGestureSwipeUpDrawer(it) }
        )
        CleanSwitchRow(
            title = "ホーム画面で下スワイプ",
            subtitle = "上から下へのスワイプでクイック検索画面を展開します",
            checked = swipeDownSearch,
            onCheckedChange = { preferences.setGestureSwipeDownSearch(it) }
        )
        CleanSwitchRow(
            title = "ドロワー画面で下スワイプ",
            subtitle = "ドロワー初期位置から下へスワイプしてホーム画面へ戻ります",
            checked = swipeDownCloseDrawer,
            onCheckedChange = { preferences.setGestureSwipeDownCloseDrawer(it) }
        )
        CleanSwitchRow(
            title = "ホーム画面のダブルタップ",
            subtitle = "空白領域のダブルタップで壁紙表示と True Black 省電力モードを切り替えます",
            checked = doubleTapTrueBlack,
            onCheckedChange = { preferences.setGestureDoubleTapTrueBlack(it) }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "スワイプ感度の調整",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        NumericStepperRow(
            title = "スワイプ感度・発火距離 (${swipeThresholdDp}dp)",
            subtitle = "値が小さいほど軽いスワイプで反応します（16〜72dp、標準32dp）",
            valueText = "${swipeThresholdDp}dp",
            onDecrement = { preferences.setSwipeThresholdDp(swipeThresholdDp - 4) },
            onIncrement = { preferences.setSwipeThresholdDp(swipeThresholdDp + 4) }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 14.dp)
        )

        Text(
            text = "利き手優先配置",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Handedness.values().forEach { hand ->
            CleanRadioRow(
                title = hand.label,
                subtitle = hand.description,
                selected = (handedness == hand),
                onClick = { preferences.setHandedness(hand) }
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 14.dp)
        )

        Text(
            text = "設定（歯車）ボタンの起動先",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        SettingsButtonAction.values().forEach { action ->
            CleanRadioRow(
                title = action.label,
                subtitle = action.description,
                selected = (settingsButtonAction == action),
                onClick = { preferences.setSettingsButtonAction(action) }
            )
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}

@Composable
private fun BackupSettingsView(
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    onResetUsageHistory: () -> Unit,
    onUnhideAllApps: () -> Unit,
    onRefreshApps: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var includeLearningData by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorMessage by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = preferences.exportBackupJson(
                    includeLearningData = includeLearningData,
                    appRepository = appRepository
                )
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(json.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                }
                statusMessage = "バックアップファイルを保存しました"
                isErrorMessage = false
                Toast.makeText(context, "バックアップファイルを保存しました", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                statusMessage = "ファイルの保存に失敗しました: ${e.message}"
                isErrorMessage = true
                Toast.makeText(context, "ファイルの保存に失敗しました", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
                if (jsonString.isNullOrBlank()) {
                    statusMessage = "選択されたファイルが空です"
                    isErrorMessage = true
                    Toast.makeText(context, "選択されたファイルが空です", Toast.LENGTH_SHORT).show()
                } else {
                    pendingRestoreJson = jsonString
                }
            } catch (e: Exception) {
                statusMessage = "ファイルの読み込みに失敗しました: ${e.message}"
                isErrorMessage = true
                Toast.makeText(context, "ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "データ管理とバックアップ", onBack = onBack)

        Text(
            text = "設定と学習データの引き継ぎ（機種変更・バックアップ）",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // 学習データ含有トグル（デフォルトON）
        CleanSwitchRow(
            title = "学習データ（アプリ利用頻度・時間帯スコア）も含める",
            subtitle = "機種変更時にこれまでの利用習慣や自動配置スコアを丸ごと引き継ぎます",
            checked = includeLearningData,
            onCheckedChange = { includeLearningData = it }
        )

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // 1. ファイルに保存（エクスポート - SAF CreateDocument）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    try {
                        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                        val defaultFileName = "adhd_launcher_backup_$timestamp.json"
                        exportFileLauncher.launch(defaultFileName)
                    } catch (e: Exception) {
                        statusMessage = "ファイル保存画面を開けませんでした: ${e.message}"
                        isErrorMessage = true
                    }
                }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = null,
                tint = AccentSage,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "ファイルに保存（エクスポート）",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "端末内のフォルダやGoogleドライブへJSONバックアップファイルを保存します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 2. バックアップファイルを共有（Share Sheet / Quick Share）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    try {
                        val json = preferences.exportBackupJson(
                            includeLearningData = includeLearningData,
                            appRepository = appRepository
                        )
                        val backupDir = File(context.cacheDir, "backups")
                        if (!backupDir.exists()) {
                            backupDir.mkdirs()
                        }
                        val backupFile = File(backupDir, "adhd_launcher_backup.json")
                        backupFile.writeText(json, Charsets.UTF_8)

                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            backupFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "バックアップを共有")
                        )
                        statusMessage = "共有シートを開きました"
                        isErrorMessage = false
                    } catch (e: Exception) {
                        statusMessage = "バックアップの共有に失敗しました: ${e.message}"
                        isErrorMessage = true
                    }
                }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "バックアップファイルを共有",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "Quick Share やクラウドアプリ経由で新しい端末へ直接送信します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 3. ファイルから復元（インポート - SAF OpenDocument）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    try {
                        importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    } catch (e: Exception) {
                        statusMessage = "ファイル選択画面を開けませんでした: ${e.message}"
                        isErrorMessage = true
                    }
                }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FileUpload,
                contentDescription = null,
                tint = AccentSage,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "ファイルから復元（インポート）",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "保存したJSONバックアップファイルを選択して設定と学習データを復元します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 4. クリップボードにコピー
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    try {
                        val json = preferences.exportBackupJson(
                            includeLearningData = includeLearningData,
                            appRepository = appRepository
                        )
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("adhd_launcher_backup", json)
                        clipboard.setPrimaryClip(clip)
                        statusMessage = "現在のバックアップデータをクリップボードにコピーしました"
                        isErrorMessage = false
                        Toast.makeText(context, "クリップボードにコピーしました", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        statusMessage = "バックアップに失敗しました: ${e.message}"
                        isErrorMessage = true
                    }
                }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "現在の設定をクリップボードにコピー",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "ランチャーの設定（および選択時は学習データ）をJSON形式でコピーします",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 5. クリップボードから復元
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    try {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = clipboard.primaryClip
                        val jsonString = clip?.getItemAt(0)?.text?.toString()
                        if (jsonString.isNullOrBlank()) {
                            statusMessage = "クリップボードが空か、有効なテキストではありません"
                            isErrorMessage = true
                            Toast.makeText(context, "クリップボードが空です", Toast.LENGTH_SHORT).show()
                        } else {
                            pendingRestoreJson = jsonString
                        }
                    } catch (e: Exception) {
                        statusMessage = "復元エラー: ${e.message}"
                        isErrorMessage = true
                    }
                }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ContentPaste,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "クリップボードから設定を復元",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "クリップボードのJSONバックアップ（v1/v2両対応）を読み込んで復元します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        Text(
            text = "リセット・初期化",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onUnhideAllApps()
                    statusMessage = "非表示にしたすべてのアプリを再表示しました"
                    isErrorMessage = false
                }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "非表示アプリをすべて元に戻す",
                    fontSize = 16.sp,
                    color = Color.White
                )
                Text(
                    text = "ドロワーの長押しメニュー等で隠したアプリをすべて復元します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onResetUsageHistory()
                    statusMessage = "アプリ起動回数履歴とカスタム分類をリセットしました"
                    isErrorMessage = false
                }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "アプリ利用頻度カウント・分類をリセット",
                    fontSize = 16.sp,
                    color = Color.White
                )
                Text(
                    text = "ランチャー内で学習した起動回数と手動カテゴリ変更を初期化します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    preferences.resetAllSettings()
                    statusMessage = "すべての設定を初期値に戻しました"
                    isErrorMessage = false
                }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ランチャー設定を初期値に戻す",
                    fontSize = 16.sp,
                    color = Color(0xFFFF8A80)
                )
                Text(
                    text = "時計位置・ドロワー設定・検索ページ設定をすべてデフォルトへ戻します",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        }

        statusMessage?.let { msg ->
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isErrorMessage) Color(0xFF331414) else Color(0xFF142B1A),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    fontSize = 13.sp,
                    color = if (isErrorMessage) Color(0xFFFF8A80) else Color(0xFF81C784),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    // 復元前の確認ダイアログ
    pendingRestoreJson?.let { jsonToRestore ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = "バックアップから復元しますか？",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "現在の設定（およびバックアップに含まれる場合は学習データ）は、バックアップの内容で完全に置き換わります。よろしいですか？",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreJson = null
                        val result = preferences.importBackupJson(jsonToRestore, appRepository)
                        if (result.success) {
                            onRefreshApps()
                            val msg = "設定 ${result.prefsCount}件・学習データ ${result.usageCount}件を復元しました"
                            statusMessage = msg
                            isErrorMessage = false
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        } else {
                            statusMessage = "有効な設定データが見つかりませんでした"
                            isErrorMessage = true
                            Toast.makeText(context, "設定の復元に失敗しました", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("復元する", color = AccentSage, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text("キャンセル", color = Color.White.copy(alpha = 0.6f))
                }
            }
        )
    }
}

@Composable
private fun AppInfoSettingsView(
    preferences: LauncherPreferences,
    updateManager: UpdateManager,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateStatus by updateManager.status.collectAsState()
    val customBackronym by preferences.customBackronym.collectAsState()
    var showSupportPlaceholderDialog by remember { mutableStateOf(false) }
    var showBackronymDialog by remember { mutableStateOf(false) }
    var editingBackronym by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader(title = "アプリ情報とアップデート", onBack = onBack)

        // バージョン情報カード
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14161B),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AccentSage,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "ADHD Launcher Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "ADHD Launcher",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = customBackronym,
                    fontSize = 12.sp,
                    color = AccentSage,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "バージョン ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "固定署名リリース版 (Signature Invariant: OK)",
                    fontSize = 11.sp,
                    color = AccentCyan.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // バクロニム（正式名称・副題）の変更行
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF14161B),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    editingBackronym = customBackronym
                    showBackronymDialog = true
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = AccentSage,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "バクロニム（副題）の変更",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = customBackronym,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.4f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "アップデート状況",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF14161B),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                when (val status = updateStatus) {
                    is UpdateStatus.Idle -> {
                        Text(
                            text = "最新バージョンの自動確認または手動確認が可能です",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                    is UpdateStatus.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AccentCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "GitHub Releases を確認中...",
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }
                    is UpdateStatus.UpToDate -> {
                        Text(
                            text = "✓ お使いの ADHD Launcher は最新版です",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF81C784)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "現在のバージョン: v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                    is UpdateStatus.UpdateAvailable -> {
                        Text(
                            text = "新しいバージョンが利用可能です！",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentSage
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "最新版: ${status.latestVersion} (現在: v${BuildConfig.VERSION_NAME})",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        if (status.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E2026),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = status.releaseNotes,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    val downloaded = updateManager.downloadApk(status.downloadUrl)
                                    if (downloaded != null) {
                                        updateManager.installApk(context, downloaded)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentSage,
                                contentColor = Color(0xFF14161B)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ダウンロードして更新", fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateStatus.Downloading -> {
                        Text(
                            text = "APK をダウンロード中... (${(status.progress * 100).toInt()}%)",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { status.progress },
                            color = AccentSage,
                            trackColor = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is UpdateStatus.Downloaded -> {
                        Text(
                            text = "✓ ダウンロードが完了しました",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF81C784)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                updateManager.installApk(context, status.apkFile)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentSage,
                                contentColor = Color(0xFF14161B)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("今すぐインストール", fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateStatus.Error -> {
                        Text(
                            text = status.message,
                            fontSize = 13.sp,
                            color = Color(0xFFFF8A80)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                scope.launch {
                    updateManager.checkForUpdates(force = true)
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1E212A),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("最新版を確認", fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(22.dp))

        // オープンソースと開発支援（寄付・サポート枠 / GitHub / Issues）
        Text(
            text = "オープンソースと開発支援",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AccentCyan,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF14161B),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                // Item 1: 開発者を支援する（寄付・サポート枠）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showSupportPlaceholderDialog = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = AccentSage,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "開発者を支援する（寄付・サポート枠）",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Text(
                                text = "継続的な開発を応援する（詳細リンク準備中）",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Item 2: ソースコード (GitHub)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/asamacat/ADHDLauncher"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {}
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "ソースコード (GitHub)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Text(
                                text = "asamacat/ADHDLauncher",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMade,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Item 3: 不具合報告・機能要望 (Issues)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/asamacat/ADHDLauncher/issues"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {}
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "不具合報告・機能要望 (Issues)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Text(
                                text = "バグ報告や改善アイデアを投稿する",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMade,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // プライバシー・Zero Tracking 保証カード
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF101216),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "プライバシーポリシー（Zero-Tracking 原則）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "※ADHD Launcher は公開 GitHub Releases のメタデータのみを取得します。端末識別子、位置情報、アプリ利用履歴等のテレメトリ・個人情報は外部サーバへ一切送信されません。",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    if (showSupportPlaceholderDialog) {
        AlertDialog(
            onDismissRequest = { showSupportPlaceholderDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = "開発者への支援・サポートについて",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "ADHD Launcher をご利用いただきありがとうございます。\nGitHub Sponsors 等の寄付・サポート窓口は現在準備中です。今後のアップデートにてご案内いたします。",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupportPlaceholderDialog = false }) {
                    Text("閉じる", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showBackronymDialog) {
        AlertDialog(
            onDismissRequest = { showBackronymDialog = false },
            containerColor = Color(0xFF1A1B20),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = "バクロニム（副題）の変更",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "「ADHD」に込める意味（副題）を自由に変更できます。設定画面のヘッダーに表示されます。",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "プリセットから選択",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LauncherPreferences.BACKRONYM_PRESETS.forEach { preset ->
                        val isCurrent = (editingBackronym.trim() == preset)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) AccentSage.copy(alpha = 0.25f) else Color(0xFF252730),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { editingBackronym = preset }
                        ) {
                            Text(
                                text = preset,
                                fontSize = 12.sp,
                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editingBackronym,
                        onValueChange = { editingBackronym = it },
                        label = { Text("カスタム表記", fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedLabelColor = AccentCyan,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        preferences.setCustomBackronym(editingBackronym)
                        showBackronymDialog = false
                        Toast.makeText(context, "バクロニムを更新しました", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("保存", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            editingBackronym = LauncherPreferences.DEFAULT_BACKRONYM
                        }
                    ) {
                        Text("標準に戻す", color = AccentSage)
                    }
                    TextButton(onClick = { showBackronymDialog = false }) {
                        Text("キャンセル", color = Color.White.copy(alpha = 0.6f))
                    }
                }
            }
        )
    }
}

@Composable
private fun SubPageHeader(
    title: String,
    onBack: () -> Unit,
    onOpenAppearance: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "戻る",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        if (onOpenAppearance != null) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1C1D22),
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAppearance)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "外観",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubPageNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                color = Color.White
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun IconSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    color = Color.White
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.55f),
                        lineHeight = 18.sp
                    )
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF2979FF)
            )
        )
    }
}

@Composable
private fun CleanSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                color = Color.White
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.55f),
                    lineHeight = 18.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF2979FF)
            )
        )
    }
}

@Composable
private fun CleanRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = Color(0xFF2979FF),
                unselectedColor = Color.White.copy(alpha = 0.5f)
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontSize = 16.sp,
                color = Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun NumericStepperRow(
    title: String,
    subtitle: String? = null,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.55f),
                    lineHeight = 16.sp
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1C1D22),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDecrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "減らす",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = valueText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1C1D22),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onIncrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "増やす",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
