package com.starpet.core.utils.design

import androidx.compose.ui.graphics.Color

/**
 * StarPet 品牌色板。
 *
 * 基调来自需求规格：
 * - 背景 #101522（深空蓝黑）
 * - 卡片 #1C2435
 * - 强调 #87CEFA（星辉蓝）
 * 并融合参考图（ChatGPT Image 2026-08-16）提取出的紫罗兰辉光 #6E3FF4 / #241B42，
 * 构成"暗黑科技 + 二次元治愈"的视觉语言。
 */
object StarPetColors {

    // ---- 深空星海（默认暗色） ----
    val DeepBackground = Color(0xFF101522)
    val DeepCard = Color(0xFF1C2435)
    val DeepCardAlt = Color(0xFF232E44)
    val DeepAccent = Color(0xFF87CEFA)
    val DeepViolet = Color(0xFF6E3FF4)
    val DeepGlow = Color(0xFF241B42)
    val DeepOnBackground = Color(0xFFEAF2FF)
    val DeepOnCard = Color(0xFFDCE6F5)
    val DeepMuted = Color(0xFF8FA2C2)
    val DeepOutline = Color(0xFF2A3650)
    val DeepGold = Color(0xFFFFD43B)
    val DeepPink = Color(0xFFFF8FB5)
    val DeepGreen = Color(0xFF69DB7C)
    val DeepError = Color(0xFFFF6B6B)

    // ---- 极简纯黑（OLED） ----
    val OledBackground = Color(0xFF000000)
    val OledCard = Color(0xFF0D1220)
    val OledCardAlt = Color(0xFF131A2E)
    val OledAccent = Color(0xFF87CEFA)
    val OledViolet = Color(0xFF6E3FF4)
    val OledOnBackground = Color(0xFFE6EEFF)
    val OledMuted = Color(0xFF7C8DB0)

    // ---- 晨光治愈（浅色） ----
    val AuroraBackground = Color(0xFFF5F8FE)
    val AuroraCard = Color(0xFFFFFFFF)
    val AuroraCardAlt = Color(0xFFEDF2FC)
    val AuroraAccent = Color(0xFF4C6EF5)
    val AuroraViolet = Color(0xFF845EF7)
    val AuroraOnBackground = Color(0xFF1B2437)
    val AuroraMuted = Color(0xFF5C6B8A)
    val AuroraOutline = Color(0xFFD5DFF0)
}
