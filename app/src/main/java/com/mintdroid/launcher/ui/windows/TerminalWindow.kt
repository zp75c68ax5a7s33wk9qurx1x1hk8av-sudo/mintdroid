package com.mintdroid.launcher.ui.windows

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.model.InstalledApp
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.system.SystemStatusManager
import com.mintdroid.launcher.ui.theme.MintColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TerminalLine(val text: String, val color: Color = MintColors.TextPrimary)

@Composable
fun TerminalWindow(
    initialPath: String? = null,
    installedApps: List<InstalledApp>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var cwd by remember(initialPath) {
        val f = initialPath?.let { File(it) }
        mutableStateOf(if (f != null && f.exists() && f.isDirectory) f else Environment.getExternalStorageDirectory())
    }
    var commandInput by remember { mutableStateOf("") }
    val lines = remember {
        mutableStateListOf(
            TerminalLine("MintDroid Cinnamon Terminal — Linux Mint 22 Edition", MintColors.MintGreen),
            TerminalLine("Type 'help' for built-in commands or run shell utilities (ls, df, getprop, neofetch).", MintColors.TextSecondary)
        )
    }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.lastIndex)
        }
    }

    fun appendLine(text: String, color: Color = MintColors.TextPrimary) {
        for (part in text.split('\n')) {
            lines.add(TerminalLine(part, color))
        }
    }

    fun executeCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        lines.add(TerminalLine("mint@mintdroid:${cwd.name.ifEmpty { "/" }}$ $cmd", MintColors.MintGreen))

        val parts = cmd.split(Regex("\\s+"))
        val head = parts[0]
        val arg = cmd.removePrefix(head).trim()

        when (head) {
            "clear" -> lines.clear()
            "help" -> appendLine(
                """
                Built-in commands:
                  neofetch        Show Linux Mint + Android system info
                  pwd             Print current working directory
                  cd <dir>        Change directory
                  ls [dir]        List files
                  cat <file>      Print file contents
                  mkdir <name>    Create directory
                  ip              Show local Wi-Fi IP address
                  apps            List installed Android apps
                  launch <pkg>    Launch Android app by package or name
                  date            Show current date/time
                  clear           Clear terminal
                Any other command runs via Android /system/bin/sh.
                """.trimIndent(),
                MintColors.TextSecondary
            )
            "pwd" -> appendLine(cwd.absolutePath)
            "whoami" -> appendLine("mint")
            "date" -> appendLine(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.getDefault()).format(Date()))
            "uname" -> appendLine("Linux mintdroid ${Build.VERSION.RELEASE} ${Build.SUPPORTED_ABIS.firstOrNull() ?: "aarch64"} Android")
            "ip" -> appendLine("wlan0: ${SystemStatusManager.getLocalIpv4Address() ?: "disconnected"}")
            "cd" -> {
                val target = when {
                    arg.isEmpty() || arg == "~" -> Environment.getExternalStorageDirectory()
                    arg == ".." -> cwd.parentFile ?: cwd
                    arg.startsWith("/") -> File(arg)
                    else -> File(cwd, arg)
                }
                if (target.exists() && target.isDirectory) {
                    cwd = target.canonicalFile
                } else {
                    appendLine("cd: no such directory: $arg", MintColors.CloseRed)
                }
            }
            "ls" -> {
                val target = if (arg.isEmpty()) cwd else File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                val list = target.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                if (list == null) {
                    appendLine("ls: cannot access '${target.absolutePath}'", MintColors.CloseRed)
                } else {
                    for (f in list) {
                        appendLine(if (f.isDirectory) "${f.name}/" else f.name, if (f.isDirectory) MintColors.MintGreen else MintColors.TextPrimary)
                    }
                }
            }
            "mkdir" -> {
                if (arg.isEmpty()) appendLine("mkdir: missing operand", MintColors.CloseRed)
                else {
                    val f = File(cwd, arg)
                    if (f.mkdirs()) appendLine("Created ${f.absolutePath}")
                    else appendLine("mkdir: failed to create ${f.absolutePath}", MintColors.CloseRed)
                }
            }
            "cat" -> {
                val f = File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                if (!f.exists() || !f.isFile) appendLine("cat: file not found: $arg", MintColors.CloseRed)
                else appendLine(runCatching { f.readText().take(4096) }.getOrElse { "Error: ${it.message}" })
            }
            "apps" -> {
                installedApps.take(40).forEach { app ->
                    appendLine("${app.label.padEnd(24)} ${app.packageName}")
                }
            }
            "launch" -> {
                val match = installedApps.firstOrNull {
                    it.packageName.equals(arg, ignoreCase = true) || it.label.contains(arg, ignoreCase = true)
                }
                if (match != null && AppRepository.launchApp(context, match.packageName)) {
                    appendLine("Launched ${match.label} (${match.packageName})", MintColors.MintGreen)
                } else {
                    appendLine("App not found: $arg", MintColors.CloseRed)
                }
            }
            "neofetch" -> {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                val totalMb = memInfo.totalMem / (1024 * 1024)
                val availMb = memInfo.availMem / (1024 * 1024)
                val ip = SystemStatusManager.getLocalIpv4Address() ?: "offline"
                appendLine(
                    """
                     MMMMMMMMMMMMMMMMMMMMMMMMM   mint@mintdroid
                     MMMN   NMMMMMMMMMMMMMMMMM   --------------
                     MMM     MMMMMMMMMMMMMMMMM   OS: MintDroid (Linux Mint Cinnamon UI)
                     MMM   MMMMM    MMMM   MMM   Host: ${Build.MANUFACTURER} ${Build.MODEL}
                     MMM   MMMM  MM  MM  M MMM   Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                     MMM   MMMM  MM  MM  M MMM   Kernel: ${System.getProperty("os.version") ?: "Android Linux"}
                     MMM   MMMM  MM  MM  M MMM   DE: Cinnamon Mobile
                     MMMN.  ...  ..  ..  .NMMM   Memory: ${totalMb - availMb} MiB / $totalMb MiB
                     MMMMMMMMMMMMMMMMMMMMMMMMM   Wi-Fi IP: $ip
                    """.trimIndent(),
                    MintColors.MintGreen
                )
            }
            else -> {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val proc = ProcessBuilder("/system/bin/sh", "-c", cmd)
                                .directory(cwd)
                                .redirectErrorStream(true)
                                .start()
                            val out = proc.inputStream.bufferedReader().readText()
                            proc.waitFor()
                            out.ifBlank { "(exit ${proc.exitValue()})" }
                        }.getOrElse { "sh error: ${it.message}" }
                    }
                    appendLine(result.take(4096), MintColors.TextSecondary)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintColors.TerminalBg)
            .padding(10.dp)
    ) {
        // Quick shortcut chips
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("neofetch", "ls", "ip", "apps", "clear").forEach { quick ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF262A2E))
                        .clickable { executeCommand(quick) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(quick, color = MintColors.MintGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(lines) { line ->
                Text(
                    text = line.text,
                    color = line.color,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF202326))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "mint@mintdroid:~$ ",
                color = MintColors.MintGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            BasicTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                singleLine = true,
                textStyle = TextStyle(
                    color = MintColors.TextPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                ),
                cursorBrush = SolidColor(MintColors.MintGreen),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    executeCommand(commandInput)
                    commandInput = ""
                }),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "RUN",
                color = MintColors.MintGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    executeCommand(commandInput)
                    commandInput = ""
                }
            )
        }
    }
}
