package com.starpet.core.animation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import com.starpet.core.model.AnimationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 精灵动画控制器：加载 assets/animation/{type}/ 下的 PNG 帧序列并按时序播放。
 *
 * 设计要点：
 * - 帧序列命名 001.png、002.png …（按文件名自然排序）
 * - 支持循环 / 单次播放；单次播完自动回调 [onFinished]
 * - [advance] 由外部驱动（Choreographer / 定时器），本类不持有线程，避免泄漏
 * - [recycle] 释放全部位图，服务销毁时调用
 *
 * 示例目录结构：
 *   assets/animation/idle/001.png ~ 006.png
 *   assets/animation/happy/001.png ~ 004.png
 *   assets/animation/sleep/001.png ~ 004.png
 *   assets/animation/touch/001.png ~ 004.png
 */
class SpriteAnimationController(
    private val context: Context,
) {

    /** 各动画的播放帧率（sleep 慢速，节能） */
    private val frameRateOf: Map<AnimationType, Int> = mapOf(
        AnimationType.IDLE to 18,
        AnimationType.HAPPY to 24,
        AnimationType.TOUCH to 18,
        AnimationType.SLEEP to 6,
    )

    /** 当前帧序列 */
    private var frames: List<Bitmap> = emptyList()

    /** 当前动画类型（null = 未加载） */
    var currentType: AnimationType? = null
        private set

    /** 是否循环播放 */
    var looping: Boolean = true
        private set

    /** 单次动画播完回调（UI 线程回调） */
    var onFinished: (() -> Unit)? = null

    /** 单次动画播完后是否自动回到待机 */
    private var autoIdleAfterFinish: Boolean = false

    private var index: Int = 0
    private var lastAdvanceMs: Long = 0L
    private var playing: Boolean = false
    private var finishedNotified: Boolean = false

    /** 帧数（0 = 未加载） */
    val frameCount: Int get() = frames.size

    /** 当前帧下标 */
    val currentIndex: Int get() = index

    /** 是否正在播放 */
    val isPlaying: Boolean get() = playing && frames.isNotEmpty()

    /**
     * 加载指定动画（IO 线程解码，调用方协程等待完成）。
     * 加载前会回收旧帧，避免内存堆积。
     *
     * @param type                动画类型
     * @param character           角色 id（assets/animation/{character}/{formDir}/）
     * @param formDir             形态目录（idle/act1/act2；happy/touch/sleep 固定用 idle 目录的）
     * @param autoIdleAfterFinish 单次动画播完自动切回待机（默认 true）
     * @return 是否加载成功
     */
    suspend fun load(
        type: AnimationType,
        character: String = "boy",
        formDir: String = "idle",
        autoIdleAfterFinish: Boolean = true,
    ): Boolean {
        val loaded = withContext(Dispatchers.IO) {
            decodeFrames(character, if (type == AnimationType.IDLE) formDir else type.dir)
        }
        if (loaded.isEmpty()) return false

        recycleFrames()
        frames = loaded
        currentType = type
        this.autoIdleAfterFinish = autoIdleAfterFinish
        index = 0
        lastAdvanceMs = 0L
        finishedNotified = false
        looping = type.loop
        return true
    }

    /** 开始播放（保持已加载的动画） */
    fun start() {
        if (frames.isEmpty()) return
        playing = true
        lastAdvanceMs = 0L
    }

    /** 暂停（保留当前帧） */
    fun pause() {
        playing = false
    }

    /** 继续播放 */
    fun resume() {
        if (frames.isNotEmpty()) playing = true
    }

    /** 停止并回到首帧 */
    fun stop() {
        playing = false
        index = 0
    }

    /**
     * 按当前时间推进动画。
     * 由视图的绘制循环每帧调用；返回 true 表示帧已变化（需要重绘）。
     */
    fun advance(nowMs: Long): Boolean {
        if (!playing || frames.isEmpty()) return false
        if (lastAdvanceMs == 0L) {
            lastAdvanceMs = nowMs
            return false
        }
        val type = currentType ?: AnimationType.IDLE
        val frameMs = 1000 / (frameRateOf[type] ?: 18)
        val elapsed = nowMs - lastAdvanceMs
        if (elapsed < frameMs) return false

        val steps = (elapsed / frameMs).toInt().coerceIn(1, 10)
        var changed = false
        repeat(steps) {
            changed = stepFrame() || changed
        }
        lastAdvanceMs = nowMs
        return changed
    }

    /** 推进一帧，处理循环与播完回调 */
    private fun stepFrame(): Boolean {
        if (frames.isEmpty()) return false
        if (index < frames.size - 1) {
            index++
            return true
        }
        // 已到最后一帧
        if (looping) {
            index = 0
            return true
        }
        // 单次播放完成
        playing = false
        if (!finishedNotified) {
            finishedNotified = true
            val listener = onFinished
            if (autoIdleAfterFinish) {
                // 自动切回待机：清空后由调用方 load(idle) 并 start
                listener?.invoke()
            } else {
                listener?.invoke()
            }
        }
        return false
    }

    /** 当前帧位图（可能为 null） */
    fun currentFrame(): Bitmap? = frames.getOrNull(index)

    /**
     * 将当前帧绘制到目标矩形（自动等比缩放居中）。
     */
    fun draw(canvas: Canvas, dest: RectF) {
        val frame = currentFrame() ?: return
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        val scale = minOf(dest.width() / fw, dest.height() / fh)
        val w = fw * scale
        val h = fh * scale
        val left = dest.centerX() - w / 2
        val top = dest.centerY() - h / 2
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(frame, null, RectF(left, top, left + w, top + h), paint)
    }

    /** 解码指定角色目录下的全部帧（按文件名排序） */
    private fun decodeFrames(character: String, dir: String): List<Bitmap> {
        val assets = context.assets
        val base = "animation/$character/$dir"
        val names = runCatching { assets.list(base) }
            .getOrNull()
            ?.filter { it.endsWith(".png", ignoreCase = true) }
            ?.sorted()
            .orEmpty()
        return names.mapNotNull { name ->
            runCatching {
                assets.open("$base/$name").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    /** 回收全部帧位图 */
    fun recycleFrames() {
        frames.forEach { bmp -> if (!bmp.isRecycled) bmp.recycle() }
        frames = emptyList()
    }

    /** 完全释放（销毁用） */
    fun recycle() {
        stop()
        recycleFrames()
        currentType = null
        onFinished = null
    }
}
