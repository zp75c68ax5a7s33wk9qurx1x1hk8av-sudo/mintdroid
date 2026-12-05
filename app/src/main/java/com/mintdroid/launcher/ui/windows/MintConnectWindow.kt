package com.mintdroid.launcher.ui.windows

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.connect.MintConnectBus
import com.mintdroid.launcher.connect.MintConnectState
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.ui.theme.MintColors

@Composable
fun MintConnectWindow(
    connectState: MintConnectState,
    systemStatus: SystemStatusState,
    onStartWifiServer: () -> Unit,
    onStopWifiServer: () -> Unit,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
    onToast: (String, String) -> Unit
) {
    val context = LocalContext.current
    val url = "http://${connectState.ipAddress}:${connectState.port}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = if (connectState.isServerRunning) MintColors.MintGreen else MintColors.TextMuted,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (connectState.isServerRunning) "Wi-Fi Pairing Server Active" else "Mint Connect Offline",
                    color = MintColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Wi-Fi: ${systemStatus.wifi.ssid} • Paired: ${connectState.pairedClients}",
                    color = MintColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = { if (connectState.isServerRunning) onStopWifiServer() else onStartWifiServer() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (connectState.isServerRunning) MintColors.CloseRed else MintColors.MintGreen
                )
            ) {
                Text(
                    text = if (connectState.isServerRunning) "Stop" else "Start",
                    color = if (connectState.isServerRunning) Color.White else MintColors.OnAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Pairing URL & PIN Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .border(1.dp, if (connectState.isServerRunning) MintColors.MintGreenDark else MintColors.Border, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pair from PC / Browser on Same Wi-Fi", color = MintColors.MintGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MintColors.DesktopBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (connectState.isServerRunning) url else "Start server to generate Wi-Fi URL",
                    color = MintColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Mint Connect URL", url))
                        onToast("Copied", url)
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, "Copy URL", tint = MintColors.MintGreen)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("6-Digit Pairing PIN", color = MintColors.TextSecondary, fontSize = 11.sp)
                    Text(
                        text = connectState.pairingPin,
                        color = MintColors.MintGreen,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp
                    )
                }
                Button(
                    onClick = { MintConnectBus.regeneratePin() },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg)
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = MintColors.TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New PIN", color = MintColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Consented Screen Mirroring & Remote Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Remote Features & Consent", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Allow Web Dashboard to launch apps", color = MintColors.TextPrimary, fontSize = 13.sp)
                    Text("Paired PC can open installed Android apps", color = MintColors.TextMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = connectState.allowAppLaunchFromWeb,
                    onCheckedChange = { checked ->
                        MintConnectBus.updateState { it.copy(allowAppLaunchFromWeb = checked) }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = MintColors.MintGreenDark, checkedThumbColor = MintColors.MintGreen)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (connectState.isScreenSharing) onStopScreenShare() else onRequestScreenShare()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (connectState.isScreenSharing) MintColors.CloseRed else MintColors.WindowBg
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Cast, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (connectState.isScreenSharing) "Stop Screen Mirror" else "Start Screen Mirror",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        val dev = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(dev) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeveloperMode, null, tint = MintColors.MintGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wireless ADB", color = MintColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Activity Log
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.DesktopBg)
                .padding(10.dp)
        ) {
            Text("Connection Log", color = MintColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (connectState.recentEvents.isEmpty()) {
                Text("No activity yet.", color = MintColors.TextMuted, fontSize = 11.sp)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    items(connectState.recentEvents) { evt ->
                        Text("• $evt", color = MintColors.TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
