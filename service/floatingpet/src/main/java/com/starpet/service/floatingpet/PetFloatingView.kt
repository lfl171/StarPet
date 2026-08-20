package com.starpet.service.floatingpet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.starpet.core.animation.SpriteAnimationController
import com.starpet.core.model.AnimationType
import com.starpet.core.model.InteractionType
import com.starpet.core.utils.BitmapUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 悬浮宠物视图：精灵帧动画渲染 + 点击区域判定 + 拖拽/长按手势。
 *
 * 性能设计：
 * - Choreographer 驱动（随屏幕 vsync 停走，息屏自动暂停，节能）
 * - 仅在帧变化时才 invalidate（空闲动画约 18fps，CPU 占用 <5%）
 * - 动画帧由 [SpriteAnimationController] 管理，销毁时统一回收
 */
class PetFloatingView(
    context: Context,
    private val listener: Listener,
) : View(context) {

    /** 视图回调：手势结果交给服务处理 */
    interface Listener {
        /** 单击宠物（含命中区域） */
        fun onTap(type: InteractionType)

        /** 双击宠物（唤醒应用） */
        fun onDoubleTap()

        /** 长按 */
        fun onLongPress()

        /** 拖拽位移（用于更新窗口位置） */
        fun onDrag(deltaX: Int, deltaY: Int)
    }

    private val controller = SpriteAnimationController(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    // 手势状态
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var longPressed = false
    private var lastDragX = 0
    private var lastDragY = 0

    /** 上一次单击时间（双击判定） */
    private var lastTapTime = 0L

    /** 待触发的单击类型（双击判定窗口内缓存） */
    private var pendingTapType: InteractionType? = null

    private val longPressRunnable = Runnable {
        longPressed = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        listener.onLongPress()
    }

    /** 单击延迟触发：等待双击判定窗口，避免单击/双击冲突 */
    private val singleTapRunnable = Runnable {
        pendingTapType?.let { type ->
            pendingTapType = null
            listener.onTap(type)
        }
    }

    /** 当前角色 id（切角色后动画随之切换） */
    var character: String = "boy"
        set(value) {
            if (field != value) {
                field = value
                playIdle()
            }
        }

    /** 当前形态动画目录（idle/act1/act2），决定待机循环 */
    var formDir: String = "idle"
        set(value) {
            if (field != value) {
                field = value
                playIdle()
            }
        }

    /** 是否在渲染（窗口可见） */
    var rendering = true
        set(value) {
            if (field != value) {
                field = value
                if (value) startFrameLoop() else stopFrameLoop()
            }
        }

    /** 自定义头像位图（非空 = 头像模式，替代精灵帧；null = 像素角色模式） */
    private var customAvatar: Bitmap? = null

    /** 当前自定义头像路径（避免重复加载） */
    private var customAvatarPath: String? = null

    /** 是否处于自定义头像模式 */
    val isCustomAvatarMode: Boolean get() = customAvatar != null

    /**
     * 设置自定义头像（"file:" 或 "asset:" 路径；null 恢复像素角色精灵）。
     * 自定义头像模式下悬浮桌宠直接展示该图片（呼吸起伏），原角色数据保留，
     * 切回角色时自动恢复精灵动画。
     */
    fun setCustomAvatar(path: String?) {
        if (customAvatarPath == path) return
        customAvatarPath = path
        scope.launch {
            val bmp = path?.let { p ->
                withContext(Dispatchers.IO) {
                    when {
                        p.startsWith("file:") -> BitmapUtils.decodeFile(p.removePrefix("file:"))
                        p.startsWith("asset:") -> BitmapUtils.decodeAsset(context, p.removePrefix("asset:"))
                        else -> null
                    }
                }
            }
            customAvatar?.let { b -> if (!b.isRecycled) b.recycle() }
            customAvatar = bmp
            if (bmp != null) {
                // 头像模式：停止精灵，直接刷新
                controller.stop()
                invalidate()
            } else {
                playIdle()
            }
        }
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!rendering) return
            val now = SystemClock.uptimeMillis()
            // 头像模式也要持续重绘（呼吸动画）
            if (customAvatar != null || controller.advance(now)) invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        // 点击不消费事件时也不拦截系统手势
        isClickable = true
        setLayerType(LAYER_TYPE_HARDWARE, null)
        playIdle()
    }

    // ---------- 生命周期 ----------

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (rendering) startFrameLoop()
    }

    override fun onDetachedFromWindow() {
        stopFrameLoop()
        super.onDetachedFromWindow()
    }

    /** 释放资源（服务销毁时调用） */
    fun release() {
        stopFrameLoop()
        mainHandler.removeCallbacks(longPressRunnable)
        mainHandler.removeCallbacks(singleTapRunnable)
        pendingTapType = null
        scope.cancel()
        controller.recycle()
    }

    // ---------- 动画 ----------

    /** 播放指定动画；单次动画播完自动回到待机 */
    fun playAnimation(type: AnimationType) {
        if (type == AnimationType.IDLE) {
            playIdle()
            return
        }
        // 自定义头像模式：没有精灵帧，用弹跳脉冲代替
        if (customAvatar != null) {
            animate()
                .scaleX(1.1f).scaleY(1.1f).setDuration(130)
                .withEndAction {
                    animate().scaleX(1f).scaleY(1f).setDuration(220).start()
                }
                .start()
            return
        }
        scope.launch {
            val ok = controller.load(type, character, autoIdleAfterFinish = false)
            if (ok) {
                controller.onFinished = { playIdle() }
                controller.start()
            }
        }
    }

    /** 播放待机循环（当前角色的当前形态；头像模式下仅刷新呼吸） */
    private fun playIdle() {
        if (customAvatar != null) {
            invalidate()
            return
        }
        scope.launch {
            controller.load(AnimationType.IDLE, character, autoIdleAfterFinish = false, formDir = formDir)
            controller.onFinished = null
            controller.start()
        }
    }

    /**
     * 临时展示一次其它形态的活动（灵动效果）：
     * 播放 {character}/{activityDir} 循环，持续 [durationMs] 后回到所选形态。
     */
    fun playTemporaryActivity(activityDir: String, durationMs: Long = 4200) {
        if (activityDir == formDir) return
        scope.launch {
            val ok = controller.load(AnimationType.IDLE, character, autoIdleAfterFinish = false, formDir = activityDir)
            if (ok) {
                controller.start()
                mainHandler.postDelayed({ playIdle() }, durationMs)
            }
        }
    }

    private fun startFrameLoop() {
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopFrameLoop() {
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    // ---------- 绘制 ----------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // 柔和阴影（让宠物悬浮感更强）
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
        shadow.color = 0x33000000
        canvas.drawOval(RectF(w * 0.30f, h * 0.86f, w * 0.70f, h * 0.90f), shadow)

        // 自定义头像模式：绘制头像（呼吸起伏），替代精灵帧
        val avatar = customAvatar
        if (avatar != null) {
            val bob = (kotlin.math.sin(SystemClock.uptimeMillis() / 480.0) * 5).toFloat()
            val aw = avatar.width.toFloat()
            val ah = avatar.height.toFloat()
            val availH = h * 0.92f
            val scale = minOf(w / aw, availH / ah)
            val dw = aw * scale
            val dh = ah * scale
            val left = (w - dw) / 2
            val top = (availH - dh) / 2 + bob
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(avatar, null, RectF(left, top, left + dw, top + dh), paint)
            return
        }

        // 精灵帧（等比居中）
        controller.draw(canvas, RectF(0f, 0f, w, h * 0.92f))
    }

    // ---------- 手势 ----------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastDragX = event.rawX.toInt()
                lastDragY = event.rawY.toInt()
                dragging = false
                longPressed = false
                mainHandler.postDelayed(longPressRunnable, LONG_PRESS_TIMEOUT_MS)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (!dragging && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                    dragging = true
                    mainHandler.removeCallbacks(longPressRunnable)
                }
                if (dragging) {
                    val rx = event.rawX.toInt()
                    val ry = event.rawY.toInt()
                    listener.onDrag(rx - lastDragX, ry - lastDragY)
                    lastDragX = rx
                    lastDragY = ry
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                if (!dragging && !longPressed) {
                    val type = hitTest(event.x, event.y)
                    if (type != null) {
                        handleTap(type)
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * 单击/双击判定：
     * - 两次点击间隔 ≤ [DOUBLE_TAP_MS] → 双击（唤醒应用）
     * - 否则延迟 [SINGLE_TAP_DELAY_MS] 后触发单击互动
     */
    private fun handleTap(type: InteractionType) {
        val now = SystemClock.uptimeMillis()
        if (now - lastTapTime <= DOUBLE_TAP_MS) {
            // 双击：取消挂起的单击，通知服务打开应用
            lastTapTime = 0
            pendingTapType = null
            mainHandler.removeCallbacks(singleTapRunnable)
            listener.onDoubleTap()
        } else {
            lastTapTime = now
            pendingTapType = type
            mainHandler.removeCallbacks(singleTapRunnable)
            mainHandler.postDelayed(singleTapRunnable, SINGLE_TAP_DELAY_MS)
        }
    }

    /**
     * 点击区域判定：
     * - 头部圆形区域 → TAP_HEAD（开心）
     * - 身体椭圆区域 → TAP_BODY（害羞）
     * - 其他区域 → null（不响应）
     */
    private fun hitTest(x: Float, y: Float): InteractionType? {
        val w = width.toFloat()
        val h = height.toFloat()
        // 头部
        val headCx = w * 0.5f
        val headCy = h * 0.34f
        val headR = w * 0.28f
        if (dist(x, y, headCx, headCy) <= headR) return InteractionType.TAP_HEAD
        // 身体
        val bodyCx = w * 0.5f
        val bodyCy = h * 0.78f
        val bodyRx = w * 0.38f
        val bodyRy = h * 0.30f
        val nx = (x - bodyCx) / bodyRx
        val ny = (y - bodyCy) / bodyRy
        if (nx * nx + ny * ny <= 1f) return InteractionType.TAP_BODY
        return null
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float =
        kotlin.math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))

    companion object {
        private const val LONG_PRESS_TIMEOUT_MS = 600L

        /** 双击判定时间窗 */
        private const val DOUBLE_TAP_MS = 300L

        /** 单击延迟（等待双击判定） */
        private const val SINGLE_TAP_DELAY_MS = 280L
    }
}
