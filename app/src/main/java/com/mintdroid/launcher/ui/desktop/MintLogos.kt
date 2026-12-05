package com.mintdroid.launcher.ui.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mintdroid.launcher.model.WindowType
import com.mintdroid.launcher.ui.theme.MintColors

@Composable
fun MintLeafEmblem(size: Dp = 26.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.46f

        drawCircle(
            brush = Brush.linearGradient(listOf(MintColors.MintGreen, MintColors.MintGreenDark)),
            radius = r,
            center = OffsetCompat(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = r * 0.88f,
            center = OffsetCompat(cx, cy),
            style = Stroke(width = r * 0.1f)
        )

        val leaf = Path().apply {
            moveTo(cx - r * 0.44f, cy - r * 0.34f)
            lineTo(cx - r * 0.08f, cy - r * 0.34f)
            cubicTo(cx + r * 0.36f, cy - r * 0.34f, cx + r * 0.44f, cy - r * 0.02f, cx + r * 0.44f, cy + r * 0.34f)
            lineTo(cx + r * 0.24f, cy + r * 0.34f)
            lineTo(cx + r * 0.24f, cy + r * 0.04f)
            cubicTo(cx + r * 0.24f, cy - r * 0.12f, cx + r * 0.12f, cy - r * 0.16f, cx - r * 0.08f, cy - r * 0.16f)
            lineTo(cx - r * 0.25f, cy - r * 0.16f)
            lineTo(cx - r * 0.25f, cy + r * 0.34f)
            lineTo(cx - r * 0.44f, cy + r * 0.34f)
            close()
        }
        drawPath(leaf, Color.White)
    }
}

private fun OffsetCompat(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x, y)

@Composable
fun MintWindowIcon(type: WindowType, size: Dp = 40.dp) {
    val (bg, icon, tint) = when (type) {
        WindowType.COMPUTER -> Triple(Color(0xFF3E6B89), Icons.Rounded.Computer, Color.White)
        WindowType.NEMO -> Triple(MintColors.MintGreenDark, Icons.Rounded.Folder, Color(0xFFEAF7DC))
        WindowType.TERMINAL -> Triple(Color(0xFF23272A), Icons.Rounded.Terminal, MintColors.MintGreen)
        WindowType.MINT_CONNECT -> Triple(Color(0xFF2D6A4F), Icons.Rounded.WifiTethering, Color(0xFFD8F3DC))
        WindowType.CAMERA -> Triple(Color(0xFF455A64), Icons.Rounded.CameraAlt, Color.White)
        WindowType.RECORDER -> Triple(Color(0xFF8C3B3B), Icons.Rounded.Mic, Color.White)
        WindowType.SETTINGS -> Triple(Color(0xFF4E5951), Icons.Rounded.Settings, MintColors.MintGreen)
        WindowType.IMAGE_VIEWER -> Triple(Color(0xFF5D4B7A), Icons.Rounded.Image, Color.White)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = type.name,
            tint = tint,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun MintHomeFolderIcon(size: Dp = 40.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(MintColors.MintGreenDark),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = "Home",
            tint = Color(0xFFEAF7DC),
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun WindowControlCircle(color: Color, size: Dp = 14.dp, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
