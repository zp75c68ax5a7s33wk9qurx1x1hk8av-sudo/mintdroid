package com.mintdroid.launcher.ui.windows

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.ui.theme.MintColors
import java.io.File

object MintTrashManager {
    fun getTrashDir(): File {
        val dir = File(Environment.getExternalStorageDirectory(), ".MintTrash")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun moveToTrash(file: File): Boolean {
        val trashDir = getTrashDir()
        val dest = File(trashDir, "${System.currentTimeMillis()}_${file.name}")
        return file.renameTo(dest)
    }
}

@Composable
fun TrashWindow(onToast: (String, String) -> Unit) {
    val trashDir = remember { MintTrashManager.getTrashDir() }
    var refreshTick by remember { mutableIntStateOf(0) }
    val items = remember(refreshTick) {
        trashDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().background(MintColors.WindowBg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Trash (${items.size} items)", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Button(
                onClick = {
                    items.forEach { it.deleteRecursively() }
                    refreshTick++
                    onToast("Trash", "Emptied Trash")
                },
                enabled = items.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MintColors.CloseRed)
            ) {
                Text("Empty Trash", color = Color.White, fontSize = 12.sp)
            }
        }

        if (items.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Trash is empty", color = MintColors.TextMuted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items, key = { it.absolutePath }) { f ->
                    val displayName = f.name.substringAfter('_', f.name)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MintColors.WindowSurface)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(displayName, color = MintColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Rounded.RestoreFromTrash,
                            contentDescription = "Restore",
                            tint = MintColors.MintGreen,
                            modifier = Modifier.size(22.dp).clickable {
                                val restoreDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                if (!restoreDir.exists()) restoreDir.mkdirs()
                                val target = File(restoreDir, displayName)
                                f.renameTo(target)
                                refreshTick++
                                onToast("Trash", "Restored to Downloads/$displayName")
                            }
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = "Delete permanently",
                            tint = MintColors.CloseRed,
                            modifier = Modifier.size(22.dp).clickable {
                                f.deleteRecursively()
                                refreshTick++
                            }
                        )
                    }
                }
            }
        }
    }
}
