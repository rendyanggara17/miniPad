package dev.vulcanlauncher.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import dev.vulcanlauncher.VulcanActivity
import kotlin.math.max
import kotlin.math.min

/**
 * Colours of MiniPad's static liquid-glass face. Every value is ARGB: [top]/[mid]/[bottom] fill a vertical gradient,
 * [sheen] is the light band across the top, [rimTop]/[rimMid]/[rimBottom] draw the glass edge, and [shade] grounds the
 * bottom inside the shape. Pure so light/dark and custom tints can be unit-tested without a device.
 */
data class GlassColors(
    val top: Int,
    val mid: Int,
    val bottom: Int,
    val sheen: Int,
    val rimTop: Int,
    val rimMid: Int,
    val rimBottom: Int,
    val shade: Int,
)

/**
 * Builds [GlassColors] for light or dark chrome, optionally tinted by a custom colour (for example a custom dock
 * colour), with [fillOpacity] scaling the translucent fill only: the rim and sheen stay crisp at any opacity.
 */
fun glassColors(dark: Boolean, tint: Int? = null, fillOpacity: Float = 1f): GlassColors {
    val o = fillOpacity.coerceIn(0f, 1f)
    val aTop = if (dark) 0xD1 else 0xE6
    val aMid = if (dark) 0xBF else 0xD4
    val aBottom = if (dark) 0xAD else 0xC4
    val tintRgb = tint?.let { it and 0xFFFFFF }
    fun fill(base: Int, alpha: Int, lightMix: Float, darkMix: Float): Int {
        val rgb =
            if (tintRgb == null) base and 0xFFFFFF
            else
                blend(
                    tintRgb,
                    if (dark) 0xFF101826.toInt() else 0xFFFFFFFF.toInt(),
                    if (dark) darkMix else lightMix,
                ) and 0xFFFFFF
        return ((alpha * o).toInt().coerceIn(0, 255) shl 24) or rgb
    }
    return GlassColors(
        top = fill(if (dark) 0xFF1B2635.toInt() else 0xFFFFFFFF.toInt(), aTop, 0.55f, 0.18f),
        mid = fill(if (dark) 0xFF121B28.toInt() else 0xFFF2F7FD.toInt(), aMid, 0.32f, 0.08f),
        bottom = fill(if (dark) 0xFF0B121C.toInt() else 0xFFE4EEFA.toInt(), aBottom, 0.1f, 0.25f),
        sheen = if (dark) 0x30FFFFFF else 0x8FFFFFFF.toInt(),
        rimTop = if (dark) 0xA6FFFFFF.toInt() else 0xF2FFFFFF.toInt(),
        rimMid = if (dark) 0x33FFFFFF else 0x59FFFFFF,
        rimBottom = if (dark) 0x73000000 else 0x330B1F3A,
        shade = if (dark) 0x55000000 else 0x1A0B1F3A,
    )
}

/**
 * Static liquid-glass face drawn in code: a soft vertical tint, a top sheen clipped to the shape, a grounded inner
 * shade and a gradient rim that catches light along the top edge. No blur, bitmap, or animation runs; it is one
 * cached-shader draw per invalidation, and the outline lets platform elevation shadow the rounded shape.
 */
