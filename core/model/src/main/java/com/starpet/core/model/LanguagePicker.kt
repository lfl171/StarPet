package com.starpet.core.model

import kotlin.random.Random

/**
 * 本地语言系统核心：根据"事件 + 性格权重 + 等级"加权随机返回台词（纯 Kotlin，可单测）。
 *
 * 选中概率 = 基础权重 × (1 + Σ 性格维度值/100 × 该维度标签倍数)。
 * 等级未达标的台词（minLevel > 当前等级）不会进入候选池 —— 即"升级解锁新语言"。
 */
object LanguagePicker {

    /**
     * 从候选池中按性格加权随机选择一条台词。
     *
     * @param pool        该事件的全部台词
     * @param personality 宠物性格
     * @param level       宠物等级（过滤未解锁台词）
     * @param random      随机源（测试可注入固定种子）
     * @return 选中的台词文本；候选池为空时返回空串
     */
    fun pick(
        pool: List<Phrase>,
        personality: PetPersonality,
        level: Int,
        random: Random = Random.Default,
    ): String {
        val eligible = pool.filter { level >= it.minLevel }
        if (eligible.isEmpty()) return ""

        // 全 0 权重时退化为等概率
        val scored = eligible.map { it to score(it, personality) }
        val total = scored.sumOf { it.second }
        if (total <= 0) {
            return eligible[random.nextInt(eligible.size)].text
        }
        var cursor = random.nextLong(total.toLong() + 1)
        for ((phrase, s) in scored) {
            cursor -= s.toLong()
            if (cursor <= 0) return phrase.text
        }
        return scored.last().first.text
    }

    /**
     * 计算单条台词针对某性格的加权得分。
     */
    fun score(phrase: Phrase, personality: PetPersonality): Int {
        var extra = 0.0
        phrase.tags.forEach { (dim, multiplier) ->
            extra += (personality.dim(dim) / 100.0) * multiplier
        }
        val raw = phrase.weight * (1.0 + extra)
        return raw.coerceAtLeast(0.0).toInt().coerceAtLeast(1)
    }
}
