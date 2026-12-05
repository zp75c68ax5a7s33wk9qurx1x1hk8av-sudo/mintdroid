package com.mintdroid.launcher.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.mintdroid.launcher.model.AppWindow
import com.mintdroid.launcher.ui.theme.MintColors
import kotlin.math.roundToInt

@Composable
fun CinnamonWindowFrame(
    window: AppWindow,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    if (window.isMinimized) return

    BoxWithConstraints(modifier = Modifier.fillMaxSize().zIndex(window.zIndex.toFloat())) {
        val density = LocalDensity.current
        val availWidthPx = with(density) { maxWidth.toPx() }
        val availHeightPx = with(density) { maxHeight.toPx() }

        val targetW = if (window.isMaximized || maxWidth < 460.dp) {
            maxWidth
        } else {
            window.widthDp.dp.coerceAtMost(maxWidth - 16.dp)
        }
        val targetH = if (window.isMaximized || maxHeight < 520.dp) {
            maxHeight
        } else {
            window.heightDp.dp.coerceAtMost(maxHeight - 16.dp)
        }

        val wPx = with(density) { targetW.toPx() }
        val hPx = with(density) { targetH.toPx() }

        val clampedX = if (window.isMaximized || maxWidth < 460.dp) 0f
        else window.offsetX.coerceIn(0f, (availWidthPx - wPx).coerceAtLeast(0f))

        val clampedY = if (window.isMaximized || maxHeight < 520.dp) 0f
        else window.offsetY.coerceIn(0f, (availHeightPx - hPx).coerceAtLeast(0f))

        val shape = if (window.isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp)
        val borderColor = if (isFocused) MintColors.BorderFocused else MintColors.Border

        Column(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .size(targetW, targetH)
                .shadow(if (isFocused) 16.dp else 6.dp, shape)
                .clip(shape)
                .background(MintColors.WindowBg)
                .border(if (isFocused) 1.5.dp else 1.dp, borderColor, shape)
                .pointerInput(window.id) {
                    detectTapGestures(onPress = { onFocus() })
                }
        ) {
            // Mint-Y Dark Titlebar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(if (isFocused) MintColors.TitleBarActive else MintColors.TitleBarInactive)
                    .pointerInput(window.id, window.isMaximized) {
                        if (!window.isMaximized) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onFocus()
                                onMove(dragAmount.x, dragAmount.y)
                            }
                        }
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MintWindowIcon(type = window.type, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = window.title,
                    color = if (isFocused) MintColors.TextPrimary else MintColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF474B47))
                            .clickable { onMinimize() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = MintColors.TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF474B47))
                            .clickable { onToggleMaximize() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CropSquare,
                            contentDescription = "Maximize",
                            tint = MintColors.TextPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MintColors.CloseRed)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Window Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MintColors.WindowBg)
            ) {
                content()
            }
        }
    }
}
