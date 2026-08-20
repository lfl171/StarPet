package com.starpet.core.model

/**
 * 经验来源（用于成长日志/统计）。
 */
enum class ExpSource(val label: String) {
    /** 打开应用 +5 */
    OPEN("打开应用"),

    /** 点击互动 +1 */
    TAP("点击互动"),

    /** 陪伴 +2/分钟 */
    COMPANY("陪伴"),
}

/**
 * 一次经验结算的结果。
 *
 * @param pet          结算后的宠物（可能升级）
 * @param leveledUp    是否发生升级
 * @param levelsGained 本次提升的等级数（连升）
 * @param newLevel     结算后的等级
 */
data class GrowthResult(
    val pet: Pet,
    val leveledUp: Boolean,
    val levelsGained: Int,
    val newLevel: Int,
)

/**
 * 养成系统核心逻辑（纯 Kotlin，可单测）。
 *
 * 规则（按需求）：
 * - 等级 1-100
 * - 每 100 经验升一级（升级时扣除 100 经验，溢出经验保留）
 * - 打开应用 +5 / 点击 +1 / 陪伴 +2 每分钟
 * - 亲密度 0-100
 * - 离线时心情与精力缓慢衰减
 */
object GrowthManager {

    /** 每级所需经验 */
    const val XP_PER_LEVEL = 100

    /** 等级上限 */
    const val MAX_LEVEL = 100

    /** 打开应用奖励经验 */
    const val EXP_OPEN_APP = 5

    /** 点击互动奖励经验 */
    const val EXP_TAP = 1

    /** 每分钟陪伴奖励经验 */
    const val EXP_COMPANY_PER_MIN = 2

    /** 每分钟陪伴奖励亲密度 */
    const val LOVE_COMPANY_PER_MIN = 1

    /** 离线超过该时长后开始衰减（毫秒） */
    const val DECAY_GRACE_MS = 60 * 60 * 1000L

    /** 每多离线 1 小时：心情 -1 */
    const val MOOD_DECAY_PER_HOUR = 1

    /** 每多离线 1 小时：精力 -2 */
    const val ENERGY_DECAY_PER_HOUR = 2

    /** 当前等级所需经验（固定 100，等级越高曲线可由此处调整） */
    fun xpNeeded(level: Int): Int = XP_PER_LEVEL

    /** 当前经验进度 0f..1f */
    fun expProgress(pet: Pet): Float = (pet.experience.toFloat() / xpNeeded(pet.level)).coerceIn(0f, 1f)

    /**
     * 增加经验：处理升级、经验溢出与等级上限。
     */
    fun addExperience(pet: Pet, amount: Int, source: ExpSource): GrowthResult {
        require(amount >= 0) { "经验增加值不能为负: $amount" }
        var level = pet.level
        var exp = pet.experience + amount
        var gained = 0
        while (exp >= xpNeeded(level) && level < MAX_LEVEL) {
            exp -= xpNeeded(level)
            level += 1
            gained += 1
        }
        if (level >= MAX_LEVEL) exp = 0 // 满级后经验不再累积
        val leveled = pet.copy(
            level = level,
            experience = exp,
            updatedTime = System.currentTimeMillis(),
        )
        return GrowthResult(
            pet = leveled,
            leveledUp = gained > 0,
            levelsGained = gained,
            newLevel = level,
        )
    }

    /** 增加亲密度（0-100 夹紧） */
    fun addLove(pet: Pet, delta: Int): Pet = pet.copy(
        love = Pet.clampStat(pet.love + delta),
        updatedTime = System.currentTimeMillis(),
    )

    /** 增加心情（0-100 夹紧） */
    fun addMood(pet: Pet, delta: Int): Pet = pet.copy(
        mood = Pet.clampStat(pet.mood + delta),
        updatedTime = System.currentTimeMillis(),
    )

    /** 增加精力（0-100 夹紧） */
    fun addEnergy(pet: Pet, delta: Int): Pet = pet.copy(
        energy = Pet.clampStat(pet.energy + delta),
        updatedTime = System.currentTimeMillis(),
    )

    /**
     * 陪伴结算：每分钟 +2 经验、+1 亲密度。
     * @param minutes 陪伴分钟数（悬浮桌宠驻留或应用前台）
     */
    fun companionshipTick(pet: Pet, minutes: Int = 1): Pet {
        require(minutes >= 1) { "陪伴分钟数至少为 1" }
        val withExp = addExperience(pet, EXP_COMPANY_PER_MIN * minutes, ExpSource.COMPANY).pet
        return addLove(withExp, LOVE_COMPANY_PER_MIN * minutes)
    }

    /**
     * 离线衰减：距离上次更新超过宽限期后，
     * 心情每小时 -1、精力每小时 -2（最低 0）。
     * 若不满一小时不衰减。
     */
    fun applyTimeDecay(pet: Pet, now: Long = System.currentTimeMillis()): Pet {
        val elapsed = now - pet.updatedTime
        if (elapsed <= DECAY_GRACE_MS) return pet
        val hours = (elapsed - DECAY_GRACE_MS) / (60 * 60 * 1000L)
        if (hours <= 0) return pet
        return pet.copy(
            mood = Pet.clampStat(pet.mood - (MOOD_DECAY_PER_HOUR * hours).toInt()),
            energy = Pet.clampStat(pet.energy - (ENERGY_DECAY_PER_HOUR * hours).toInt()),
            updatedTime = now,
        )
    }
}
