package com.starpet.core.model

/**
 * 解锁类型。
 */
enum class UnlockType(val label: String) {
    ACTION("新动作"),
    LANGUAGE("新语言"),
    DECORATION("新装饰"),
    TITLE("称号"),
}

/**
 * 一项解锁里程碑。
 *
 * @param level 解锁所需等级
 * @param title 解锁内容名称
 * @param desc  说明
 * @param type  解锁类型
 * @param itemId 关联的换装 id（DECORATION 类型时有效，如 "hair2"）
 */
data class UnlockItem(
    val level: Int,
    val title: String,
    val desc: String,
    val type: UnlockType,
    val itemId: String = "",
)

/**
 * 升级解锁目录：等级 → 新动作 / 新语言 / 新装饰 / 称号。
 * 换装页面据此把未解锁外观置灰，成长页面据此展示里程碑。
 */
object UnlockCatalog {

    val items: List<UnlockItem> = listOf(
        UnlockItem(1, "初次相遇", "星伴来到了你的世界", UnlockType.TITLE),
        UnlockItem(2, "动作·开心跳跃", "点击头部会让星伴开心地跳起来", UnlockType.ACTION),
        UnlockItem(3, "发型·淡蓝长发", "解锁新发型：淡蓝长发", UnlockType.DECORATION, "hair2"),
        UnlockItem(4, "动作·特殊互动", "长按触发特殊动作与额外奖励", UnlockType.ACTION),
        UnlockItem(5, "服装·星际宇航服", "解锁新服装：星际宇航服", UnlockType.DECORATION, "clothes2"),
        UnlockItem(6, "配饰·蜜桃蝴蝶结", "解锁新配饰：蜜桃蝴蝶结", UnlockType.DECORATION, "accessory2"),
        UnlockItem(8, "发型·橙子丸子", "解锁新发型：橙色双丸子", UnlockType.DECORATION, "hair3"),
        UnlockItem(10, "语言·进阶短语", "解锁更多性格化台词", UnlockType.LANGUAGE),
        UnlockItem(12, "服装·星河裙装", "解锁新服装：星河裙装", UnlockType.DECORATION, "clothes3"),
        UnlockItem(16, "配饰·星辉耳机", "解锁新配饰：星辉耳机", UnlockType.DECORATION, "accessory3"),
        UnlockItem(20, "称号·星语者", "语言气泡样式升级，台词更加丰富", UnlockType.TITLE),
        UnlockItem(30, "称号·星之守护", "陪伴奖励提升，亲密度增长更快", UnlockType.TITLE),
        UnlockItem(50, "称号·星海领主", "解锁全部外观与动作", UnlockType.TITLE),
        UnlockItem(100, "称号·星伴传说", "达成满级，成为传说级桌宠", UnlockType.TITLE),
    )

    /** 已解锁的里程碑（level <= 当前等级） */
    fun unlocked(level: Int): List<UnlockItem> = items.filter { it.level <= level }

    /** 未解锁的里程碑 */
    fun locked(level: Int): List<UnlockItem> = items.filter { it.level > level }

    /** 换装项是否已解锁 */
    fun isUnlocked(itemId: String, level: Int): Boolean {
        val entry = items.firstOrNull { it.itemId == itemId } ?: return true
        return level >= entry.level
    }

    /** 最近一次升级解锁了哪些里程碑（用于升级弹窗） */
    fun unlocksBetween(oldLevel: Int, newLevel: Int): List<UnlockItem> =
        items.filter { it.level in (oldLevel + 1)..newLevel }
}
