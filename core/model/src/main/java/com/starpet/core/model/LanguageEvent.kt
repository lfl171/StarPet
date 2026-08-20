package com.starpet.core.model

/**
 * 语言事件：与 assets/language/ 下的 JSON 文件一一对应。
 *
 * @param file  资源文件名（不含扩展名）
 * @param label 事件中文名
 */
enum class LanguageEvent(val file: String, val label: String) {
    /** 被触摸 → touch.json */
    TOUCH("touch", "害羞"),

    /** 开心互动 → happy.json */
    HAPPY("happy", "开心"),

    /** 入睡 → sleep.json */
    SLEEP("sleep", "入睡"),

    /** 升级 → level.json */
    LEVEL_UP("level", "升级"),

    /** 打开应用问候 → greet.json */
    GREETING("greet", "问候"),

    /** 日常闲聊（待机随机） → idle.json */
    IDLE("idle", "日常"),
}

/**
 * 一条语言条目（来自 JSON 语言库）。
 *
 * @param text     台词文本
 * @param weight   基础权重（越大越容易被选中）
 * @param tags     性格标签：维度名 -> 加权倍数（如 {"proud": 2} 表示傲娇性格权重 ×2）
 * @param minLevel 解锁所需等级（升级解锁新语言的机制）
 */
data class Phrase(
    val text: String,
    val weight: Int = 1,
    val tags: Map<String, Int> = emptyMap(),
    val minLevel: Int = 1,
)
