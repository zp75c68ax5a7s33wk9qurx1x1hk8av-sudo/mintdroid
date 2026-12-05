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

data class TerminalLine(val text: String, val color: Color)

@Composable
fun TerminalWindow(
    initialPath: String? = null,
    installedApps: List<InstalledApp>,
    onOpenXed: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val accentColor = MintColors.MintGreen
    val normalTextColor = Color(0xFFF0F2F0)
    val subTextColor = Color(0xFFB5BCB5)
    val errColor = MintColors.CloseRed

    var cwd by remember(initialPath) {
        val f = initialPath?.let { File(it) }
        mutableStateOf(if (f != null && f.exists() && f.isDirectory) f else Environment.getExternalStorageDirectory())
    }
    var commandInput by remember { mutableStateOf("") }
    val lines = remember {
        mutableStateListOf(
            TerminalLine("Linux Mint 22 (Wilma) ARM64 — MintDroid Cinnamon Terminal", accentColor),
            TerminalLine("Arch: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"} | Type 'help' or 'neofetch'.", subTextColor)
        )
    }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.lastIndex)
        }
    }

    fun appendLine(text: String, color: Color = normalTextColor) {
        for (part in text.split('\n')) {
            lines.add(TerminalLine(part, color))
        }
    }

    fun executeCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        lines.add(TerminalLine("mint@arm64:${cwd.name.ifEmpty { "/" }}$ $cmd", accentColor))

        val parts = cmd.split(Regex("\\s+"))
        val head = parts[0]
        val arg = cmd.removePrefix(head).trim()

        when (head) {
            "clear" -> lines.clear()
            "help" -> appendLine(
                """
                Built-in Linux Mint ARM commands:
                  neofetch        Show Linux Mint 22 ARM64 + device specs
                  uname [-a]      Print ARM64 kernel & architecture
                  pwd / cd / ls   Navigate folders on /sdcard
                  touch <file>    Create empty file
                  edit <file>     Open file in Xed Text Editor
                  cat <file>      Print file contents
                  mkdir / rm      Create or remove file/folder
                  ip              Show local Wi-Fi IP address
                  apps            List installed Android apps
                  launch <name>   Launch Android app
                  clear           Clear terminal
                Other commands execute via Android /system/bin/sh.
                """.trimIndent(),
                subTextColor
            )
            "pwd" -> appendLine(cwd.absolutePath)
            "whoami" -> appendLine("mint")
            "date" -> appendLine(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.getDefault()).format(Date()))
            "uname" -> appendLine(
                "Linux mintdroid ${System.getProperty("os.version") ?: "6.1.0"}-mint-arm64 #1 SMP PREEMPT ${Build.SUPPORTED_ABIS.firstOrNull() ?: "aarch64"} GNU/Linux"
            )
            "ip" -> appendLine("wlan0: ${SystemStatusManager.getLocalIpv4Address() ?: "disconnected"}")
            "cd" -> {
                val target = when {
                    arg.isEmpty() || arg == "~" -> Environment.getExternalStorageDirectory()
                    arg == ".." -> cwd.parentFile ?: cwd
                    arg.startsWith("/") -> File(arg)
                    else -> File(cwd, arg)
                }
                if (target.exists() && target.isDirectory) cwd = target.canonicalFile
                else appendLine("cd: no such directory: $arg", errColor)
            }
            "ls" -> {
                val target = if (arg.isEmpty() || arg.startsWith("-")) cwd else File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                val list = target.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                if (list == null) appendLine("ls: cannot access '${target.absolutePath}'", errColor)
                else for (f in list) {
                    appendLine(if (f.isDirectory) "${f.name}/" else f.name, if (f.isDirectory) accentColor else normalTextColor)
                }
            }
            "touch" -> {
                if (arg.isEmpty()) appendLine("touch: missing file operand", errColor)
                else {
                    val f = File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                    runCatching { f.createNewFile(); appendLine("Created ${f.name}") }
                        .onFailure { appendLine("touch: ${it.message}", errColor) }
                }
            }
            "edit", "xed" -> {
                val f = File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                if (arg.isEmpty()) appendLine("edit: specify a filename", errColor)
                else {
                    runCatching { if (!f.exists()) f.createNewFile() }
                    onOpenXed(f.absolutePath)
                    appendLine("Opened ${f.name} in Xed Editor", accentColor)
                }
            }
            "mkdir" -> {
                if (arg.isEmpty()) appendLine("mkdir: missing operand", errColor)
                else {
                    val f = File(cwd, arg)
                    if (f.mkdirs()) appendLine("Created ${f.absolutePath}")
                    else appendLine("mkdir: failed to create ${f.absolutePath}", errColor)
                }
            }
            "rm" -> {
                val targetName = arg.removePrefix("-rf ").removePrefix("-r ").trim()
                val f = File(if (targetName.startsWith("/")) targetName else "${cwd.absolutePath}/$targetName")
                if (f.exists() && f.deleteRecursively()) appendLine("Removed ${f.name}")
                else appendLine("rm: cannot remove '$targetName'", errColor)
            }
            "cat" -> {
                val f = File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                if (!f.exists() || !f.isFile) appendLine("cat: file not found: $arg", errColor)
                else appendLine(runCatching { f.readText().take(4096) }.getOrElse { "Error: ${it.message}" })
            }
            "apps" -> installedApps.take(40).forEach { app ->
                appendLine("${app.label.padEnd(24)} ${app.packageName}")
            }
            "launch" -> {
                val match = installedApps.firstOrNull {
                    it.packageName.equals(arg, ignoreCase = true) || it.label.contains(arg, ignoreCase = true)
                }
                if (match != null && AppRepository.launchApp(context, match.packageName)) {
                    appendLine("Launched ${match.label} (${match.packageName})", accentColor)
                } else appendLine("App not found: $arg", errColor)
            }
            "neofetch" -> {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                val totalMb = memInfo.totalMem / (1024 * 1024)
                val availMb = memInfo.availMem / (1024 * 1024)
                val ip = SystemStatusManager.getLocalIpv4Address() ?: "offline"
                val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                appendLine(
                    """
                     MMMMMMMMMMMMMMMMMMMMMMMMM   mint@arm64
                     MMMN   NMMMMMMMMMMMMMMMMM   ----------
                     MMM     MMMMMMMMMMMMMMMMM   OS: Linux Mint 22 (Wilma) ARM64
                     MMM   MMMMM    MMMM   MMM   Host: ${Build.MANUFACTURER} ${Build.MODEL}
                     MMM   MMMM  MM  MM  M MMM   Arch: $abi (Android ${Build.VERSION.RELEASE})
                     MMM   MMMM  MM  MM  M MMM   Kernel: ${System.getProperty("os.version") ?: "Linux ARM"}
                     MMM   MMMM  MM  MM  M MMM   DE: Cinnamon 6.2 Mobile
                     MMMN.  ...  ..  ..  .NMMM   Memory: ${totalMb - availMb} MiB / $totalMb MiB
                     MMMMMMMMMMMMMMMMMMMMMMMMM   Wi-Fi IP: $ip
                    """.trimIndent(),
                    accentColor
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
                    appendLine(result.take(4096), subTextColor)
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("neofetch", "uname -a", "ls", "ip", "apps", "clear").forEach { quick ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF262A2E))
                        .clickable { executeCommand(quick) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(quick, color = accentColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(lines) { line ->
                Text(line.text, color = line.color, fontSize = 12.sp, fontFamily = FontFamily.Monospace, lineHeight = 16.sp)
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
                text = "mint@arm64:~$ ",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            BasicTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                singleLine = true,
                textStyle = TextStyle(color = normalTextColor, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                cursorBrush = SolidColor(accentColor),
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
                color = accentColor,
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
