package com.mintdroid.launcher.ui.windows

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.mintdroid.launcher.ui.theme.MintColors
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NemoWindow(
    initialPath: String? = null,
    hasStoragePermission: Boolean,
    onRequestStoragePermission: () -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenInTerminal: (String) -> Unit
) {
    val context = LocalContext.current
    val homeDir = remember { Environment.getExternalStorageDirectory() }
    var currentDir by remember(initialPath) {
        val f = initialPath?.let { File(it) }
        mutableStateOf(if (f != null && f.exists() && f.isDirectory) f else homeDir)
    }
    val history = remember { mutableStateListOf<File>() }
    var isGridView by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }

    val files = remember(currentDir, refreshTick, hasStoragePermission) {
        currentDir.listFiles()
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()
    }

    val places = remember {
        listOf(
            Triple("Home", homeDir, Icons.Rounded.Home),
            Triple("Downloads", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), Icons.Rounded.Download),
            Triple("Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), Icons.Rounded.Description),
            Triple("Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), Icons.Rounded.PhotoLibrary),
            Triple("DCIM", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), Icons.Rounded.Image),
            Triple("Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), Icons.Rounded.MusicNote)
        )
    }

    fun navigateTo(dir: File) {
        if (dir.exists() && dir.isDirectory) {
            history.add(currentDir)
            currentDir = dir
        }
    }

    fun openFile(file: File) {
        val ext = file.extension.lowercase()
        if (ext in listOf("jpg", "jpeg", "png", "webp", "bmp", "gif")) {
            onOpenImage(file.absolutePath)
            return
        }
        runCatching {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!hasStoragePermission) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MintColors.WarningAmber.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Grant All Files permission to browse & manage folders in Nemo.",
                    color = MintColors.TextPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onRequestStoragePermission,
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Grant", color = Color(0xFF101809), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Nemo Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MintColors.WindowSurface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NemoToolBtn(Icons.Rounded.ArrowBack, "Back") {
                if (history.isNotEmpty()) {
                    currentDir = history.removeAt(history.lastIndex)
                }
            }
            NemoToolBtn(Icons.Rounded.ArrowUpward, "Up") {
                currentDir.parentFile?.let { if (it.canRead()) navigateTo(it) }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MintColors.DesktopBg)
                    .border(1.dp, MintColors.Border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = currentDir.absolutePath,
                    color = MintColors.TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            NemoToolBtn(Icons.Rounded.CreateNewFolder, "New Folder") { showNewFolderDialog = true }
            NemoToolBtn(if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView, "View") {
                isGridView = !isGridView
            }
            NemoToolBtn(Icons.Rounded.Refresh, "Refresh") { refreshTick++ }
        }

        // Sidebar + Content
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Places Sidebar
            LazyColumn(
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF222522))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                item {
                    Text("Places", color = MintColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(6.dp))
                }
                items(places) { (label, dir, icon) ->
                    val active = currentDir.absolutePath == dir.absolutePath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MintColors.MintGreen.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable {
                                if (!dir.exists()) dir.mkdirs()
                                navigateTo(dir)
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = if (active) MintColors.MintGreen else MintColors.TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(label, color = MintColors.TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { onOpenInTerminal(currentDir.absolutePath) }) {
                        Text("Open Terminal", color = MintColors.MintGreen, fontSize = 11.sp)
                    }
                }
            }

            // Files View
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(MintColors.WindowBg).padding(8.dp)) {
                if (files.isEmpty()) {
                    Text(
                        text = if (hasStoragePermission) "Empty folder" else "No readable files here (grant Storage access above)",
                        color = MintColors.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(files, key = { it.absolutePath }) { file ->
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .combinedClickable(
                                            onClick = { if (file.isDirectory) navigateTo(file) else openFile(file) },
                                            onLongClick = { showMenu = true }
                                        )
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FileTypeIcon(file, size = 38.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = file.name,
                                        color = MintColors.TextPrimary,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FileContextMenu(
                                    expanded = showMenu,
                                    onDismiss = { showMenu = false },
                                    onRename = { renameTarget = file },
                                    onDelete = {
                                        file.deleteRecursively()
                                        refreshTick++
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        items(files, key = { it.absolutePath }) { file ->
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .combinedClickable(
                                            onClick = { if (file.isDirectory) navigateTo(file) else openFile(file) },
                                            onLongClick = { showMenu = true }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FileTypeIcon(file, size = 22.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        file.name,
                                        color = MintColors.TextPrimary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        if (file.isDirectory) "Folder" else formatSize(file.length()),
                                        color = MintColors.TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                FileContextMenu(
                                    expanded = showMenu,
                                    onDismiss = { showMenu = false },
                                    onRename = { renameTarget = file },
                                    onDelete = {
                                        file.deleteRecursively()
                                        refreshTick++
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("New Folder") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(value = folderName, onValueChange = { folderName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = File(currentDir, folderName.trim())
                    if (folderName.isNotBlank() && !target.exists()) target.mkdirs()
                    showNewFolderDialog = false
                    refreshTick++
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { file ->
        var newName by remember(file) { mutableStateOf(file.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        file.renameTo(File(file.parentFile, newName.trim()))
                        refreshTick++
                    }
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FileContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Rename") }, onClick = { onDismiss(); onRename() })
        DropdownMenuItem(text = { Text("Delete", color = MintColors.CloseRed) }, onClick = { onDismiss(); onDelete() })
    }
}

@Composable
private fun NemoToolBtn(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MintColors.WindowBg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = MintColors.TextPrimary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun FileTypeIcon(file: File, size: androidx.compose.ui.unit.Dp) {
    val ext = file.extension.lowercase()
    val (icon, tint) = when {
        file.isDirectory -> Icons.Rounded.Folder to MintColors.MintGreen
        ext in listOf("jpg", "jpeg", "png", "webp", "gif") -> Icons.Rounded.Image to Color(0xFF79C0FF)
        ext in listOf("mp3", "m4a", "wav", "ogg", "flac") -> Icons.Rounded.MusicNote to Color(0xFFFFB86C)
        else -> Icons.Rounded.Description to MintColors.TextSecondary
    }
    Icon(icon, contentDescription = file.name, tint = tint, modifier = Modifier.size(size))
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}

@Composable
fun ImageViewerWindow(imagePath: String?) {
    val bitmap = remember(imagePath) {
        imagePath?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
    }
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212)), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = imagePath,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        } else {
            Text("Unable to load image", color = MintColors.TextMuted)
        }
    }
}
