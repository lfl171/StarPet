package com.starpet.feature.pet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starpet.core.database.PetRepository
import com.starpet.core.model.Pet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 宠物页 ViewModel：宠物属性展示 + 改名。
 */
class PetViewModel(
    private val petRepository: PetRepository,
) : ViewModel() {

    /** 宠物状态流 */
    val pet: StateFlow<Pet?> = petRepository.pet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    /** 改名（长度限制 12 字） */
    fun rename(name: String) {
        viewModelScope.launch {
            val current = pet.value ?: return@launch
            val trimmed = name.trim().take(12)
            if (trimmed.isBlank() || trimmed == current.name) return@launch
            petRepository.save(current.copy(name = trimmed))
        }
    }
}
