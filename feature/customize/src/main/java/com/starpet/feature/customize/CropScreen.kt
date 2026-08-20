package com.starpet.feature.customize

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.starpet.core.utils.BitmapUtils
import kotlin.math.max
import kotlin.math.min

/**
 * 裁剪对话框：拖拽方形取景框 → 裁剪 → 缩放为 256×256 头像。
 *
 * 流程：图片选择 → 裁剪 → 缩放 → 生成宠物头像（全程本地 Bitmap，无在线 AI）。
 */
@Composable
fun CropDialog(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current

    // 取景框（图片像素坐标）：中心初始在图片中心
    val cropSize = min(bitmap.width, bitmap.height) * 0.72f
    var cropCenter by remember {
        mutableStateOf(Offset(bitmap.width / 2f, bitmap.height / 2f))
    }

    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "裁剪头像",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "拖动取景框选择区域，将裁剪为方形头像",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                // 画布区：宽度占满，高度按图片比例
                val canvasWidthPx = with(density) { 320.dp.toPx() }
                val displayW = canvasWidthPx
                val displayH = canvasWidthPx * bitmap.height / bitmap.width.toFloat()
                val scale = bitmap.width / displayW
                // 取景框边框色（Canvas 内不可调用 @Composable，提前取值）
                val borderColor = MaterialTheme.colorScheme.primary

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { displayH.toDp() })
                        .pointerInput(bitmap) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                // 拖动量换算为图片坐标
                                val newX = (cropCenter.x + dragAmount.x * scale)
                                val newY = (cropCenter.y + dragAmount.y * scale)
                                val half = cropSize / 2
                                cropCenter = Offset(
                                    newX.coerceIn(half, bitmap.width - half),
                                    newY.coerceIn(half, bitmap.height - half),
                                )
                            }
                        },
                ) {
                    // 1. 绘制图片（等比缩放到画布）
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(displayW.toInt(), displayH.toInt()),
                    )

                    // 2. 取景框（显示坐标）
                    val halfD = cropSize * scale / 2
                    val cxD = cropCenter.x * scale
                    val cyD = cropCenter.y * scale
                    val cropRect = Rect(cxD - halfD, cyD - halfD, cxD + halfD, cyD + halfD)

                    // 3. 四周暗角
                    val scrim = Color(0x99000000)
                    drawRect(scrim) // 全屏遮罩
                    drawRect(
                        color = Color(0x00000000),
                        topLeft = cropRect.topLeft,
                        size = cropRect.size,
                        blendMode = androidx.compose.ui.graphics.BlendMode.Clear,
                    )

                    // 4. 边框 + 九宫格
                    drawRect(
                        color = borderColor,
                        topLeft = cropRect.topLeft,
                        size = cropRect.size,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    val third = cropRect.width / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(cropRect.left + third * i, cropRect.top),
                            end = Offset(cropRect.left + third * i, cropRect.bottom),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(cropRect.left, cropRect.top + third * i),
                            end = Offset(cropRect.right, cropRect.top + third * i),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onCancel) {
                        Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            val src = android.graphics.RectF(
                                cropCenter.x - cropSize / 2,
                                cropCenter.y - cropSize / 2,
                                cropCenter.x + cropSize / 2,
                                cropCenter.y + cropSize / 2,
                            )
                            val cropped = BitmapUtils.crop(
                                bitmap = bitmap,
                                src = src,
                                outW = BitmapUtils.SPRITE_SIZE,
                                outH = BitmapUtils.SPRITE_SIZE,
                            )
                            onConfirm(cropped)
                        },
                    ) {
                        Text("裁剪")
                    }
                }
            }
        }
    }
}
