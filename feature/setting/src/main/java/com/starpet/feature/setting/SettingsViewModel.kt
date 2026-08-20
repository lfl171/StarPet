package com.starpet.feature.setting

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starpet.core.database.BackupManager
import com.starpet.core.database.CustomPhraseEntity
import com.starpet.core.database.CustomPhraseRepository
import com.starpet.core.database.PetRepository
import com.starpet.core.database.SettingsRepository
import com.starpet.core.model.LanguageEvent
import com.starpet.core.utils.ServiceBridge
import com.starpet.core.utils.design.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 设置页 ViewModel：主题/悬浮/气泡/自动隐藏 + 台词管理 + 备份恢复 + 数据重置。
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val petRepository: PetRepository,
    private val backupManager: BackupManager,
    private val customPhraseRepository: CustomPhraseRepository,
) : ViewModel() {

    /** 一次性消息（Toast 展示） */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DEEP_SPACE)
    val floatEnabled: StateFlow<Boolean> = settingsRepository.floatEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val autoHideSeconds: StateFlow<Int> = settingsRepository.autoHideSeconds.stateIn(viewModelScope, SharingStarted.Eagerly, 60)
    val bubbleEnabled: StateFlow<Boolean> = settingsRepository.bubbleEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val desktopShowEnabled: StateFlow<Boolean> = settingsRepository.desktopShowEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 用户自定义台词（实时观察） */
    val customPhrases = customPhraseRepository.phrases

    /** 全部语言事件（台词管理选事件用） */
    val events: List<LanguageEvent> = LanguageEvent.entries

    /** 悬浮服务运行状态（桥接自服务层） */
    val floatRunning = ServiceBridge.isFloatRunning

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setFloatEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFloatEnabled(enabled) }
    }

    fun setAutoHideSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setAutoHideSeconds(seconds) }
    }

    fun setBubbleEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBubbleEnabled(enabled) }
    }

    /** 桌面主屏幕是否显示桌宠 */
    fun setDesktopShowEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDesktopShowEnabled(enabled)
            _messages.emit(if (enabled) "🖥️ 已开启：回到桌面时桌宠继续陪伴" else "🖥️ 已关闭：桌宠仅在应用内显示")
        }
    }

    // ---------- 台词管理 ----------

    /** 添加自定义台词（空文本忽略） */
    fun addPhrase(event: LanguageEvent, text: String, weight: Int = 1, minLevel: Int = 1) {
        viewModelScope.launch {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) {
                _messages.emit("⚠️ 台词内容不能为空")
                return@launch
            }
            customPhraseRepository.add(event, trimmed, weight, minLevel)
            _messages.emit("✅ 已添加台词")
        }
    }

    /** 删除自定义台词 */
    fun removePhrase(entity: CustomPhraseEntity) {
        viewModelScope.launch {
            customPhraseRepository.remove(entity)
            _messages.emit("🗑️ 已删除")
        }
    }

    /** 清空全部自定义台词 */
    fun clearPhrases() {
        viewModelScope.launch {
            customPhraseRepository.clearAll()
            _messages.emit("🗑️ 已清空全部自定义台词")
        }
    }

    // ---------- 备份 / 数据 ----------

    /** 导出备份到 Uri */
    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportTo(uri)
                .onSuccess { _messages.emit("✅ 备份成功") }
                .onFailure { _messages.emit("❌ 备份失败：${it.message}") }
        }
    }

    /** 从 Uri 恢复备份 */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFrom(uri)
                .onSuccess { _messages.emit("✅ 恢复成功") }
                .onFailure { _messages.emit("❌ 恢复失败：${it.message}") }
        }
    }

    /** 重新孵化：清空并创建新宠物 */
    fun resetPet() {
        viewModelScope.launch {
            petRepository.reset()
            _messages.emit("✨ 已重新孵化新宠物")
        }
    }

    /** 清除全部数据（宠物 + 台词 + 设置恢复默认） */
    fun clearAllData() {
        viewModelScope.launch {
            petRepository.reset()
            customPhraseRepository.clearAll()
            settingsRepository.setThemeMode(ThemeMode.DEEP_SPACE)
            settingsRepository.setFloatEnabled(true)
            settingsRepository.setAutoHideSeconds(60)
            settingsRepository.setBubbleEnabled(true)
            settingsRepository.setDesktopShowEnabled(true)
            _messages.emit("🗑️ 已清除全部数据并恢复默认")
        }
    }
}
