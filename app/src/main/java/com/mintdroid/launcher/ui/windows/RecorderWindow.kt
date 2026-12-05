package com.mintdroid.launcher.ui.windows

import android.media.MediaPlayer
import android.media.MediaRecorder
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.ui.theme.MintColors
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecorderWindow(
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onToast: (String, String) -> Unit
) {
    val context = LocalContext.current

    if (!hasMicPermission) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Mic, null, tint = MintColors.MintGreen, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Microphone Permission Required", color = MintColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Grant Microphone access to record audio in Mint Sound Recorder.",
                color = MintColors.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRequestMicPermission,
                colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen)
            ) {
                Text("Grant Microphone Permission", color = MintColors.OnAccent, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val recordDir = remember {
        val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "MintDroid")
        if (pub.exists() || pub.mkdirs()) pub else context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)!!
    }

    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    val bars = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.1f) } } }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    val recordings = remember(refreshTick) {
        recordDir.listFiles { f -> f.isFile && f.extension.lowercase() in listOf("m4a", "mp3", "3gp") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            elapsedSec = 0
            var subTick = 0
            while (isRecording) {
                delay(100)
                subTick++
                if (subTick % 10 == 0) elapsedSec++
                val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                bars.removeAt(0)
                bars.add(amp.coerceIn(0.08f, 1f))
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
            runCatching { player?.stop(); player?.release() }
        }
    }

    fun startRecording() {
        val file = File(recordDir, "REC_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        runCatching {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128000)
            mr.setAudioSamplingRate(44100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            isRecording = true
        }.onFailure {
            runCatching { mr.release() }
            onToast("Recorder Error", it.message ?: "Failed to start recording")
        }
    }

    fun stopRecording() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        refreshTick++
        onToast("Sound Recorder", "Saved audio to ${recordDir.name}")
    }

    fun togglePlay(file: File) {
        if (playingPath == file.absolutePath) {
            runCatching { player?.stop(); player?.release() }
            player = null
            playingPath = null
            return
        }
        runCatching { player?.stop(); player?.release() }
        val mp = MediaPlayer()
        runCatching {
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                playingPath = null
                runCatching { mp.release() }
                player = null
            }
            mp.prepare()
            mp.start()
            player = mp
            playingPath = file.absolutePath
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Waveform & Record Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MintColors.WindowSurface)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                color = if (isRecording) MintColors.MintGreen else MintColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                bars.forEach { level ->
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height((44 * level).dp.coerceAtLeast(4.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isRecording) MintColors.MintGreen else MintColors.TextMuted)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) MintColors.CloseRed else MintColors.MintGreen)
                    .clickable { if (isRecording) stopRecording() else startRecording() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isRecording) "Stop" else "Record",
                    tint = if (isRecording) Color.White else Color(0xFF101809),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Text("Recordings (${recordings.size})", color = MintColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(recordings, key = { it.absolutePath }) { file ->
                val isPlaying = playingPath == file.absolutePath
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MintColors.WindowSurface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = MintColors.MintGreen,
                        modifier = Modifier.size(24.dp).clickable { togglePlay(file) }
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, color = MintColors.TextPrimary, fontSize = 12.sp)
                        Text("${file.length() / 1024} KB", color = MintColors.TextMuted, fontSize = 10.sp)
                    }
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = MintColors.CloseRed,
                        modifier = Modifier.size(20.dp).clickable {
                            if (isPlaying) togglePlay(file)
                            file.delete()
                            refreshTick++
                        }
                    )
                }
            }
        }
    }
}
