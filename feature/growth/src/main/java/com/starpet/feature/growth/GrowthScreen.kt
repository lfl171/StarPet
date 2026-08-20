package com.starpet.feature.growth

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starpet.core.model.GrowthManager
import com.starpet.core.model.UnlockCatalog
import com.starpet.core.model.UnlockItem
import com.starpet.core.utils.design.StarCard
import com.starpet.core.utils.design.StarPetColors

/**
 * 成长页：等级经验、养成规则、解锁里程碑时间线。
 */
@Composable
fun GrowthScreen(viewModel: GrowthViewModel, modifier: Modifier = Modifier) {
    val pet by viewModel.pet.collectAsState()
    val current = pet

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "成长之路",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "陪伴、互动与坚持，都会成为星伴成长的力量",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        // ---------- 等级大卡 ----------
        if (current != null) {
            StarCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(StarPetColors.DeepGlow, StarPetColors.DeepGlow.copy(alpha = 0.2f)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${current.level}",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "LEVEL",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = current.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { GrowthManager.expProgress(current) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (current.level >= GrowthManager.MAX_LEVEL) {
                                "🎉 已达满级 · 传说级星伴"
                            } else {
                                "经验 ${current.experience} / ${GrowthManager.xpNeeded(current.level)} · 距下一级还需 ${GrowthManager.xpNeeded(current.level) - current.experience}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---------- 养成规则 ----------
            StarCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "📜 养成规则",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    RuleRow("打开应用", "+5 经验")
                    RuleRow("点击互动", "+1 经验 / 次")
                    RuleRow("陪伴（悬浮/前台）", "+2 经验 +1 亲密度 / 分钟")
                    RuleRow("升级条件", "每 100 经验升 1 级（上限 100 级）")
                    RuleRow("离线衰减", "离线超 1 小时后，心情 -1、精力 -2 / 小时")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 里程碑时间线 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "🏆 解锁里程碑",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                val level = current?.level ?: 1
                UnlockCatalog.items.forEach { item ->
                    MilestoneRow(item = item, unlocked = level >= item.level)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

/** 规则行 */
@Composable
private fun RuleRow(label: String, value: String) {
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

/** 里程碑行 */
@Composable
private fun MilestoneRow(item: UnlockItem, unlocked: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (unlocked) scheme.primary.copy(alpha = 0.10f) else scheme.surface.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 等级徽章
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (unlocked) StarPetColors.DeepGold.copy(alpha = 0.9f)
                        else scheme.outline.copy(alpha = 0.35f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${item.level}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (unlocked) Color_OnGold else scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${if (unlocked) "✅" else "🔒"} ${item.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unlocked) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(
                text = item.type.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}

private val Color_OnGold = androidx.compose.ui.graphics.Color(0xFF332A00)
