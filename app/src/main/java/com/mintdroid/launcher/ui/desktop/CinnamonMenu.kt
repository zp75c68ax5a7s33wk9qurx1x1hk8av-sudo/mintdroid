package com.mintdroid.launcher.ui.desktop

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.model.AppCategory
import com.mintdroid.launcher.model.InstalledApp
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.ui.theme.MintColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CinnamonMenu(
    installedApps: List<InstalledApp>,
    pinnedPackages: Set<String>,
    onOpenWindow: (WindowType) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePinToDesktop: (InstalledApp) -> Unit,
    onLockScreen: () -> Unit,
    onOpenPowerDialog: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }

    val builtInEntries = remember {
        listOf(
            Triple("Nemo File Manager", WindowType.NEMO, AppCategory.MINT_APPS),
            Triple("Mint Terminal", WindowType.TERMINAL, AppCategory.MINT_APPS),
            Triple("Xed Text Editor", WindowType.XED, AppCategory.ACCESSORIES),
            Triple("Web Browser", WindowType.BROWSER, AppCategory.INTERNET),
            Triple("Calculator", WindowType.CALCULATOR, AppCategory.ACCESSORIES),
            Triple("System Monitor", WindowType.SYSTEM_MONITOR, AppCategory.SYSTEM),
            Triple("Mint Connect (Wi-Fi)", WindowType.MINT_CONNECT, AppCategory.INTERNET),
            Triple("Mint Camera", WindowType.CAMERA, AppCategory.MULTIMEDIA),
            Triple("Sound Recorder", WindowType.RECORDER, AppCategory.MULTIMEDIA),
            Triple("Computer & Storage", WindowType.COMPUTER, AppCategory.SYSTEM),
            Triple("Trash", WindowType.TRASH, AppCategory.SYSTEM),
            Triple("Welcome Screen", WindowType.WELCOME, AppCategory.MINT_APPS),
            Triple("System Settings", WindowType.SETTINGS, AppCategory.SYSTEM)
        )
    }

    val filteredApps = remember(installedApps, searchQuery, selectedCategory, pinnedPackages) {
        installedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                AppCategory.ALL -> true
                AppCategory.FAVORITES -> pinnedPackages.contains(app.packageName)
                AppCategory.MINT_APPS -> false
                else -> app.category == selectedCategory
            }
            matchesQuery && matchesCat
        }
    }

    val filteredBuiltIns = remember(builtInEntries, searchQuery, selectedCategory) {
        builtInEntries.filter { (title, _, cat) ->
            val matchesQuery = searchQuery.isBlank() || title.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == AppCategory.ALL ||
                selectedCategory == AppCategory.MINT_APPS ||
                selectedCategory == AppCategory.FAVORITES ||
                cat == selectedCategory
            matchesQuery && matchesCat
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val menuWidth = minOf(maxWidth - 16.dp, 560.dp)
        val menuHeight = minOf(maxHeight - 16.dp, 490.dp)

        Column(
            modifier = Modifier
                .size(menuWidth, menuHeight)
                .shadow(18.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.MenuBg)
                .border(1.dp, MintColors.Border, RoundedCornerShape(10.dp))
        ) {
            // Top Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MintColors.MenuSidebar)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MintColors.MintGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Type to search apps or Mint tools...", color = MintColors.TextMuted, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = MintColors.TextPrimary, fontSize = 13.sp),
                        cursorBrush = SolidColor(MintColors.MintGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Main Cinnamon 3-Column Body
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Column 1: Favorites & Session Power Rail
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .fillMaxHeight()
                        .background(MintColors.MenuSidebar)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RailButton(Icons.Rounded.Folder, "Files") { onOpenWindow(WindowType.NEMO); onDismiss() }
                    RailButton(Icons.Rounded.Terminal, "Terminal") { onOpenWindow(WindowType.TERMINAL); onDismiss() }
                    RailButton(Icons.Rounded.EditNote, "Xed") { onOpenWindow(WindowType.XED); onDismiss() }
                    RailButton(Icons.Rounded.Public, "Browser") { onOpenWindow(WindowType.BROWSER); onDismiss() }
                    RailButton(Icons.Rounded.Calculate, "Calculator") { onOpenWindow(WindowType.CALCULATOR); onDismiss() }
                    RailButton(Icons.Rounded.MonitorHeart, "System Monitor") { onOpenWindow(WindowType.SYSTEM_MONITOR); onDismiss() }
                    RailButton(Icons.Rounded.WifiTethering, "Mint Connect") { onOpenWindow(WindowType.MINT_CONNECT); onDismiss() }
                    RailButton(Icons.Rounded.CameraAlt, "Camera") { onOpenWindow(WindowType.CAMERA); onDismiss() }
                    Spacer(Modifier.weight(1f))
                    RailButton(Icons.Rounded.Settings, "Mint Settings") { onOpenWindow(WindowType.SETTINGS); onDismiss() }
                    RailButton(Icons.Rounded.SettingsApplications, "Android Settings") {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        onDismiss()
                    }
                    RailButton(Icons.Rounded.Lock, "Lock Screen") { onDismiss(); onLockScreen() }
                    RailButton(Icons.Rounded.PowerSettingsNew, "Session / Power", MintColors.CloseRed) {
                        onDismiss()
                        onOpenPowerDialog()
                    }
                }

                // Column 2: Categories
                LazyColumn(
                    modifier = Modifier
                        .width(if (menuWidth > 420.dp) 148.dp else 112.dp)
                        .fillMaxHeight()
                        .background(MintColors.WindowSurface.copy(alpha = 0.55f))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(AppCategory.entries) { cat ->
                        val selected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) MintColors.MintGreen else Color.Transparent)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.title,
                                color = if (selected) MintColors.OnAccent else MintColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Column 3: Applications List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredBuiltIns, key = { it.first }) { (title, winType, _) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onOpenWindow(winType)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MintWindowIcon(type = winType, size = 26.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = title,
                                color = MintColors.TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    items(filteredApps, key = { it.packageName }) { app ->
                        var showCtx by remember { mutableStateOf(false) }
                        val isPinned = pinnedPackages.contains(app.packageName)

                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .combinedClickable(
                                        onClick = {
                                            onLaunchApp(app)
                                            onDismiss()
                                        },
                                        onLongClick = { showCtx = true }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Android, null, tint = MintColors.MintGreen, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    color = MintColors.TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isPinned) {
                                    Icon(Icons.Rounded.PushPin, null, tint = MintColors.MintGreen, modifier = Modifier.size(14.dp))
                                }
                            }

                            DropdownMenu(expanded = showCtx, onDismissRequest = { showCtx = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Remove from Desktop" else "Pin to Desktop") },
                                    onClick = {
                                        showCtx = false
                                        onTogglePinToDesktop(app)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("App Info (Android)") },
                                    onClick = {
                                        showCtx = false
                                        AppRepository.openAppInfo(context, app.packageName)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    tint: Color = MintColors.TextSecondary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
    }
}
