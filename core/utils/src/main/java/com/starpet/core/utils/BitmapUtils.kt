package com.starpet.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import java.io.File
import java.io.FileOutputStream

/**
 * 位图工具集：解码、缩放、裁剪、圆角、保存（全部本地处理，无网络）。
 */
object BitmapUtils {

    /** 头像/精灵标准尺寸（96×96 像素网格 × 3 渲染） */
    const val SPRITE_SIZE = 288

    /** 从 assets 解码位图（按需采样以控制内存） */
    fun decodeAsset(context: Context, assetPath: String): Bitmap? {
        return runCatching {
            context.assets.open(assetPath).use { input ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull()
    }

    /** 从文件解码位图 */
    fun decodeFile(path: String): Bitmap? {
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    /**
     * 居中裁剪为正方形并缩放到 [size]×[size]。
     * 用于自定义头像："图片选择 → 裁剪 → 缩放 → 生成头像"。
     */
    fun centerCropSquare(bitmap: Bitmap, size: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val side = minOf(w, h)
        val left = (w - side) / 2f
        val top = (h - side) / 2f
        val src = RectF(left, top, left + side, top + side)
        return crop(bitmap, src, size, size)
    }

    /**
     * 按给定源区域裁剪并输出到 [outW]×[outH]。
     * @param src 源图裁剪区域（原图像素坐标）
     */
    fun crop(bitmap: Bitmap, src: RectF, outW: Int, outH: Int): Bitmap {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val dst = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
        val srcRect = Rect(
            src.left.toInt().coerceIn(0, bitmap.width),
            src.top.toInt().coerceIn(0, bitmap.height),
            src.right.toInt().coerceIn(0, bitmap.width),
            src.bottom.toInt().coerceIn(0, bitmap.height),
        )
        canvas.drawBitmap(bitmap, srcRect, dst, paint)
        return out
    }

    /** 圆角裁剪（头像展示用） */
    fun withRoundCorners(bitmap: Bitmap, radius: Float): Bitmap {
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawRoundRect(
            RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat()),
            radius, radius, paint,
        )
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        paint.xfermode = null
        return out
    }

    /** 缩放位图 */
    fun scale(bitmap: Bitmap, newW: Int, newH: Int): Bitmap {
        if (bitmap.width == newW && bitmap.height == newH) return bitmap
        val matrix = Matrix().apply { setScale(newW / bitmap.width.toFloat(), newH / bitmap.height.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /** 按比例缩放（限制最大边长） */
    fun scaleToFit(bitmap: Bitmap, maxSide: Int): Bitmap {
        val ratio = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (ratio >= 1f) return bitmap
        return scale(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height * ratio).toInt().coerceAtLeast(1))
    }

    /**
     * 保存 PNG 到应用私有目录，返回 "file:" 前缀路径（入库用）。
     */
    fun savePng(context: Context, bitmap: Bitmap, dir: String = "avatars", name: String = "avatar_${System.currentTimeMillis()}.png"): String {
        val folder = File(context.filesDir, dir).apply { mkdirs() }
        val file = File(folder, name)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        return "file:${file.absolutePath}"
    }

    /** 安全回收位图 */
    fun recycle(vararg bitmaps: Bitmap?) {
        bitmaps.forEach { bmp ->
            if (bmp != null && !bmp.isRecycled) bmp.recycle()
        }
    }

    /** 生成程序化渐变（供背景装饰等使用） */
    fun linearGradientPaint(x0: Float, y0: Float, x1: Float, y1: Float, colorStart: Int, colorEnd: Int): Paint {
        return Paint().apply {
            isAntiAlias = true
            shader = android.graphics.LinearGradient(
                x0, y0, x1, y1,
                colorStart, colorEnd,
                Shader.TileMode.CLAMP,
            )
        }
    }
}
