package com.starpet.feature.customize

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starpet.core.model.Pet
import com.starpet.core.utils.BitmapUtils
import com.starpet.core.utils.CharacterCatalog
import com.starpet.core.utils.CosmeticCatalog
import com.starpet.core.utils.CosmeticItem
import com.starpet.core.utils.LayerType
import com.starpet.core.utils.PetCustomizer
import com.starpet.core.utils.design.StarCard
import com.starpet.core.utils.design.StarPetColors

/**
 * 外观页：换装（图层合成预览）+ 自定义头像导入。
 */
@Composable
fun CustomizeScreen(viewModel: CustomizeViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var activeLayer by remember { mutableStateOf(LayerType.HAIR) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // SAF 图片选择（自定义头像）
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { pickedBitmap = decodeUriSafely(context.contentResolver, it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "外观工坊",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "换装即时预览 · 升级解锁更多外观",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        // ---------- 预览 ----------
        val pet = state.pet
        val previewBitmap = remember(state.character, state.hair, state.clothes, state.accessory) {
            val temp = (pet ?: Pet()).copy(
                character = state.character,
                hair = state.hair,
                clothes = state.clothes,
                accessory = state.accessory,
            )
            PetCustomizer.composite(context, temp)
        }

        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(StarPetColors.DeepGlow.copy(alpha = 0.85f), Color.Transparent),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "换装预览",
                        modifier = Modifier.size(150.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { viewModel.saveSkin() },
                        enabled = state.dirty,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Text(if (state.dirty) "💾 保存外观" else "已保存 ✓")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                        onClick = { picker.launch("image/*") },
                    ) {
                        Text(
                            text = "🖼️ 自定义头像",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "提示：自定义头像支持从相册选择图片，自动裁剪为方形",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 角色选择 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "🧒 选择角色",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CharacterCatalog.characters.forEach { spec ->
                        val selected = state.character == spec.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { viewModel.selectCharacter(spec.id) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(spec.emoji, fontSize = 22.sp)
                            Text(
                                text = spec.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 形态选择 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "🏃 形态（影响桌面动画）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CharacterCatalog.forms(state.character).forEach { form ->
                        val selected = state.form == form.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { viewModel.selectForm(form.id) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(form.emoji, fontSize = 20.sp)
                            Text(
                                text = form.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 图层切换 ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LayerTab("🎀 头饰", activeLayer == LayerType.HAIR, Modifier.weight(1f)) { activeLayer = LayerType.HAIR }
            LayerTab("👕 服装", activeLayer == LayerType.CLOTHES, Modifier.weight(1f)) { activeLayer = LayerType.CLOTHES }
            LayerTab("✨ 配饰", activeLayer == LayerType.ACCESSORY, Modifier.weight(1f)) { activeLayer = LayerType.ACCESSORY }
        }

        Spacer(Modifier.height(12.dp))

        // ---------- 物品网格 ----------
        val items = CosmeticCatalog.ofLayer(activeLayer)
        val level = pet?.level ?: 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.height(((items.size / 3 + 1) * 150).dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.id }) { item ->
                CosmeticItemCell(
                    item = item,
                    selected = when (activeLayer) {
                        LayerType.HAIR -> state.hair == item.id
                        LayerType.CLOTHES -> state.clothes == item.id
                        LayerType.ACCESSORY -> state.accessory == item.id
                        else -> false
                    },
                    unlocked = CosmeticCatalog.isUnlocked(item, level),
                    onClick = {
                        if (CosmeticCatalog.isUnlocked(item, level)) {
                            viewModel.select(activeLayer, item.id)
                        }
                    },
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // 裁剪对话框
    pickedBitmap?.let { bmp ->
        CropDialog(
            bitmap = bmp,
            onCancel = { pickedBitmap = null },
            onConfirm = { cropped ->
                viewModel.applyCustomAvatar(cropped)
                pickedBitmap = null
            },
        )
    }
}

/** 图层切换标签 */
@Composable
private fun LayerTab(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
        modifier = modifier,
        onClick = onClick,
    ) {
        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

/** 单件外观（合成缩略图 + 锁定态） */
@Composable
private fun CosmeticItemCell(
    item: CosmeticItem,
    selected: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val thumb = remember(item.id) {
        // 缩略图 = 默认角色 + 该图层物品
        when (item.layer) {
            LayerType.HAIR -> PetCustomizer.composite(context, Pet().copy(hair = item.id))
            LayerType.CLOTHES -> PetCustomizer.composite(context, Pet().copy(clothes = item.id))
            else -> PetCustomizer.composite(context, Pet().copy(accessory = item.id))
        }
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surface,
            )
            .border(
                1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                RoundedCornerShape(16.dp),
            )
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                bitmap = thumb.asImageBitmap(),
                contentDescription = item.label,
                modifier = Modifier.size(72.dp),
                contentScale = ContentScale.Fit,
            )
            if (!unlocked) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🔒", fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
        Text(
            text = if (unlocked) item.emoji else "Lv.${item.unlockLevel} 解锁",
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
        )
    }
}

/** 安全解码 Uri 图片（采样压缩，防 OOM） */
private fun decodeUriSafely(resolver: android.content.ContentResolver, uri: Uri): Bitmap? {
    return runCatching {
        // 先读尺寸
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 2048 || bounds.outHeight / (sample * 2) >= 2048) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}
