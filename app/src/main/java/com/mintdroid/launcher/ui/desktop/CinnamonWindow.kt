package com.mintdroid.launcher.ui.desktop

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.mintdroid.launcher.model.WindowSnapMode
import com.mintdroid.launcher.ui.theme.MintColors
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CinnamonWindowFrame(
    window: AppWindow,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit,
    onResize: (dwDp: Float, dhDp: Float) -> Unit,
    onMinimize: () -> Unit,
    onSetSnapMode: (WindowSnapMode) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    if (window.isMinimized) return

    BoxWithConstraints(modifier = Modifier.fillMaxSize().zIndex(window.zIndex.toFloat())) {
        val density = LocalDensity.current
        val availWidthPx = with(density) { maxWidth.toPx() }
        val availHeightPx = with(density) { maxHeight.toPx() }
        val isCompactScreen = maxWidth < 460.dp

        val effectiveSnap = if (isCompactScreen && window.snapMode == WindowSnapMode.NONE) {
            WindowSnapMode.MAXIMIZED
        } else {
            window.snapMode
        }

        val targetW = when (effectiveSnap) {
            WindowSnapMode.MAXIMIZED -> maxWidth
            WindowSnapMode.LEFT_HALF, WindowSnapMode.RIGHT_HALF -> maxWidth / 2f
            WindowSnapMode.NONE -> window.widthDp.dp.coerceIn(280.dp, (maxWidth - 8.dp).coerceAtLeast(280.dp))
        }

        val targetH = when (effectiveSnap) {
            WindowSnapMode.MAXIMIZED, WindowSnapMode.LEFT_HALF, WindowSnapMode.RIGHT_HALF -> maxHeight
            WindowSnapMode.NONE -> window.heightDp.dp.coerceIn(240.dp, (maxHeight - 8.dp).coerceAtLeast(240.dp))
        }

        val wPx = with(density) { targetW.toPx() }
        val hPx = with(density) { targetH.toPx() }

        val clampedX = when (effectiveSnap) {
            WindowSnapMode.MAXIMIZED, WindowSnapMode.LEFT_HALF -> 0f
            WindowSnapMode.RIGHT_HALF -> availWidthPx / 2f
            WindowSnapMode.NONE -> window.offsetX.coerceIn(0f, (availWidthPx - wPx).coerceAtLeast(0f))
        }
        val clampedY = when (effectiveSnap) {
            WindowSnapMode.MAXIMIZED, WindowSnapMode.LEFT_HALF, WindowSnapMode.RIGHT_HALF -> 0f
            WindowSnapMode.NONE -> window.offsetY.coerceIn(0f, (availHeightPx - hPx).coerceAtLeast(0f))
        }

        val shape = if (effectiveSnap != WindowSnapMode.NONE) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp)
        val borderColor = if (isFocused) MintColors.BorderFocused else MintColors.Border
        var showSnapMenu by remember { mutableStateOf(false) }

        Box(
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
            Column(modifier = Modifier.fillMaxSize()) {
                // Mint-Y Titlebar (drag to move, double-tap to maximize/restore)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(if (isFocused) MintColors.TitleBarActive else MintColors.TitleBarInactive)
                        .pointerInput(window.id, effectiveSnap) {
                            detectTapGestures(
                                onDoubleTap = {
                                    onFocus()
                                    onSetSnapMode(
                                        if (effectiveSnap == WindowSnapMode.MAXIMIZED) WindowSnapMode.NONE
                                        else WindowSnapMode.MAXIMIZED
                                    )
                                }
                            )
                        }
                        .pointerInput(window.id, effectiveSnap) {
                            if (effectiveSnap == WindowSnapMode.NONE) {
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
                                .background(MintColors.Border)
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

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MintColors.Border)
                                    .combinedClickable(
                                        onClick = {
                                            onSetSnapMode(
                                                if (effectiveSnap == WindowSnapMode.MAXIMIZED) WindowSnapMode.NONE
                                                else WindowSnapMode.MAXIMIZED
                                            )
                                        },
                                        onLongClick = { showSnapMenu = true }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CropSquare,
                                    contentDescription = "Maximize / Snap",
                                    tint = MintColors.TextPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }

                            DropdownMenu(expanded = showSnapMenu, onDismissRequest = { showSnapMenu = false }) {
                                DropdownMenuItem(text = { Text("Maximize") }, onClick = {
                                    showSnapMenu = false; onSetSnapMode(WindowSnapMode.MAXIMIZED)
                                })
                                DropdownMenuItem(text = { Text("Snap Left (50%)") }, onClick = {
                                    showSnapMenu = false; onSetSnapMode(WindowSnapMode.LEFT_HALF)
                                })
                                DropdownMenuItem(text = { Text("Snap Right (50%)") }, onClick = {
                                    showSnapMenu = false; onSetSnapMode(WindowSnapMode.RIGHT_HALF)
                                })
                                DropdownMenuItem(text = { Text("Restore Floating") }, onClick = {
                                    showSnapMenu = false; onSetSnapMode(WindowSnapMode.NONE)
                                })
                            }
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

            // Bottom-right Resize Grip (floating windows on tablet/landscape)
            if (effectiveSnap == WindowSnapMode.NONE && !isCompactScreen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .pointerInput(window.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onFocus()
                                val dwDp = with(density) { dragAmount.x.toDp().value }
                                val dhDp = with(density) { dragAmount.y.toDp().value }
                                onResize(dwDp, dhDp)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Resize",
                        tint = MintColors.TextMuted.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
