package com.mintdroid.launcher.ui.windows

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.model.InstalledApp
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.ui.theme.MintColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun SystemMonitorWindow(installedApps: List<InstalledApp>) {
    val context = LocalContext.current
    val cpuHistory = remember { mutableStateListOf<Float>().apply { repeat(30) { add(0.15f) } } }
    val ramHistory = remember { mutableStateListOf<Float>().apply { repeat(30) { add(0.4f) } } }
    var currentRamRatio by remember { mutableFloatStateOf(0.4f) }
    var ramLabel by remember { mutableStateOfText() }

    val cores = remember { Runtime.getRuntime().availableProcessors() }
    val storageRatio = remember {
        val s = StatFs(Environment.getExternalStorageDirectory().path)
        val total = s.totalBytes.coerceAtLeast(1)
        ((total - s.availableBytes).toFloat() / total.toFloat())
    }

    LaunchedEffect(Unit) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        var prevTotal = 0L
        var prevIdle = 0L
        while (true) {
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val used = (info.totalMem - info.availMem).coerceAtLeast(0L)
            val ratio = (used.toFloat() / info.totalMem.coerceAtLeast(1L).toFloat()).coerceIn(0.05f, 1f)
            currentRamRatio = ratio
            ramLabel = "${used / (1024 * 1024)} / ${info.totalMem / (1024 * 1024)} MiB"

            ramHistory.removeAt(0)
            ramHistory.add(ratio)

            val cpuSample = readProcStatCpu(prevTotal, prevIdle)
            if (cpuSample != null) {
                prevTotal = cpuSample.second
                prevIdle = cpuSample.third
                cpuHistory.removeAt(0)
                cpuHistory.add(cpuSample.first.coerceIn(0.04f, 1f))
            } else {
                // Fallback synthetic activity based on JVM load if /proc/stat restricted on newer Android
                val jvmLoad = ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()).toFloat() /
                    Runtime.getRuntime().maxMemory().coerceAtLeast(1L).toFloat()).coerceIn(0.08f, 0.85f)
                cpuHistory.removeAt(0)
                cpuHistory.add(jvmLoad)
            }
            delay(1000)
        }
    }

    val accentColor = MintColors.MintGreen
    val gridColor = MintColors.Border

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MintColors.WindowBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "System Monitor — Linux Mint ARM64 (${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"})",
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MintColors.WindowSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU Activity ($cores ARM Cores)", color = MintColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${(cpuHistory.last() * 100).toInt()}%", color = accentColor, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                SparklineGraph(points = cpuHistory, lineColor = accentColor, gridColor = gridColor)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MintColors.WindowSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Memory (RAM)", color = MintColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(ramLabel, color = Color(0xFF4AA8FF), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                SparklineGraph(points = ramHistory, lineColor = Color(0xFF4AA8FF), gridColor = gridColor)
                LinearProgressIndicator(
                    progress = { currentRamRatio },
                    color = Color(0xFF4AA8FF),
                    trackColor = MintColors.DesktopBg,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MintColors.WindowSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Disk Usage (/sdcard)", color = MintColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${(storageRatio * 100).toInt()}%", color = accentColor, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                LinearProgressIndicator(
                    progress = { storageRatio },
                    color = accentColor,
                    trackColor = MintColors.DesktopBg,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }

        item {
            Text("Installed Processes / Apps (${installedApps.size})", color = MintColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        items(installedApps.take(25), key = { it.packageName }) { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MintColors.WindowSurface)
                    .clickable { AppRepository.launchApp(context, app.packageName) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, color = MintColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(app.packageName, color = MintColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Text("Open", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun mutableStateOfText() = remember { androidx.compose.runtime.mutableStateOf("") }

@Composable
private fun SparklineGraph(points: List<Float>, lineColor: Color, gridColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF151817))
    ) {
        val w = size.width
        val h = size.height
        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (points.size < 2) return@Canvas
        val step = w / (points.size - 1)
        val path = Path()
        points.forEachIndexed { idx, v ->
            val x = idx * step
            val y = h - (v.coerceIn(0f, 1f) * (h - 8f)) - 4f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, lineColor, style = Stroke(width = 3f))
    }
}

private fun readProcStatCpu(prevTotal: Long, prevIdle: Long): Triple<Float, Long, Long>? {
    return runCatching {
        val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
        val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (parts.size < 4) return null
        val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
        val total = parts.sum()
        val diffTotal = (total - prevTotal).coerceAtLeast(1L)
        val diffIdle = (idle - prevIdle).coerceAtLeast(0L)
        val usage = (diffTotal - diffIdle).toFloat() / diffTotal.toFloat()
        Triple(usage, total, idle)
    }.getOrNull()
}
