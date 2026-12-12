package com.example.adhdlauncher.data

import android.content.Context
import android.content.SharedPreferences
import com.example.adhdlauncher.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class BackupRestoreResult(
    val success: Boolean,
    val prefsCount: Int,
    val usageCount: Int,
    val hasLearningData: Boolean
)

enum class DisplayMode(val label: String, val description: String) {
    AUTO_SCHEDULE("時間帯スケジュール", "22:00〜7:00 は有機ELの画素を消灯する完全黒モードへ自動切替"),
    WALLPAPER("常時壁紙を表示", "設定した壁紙を常に透過表示"),
    TRUE_BLACK("常時 True Black", "常時完全黒（#000000）で省電力・視覚刺激を最小化")
}

enum class Handedness(val label: String, val description: String) {
    RIGHT("右利き", "親指の届きやすい画面右下から優先してアプリを配置"),
    LEFT("左利き", "親指の届きやすい画面左下から優先してアプリを配置")
}

enum class ClockPosition(val label: String, val description: String) {
    TOP_LARGE("画面上部に大きく表示（標準）", "視認性に優れた大型ミニマル時計"),
    BOTTOM_COMPACT("画面下部に寄せて表示", "目線や親指の近くに時間と日付を配置"),
    HIDDEN("非表示（ウィジェット優先）", "内蔵時計を隠し、KWGT等の外部ウィジェットのみを表示")
}

enum class DrawerSortOrder(val label: String) {
    USAGE_FREQUENCY("利用頻度順（よく使うアプリ優先）"),
    ALPHABETICAL("名前順（50音・ABC順）")
}

enum class DrawerDefaultTab(val label: String, val description: String) {
    RECENT_FREQUENT("よく使う", "利用頻度・直近起動の上位20件を最速表示します"),
    FAVORITES("お気に入り", "ドロワー長押しで登録したお気に入りアプリだけを表示します"),
    ALL("すべて", "インストール済みの全アプリ一覧を最初から表示します")
}

enum class SettingsButtonAction(val label: String, val description: String) {
    LAUNCHER_SETTINGS("ランチャー設定（標準）", "歯車ボタンで ADHD Launcher の設定を開きます"),
    ANDROID_SETTINGS("Android OS 設定", "歯車ボタンで端末の設定を開きます（長押しでランチャー設定）")
}

enum class SearchProvider(val label: String, val queryUrlPrefix: String) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    YAHOO_JP("Yahoo! JAPAN", "https://search.yahoo.co.jp/search?p=")
}

enum class AiProviderType(val label: String, val defaultEndpoint: String, val defaultModel: String) {
    GEMINI("Google Gemini API", "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash"),
    OPENAI_COMPATIBLE("OpenAI互換 / Jev API", "https://api.openai.com/v1", "gpt-4o-mini")
}

enum class DiscoverMode(val label: String, val description: String) {
    GOOGLE_APP("Google Discover（Googleアプリ連携）", "ホーム画面の右スワイプでGoogleアプリのフィードを起動"),
    AI_MINIMAL_FEED("ADHD低刺激フィード（準備中）", "広告やゴシップを排除した黒背景の要約フィード"),
    OFF("オフ", "ホーム画面の横スワイプフィードを無効化")
}

enum class IconStyle(
    val label: String,
    val shortLabel: String,
    val description: String,
    val bgHex: Int,
    val fgHex: Int
) {
    ORIGINAL(
        "オリジナル（標準・カラー）",
        "オリジナル",
        "各アプリ本来のカラフルなアイコンをそのまま表示します",
        0x000000,
        0xFFFFFF
    ),
    MONOCHROME(
        "モノクローム（無彩色）",
        "モノクロ",
        "白黒・グレー単色に統一し、色彩による視覚刺激を最小化",
        0x1E1F22,
        0xE2E4E8
    ),
    MATERIAL_SAGE(
        "セージグリーン",
        "セージ",
        "落ち着いたセージグリーンで視覚的な緊張をほぐす",
        0x232B22,
        0xB8CCAE
    ),
    MATERIAL_CYAN(
        "シアンブルー",
        "シアン",
        "知的なシアンブルーで頭を冷静にクールダウン",
        0x182430,
        0x90CAF9
    ),
    MATERIAL_LAVENDER(
        "ラベンダー",
        "ラベンダー",
        "やわらかなラベンダーで不安感や焦りを和らげる",
        0x252030,
        0xCEB8F5
    ),
    MATERIAL_AMBER(
        "ウォームアンバー",
        "アンバー",
        "夜間でも目に優しい暖色アンバーで休息を促す",
        0x2E2418,
        0xF5CBA7
    ),
    MATERIAL_ROSE(
        "ダスティローズ",
        "ローズ",
        "彩度を抑えたスモーキーローズで穏やかな画面に",
        0x2E1E22,
        0xF2B8C6
    )
}

enum class WidgetVerticalPosition(val label: String, val description: String) {
    TOP("上部（時計の下）", "画面上部の時計エリア直下に配置"),
    CENTER("中央エリア", "ホーム画面の中央付近に配置"),
    BOTTOM("下部（目的メモ・検索バーの上）", "親指が届きやすい画面下部エリアに配置")
}

enum class WidgetHorizontalAlignment(val label: String) {
    START("左寄せ"),
    CENTER("中央揃え"),
    END("右寄せ")
}

