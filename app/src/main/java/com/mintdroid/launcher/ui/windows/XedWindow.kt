package com.mintdroid.launcher.ui.windows

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.ui.theme.MintColors
import java.io.File

@Composable
fun XedWindow(
    initialPath: String? = null,
    onToast: (String, String) -> Unit
) {
    var currentFilePath by remember(initialPath) { mutableStateOf(initialPath) }
    var text by remember(initialPath) {
        val loaded = initialPath?.let { p ->
            val f = File(p)
            if (f.exists() && f.isFile) runCatching { f.readText() }.getOrDefault("") else ""
        } ?: ""
        mutableStateOf(loaded)
    }
    var isModified by remember { mutableStateOf(false) }
    var showSaveAs by remember { mutableStateOf(false) }

    val lines = remember(text) { text.split('\n') }
    val vScroll = rememberScrollState()

    fun saveToFile(path: String) {
        val f = File(path)
        runCatching {
            f.parentFile?.mkdirs()
            f.writeText(text)
            currentFilePath = f.absolutePath
            isModified = false
            onToast("Xed Editor", "Saved ${f.name}")
        }.onFailure {
            onToast("Xed Error", it.message ?: "Failed to save")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MintColors.WindowBg)) {
        // Xed Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MintColors.WindowSurface)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MintColors.WindowBg)
                    .clickable {
                        currentFilePath = null
                        text = ""
                        isModified = false
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, null, tint = MintColors.TextPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", color = MintColors.TextPrimary, fontSize = 12.sp)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MintColors.MintGreen)
                    .clickable {
                        val path = currentFilePath
                        if (path != null) saveToFile(path) else showSaveAs = true
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Save, null, tint = MintColors.OnAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", color = MintColors.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MintColors.WindowBg)
                    .clickable { showSaveAs = true }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Save As", color = MintColors.TextPrimary, fontSize = 12.sp)
            }

            Text(
                text = (currentFilePath?.let { File(it).name } ?: "Untitled Document") + if (isModified) " *" else "",
                color = MintColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Editor Area with Line Numbers
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(vScroll)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .background(MintColors.WindowSurface.copy(alpha = 0.5f))
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                for (i in 1..lines.size.coerceAtLeast(1)) {
                    Text(
                        text = i.toString(),
                        color = MintColors.TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                if (text.isEmpty()) {
                    Text(
                        "Type text or open a file from Nemo...",
                        color = MintColors.TextMuted,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        isModified = true
                    },
                    textStyle = TextStyle(
                        color = MintColors.TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(MintColors.MintGreen),
                    modifier = Modifier.fillMaxSize().width(600.dp)
                )
            }
        }

        // Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MintColors.WindowSurface)
                .border(0.5.dp, MintColors.Border)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(currentFilePath ?: "Unsaved buffer", color = MintColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("Lines: ${lines.size}  Chars: ${text.length}  UTF-8", color = MintColors.TextSecondary, fontSize = 11.sp)
        }
    }

    if (showSaveAs) {
        val defaultDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        var fileName by remember {
            mutableStateOf(currentFilePath?.let { File(it).name } ?: "note_${System.currentTimeMillis() % 10000}.txt")
        }
        AlertDialog(
            onDismissRequest = { showSaveAs = false },
            title = { Text("Save Document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Folder: ${defaultDir.absolutePath}", fontSize = 11.sp)
                    OutlinedTextField(value = fileName, onValueChange = { fileName = it }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = File(defaultDir, fileName.trim().ifEmpty { "untitled.txt" })
                    saveToFile(target.absolutePath)
                    showSaveAs = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAs = false }) { Text("Cancel") }
            }
        )
    }
}
