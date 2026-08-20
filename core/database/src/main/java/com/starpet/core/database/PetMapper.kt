package com.starpet.core.database

import com.google.gson.Gson
import com.starpet.core.model.Pet
import com.starpet.core.model.PetPersonality

/**
 * 领域模型 <-> Room 实体 映射器。
 */
object PetMapper {

    private val gson = Gson()

    /** 领域模型 → 实体 */
    fun toEntity(pet: Pet): PetEntity = PetEntity(
        id = pet.id,
        name = pet.name,
        character = pet.character,
        form = pet.form,
        avatar = pet.avatar,
        hair = pet.hair,
        clothes = pet.clothes,
        accessory = pet.accessory,
        level = pet.level,
        experience = pet.experience,
        love = pet.love,
        mood = pet.mood,
        energy = pet.energy,
        personalityJson = gson.toJson(pet.personality),
        createdTime = pet.createdTime,
        updatedTime = pet.updatedTime,
        interactionCount = pet.interactionCount,
    )

    /** 实体 → 领域模型（性格解析失败时回退默认性格，保证容错） */
    fun toDomain(entity: PetEntity): Pet = Pet(
        id = entity.id,
        name = entity.name,
        character = entity.character,
        form = entity.form,
        avatar = entity.avatar,
        hair = entity.hair,
        clothes = entity.clothes,
        accessory = entity.accessory,
        level = entity.level,
        experience = entity.experience,
        love = entity.love,
        mood = entity.mood,
        energy = entity.energy,
        personality = runCatching {
            gson.fromJson(entity.personalityJson, PetPersonality::class.java)
        }.getOrNull() ?: PetPersonality.default(),
        createdTime = entity.createdTime,
        updatedTime = entity.updatedTime,
        interactionCount = entity.interactionCount,
    )
}
