package com.starpet.core.model

import kotlin.random.Random

/**
 * 互动类型：由视图层（悬浮窗/首页）根据点击区域与时长判定后传入。
 *
 * - TAP_HEAD    点击头部 → 开心
 * - TAP_BODY    点击身体 → 害羞
 * - LONG_PRESS  长按 → 特殊动作
 */
enum class InteractionType {
    TAP_HEAD,
    TAP_BODY,
    LONG_PRESS,
}

/**
 * 一次互动结算的结果。
 *
 * @param pet         结算后的宠物
 * @param event       对应语言事件（取台词用）
 * @param animation   应播放的动画
 * @param expGained   本次获得的经验（统计展示用）
 */
data class InteractionOutcome(
    val pet: Pet,
    val event: LanguageEvent,
    val animation: AnimationType,
    val expGained: Int,
)

/**
 * 互动系统核心逻辑（纯 Kotlin，可单测）。
 *
 * 规则：
 * - 点击头部：亲密度 +2、心情 +3、精力 -1、经验 +1 → 播放"开心"动画，取开心台词
 * - 点击身体：亲密度 +1、心情 +2、精力 -1、经验 +1 → 播放"触摸"动画，取害羞台词
 * - 长按：亲密度 +3、心情 +5、精力 -2、经验 +2 → 播放"开心"动画（特殊动作），取开心台词
 * - 任意互动：互动次数 +1
 */
object PetInteractionManager {

    fun handle(pet: Pet, type: InteractionType, random: Random = Random.Default): InteractionOutcome {
        return when (type) {
            InteractionType.TAP_HEAD -> outcome(
                pet = pet
                    .let { GrowthManager.addLove(it, +2) }
                    .let { GrowthManager.addMood(it, +3) }
                    .let { GrowthManager.addEnergy(it, -1) },
                expGain = GrowthManager.EXP_TAP,
                event = LanguageEvent.HAPPY,
                animation = AnimationType.HAPPY,
            )

            InteractionType.TAP_BODY -> outcome(
                pet = pet
                    .let { GrowthManager.addLove(it, +1) }
                    .let { GrowthManager.addMood(it, +2) }
                    .let { GrowthManager.addEnergy(it, -1) },
                expGain = GrowthManager.EXP_TAP,
                event = LanguageEvent.TOUCH,
                animation = AnimationType.TOUCH,
            )

            InteractionType.LONG_PRESS -> outcome(
                pet = pet
                    .let { GrowthManager.addLove(it, +3) }
                    .let { GrowthManager.addMood(it, +5) }
                    .let { GrowthManager.addEnergy(it, -2) },
                expGain = GrowthManager.EXP_TAP * 2,
                event = LanguageEvent.HAPPY,
                animation = AnimationType.HAPPY,
            )
        }
    }

    /** 统一结算：加经验、累计互动次数并组装结果 */
    private fun outcome(
        pet: Pet,
        expGain: Int,
        event: LanguageEvent,
        animation: AnimationType,
    ): InteractionOutcome {
        val afterExp = GrowthManager.addExperience(pet, expGain, ExpSource.TAP).pet
        val finalPet = afterExp.copy(interactionCount = afterExp.interactionCount + 1)
        return InteractionOutcome(
            pet = finalPet,
            event = event,
            animation = animation,
            expGained = expGain,
        )
    }
}
