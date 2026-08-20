package com.starpet.feature.setting

import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starpet.core.model.LanguageEvent
import com.starpet.core.utils.ForegroundDetector
import com.starpet.core.utils.design.StarCard
import com.starpet.core.utils.design.StarPetColors
import com.starpet.core.utils.design.ThemeMode
import com.starpet.service.floatingpet.FloatingPetService
import kotlinx.coroutines.launch

/**
 * 设置页：权限 / 悬浮桌宠 / 主题 / 台词管理 / 备份 / 数据管理 / 关于。
 */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val themeMode by viewModel.themeMode.collectAsState()
    val floatEnabled by viewModel.floatEnabled.collectAsState()
    val floatRunning by viewModel.floatRunning.collectAsState()
    val autoHideSeconds by viewModel.autoHideSeconds.collectAsState()
    val bubbleEnabled by viewModel.bubbleEnabled.collectAsState()
    val desktopShowEnabled by viewModel.desktopShowEnabled.collectAsState()

    // 桌面显示需要"使用情况访问"权限（授权返回后自动刷新）
    var usageGranted by remember { mutableStateOf(ForegroundDetector.hasUsageAccess(context)) }
    val usageAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        usageGranted = ForegroundDetector.hasUsageAccess(context)
    }

    val overlayGranted = remember { Settings.canDrawOverlays(context) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    // 台词管理状态
    val customPhrases by viewModel.customPhrases.collectAsState(initial = emptyList())
    var phraseEvent by remember { mutableStateOf(LanguageEvent.TOUCH) }
    var phraseInput by remember { mutableStateOf("") }

    // 消息 Toast
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // SAF 备份导出/导入
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? -> uri?.let { viewModel.exportTo(it) } }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> uri?.let { viewModel.importFrom(it) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))

        // ---------- 悬浮桌宠 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "🪟 悬浮桌宠",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // 权限状态
                val granted = Settings.canDrawOverlays(context)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (granted) StarPetColors.DeepGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (granted) "✅ 悬浮窗权限已授予" else "⚠️ 需要悬浮窗权限才能显示桌宠",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (granted) StarPetColors.DeepGreen else MaterialTheme.colorScheme.error,
                        )
                        if (!granted) {
                            TextButton(onClick = {
                                val intent = Settings.ACTION_MANAGE_OVERLAY_PERMISSION
                                    .let { android.content.Intent(it, Uri.parse("package:${context.packageName}")) }
                                runCatching { context.startActivity(intent) }
                            }) {
                                Text("去授权")
                            }
                        }
                    }
                }

                // 总开关
                SettingSwitchRow(
                    title = "启用悬浮桌宠",
                    desc = "宠物常驻桌面，可拖动、点击互动",
                    checked = floatEnabled,
                    onCheckedChange = { checked ->
                        viewModel.setFloatEnabled(checked)
                        if (checked) {
                            if (Settings.canDrawOverlays(context)) {
                                FloatingPetService.start(context)
                            }
                        } else {
                            FloatingPetService.stop(context)
                        }
                    },
                )

                // 运行状态 + 手动开关
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (floatRunning) "🟢 桌宠正在桌面陪伴你" else "⚪ 桌宠未运行",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (floatRunning) StarPetColors.DeepGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (Settings.canDrawOverlays(context)) {
                        TextButton(onClick = {
                            if (floatRunning) FloatingPetService.stop(context) else FloatingPetService.start(context)
                        }) {
                            Text(if (floatRunning) "挂起" else "启动")
                        }
                    }
                }

                // 自动隐藏
                Text(
                    text = "自动隐藏：${if (autoHideSeconds == 0) "关闭" else "${autoHideSeconds} 秒无操作后靠边停靠"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = autoHideSeconds.toFloat(),
                    onValueChange = { viewModel.setAutoHideSeconds(it.toInt()) },
                    valueRange = 0f..300f,
                    steps = 11,
                    modifier = Modifier.fillMaxWidth(),
                )

                // 语言气泡
                SettingSwitchRow(
                    title = "语言气泡",
                    desc = "互动时显示性格化台词气泡（3 秒自动消失）",
                    checked = bubbleEnabled,
                    onCheckedChange = viewModel::setBubbleEnabled,
                )

                // 桌面也显示桌宠
                SettingSwitchRow(
                    title = "桌面也显示桌宠",
                    desc = "回到桌面主屏幕时桌宠继续陪伴；打开其他应用时自动隐藏，不影响其他应用",
                    checked = desktopShowEnabled,
                    onCheckedChange = viewModel::setDesktopShowEnabled,
                )
                if (desktopShowEnabled && !usageGranted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "⚠️ 需要在系统设置中授予\"使用情况访问\"权限，才能在桌面显示桌宠",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            TextButton(onClick = {
                                runCatching {
                                    usageAccessLauncher.launch(
                                        android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS),
                                    )
                                }
                            }) {
                                Text("去授权", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 主题 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "🎨 主题",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                ThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.setThemeMode(mode) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(mode.emoji, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                                Text(
                                    text = when (mode) {
                                        ThemeMode.DEEP_SPACE -> "暗黑科技 · 星辉蓝 + 紫罗兰辉光（默认）"
                                        ThemeMode.OLED -> "纯黑省电 · 适合 OLED 屏幕"
                                        ThemeMode.AURORA -> "浅色治愈 · 二次元清新风"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) Text("●", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 台词管理 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "💬 台词管理",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "自定义台词会与内置台词一起出现在互动气泡中（按性格与等级加权），全部保存在本地。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // 事件选择（横向滚动）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    viewModel.events.forEach { event ->
                        val selected = phraseEvent == event
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.clickable { phraseEvent = event },
                        ) {
                            Text(
                                text = event.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }

                // 输入 + 添加
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = phraseInput,
                        onValueChange = { phraseInput = it.take(60) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("输入一句台词…") },
                        singleLine = true,
                    )
                    TextButton(onClick = {
                        viewModel.addPhrase(phraseEvent, phraseInput)
                        phraseInput = ""
                    }) {
                        Text("添加")
                    }
                }

                // 当前事件的自定义台词列表
                val list = customPhrases.filter { it.event == phraseEvent.file }
                if (list.isEmpty()) {
                    Text(
                        text = "还没有为「${phraseEvent.label}」添加过台词",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    list.forEach { phrase ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "💬 ${phrase.phraseText}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                TextButton(onClick = { viewModel.removePhrase(phrase) }) {
                                    Text("删除", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                // 清空全部
                if (customPhrases.isNotEmpty()) {
                    ActionButton(
                        label = "🗑️ 清空全部自定义台词（${customPhrases.size} 条）",
                        modifier = Modifier.fillMaxWidth(),
                        danger = true,
                    ) {
                        viewModel.clearPhrases()
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 备份 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "💾 数据备份",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "全部数据保存在本地，备份为单个 JSON 文件，可随时恢复",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionButton(
                        label = "📤 导出备份",
                        modifier = Modifier.weight(1f),
                    ) {
                        exportLauncher.launch("starpet_backup_${System.currentTimeMillis()}.json")
                    }
                    ActionButton(
                        label = "📥 恢复备份",
                        modifier = Modifier.weight(1f),
                    ) {
                        importLauncher.launch(arrayOf("application/json"))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 数据管理 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "🗑️ 数据管理",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                ActionButton(label = "🐣 重新孵化宠物", modifier = Modifier.fillMaxWidth()) {
                    showResetDialog = true
                }
                Spacer(Modifier.height(4.dp))
                ActionButton(
                    label = "⚠️ 清除全部数据",
                    modifier = Modifier.fillMaxWidth(),
                    danger = true,
                ) {
                    showClearDialog = true
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- 关于 ----------
        StarCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ℹ️ 关于",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "星伴 StarPet v1.0.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "完全离线的二次元桌宠 · 无需网络 · 无账号 · 无云服务\n数据仅保存在本机 · 支持 Android 8.0+",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // 重新孵化确认
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("重新孵化？") },
            text = { Text("当前宠物将消失，重新生成一只新星伴（等级与外观重置）。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetPet()
                    showResetDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("取消") }
            },
        )
    }

    // 清除数据确认
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("清除全部数据？") },
            text = { Text("宠物与全部设置将被重置为初始状态，且无法恢复！建议先导出备份。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllData()
                    showClearDialog = false
                }) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            },
        )
    }
}

/** 带开关的设置行 */
@Composable
private fun SettingSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/** 操作按钮（危险操作红色） */
@Composable
private fun ActionButton(
    label: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
