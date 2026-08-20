package com.starpet.feature.customize

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starpet.core.database.PetRepository
import com.starpet.core.model.Pet
import com.starpet.core.utils.BitmapUtils
import com.starpet.core.utils.CharacterCatalog
import com.starpet.core.utils.CosmeticCatalog
import com.starpet.core.utils.LayerType
import com.starpet.core.utils.PetCustomizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 换装页状态。
 *
 * @param pet       当前宠物（数据库）
 * @param character 预览角色选择
 * @param form      预览形态选择（form1/form2/form3）
 * @param hair      预览头饰选择
 * @param clothes   预览服装选择
 * @param accessory 预览配饰选择
 * @param dirty     是否有未保存的修改
 */
data class CustomizeUiState(
    val pet: Pet? = null,
    val character: String = Pet.DEFAULT_CHARACTER,
    val form: String = Pet.DEFAULT_FORM,
    val hair: String = Pet.DEFAULT_HAIR,
    val clothes: String = Pet.DEFAULT_CLOTHES,
    val accessory: String = Pet.DEFAULT_ACCESSORY,
    val dirty: Boolean = false,
)

/**
 * 换装页 ViewModel：角色选择 + 图层选择（预览未保存）→ 保存 → 重新生成头像。
 */
class CustomizeViewModel(
    private val petRepository: PetRepository,
    private val context: Context,
) : ViewModel() {

    private val pet: StateFlow<Pet?> = petRepository.pet.stateIn(
        viewModelScope, SharingStarted.Eagerly, null,
    )

    /** 预览选择（null = 跟随宠物当前外观） */
    private val _selection = MutableStateFlow<Selection?>(null)

    private data class Selection(
        val character: String,
        val form: String,
        val hair: String,
        val clothes: String,
        val accessory: String,
    )

    val uiState: StateFlow<CustomizeUiState> =
        combine(pet, _selection) { current, selection ->
            val sel = selection ?: current?.let {
                Selection(it.character, it.form, it.hair, it.clothes, it.accessory)
            }
            if (sel == null) {
                CustomizeUiState(pet = current)
            } else {
                CustomizeUiState(
                    pet = current,
                    character = sel.character,
                    form = sel.form,
                    hair = sel.hair,
                    clothes = sel.clothes,
                    accessory = sel.accessory,
                    dirty = current != null && (
                        sel.character != current.character ||
                            sel.form != current.form ||
                            sel.hair != current.hair ||
                            sel.clothes != current.clothes ||
                            sel.accessory != current.accessory
                        ),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, CustomizeUiState())

    /** 换装目录 */
    val catalog = CosmeticCatalog

    /** 角色目录 */
    val characters = CharacterCatalog

    /** 选择角色（仅预览） */
    fun selectCharacter(id: String) {
        _selection.update { old ->
            val base = old ?: pet.value?.let { Selection(it.character, it.form, it.hair, it.clothes, it.accessory) }
                ?: return@update old
            base.copy(character = id)
        }
    }

    /** 选择形态（仅预览；切换角色时若形态不适用会自动回退 form1） */
    fun selectForm(id: String) {
        _selection.update { old ->
            val base = old ?: pet.value?.let { Selection(it.character, it.form, it.hair, it.clothes, it.accessory) }
                ?: return@update old
            base.copy(form = id)
        }
    }

    /** 选择某图层物品（仅预览） */
    fun select(layer: LayerType, itemId: String) {
        _selection.update { old ->
            val base = old ?: pet.value?.let { Selection(it.character, it.form, it.hair, it.clothes, it.accessory) }
                ?: return@update old
            when (layer) {
                LayerType.BASE -> base
                LayerType.HAIR -> base.copy(hair = itemId)
                LayerType.CLOTHES -> base.copy(clothes = itemId)
                LayerType.ACCESSORY -> base.copy(accessory = itemId)
            }
        }
    }

    /** 保存外观：写库 + 重新生成头像（首页/悬浮同步新形象） */
    fun saveSkin() {
        viewModelScope.launch {
            val current = pet.value ?: return@launch
            val sel = _selection.value ?: return@launch
            val updated = current.copy(
                character = sel.character,
                form = sel.form,
                hair = sel.hair,
                clothes = sel.clothes,
                accessory = sel.accessory,
            )
            val avatarPath = PetCustomizer.buildAndSaveAvatar(context, updated)
            petRepository.save(updated.copy(avatar = avatarPath))
        }
    }

    /** 使用自定义图片作为头像（裁剪 + 缩放后保存）
     *  保存到 custom_avatars 目录：悬浮桌宠据此识别"自定义头像模式"，
     *  同时保留原角色数据（character/form/换装），可随时切回。 */
    fun applyCustomAvatar(bitmap: Bitmap) {
        viewModelScope.launch {
            val current = pet.value ?: return@launch
            val cropped = BitmapUtils.centerCropSquare(bitmap, BitmapUtils.SPRITE_SIZE)
            val path = BitmapUtils.savePng(context, cropped, dir = "custom_avatars")
            if (!cropped.isRecycled) cropped.recycle()
            petRepository.save(current.copy(avatar = path))
        }
    }
}
