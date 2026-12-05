package com.mintdroid.launcher.model

import androidx.compose.ui.graphics.ImageBitmap

enum class WindowType {
    COMPUTER,
    NEMO,
    TERMINAL,
    MINT_CONNECT,
    CAMERA,
    RECORDER,
    SETTINGS,
    IMAGE_VIEWER
}

data class AppWindow(
    val id: String,
    val type: WindowType,
    val title: String,
    val isMaximized: Boolean = false,
    val isMinimized: Boolean = false,
    val offsetX: Float = 40f,
    val offsetY: Float = 40f,
    val widthDp: Float = 560f,
    val heightDp: Float = 420f,
    val zIndex: Int = 1,
    val initialPath: String? = null
)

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
    val signalLevel: Int = 0 // 0..4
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
