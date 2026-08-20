package com.starpet.feature.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starpet.core.database.PetRepository
import com.starpet.core.model.Pet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * 成长页 ViewModel：展示等级/经验/里程碑（只读）。
 */
class GrowthViewModel(
    private val petRepository: PetRepository,
) : ViewModel() {

    val pet: StateFlow<Pet?> = petRepository.pet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )
}
