package com.mintdroid.launcher.ui.desktop

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.Settings
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.mintdroid.launcher.connect.MintConnectBus
import com.mintdroid.launcher.model.AppWindow
import com.mintdroid.launcher.model.DesktopShortcut
import com.mintdroid.launcher.model.DesktopToast
import com.mintdroid.launcher.model.InstalledApp
import com.mintdroid.launcher.model.MintAccent
import com.mintdroid.launcher.model.MintThemeMode
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WallpaperStyle
import com.mintdroid.launcher.model.WindowSnapMode
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.ui.theme.MintColors
import com.mintdroid.launcher.ui.windows.BrowserWindow
import com.mintdroid.launcher.ui.windows.CalculatorWindow
import com.mintdroid.launcher.ui.windows.CameraWindow
import com.mintdroid.launcher.ui.windows.ComputerWindow
import com.mintdroid.launcher.ui.windows.ImageViewerWindow
import com.mintdroid.launcher.ui.windows.MintConnectWindow
import com.mintdroid.launcher.ui.windows.NemoWindow
import com.mintdroid.launcher.ui.windows.RecorderWindow
import com.mintdroid.launcher.ui.windows.SettingsWindow
import com.mintdroid.launcher.ui.windows.SystemMonitorWindow
import com.mintdroid.launcher.ui.windows.TerminalWindow
import com.mintdroid.launcher.ui.windows.TrashWindow
import com.mintdroid.launcher.ui.windows.WelcomeWindow
import com.mintdroid.launcher.ui.windows.XedWindow
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MintDesktopScreen(
    themeMode: MintThemeMode,
    accent: MintAccent,
    onSelectThemeMode: (MintThemeMode) -> Unit,
    onSelectAccent: (MintAccent) -> Unit,
    installedApps: List<InstalledApp>,
    systemStatus: SystemStatusState,
    onRefreshStatus: () -> Unit,
    onRefreshApps: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onStartWifiServer: () -> Unit,
    onStopWifiServer: () -> Unit,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mintdroid_prefs", Context.MODE_PRIVATE) }
    val connectState by MintConnectBus.state.collectAsState()

    var wallpaperStyle by remember {
        val saved = prefs.getString("wallpaper", WallpaperStyle.MINT_Y_DARK.name)
        mutableStateOf(WallpaperStyle.entries.firstOrNull { it.name == saved } ?: WallpaperStyle.MINT_Y_DARK)
    }
    var customWallpaperPath by remember { mutableStateOf(prefs.getString("custom_wallpaper", null)) }
    var lockPin by remember { mutableStateOf(prefs.getString("lock_pin", "") ?: "") }
    var showWelcomeAtStartup by remember { mutableStateOf(prefs.getBoolean("show_welcome", true)) }
    var pinnedPackages by remember {
        mutableStateOf(prefs.getStringSet("pinned_pkgs", emptySet())?.toSet() ?: emptySet())
    }

    val windows = remember { mutableStateListOf<AppWindow>() }
    var currentWorkspace by remember { mutableIntStateOf(0) }
    var focusedWindowId by remember { mutableStateOf<String?>(null) }
    var nextZ by remember { mutableIntStateOf(10) }

    var isMenuOpen by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showPowerDialog by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf(TrayPopupType.NONE) }
    var showDesktopMenu by remember { mutableStateOf(false) }
    val toasts = remember { mutableStateListOf<DesktopToast>() }

    fun showToast(title: String, message: String) {
        toasts.add(DesktopToast(System.nanoTime(), title, message))
    }

    fun openWindow(type: WindowType, initialPath: String? = null) {
        isMenuOpen = false
        activePopup = TrayPopupType.NONE
        val existing = windows.firstOrNull {
            it.type == type &&
                it.workspaceIndex == currentWorkspace &&
                (initialPath == null || it.initialPath == initialPath)
        }
        if (existing != null) {
            val idx = windows.indexOf(existing)
            nextZ++
            windows[idx] = existing.copy(isMinimized = false, zIndex = nextZ)
            focusedWindowId = existing.id
            return
        }

        val title = when (type) {
            WindowType.COMPUTER -> "Computer"
            WindowType.NEMO -> "Nemo — Files"
            WindowType.TERMINAL -> "Terminal"
            WindowType.XED -> "Xed — Text Editor"
            WindowType.BROWSER -> "Mint Browser"
            WindowType.CALCULATOR -> "Calculator"
            WindowType.SYSTEM_MONITOR -> "System Monitor"
            WindowType.MINT_CONNECT -> "Mint Connect (Wi-Fi)"
            WindowType.CAMERA -> "Mint Camera"
            WindowType.RECORDER -> "Sound Recorder"
            WindowType.SETTINGS -> "System Settings"
            WindowType.WELCOME -> "Welcome to Linux Mint"
            WindowType.TRASH -> "Trash"
            WindowType.IMAGE_VIEWER -> "Pix — Image Viewer"
        }
        nextZ++
        val offsetStep = (windows.size % 5) * 26f
        val win = AppWindow(
            id = "${type.name}_${System.nanoTime()}",
            type = type,
            title = title,
            offsetX = 24f + offsetStep,
            offsetY = 24f + offsetStep,
            zIndex = nextZ,
            workspaceIndex = currentWorkspace,
            initialPath = initialPath
        )
        windows.add(win)
        focusedWindowId = win.id
    }

    LaunchedEffect(Unit) {
        if (showWelcomeAtStartup && windows.none { it.type == WindowType.WELCOME }) {
            openWindow(WindowType.WELCOME)
        }
    }

    LaunchedEffect(toasts.size) {
        if (toasts.isNotEmpty()) {
            delay(3500)
            if (toasts.isNotEmpty()) toasts.removeAt(0)
        }
    }

    LaunchedEffect(Unit) {
        MintConnectBus.toasts.collect { (title, msg) ->
            showToast(title, msg)
        }
    }

    LaunchedEffect(Unit) {
        MintConnectBus.launchRequests.collect { pkg ->
            AppRepository.launchApp(context, pkg)
        }
    }

    fun focusWindow(win: AppWindow) {
        val idx = windows.indexOfFirst { it.id == win.id }
        if (idx >= 0) {
            nextZ++
            windows[idx] = windows[idx].copy(isMinimized = false, zIndex = nextZ)
            focusedWindowId = win.id
        }
    }

    fun toggleShowDesktop() {
        val wsIndices = windows.mapIndexedNotNull { i, w -> if (w.workspaceIndex == currentWorkspace) i else null }
        val anyVisible = wsIndices.any { !windows[it].isMinimized }
        for (i in wsIndices) {
            windows[i] = windows[i].copy(isMinimized = anyVisible)
        }
        if (anyVisible) focusedWindowId = null
    }

    fun togglePin(app: InstalledApp) {
        val updated = if (pinnedPackages.contains(app.packageName)) {
            pinnedPackages - app.packageName
        } else {
            pinnedPackages + app.packageName
        }
        pinnedPackages = updated
        prefs.edit().putStringSet("pinned_pkgs", updated).apply()
    }

    val desktopShortcuts = remember(installedApps, pinnedPackages) {
        val builtIn = listOf(
            DesktopShortcut.BuiltIn("computer", "Computer", WindowType.COMPUTER),
            DesktopShortcut.BuiltIn("home", "Home", WindowType.NEMO, Environment.getExternalStorageDirectory().absolutePath),
            DesktopShortcut.BuiltIn("trash", "Trash", WindowType.TRASH),
            DesktopShortcut.BuiltIn("nemo", "Nemo Files", WindowType.NEMO),
            DesktopShortcut.BuiltIn("terminal", "Terminal", WindowType.TERMINAL),
            DesktopShortcut.BuiltIn("xed", "Xed Editor", WindowType.XED),
            DesktopShortcut.BuiltIn("browser", "Browser", WindowType.BROWSER),
            DesktopShortcut.BuiltIn("calc", "Calculator", WindowType.CALCULATOR),
            DesktopShortcut.BuiltIn("sysmon", "Sys Monitor", WindowType.SYSTEM_MONITOR),
            DesktopShortcut.BuiltIn("connect", "Mint Connect", WindowType.MINT_CONNECT),
            DesktopShortcut.BuiltIn("camera", "Camera", WindowType.CAMERA),
            DesktopShortcut.BuiltIn("recorder", "Recorder", WindowType.RECORDER),
            DesktopShortcut.BuiltIn("welcome", "Welcome", WindowType.WELCOME),
            DesktopShortcut.BuiltIn("settings", "Settings", WindowType.SETTINGS)
        )
        val pinned = installedApps
            .filter { pinnedPackages.contains(it.packageName) }
            .map { DesktopShortcut.AndroidApp(it) }
        builtIn + pinned
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintColors.DesktopBg)) {
            // Desktop Area (above panel)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                isMenuOpen = false
                                activePopup = TrayPopupType.NONE
                            },
                            onLongPress = {
                                isMenuOpen = false
                                activePopup = TrayPopupType.NONE
                                showDesktopMenu = true
                            }
                        )
                    }
            ) {
                MintWallpaper(style = wallpaperStyle, customImagePath = customWallpaperPath)

                // Desktop Icons Grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(86.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().statusBarsPadding()
                ) {
                    items(desktopShortcuts, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = {
                                        isMenuOpen = false
                                        activePopup = TrayPopupType.NONE
                                        when (item) {
                                            is DesktopShortcut.BuiltIn -> openWindow(item.windowType, item.initialPath)
                                            is DesktopShortcut.AndroidApp -> AppRepository.launchApp(context, item.app.packageName)
                                        }
                                    },
                                    onLongClick = {
                                        if (item is DesktopShortcut.AndroidApp) togglePin(item.app)
                                        else showDesktopMenu = true
                                    }
                                )
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (item) {
                                is DesktopShortcut.BuiltIn -> {
                                    if (item.id == "home") MintHomeFolderIcon(size = 44.dp)
                                    else MintWindowIcon(type = item.windowType, size = 44.dp)
                                }
                                is DesktopShortcut.AndroidApp -> {
                                    if (item.app.icon != null) {
                                        Image(
                                            bitmap = item.app.icon,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Android, null, tint = MintColors.MintGreen, modifier = Modifier.size(44.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = item.label,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .background(Color(0x55000000), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Desktop Context Menu
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DropdownMenu(expanded = showDesktopMenu, onDismissRequest = { showDesktopMenu = false }) {
                        DropdownMenuItem(text = { Text("Create New Document (Xed)") }, onClick = {
                            showDesktopMenu = false
                            openWindow(WindowType.XED)
                        })
                        DropdownMenuItem(text = { Text("Open in Terminal") }, onClick = {
                            showDesktopMenu = false
                            openWindow(WindowType.TERMINAL)
                        })
                        DropdownMenuItem(text = { Text("Open Nemo Files") }, onClick = {
                            showDesktopMenu = false
                            openWindow(WindowType.NEMO)
                        })
                        DropdownMenuItem(text = { Text("System Monitor") }, onClick = {
                            showDesktopMenu = false
                            openWindow(WindowType.SYSTEM_MONITOR)
                        })
                        DropdownMenuItem(text = { Text("Change Desktop Background") }, onClick = {
                            showDesktopMenu = false
                            openWindow(WindowType.SETTINGS)
                        })
                        DropdownMenuItem(text = { Text("Lock Desktop") }, onClick = {
                            showDesktopMenu = false
                            isLocked = true
                        })
                        DropdownMenuItem(text = { Text("Refresh Desktop & Apps") }, onClick = {
                            showDesktopMenu = false
                            onRefreshApps()
                            onRefreshStatus()
                        })
                    }
                }

                // Open Cinnamon Windows (current workspace)
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    for (win in windows.filter { it.workspaceIndex == currentWorkspace }.sortedBy { it.zIndex }) {
                        CinnamonWindowFrame(
                            window = win,
                            isFocused = win.id == focusedWindowId,
                            onFocus = { focusWindow(win) },
                            onMove = { dx, dy ->
                                val idx = windows.indexOfFirst { it.id == win.id }
                                if (idx >= 0) {
                                    windows[idx] = windows[idx].copy(
                                        offsetX = windows[idx].offsetX + dx,
                                        offsetY = windows[idx].offsetY + dy
                                    )
                                }
                            },
                            onResize = { dwDp, dhDp ->
                                val idx = windows.indexOfFirst { it.id == win.id }
                                if (idx >= 0) {
                                    windows[idx] = windows[idx].copy(
                                        widthDp = (windows[idx].widthDp + dwDp).coerceAtLeast(280f),
                                        heightDp = (windows[idx].heightDp + dhDp).coerceAtLeast(240f)
                                    )
                                }
                            },
                            onMinimize = {
                                val idx = windows.indexOfFirst { it.id == win.id }
                                if (idx >= 0) {
                                    windows[idx] = windows[idx].copy(isMinimized = true)
                                    if (focusedWindowId == win.id) focusedWindowId = null
                                }
                            },
                            onSetSnapMode = { mode ->
                                val idx = windows.indexOfFirst { it.id == win.id }
                                if (idx >= 0) {
                                    windows[idx] = windows[idx].copy(snapMode = mode)
                                }
                            },
                            onClose = {
                                windows.removeAll { it.id == win.id }
                                if (focusedWindowId == win.id) {
                                    focusedWindowId = windows.lastOrNull { it.workspaceIndex == currentWorkspace && !it.isMinimized }?.id
                                }
                            }
                        ) {
                            when (win.type) {
                                WindowType.COMPUTER -> ComputerWindow(
                                    onOpenFolder = { path -> openWindow(WindowType.NEMO, path) }
                                )
                                WindowType.NEMO -> NemoWindow(
                                    initialPath = win.initialPath,
                                    hasStoragePermission = systemStatus.hasStoragePermission,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onOpenImage = { path -> openWindow(WindowType.IMAGE_VIEWER, path) },
                                    onOpenTextFile = { path -> openWindow(WindowType.XED, path) },
                                    onOpenTrash = { openWindow(WindowType.TRASH) },
                                    onOpenInTerminal = { path -> openWindow(WindowType.TERMINAL, path) },
                                    onSetWallpaper = { path ->
                                        customWallpaperPath = path
                                        prefs.edit().putString("custom_wallpaper", path).apply()
                                        showToast("Wallpaper Updated", "Applied custom wallpaper")
                                    }
                                )
                                WindowType.TERMINAL -> TerminalWindow(
                                    initialPath = win.initialPath,
                                    installedApps = installedApps,
                                    onOpenXed = { path -> openWindow(WindowType.XED, path) }
                                )
                                WindowType.XED -> XedWindow(
                                    initialPath = win.initialPath,
                                    onToast = ::showToast
                                )
                                WindowType.BROWSER -> BrowserWindow()
                                WindowType.CALCULATOR -> CalculatorWindow()
                                WindowType.SYSTEM_MONITOR -> SystemMonitorWindow(installedApps = installedApps)
                                WindowType.MINT_CONNECT -> MintConnectWindow(
                                    connectState = connectState,
                                    systemStatus = systemStatus,
                                    onStartWifiServer = onStartWifiServer,
                                    onStopWifiServer = onStopWifiServer,
                                    onRequestScreenShare = onRequestScreenShare,
                                    onStopScreenShare = onStopScreenShare,
                                    onToast = ::showToast
                                )
                                WindowType.CAMERA -> CameraWindow(
                                    hasCameraPermission = systemStatus.hasCameraPermission,
                                    onRequestCameraPermission = onRequestCameraPermission,
                                    onOpenImage = { path -> openWindow(WindowType.IMAGE_VIEWER, path) },
                                    onToast = ::showToast
                                )
                                WindowType.RECORDER -> RecorderWindow(
                                    hasMicPermission = systemStatus.hasMicPermission,
                                    onRequestMicPermission = onRequestMicPermission,
                                    onToast = ::showToast
                                )
                                WindowType.SETTINGS -> SettingsWindow(
                                    themeMode = themeMode,
                                    accent = accent,
                                    currentWallpaper = wallpaperStyle,
                                    customWallpaperPath = customWallpaperPath,
                                    lockPin = lockPin,
                                    showWelcomeAtStartup = showWelcomeAtStartup,
                                    systemStatus = systemStatus,
                                    onSelectThemeMode = onSelectThemeMode,
                                    onSelectAccent = onSelectAccent,
                                    onSelectWallpaper = { style ->
                                        wallpaperStyle = style
                                        prefs.edit().putString("wallpaper", style.name).apply()
                                    },
                                    onClearCustomWallpaper = {
                                        customWallpaperPath = null
                                        prefs.edit().remove("custom_wallpaper").apply()
                                    },
                                    onUpdateLockPin = { newPin ->
                                        lockPin = newPin
                                        prefs.edit().putString("lock_pin", newPin).apply()
                                        showToast("Security", if (newPin.isEmpty()) "PIN cleared" else "Desktop Lock PIN saved")
                                    },
                                    onToggleWelcomeAtStartup = { enabled ->
                                        showWelcomeAtStartup = enabled
                                        prefs.edit().putBoolean("show_welcome", enabled).apply()
                                    },
                                    onRequestRuntimePermissions = onRequestRuntimePermissions,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onRefreshStatus = onRefreshStatus
                                )
                                WindowType.WELCOME -> WelcomeWindow(
                                    themeMode = themeMode,
                                    accent = accent,
                                    systemStatus = systemStatus,
                                    showAtStartup = showWelcomeAtStartup,
                                    onToggleShowAtStartup = { enabled ->
                                        showWelcomeAtStartup = enabled
                                        prefs.edit().putBoolean("show_welcome", enabled).apply()
                                    },
                                    onSelectThemeMode = onSelectThemeMode,
                                    onSelectAccent = onSelectAccent,
                                    onOpenWindow = { type -> openWindow(type) },
                                    onRequestPermissions = onRequestRuntimePermissions
                                )
                                WindowType.TRASH -> TrashWindow(onToast = ::showToast)
                                WindowType.IMAGE_VIEWER -> ImageViewerWindow(
                                    imagePath = win.initialPath,
                                    onSetWallpaper = { path ->
                                        customWallpaperPath = path
                                        prefs.edit().putString("custom_wallpaper", path).apply()
                                        showToast("Wallpaper Updated", "Applied custom wallpaper")
                                    }
                                )
                            }
                        }
                    }
                }

                // Cinnamon Start Menu Overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = isMenuOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 6.dp)
                        .zIndex(9999f)
                ) {
                    CinnamonMenu(
                        installedApps = installedApps,
                        pinnedPackages = pinnedPackages,
                        onOpenWindow = { type -> openWindow(type) },
                        onLaunchApp = { app -> AppRepository.launchApp(context, app.packageName) },
                        onTogglePinToDesktop = ::togglePin,
                        onLockScreen = { isLocked = true },
                        onOpenPowerDialog = { showPowerDialog = true },
                        onDismiss = { isMenuOpen = false }
                    )
                }

                // Cinnamon Desktop Notification Toasts (top-right)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .zIndex(10000f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (toast in toasts) {
                        Row(
                            modifier = Modifier
                                .widthIn(min = 210.dp, max = 300.dp)
                                .shadow(10.dp, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .background(MintColors.MenuBg)
                                .border(1.dp, MintColors.MintGreenDark, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Notifications, null, tint = MintColors.MintGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(toast.title, color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(toast.message, color = MintColors.TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Bottom Cinnamon Panel
            CinnamonPanel(
                windows = windows,
                currentWorkspace = currentWorkspace,
                focusedWindowId = focusedWindowId,
                isMenuOpen = isMenuOpen,
                systemStatus = systemStatus,
                connectState = connectState,
                activePopup = activePopup,
                onToggleMenu = {
                    activePopup = TrayPopupType.NONE
                    isMenuOpen = !isMenuOpen
                },
                onSwitchWorkspace = { ws ->
                    currentWorkspace = ws
                    isMenuOpen = false
                    activePopup = TrayPopupType.NONE
                    focusedWindowId = windows.lastOrNull { it.workspaceIndex == ws && !it.isMinimized }?.id
                },
                onShowDesktop = ::toggleShowDesktop,
                onOpenWindow = { type -> openWindow(type) },
                onWindowTabClick = { win ->
                    if (win.id == focusedWindowId && !win.isMinimized) {
                        val idx = windows.indexOfFirst { it.id == win.id }
                        if (idx >= 0) windows[idx] = windows[idx].copy(isMinimized = true)
                        focusedWindowId = null
                    } else {
                        focusWindow(win)
                    }
                },
                onSelectPopup = { popup ->
                    isMenuOpen = false
                    activePopup = popup
                    onRefreshStatus()
                },
                onStopScreenShare = onStopScreenShare,
                onRefreshStatus = onRefreshStatus
            )
        }

        if (isLocked) {
            LockScreenOverlay(
                requiredPin = lockPin,
                onUnlock = { isLocked = false }
            )
        }
    }

    if (showPowerDialog) {
        AlertDialog(
            onDismissRequest = { showPowerDialog = false },
            title = { Text("Mint Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showPowerDialog = false; isLocked = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Lock Screen", color = MintColors.OnAccent, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showPowerDialog = false
                            windows.clear()
                            focusedWindowId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close All Windows", color = MintColors.TextPrimary)
                    }
                    Button(
                        onClick = {
                            showPowerDialog = false
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Switch Android Home App", color = MintColors.TextPrimary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPowerDialog = false }) { Text("Cancel") }
            }
        )
    }
}
