package com.starpet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starpet.core.database.PetRepository
import com.starpet.core.database.SettingsRepository
import com.starpet.core.model.ExpSource
import com.starpet.core.model.GrowthManager
import com.starpet.core.model.InteractionType
import com.starpet.core.model.LanguageEvent
import com.starpet.core.model.Pet
import com.starpet.core.model.PetInteractionManager
import com.starpet.core.model.UnlockCatalog
import com.starpet.core.model.UnlockItem
import com.starpet.core.utils.LanguageManager
import com.starpet.core.utils.ServiceBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 首页状态。
 */
data class HomeUiState(
    /** 当前宠物 */
    val pet: Pet? = null,
    /** 悬浮桌宠是否在运行 */
    val floatRunning: Boolean = false,
    /** 最后一条宠物台词（气泡卡片展示） */
    val lastPhrase: String = "",
)

/**
 * 首页一次性事件（升级弹窗等）。
 */
sealed interface HomeEvent {
    /** 升级：弹出解锁内容 */
    data class LevelUp(val newLevel: Int, val unlocks: List<UnlockItem>) : HomeEvent
}

/**
 * 首页 ViewModel（MVVM）。
 *
 * 职责：
 * - 首次进入自动创建宠物（若不存在）
 * - 打开应用 +5 经验 / 离线衰减结算
 * - 陪伴结算：悬浮服务未运行时由本页每分钟 +2 经验 +1 亲密度（避免重复计费）
 * - 互动：摸头/摸身体/长按 → 养成结算 + 性格台词
 * - 悬浮服务开关状态
 */
class HomeViewModel(
    private val petRepository: PetRepository,
    private val settingsRepository: SettingsRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    /** 打开应用奖励每个进程只结算一次 */
    private var appOpenedHandled = false

    init {
        // 1. 初始化宠物（不存在则创建）并结算"打开应用 +5"
        viewModelScope.launch {
            val pet = petRepository.createDefault()
            _uiState.update { it.copy(pet = pet) }
            onAppOpened(pet)
        }

        // 2. 响应式监听宠物变化
        viewModelScope.launch {
            petRepository.pet.collectLatest { pet ->
                if (pet != null) _uiState.update { it.copy(pet = pet) }
            }
        }

        // 3. 监听悬浮服务运行状态
        viewModelScope.launch {
            ServiceBridge.isFloatRunning.collectLatest { running ->
                _uiState.update { it.copy(floatRunning = running) }
            }
        }

        // 4. 陪伴结算（仅当悬浮服务未运行时，避免双倍计费）
        viewModelScope.launch {
            while (isActive) {
                delay(60_000)
                if (ServiceBridge.isFloatRunning.value) continue
                val pet = _uiState.value.pet ?: continue
                val updated = GrowthManager.companionshipTick(pet, 1)
                petRepository.save(updated)
            }
        }
    }

    /** 打开应用：离线衰减 + 打开奖励经验 + 问候台词 */
    private fun onAppOpened(pet: Pet) {
        if (appOpenedHandled) return
        appOpenedHandled = true
        viewModelScope.launch {
            val decayed = GrowthManager.applyTimeDecay(pet)
            val result = GrowthManager.addExperience(decayed, GrowthManager.EXP_OPEN_APP, ExpSource.OPEN)
            if (result.pet != pet) {
                petRepository.save(result.pet)
                _uiState.update { it.copy(pet = result.pet) }
            }
            if (result.leveledUp) {
                _events.emit(
                    HomeEvent.LevelUp(
                        newLevel = result.newLevel,
                        unlocks = UnlockCatalog.unlocksBetween(pet.level, result.newLevel),
                    ),
                )
            }
            showPhrase(
                languageManager.pick(LanguageEvent.GREETING, result.pet.personality, result.pet.level),
            )
        }
    }

    /** 互动（摸头 / 摸身体 / 长按） */
    fun interact(type: InteractionType) {
        viewModelScope.launch {
            val pet = _uiState.value.pet ?: return@launch
            val outcome = PetInteractionManager.handle(pet, type)
            petRepository.save(outcome.pet)
            _uiState.update { it.copy(pet = outcome.pet) }

            showPhrase(
                languageManager.pick(outcome.event, outcome.pet.personality, outcome.pet.level),
            )

            if (outcome.pet.level > pet.level) {
                _events.emit(
                    HomeEvent.LevelUp(
                        newLevel = outcome.pet.level,
                        unlocks = UnlockCatalog.unlocksBetween(pet.level, outcome.pet.level),
                    ),
                )
            }
        }
    }

    /** 展示台词：更新气泡卡片并在 3 秒后自动消失 */
    private fun showPhrase(text: String) {
        _uiState.update { it.copy(lastPhrase = text) }
        viewModelScope.launch {
            delay(3000)
            _uiState.update { if (it.lastPhrase == text) it.copy(lastPhrase = "") else it }
        }
    }

    /** 宠物改名 */
    fun rename(name: String) {
        viewModelScope.launch {
            val pet = _uiState.value.pet ?: return@launch
            if (name.isBlank() || name == pet.name) return@launch
            val updated = pet.copy(name = name.trim().take(12))
            petRepository.save(updated)
        }
    }
}
