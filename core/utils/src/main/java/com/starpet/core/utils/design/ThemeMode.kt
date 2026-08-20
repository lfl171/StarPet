package com.starpet.core.utils.design

/**
 * 主题模式。
 *
 * - DEEP_SPACE 深空星海：默认暗黑科技风（#101522 底 + #87CEFA 星辉蓝 + 参考图紫罗兰辉光）
 * - OLED       极简纯黑：OLED 屏省电纯黑
 * - AURORA     晨光治愈：浅色二次元治愈风
 */
enum class ThemeMode(val label: String, val emoji: String) {
    DEEP_SPACE("深空星海", "🌌"),
    OLED("极简纯黑", "⬛"),
    AURORA("晨光治愈", "🌅"),
}
