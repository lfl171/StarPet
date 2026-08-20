package com.starpet.core.model

/**
 * 宠物领域模型（纯 Kotlin，与 Room 实体解耦，便于单测与复用）。
 *
 * 全部养成属性均落在此模型上，由 [GrowthManager] / [PetInteractionManager] 等纯逻辑管理器变更，
 * 再由数据层 Repository 持久化，保证"领域逻辑不依赖 Android"。
 *
 * @param id           数据库主键（0 表示尚未入库）
 * @param name         宠物名字
 * @param avatar       头像来源："asset:xxx" 内置素材 / "file:/path" 自定义图片 / 空串表示默认头像
 * @param hair         发型 id（见换装目录）
 * @param clothes      服装 id
 * @param accessory    配饰 id
 * @param level        等级 1-100
 * @param experience   当前经验（每 100 经验升一级）
 * @param love         亲密度 0-100
 * @param mood         心情 0-100
 * @param energy       精力 0-100
 * @param personality  性格模型（gentle/active/proud/cool 四维 0-100）
 * @param createdTime  出生时间戳
 * @param updatedTime  最近一次属性变更时间戳（用于离线衰减计算）
 * @param interactionCount 累计互动次数（成长统计用）
 */
data class Pet(
    val id: Long = 0L,
    val name: String = DEFAULT_NAME,
    /** 角色 id：boy/girl/chick/puppy/kitty（像素风形象，见 CharacterCatalog） */
    val character: String = DEFAULT_CHARACTER,
    /** 形态 id：form1 默认 / form2 活动一 / form3 活动二（决定悬浮桌宠的待机动画） */
    val form: String = DEFAULT_FORM,
    val avatar: String = "",
    val hair: String = DEFAULT_HAIR,
    val clothes: String = DEFAULT_CLOTHES,
    val accessory: String = DEFAULT_ACCESSORY,
    val level: Int = 1,
    val experience: Int = 0,
    val love: Int = DEFAULT_LOVE,
    val mood: Int = DEFAULT_MOOD,
    val energy: Int = DEFAULT_ENERGY,
    val personality: PetPersonality = PetPersonality.default(),
    val createdTime: Long = System.currentTimeMillis(),
    val updatedTime: Long = System.currentTimeMillis(),
    val interactionCount: Int = 0,
) {

    companion object {
        /** 默认宠物名 */
        const val DEFAULT_NAME = "星伴"

        /** 默认角色（小男孩） */
        const val DEFAULT_CHARACTER = "boy"

        /** 默认形态（站立待机） */
        const val DEFAULT_FORM = "form1"

        /** 默认换装 id */
        const val DEFAULT_HAIR = "hair1"
        const val DEFAULT_CLOTHES = "clothes1"
        const val DEFAULT_ACCESSORY = "accessory1"

        /** 属性上限 */
        const val MAX_STAT = 100

        /** 初始属性 */
        const val DEFAULT_LOVE = 20
        const val DEFAULT_MOOD = 70
        const val DEFAULT_ENERGY = 85

        /** 将数值夹紧到 0-100 */
        fun clampStat(value: Int): Int = value.coerceIn(0, MAX_STAT)
    }
}
