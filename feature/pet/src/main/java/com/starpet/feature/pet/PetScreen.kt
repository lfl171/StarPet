package com.starpet.feature.pet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starpet.core.model.GrowthManager
import com.starpet.core.model.Pet
import com.starpet.core.model.PetPersonality
import com.starpet.core.model.UnlockCatalog
import com.starpet.core.utils.PetCustomizer
import com.starpet.core.utils.design.StarCard
import com.starpet.core.utils.design.StarPetColors
import com.starpet.core.utils.design.StatBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 宠物页：外观 / 属性 / 性格雷达 / 成长信息。
 */
@Composable
fun PetScreen(viewModel: PetViewModel, modifier: Modifier = Modifier) {
    val pet by viewModel.pet.collectAsState()
    val context = LocalContext.current
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }

    if (pet == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("正在孵化宠物…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val current = pet!!
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "我的星伴",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))

        // ---------- 外观与名字 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val avatar = remember(current.avatar, current.hair, current.clothes, current.accessory) {
                    PetCustomizer.resolveAvatar(context, current)
                }
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(StarPetColors.DeepGlow.copy(alpha = 0.8f), Color.Transparent),
                            ),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = avatar.asImageBitmap(),
                        contentDescription = current.name,
                        modifier = Modifier.size(130.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = current.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = {
                        renameText = current.name
                        showRename = true
                    }) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "改名",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = "${current.personality.dominant().emoji} ${current.personality.dominant().label} · 生日 ${formatDate(current.createdTime)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 性格雷达 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "性格画像",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                PersonalityRadar(
                    personality = current.personality,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 属性 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "当前状态",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatBar("亲密度", "💞", current.love, color = MaterialTheme.colorScheme.secondary)
                StatBar("心情", "😊", current.mood, color = MaterialTheme.colorScheme.primary)
                StatBar("精力", "⚡", current.energy, color = StarPetColors.DeepGreen)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 成长信息 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "成长档案",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                InfoRow("等级", "Lv.${current.level}")
                InfoRow("经验", "${current.experience} / ${GrowthManager.xpNeeded(current.level)}（每 100 经验升级）")
                InfoRow("累计互动", "${current.interactionCount} 次")
                InfoRow("陪伴加成", "悬浮或前台每 1 分钟 +2 经验 / +1 亲密度")

                // 下一个解锁提示
                val nextUnlock = UnlockCatalog.locked(current.level).firstOrNull()
                if (nextUnlock != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    ) {
                        Text(
                            text = "🔒 距离 Lv.${nextUnlock.level} 解锁「${nextUnlock.title}」还差 ${(nextUnlock.level - current.level) * GrowthManager.XP_PER_LEVEL - current.experience} 经验",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // 改名对话框
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("给星伴改名") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(12) },
                    singleLine = true,
                    label = { Text("新名字") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(renameText)
                    showRename = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("取消") }
            },
        )
    }
}

/** 信息行 */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * 性格四维雷达图：温柔(上) / 活泼(右) / 傲娇(下) / 高冷(左)。
 */
@Composable
fun PersonalityRadar(
    personality: PetPersonality,
    modifier: Modifier = Modifier,
) {
    val values = personality.values
    val names = personality.dimNames
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        val cx = size.width / 2
        val cy = size.height / 2 + 8.dp.toPx() * 0.3f
        val radius = min(size.width, size.height) / 2 - 30.dp.toPx()

        fun point(index: Int, scale: Float): Offset {
            val angle = (-PI / 2) + index * (2 * PI / 4)
            return Offset(
                cx + (cos(angle) * radius * scale).toFloat(),
                cy + (sin(angle) * radius * scale).toFloat(),
            )
        }

        // 网格（0.25 / 0.5 / 0.75 / 1.0）
        for (level in 1..4) {
            val scale = level / 4f
            val path = Path()
            for (i in 0 until 4) {
                val p = point(i, scale)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, color = outline.copy(alpha = 0.25f), style = Stroke(width = 1.dp.toPx()))
        }

        // 轴线
        for (i in 0 until 4) {
            val p = point(i, 1f)
            drawLine(
                color = outline.copy(alpha = 0.35f),
                start = Offset(cx, cy),
                end = p,
                strokeWidth = 1.dp.toPx(),
            )
        }

        // 数据多边形
        val dataPath = Path()
        for (i in 0 until 4) {
            val p = point(i, values[i] / 100f)
            if (i == 0) dataPath.moveTo(p.x, p.y) else dataPath.lineTo(p.x, p.y)
        }
        dataPath.close()
        drawPath(dataPath, color = primary.copy(alpha = 0.35f))
        drawPath(dataPath, color = primary, style = Stroke(width = 2.5.dp.toPx()))

        // 顶点圆点
        for (i in 0 until 4) {
            drawCircle(
                color = primary,
                radius = 4.dp.toPx(),
                center = point(i, values[i] / 100f),
            )
        }

        // 标签
        val labelColor = onSurface
        for (i in 0 until 4) {
            val p = point(i, 1.22f)
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 12.sp.toPx()
                    isAntiAlias = true
                    textAlign = when (i) {
                        0 -> android.graphics.Paint.Align.CENTER
                        1 -> android.graphics.Paint.Align.LEFT
                        2 -> android.graphics.Paint.Align.CENTER
                        else -> android.graphics.Paint.Align.RIGHT
                    }
                }
                val text = "${names[i]} ${values[i]}"
                drawText(text, p.x, p.y + 4.dp.toPx(), paint)
            }
        }
    }
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date(timestamp))
