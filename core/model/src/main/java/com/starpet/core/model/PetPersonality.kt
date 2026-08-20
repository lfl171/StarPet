package com.starpet.core.model

import kotlin.random.Random

/**
 * 宠物性格模型：四维人格（0-100）。
 *
 * - gentle 温柔：偏爱撒娇、安慰类台词与互动
 * - active 活泼：偏爱欢快、跳跃类台词
 * - proud  傲娇：嘴硬心软，互动会口是心非
 * - cool   高冷：话少，语气平淡
 *
 * 四维数值既用于文案加权（见 LanguagePicker），也用于性格类型判定与展示。
 */
data class PetPersonality(
    val gentle: Int = 50,
    val active: Int = 50,
    val proud: Int = 50,
    val cool: Int = 50,
) {

    init {
        // 构造时归一化，保证任意输入都在合法区间
        require(gentle in 0..100 && active in 0..100 && proud in 0..100 && cool in 0..100) {
            "性格维度必须在 0-100 之间: gentle=$gentle active=$active proud=$proud cool=$cool"
        }
    }

    /** 四维数组（顺序：温柔/活泼/傲娇/高冷），供雷达图等绘制使用 */
    val values: IntArray get() = intArrayOf(gentle, active, proud, cool)

    /** 各维度的名称（顺序与 [values] 一致） */
    val dimNames: List<String> get() = listOf("温柔", "活泼", "傲娇", "高冷")

    /**
     * 判定主导性格类型：最高维度若明显领先（>= 55）则为对应类型，
     * 否则视为均衡型。
     */
    fun dominant(): PersonalityType {
        val max = maxOf(gentle, active, proud, cool)
        if (max < 55) return PersonalityType.BALANCED
        return when (max) {
            gentle -> PersonalityType.GENTLE
            active -> PersonalityType.ACTIVE
            proud -> PersonalityType.PROUD
            else -> PersonalityType.COOL
        }
    }

    /** 某一维度按名称取值（语言库标签用），未知维度返回 0 */
    fun dim(name: String): Int = when (name) {
        "gentle" -> gentle
        "active" -> active
        "proud" -> proud
        "cool" -> cool
        else -> 0
    }

    companion object {

        /** 默认性格：偏温柔的均衡型 */
        fun default(): PetPersonality = PetPersonality(gentle = 65, active = 45, proud = 40, cool = 30)

        /**
         * 随机性格：围绕 50 生成，同时保证四维和保持 200 左右，
         * 使"总和"不会无限膨胀。
         */
        fun random(random: Random = Random.Default): PetPersonality {
            var a = random.nextInt(20, 91)
            var b = random.nextInt(20, 91)
            var c = random.nextInt(20, 91)
            var d = (a + b + c).coerceIn(20, 260) / 3 // 取均值使整体均衡
            d = d.coerceIn(20, 90)
            // 随机挑选一个维度提权，模拟"偏向某种性格"
            val boostIdx = random.nextInt(4)
            val boost = random.nextInt(10, 31)
            val arr = intArrayOf(a, b, c, d)
            arr[boostIdx] = (arr[boostIdx] + boost).coerceIn(0, 100)
            return PetPersonality(
                gentle = arr[0],
                active = arr[1],
                proud = arr[2],
                cool = arr[3],
            )
        }

        /** 按类型构造典型性格（换装/设置中可选） */
        fun of(type: PersonalityType): PetPersonality = when (type) {
            PersonalityType.GENTLE -> PetPersonality(gentle = 90, active = 30, proud = 20, cool = 10)
            PersonalityType.ACTIVE -> PetPersonality(gentle = 30, active = 90, proud = 20, cool = 10)
            PersonalityType.PROUD -> PetPersonality(gentle = 20, active = 30, proud = 90, cool = 30)
            PersonalityType.COOL -> PetPersonality(gentle = 10, active = 20, proud = 30, cool = 90)
            PersonalityType.BALANCED -> PetPersonality(gentle = 50, active = 50, proud = 50, cool = 50)
        }
    }
}

/**
 * 性格类型枚举（用于展示与快速设定）。
 */
enum class PersonalityType(val label: String, val emoji: String) {
    GENTLE("温柔型", "💙"),
    ACTIVE("活泼型", "💛"),
    PROUD("傲娇型", "💜"),
    COOL("高冷型", "🩶"),
    BALANCED("均衡型", "✨"),
}
