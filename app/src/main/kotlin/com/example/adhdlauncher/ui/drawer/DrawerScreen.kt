package com.example.adhdlauncher.ui.drawer

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adhdlauncher.data.AppCategory
import com.example.adhdlauncher.data.AppInfo
import com.example.adhdlauncher.data.DrawerDefaultTab
import com.example.adhdlauncher.data.DrawerSortOrder
import com.example.adhdlauncher.data.Handedness
import com.example.adhdlauncher.data.JapaneseSearchMatcher
import com.example.adhdlauncher.data.LauncherPreferences
import com.example.adhdlauncher.data.SettingsButtonAction
import com.example.adhdlauncher.ui.util.HexagonShape
import kotlinx.coroutines.delay

private sealed interface DrawerTab {
    data object RecentFrequent : DrawerTab
    data object Favorites : DrawerTab
    data class Category(val category: AppCategory) : DrawerTab
}

private fun DrawerDefaultTab.toDrawerTab(): DrawerTab = when (this) {
    DrawerDefaultTab.RECENT_FREQUENT -> DrawerTab.RecentFrequent
    DrawerDefaultTab.FAVORITES -> DrawerTab.Favorites
    DrawerDefaultTab.ALL -> DrawerTab.Category(AppCategory.ALL)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerScreen(
    apps: List<AppInfo>,
    preferences: LauncherPreferences,
    onAppClick: (AppInfo) -> Unit,
    onChangeAppCategory: (AppInfo, AppCategory) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onClose()
    }

    val context = LocalContext.current
    val autoOpenKeyboard by preferences.autoOpenKeyboard.collectAsState()
    val showCategoryBar by preferences.showCategoryBar.collectAsState()
    val stackFromBottom by preferences.stackFromBottom.collectAsState()
    val handedness by preferences.handedness.collectAsState()
    val sortOrder by preferences.drawerSortOrder.collectAsState()
    val columns by preferences.drawerColumns.collectAsState()
    val gestureSwipeDownCloseDrawer by preferences.gestureSwipeDownCloseDrawer.collectAsState()
    val categoryCustomNames by preferences.categoryCustomNames.collectAsState()
    val hiddenCategories by preferences.hiddenCategories.collectAsState()
    val categoryOrder by preferences.categoryOrder.collectAsState()
    val pinnedHoneycombPackages by preferences.pinnedHoneycombPackages.collectAsState()
    val favoritePackages by preferences.favoritePackages.collectAsState()
    val drawerDefaultTab by preferences.drawerDefaultTab.collectAsState()
    val settingsButtonAction by preferences.settingsButtonAction.collectAsState()
    val swipeThresholdDp by preferences.swipeThresholdDp.collectAsState()

    val visibleCategories = remember(categoryOrder, hiddenCategories) {
        categoryOrder.filter { it == AppCategory.ALL || it !in hiddenCategories }
    }
    val visibleTabs = remember(visibleCategories) {
        buildList<DrawerTab> {
            add(DrawerTab.RecentFrequent)
            add(DrawerTab.Favorites)
            visibleCategories.forEach { add(DrawerTab.Category(it)) }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember(drawerDefaultTab) { mutableStateOf(drawerDefaultTab.toDrawerTab()) }
    var longPressedApp by remember { mutableStateOf<AppInfo?>(null) }

    val density = LocalDensity.current
    val closeThresholdPx = remember(swipeThresholdDp, density) {
        with(density) { (swipeThresholdDp.dp * 1.5f).toPx() }
    }

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val gridState = rememberLazyGridState()

    // 設定がONの場合、ドロワーを開いた瞬間にキーボードを自動展開
    LaunchedEffect(autoOpenKeyboard) {
        if (autoOpenKeyboard) {
            delay(50)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // 選択中カテゴリが非表示化された場合は初期タブへ戻す
    LaunchedEffect(visibleTabs) {
        if (selectedTab !in visibleTabs) {
            selectedTab = drawerDefaultTab.toDrawerTab()
        }
    }
    LaunchedEffect(selectedTab, searchQuery) {
        gridState.scrollToItem(0)
    }

    // 下スワイプでドロワーを閉じる NestedScrollConnection
    // reverseLayout = true の場合も、index 0（最下段）が表示されており、かつそれ以上スクロールできない状態で下へ引っ張ると available.y > 0f が渡される
    val nestedScrollConnection = remember(gridState, gestureSwipeDownCloseDrawer, closeThresholdPx) {
        object : NestedScrollConnection {
            private var downwardDragAccumulated = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    downwardDragAccumulated = 0f
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (gestureSwipeDownCloseDrawer && source == NestedScrollSource.UserInput && available.y > 0f) {
                    downwardDragAccumulated += available.y
                    if (downwardDragAccumulated > closeThresholdPx) {
                        downwardDragAccumulated = 0f
                        keyboardController?.hide()
                        onClose()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                downwardDragAccumulated = 0f
                val isAtInitialPosition = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (gestureSwipeDownCloseDrawer && isAtInitialPosition && available.y > 650f) {
                    keyboardController?.hide()
                    onClose()
                }
                return Velocity.Zero
            }
        }
    }

    // ベースとなるフィルタ＆ソート済みリスト（非表示アプリを除外、日本語ローマ字・かな・漢字検索対応）
    val sortedApps = remember(apps, searchQuery, selectedTab, sortOrder, showCategoryBar, favoritePackages, columns) {
        val visibleApps = apps.filter { !it.isHidden }

        val usageRanked = visibleApps.sortedWith(
            compareByDescending<AppInfo> { it.contextScore * 3 + it.launchCount }
                .thenByDescending { it.lastLaunchTime }
                .thenByDescending { it.systemUsageScore }
                .thenBy { it.label.lowercase() }
        )

        val tabFiltered = if (searchQuery.isNotBlank()) {
            // 検索時は「よく使う / お気に入り / すべて」なら全アプリ横断検索、特定カテゴリのみカテゴリ内検索
            when (val tab = selectedTab) {
                is DrawerTab.Category -> if (tab.category == AppCategory.ALL || !showCategoryBar) {
                    visibleApps
                } else {
                    visibleApps.filter { it.category == tab.category }
                }
                else -> visibleApps
            }
        } else if (!showCategoryBar) {
            visibleApps
        } else {
            when (val tab = selectedTab) {
                DrawerTab.RecentFrequent -> usageRanked.take((columns * 5).coerceIn(15, 25))
                DrawerTab.Favorites -> {
                    val favSet = favoritePackages.toSet()
                    val byPkg = visibleApps.associateBy { it.packageName }
                    favoritePackages.mapNotNull { byPkg[it] } +
                        visibleApps.filter { it.packageName in favSet && it.packageName !in favoritePackages }
                }
                is DrawerTab.Category -> if (tab.category == AppCategory.ALL) {
                    visibleApps
                } else {
                    visibleApps.filter { it.category == tab.category }
                }
            }
        }

        val searchFiltered = if (searchQuery.isBlank()) {
            tabFiltered
        } else {
            tabFiltered.filter { app ->
                JapaneseSearchMatcher.matches(app, searchQuery)
            }
        }

        // お気に入りタブ（未検索時）は登録順を維持し、それ以外は設定ソート順を適用
        if (selectedTab == DrawerTab.Favorites && searchQuery.isBlank() && showCategoryBar) {
            searchFiltered
        } else {
            when (sortOrder) {
                DrawerSortOrder.USAGE_FREQUENCY -> {
                    searchFiltered.sortedWith(
                        compareByDescending<AppInfo> { it.contextScore * 3 + it.launchCount }
                            .thenByDescending { it.lastLaunchTime }
                            .thenByDescending { it.systemUsageScore }
                            .thenBy { it.label.lowercase() }
                    )
                }
                DrawerSortOrder.ALPHABETICAL -> {
                    searchFiltered.sortedBy { it.label.lowercase() }
                }
            }
        }
    }

    // 下段優先配置（reverseLayout）有効判定
    val useBottomStack = stackFromBottom

    // 行単位（columns個ずつ）で利き手方向に並べる（上下配置に関わらず右利きは常に右端基準・左利きは左端基準）
    val arrangedSlots: List<AppInfo?> = remember(
        sortedApps,
        columns,
        handedness
    ) {
        arrangeDrawerGridSlots(sortedApps, columns, handedness)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .systemBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 1. メインアプリグリッド（reverseLayout による自然な下積み＆上スクロール対応）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(nestedScrollConnection),
                contentAlignment = if (useBottomStack) Alignment.BottomCenter else Alignment.TopCenter
            ) {
                if (arrangedSlots.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedTab == DrawerTab.Favorites && searchQuery.isBlank()) {
                                "お気に入りアプリがありません\nアプリを長押しして「お気に入りに追加」できます"
                            } else {
                                "一致するアプリがありません"
                            },
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        reverseLayout = useBottomStack,
                        verticalArrangement = Arrangement.spacedBy(
                            space = 12.dp,
                            alignment = if (useBottomStack) Alignment.Bottom else Alignment.Top
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 4.dp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(
                            items = arrangedSlots,
                            key = { index, app ->
                                if (app != null) {
                                    "${app.packageName}:${app.activityName}"
                                } else {
                                    "empty_slot_$index"
                                }
                            }
                        ) { _, app ->
                            if (app != null) {
                                AppGridItem(
                                    app = app,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { longPressedApp = app }
                                )
                            } else {
                                Spacer(modifier = Modifier.height(82.dp))
                            }
                        }
                    }
                }
            }

            // 2. 下部親指ゾーン: タブバー（よく使う / お気に入り / すべて / 各カテゴリ・利き手連動で親指側から配置）
            if (showCategoryBar) {
                LazyRow(
                    reverseLayout = (handedness == Handedness.RIGHT),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    items(visibleTabs) { tab ->
                        val isSelected = (tab == selectedTab)
                        val label = when (tab) {
                            DrawerTab.RecentFrequent -> "よく使う"
                            DrawerTab.Favorites -> "お気に入り"
                            is DrawerTab.Category -> categoryCustomNames[tab.category] ?: tab.category.displayName
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.85f)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.12f)
                            ),
                            border = null,
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }
            }

            // 3. 最下部: 検索バー ＋ 設定アイコン（利き手対称配置・タップ先切替＋長押しで常にランチャー設定）
            @Composable
            fun DrawerSettingsShortcutButton() {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .combinedClickable(
                            onClick = {
                                keyboardController?.hide()
                                when (settingsButtonAction) {
                                    SettingsButtonAction.LAUNCHER_SETTINGS -> onOpenSettings()
                                    SettingsButtonAction.ANDROID_SETTINGS -> {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                }
                            },
                            onLongClick = {
                                keyboardController?.hide()
                                onOpenSettings()
                            }
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = if (settingsButtonAction == SettingsButtonAction.ANDROID_SETTINGS) {
                            "Android設定を開く（長押しでランチャー設定）"
                        } else {
                            "設定"
                        },
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (handedness == Handedness.LEFT) {
                    DrawerSettingsShortcutButton()
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "アプリを検索",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "検索",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "クリア",
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    keyboardController?.hide()
                                    onClose()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "閉じる",
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White.copy(alpha = 0.5f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.1f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )

                if (handedness == Handedness.RIGHT) {
                    DrawerSettingsShortcutButton()
                }
            }
        }
    }

    // A案: アプリアイコン長押しメニュー（カテゴリ手動変更・非表示・アプリ情報）
    longPressedApp?.let { targetApp ->
        AlertDialog(
            onDismissRequest = { longPressedApp = null },
            containerColor = Color(0xFF16181E),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = targetApp.label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "所属カテゴリを変更",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF90CAF9)
                    )
                    categoryOrder.filter { it != AppCategory.ALL }.forEach { cat ->
                        val isCurrent = (targetApp.category == cat)
                        val catLabel = categoryCustomNames[cat] ?: cat.displayName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) Color(0xFF2979FF).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = {
                                        onChangeAppCategory(targetApp, cat)
                                        longPressedApp = null
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = catLabel,
                                    fontSize = 14.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = Color.White
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "現在",
                                        fontSize = 11.sp,
                                        color = Color(0xFF90CAF9)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    val isFavorite = targetApp.packageName in favoritePackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {
                                    val added = preferences.toggleFavoritePackage(targetApp.packageName)
                                    val msg = if (added) "お気に入りに追加しました" else "お気に入りから解除しました"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    longPressedApp = null
                                }
                            )
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (isFavorite) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isFavorite) "お気に入りから解除" else "お気に入りに追加",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    val isPinnedToHoneycomb = targetApp.packageName in pinnedHoneycombPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {
                                    val ok = preferences.togglePinnedHoneycombPackage(targetApp.packageName)
                                    val msg = when {
                                        isPinnedToHoneycomb -> "ハニカム固定を解除しました"
                                        ok -> "ハニカム展開に固定しました"
                                        else -> "固定できるのは最大4個までです"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    longPressedApp = null
                                }
                            )
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            tint = if (isPinnedToHoneycomb) Color(0xFF80CBC4) else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isPinnedToHoneycomb) "ハニカム展開から固定解除" else "ハニカム展開に固定する（最大4個）",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {
                                    onHideApp(targetApp)
                                    longPressedApp = null
                                }
                            )
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = Color(0xFFFFB74D),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "ドロワーから非表示にする",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {
                                    longPressedApp = null
                                    try {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", targetApp.packageName, null)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                }
                            )
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "アプリ情報・アンインストール",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedApp = null }) {
                    Text("閉じる", color = Color(0xFF90CAF9))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridItem(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(82.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        val iconBitmap = app.iconBitmap
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .size(50.dp)
                    .clip(HexagonShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(HexagonShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.take(1),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = app.label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * ドロワーグリッドの行単位パディング＆利き手方向並び替え（Pure Kotlin テスト可能関数）
 */
internal fun arrangeDrawerGridSlots(
    sortedApps: List<AppInfo>,
    columns: Int,
    handedness: Handedness
): List<AppInfo?> {
    if (sortedApps.isEmpty()) return emptyList()
    val safeColumns = columns.coerceAtLeast(1)
    return sortedApps.chunked(safeColumns).flatMap { chunk ->
        val padded: List<AppInfo?> = if (chunk.size < safeColumns) {
            chunk + List(safeColumns - chunk.size) { null }
        } else {
            chunk
        }
        if (handedness == Handedness.RIGHT) {
            padded.reversed()
        } else {
            padded
        }
    }
}
