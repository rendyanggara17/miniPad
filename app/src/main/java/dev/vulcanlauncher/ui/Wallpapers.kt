package dev.vulcanlauncher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.hypot

private class Band(val angle: Float, val cy: Float, val half: Float, val color: Int, val peak: Int)

private class Glow(val cx: Float, val cy: Float, val radius: Float, val color: Int, val alpha: Int)

private fun rgb(color: Int, alpha: Int) = (color and 0xFFFFFF) or ((alpha and 0xFF) shl 24)

/**
 * MiniPad Glass's original static backdrop: soft azure, teal and violet light over deep blue. Drawn in code, not a
 * bundled image or live wallpaper, and only behind the MiniPad Glass look: the tablet's own wallpaper is never read or
 * changed, and picking any other theme removes this layer completely.
 */
fun drawMinipadBackdrop(canvas: Canvas, w: Float, h: Float, dark: Boolean) {
    if (w <= 0f || h <= 0f) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val base =
        if (dark) intArrayOf(0xFF050B18.toInt(), 0xFF0A1A33.toInt(), 0xFF0E2A4D.toInt(), 0xFF123A66.toInt())
        else intArrayOf(0xFF081B36.toInt(), 0xFF0E3B73.toInt(), 0xFF145C9C.toInt(), 0xFF1A73B8.toInt())
    paint.shader = LinearGradient(0f, 0f, w, h, base, null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, w, h, paint)

    val m = maxOf(w, h)
    val d = hypot(w.toDouble(), h.toDouble()).toFloat()
    val cx = w / 2f
    val cy = h / 2f

    val bands =
        if (dark)
            listOf(
                Band(-32f, 0.24f, 0.36f, 0xFF3AA8FF.toInt(), 140),
                Band(25f, 0.62f, 0.30f, 0xFF14C7B8.toInt(), 112),
                Band(-58f, 0.54f, 0.20f, 0xFF7568FF.toInt(), 108),
            )
        else
            listOf(
                Band(-32f, 0.24f, 0.36f, 0xFF6CC4FF.toInt(), 186),
                Band(25f, 0.60f, 0.30f, 0xFF28DCCB.toInt(), 150),
                Band(-58f, 0.52f, 0.20f, 0xFF8F7BFF.toInt(), 130),
            )
    for (b in bands) {
        canvas.save()
        canvas.rotate(b.angle, cx, cy)
        val mid = b.cy * h
        val half = b.half * m
        paint.shader =
            LinearGradient(
                0f,
                mid - half,
                0f,
                mid + half,
                intArrayOf(rgb(b.color, 0), rgb(b.color, b.peak), rgb(b.color, 0)),
                floatArrayOf(0f, 0.46f, 1f),
                Shader.TileMode.CLAMP,
            )
        canvas.drawRect(-d, mid - half, w + d, mid + half, paint)
        canvas.restore()
    }

    val glows =
        if (dark)
            listOf(
                Glow(0.84f, 0.12f, 0.62f, 0xFF5CD6FF.toInt(), 78),
                Glow(0.15f, 0.82f, 0.55f, 0xFF06101E.toInt(), 120),
            )
        else
            listOf(
                Glow(0.84f, 0.12f, 0.62f, 0xFFC2ECFF.toInt(), 96),
                Glow(0.15f, 0.82f, 0.55f, 0xFF06142C.toInt(), 112),
            )
    for (g in glows) {
        val x = g.cx * w
        val y = g.cy * h
        val r = g.radius * m
        paint.shader =
            RadialGradient(
                x,
                y,
                r,
                intArrayOf(rgb(g.color, g.alpha), rgb(g.color, g.alpha * 4 / 10), rgb(g.color, 0)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        canvas.drawCircle(x, y, r, paint)
    }

    // Gentle top and bottom shade keeps labels and status icons legible on every crop and grounds the dock.
    val top = if (dark) 0x26000000 else 0x14000000
    val bottom = if (dark) 0x59000000 else 0x3D000000
    paint.shader = LinearGradient(0f, 0f, 0f, h * 0.18f, intArrayOf(top, 0), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, w, h * 0.18f, paint)
    paint.shader = LinearGradient(0f, h * 0.64f, 0f, h, intArrayOf(0, bottom), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, h * 0.64f, w, h, paint)
}

/** Home's MiniPad Glass backdrop, behind the pages, dock and drawer; static, so it costs one draw per invalidation. */
class WallpaperView(context: Context, private val dark: Boolean) : View(context) {
    init {
        setWillNotDraw(false)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        drawMinipadBackdrop(canvas, width.toFloat(), height.toFloat(), dark)
    }
}
