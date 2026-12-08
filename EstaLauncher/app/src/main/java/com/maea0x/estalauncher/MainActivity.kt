package com.maea0x.estalauncher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private companion object {
        const val REQUEST_PICK_WIDGET = 9002
        const val REQUEST_BIND_WIDGET = 9003
    }

    private lateinit var appRepository: AppRepository
    private lateinit var widgetHostManager: HarmonyWidgetHostManager
    private lateinit var storageManager: LauncherStorageManager
    private lateinit var iconPackManager: IconPackManager

    private var stackedWidgetsState = mutableStateOf<List<StackedWidgetItem>>(emptyList())
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // البقاء في الشاشة الرئيسية عند الضغط على زر الرجوع
            }
        })

        appRepository = AppRepository(applicationContext)
        widgetHostManager = HarmonyWidgetHostManager(applicationContext)
        storageManager = LauncherStorageManager(applicationContext)
        iconPackManager = IconPackManager(applicationContext)

        stackedWidgetsState.value = listOf(
            StackedWidgetItem(appWidgetId = -1, label = "الطقس والساعة"),
            StackedWidgetItem(appWidgetId = -2, label = "التقويم والمهام")
        )

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()

            var baseApps by remember { mutableStateOf<List<LauncherAppItem>>(emptyList()) }
            var displayedApps by remember { mutableStateOf<List<LauncherAppItem>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }
            var prefs by remember { mutableStateOf(LauncherUiPreferences()) }
            var reloadTrigger by remember { mutableIntStateOf(0) }

            var expandedFolder by remember { mutableStateOf<LargeFolderModel?>(null) }
            var showSettings by remember { mutableStateOf(false) }
            var showDrawer by remember { mutableStateOf(false) }
            var showControlCenter by remember { mutableStateOf(false) }
            var showIconPacks by remember { mutableStateOf(false) }
            var installedIconPacks by remember { mutableStateOf<List<InstalledIconPack>>(emptyList()) }

            var snippetApp by remember { mutableStateOf<LauncherAppItem?>(null) }
            var snippetShortcuts by remember { mutableStateOf<List<AppQuickShortcut>>(emptyList()) }

            val stackedWidgets by stackedWidgetsState

            fun persistState(currentPrefs: LauncherUiPreferences, currentApps: List<LauncherAppItem>) {
                storageManager.saveLayout(
                    SavedLauncherLayout(
                        prefs = currentPrefs,
                        dockPackages = currentApps.take(4).map { it.packageName },
                        folder = if (currentApps.size >= 4) {
                            SavedFolderData(
                                id = "folder_featured",
                                title = "المجموعة السريعة",
                                packageNames = currentApps.take(12).map { it.packageName }
                            )
                        } else {
                            null
                        },
                        widgetIds = stackedWidgets.map { it.appWidgetId }.filter { it > 0 }
                    )
                )
            }

            suspend fun applyIconPack(
                sourceApps: List<LauncherAppItem>,
                packPackage: String?
            ): List<LauncherAppItem> = withContext(Dispatchers.IO) {
                val pm = applicationContext.packageManager
                val compMap = if (packPackage != null) {
                    iconPackManager.loadComponentMap(packPackage)
                } else {
                    emptyMap()
                }

                sourceApps.map { app ->
                    val drawable = if (packPackage != null) {
                        iconPackManager.resolveDrawableFromPack(
                            iconPackPackage = packPackage,
                            componentMap = compMap,
                            packageName = app.packageName,
                            className = app.className
                        ) ?: runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()
                    } else {
                        runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()
                    }

                    app.copy(icon = SquircleIconProcessor.drawableToSquircleBitmap(drawable))
                }
            }

            DisposableEffect(context) {
                val receiver = AppPackageReceiver {
                    reloadTrigger += 1
                }
                AppPackageReceiver.register(context, receiver)
                onDispose {
                    AppPackageReceiver.unregister(context, receiver)
                }
            }

            LaunchedEffect(reloadTrigger) {
                isLoading = true
                val saved = storageManager.loadLayout()
                val activePrefs = saved?.prefs ?: prefs
                if (saved != null) {
                    prefs = activePrefs
                    val restoredWidgets = saved.widgetIds.mapNotNull { widgetId ->
                        val hostView = widgetHostManager.createHostView(this@MainActivity, widgetId)
                            ?: return@mapNotNull null
                        val info = widgetHostManager.appWidgetManager.getAppWidgetInfo(widgetId)
                        StackedWidgetItem(
                            appWidgetId = widgetId,
                            label = info?.loadLabel(packageManager)?.takeIf { it.isNotBlank() }
                                ?: "ودجت #$widgetId",
                            hostView = hostView
                        )
                    }
                    if (restoredWidgets.isNotEmpty()) {
                        stackedWidgetsState.value = restoredWidgets
                    }
                }

                val loadedApps = appRepository.loadInstalledApps()
                baseApps = loadedApps
                displayedApps = applyIconPack(loadedApps, activePrefs.iconPackPackage)
                installedIconPacks = iconPackManager.discoverIconPacks()
                isLoading = false
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = androidx.compose.ui.graphics.Color.Transparent
            ) {
                EstaLauncherHome(
                    apps = displayedApps,
                    isLoading = isLoading,
                    prefs = prefs,
                    stackedWidgets = stackedWidgets,
                    onAppClick = { app -> launchAppSafely(app) },
                    onAppSwipeUp = { app ->
                        snippetShortcuts =
                            AppShortcutsHelper.getShortcutsForPackage(this@MainActivity, app.packageName)
                        snippetApp = app
                    },
                    onExpandFolder = { folder -> expandedFolder = folder },
                    onAddWidgetClick = { startWidgetSelectionFlow() },
                    onOpenDrawer = { showDrawer = true },
                    onOpenIconPacks = {
                        scope.launch {
                            installedIconPacks = iconPackManager.discoverIconPacks()
                            showIconPacks = true
                        }
                    },
                    onOpenControlCenter = { showControlCenter = true },
                    onOpenSettings = { showSettings = true }
                )

                expandedFolder?.let { folder ->
                    ExpandedFolderDialog(
                        folder = folder,
                        onLaunchApp = { app -> launchAppSafely(app) },
                        onDismiss = { expandedFolder = null }
                    )
                }

                if (showDrawer) {
                    AppDrawerDialog(
                        apps = displayedApps,
                        columns = prefs.gridColumns,
                        iconSize = prefs.iconSizeDp.dp,
                        onAppClick = { app -> launchAppSafely(app) },
                        onAppSwipeUp = { app ->
                            snippetShortcuts = AppShortcutsHelper.getShortcutsForPackage(
                                this@MainActivity,
                                app.packageName
                            )
                            snippetApp = app
                        },
                        onDismiss = { showDrawer = false }
                    )
                }

                if (showIconPacks) {
                    IconPackPickerDialog(
                        packs = installedIconPacks,
                        selectedPackage = prefs.iconPackPackage,
                        onSelectPack = { selectedPkg ->
                            val updatedPrefs = prefs.copy(iconPackPackage = selectedPkg)
                            prefs = updatedPrefs
                            persistState(updatedPrefs, baseApps)
                            scope.launch {
                                displayedApps = applyIconPack(baseApps, selectedPkg)
                            }
                        },
                        onDismiss = { showIconPacks = false }
                    )
                }

                if (showControlCenter) {
                    ControlCenterDialog(
                        currentTheme = prefs.themeMode,
                        currentAccentHex = prefs.accentColorHex,
                        onThemeChange = { mode ->
                            val updatedPrefs = prefs.copy(themeMode = mode)
                            prefs = updatedPrefs
                            persistState(updatedPrefs, baseApps)
                        },
                        onAccentChange = { hex ->
                            val updatedPrefs = prefs.copy(accentColorHex = hex)
                            prefs = updatedPrefs
                            persistState(updatedPrefs, baseApps)
                        },
                        onOpenWallpaperPicker = {
                            SystemQuickActions.openWallpaperPicker(this@MainActivity)
                        },
                        onOpenFullSettings = { showSettings = true },
                        onDismiss = { showControlCenter = false }
                    )
                }

                snippetApp?.let { targetApp ->
                    AppSnippetPopupDialog(
                        app = targetApp,
                        shortcuts = snippetShortcuts,
                        onShortcutClick = { sc ->
                            AppShortcutsHelper.startShortcut(this@MainActivity, sc)
                        },
                        onOpenApp = { launchAppSafely(targetApp) },
                        onOpenAppInfo = {
                            AppShortcutsHelper.openAppInfo(this@MainActivity, targetApp.packageName)
                        },
                        onDismiss = { snippetApp = null }
                    )
                }

                if (showSettings) {
                    LauncherSettingsDialog(
                        currentPrefs = prefs,
                        onPreferencesChange = { updated ->
                            prefs = updated
                            persistState(updated, baseApps)
                        },
                        onAddWidgetToStack = { startWidgetSelectionFlow() },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
    }

    override fun onStop() {
        widgetHostManager.stopListening()
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != Activity.RESULT_OK || data == null) {
            if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
                (requestCode == REQUEST_PICK_WIDGET || requestCode == REQUEST_BIND_WIDGET)
            ) {
                widgetHostManager.appWidgetHost.deleteAppWidgetId(pendingWidgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
            return
        }

        when (requestCode) {
            REQUEST_PICK_WIDGET -> {
                val widgetId = data.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

                val info = widgetHostManager.appWidgetManager.getAppWidgetInfo(widgetId)
                if (info != null) {
                    attachWidgetToStack(widgetId)
                } else {
                    pendingWidgetId = widgetId
                    val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching {
                        startActivityForResult(bindIntent, REQUEST_BIND_WIDGET)
                    }.onFailure {
                        attachWidgetToStack(widgetId)
                    }
                }
            }

            REQUEST_BIND_WIDGET -> {
                val widgetId = data.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    pendingWidgetId
                )
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    attachWidgetToStack(widgetId)
                }
            }
        }
    }

    private fun startWidgetSelectionFlow() {
        val allocatedId = widgetHostManager.appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = allocatedId
        val launched = EmuiLauncherHelper.launchWidgetPicker(
            activity = this,
            appWidgetId = allocatedId,
            requestCode = REQUEST_PICK_WIDGET
        )
        if (!launched) {
            widgetHostManager.appWidgetHost.deleteAppWidgetId(allocatedId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            Toast.makeText(this, "تعذر فتح منتقي الودجات", Toast.LENGTH_SHORT).show()
        }
    }

    private fun attachWidgetToStack(widgetId: Int) {
        val info = widgetHostManager.appWidgetManager.getAppWidgetInfo(widgetId)
        val hostView = widgetHostManager.createHostView(this, widgetId)
        val label = info?.loadLabel(packageManager)?.takeIf { it.isNotBlank() } ?: "ودجت #$widgetId"

        val updatedList = stackedWidgetsState.value
            .filterNot { it.appWidgetId < 0 }
            .toMutableList()
            .apply {
                add(
                    StackedWidgetItem(
                        appWidgetId = widgetId,
                        label = label,
                        hostView = hostView
                    )
                )
            }

        stackedWidgetsState.value = updatedList
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

        val currentSaved = storageManager.loadLayout()
        storageManager.saveLayout(
            SavedLauncherLayout(
                prefs = currentSaved?.prefs ?: LauncherUiPreferences(),
                dockPackages = currentSaved?.dockPackages.orEmpty(),
                folder = currentSaved?.folder,
                widgetIds = updatedList.map { it.appWidgetId }.filter { it > 0 }
            )
        )
    }

    private fun launchAppSafely(app: LauncherAppItem) {
        val launched = appRepository.launchApp(app)
        if (!launched) {
            Toast.makeText(this, "تعذر تشغيل ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun EstaLauncherHome(
    apps: List<LauncherAppItem>,
    isLoading: Boolean,
    prefs: LauncherUiPreferences,
    stackedWidgets: List<StackedWidgetItem>,
    onAppClick: (LauncherAppItem) -> Unit,
    onAppSwipeUp: (LauncherAppItem) -> Unit,
    onExpandFolder: (LargeFolderModel) -> Unit,
    onAddWidgetClick: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenIconPacks: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val dockApps = remember(apps) { apps.take(4) }
    val largeFolder = remember(apps) {
        if (apps.size >= 4) {
            LargeFolderModel(
                id = "folder_featured",
                title = "المجموعة السريعة",
                apps = apps.take(12)
            )
        } else {
            null
        }
    }
    val gridApps = remember(apps) {
        if (apps.size > 4) apps.drop(4) else apps
    }
    val widgetStack = remember(stackedWidgets) {
        WidgetStackModel(
            id = "stack_primary",
            title = "بطاقات الخدمة",
            widgets = stackedWidgets
        )
    }

    val chipBg = androidx.compose.ui.graphics.Color(prefs.accentColorHex).copy(alpha = 0.28f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopActionChip(title = "التطبيقات", bg = chipBg, onClick = onOpenDrawer)
            TopActionChip(title = "الأيقونات", bg = chipBg, onClick = onOpenIconPacks)
            TopActionChip(title = "التحكم", bg = chipBg, onClick = onOpenControlCenter)
            TopActionChip(title = "EMUI", bg = chipBg, onClick = onOpenSettings)
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WidgetStackContainer(
                    stack = widgetStack,
                    onAddWidgetClick = onAddWidgetClick
                )

                if (largeFolder != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        LargeFolderCard(
                            folder = largeFolder,
                            onLaunchApp = onAppClick,
                            onExpandFolder = onExpandFolder
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            gridApps.take(2).forEach { app ->
                                SwipeUpAppTile(
                                    app = app,
                                    iconSize = prefs.iconSizeDp.dp,
                                    showLabel = true,
                                    onClick = { onAppClick(app) },
                                    onSwipeUp = onAppSwipeUp
                                )
                            }
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(prefs.gridColumns),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val remainingApps = if (largeFolder != null && gridApps.size > 2) {
                        gridApps.drop(2)
                    } else {
                        gridApps
                    }

                    items(remainingApps, key = { "${it.packageName}/${it.className}" }) { app ->
                        SwipeUpAppTile(
                            app = app,
                            iconSize = prefs.iconSizeDp.dp,
                            showLabel = true,
                            onClick = { onAppClick(app) },
                            onSwipeUp = onAppSwipeUp
                        )
                    }
                }
            }
        }

        if (dockApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        SwipeUpAppTile(
                            app = app,
                            iconSize = prefs.iconSizeDp.dp,
                            showLabel = false,
                            onClick = { onAppClick(app) },
                            onSwipeUp = onAppSwipeUp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopActionChip(
    title: String,
    bg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = androidx.compose.ui.graphics.Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
