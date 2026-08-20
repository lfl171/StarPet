package com.starpet.service.floatingpet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.view.animation.OvershootInterpolator

/**
 * 语言气泡视图：圆角气泡 + 底部小尾巴 + 自动出现/3 秒消失 + 进出动画。
 *
 * 文案自动换行（最长约 10 个字一行），气泡尺寸随文案自适应。
 *
 * 效果：
 * ┌────────────────────┐
 * │  今天也要努力哦！   │
 * └────────┬───────────┘
 *          ▽
 *        (宠物)
 */
class SpeechBubbleView(context: Context) : View(context) {

    /** 气泡文案 */
    var text: String = ""
        private set

    /** 是否启用（设置页开关控制）；与 View.enabled 区分避免方法签名冲突 */
    var bubbleEnabled: Boolean = true

    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF2F7FF.toInt()
    }
    private val bubbleBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
        color = 0x6687CEFA.toInt()
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1B2437.toInt()
        textSize = sp(13f)
    }

    private val tailPath = Path()
    private var bubbleRect = RectF()
    private var staticLayout: StaticLayout? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var bubbleAlpha = 0f

    private val dismissRunnable = Runnable { hide() }

    init {
        alpha = 0f
        visibility = View.INVISIBLE
    }

    /**
     * 显示气泡，3 秒后自动消失。
     */
    fun show(message: String) {
        if (!bubbleEnabled || message.isBlank()) return
        mainHandler.removeCallbacks(dismissRunnable)
        text = message
        visibility = View.VISIBLE
        // 重新测量文案布局
        requestLayout()
        animateIn()
        mainHandler.postDelayed(dismissRunnable, DISPLAY_MS)
    }

    /** 立即隐藏（带淡出） */
    fun hide() {
        mainHandler.removeCallbacks(dismissRunnable)
        animateOut()
    }

    // ---------- 动画 ----------
    // 使用 ViewPropertyAnimator（走系统 View 动画通道，比 ValueAnimator 更稳），
    // 并在动画结束后强制补一帧最终态，防止慢设备上动画中断导致气泡不可见。

    private fun animateIn() {
        alpha = 0f
        scaleX = 0.6f
        scaleY = 0.6f
        animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(260)
            .setInterpolator(OvershootInterpolator(1.6f))
            .start()
        // 兜底：动画到期后强制完整显示
        mainHandler.postDelayed({
            if (visibility == View.VISIBLE) {
                alpha = 1f
                scaleX = 1f
                scaleY = 1f
                bubbleAlpha = 1f
            }
        }, 320)
    }

    private fun animateOut() {
        animate()
            .alpha(0f)
            .scaleX(0.7f)
            .scaleY(0.7f)
            .setDuration(200)
            .withEndAction {
                visibility = View.INVISIBLE
                text = ""
                bubbleAlpha = 0f
            }
            .start()
    }

    // ---------- 测量与绘制 ----------

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxTextWidth = dp(150f).toInt()
        val layout = buildLayout(text, maxTextWidth)
        staticLayout = layout
        val padH = dp(12f).toInt()
        val padV = dp(8f).toInt()
        val tail = dp(10f).toInt()
        val w = (layout.width + padH * 2).coerceAtLeast(dp(56f).toInt())
        val h = layout.height + padV * 2 + tail
        setMeasuredDimension(w, h)
    }

    private fun buildLayout(content: String, maxWidth: Int): StaticLayout {
        val paint = TextPaint(textPaint)
        return StaticLayout.Builder.obtain(content, 0, content.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val layout = staticLayout ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val tailH = dp(10f)
        val bubbleH = h - tailH
        val radius = dp(12f)

        // 尾巴
        tailPath.reset()
        val tailCx = w * 0.5f
        tailPath.moveTo(tailCx - dp(7f), bubbleH - 1f)
        tailPath.lineTo(tailCx, h - 1f)
        tailPath.lineTo(tailCx + dp(7f), bubbleH - 1f)
        tailPath.close()

        bubbleRect.set(0f, 0f, w, bubbleH)

        bubblePaint.alpha = (255 * bubbleAlpha).toInt()
        bubbleBorder.alpha = (0x66 * bubbleAlpha).toInt()

        canvas.drawRoundRect(bubbleRect, radius, radius, bubblePaint)
        canvas.drawRoundRect(bubbleRect, radius, radius, bubbleBorder)
        canvas.drawPath(tailPath, bubblePaint)

        // 文字
        canvas.save()
        canvas.translate((w - layout.width) / 2f, dp(8f))
        textPaint.alpha = (255 * bubbleAlpha).toInt()
        layout.draw(canvas)
        canvas.restore()
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density

    private fun sp(value: Float): Float =
        value * resources.displayMetrics.scaledDensity

    companion object {
        private const val DISPLAY_MS = 3000L
    }
}
