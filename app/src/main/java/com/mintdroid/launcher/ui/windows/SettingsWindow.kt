package com.mintdroid.launcher.ui.windows

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WallpaperStyle
import com.mintdroid.launcher.ui.theme.MintColors

@Composable
fun SettingsWindow(
    currentWallpaper: WallpaperStyle,
    customWallpaperPath: String?,
    systemStatus: SystemStatusState,
    onSelectWallpaper: (WallpaperStyle) -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Default Home / Launcher Setup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .border(
                    1.dp,
                    if (systemStatus.isDefaultHome) MintColors.MintGreenDark else MintColors.WarningAmber,
                    RoundedCornerShape(10.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Home, null, tint = MintColors.MintGreen)
                Spacer(Modifier.width(8.dp))
                Text("Default Home Launcher", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text(
                text = if (systemStatus.isDefaultHome)
                    "MintDroid is currently set as your system Home Screen."
                else
                    "MintDroid is registered as a Home app (hidden from normal launcher). Select MintDroid in Android Home Settings to make it permanent.",
                color = MintColors.TextSecondary,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen)
                ) {
                    Text("Set as Home Screen", color = Color(0xFF101809), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = onRefreshStatus,
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg)
                ) {
                    Text("Refresh", color = MintColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Permissions Checklist
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("System Permissions (Camera, Mic, Folders, Wi-Fi)", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            PermissionStatusRow("Camera (Mint Camera)", systemStatus.hasCameraPermission)
            PermissionStatusRow("Microphone (Sound Recorder)", systemStatus.hasMicPermission)
            PermissionStatusRow("Wi-Fi / Nearby & Location", systemStatus.hasLocationPermission)
            PermissionStatusRow("Notifications (Mint Connect)", systemStatus.hasNotificationPermission)
            PermissionStatusRow("All Files & Folders (Nemo)", systemStatus.hasStoragePermission)

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onRequestRuntimePermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Grant Camera/Mic/Wi-Fi", color = Color(0xFF101809), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Button(
                    onClick = onRequestStoragePermission,
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Grant Folders", color = MintColors.TextPrimary, fontSize = 11.sp)
                }
            }
        }

        // Wallpapers
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Wallpaper, null, tint = MintColors.MintGreen)
                Spacer(Modifier.width(8.dp))
                Text("Desktop Background", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (!customWallpaperPath.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Custom wallpaper active", color = MintColors.MintGreen, fontSize = 12.sp)
                    Button(
                        onClick = onClearCustomWallpaper,
                        colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg)
                    ) {
                        Text("Use Built-in", color = MintColors.TextPrimary, fontSize = 11.sp)
                    }
                }
            }
            WallpaperStyle.entries.forEach { style ->
                val selected = customWallpaperPath.isNullOrBlank() && style == currentWallpaper
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MintColors.MintGreen.copy(alpha = 0.22f) else MintColors.DesktopBg)
                        .border(1.dp, if (selected) MintColors.MintGreen else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable {
                            onClearCustomWallpaper()
                            onSelectWallpaper(style)
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) MintColors.MintGreen else MintColors.TextMuted)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(style.displayName, color = MintColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MintColors.TextSecondary, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) MintColors.MintGreen else MintColors.WarningAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (granted) "Granted" else "Needed",
                color = if (granted) MintColors.MintGreen else MintColors.WarningAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
