package com.starpet.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 用户自定义台词实体（设置页"台词管理"添加）。
 *
 * 语言事件见 [com.starpet.core.model.LanguageEvent]（touch/happy/sleep/level/greet/idle）。
 */
@Entity(tableName = "custom_phrases")
data class CustomPhraseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** 语言事件（file 名，如 "touch"） */
    val event: String,
    /** 台词文本 */
    val phraseText: String,
    /** 基础权重（越大越常出现） */
    val weight: Int = 1,
    /** 解锁所需等级 */
    val minLevel: Int = 1,
    /** 性格标签 JSON（{"proud":2,...}，可选） */
    val tagsJson: String = "{}",
    /** 创建时间 */
    val createdAt: Long = System.currentTimeMillis(),
)
