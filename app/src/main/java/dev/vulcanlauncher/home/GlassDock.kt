package dev.vulcanlauncher.home

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * The dock capsule's top fill: theme-aware milky glass for the system colour, the old translucent tint for a custom
 * one.
 */
internal fun dockGlassFill(system: Boolean, dark: Boolean, color: Int, top: Boolean): Int {
    val rgb = if (system) (if (dark) 0x1B232F else 0xFFFFFF) else color and 0xFFFFFF
    val alpha =
        when {
            !system -> if (top) 0x3D else 0x24
            dark -> if (top) 0xA6 else 0x73
            else -> if (top) 0x99 else 0x66
        }
    return rgb or (alpha shl 24)
}

/** The capsule's hairline edge: dark ink on light glass, a bright rim on dark glass. */
internal fun dockGlassEdge(dark: Boolean): Int = if (dark) 0x2EFFFFFF else 0x1F000000

/** The specular sheen at the capsule's top edge. */
internal fun dockGlassSheen(dark: Boolean): Int = if (dark) 0x2EFFFFFF else 0x59FFFFFF

/** Folder tiles' sheen, scaled by `folderAlpha` (0..100) so a transparent folder has no visible glass at all. */
internal fun folderGlassSheen(dark: Boolean, alphaPercent: Int): Int {
    val base = dockGlassSheen(dark)
    val alpha = ((base ushr 24) and 0xFF) * alphaPercent.coerceIn(0, 100) / 100
    return (base and 0xFFFFFF) or (alpha shl 24)
}

/** Folder tiles' glass fill: the dock's theme-aware glass at [alphaPercent] of `folderAlpha` (0..100). */
internal fun folderGlassFill(dark: Boolean, alphaPercent: Int, top: Boolean): Int {
    val base = dockGlassFill(system = true, dark = dark, color = 0, top = top)
    val alpha = ((base ushr 24) and 0xFF) * alphaPercent.coerceIn(0, 100) / 100
    return (base and 0xFFFFFF) or (alpha shl 24)
}

/**
 * Static liquid-glass capsule for MiniPad Glass (dock and search pill): a vertical translucent fill, a sheen fading
 * from the top edge and a hairline rim, with an outline so shadows follow the pill. No live blur or animation.
 */
class GlassCapsuleDrawable(
    private val system: Boolean,
    private val dark: Boolean,
    private val color: Int,
    private val radius: Float,
    private val strokeWidth: Float,
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = this@GlassCapsuleDrawable.strokeWidth
            color = dockGlassEdge(dark)
        }
    private val rect = RectF()
    private val edgeRect = RectF()
    private var corner = 0f
    private var alpha = 255
    private var filter: ColorFilter? = null

    override fun onBoundsChange(bounds: Rect) {
        rect.set(bounds)
        corner = minOf(radius, bounds.height() / 2f)
        fill.shader =
            LinearGradient(
                0f,
                bounds.top.toFloat(),
                0f,
                bounds.bottom.toFloat(),
                dockGlassFill(system, dark, color, top = true),
                dockGlassFill(system, dark, color, top = false),
                Shader.TileMode.CLAMP,
            )
        // The sheen covers the upper part of the capsule, brightest at the rim.
        sheen.shader =
            LinearGradient(
                0f,
                bounds.top.toFloat(),
                0f,
                bounds.top + bounds.height() * 0.55f,
                dockGlassSheen(dark),
                0x00FFFFFF,
                Shader.TileMode.CLAMP,
            )
        edgeRect.set(
            bounds.left + strokeWidth / 2f,
            bounds.top + strokeWidth / 2f,
            bounds.right - strokeWidth / 2f,
            bounds.bottom - strokeWidth / 2f,
        )
    }

    override fun draw(canvas: Canvas) {
        val r = corner
        canvas.drawRoundRect(rect, r, r, fill)
        canvas.drawRoundRect(rect, r, r, sheen)
        canvas.drawRoundRect(edgeRect, r, r, edge)
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(0, 0, bounds.width(), bounds.height(), minOf(radius, bounds.height() / 2f))
    }

    override fun setAlpha(alpha: Int) {
        this.alpha = alpha
        fill.alpha = alpha
        sheen.alpha = alpha
        edge.alpha = alpha
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        filter = colorFilter
        fill.colorFilter = colorFilter
        sheen.colorFilter = colorFilter
        edge.colorFilter = colorFilter
        invalidateSelf()
    }

    override fun getColorFilter(): ColorFilter? = filter

    @Deprecated("Deprecated in Java") override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
