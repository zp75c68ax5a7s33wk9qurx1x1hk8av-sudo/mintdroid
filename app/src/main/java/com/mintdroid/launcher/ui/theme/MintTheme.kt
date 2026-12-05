package com.mintdroid.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.mintdroid.launcher.model.MintAccent
import com.mintdroid.launcher.model.MintThemeMode

@Immutable
data class MintPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentDark: Color,
    val onAccent: Color,
    val desktopBg: Color,
    val panelBg: Color,
    val menuBg: Color,
    val menuSidebar: Color,
    val windowBg: Color,
    val windowSurface: Color,
    val titleBarActive: Color,
    val titleBarInactive: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val closeRed: Color,
    val warningAmber: Color,
    val terminalBg: Color
)

fun buildMintPalette(mode: MintThemeMode, accent: MintAccent): MintPalette {
    return if (mode == MintThemeMode.DARK) {
        MintPalette(
            isDark = true,
            accent = accent.color,
            accentDark = accent.darkColor,
            onAccent = Color(0xFF101809),
            desktopBg = Color(0xFF181C19),
            panelBg = Color(0xEB222422),
            menuBg = Color(0xF52A2C2A),
            menuSidebar = Color(0xFF212321),
            windowBg = Color(0xFF282A28),
            windowSurface = Color(0xFF323532),
            titleBarActive = Color(0xFF363936),
            titleBarInactive = Color(0xFF2A2C2A),
            border = Color(0xFF474B47),
            textPrimary = Color(0xFFF0F2F0),
            textSecondary = Color(0xFFB5BCB5),
            textMuted = Color(0xFF848B84),
            closeRed = Color(0xFFE05252),
            warningAmber = Color(0xFFE5A93B),
            terminalBg = Color(0xFF16181A)
        )
    } else {
        MintPalette(
            isDark = false,
            accent = accent.color,
            accentDark = accent.darkColor,
            onAccent = Color.White,
            desktopBg = Color(0xFFE6EAE6),
            panelBg = Color(0xEB242624), // Real Mint-Y keeps Cinnamon panel dark sleek
            menuBg = Color(0xF7F5F7F5),
            menuSidebar = Color(0xFFE8ECE8),
            windowBg = Color(0xFFF3F5F3),
            windowSurface = Color(0xFFE5E9E5),
            titleBarActive = Color(0xFFDFDFDF),
            titleBarInactive = Color(0xFFECEEEC),
            border = Color(0xFFC6CCC6),
            textPrimary = Color(0xFF1E221E),
            textSecondary = Color(0xFF4A524A),
            textMuted = Color(0xFF767E76),
            closeRed = Color(0xFFD94343),
            warningAmber = Color(0xFFD48B17),
            terminalBg = Color(0xFF16181A)
        )
    }
}

val LocalMintPalette = staticCompositionLocalOf {
    buildMintPalette(MintThemeMode.DARK, MintAccent.MINT_GREEN)
}

object MintColors {
    val MintGreen @Composable get() = LocalMintPalette.current.accent
    val MintGreenDark @Composable get() = LocalMintPalette.current.accentDark
    val OnAccent @Composable get() = LocalMintPalette.current.onAccent

    val DesktopBg @Composable get() = LocalMintPalette.current.desktopBg
    val PanelBg @Composable get() = LocalMintPalette.current.panelBg
    val MenuBg @Composable get() = LocalMintPalette.current.menuBg
    val MenuSidebar @Composable get() = LocalMintPalette.current.menuSidebar
    val WindowBg @Composable get() = LocalMintPalette.current.windowBg
    val WindowSurface @Composable get() = LocalMintPalette.current.windowSurface
    val TitleBarActive @Composable get() = LocalMintPalette.current.titleBarActive
    val TitleBarInactive @Composable get() = LocalMintPalette.current.titleBarInactive
    val Border @Composable get() = LocalMintPalette.current.border
    val BorderFocused @Composable get() = LocalMintPalette.current.accent

    val TextPrimary @Composable get() = LocalMintPalette.current.textPrimary
    val TextSecondary @Composable get() = LocalMintPalette.current.textSecondary
    val TextMuted @Composable get() = LocalMintPalette.current.textMuted

    val CloseRed = Color(0xFFE05252)
    val WarningAmber = Color(0xFFE5A93B)
    val TerminalBg = Color(0xFF16181A)
}

@Composable
fun MintDroidTheme(
    themeMode: MintThemeMode = MintThemeMode.DARK,
    accent: MintAccent = MintAccent.MINT_GREEN,
    content: @Composable () -> Unit
) {
    val palette = buildMintPalette(themeMode, accent)
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentDark,
            onSecondary = Color.White,
            background = palette.desktopBg,
            onBackground = palette.textPrimary,
            surface = palette.windowBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.windowSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentDark,
            onSecondary = Color.White,
            background = palette.desktopBg,
            onBackground = palette.textPrimary,
            surface = palette.windowBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.windowSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalMintPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
