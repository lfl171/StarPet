package com.starpet.feature.home

import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starpet.core.model.GrowthManager
import com.starpet.core.model.InteractionType
import com.starpet.core.model.Pet
import com.starpet.core.model.UnlockItem
import com.starpet.core.utils.PetCustomizer
import com.starpet.core.utils.design.StarCard
import com.starpet.core.utils.design.StarPetColors
import com.starpet.core.utils.design.StatBar
import com.starpet.core.utils.design.rememberBreathScale
import com.starpet.service.floatingpet.FloatingPetService

/**
 * 首页：宠物展示 + 等级/亲密度 + 快捷互动按钮。
 */
@Composable
fun HomeScreen(viewModel: HomeViewModel, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var levelUpDialog by remember { mutableStateOf<Pair<Int, List<UnlockItem>>?>(null) }

    // 事件订阅：升级弹窗
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.LevelUp -> levelUpDialog = event.newLevel to event.unlocks
            }
        }
    }

    val pet = uiState.pet
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        // 顶部标题
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "星伴 StarPet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "离线桌宠 · 只属于你的小家伙",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FloatingBadge(running = uiState.floatRunning)
        }

        Spacer(Modifier.height(16.dp))

        // 宠物展示卡片
        if (pet != null) {
            PetShowcaseCard(
                pet = pet,
                phrase = uiState.lastPhrase,
                onTap = { type -> viewModel.interact(type) },
            )
        }

        Spacer(Modifier.height(16.dp))

        // 快捷互动
        QuickActions(onAction = viewModel::interact)

        Spacer(Modifier.height(16.dp))

        // 属性概览
        if (pet != null) {
            StarCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "成长概览",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    StatBar(
                        label = "等级",
                        emoji = "⭐",
                        value = pet.level,
                        max = 100,
                        color = StarPetColors.DeepGold,
                    )
                    StatBar(
                        label = "亲密度",
                        emoji = "💞",
                        value = pet.love,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    StatBar(
                        label = "心情",
                        emoji = "😊",
                        value = pet.mood,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    StatBar(
                        label = "精力",
                        emoji = "⚡",
                        value = pet.energy,
                        color = StarPetColors.DeepGreen,
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // 升级弹窗
    levelUpDialog?.let { (newLevel, unlocks) ->
        LevelUpDialog(
            newLevel = newLevel,
            unlocks = unlocks,
            onDismiss = { levelUpDialog = null },
        )
    }
}

/** 悬浮服务状态徽标 */
@Composable
private fun FloatingBadge(running: Boolean) {
    val context = LocalContext.current
    val color = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        onClick = {
            if (running) {
                FloatingPetService.stop(context)
            } else if (Settings.canDrawOverlays(context)) {
                FloatingPetService.start(context)
            }
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (running) Icons.Filled.PlayArrow else Icons.Filled.Block,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (running) "悬浮中" else "唤出桌宠",
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}

/** 宠物展示卡：呼吸动画 + 气泡台词 + 点击互动 */
@Composable
private fun PetShowcaseCard(
    pet: Pet,
    phrase: String,
    onTap: (InteractionType) -> Unit,
) {
    val context = LocalContext.current
    val breathScale = rememberBreathScale()

    // 头像：跟随换装实时合成（皮肤变化时自动重算）
    val avatar = remember(pet.avatar, pet.hair, pet.clothes, pet.accessory) {
        PetCustomizer.resolveAvatar(context, pet)
    }

    StarCard(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 台词气泡
            if (phrase.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    Text(
                        text = phrase,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // 宠物形象（呼吸动画 + 辉光底）
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                StarPetColors.DeepGlow.copy(alpha = 0.85f),
                                Color.Transparent,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = avatar.asImageBitmap(),
                    contentDescription = pet.name,
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer {
                            scaleX = breathScale
                            scaleY = breathScale
                        },
                    contentScale = ContentScale.Fit,
                )
            }

            Spacer(Modifier.height(6.dp))

            // 名字 + 等级
            Text(
                text = "${pet.name}  ·  Lv.${pet.level}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${pet.personality.dominant().emoji} ${pet.personality.dominant().label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))

            // 经验条
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("经验", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${pet.experience} / ${GrowthManager.xpNeeded(pet.level)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { GrowthManager.expProgress(pet) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                )
            }
        }
    }
}

/** 快捷互动按钮 */
@Composable
private fun QuickActions(onAction: (InteractionType) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ActionChip(
            emoji = "😊",
            label = "摸头",
            modifier = Modifier.weight(1f),
        ) { onAction(InteractionType.TAP_HEAD) }
        ActionChip(
            emoji = "🤭",
            label = "摸身体",
            modifier = Modifier.weight(1f),
        ) { onAction(InteractionType.TAP_BODY) }
        ActionChip(
            emoji = "✨",
            label = "长按",
            modifier = Modifier.weight(1f),
        ) { onAction(InteractionType.LONG_PRESS) }
    }
}

@Composable
private fun ActionChip(
    emoji: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        ),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** 升级弹窗 */
@Composable
private fun LevelUpDialog(
    newLevel: Int,
    unlocks: List<UnlockItem>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text("🎉 升级到 Lv.$newLevel！", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("星伴解锁了新内容：")
                unlocks.forEach { item ->
                    Text(
                        text = "  ·  ${item.title} — ${item.desc}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("太棒了！")
            }
        },
    )
}
