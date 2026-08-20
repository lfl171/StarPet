package com.starpet.core.database

import com.starpet.core.model.Pet
import com.starpet.core.model.PersonalityType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 宠物仓库（Repository 模式）：UI/服务层只依赖本接口，不直接触碰 Room。
 */
class PetRepository(private val dao: PetDao) {

    /** 响应式宠物流：数据库变化自动推送 */
    val pet: Flow<Pet?> = dao.observePet().map { entity -> entity?.let(PetMapper::toDomain) }

    /** 一次性获取当前宠物 */
    suspend fun getNow(): Pet? = dao.getPet()?.let(PetMapper::toDomain)

    /** 创建默认宠物（随机性格），返回入库后的完整模型 */
    suspend fun createDefault(): Pet {
        val existing = dao.getPet()
        if (existing != null) return PetMapper.toDomain(existing)
        return create(PersonalityType.BALANCED)
    }

    /** 按指定性格倾向创建宠物 */
    suspend fun create(tendency: PersonalityType): Pet {
        val pet = Pet(personality = com.starpet.core.model.PetPersonality.of(tendency))
        val id = dao.insert(PetMapper.toEntity(pet))
        return pet.copy(id = id)
    }

    /** 保存宠物（整体更新） */
    suspend fun save(pet: Pet) {
        dao.update(PetMapper.toEntity(pet))
    }

    /** 重新孵化：清空并创建新宠物 */
    suspend fun reset(): Pet {
        dao.deleteAll()
        return createDefault()
    }
}
