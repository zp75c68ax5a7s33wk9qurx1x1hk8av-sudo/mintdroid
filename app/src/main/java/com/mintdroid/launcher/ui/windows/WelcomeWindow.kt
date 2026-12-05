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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.mintdroid.launcher.model.MintAccent
import com.mintdroid.launcher.model.MintThemeMode
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.ui.desktop.MintLeafEmblem
import com.mintdroid.launcher.ui.theme.MintColors

@Composable
fun WelcomeWindow(
    themeMode: MintThemeMode,
    accent: MintAccent,
    systemStatus: SystemStatusState,
    showAtStartup: Boolean,
    onToggleShowAtStartup: (Boolean) -> Unit,
    onSelectThemeMode: (MintThemeMode) -> Unit,
    onSelectAccent: (MintAccent) -> Unit,
    onOpenWindow: (WindowType) -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintColors.WindowBg)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MintLeafEmblem(size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Welcome to Linux Mint 22 ARM", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Cinnamon Mobile Desktop • Mint-Y Theme Engine", color = MintColors.TextSecondary, fontSize = 12.sp)
            }
        }

        // First Steps: Desktop Colors (Dark / Light & Accent)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("First Steps — Desktop Appearance", color = MintColors.MintGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MintThemeMode.entries.forEach { mode ->
                    val selected = mode == themeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MintColors.MintGreen else MintColors.WindowBg)
                            .border(1.dp, if (selected) MintColors.MintGreen else MintColors.Border, RoundedCornerShape(8.dp))
                            .clickable { onSelectThemeMode(mode) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.displayName,
                            color = if (selected) MintColors.OnAccent else MintColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Text("Accent Color", color = MintColors.TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MintAccent.entries.forEach { item ->
                    val selected = item == accent
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(item.color)
                            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else MintColors.Border, CircleShape)
                            .clickable { onSelectAccent(item) }
                    )
                }
            }
        }

        // Quick Actions Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("System Setup", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Home, null, tint = MintColors.OnAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (systemStatus.isDefaultHome) "Home Active" else "Set Home",
                        color = MintColors.OnAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Security, null, tint = MintColors.MintGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Permissions", color = MintColors.TextPrimary, fontSize = 11.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onOpenWindow(WindowType.MINT_CONNECT) },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.WifiTethering, null, tint = MintColors.MintGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mint Connect", color = MintColors.TextPrimary, fontSize = 11.sp)
                }

                Button(
                    onClick = { onOpenWindow(WindowType.SYSTEM_MONITOR) },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MonitorHeart, null, tint = MintColors.MintGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("System Monitor", color = MintColors.TextPrimary, fontSize = 11.sp)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = showAtStartup,
                onCheckedChange = onToggleShowAtStartup,
                colors = CheckboxDefaults.colors(checkedColor = MintColors.MintGreen)
            )
            Text("Show this dialog at startup", color = MintColors.TextSecondary, fontSize = 12.sp)
        }
    }
}
