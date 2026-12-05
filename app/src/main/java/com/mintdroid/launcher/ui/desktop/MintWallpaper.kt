package com.mintdroid.launcher.ui.desktop

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.mintdroid.launcher.model.WallpaperStyle
import java.io.File

@Composable
fun MintWallpaper(
    style: WallpaperStyle,
    customImagePath: String?,
    modifier: Modifier = Modifier
) {
    val customBitmap = remember(customImagePath) {
        if (!customImagePath.isNullOrBlank() && File(customImagePath).exists()) {
            runCatching { BitmapFactory.decodeFile(customImagePath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Desktop Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                when (style) {
                    WallpaperStyle.MINT_Y_DARK -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF131915), Color(0xFF1F2B21), Color(0xFF101511)),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            )
                        )
                        // Subtle geometric Mint triangles/facets
                        val facet1 = Path().apply {
                            moveTo(0f, h * 0.25f)
                            lineTo(w * 0.55f, 0f)
                            lineTo(w * 0.35f, h * 0.65f)
                            close()
                        }
                        drawPath(facet1, Color(0x1887CF3E))

                        val facet2 = Path().apply {
                            moveTo(w, h * 0.15f)
                            lineTo(w * 0.45f, h * 0.5f)
                            lineTo(w, h * 0.9f)
                            close()
                        }
                        drawPath(facet2, Color(0x14529421))

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x2A87CF3E), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.46f),
                                radius = minOf(w, h) * 0.5f
                            ),
                            center = Offset(w * 0.5f, h * 0.46f),
                            radius = minOf(w, h) * 0.5f
                        )
                    }

                    WallpaperStyle.MINT_LEAF_CLASSIC -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF2B4227), Color(0xFF192417), Color(0xFF0E130D)),
                                center = Offset(w * 0.5f, h * 0.45f),
                                radius = maxOf(w, h) * 0.7f
                            )
                        )
                    }

                    WallpaperStyle.VERA_EMERALD -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0E2922), Color(0xFF184D37), Color(0xFF0C1A16))
                            )
                        )
                        val wave = Path().apply {
                            moveTo(0f, h * 0.72f)
                            cubicTo(w * 0.3f, h * 0.5f, w * 0.7f, h * 0.85f, w, h * 0.62f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(wave, Color(0x2887CF3E))
                    }

                    WallpaperStyle.WILMA_ABSTRACT -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF121820), Color(0xFF1A2E26), Color(0xFF0D1412)),
                                start = Offset(0f, h),
                                end = Offset(w, 0f)
                            )
                        )
                        for (i in 1..4) {
                            drawCircle(
                                color = Color(0x1F87CF3E),
                                radius = minOf(w, h) * (0.18f * i),
                                center = Offset(w * 0.5f, h * 0.46f),
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                }

                // Centered Linux Mint Leaf Watermark
                val cx = w * 0.5f
                val cy = h * 0.46f
                val r = minOf(w, h) * 0.13f

                drawCircle(
                    color = Color(0x26FFFFFF),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = r * 0.12f)
                )

                val leaf = Path().apply {
                    moveTo(cx - r * 0.46f, cy - r * 0.35f)
                    lineTo(cx - r * 0.1f, cy - r * 0.35f)
                    cubicTo(
                        cx + r * 0.35f, cy - r * 0.35f,
                        cx + r * 0.46f, cy - r * 0.05f,
                        cx + r * 0.46f, cy + r * 0.35f
                    )
                    lineTo(cx + r * 0.25f, cy + r * 0.35f)
                    lineTo(cx + r * 0.25f, cy + r * 0.02f)
                    cubicTo(
                        cx + r * 0.25f, cy - r * 0.14f,
                        cx + r * 0.14f, cy - r * 0.18f,
                        cx - r * 0.1f, cy - r * 0.18f
                    )
                    lineTo(cx - r * 0.26f, cy - r * 0.18f)
                    lineTo(cx - r * 0.26f, cy + r * 0.35f)
                    lineTo(cx - r * 0.46f, cy + r * 0.35f)
                    close()
                }
                drawPath(leaf, Color(0x4287CF3E))
            }
        }
    }
}
