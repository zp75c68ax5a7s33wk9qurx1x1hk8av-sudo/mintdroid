package com.mintdroid.launcher.ui.desktop

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.connect.MintConnectState
import com.mintdroid.launcher.model.AppWindow
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.system.SystemStatusManager
import com.mintdroid.launcher.ui.theme.MintColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TrayPopupType {
    NONE, WIFI, AUDIO, CALENDAR
}

private val PanelTextLight = Color(0xFFF0F2F0)
private val PanelTextMuted = Color(0xFFB5BCB5)

@Composable
fun CinnamonPanel(
    windows: List<AppWindow>,
    currentWorkspace: Int,
    focusedWindowId: String?,
    isMenuOpen: Boolean,
    systemStatus: SystemStatusState,
    connectState: MintConnectState,
    activePopup: TrayPopupType,
    onToggleMenu: () -> Unit,
    onSwitchWorkspace: (Int) -> Unit,
    onShowDesktop: () -> Unit,
    onOpenWindow: (WindowType) -> Unit,
    onWindowTabClick: (AppWindow) -> Unit,
    onSelectPopup: (TrayPopupType) -> Unit,
    onStopScreenShare: () -> Unit,
    onRefreshStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE dd/MM", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(5000)
        }
    }

    val workspaceWindows = remember(windows.toList(), currentWorkspace) {
        windows.filter { it.workspaceIndex == currentWorkspace }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Tray Popup Area above the panel
        if (activePopup != TrayPopupType.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                when (activePopup) {
                    TrayPopupType.WIFI -> WifiTrayPopup(
                        systemStatus = systemStatus,
                        connectState = connectState,
                        onOpenMintConnect = {
                            onSelectPopup(TrayPopupType.NONE)
                            onOpenWindow(WindowType.MINT_CONNECT)
                        },
                        onRefresh = onRefreshStatus
                    )

                    TrayPopupType.AUDIO -> AudioTrayPopup(
                        systemStatus = systemStatus,
                        onOpenRecorder = {
                            onSelectPopup(TrayPopupType.NONE)
                            onOpenWindow(WindowType.RECORDER)
                        },
                        onRefresh = onRefreshStatus
                    )

                    TrayPopupType.CALENDAR -> CalendarTrayPopup()
                    TrayPopupType.NONE -> Unit
                }
            }
        }

        // Bottom Cinnamon Panel Bar (sleek dark like Linux Mint Cinnamon)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(MintColors.PanelBg)
                .border(0.5.dp, Color(0xFF3A3E3A))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mint Start Menu Button
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isMenuOpen) MintColors.MintGreen.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onToggleMenu() }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MintLeafEmblem(size = 22.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Menu",
                    color = PanelTextLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Show Desktop Button
            PanelQuickIcon(Icons.Rounded.DesktopWindows, "Show Desktop") { onShowDesktop() }

            // Workspace Switcher (1 | 2)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF2D312D))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(0, 1).forEach { ws ->
                    val activeWs = ws == currentWorkspace
                    Box(
                        modifier = Modifier
                            .size(width = 20.dp, height = 22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (activeWs) MintColors.MintGreen else Color.Transparent)
                            .clickable { onSwitchWorkspace(ws) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${ws + 1}",
                            color = if (activeWs) MintColors.OnAccent else PanelTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.width(1.dp).height(22.dp).background(Color(0xFF474B47)))
            Spacer(Modifier.width(2.dp))

            // Quick Launch Icons
            PanelQuickIcon(Icons.Rounded.Folder, "Files") { onOpenWindow(WindowType.NEMO) }
            PanelQuickIcon(Icons.Rounded.Terminal, "Terminal") { onOpenWindow(WindowType.TERMINAL) }
            PanelQuickIcon(Icons.Rounded.EditNote, "Xed") { onOpenWindow(WindowType.XED) }
            PanelQuickIcon(Icons.Rounded.Public, "Browser") { onOpenWindow(WindowType.BROWSER) }
            PanelQuickIcon(Icons.Rounded.WifiTethering, "Mint Connect") { onOpenWindow(WindowType.MINT_CONNECT) }

            Spacer(Modifier.width(4.dp))

            // Window List Tabs (for current workspace)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (win in workspaceWindows) {
                    val isActive = win.id == focusedWindowId && !win.isMinimized
                    Column(
                        modifier = Modifier
                            .height(34.dp)
                            .widthIn(min = 66.dp, max = 132.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isActive) Color(0xFF3B403B)
                                else if (win.isMinimized) Color(0xFF252725)
                                else Color(0xFF2E312E)
                            )
                            .clickable { onWindowTabClick(win) }
                            .padding(horizontal = 7.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MintWindowIcon(type = win.type, size = 14.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = win.title,
                                color = if (win.isMinimized) Color(0xFF8B928B) else PanelTextLight,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isActive) {
                            Spacer(Modifier.height(2.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(MintColors.MintGreen))
                        }
                    }
                }
            }

            // System Tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(start = 4.dp)
            ) {
                if (connectState.isScreenSharing) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintColors.CloseRed.copy(alpha = 0.9f))
                            .clickable { onStopScreenShare() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("STOP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenWindow(WindowType.MINT_CONNECT) }
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (connectState.isServerRunning) MintColors.MintGreen else Color(0xFF7B827B))
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (activePopup == TrayPopupType.WIFI) Color(0xFF3E443E) else Color.Transparent)
                        .clickable {
                            onSelectPopup(if (activePopup == TrayPopupType.WIFI) TrayPopupType.NONE else TrayPopupType.WIFI)
                        }
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (systemStatus.wifi.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = "Wi-Fi",
                        tint = if (systemStatus.wifi.isConnected) MintColors.MintGreen else PanelTextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (activePopup == TrayPopupType.AUDIO) Color(0xFF3E443E) else Color.Transparent)
                        .clickable {
                            onSelectPopup(if (activePopup == TrayPopupType.AUDIO) TrayPopupType.NONE else TrayPopupType.AUDIO)
                        }
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Audio",
                        tint = PanelTextLight,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (systemStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                        contentDescription = "Battery",
                        tint = if (systemStatus.batteryPercent <= 20 && !systemStatus.isCharging) MintColors.CloseRed else MintColors.MintGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("${systemStatus.batteryPercent}%", color = PanelTextMuted, fontSize = 10.sp)
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (activePopup == TrayPopupType.CALENDAR) Color(0xFF3E443E) else Color.Transparent)
                        .clickable {
                            onSelectPopup(if (activePopup == TrayPopupType.CALENDAR) TrayPopupType.NONE else TrayPopupType.CALENDAR)
                        }
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(timeText, color = PanelTextLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(dateText, color = PanelTextMuted, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun PanelQuickIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = PanelTextMuted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun WifiTrayPopup(
    systemStatus: SystemStatusState,
    connectState: MintConnectState,
    onOpenMintConnect: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .width(290.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MintColors.MenuBg)
            .border(1.dp, MintColors.Border, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, null, tint = MintColors.MintGreen)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(systemStatus.wifi.ssid, color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("IP: ${systemStatus.wifi.ipAddress}", color = MintColors.TextSecondary, fontSize = 12.sp)
            }
        }
        Text(
            text = if (connectState.isServerRunning) "Mint Connect: http://${connectState.ipAddress}:${connectState.port} (PIN ${connectState.pairingPin})"
            else "Mint Connect Wi-Fi pairing is offline",
            color = MintColors.TextSecondary,
            fontSize = 11.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Intent(Settings.Panel.ACTION_WIFI)
                    } else {
                        Intent(Settings.ACTION_WIFI_SETTINGS)
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                    onRefresh()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintColors.WindowSurface),
                modifier = Modifier.weight(1f)
            ) {
                Text("Wi-Fi Panel", color = MintColors.TextPrimary, fontSize = 12.sp)
            }
            Button(
                onClick = onOpenMintConnect,
                colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen),
                modifier = Modifier.weight(1f)
            ) {
                Text("Pair PC", color = MintColors.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AudioTrayPopup(
    systemStatus: SystemStatusState,
    onOpenRecorder: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var sliderVal by remember(systemStatus.volumePercent) { mutableStateOf(systemStatus.volumePercent.toFloat()) }

    Column(
        modifier = Modifier
            .width(270.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MintColors.MenuBg)
            .border(1.dp, MintColors.Border, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Sound & Microphone", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VolumeUp, null, tint = MintColors.MintGreen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Slider(
                value = sliderVal,
                onValueChange = {
                    sliderVal = it
                    SystemStatusManager.setVolumePercent(context, it.toInt())
                },
                onValueChangeFinished = onRefresh,
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = MintColors.MintGreen,
                    activeTrackColor = MintColors.MintGreen
                ),
                modifier = Modifier.weight(1f)
            )
            Text("${sliderVal.toInt()}%", color = MintColors.TextSecondary, fontSize = 12.sp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MintColors.WindowSurface)
                .clickable { onOpenRecorder() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Mic, null, tint = if (systemStatus.hasMicPermission) MintColors.MintGreen else MintColors.WarningAmber, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Sound Recorder", color = MintColors.TextPrimary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CalendarTrayPopup() {
    val cal = remember { Calendar.getInstance() }
    val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    val fullFmt = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())
    val today = cal.get(Calendar.DAY_OF_MONTH)

    val firstDay = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val startOffset = (firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    Column(
        modifier = Modifier
            .width(270.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MintColors.MenuBg)
            .border(1.dp, MintColors.Border, RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Text(fullFmt.format(Date()), color = MintColors.MintGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Text(monthFmt.format(Date()), color = MintColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { d ->
                Text(d, color = MintColors.TextMuted, fontSize = 11.sp, modifier = Modifier.width(30.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        val cells = List(startOffset) { 0 } + (1..maxDays).toList()
        for (row in cells.chunked(7)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0 until 7) {
                    val day = row.getOrNull(i) ?: 0
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (day == today) MintColors.MintGreen else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (day > 0) {
                            Text(
                                text = day.toString(),
                                color = if (day == today) MintColors.OnAccent else MintColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
