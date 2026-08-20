package com.starpet.core.model

/**
 * 动画类型（领域概念）：对应 assets/animation/{dir}/ 下的精灵帧序列。
 *
 * @param dir  资源目录名
 * @param loop 是否循环播放（idle/sleep 循环，动作类播放一次后回到 idle）
 */
enum class AnimationType(val dir: String, val loop: Boolean) {
    /** 待机：循环 */
    IDLE("idle", true),

    /** 开心：播放一次 */
    HAPPY("happy", false),

    /** 睡觉：循环（慢速） */
    SLEEP("sleep", true),

    /** 被触摸害羞：播放一次 */
    TOUCH("touch", false),
}