class LauncherPreferences(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences("adhd_launcher_prefs", Context.MODE_PRIVATE)
    )

    private val _anchorText = MutableStateFlow(prefs.getString(KEY_ANCHOR_TEXT, "") ?: "")
    val anchorText: StateFlow<String> = _anchorText.asStateFlow()

    private val _displayMode = MutableStateFlow(
        runCatching {
            DisplayMode.valueOf(prefs.getString(KEY_DISPLAY_MODE, DisplayMode.AUTO_SCHEDULE.name) ?: DisplayMode.AUTO_SCHEDULE.name)
        }.getOrDefault(DisplayMode.AUTO_SCHEDULE)
    )
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    private val _handedness = MutableStateFlow(
        runCatching {
            Handedness.valueOf(prefs.getString(KEY_HANDEDNESS, Handedness.RIGHT.name) ?: Handedness.RIGHT.name)
        }.getOrDefault(Handedness.RIGHT)
    )
    val handedness: StateFlow<Handedness> = _handedness.asStateFlow()

    private val _clockPosition = MutableStateFlow(
        runCatching {
            ClockPosition.valueOf(prefs.getString(KEY_CLOCK_POSITION, ClockPosition.TOP_LARGE.name) ?: ClockPosition.TOP_LARGE.name)
        }.getOrDefault(ClockPosition.TOP_LARGE)
    )
    val clockPosition: StateFlow<ClockPosition> = _clockPosition.asStateFlow()

    private val _autoOpenKeyboard = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_OPEN_KEYBOARD, false)
    )
    val autoOpenKeyboard: StateFlow<Boolean> = _autoOpenKeyboard.asStateFlow()

    private val _showCategoryBar = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_CATEGORY_BAR, true)
    )
    val showCategoryBar: StateFlow<Boolean> = _showCategoryBar.asStateFlow()

    private val _moveIconsDown = MutableStateFlow(
        prefs.getBoolean(KEY_MOVE_ICONS_DOWN, true)
    )
    val moveIconsDown: StateFlow<Boolean> = _moveIconsDown.asStateFlow()

    private val _stackFromBottom = MutableStateFlow(
        prefs.getBoolean(KEY_STACK_FROM_BOTTOM, true)
    )
    val stackFromBottom: StateFlow<Boolean> = _stackFromBottom.asStateFlow()

    private val _closeDrawerOnLaunch = MutableStateFlow(
        prefs.getBoolean(KEY_CLOSE_DRAWER_ON_LAUNCH, true)
    )
    val closeDrawerOnLaunch: StateFlow<Boolean> = _closeDrawerOnLaunch.asStateFlow()

    private val _drawerSortOrder = MutableStateFlow(
        runCatching {
            DrawerSortOrder.valueOf(
                prefs.getString(KEY_DRAWER_SORT_ORDER, DrawerSortOrder.USAGE_FREQUENCY.name)
                    ?: DrawerSortOrder.USAGE_FREQUENCY.name
            )
        }.getOrDefault(DrawerSortOrder.USAGE_FREQUENCY)
    )
    val drawerSortOrder: StateFlow<DrawerSortOrder> = _drawerSortOrder.asStateFlow()

    private val _drawerColumns = MutableStateFlow(
        prefs.getInt(KEY_DRAWER_COLUMNS, 4)
    )
    val drawerColumns: StateFlow<Int> = _drawerColumns.asStateFlow()

    // --- 検索ページ設定（下スワイプ検索画面） ---
    private val _searchProvider = MutableStateFlow(
        runCatching {
            SearchProvider.valueOf(
                prefs.getString(KEY_SEARCH_PROVIDER, SearchProvider.GOOGLE.name)
                    ?: SearchProvider.GOOGLE.name
            )
        }.getOrDefault(SearchProvider.GOOGLE)
    )
    val searchProvider: StateFlow<SearchProvider> = _searchProvider.asStateFlow()

    private val _searchIncludeHiddenApps = MutableStateFlow(
        prefs.getBoolean(KEY_SEARCH_INCLUDE_HIDDEN, false)
    )
    val searchIncludeHiddenApps: StateFlow<Boolean> = _searchIncludeHiddenApps.asStateFlow()

    private val _searchStartAppsCount = MutableStateFlow(
        prefs.getInt(KEY_SEARCH_START_APPS_COUNT, 4)
    )
    val searchStartAppsCount: StateFlow<Int> = _searchStartAppsCount.asStateFlow()

    private val _searchWebSuggest = MutableStateFlow(
        prefs.getBoolean(KEY_SEARCH_WEB_SUGGEST, true)
    )
    val searchWebSuggest: StateFlow<Boolean> = _searchWebSuggest.asStateFlow()

    private val _searchPlayStore = MutableStateFlow(
        prefs.getBoolean(KEY_SEARCH_PLAY_STORE, true)
    )
    val searchPlayStore: StateFlow<Boolean> = _searchPlayStore.asStateFlow()

    // --- ジェスチャー個別 ON/OFF 設定 ---
    private val _gestureSwipeUpDrawer = MutableStateFlow(
        prefs.getBoolean(KEY_GESTURE_SWIPE_UP_DRAWER, true)
    )
    val gestureSwipeUpDrawer: StateFlow<Boolean> = _gestureSwipeUpDrawer.asStateFlow()

    private val _gestureSwipeDownSearch = MutableStateFlow(
        prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_SEARCH, true)
    )
    val gestureSwipeDownSearch: StateFlow<Boolean> = _gestureSwipeDownSearch.asStateFlow()

    private val _gestureSwipeDownCloseDrawer = MutableStateFlow(
        prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_CLOSE_DRAWER, true)
    )
    val gestureSwipeDownCloseDrawer: StateFlow<Boolean> = _gestureSwipeDownCloseDrawer.asStateFlow()

    private val _gestureDoubleTapTrueBlack = MutableStateFlow(
        prefs.getBoolean(KEY_GESTURE_DOUBLE_TAP_TRUE_BLACK, true)
    )
    val gestureDoubleTapTrueBlack: StateFlow<Boolean> = _gestureDoubleTapTrueBlack.asStateFlow()

    // --- Google Discover & AI API 連携（設定枠） ---
    private val _discoverMode = MutableStateFlow(
        runCatching {
            DiscoverMode.valueOf(
                prefs.getString(KEY_DISCOVER_MODE, DiscoverMode.GOOGLE_APP.name)
                    ?: DiscoverMode.GOOGLE_APP.name
            )
        }.getOrDefault(DiscoverMode.GOOGLE_APP)
    )
    val discoverMode: StateFlow<DiscoverMode> = _discoverMode.asStateFlow()

    private val _aiProviderType = MutableStateFlow(
        runCatching {
            AiProviderType.valueOf(
                prefs.getString(KEY_AI_PROVIDER_TYPE, AiProviderType.GEMINI.name)
                    ?: AiProviderType.GEMINI.name
            )
        }.getOrDefault(AiProviderType.GEMINI)
    )
    val aiProviderType: StateFlow<AiProviderType> = _aiProviderType.asStateFlow()

    private val _aiApiKey = MutableStateFlow(prefs.getString(KEY_AI_API_KEY, "") ?: "")
    val aiApiKey: StateFlow<String> = _aiApiKey.asStateFlow()

    private val _aiBaseUrl = MutableStateFlow(
        prefs.getString(KEY_AI_BASE_URL, AiProviderType.GEMINI.defaultEndpoint)
            ?: AiProviderType.GEMINI.defaultEndpoint
    )
    val aiBaseUrl: StateFlow<String> = _aiBaseUrl.asStateFlow()

    private val _aiModelName = MutableStateFlow(
        prefs.getString(KEY_AI_MODEL_NAME, AiProviderType.GEMINI.defaultModel)
            ?: AiProviderType.GEMINI.defaultModel
    )
    val aiModelName: StateFlow<String> = _aiModelName.asStateFlow()

    private val _aiAutoCategorizeEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_AI_AUTO_CATEGORIZE, true)
    )
    val aiAutoCategorizeEnabled: StateFlow<Boolean> = _aiAutoCategorizeEnabled.asStateFlow()

    private val _aiQuickAnswerEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_AI_QUICK_ANSWER, true)
    )
    val aiQuickAnswerEnabled: StateFlow<Boolean> = _aiQuickAnswerEnabled.asStateFlow()

    // --- カテゴリ管理（カスタム名称・表示ON/OFF・カスタム順序） ---
    private val _categoryCustomNames = MutableStateFlow(loadCategoryCustomNames())
    val categoryCustomNames: StateFlow<Map<AppCategory, String>> = _categoryCustomNames.asStateFlow()

    private val _hiddenCategories = MutableStateFlow(loadHiddenCategories())
    val hiddenCategories: StateFlow<Set<AppCategory>> = _hiddenCategories.asStateFlow()

    private val _categoryOrder = MutableStateFlow(loadCategoryOrder())
    val categoryOrder: StateFlow<List<AppCategory>> = _categoryOrder.asStateFlow()

    // --- 動的ハニカム（画面タップ展開）& Material You アイコン変換 & ウィジェット・自動ディム ---
    private val _honeycombEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_HONEYCOMB_ENABLED, true)
    )
    val honeycombEnabled: StateFlow<Boolean> = _honeycombEnabled.asStateFlow()

    private val _honeycombAppCount = MutableStateFlow(
        prefs.getInt(KEY_HONEYCOMB_APP_COUNT, 7).coerceIn(3, 12)
    )
    val honeycombAppCount: StateFlow<Int> = _honeycombAppCount.asStateFlow()

    private val _iconStyle = MutableStateFlow(
        runCatching {
            IconStyle.valueOf(
                prefs.getString(KEY_ICON_STYLE, IconStyle.MONOCHROME.name)
                    ?: IconStyle.MONOCHROME.name
            )
        }.getOrDefault(IconStyle.MONOCHROME)
    )
    val iconStyle: StateFlow<IconStyle> = _iconStyle.asStateFlow()

    private val _homeWidgetId = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_ID, -1)
    )
    val homeWidgetId: StateFlow<Int> = _homeWidgetId.asStateFlow()

    private val _homeWidgetHeightDp = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_HEIGHT_DP, 160).coerceIn(60, 520)
    )
    val homeWidgetHeightDp: StateFlow<Int> = _homeWidgetHeightDp.asStateFlow()

    private val _showAnchorMemo = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_ANCHOR_MEMO, true)
    )
    val showAnchorMemo: StateFlow<Boolean> = _showAnchorMemo.asStateFlow()

    private val _showProactiveGlance = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_PROACTIVE_GLANCE, true)
    )
    val showProactiveGlance: StateFlow<Boolean> = _showProactiveGlance.asStateFlow()

    private val _glanceEnvTriggersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_GLANCE_ENV_TRIGGERS_ENABLED, true)
    )
    val glanceEnvTriggersEnabled: StateFlow<Boolean> = _glanceEnvTriggersEnabled.asStateFlow()

    private val _glanceCalendarEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_GLANCE_CALENDAR_ENABLED, false)
    )
    val glanceCalendarEnabled: StateFlow<Boolean> = _glanceCalendarEnabled.asStateFlow()

    private val _glanceCountdownEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_GLANCE_COUNTDOWN_ENABLED, true)
    )
    val glanceCountdownEnabled: StateFlow<Boolean> = _glanceCountdownEnabled.asStateFlow()

    private val _glanceOveruseEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_GLANCE_OVERUSE_ENABLED, true)
    )
    val glanceOveruseEnabled: StateFlow<Boolean> = _glanceOveruseEnabled.asStateFlow()

    private val _glanceTransitionEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_GLANCE_TRANSITION_ENABLED, true)
    )
    val glanceTransitionEnabled: StateFlow<Boolean> = _glanceTransitionEnabled.asStateFlow()

    private val _transitionWindowMinutes = MutableStateFlow(
        prefs.getInt(KEY_TRANSITION_WINDOW_MINUTES, 30).coerceIn(5, 120)
    )
    val transitionWindowMinutes: StateFlow<Int> = _transitionWindowMinutes.asStateFlow()

    private val _calendarLookaheadMinutes = MutableStateFlow(
        prefs.getInt(KEY_CALENDAR_LOOKAHEAD_MINUTES, 120).coerceIn(15, 480)
    )
    val calendarLookaheadMinutes: StateFlow<Int> = _calendarLookaheadMinutes.asStateFlow()

    private val _countdownThresholdMinutes = MutableStateFlow(
        prefs.getInt(KEY_COUNTDOWN_THRESHOLD_MINUTES, 30).coerceIn(5, 120)
    )
    val countdownThresholdMinutes: StateFlow<Int> = _countdownThresholdMinutes.asStateFlow()

    private val _overuseThresholdMinutes = MutableStateFlow(
        prefs.getInt(KEY_OVERUSE_THRESHOLD_MINUTES, 45).coerceIn(10, 240)
    )
    val overuseThresholdMinutes: StateFlow<Int> = _overuseThresholdMinutes.asStateFlow()

    private val _homeWifiSsid = MutableStateFlow(
        prefs.getString(KEY_HOME_WIFI_SSID, "") ?: ""
    )
    val homeWifiSsid: StateFlow<String> = _homeWifiSsid.asStateFlow()

    private val _drawerDefaultTab = MutableStateFlow(
        runCatching {
            DrawerDefaultTab.valueOf(
                prefs.getString(KEY_DRAWER_DEFAULT_TAB, DrawerDefaultTab.RECENT_FREQUENT.name)
                    ?: DrawerDefaultTab.RECENT_FREQUENT.name
            )
        }.getOrDefault(DrawerDefaultTab.RECENT_FREQUENT)
    )
    val drawerDefaultTab: StateFlow<DrawerDefaultTab> = _drawerDefaultTab.asStateFlow()

    private val _settingsButtonAction = MutableStateFlow(
        runCatching {
            SettingsButtonAction.valueOf(
                prefs.getString(KEY_SETTINGS_BUTTON_ACTION, SettingsButtonAction.LAUNCHER_SETTINGS.name)
                    ?: SettingsButtonAction.LAUNCHER_SETTINGS.name
            )
        }.getOrDefault(SettingsButtonAction.LAUNCHER_SETTINGS)
    )
    val settingsButtonAction: StateFlow<SettingsButtonAction> = _settingsButtonAction.asStateFlow()

    private val _favoritePackages = MutableStateFlow(
        (prefs.getString(KEY_FAVORITE_PACKAGES, "") ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    )
    val favoritePackages: StateFlow<List<String>> = _favoritePackages.asStateFlow()

    private val _homeWidgetWidthPercent = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_WIDTH_PERCENT, 100).coerceIn(40, 100)
    )
    val homeWidgetWidthPercent: StateFlow<Int> = _homeWidgetWidthPercent.asStateFlow()

    private val _homeWidgetVerticalPosition = MutableStateFlow(
        runCatching {
            WidgetVerticalPosition.valueOf(
                prefs.getString(KEY_HOME_WIDGET_VERTICAL_POS, WidgetVerticalPosition.TOP.name)
                    ?: WidgetVerticalPosition.TOP.name
            )
        }.getOrDefault(WidgetVerticalPosition.TOP)
    )
    val homeWidgetVerticalPosition: StateFlow<WidgetVerticalPosition> = _homeWidgetVerticalPosition.asStateFlow()

    private val _homeWidgetHorizontalAlignment = MutableStateFlow(
        runCatching {
            WidgetHorizontalAlignment.valueOf(
                prefs.getString(KEY_HOME_WIDGET_HORIZONTAL_ALIGN, WidgetHorizontalAlignment.CENTER.name)
                    ?: WidgetHorizontalAlignment.CENTER.name
            )
        }.getOrDefault(WidgetHorizontalAlignment.CENTER)
    )
    val homeWidgetHorizontalAlignment: StateFlow<WidgetHorizontalAlignment> = _homeWidgetHorizontalAlignment.asStateFlow()

    private val _homeWidgetVerticalOffsetDp = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_VERTICAL_OFFSET_DP, 0).coerceIn(-120, 200)
    )
    val homeWidgetVerticalOffsetDp: StateFlow<Int> = _homeWidgetVerticalOffsetDp.asStateFlow()

    private val _homeWidgetBgAlphaPercent = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_BG_ALPHA_PERCENT, 0).coerceIn(0, 85)
    )
    val homeWidgetBgAlphaPercent: StateFlow<Int> = _homeWidgetBgAlphaPercent.asStateFlow()

    private val _homeWidgetCornerRadiusDp = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_CORNER_RADIUS_DP, 16).coerceIn(0, 36)
    )
    val homeWidgetCornerRadiusDp: StateFlow<Int> = _homeWidgetCornerRadiusDp.asStateFlow()

    private val _homeWidgetPaddingDp = MutableStateFlow(
        prefs.getInt(KEY_HOME_WIDGET_PADDING_DP, 0).coerceIn(0, 24)
    )
    val homeWidgetPaddingDp: StateFlow<Int> = _homeWidgetPaddingDp.asStateFlow()

    private val _homeWidgetScrollableTouch = MutableStateFlow(
        prefs.getBoolean(KEY_HOME_WIDGET_SCROLLABLE_TOUCH, true)
    )
    val homeWidgetScrollableTouch: StateFlow<Boolean> = _homeWidgetScrollableTouch.asStateFlow()

    private val _idleDimEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_IDLE_DIM_ENABLED, true)
    )
    val idleDimEnabled: StateFlow<Boolean> = _idleDimEnabled.asStateFlow()

    // --- バクロニウム（副題）・ユーザー可変数値パラメータ・ハニカム固定アプリ (v0.3.5) ---
    private val _customBackronym = MutableStateFlow(
        prefs.getString(KEY_CUSTOM_BACKRONYM, DEFAULT_BACKRONYM)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_BACKRONYM
    )
    val customBackronym: StateFlow<String> = _customBackronym.asStateFlow()

    private val _idleDimDelaySec = MutableStateFlow(
        prefs.getInt(KEY_IDLE_DIM_DELAY_SEC, 5).coerceIn(2, 30)
    )
    val idleDimDelaySec: StateFlow<Int> = _idleDimDelaySec.asStateFlow()

    private val _idleDimAlphaPercent = MutableStateFlow(
        prefs.getInt(KEY_IDLE_DIM_ALPHA_PERCENT, 24).coerceIn(5, 70)
    )
    val idleDimAlphaPercent: StateFlow<Int> = _idleDimAlphaPercent.asStateFlow()

    private val _scheduleStartHour = MutableStateFlow(
        prefs.getInt(KEY_SCHEDULE_START_HOUR, 22).coerceIn(0, 23)
    )
    val scheduleStartHour: StateFlow<Int> = _scheduleStartHour.asStateFlow()

    private val _scheduleEndHour = MutableStateFlow(
        prefs.getInt(KEY_SCHEDULE_END_HOUR, 7).coerceIn(0, 23)
    )
    val scheduleEndHour: StateFlow<Int> = _scheduleEndHour.asStateFlow()

    private val _swipeThresholdDp = MutableStateFlow(
        prefs.getInt(KEY_SWIPE_THRESHOLD_DP, 32).coerceIn(16, 72)
    )
    val swipeThresholdDp: StateFlow<Int> = _swipeThresholdDp.asStateFlow()

    private val _honeycombInnerRadiusDp = MutableStateFlow(
        prefs.getInt(KEY_HONEYCOMB_INNER_RADIUS_DP, 108).coerceIn(80, 140)
    )
    val honeycombInnerRadiusDp: StateFlow<Int> = _honeycombInnerRadiusDp.asStateFlow()

    private val _honeycombOuterRadiusDp = MutableStateFlow(
        prefs.getInt(KEY_HONEYCOMB_OUTER_RADIUS_DP, 184).coerceIn(140, 230)
    )
    val honeycombOuterRadiusDp: StateFlow<Int> = _honeycombOuterRadiusDp.asStateFlow()

    private val _pinnedHoneycombPackages = MutableStateFlow(loadPinnedHoneycombPackages())
    val pinnedHoneycombPackages: StateFlow<List<String>> = _pinnedHoneycombPackages.asStateFlow()

    private fun loadPinnedHoneycombPackages(): List<String> {
        val raw = prefs.getString(KEY_PINNED_HONEYCOMB_PACKAGES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
    }

    private fun loadCategoryCustomNames(): Map<AppCategory, String> {
        val map = mutableMapOf<AppCategory, String>()
        for (cat in AppCategory.values()) {
            val saved = prefs.getString("cat_label_${cat.name}", null)
            if (!saved.isNullOrBlank()) {
                map[cat] = saved
            }
        }
        return map
    }

    private fun loadHiddenCategories(): Set<AppCategory> {
        val raw = prefs.getStringSet(KEY_HIDDEN_CATEGORIES, emptySet()) ?: emptySet()
        return raw.mapNotNull { name ->
            runCatching { AppCategory.valueOf(name) }.getOrNull()
        }.filter { it != AppCategory.ALL }.toSet()
    }

    private fun loadCategoryOrder(): List<AppCategory> {
        val raw = prefs.getString(KEY_CATEGORY_ORDER, null)
        if (raw.isNullOrBlank()) return AppCategory.values().toList()
        val parsed = raw.split(",")
            .mapNotNull { runCatching { AppCategory.valueOf(it.trim()) }.getOrNull() }
            .distinct()
        val missing = AppCategory.values().filter { it !in parsed }
        val full = parsed + missing
        // ALL は常に先頭に固定
        return listOf(AppCategory.ALL) + full.filter { it != AppCategory.ALL }
    }

    fun getCategoryLabel(category: AppCategory): String {
        return _categoryCustomNames.value[category] ?: category.displayName
    }

    fun setCategoryCustomName(category: AppCategory, customName: String) {
        val trimmed = customName.trim()
        if (trimmed.isEmpty() || trimmed == category.displayName) {
            prefs.edit().remove("cat_label_${category.name}").apply()
        } else {
            prefs.edit().putString("cat_label_${category.name}", trimmed).apply()
        }
        _categoryCustomNames.value = loadCategoryCustomNames()
    }

    fun setCategoryHidden(category: AppCategory, hidden: Boolean) {
        if (category == AppCategory.ALL) return
        val current = _hiddenCategories.value.toMutableSet()
        if (hidden) current.add(category) else current.remove(category)
        prefs.edit().putStringSet(KEY_HIDDEN_CATEGORIES, current.map { it.name }.toSet()).apply()
        _hiddenCategories.value = current
    }

    fun moveCategoryOrder(category: AppCategory, moveUp: Boolean) {
        if (category == AppCategory.ALL) return
        val nonAll = _categoryOrder.value.filter { it != AppCategory.ALL }.toMutableList()
        val idx = nonAll.indexOf(category)
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in nonAll.indices) return
        val tmp = nonAll[idx]
        nonAll[idx] = nonAll[targetIdx]
        nonAll[targetIdx] = tmp
        val updated = listOf(AppCategory.ALL) + nonAll
        prefs.edit().putString(KEY_CATEGORY_ORDER, updated.joinToString(",") { it.name }).apply()
        _categoryOrder.value = updated
    }

    fun resetCategoriesToDefault() {
        val editor = prefs.edit()
        for (cat in AppCategory.values()) {
            editor.remove("cat_label_${cat.name}")
        }
        editor.remove(KEY_HIDDEN_CATEGORIES)
        editor.remove(KEY_CATEGORY_ORDER)
        editor.apply()
        _categoryCustomNames.value = emptyMap()
        _hiddenCategories.value = emptySet()
        _categoryOrder.value = AppCategory.values().toList()
    }

    fun setHoneycombEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HONEYCOMB_ENABLED, enabled).apply()
        _honeycombEnabled.value = enabled
    }

    fun setHoneycombAppCount(count: Int) {
        val coerced = count.coerceIn(3, 12)
        prefs.edit().putInt(KEY_HONEYCOMB_APP_COUNT, coerced).apply()
        _honeycombAppCount.value = coerced
    }

    fun setIconStyle(style: IconStyle) {
        prefs.edit().putString(KEY_ICON_STYLE, style.name).apply()
        _iconStyle.value = style
    }

    fun setHomeWidgetId(appWidgetId: Int) {
        prefs.edit().putInt(KEY_HOME_WIDGET_ID, appWidgetId).apply()
        _homeWidgetId.value = appWidgetId
    }

    fun setHomeWidgetHeightDp(heightDp: Int) {
        val coerced = heightDp.coerceIn(60, 520)
        prefs.edit().putInt(KEY_HOME_WIDGET_HEIGHT_DP, coerced).apply()
        _homeWidgetHeightDp.value = coerced
    }

    fun setShowAnchorMemo(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_ANCHOR_MEMO, show).apply()
        _showAnchorMemo.value = show
    }

    fun setShowProactiveGlance(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_PROACTIVE_GLANCE, show).apply()
        _showProactiveGlance.value = show
    }

    fun setGlanceEnvTriggersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLANCE_ENV_TRIGGERS_ENABLED, enabled).apply()
        _glanceEnvTriggersEnabled.value = enabled
    }

    fun setGlanceCalendarEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLANCE_CALENDAR_ENABLED, enabled).apply()
        _glanceCalendarEnabled.value = enabled
    }

    fun setGlanceCountdownEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLANCE_COUNTDOWN_ENABLED, enabled).apply()
        _glanceCountdownEnabled.value = enabled
    }

    fun setGlanceOveruseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLANCE_OVERUSE_ENABLED, enabled).apply()
        _glanceOveruseEnabled.value = enabled
    }

    fun setGlanceTransitionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLANCE_TRANSITION_ENABLED, enabled).apply()
        _glanceTransitionEnabled.value = enabled
    }

    fun setTransitionWindowMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 120)
        prefs.edit().putInt(KEY_TRANSITION_WINDOW_MINUTES, clamped).apply()
        _transitionWindowMinutes.value = clamped
    }

    fun setCalendarLookaheadMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 480)
        prefs.edit().putInt(KEY_CALENDAR_LOOKAHEAD_MINUTES, clamped).apply()
        _calendarLookaheadMinutes.value = clamped
    }

    fun setCountdownThresholdMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 120)
        prefs.edit().putInt(KEY_COUNTDOWN_THRESHOLD_MINUTES, clamped).apply()
        _countdownThresholdMinutes.value = clamped
    }

    fun setOveruseThresholdMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(10, 240)
        prefs.edit().putInt(KEY_OVERUSE_THRESHOLD_MINUTES, clamped).apply()
        _overuseThresholdMinutes.value = clamped
    }

    fun setHomeWifiSsid(ssid: String) {
        val trimmed = ssid.trim()
        prefs.edit().putString(KEY_HOME_WIFI_SSID, trimmed).apply()
        _homeWifiSsid.value = trimmed
    }

    fun setDrawerDefaultTab(tab: DrawerDefaultTab) {
        prefs.edit().putString(KEY_DRAWER_DEFAULT_TAB, tab.name).apply()
        _drawerDefaultTab.value = tab
    }

    fun setSettingsButtonAction(action: SettingsButtonAction) {
        prefs.edit().putString(KEY_SETTINGS_BUTTON_ACTION, action.name).apply()
        _settingsButtonAction.value = action
    }

    fun setFavoritePackages(packages: List<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        prefs.edit().putString(KEY_FAVORITE_PACKAGES, cleaned.joinToString(",")).apply()
        _favoritePackages.value = cleaned
    }

    /**
     * お気に入り登録をトグルする（登録されたら true、解除されたら false を返す）
     */
    fun toggleFavoritePackage(packageName: String): Boolean {
        val trimmed = packageName.trim()
        if (trimmed.isBlank()) return false
        val current = _favoritePackages.value.toMutableList()
        return if (current.contains(trimmed)) {
            current.remove(trimmed)
            setFavoritePackages(current)
            false
        } else {
            current.add(trimmed)
            setFavoritePackages(current)
            true
        }
    }

    fun setHomeWidgetWidthPercent(percent: Int) {
        val coerced = percent.coerceIn(40, 100)
        prefs.edit().putInt(KEY_HOME_WIDGET_WIDTH_PERCENT, coerced).apply()
        _homeWidgetWidthPercent.value = coerced
    }

    fun setHomeWidgetVerticalPosition(pos: WidgetVerticalPosition) {
        prefs.edit().putString(KEY_HOME_WIDGET_VERTICAL_POS, pos.name).apply()
        _homeWidgetVerticalPosition.value = pos
    }

    fun setHomeWidgetHorizontalAlignment(align: WidgetHorizontalAlignment) {
        prefs.edit().putString(KEY_HOME_WIDGET_HORIZONTAL_ALIGN, align.name).apply()
        _homeWidgetHorizontalAlignment.value = align
    }

    fun setHomeWidgetVerticalOffsetDp(offsetDp: Int) {
        val coerced = offsetDp.coerceIn(-120, 200)
        prefs.edit().putInt(KEY_HOME_WIDGET_VERTICAL_OFFSET_DP, coerced).apply()
        _homeWidgetVerticalOffsetDp.value = coerced
    }

    fun setHomeWidgetBgAlphaPercent(percent: Int) {
        val coerced = percent.coerceIn(0, 85)
        prefs.edit().putInt(KEY_HOME_WIDGET_BG_ALPHA_PERCENT, coerced).apply()
        _homeWidgetBgAlphaPercent.value = coerced
    }

    fun setHomeWidgetCornerRadiusDp(radiusDp: Int) {
        val coerced = radiusDp.coerceIn(0, 36)
        prefs.edit().putInt(KEY_HOME_WIDGET_CORNER_RADIUS_DP, coerced).apply()
        _homeWidgetCornerRadiusDp.value = coerced
    }

    fun setHomeWidgetPaddingDp(paddingDp: Int) {
        val coerced = paddingDp.coerceIn(0, 24)
        prefs.edit().putInt(KEY_HOME_WIDGET_PADDING_DP, coerced).apply()
        _homeWidgetPaddingDp.value = coerced
    }

    fun setHomeWidgetScrollableTouch(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HOME_WIDGET_SCROLLABLE_TOUCH, enabled).apply()
        _homeWidgetScrollableTouch.value = enabled
    }

    fun resetHomeWidgetAppearance() {
        prefs.edit()
            .putInt(KEY_HOME_WIDGET_HEIGHT_DP, 160)
            .putInt(KEY_HOME_WIDGET_WIDTH_PERCENT, 100)
            .putString(KEY_HOME_WIDGET_VERTICAL_POS, WidgetVerticalPosition.TOP.name)
            .putString(KEY_HOME_WIDGET_HORIZONTAL_ALIGN, WidgetHorizontalAlignment.CENTER.name)
            .putInt(KEY_HOME_WIDGET_VERTICAL_OFFSET_DP, 0)
            .putInt(KEY_HOME_WIDGET_BG_ALPHA_PERCENT, 0)
            .putInt(KEY_HOME_WIDGET_CORNER_RADIUS_DP, 16)
            .putInt(KEY_HOME_WIDGET_PADDING_DP, 0)
            .putBoolean(KEY_HOME_WIDGET_SCROLLABLE_TOUCH, true)
            .apply()
        _homeWidgetHeightDp.value = 160
        _homeWidgetWidthPercent.value = 100
        _homeWidgetVerticalPosition.value = WidgetVerticalPosition.TOP
        _homeWidgetHorizontalAlignment.value = WidgetHorizontalAlignment.CENTER
        _homeWidgetVerticalOffsetDp.value = 0
        _homeWidgetBgAlphaPercent.value = 0
        _homeWidgetCornerRadiusDp.value = 16
        _homeWidgetPaddingDp.value = 0
        _homeWidgetScrollableTouch.value = true
    }

    fun setIdleDimEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IDLE_DIM_ENABLED, enabled).apply()
        _idleDimEnabled.value = enabled
    }

    fun setCustomBackronym(backronym: String) {
        val normalized = backronym.trim().ifEmpty { DEFAULT_BACKRONYM }
        prefs.edit().putString(KEY_CUSTOM_BACKRONYM, normalized).apply()
        _customBackronym.value = normalized
    }

    fun setIdleDimDelaySec(seconds: Int) {
        val coerced = seconds.coerceIn(2, 30)
        prefs.edit().putInt(KEY_IDLE_DIM_DELAY_SEC, coerced).apply()
        _idleDimDelaySec.value = coerced
    }

    fun setIdleDimAlphaPercent(percent: Int) {
        val coerced = percent.coerceIn(5, 70)
        prefs.edit().putInt(KEY_IDLE_DIM_ALPHA_PERCENT, coerced).apply()
        _idleDimAlphaPercent.value = coerced
    }

    fun setScheduleStartHour(hour: Int) {
        val normalized = ((hour % 24) + 24) % 24
        prefs.edit().putInt(KEY_SCHEDULE_START_HOUR, normalized).apply()
        _scheduleStartHour.value = normalized
    }

    fun setScheduleEndHour(hour: Int) {
        val normalized = ((hour % 24) + 24) % 24
        prefs.edit().putInt(KEY_SCHEDULE_END_HOUR, normalized).apply()
        _scheduleEndHour.value = normalized
    }

    fun setSwipeThresholdDp(dp: Int) {
        val coerced = dp.coerceIn(16, 72)
        prefs.edit().putInt(KEY_SWIPE_THRESHOLD_DP, coerced).apply()
        _swipeThresholdDp.value = coerced
    }

    fun setHoneycombInnerRadiusDp(dp: Int) {
        val coerced = dp.coerceIn(80, 140)
        prefs.edit().putInt(KEY_HONEYCOMB_INNER_RADIUS_DP, coerced).apply()
        _honeycombInnerRadiusDp.value = coerced
    }

    fun setHoneycombOuterRadiusDp(dp: Int) {
        val coerced = dp.coerceIn(140, 230)
        prefs.edit().putInt(KEY_HONEYCOMB_OUTER_RADIUS_DP, coerced).apply()
        _honeycombOuterRadiusDp.value = coerced
    }

    fun setPinnedHoneycombPackages(packages: List<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)
        prefs.edit().putString(KEY_PINNED_HONEYCOMB_PACKAGES, cleaned.joinToString(",")).apply()
        _pinnedHoneycombPackages.value = cleaned
    }

    /**
     * ハニカム展開への固定状態をトグルする（すでに4個固定中で新規追加しようとした場合は false を返す）
     */
    fun togglePinnedHoneycombPackage(packageName: String): Boolean {
        val trimmed = packageName.trim()
        if (trimmed.isBlank()) return false
        val current = _pinnedHoneycombPackages.value.toMutableList()
        return if (current.contains(trimmed)) {
            current.remove(trimmed)
            setPinnedHoneycombPackages(current)
            true
        } else if (current.size < 4) {
            current.add(trimmed)
            setPinnedHoneycombPackages(current)
            true
        } else {
            false
        }
    }

    fun updateAnchorText(text: String) {
        prefs.edit().putString(KEY_ANCHOR_TEXT, text).apply()
        _anchorText.value = text
    }

    fun clearAnchorText() {
        updateAnchorText("")
    }

    fun setDisplayMode(mode: DisplayMode) {
        prefs.edit().putString(KEY_DISPLAY_MODE, mode.name).apply()
        _displayMode.value = mode
    }

    fun setHandedness(handedness: Handedness) {
        prefs.edit().putString(KEY_HANDEDNESS, handedness.name).apply()
        _handedness.value = handedness
    }

    fun setClockPosition(position: ClockPosition) {
        prefs.edit().putString(KEY_CLOCK_POSITION, position.name).apply()
        _clockPosition.value = position
    }

    fun setAutoOpenKeyboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_OPEN_KEYBOARD, enabled).apply()
        _autoOpenKeyboard.value = enabled
    }

    fun setShowCategoryBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CATEGORY_BAR, enabled).apply()
        _showCategoryBar.value = enabled
    }

    fun setMoveIconsDown(enabled: Boolean) {
        setStackFromBottom(enabled)
    }

    fun setStackFromBottom(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_STACK_FROM_BOTTOM, enabled)
            .putBoolean(KEY_MOVE_ICONS_DOWN, enabled)
            .apply()
        _stackFromBottom.value = enabled
        _moveIconsDown.value = enabled
    }

    fun setCloseDrawerOnLaunch(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLOSE_DRAWER_ON_LAUNCH, enabled).apply()
        _closeDrawerOnLaunch.value = enabled
    }

    fun setDrawerSortOrder(order: DrawerSortOrder) {
        prefs.edit().putString(KEY_DRAWER_SORT_ORDER, order.name).apply()
        _drawerSortOrder.value = order
    }

    fun setDrawerColumns(columns: Int) {
        prefs.edit().putInt(KEY_DRAWER_COLUMNS, columns).apply()
        _drawerColumns.value = columns
    }

    fun setSearchProvider(provider: SearchProvider) {
        prefs.edit().putString(KEY_SEARCH_PROVIDER, provider.name).apply()
        _searchProvider.value = provider
    }

    fun setSearchIncludeHiddenApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SEARCH_INCLUDE_HIDDEN, enabled).apply()
        _searchIncludeHiddenApps.value = enabled
    }

    fun setSearchStartAppsCount(count: Int) {
        val coerced = count.coerceIn(0, 8)
        prefs.edit().putInt(KEY_SEARCH_START_APPS_COUNT, coerced).apply()
        _searchStartAppsCount.value = coerced
    }

    fun setSearchWebSuggest(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SEARCH_WEB_SUGGEST, enabled).apply()
        _searchWebSuggest.value = enabled
    }

    fun setSearchPlayStore(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SEARCH_PLAY_STORE, enabled).apply()
        _searchPlayStore.value = enabled
    }

    fun setGestureSwipeUpDrawer(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GESTURE_SWIPE_UP_DRAWER, enabled).apply()
        _gestureSwipeUpDrawer.value = enabled
    }

    fun setGestureSwipeDownSearch(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GESTURE_SWIPE_DOWN_SEARCH, enabled).apply()
        _gestureSwipeDownSearch.value = enabled
    }

    fun setGestureSwipeDownCloseDrawer(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GESTURE_SWIPE_DOWN_CLOSE_DRAWER, enabled).apply()
        _gestureSwipeDownCloseDrawer.value = enabled
    }

    fun setGestureDoubleTapTrueBlack(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GESTURE_DOUBLE_TAP_TRUE_BLACK, enabled).apply()
        _gestureDoubleTapTrueBlack.value = enabled
    }

    fun setDiscoverMode(mode: DiscoverMode) {
        prefs.edit().putString(KEY_DISCOVER_MODE, mode.name).apply()
        _discoverMode.value = mode
    }

    fun setAiProviderType(type: AiProviderType) {
        prefs.edit()
            .putString(KEY_AI_PROVIDER_TYPE, type.name)
            .putString(KEY_AI_BASE_URL, type.defaultEndpoint)
            .putString(KEY_AI_MODEL_NAME, type.defaultModel)
            .apply()
        _aiProviderType.value = type
        _aiBaseUrl.value = type.defaultEndpoint
        _aiModelName.value = type.defaultModel
    }

    fun setAiApiKey(key: String) {
        prefs.edit().putString(KEY_AI_API_KEY, key.trim()).apply()
        _aiApiKey.value = key.trim()
    }

    fun setAiBaseUrl(url: String) {
        prefs.edit().putString(KEY_AI_BASE_URL, url.trim()).apply()
        _aiBaseUrl.value = url.trim()
    }

    fun setAiModelName(model: String) {
        prefs.edit().putString(KEY_AI_MODEL_NAME, model.trim()).apply()
        _aiModelName.value = model.trim()
    }

    fun setAiAutoCategorizeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AI_AUTO_CATEGORIZE, enabled).apply()
        _aiAutoCategorizeEnabled.value = enabled
    }

    fun setAiQuickAnswerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AI_QUICK_ANSWER, enabled).apply()
        _aiQuickAnswerEnabled.value = enabled
    }

    fun resetAllSettings() {
        prefs.edit().clear().apply()
        _anchorText.value = ""
        _displayMode.value = DisplayMode.AUTO_SCHEDULE
        _handedness.value = Handedness.RIGHT
        _clockPosition.value = ClockPosition.TOP_LARGE
        _autoOpenKeyboard.value = false
        _showCategoryBar.value = true
        _moveIconsDown.value = true
        _stackFromBottom.value = true
        _closeDrawerOnLaunch.value = true
        _drawerSortOrder.value = DrawerSortOrder.USAGE_FREQUENCY
        _drawerColumns.value = 4
        _searchProvider.value = SearchProvider.GOOGLE
        _searchIncludeHiddenApps.value = false
        _searchStartAppsCount.value = 4
        _searchWebSuggest.value = true
        _searchPlayStore.value = true
        _gestureSwipeUpDrawer.value = true
        _gestureSwipeDownSearch.value = true
        _gestureSwipeDownCloseDrawer.value = true
        _gestureDoubleTapTrueBlack.value = true
        _discoverMode.value = DiscoverMode.GOOGLE_APP
        _aiProviderType.value = AiProviderType.GEMINI
        _aiApiKey.value = ""
        _aiBaseUrl.value = AiProviderType.GEMINI.defaultEndpoint
        _aiModelName.value = AiProviderType.GEMINI.defaultModel
        _aiAutoCategorizeEnabled.value = true
        _aiQuickAnswerEnabled.value = true
        _categoryCustomNames.value = emptyMap()
        _hiddenCategories.value = emptySet()
        _categoryOrder.value = AppCategory.values().toList()
        _honeycombEnabled.value = true
        _honeycombAppCount.value = 7
        _iconStyle.value = IconStyle.MONOCHROME
        _homeWidgetId.value = -1
        _homeWidgetHeightDp.value = 160
        _idleDimEnabled.value = true
        _customBackronym.value = DEFAULT_BACKRONYM
        _idleDimDelaySec.value = 5
        _idleDimAlphaPercent.value = 24
        _scheduleStartHour.value = 22
        _scheduleEndHour.value = 7
        _swipeThresholdDp.value = 32
        _honeycombInnerRadiusDp.value = 108
        _honeycombOuterRadiusDp.value = 184
        _pinnedHoneycombPackages.value = emptyList()
        _showAnchorMemo.value = true
        _showProactiveGlance.value = true
        _glanceEnvTriggersEnabled.value = true
        _glanceCalendarEnabled.value = false
        _glanceCountdownEnabled.value = true
        _glanceOveruseEnabled.value = true
        _glanceTransitionEnabled.value = true
        _transitionWindowMinutes.value = 30
        _calendarLookaheadMinutes.value = 120
        _countdownThresholdMinutes.value = 30
        _overuseThresholdMinutes.value = 45
        _homeWifiSsid.value = ""
        _drawerDefaultTab.value = DrawerDefaultTab.RECENT_FREQUENT
        _settingsButtonAction.value = SettingsButtonAction.LAUNCHER_SETTINGS
        _favoritePackages.value = emptyList()
        _homeWidgetWidthPercent.value = 100
        _homeWidgetVerticalPosition.value = WidgetVerticalPosition.TOP
        _homeWidgetHorizontalAlignment.value = WidgetHorizontalAlignment.CENTER
        _homeWidgetVerticalOffsetDp.value = 0
        _homeWidgetBgAlphaPercent.value = 0
        _homeWidgetCornerRadiusDp.value = 16
        _homeWidgetPaddingDp.value = 0
        _homeWidgetScrollableTouch.value = true
    }

    fun isTrueBlackActive(): Boolean {
        return when (_displayMode.value) {
            DisplayMode.TRUE_BLACK -> true
            DisplayMode.WALLPAPER -> false
            DisplayMode.AUTO_SCHEDULE -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val start = _scheduleStartHour.value
                val end = _scheduleEndHour.value
                when {
                    start == end -> false
                    start < end -> hour in start until end
                    else -> hour >= start || hour < end
                }
            }
        }
    }

    fun reloadFromPreferences() {
        _anchorText.value = prefs.getString(KEY_ANCHOR_TEXT, "") ?: ""
        _displayMode.value = runCatching {
            DisplayMode.valueOf(prefs.getString(KEY_DISPLAY_MODE, DisplayMode.AUTO_SCHEDULE.name) ?: DisplayMode.AUTO_SCHEDULE.name)
        }.getOrDefault(DisplayMode.AUTO_SCHEDULE)
        _handedness.value = runCatching {
            Handedness.valueOf(prefs.getString(KEY_HANDEDNESS, Handedness.RIGHT.name) ?: Handedness.RIGHT.name)
        }.getOrDefault(Handedness.RIGHT)
        _clockPosition.value = runCatching {
            ClockPosition.valueOf(prefs.getString(KEY_CLOCK_POSITION, ClockPosition.TOP_LARGE.name) ?: ClockPosition.TOP_LARGE.name)
        }.getOrDefault(ClockPosition.TOP_LARGE)
        _autoOpenKeyboard.value = prefs.getBoolean(KEY_AUTO_OPEN_KEYBOARD, false)
        _showCategoryBar.value = prefs.getBoolean(KEY_SHOW_CATEGORY_BAR, true)
        val stackBottom = prefs.getBoolean(KEY_STACK_FROM_BOTTOM, prefs.getBoolean(KEY_MOVE_ICONS_DOWN, true))
        _stackFromBottom.value = stackBottom
        _moveIconsDown.value = stackBottom
        _closeDrawerOnLaunch.value = prefs.getBoolean(KEY_CLOSE_DRAWER_ON_LAUNCH, true)
        _drawerSortOrder.value = runCatching {
            DrawerSortOrder.valueOf(
                prefs.getString(KEY_DRAWER_SORT_ORDER, DrawerSortOrder.USAGE_FREQUENCY.name)
                    ?: DrawerSortOrder.USAGE_FREQUENCY.name
            )
        }.getOrDefault(DrawerSortOrder.USAGE_FREQUENCY)
        _drawerColumns.value = prefs.getInt(KEY_DRAWER_COLUMNS, 4)
        _searchProvider.value = runCatching {
            SearchProvider.valueOf(
                prefs.getString(KEY_SEARCH_PROVIDER, SearchProvider.GOOGLE.name)
                    ?: SearchProvider.GOOGLE.name
            )
        }.getOrDefault(SearchProvider.GOOGLE)
        _searchIncludeHiddenApps.value = prefs.getBoolean(KEY_SEARCH_INCLUDE_HIDDEN, false)
        _searchStartAppsCount.value = prefs.getInt(KEY_SEARCH_START_APPS_COUNT, 4)
        _searchWebSuggest.value = prefs.getBoolean(KEY_SEARCH_WEB_SUGGEST, true)
        _searchPlayStore.value = prefs.getBoolean(KEY_SEARCH_PLAY_STORE, true)
        _gestureSwipeUpDrawer.value = prefs.getBoolean(KEY_GESTURE_SWIPE_UP_DRAWER, true)
        _gestureSwipeDownSearch.value = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_SEARCH, true)
        _gestureSwipeDownCloseDrawer.value = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_CLOSE_DRAWER, true)
        _gestureDoubleTapTrueBlack.value = prefs.getBoolean(KEY_GESTURE_DOUBLE_TAP_TRUE_BLACK, true)
        _discoverMode.value = runCatching {
            DiscoverMode.valueOf(
                prefs.getString(KEY_DISCOVER_MODE, DiscoverMode.GOOGLE_APP.name)
                    ?: DiscoverMode.GOOGLE_APP.name
            )
        }.getOrDefault(DiscoverMode.GOOGLE_APP)
        _aiProviderType.value = runCatching {
            AiProviderType.valueOf(
                prefs.getString(KEY_AI_PROVIDER_TYPE, AiProviderType.GEMINI.name)
                    ?: AiProviderType.GEMINI.name
            )
        }.getOrDefault(AiProviderType.GEMINI)
        _aiApiKey.value = prefs.getString(KEY_AI_API_KEY, "") ?: ""
        _aiBaseUrl.value = prefs.getString(KEY_AI_BASE_URL, AiProviderType.GEMINI.defaultEndpoint)
            ?: AiProviderType.GEMINI.defaultEndpoint
        _aiModelName.value = prefs.getString(KEY_AI_MODEL_NAME, AiProviderType.GEMINI.defaultModel)
            ?: AiProviderType.GEMINI.defaultModel
        _aiAutoCategorizeEnabled.value = prefs.getBoolean(KEY_AI_AUTO_CATEGORIZE, true)
        _aiQuickAnswerEnabled.value = prefs.getBoolean(KEY_AI_QUICK_ANSWER, true)
        _categoryCustomNames.value = loadCategoryCustomNames()
        _hiddenCategories.value = loadHiddenCategories()
        _categoryOrder.value = loadCategoryOrder()
        _honeycombEnabled.value = prefs.getBoolean(KEY_HONEYCOMB_ENABLED, true)
        _honeycombAppCount.value = prefs.getInt(KEY_HONEYCOMB_APP_COUNT, 7).coerceIn(3, 12)
        _iconStyle.value = runCatching {
            IconStyle.valueOf(
                prefs.getString(KEY_ICON_STYLE, IconStyle.MONOCHROME.name)
                    ?: IconStyle.MONOCHROME.name
            )
        }.getOrDefault(IconStyle.MONOCHROME)
        _homeWidgetId.value = prefs.getInt(KEY_HOME_WIDGET_ID, -1)
        _homeWidgetHeightDp.value = prefs.getInt(KEY_HOME_WIDGET_HEIGHT_DP, 160).coerceIn(60, 520)
        _idleDimEnabled.value = prefs.getBoolean(KEY_IDLE_DIM_ENABLED, true)
        _customBackronym.value = prefs.getString(KEY_CUSTOM_BACKRONYM, DEFAULT_BACKRONYM)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_BACKRONYM
        _idleDimDelaySec.value = prefs.getInt(KEY_IDLE_DIM_DELAY_SEC, 5).coerceIn(2, 30)
        _idleDimAlphaPercent.value = prefs.getInt(KEY_IDLE_DIM_ALPHA_PERCENT, 24).coerceIn(5, 70)
        _scheduleStartHour.value = prefs.getInt(KEY_SCHEDULE_START_HOUR, 22).coerceIn(0, 23)
        _scheduleEndHour.value = prefs.getInt(KEY_SCHEDULE_END_HOUR, 7).coerceIn(0, 23)
        _swipeThresholdDp.value = prefs.getInt(KEY_SWIPE_THRESHOLD_DP, 32).coerceIn(16, 72)
        _honeycombInnerRadiusDp.value = prefs.getInt(KEY_HONEYCOMB_INNER_RADIUS_DP, 108).coerceIn(80, 140)
        _honeycombOuterRadiusDp.value = prefs.getInt(KEY_HONEYCOMB_OUTER_RADIUS_DP, 184).coerceIn(140, 230)
        _pinnedHoneycombPackages.value = loadPinnedHoneycombPackages()
        _showAnchorMemo.value = prefs.getBoolean(KEY_SHOW_ANCHOR_MEMO, true)
        _showProactiveGlance.value = prefs.getBoolean(KEY_SHOW_PROACTIVE_GLANCE, true)
        _glanceEnvTriggersEnabled.value = prefs.getBoolean(KEY_GLANCE_ENV_TRIGGERS_ENABLED, true)
        _glanceCalendarEnabled.value = prefs.getBoolean(KEY_GLANCE_CALENDAR_ENABLED, false)
        _glanceCountdownEnabled.value = prefs.getBoolean(KEY_GLANCE_COUNTDOWN_ENABLED, true)
        _glanceOveruseEnabled.value = prefs.getBoolean(KEY_GLANCE_OVERUSE_ENABLED, true)
        _glanceTransitionEnabled.value = prefs.getBoolean(KEY_GLANCE_TRANSITION_ENABLED, true)
        _transitionWindowMinutes.value = prefs.getInt(KEY_TRANSITION_WINDOW_MINUTES, 30).coerceIn(5, 120)
        _calendarLookaheadMinutes.value = prefs.getInt(KEY_CALENDAR_LOOKAHEAD_MINUTES, 120).coerceIn(15, 480)
        _countdownThresholdMinutes.value = prefs.getInt(KEY_COUNTDOWN_THRESHOLD_MINUTES, 30).coerceIn(5, 120)
        _overuseThresholdMinutes.value = prefs.getInt(KEY_OVERUSE_THRESHOLD_MINUTES, 45).coerceIn(10, 240)
        _homeWifiSsid.value = prefs.getString(KEY_HOME_WIFI_SSID, "") ?: ""
        _drawerDefaultTab.value = runCatching {
            DrawerDefaultTab.valueOf(
                prefs.getString(KEY_DRAWER_DEFAULT_TAB, DrawerDefaultTab.RECENT_FREQUENT.name)
                    ?: DrawerDefaultTab.RECENT_FREQUENT.name
            )
        }.getOrDefault(DrawerDefaultTab.RECENT_FREQUENT)
        _settingsButtonAction.value = runCatching {
            SettingsButtonAction.valueOf(
                prefs.getString(KEY_SETTINGS_BUTTON_ACTION, SettingsButtonAction.LAUNCHER_SETTINGS.name)
                    ?: SettingsButtonAction.LAUNCHER_SETTINGS.name
            )
        }.getOrDefault(SettingsButtonAction.LAUNCHER_SETTINGS)
        _favoritePackages.value = (prefs.getString(KEY_FAVORITE_PACKAGES, "") ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        _homeWidgetWidthPercent.value = prefs.getInt(KEY_HOME_WIDGET_WIDTH_PERCENT, 100).coerceIn(40, 100)
        _homeWidgetVerticalPosition.value = runCatching {
            WidgetVerticalPosition.valueOf(
                prefs.getString(KEY_HOME_WIDGET_VERTICAL_POS, WidgetVerticalPosition.TOP.name)
                    ?: WidgetVerticalPosition.TOP.name
            )
        }.getOrDefault(WidgetVerticalPosition.TOP)
        _homeWidgetHorizontalAlignment.value = runCatching {
            WidgetHorizontalAlignment.valueOf(
                prefs.getString(KEY_HOME_WIDGET_HORIZONTAL_ALIGN, WidgetHorizontalAlignment.CENTER.name)
                    ?: WidgetHorizontalAlignment.CENTER.name
            )
        }.getOrDefault(WidgetHorizontalAlignment.CENTER)
        _homeWidgetVerticalOffsetDp.value = prefs.getInt(KEY_HOME_WIDGET_VERTICAL_OFFSET_DP, 0).coerceIn(-120, 200)
        _homeWidgetBgAlphaPercent.value = prefs.getInt(KEY_HOME_WIDGET_BG_ALPHA_PERCENT, 0).coerceIn(0, 85)
        _homeWidgetCornerRadiusDp.value = prefs.getInt(KEY_HOME_WIDGET_CORNER_RADIUS_DP, 16).coerceIn(0, 36)
        _homeWidgetPaddingDp.value = prefs.getInt(KEY_HOME_WIDGET_PADDING_DP, 0).coerceIn(0, 24)
        _homeWidgetScrollableTouch.value = prefs.getBoolean(KEY_HOME_WIDGET_SCROLLABLE_TOUCH, true)
    }

    private fun exportPreferencesObject(): JSONObject {
        val json = JSONObject()
        val all = prefs.all
        for ((key, value) in all) {
            if (key in BACKUP_EXCLUDED_KEYS) continue
            when (value) {
                is Boolean -> json.put(key, value)
                is Int -> json.put(key, value)
                is Long -> json.put(key, value)
                is Float -> json.put(key, value.toDouble())
                is String -> json.put(key, value)
                is Set<*> -> {
                    val array = JSONArray()
                    value.forEach { array.put(it.toString()) }
                    json.put(key, array)
                }
            }
        }
        return json
    }

    fun exportToJson(): String {
        return exportPreferencesObject().toString()
    }

    /**
     * Envelope v2 形式で設定データ（および任意で学習データ）をバックアップJSONとして出力する
     */
    fun exportBackupJson(
        includeLearningData: Boolean = true,
        appRepository: AppRepository? = null
    ): String {
        val envelope = JSONObject()
        val includeUsage = includeLearningData && appRepository != null
        envelope.put("version", 2)
        envelope.put("app_version", BuildConfig.VERSION_NAME)
        envelope.put("created_at", System.currentTimeMillis())
        envelope.put("has_learning_data", includeUsage)
        envelope.put("preferences", exportPreferencesObject())
        if (includeUsage) {
            envelope.put("usage_data", appRepository.exportUsageData())
        } else {
            envelope.put("usage_data", JSONObject())
        }
        return envelope.toString(2)
    }

    /**
     * Envelope v2 形式および従来の v1 フラット JSON 形式の両方をサポートして設定・学習データを復元する
     */
    fun importBackupJson(
        jsonString: String,
        appRepository: AppRepository? = null
    ): BackupRestoreResult {
        if (jsonString.isBlank()) {
            return BackupRestoreResult(false, 0, 0, false)
        }
        return try {
            val root = JSONObject(jsonString)
            val isV2Envelope = root.optInt("version", 1) >= 2 && root.has("preferences")

            val prefsJson = if (isV2Envelope) {
                root.optJSONObject("preferences") ?: return BackupRestoreResult(false, 0, 0, false)
            } else {
                root
            }

            val validPrefEntries = extractValidPreferenceEntries(prefsJson)

            if (isV2Envelope) {
                val hasLearning = root.optBoolean("has_learning_data", false) && root.has("usage_data")
                val usageJson = root.optJSONObject("usage_data")

                // v2 でも preferences と usage_data の両方が空で設定キーも存在しない不正JSONは拒否する
                if (validPrefEntries.isEmpty() && !hasLearning && prefsJson.length() > 0) {
                    return BackupRestoreResult(false, 0, 0, false)
                }
                if (hasLearning && usageJson == null) {
                    return BackupRestoreResult(false, 0, 0, false)
                }
                if (validPrefEntries.isEmpty() && prefsJson.length() > 0 && hasLearning && (usageJson == null || usageJson.length() == 0)) {
                    return BackupRestoreResult(false, 0, 0, false)
                }

                val prefsRestored = applyPreferenceEntriesPreservingLocalOnly(validPrefEntries)

                val usageRestored = if (hasLearning && usageJson != null && appRepository != null) {
                    appRepository.importUsageData(usageJson)
                } else {
                    0
                }

                BackupRestoreResult(
                    success = true,
                    prefsCount = prefsRestored,
                    usageCount = usageRestored,
                    hasLearningData = hasLearning && appRepository != null
                )
            } else {
                // v1 Flat JSON 後方互換ルート
                if (validPrefEntries.isEmpty()) {
                    return BackupRestoreResult(false, 0, 0, false)
                }

                val prefsRestored = applyPreferenceEntriesPreservingLocalOnly(validPrefEntries)

                BackupRestoreResult(
                    success = true,
                    prefsCount = prefsRestored,
                    usageCount = 0,
                    hasLearningData = false
                )
            }
        } catch (_: Exception) {
            BackupRestoreResult(false, 0, 0, false)
        }
    }

    private fun applyPreferenceEntriesPreservingLocalOnly(
        entries: List<Pair<String, Any>>
    ): Int {
        val lastCheckBackup = getLastUpdateCheckTime()
        val apiKeyBackup = prefs.getString(KEY_AI_API_KEY, "") ?: ""
        val widgetIdBackup = prefs.getInt(KEY_HOME_WIDGET_ID, -1)
        val homeWifiSsidBackup = prefs.getString(KEY_HOME_WIFI_SSID, "") ?: ""

        val editor = prefs.edit()
        editor.clear()
        if (lastCheckBackup > 0L) {
            editor.putLong(KEY_LAST_UPDATE_CHECK_TIME, lastCheckBackup)
        }
        if (apiKeyBackup.isNotEmpty()) {
            editor.putString(KEY_AI_API_KEY, apiKeyBackup)
        }
        if (widgetIdBackup != -1) {
            editor.putInt(KEY_HOME_WIDGET_ID, widgetIdBackup)
        }
        if (homeWifiSsidBackup.isNotEmpty()) {
            editor.putString(KEY_HOME_WIFI_SSID, homeWifiSsidBackup)
        }
        val prefsRestored = writePreferenceEntries(editor, entries)
        editor.apply()
        reloadFromPreferences()
        return prefsRestored
    }

    fun importFromJson(jsonString: String): Boolean {
        return importBackupJson(jsonString, appRepository = null).success
    }

    private fun extractValidPreferenceEntries(prefsJson: JSONObject): List<Pair<String, Any>> {
        val keys = prefsJson.keys()
        val validEntries = mutableListOf<Pair<String, Any>>()
        while (keys.hasNext()) {
            val key = keys.next()
            if (!key.startsWith("key_") && !key.startsWith("cat_label_")) {
                continue
            }
            if (key in BACKUP_EXCLUDED_KEYS) {
                continue
            }
            val value = prefsJson.opt(key) ?: continue
            if (value == JSONObject.NULL) continue
            validEntries.add(key to value)
        }
        return validEntries
    }

    private fun writePreferenceEntries(
        editor: SharedPreferences.Editor,
        entries: List<Pair<String, Any>>
    ): Int {
        var count = 0
        for ((key, value) in entries) {
            when (value) {
                is Boolean -> {
                    editor.putBoolean(key, value)
                    count++
                }
                is Int -> {
                    editor.putInt(key, value)
                    count++
                }
                is Long -> {
                    editor.putLong(key, value)
                    count++
                }
                is Float -> {
                    editor.putFloat(key, value)
                    count++
                }
                is Double -> {
                    editor.putFloat(key, value.toFloat())
                    count++
                }
                is Number -> {
                    editor.putInt(key, value.toInt())
                    count++
                }
                is String -> {
                    editor.putString(key, value)
                    count++
                }
                is JSONArray -> {
                    val set = mutableSetOf<String>()
                    for (i in 0 until value.length()) {
                        val item = value.optString(i, "")
                        if (item.isNotBlank()) {
                            set.add(item)
                        }
                    }
                    editor.putStringSet(key, set)
                    count++
                }
            }
        }
        return count
    }

    fun getLastUpdateCheckTime(): Long {
        return prefs.getLong(KEY_LAST_UPDATE_CHECK_TIME, 0L)
    }

    fun setLastUpdateCheckTime(time: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_TIME, time).apply()
    }

    companion object {
        const val DEFAULT_BACKRONYM = "Anti-Dopamine Human-factor Drawer Launcher"
        val BACKRONYM_PRESETS = listOf(
            "Anti-Dopamine Human-factor Drawer Launcher",
            "Attention-Deficit Hyperactivity Design Launcher",
            "Anchor-Driven Habit & Digital-wellbeing Launcher"
        )

        private const val KEY_ANCHOR_TEXT = "key_anchor_text"
        private const val KEY_DISPLAY_MODE = "key_display_mode"
        private const val KEY_HANDEDNESS = "key_handedness"
        private const val KEY_CLOCK_POSITION = "key_clock_position"
        private const val KEY_AUTO_OPEN_KEYBOARD = "key_auto_open_keyboard"
        private const val KEY_SHOW_CATEGORY_BAR = "key_show_category_bar"
        private const val KEY_MOVE_ICONS_DOWN = "key_move_icons_down"
        private const val KEY_STACK_FROM_BOTTOM = "key_stack_from_bottom"
        private const val KEY_CLOSE_DRAWER_ON_LAUNCH = "key_close_drawer_on_launch"
        private const val KEY_DRAWER_SORT_ORDER = "key_drawer_sort_order"
        private const val KEY_DRAWER_COLUMNS = "key_drawer_columns"
        private const val KEY_SEARCH_PROVIDER = "key_search_provider"
        private const val KEY_SEARCH_INCLUDE_HIDDEN = "key_search_include_hidden"
        private const val KEY_SEARCH_START_APPS_COUNT = "key_search_start_apps_count"
        private const val KEY_SEARCH_WEB_SUGGEST = "key_search_web_suggest"
        private const val KEY_SEARCH_PLAY_STORE = "key_search_play_store"
        private const val KEY_GESTURE_SWIPE_UP_DRAWER = "key_gesture_swipe_up_drawer"
        private const val KEY_GESTURE_SWIPE_DOWN_SEARCH = "key_gesture_swipe_down_search"
        private const val KEY_GESTURE_SWIPE_DOWN_CLOSE_DRAWER = "key_gesture_swipe_down_close_drawer"
        private const val KEY_GESTURE_DOUBLE_TAP_TRUE_BLACK = "key_gesture_double_tap_true_black"
        private const val KEY_DISCOVER_MODE = "key_discover_mode"
        private const val KEY_AI_PROVIDER_TYPE = "key_ai_provider_type"
        private const val KEY_AI_API_KEY = "key_ai_api_key"
        private const val KEY_AI_BASE_URL = "key_ai_base_url"
        private const val KEY_AI_MODEL_NAME = "key_ai_model_name"
        private const val KEY_AI_AUTO_CATEGORIZE = "key_ai_auto_categorize"
        private const val KEY_AI_QUICK_ANSWER = "key_ai_quick_answer"
        private const val KEY_HIDDEN_CATEGORIES = "key_hidden_categories"
        private const val KEY_CATEGORY_ORDER = "key_category_order"
        private const val KEY_HONEYCOMB_ENABLED = "key_honeycomb_enabled"
        private const val KEY_HONEYCOMB_APP_COUNT = "key_honeycomb_app_count"
        private const val KEY_ICON_STYLE = "key_icon_style"
        private const val KEY_HOME_WIDGET_ID = "key_home_widget_id"
        private const val KEY_HOME_WIDGET_HEIGHT_DP = "key_home_widget_height_dp"
        private const val KEY_IDLE_DIM_ENABLED = "key_idle_dim_enabled"
        private const val KEY_LAST_UPDATE_CHECK_TIME = "key_last_update_check_time"
        private const val KEY_CUSTOM_BACKRONYM = "key_custom_backronym"
        private const val KEY_IDLE_DIM_DELAY_SEC = "key_idle_dim_delay_sec"
        private const val KEY_IDLE_DIM_ALPHA_PERCENT = "key_idle_dim_alpha_percent"
        private const val KEY_SCHEDULE_START_HOUR = "key_schedule_start_hour"
        private const val KEY_SCHEDULE_END_HOUR = "key_schedule_end_hour"
        private const val KEY_SWIPE_THRESHOLD_DP = "key_swipe_threshold_dp"
        private const val KEY_HONEYCOMB_INNER_RADIUS_DP = "key_honeycomb_inner_radius_dp"
        private const val KEY_HONEYCOMB_OUTER_RADIUS_DP = "key_honeycomb_outer_radius_dp"
        private const val KEY_PINNED_HONEYCOMB_PACKAGES = "key_pinned_honeycomb_packages"
        private const val KEY_SHOW_ANCHOR_MEMO = "key_show_anchor_memo"
        private const val KEY_SHOW_PROACTIVE_GLANCE = "key_show_proactive_glance"
        private const val KEY_GLANCE_ENV_TRIGGERS_ENABLED = "key_glance_env_triggers_enabled"
        private const val KEY_GLANCE_CALENDAR_ENABLED = "key_glance_calendar_enabled"
        private const val KEY_GLANCE_COUNTDOWN_ENABLED = "key_glance_countdown_enabled"
        private const val KEY_GLANCE_OVERUSE_ENABLED = "key_glance_overuse_enabled"
        private const val KEY_GLANCE_TRANSITION_ENABLED = "key_glance_transition_enabled"
        private const val KEY_TRANSITION_WINDOW_MINUTES = "key_transition_window_minutes"
        private const val KEY_CALENDAR_LOOKAHEAD_MINUTES = "key_calendar_lookahead_minutes"
        private const val KEY_COUNTDOWN_THRESHOLD_MINUTES = "key_countdown_threshold_minutes"
        private const val KEY_OVERUSE_THRESHOLD_MINUTES = "key_overuse_threshold_minutes"
        private const val KEY_HOME_WIFI_SSID = "key_home_wifi_ssid"
        private const val KEY_DRAWER_DEFAULT_TAB = "key_drawer_default_tab"
        private const val KEY_SETTINGS_BUTTON_ACTION = "key_settings_button_action"
        private const val KEY_FAVORITE_PACKAGES = "key_favorite_packages"
        private const val KEY_HOME_WIDGET_WIDTH_PERCENT = "key_home_widget_width_percent"
        private const val KEY_HOME_WIDGET_VERTICAL_POS = "key_home_widget_vertical_pos"
        private const val KEY_HOME_WIDGET_HORIZONTAL_ALIGN = "key_home_widget_horizontal_align"
        private const val KEY_HOME_WIDGET_VERTICAL_OFFSET_DP = "key_home_widget_vertical_offset_dp"
        private const val KEY_HOME_WIDGET_BG_ALPHA_PERCENT = "key_home_widget_bg_alpha_percent"
        private const val KEY_HOME_WIDGET_CORNER_RADIUS_DP = "key_home_widget_corner_radius_dp"
        private const val KEY_HOME_WIDGET_PADDING_DP = "key_home_widget_padding_dp"
        private const val KEY_HOME_WIDGET_SCROLLABLE_TOUCH = "key_home_widget_scrollable_touch"

        private val BACKUP_EXCLUDED_KEYS = setOf(
            KEY_LAST_UPDATE_CHECK_TIME,
            KEY_AI_API_KEY,
            KEY_HOME_WIDGET_ID,
            KEY_HOME_WIFI_SSID
        )
    }
}
