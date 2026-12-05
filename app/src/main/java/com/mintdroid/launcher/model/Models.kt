package com.mintdroid.launcher.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

enum class WindowType {
    COMPUTER,
    NEMO,
    TERMINAL,
    XED,
    BROWSER,
    CALCULATOR,
    SYSTEM_MONITOR,
    MINT_CONNECT,
    CAMERA,
    RECORDER,
    SETTINGS,
    WELCOME,
    TRASH,
    IMAGE_VIEWER
}

enum class WindowSnapMode {
    NONE,
    MAXIMIZED,
    LEFT_HALF,
    RIGHT_HALF
}

data class AppWindow(
    val id: String,
    val type: WindowType,
    val title: String,
    val snapMode: WindowSnapMode = WindowSnapMode.NONE,
    val isMinimized: Boolean = false,
    val offsetX: Float = 40f,
    val offsetY: Float = 40f,
    val widthDp: Float = 560f,
    val heightDp: Float = 420f,
    val zIndex: Int = 1,
    val workspaceIndex: Int = 0,
    val initialPath: String? = null
) {
    val isMaximized: Boolean
        get() = snapMode == WindowSnapMode.MAXIMIZED
}

enum class AppCategory(val title: String) {
    ALL("All Applications"),
    FAVORITES("Favorites"),
    MINT_APPS("Linux Mint Apps"),
    ACCESSORIES("Accessories"),
    INTERNET("Internet"),
    MULTIMEDIA("Sound & Video"),
    SYSTEM("Administration")
}

data class InstalledApp(
    val label: String,
    val packageName: String,
    val category: AppCategory,
    val icon: ImageBitmap?
)

enum class WallpaperStyle(val displayName: String) {
    MINT_Y_DARK("Mint-Y Dark Geometric"),
    MINT_LEAF_CLASSIC("Mint Leaf Classic"),
    VERA_EMERALD("Mint 21 Vera Emerald"),
    WILMA_ABSTRACT("Mint 22 Wilma Waves")
}

enum class MintThemeMode(val displayName: String) {
    DARK("Mint-Y Dark"),
    LIGHT("Mint-Y Light")
}

enum class MintAccent(val displayName: String, val color: Color, val darkColor: Color) {
    MINT_GREEN("Mint Green", Color(0xFF87CF3E), Color(0xFF5E9C24)),
    TEAL("Teal", Color(0xFF199CA8), Color(0xFF10727C)),
    AQUA("Aqua", Color(0xFF1F9EDE), Color(0xFF1470A3)),
    BLUE("Blue", Color(0xFF4A86CF), Color(0xFF31619E)),
    ORANGE("Orange", Color(0xFFE67E22), Color(0xFFB35B10)),
    PURPLE("Purple", Color(0xFF9B59B6), Color(0xFF703B87))
}

sealed class DesktopShortcut(val id: String, val label: String) {
    class BuiltIn(id: String, label: String, val windowType: WindowType, val initialPath: String? = null) :
        DesktopShortcut(id, label)

    class AndroidApp(val app: InstalledApp) :
        DesktopShortcut("app_${app.packageName}", app.label)
}

data class DesktopToast(
    val id: Long,
    val title: String,
    val message: String
)

data class WifiInfoState(
    val isConnected: Boolean = false,
    val isWifiEnabled: Boolean = false,
    val ssid: String = "Not connected",
    val ipAddress: String = "0.0.0.0",
    val signalLevel: Int = 0
)

data class SystemStatusState(
    val wifi: WifiInfoState = WifiInfoState(),
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val volumePercent: Int = 50,
    val isDefaultHome: Boolean = false,
    val hasCameraPermission: Boolean = false,
    val hasMicPermission: Boolean = false,
    val hasStoragePermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true
)
