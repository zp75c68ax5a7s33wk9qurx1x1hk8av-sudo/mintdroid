package com.mintdroid.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MintColors {
    val MintGreen = Color(0xFF87CF3E)
    val MintGreenHover = Color(0xFF9BE053)
    val MintGreenDark = Color(0xFF5E9C24)
    val MintLeaf = Color(0xFF6BBF35)

    val DesktopBg = Color(0xFF181C19)
    val PanelBg = Color(0xEB222422)
    val MenuBg = Color(0xF52A2C2A)
    val MenuSidebar = Color(0xFF212321)
    val WindowBg = Color(0xFF282A28)
    val WindowSurface = Color(0xFF323532)
    val TitleBarActive = Color(0xFF363936)
    val TitleBarInactive = Color(0xFF2A2C2A)
    val Border = Color(0xFF474B47)
    val BorderFocused = Color(0xFF87CF3E)

    val TextPrimary = Color(0xFFF0F2F0)
    val TextSecondary = Color(0xFFB5BCB5)
    val TextMuted = Color(0xFF848B84)

    val CloseRed = Color(0xFFE05252)
    val WarningAmber = Color(0xFFE5A93B)
    val TerminalBg = Color(0xFF16181A)
}

private val MintColorScheme = darkColorScheme(
    primary = MintColors.MintGreen,
    onPrimary = Color(0xFF111A0A),
    secondary = MintColors.MintGreenDark,
    onSecondary = Color.White,
    background = MintColors.DesktopBg,
    onBackground = MintColors.TextPrimary,
    surface = MintColors.WindowBg,
    onSurface = MintColors.TextPrimary,
    surfaceVariant = MintColors.WindowSurface,
    onSurfaceVariant = MintColors.TextSecondary,
    outline = MintColors.Border
)

@Composable
fun MintDroidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MintColorScheme,
        content = content
    )
}