class GlassDrawable(
    private val radius: Float,
    private val colors: GlassColors,
    private val density: Float,
    private val drawRim: Boolean = true,
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rect = RectF()
    private val rimRect = RectF()
    private var alpha = 255
    private var colorFilter: ColorFilter? = null
    private var cachedW = -1f
    private var cachedH = -1f
    private var cachedR = -1f

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val r = min(radius, min(w, h) / 2f)
        if (w != cachedW || h != cachedH || r != cachedR) build(b, w, h, r)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + h * 0.46f, sheenPaint)
        canvas.drawRect(rect, shadePaint)
        canvas.restoreToCount(save)
        if (drawRim) {
            val inset = rimPaint.strokeWidth / 2f
            canvas.drawRoundRect(
                rect.left + inset,
                rect.top + inset,
                rect.right - inset,
                rect.bottom - inset,
                max(0f, r - inset),
                max(0f, r - inset),
                rimPaint,
            )
        }
    }

    private fun build(b: Rect, w: Float, h: Float, r: Float) {
        cachedW = w
        cachedH = h
        cachedR = r
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        path.reset()
        path.addRoundRect(rect, r, r, Path.Direction.CW)
        val x = rect.left
        val top = rect.top
        fillPaint.shader =
            LinearGradient(
                x,
                top,
                x,
                top + h,
                intArrayOf(colors.top, colors.mid, colors.bottom),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        sheenPaint.shader =
            LinearGradient(
                x,
                top,
                x,
                top + h * 0.46f,
                intArrayOf(colors.sheen, colors.sheen and 0x00FFFFFF),
                null,
                Shader.TileMode.CLAMP,
            )
        shadePaint.shader =
            LinearGradient(
                x,
                top + h * 0.55f,
                x,
                top + h,
                intArrayOf(0, colors.shade),
                null,
                Shader.TileMode.CLAMP,
            )
        rimPaint.strokeWidth = max(1f, density * 0.75f)
        rimPaint.shader =
            LinearGradient(
                x,
                top,
                x,
                top + h,
                intArrayOf(colors.rimTop, colors.rimMid, colors.rimMid, colors.rimBottom),
                floatArrayOf(0f, 0.28f, 0.62f, 1f),
                Shader.TileMode.CLAMP,
            )
    }

    override fun onBoundsChange(bounds: Rect) {
        cachedW = -1f
        cachedH = -1f
        cachedR = -1f
        super.onBoundsChange(bounds)
    }

    override fun getOutline(outline: Outline) {
        val b = bounds
        if (b.isEmpty) {
            outline.setEmpty()
            return
        }
        outline.setRoundRect(b, min(radius, min(b.width(), b.height()) / 2f))
    }

    override fun setAlpha(alpha: Int) {
        val a = alpha.coerceIn(0, 255)
        if (this.alpha == a) return
        this.alpha = a
        fillPaint.alpha = a
        sheenPaint.alpha = a
        shadePaint.alpha = a
        rimPaint.alpha = a
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        this.colorFilter = colorFilter
        fillPaint.colorFilter = colorFilter
        sheenPaint.colorFilter = colorFilter
        shadePaint.colorFilter = colorFilter
        rimPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Required override") override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getAlpha(): Int = alpha

    override fun getColorFilter(): ColorFilter? = colorFilter
}

/** The MiniPad static liquid-glass face for a floating surface of [radius]. */
fun VulcanActivity.glassFace(
    radius: Float,
    dark: Boolean = m3.dark,
    tint: Int? = null,
    fillOpacity: Float = 1f,
    rim: Boolean = true,
): Drawable = GlassDrawable(radius, glassColors(dark, tint, fillOpacity), dp, rim)

/** The full-screen glass sheet behind Now and Screen Time and the glass drawer: no rim, soft top sheen and tint. */
fun VulcanActivity.glassSheet(
    dark: Boolean = m3.dark,
    tint: Int? = null,
    fillOpacity: Float = 1f,
): Drawable = GlassDrawable(0f, glassColors(dark, tint, fillOpacity), dp, drawRim = false)

/** A grouped card face: static liquid glass on MiniPad Glass, the existing flat container on other looks. */
fun VulcanActivity.cardFace(radius: Float, palette: Palette, fillOpacity: Float = 0.97f): Drawable =
    if (palette.glass)
        glassFace(
            radius,
            palette.dark,
            tint = palette.surfaceContainer.takeIf { "surface" in palette.ov },
            fillOpacity = fillOpacity,
        )
    else rounded(palette.surfaceContainer, radius)
