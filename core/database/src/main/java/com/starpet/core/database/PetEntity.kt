package com.starpet.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 宠物数据库实体（Room）。
 *
 * 与领域模型 [com.starpet.core.model.Pet] 通过 [PetMapper] 互转；
 * 性格以 JSON 字符串存储（Gson 序列化），避免引入 TypeConverter 的额外复杂度。
 */
@Entity(tableName = "pets")
data class PetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** 名字 */
    val name: String,
    /** 角色 id（boy/girl/chick/puppy/kitty） */
    val character: String,
    /** 形态 id（form1/form2/form3） */
    val form: String,
    /** 头像来源："asset:xxx" / "file:/path" / 空串=默认 */
    val avatar: String,
    /** 发型 id */
    val hair: String,
    /** 服装 id */
    val clothes: String,
    /** 配饰 id */
    val accessory: String,
    /** 等级 1-100 */
    val level: Int,
    /** 当前经验 */
    val experience: Int,
    /** 亲密度 0-100 */
    val love: Int,
    /** 心情 0-100 */
    val mood: Int,
    /** 精力 0-100 */
    val energy: Int,
    /** 性格 JSON（{"gentle":..,"active":..,"proud":..,"cool":..}） */
    val personalityJson: String,
    /** 创建时间戳 */
    val createdTime: Long,
    /** 最近属性变更时间戳 */
    val updatedTime: Long,
    /** 累计互动次数 */
    val interactionCount: Int,
)
