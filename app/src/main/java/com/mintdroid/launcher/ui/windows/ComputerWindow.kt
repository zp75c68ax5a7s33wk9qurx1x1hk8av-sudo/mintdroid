package com.mintdroid.launcher.ui.windows

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.ui.theme.MintColors

@Composable
fun ComputerWindow(onOpenFolder: (String) -> Unit) {
    val context = LocalContext.current
    val storageStats = remember {
        val stat = StatFs(Environment.getExternalStorageDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = total - free
        Triple(used, total, if (total > 0) used.toFloat() / total.toFloat() else 0f)
    }
    val memStats = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val used = info.totalMem - info.availMem
        Triple(used, info.totalMem, if (info.totalMem > 0) used.toFloat() / info.totalMem.toFloat() else 0f)
    }

    val quickFolders = remember {
        listOf(
            "Home (/sdcard)" to Environment.getExternalStorageDirectory().absolutePath,
            "Downloads" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath,
            "Pictures" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath,
            "Documents" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Computer — MintDroid System Overview", color = MintColors.MintGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Device: ${Build.MANUFACTURER} ${Build.MODEL}", color = MintColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("OS: MintDroid Cinnamon Desktop (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})", color = MintColors.TextSecondary, fontSize = 12.sp)
            Text("Architecture: ${Build.SUPPORTED_ABIS.joinToString()}", color = MintColors.TextMuted, fontSize = 11.sp)
        }

        // Storage Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storage, null, tint = MintColors.MintGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Internal Storage", color = MintColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("${formatGb(storageStats.first)} / ${formatGb(storageStats.second)}", color = MintColors.TextSecondary, fontSize = 12.sp)
            }
            LinearProgressIndicator(
                progress = { storageStats.third },
                color = MintColors.MintGreen,
                trackColor = MintColors.DesktopBg,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
        }

        // RAM Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Memory, null, tint = MintColors.MintGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("System Memory (RAM)", color = MintColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("${formatGb(memStats.first)} / ${formatGb(memStats.second)}", color = MintColors.TextSecondary, fontSize = 12.sp)
            }
            LinearProgressIndicator(
                progress = { memStats.third },
                color = MintColors.MintGreen,
                trackColor = MintColors.DesktopBg,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
        }

        Text("Directories", color = MintColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            quickFolders.forEach { (title, path) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MintColors.WindowSurface)
                        .clickable { onOpenFolder(path) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = MintColors.MintGreen, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(title, color = MintColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(path, color = MintColors.TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private fun formatGb(bytes: Long): String {
    return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
