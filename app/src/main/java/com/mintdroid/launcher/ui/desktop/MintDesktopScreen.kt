package com.mintdroid.launcher.ui.desktop

import android.content.Context
import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WallpaperStyle
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.ui.theme.MintColors
import com.mintdroid.launcher.ui.windows.CameraWindow
import com.mintdroid.launcher.ui.windows.ComputerWindow
import com.mintdroid.launcher.ui.windows.ImageViewerWindow
import com.mintdroid.launcher.ui.windows.MintConnectWindow
import com.mintdroid.launcher.ui.windows.NemoWindow
import com.mintdroid.launcher.ui.windows.RecorderWindow
import com.mintdroid.launcher.ui.windows.SettingsWindow
import com.mintdroid.launcher.ui.windows.TerminalWindow
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MintDesktopScreen(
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
    var pinnedPackages by remember {
        mutableStateOf(prefs.getStringSet("pinned_pkgs", emptySet())?.toSet() ?: emptySet())
    }

    val windows = remember { mutableStateListOf<AppWindow>() }
    var focusedWindowId by remember { mutableStateOf<String?>(null) }
    var nextZ by remember { mutableIntStateOf(10) }

    var isMenuOpen by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf(TrayPopupType.NONE) }
    var showDesktopMenu by remember { mutableStateOf(false) }
    val toasts = remember { mutableStateListOf<DesktopToast>() }

    fun showToast(title: String, message: String) {
        toasts.add(DesktopToast(System.nanoTime(), title, message))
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

    fun openWindow(type: WindowType, initialPath: String? = null) {
        isMenuOpen = false
        activePopup = TrayPopupType.NONE
        val existing = windows.firstOrNull { it.type == type && (initialPath == null || it.initialPath == initialPath) }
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
            WindowType.MINT_CONNECT -> "Mint Connect (Wi-Fi)"
            WindowType.CAMERA -> "Mint Camera"
            WindowType.RECORDER -> "Sound Recorder"
            WindowType.SETTINGS -> "System Settings"
            WindowType.IMAGE_VIEWER -> "Image Viewer"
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
            initialPath = initialPath
        )
        windows.add(win)
        focusedWindowId = win.id
    }

    fun focusWindow(win: AppWindow) {
        val idx = windows.indexOfFirst { it.id == win.id }
        if (idx >= 0) {
            nextZ++
            windows[idx] = windows[idx].copy(isMinimized = false, zIndex = nextZ)
            focusedWindowId = win.id
        }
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
            DesktopShortcut.BuiltIn("nemo", "Nemo Files", WindowType.NEMO),
            DesktopShortcut.BuiltIn("terminal", "Terminal", WindowType.TERMINAL),
            DesktopShortcut.BuiltIn("connect", "Mint Connect", WindowType.MINT_CONNECT),
            DesktopShortcut.BuiltIn("camera", "Camera", WindowType.CAMERA),
            DesktopShortcut.BuiltIn("recorder", "Recorder", WindowType.RECORDER),
            DesktopShortcut.BuiltIn("settings", "Settings", WindowType.SETTINGS)
        )
        val pinned = installedApps
            .filter { pinnedPackages.contains(it.packageName) }
            .map { DesktopShortcut.AndroidApp(it) }
        builtIn + pinned
    }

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
                    DropdownMenuItem(text = { Text("Open in Terminal") }, onClick = {
                        showDesktopMenu = false
                        openWindow(WindowType.TERMINAL)
                    })
                    DropdownMenuItem(text = { Text("Open Nemo Files") }, onClick = {
                        showDesktopMenu = false
                        openWindow(WindowType.NEMO)
                    })
                    DropdownMenuItem(text = { Text("Change Desktop Background") }, onClick = {
                        showDesktopMenu = false
                        openWindow(WindowType.SETTINGS)
                    })
                    DropdownMenuItem(text = { Text("Mint Connect (Wi-Fi Pairing)") }, onClick = {
                        showDesktopMenu = false
                        openWindow(WindowType.MINT_CONNECT)
                    })
                    DropdownMenuItem(text = { Text("Refresh Desktop & Apps") }, onClick = {
                        showDesktopMenu = false
                        onRefreshApps()
                        onRefreshStatus()
                    })
                }
            }

            // Open Cinnamon Windows
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                for (win in windows.sortedBy { it.zIndex }) {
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
                        onMinimize = {
                            val idx = windows.indexOfFirst { it.id == win.id }
                            if (idx >= 0) {
                                windows[idx] = windows[idx].copy(isMinimized = true)
                                if (focusedWindowId == win.id) focusedWindowId = null
                            }
                        },
                        onToggleMaximize = {
                            val idx = windows.indexOfFirst { it.id == win.id }
                            if (idx >= 0) {
                                windows[idx] = windows[idx].copy(isMaximized = !windows[idx].isMaximized)
                            }
                        },
                        onClose = {
                            windows.removeAll { it.id == win.id }
                            if (focusedWindowId == win.id) focusedWindowId = windows.lastOrNull { !it.isMinimized }?.id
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
                                onOpenInTerminal = { path -> openWindow(WindowType.TERMINAL, path) }
                            )
                            WindowType.TERMINAL -> TerminalWindow(
                                initialPath = win.initialPath,
                                installedApps = installedApps
                            )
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
                                currentWallpaper = wallpaperStyle,
                                customWallpaperPath = customWallpaperPath,
                                systemStatus = systemStatus,
                                onSelectWallpaper = { style ->
                                    wallpaperStyle = style
                                    prefs.edit().putString("wallpaper", style.name).apply()
                                },
                                onClearCustomWallpaper = {
                                    customWallpaperPath = null
                                    prefs.edit().remove("custom_wallpaper").apply()
                                },
                                onRequestRuntimePermissions = onRequestRuntimePermissions,
                                onRequestStoragePermission = onRequestStoragePermission,
                                onRefreshStatus = onRefreshStatus
                            )
                            WindowType.IMAGE_VIEWER -> ImageViewerWindow(imagePath = win.initialPath)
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
            focusedWindowId = focusedWindowId,
            isMenuOpen = isMenuOpen,
            systemStatus = systemStatus,
            connectState = connectState,
            activePopup = activePopup,
            onToggleMenu = {
                activePopup = TrayPopupType.NONE
                isMenuOpen = !isMenuOpen
            },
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
}
