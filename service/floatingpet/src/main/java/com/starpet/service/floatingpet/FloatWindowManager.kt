package com.starpet.service.floatingpet

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import kotlin.math.roundToInt

/**
 * 悬浮窗管理器：封装 WindowManager 的增删改与系统悬浮窗权限判断。
 *
 * 窗口类型按系统版本选择：
 * - Android 8.0+（API 26+）：TYPE_APPLICATION_OVERLAY（推荐）；
 * - Android 7.x 及更低：TYPE_PHONE（旧版悬浮窗类型，需 SYSTEM_ALERT_WINDOW 权限）。
 * FLAG_NOT_FOCUSABLE 保证不抢焦点、不挡输入法；FLAG_NOT_TOUCH_MODAL 保证窗外点击穿透。
 */
class FloatWindowManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    /** 是否已授予悬浮窗权限 */
    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    /**
     * 创建悬浮窗参数。
     *
     * @param widthPx  窗口宽度（像素）
     * @param heightPx 窗口高度（像素）
     */
    fun createParams(widthPx: Int, heightPx: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
        }
    }

    /** 添加悬浮视图 */
    fun addView(view: View, params: WindowManager.LayoutParams) {
        windowManager.addView(view, params)
    }

    /** 更新悬浮视图布局参数（拖动/停靠用） */
    fun updateView(view: View?, params: WindowManager.LayoutParams) {
        if (view == null) return
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    /** 移除悬浮视图（服务销毁时调用） */
    fun removeView(view: View) {
        runCatching { windowManager.removeView(view) }
    }

    /** 屏幕宽度（像素） */
    fun screenWidth(): Int = context.resources.displayMetrics.widthPixels

    /** 屏幕高度（像素） */
    fun screenHeight(): Int = context.resources.displayMetrics.heightPixels

    /** dp -> px */
    fun dp(value: Float): Int = (value * context.resources.displayMetrics.density).roundToInt()
}
