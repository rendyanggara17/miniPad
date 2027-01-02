package dev.vulcanlauncher.home

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import dev.vulcanlauncher.HEALTH
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.health.HealthWidgetSpec
import dev.vulcanlauncher.health.ZeppClient
import dev.vulcanlauncher.health.ZeppHealthSnapshot
import dev.vulcanlauncher.health.ZeppNotInstalledException
import dev.vulcanlauncher.health.ZeppTimeoutException
import dev.vulcanlauncher.health.healthWidgetMetrics
import dev.vulcanlauncher.health.healthWidgetSpec
import dev.vulcanlauncher.showSettings
import dev.vulcanlauncher.ui.blend
import dev.vulcanlauncher.ui.glassFace
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import kotlin.math.min
import kotlin.math.roundToInt

/** Why the Health widget has no fresh data; kept only in memory while the launcher is alive. */
internal enum class HealthWidgetError {
    MISSING,
    TIMEOUT,
    GENERIC,
}

/** Auto-refresh window: the widget asks Zepp only on resume when its in-memory data is older than this. */
internal const val HEALTH_WIDGET_STALE_MS = 5 * 60 * 1000L

private val WIDGET_KINDS = listOf("steps", "sleep", "heart", "weight", "energy")

/**
 * In-memory controller for the launcher-local Health home widget. Nothing is stored, polled or sent anywhere:
 * [ZeppClient] is only asked when the widget first appears, on resume after its data goes stale, or when the user taps
 * Refresh on the widget. Late replies are dropped after the activity is destroyed.
 */
internal class HealthWidgetController(private val a: MainActivity) {
    private var snapshot: ZeppHealthSnapshot? = null
    private var loading = false
    private var error: HealthWidgetError? = null
    private var requestSeq = 0
    private var fetchedAt = 0L

    fun view(): View = HealthWidgetLayout(a).also { it.render(snapshot, loading, error) }

    /** Called after a render: redraws mounted widgets and starts one read when the widget is present with no data. */
    fun sync() {
        updateViews()
        if (a.items.any { it.isHealth } && !loading && fetchedAt == 0L) refresh()
    }

    /** Called from MainActivity.onResume: refresh only when visible data is stale or missing. */
    fun onResume() {
        if (!a.items.any { it.isHealth } || loading) return
        val now = SystemClock.uptimeMillis()
        if (fetchedAt == 0L || now - fetchedAt >= HEALTH_WIDGET_STALE_MS) refresh()
    }

    /** One read for all mounted Health widgets; taps while a read runs are ignored. */
    fun refresh() {
        if (loading) return
        val app = a.applicationContext
        val seq = ++requestSeq
        loading = true
        error = null
        updateViews()
        ZeppClient.fetch(app, days = 7) { result ->
            if (a.isDestroyed || seq != requestSeq) return@fetch
            loading = false
            fetchedAt = SystemClock.uptimeMillis()
            result
                .onSuccess { fresh ->
                    snapshot = fresh
                    error = null
                }
                .onFailure { t ->
                    error =
                        when (t) {
                            is ZeppNotInstalledException -> HealthWidgetError.MISSING
                            is ZeppTimeoutException -> HealthWidgetError.TIMEOUT
                            else -> HealthWidgetError.GENERIC
                        }
                }
            updateViews()
        }
    }

    /** Drops any late callback after the home activity is destroyed. */
    fun cancel() {
        requestSeq++
    }

    private fun updateViews() {
        for ((item, view) in a.views) {
            if (item.isHealth && view is HealthWidgetLayout) view.render(snapshot, loading, error)
        }
    }
}

/**
 * The Health home widget: a launcher-local block showing real Zepp metrics (steps, sleep, heart, weight, active energy)
 * on a static card. A tap opens Settings → Health, the refresh button reads Zepp again, and a long press is the home
 * item's own move/resize/remove menu.
 */
private class HealthWidgetLayout(private val a: MainActivity) : ViewGroup(a) {
    private val density = resources.displayMetrics.density
    private val m3
        get() = a.m3

    private val gap = (4 * density).roundToInt()
    private val inset = (6 * density).roundToInt()
    private val padX = (10 * density).roundToInt()
    private val padY = (10 * density).roundToInt()

    private val icon =
        ImageView(a).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private val title =
        a.text("", 13f, a.m3.onSurface, medium = true).apply {
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private val subtitle =
        a.text("", 10f, a.m3.onSurfaceVariant).apply {
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private val refresh =
        ImageView(a).apply {
            setImageDrawable(a.symbol("refresh", a.m3.onSurfaceVariant, 15f))
            scaleType = ImageView.ScaleType.CENTER
            background = a.pressable(null, 18 * density, a.m3.onSurface)
            contentDescription = a.getString(R.string.health_widget_refresh)
            setOnClickListener { a.healthWidget.refresh() }
        }
    private val status =
        a.text("", 12f, a.m3.onSurfaceVariant, medium = true).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private val tiles = List(WIDGET_KINDS.size) { HealthTileView(a) }

    private var metrics = emptyList<dev.vulcanlauncher.health.WidgetMetric>()
    private var subtitleRes: Int? = null
    private var statusRes: Int? = null

    private var layoutSpec: HealthWidgetSpec? = null
    private var layoutIconSize = 0
    private var layoutRefreshSize = 0
    private var layoutHeaderH = 0

    init {
        addView(icon)
        addView(title)
        addView(subtitle)
        addView(refresh)
        addView(status)
        tiles.forEach { addView(it) }
        background =
            a.pressable(
                if (m3.glass) {
                    InsetDrawable(
                        a.glassFace(26 * density, m3.dark, fillOpacity = 0.70f),
                        inset,
                        inset,
                        inset,
                        inset,
                    )
                } else {
                    a.rounded(m3.surfaceContainer, 22 * density)
                },
                22 * density,
                m3.onSurface,
            )
        setPadding(inset + padX, inset + padY, inset + padX, inset + padY)
        isClickable = true
        isFocusable = true
        isHapticFeedbackEnabled = true
        setOnClickListener { a.showSettings(HEALTH) }
    }

    fun render(snapshot: ZeppHealthSnapshot?, loading: Boolean, error: HealthWidgetError?) {
        metrics = healthWidgetMetrics(snapshot)
        title.text = a.getString(R.string.health_widget_title)
        subtitleRes =
            when {
                loading -> R.string.health_widget_subtitle_loading
                error != null -> R.string.health_widget_subtitle_partial
                !snapshot?.errors.isNullOrEmpty() -> R.string.health_widget_subtitle_partial
                snapshot != null -> R.string.health_widget_subtitle
                else -> null
            }
        subtitle.text = subtitleRes?.let { a.getString(it) }
        statusRes =
            when {
                metrics.isNotEmpty() -> null
                loading && error == null -> R.string.health_widget_loading
                error == HealthWidgetError.MISSING -> R.string.health_widget_error_missing
                error == HealthWidgetError.TIMEOUT -> R.string.health_widget_error_timeout
                error != null -> R.string.health_widget_error_generic
                snapshot != null ->
                    if (!snapshot.errors.isNullOrEmpty()) R.string.health_widget_error_generic
                    else R.string.health_widget_empty
                else -> R.string.health_widget_loading
            }
        status.text = statusRes?.let { a.getString(it) }
        refresh.isEnabled = !loading
        refresh.alpha = if (loading) 0.45f else 1f
        icon.setImageDrawable(a.symbol("heart", energyAccent("heart"), 16f))
        val accents =
            mapOf(
                "steps" to energyAccent("steps"),
                "sleep" to energyAccent("sleep"),
                "heart" to energyAccent("heart"),
                "weight" to energyAccent("weight"),
                "energy" to energyAccent("energy"),
            )
        for (i in tiles.indices) {
            val metric = metrics.getOrNull(i)
            if (metric != null) {
                val labelRes =
                    when (metric.kind) {
                        "steps" -> R.string.health_widget_metric_steps
                        "sleep" -> R.string.health_widget_metric_sleep
                        "heart" -> R.string.health_widget_metric_heart
                        "weight" -> R.string.health_widget_metric_weight
                        else -> R.string.health_widget_metric_energy
                    }
                tiles[i].bind(
                    a,
                    metric.kind,
                    a.getString(labelRes),
                    metric.value,
                    accents[metric.kind] ?: m3.onSurfaceVariant,
                )
            } else {
                tiles[i].unbind()
            }
        }
        val summary =
            if (metrics.isNotEmpty()) {
                metrics.joinToString(", ") { m ->
                    val labelRes =
                        when (m.kind) {
                            "steps" -> R.string.health_widget_metric_steps
                            "sleep" -> R.string.health_widget_metric_sleep
                            "heart" -> R.string.health_widget_metric_heart
                            "weight" -> R.string.health_widget_metric_weight
                            else -> R.string.health_widget_metric_energy
                        }
                    "${a.getString(labelRes)} ${m.value}"
                }
            } else {
                statusRes?.let { a.getString(it) } ?: a.getString(R.string.health_widget_title)
            }
        contentDescription = a.getString(R.string.health_widget_desc, summary)
        requestLayout()
        invalidate()
    }

    private fun energyAccent(kind: String): Int =
        when (kind) {
            "steps" -> if (m3.dark) 0xFF6CB8FF.toInt() else 0xFF0A63D6.toInt()
            "energy" -> if (m3.dark) 0xFFFFB45E.toInt() else 0xFFB45309.toInt()
            "sleep" -> if (m3.dark) 0xFFB7A6FF.toInt() else 0xFF5B4BD6.toInt()
            "heart" -> if (m3.dark) 0xFFFF8FA8.toInt() else 0xFFC9184A.toInt()
            "weight" -> if (m3.dark) 0xFF5EEAD4.toInt() else 0xFF0F766E.toInt()
            else -> m3.onSurfaceVariant
        }

    private fun computeSpec(aw: Int, ah: Int): HealthWidgetSpec =
        healthWidgetSpec(aw / density, ah / density, metrics.size)

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        val h = MeasureSpec.getSize(heightSpec)
        val aw = (w - paddingLeft - paddingRight).coerceAtLeast(0)
        val ah = (h - paddingTop - paddingBottom).coerceAtLeast(0)
        val spec = computeSpec(aw, ah)
        layoutSpec = spec
        layoutHeaderH = (spec.headerHeightDp * density).roundToInt().coerceAtMost(ah)
        layoutIconSize = ((if (spec.headerHeightDp >= 40f) 18f else 14f) * density).roundToInt()
        layoutRefreshSize = min(layoutHeaderH, ((if (spec.headerHeightDp >= 40f) 36f else 34f) * density).roundToInt())
        layoutRefreshSize = layoutRefreshSize.coerceAtLeast(0)

        refresh.visibility = if (layoutRefreshSize > 0) View.VISIBLE else View.GONE
        if (refresh.visibility == View.VISIBLE) {
            refresh.measure(
                MeasureSpec.makeMeasureSpec(layoutRefreshSize, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(layoutRefreshSize, MeasureSpec.EXACTLY),
            )
        }
        icon.visibility = if (spec.showTitle && aw > 0) View.VISIBLE else View.GONE
        title.visibility = if (spec.showTitle && aw > 0) View.VISIBLE else View.GONE
        if (title.visibility == View.VISIBLE) {
            icon.measure(
                MeasureSpec.makeMeasureSpec(layoutIconSize, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(layoutIconSize, MeasureSpec.EXACTLY),
            )
            val textLeft = layoutIconSize + gap
            val textW = (aw - textLeft - layoutRefreshSize - gap).coerceAtLeast(0)
            title.measure(
                MeasureSpec.makeMeasureSpec(textW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(layoutHeaderH, MeasureSpec.AT_MOST),
            )
            val showSubtitle = spec.showSubtitle && subtitleRes != null && textW > 0 && layoutHeaderH > 0
            subtitle.visibility = if (showSubtitle) View.VISIBLE else View.GONE
            if (showSubtitle) {
                subtitle.measure(
                    MeasureSpec.makeMeasureSpec(textW, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(layoutHeaderH, MeasureSpec.AT_MOST),
                )
            }
        } else {
            subtitle.visibility = View.GONE
        }

        val showTiles = metrics.isNotEmpty() && spec.visibleCount > 0
        status.visibility = if (showTiles) View.GONE else View.VISIBLE
        val headerUsed = if (spec.showTitle && aw > 0) layoutHeaderH + gap else 0
        if (showTiles) {
            val cols = spec.columns.coerceAtLeast(1)
            val count = min(spec.visibleCount, metrics.size)
            val rows = ((count + cols - 1) / cols).coerceAtLeast(1)
            val tileAreaH = (ah - headerUsed).coerceAtLeast(0)
            val tileW = ((aw - gap * (cols - 1)) / cols).coerceAtLeast(0)
            val tileH = ((tileAreaH - gap * (rows - 1)) / rows).coerceAtLeast(0)
            for (i in tiles.indices) {
                val tile = tiles[i]
                if (i < count) {
                    tile.visibility = View.VISIBLE
                    tile.measure(
                        MeasureSpec.makeMeasureSpec(tileW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(tileH, MeasureSpec.EXACTLY),
                    )
                } else {
                    tile.visibility = View.GONE
                }
            }
        } else {
            tiles.forEach { it.visibility = View.GONE }
            status.measure(
                MeasureSpec.makeMeasureSpec(aw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((ah - headerUsed).coerceAtLeast(0), MeasureSpec.AT_MOST),
            )
        }
        setMeasuredDimension(w, h)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val spec = layoutSpec ?: return
        val left = paddingLeft
        val top = paddingTop
        val aw = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val ah = (height - paddingTop - paddingBottom).coerceAtLeast(0)

        val refreshW = if (refresh.visibility == View.VISIBLE) layoutRefreshSize else 0
        val refreshLeft = left + aw - refreshW
        if (refresh.visibility == View.VISIBLE) {
            val rh = refresh.measuredHeight
            val ry = top + (layoutHeaderH - rh) / 2
            refresh.layout(refreshLeft, ry, refreshLeft + refreshW, ry + rh)
        }
        if (title.visibility == View.VISIBLE) {
            val ih = icon.measuredHeight
            val iconTop = top + (layoutHeaderH - ih) / 2
            icon.layout(left, iconTop, left + layoutIconSize, iconTop + ih)
            val textLeft = left + layoutIconSize + gap
            val textW = (refreshLeft - gap - textLeft).coerceAtLeast(0)
            if (subtitle.visibility == View.VISIBLE) {
                val th = title.measuredHeight
                val sh = subtitle.measuredHeight
                val total = th + sh
                var y = top + ((layoutHeaderH - total) / 2).coerceAtLeast(0)
                title.layout(textLeft, y, textLeft + textW, y + th)
                y += th
                subtitle.layout(textLeft, y, textLeft + textW, y + sh)
            } else {
                val th = title.measuredHeight
                val y = top + (layoutHeaderH - th) / 2
                title.layout(textLeft, y, textLeft + textW, y + th)
            }
        }
        val headerUsed = if (title.visibility == View.VISIBLE) layoutHeaderH + gap else 0
        val bodyTop = top + headerUsed
        if (status.visibility == View.VISIBLE) {
            val sh = status.measuredHeight
            val sy = bodyTop + ((ah - headerUsed - sh) / 2).coerceAtLeast(0)
            status.layout(left, sy, left + aw, sy + sh)
            return
        }
        val cols = spec.columns.coerceAtLeast(1)
        val count = min(spec.visibleCount, metrics.size)
        val rows = ((count + cols - 1) / cols).coerceAtLeast(1)
        val tileAreaH = (ah - headerUsed).coerceAtLeast(0)
        val tileW = ((aw - gap * (cols - 1)) / cols).coerceAtLeast(0)
        val tileH = ((tileAreaH - gap * (rows - 1)) / rows).coerceAtLeast(0)
        for (i in 0 until count) {
            val col = i % cols
            val row = i / cols
            val x = left + col * (tileW + gap)
            val y = bodyTop + row * (tileH + gap)
            val tile = tiles[i]
            tile.layout(x, y, x + tileW, y + tileH)
        }
    }
}

/** One compact metric tile: an original code-drawn symbol, label and value, sized for short or tall cells. */
private class HealthTileView(private val a: MainActivity) : View(a) {
    private val density = resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    private val valuePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    private val rect = RectF()
    private var icon: Drawable? = null
    private var label = ""
    private var value = ""
    private var accent = a.m3.onSurfaceVariant

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun bind(a: MainActivity, kind: String, label: String, value: String, accent: Int) {
        this.label = label
        this.value = value
        this.accent = accent
        val iconName =
            when (kind) {
                "steps" -> "steps"
                "sleep" -> "bed"
                "heart" -> "heart"
                "weight" -> "person"
                else -> "flame"
            }
        icon = a.symbol(iconName, accent, 16f)
        invalidate()
    }

    fun unbind() {
        label = ""
        value = ""
        icon = null
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        if (label.isEmpty() && value.isEmpty()) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val dark = a.m3.dark
        val radius = min(11 * density, h / 2f)
        rect.set(0f, 0f, w, h)
        bgPaint.color = blend(a.m3.surfaceContainer, accent, if (dark) 0.20f else 0.11f)
        bgPaint.alpha = if (a.m3.glass) (if (dark) 78 else 120) else 255
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        labelPaint.color = a.m3.onSurfaceVariant
        valuePaint.color = a.m3.onSurface
        val compact = h / density < 35f
        val iconSize = (if (compact) 13f else 16f) * density
        val pad = (if (compact) 6f else 8f) * density
        val drawable = icon
        if (drawable != null) {
            val iy = ((h - iconSize) / 2f).roundToInt()
            drawable.setBounds(pad.roundToInt(), iy, (pad + iconSize).roundToInt(), iy + iconSize.roundToInt())
            drawable.draw(canvas)
        }
        if (compact) {
            labelPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9.5f, resources.displayMetrics)
            valuePaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12.5f, resources.displayMetrics)
            val vw = valuePaint.measureText(value)
            val valueX = w - pad - vw
            val vm = valuePaint.fontMetrics
            val baseline = h / 2f - (vm.ascent + vm.descent) / 2f
            canvas.drawText(value, valueX.coerceAtLeast(pad), baseline, valuePaint)
            val labelX = pad + iconSize + 4 * density
            val avail = valueX - 4 * density - labelX
            if (avail > 0f) {
                val shown = TextUtils.ellipsize(label, labelPaint, avail, TextUtils.TruncateAt.END).toString()
                canvas.drawText(shown, labelX, baseline, labelPaint)
            }
            return
        }
        labelPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10f, resources.displayMetrics)
        valuePaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15.5f, resources.displayMetrics)
        val textLeft = pad + iconSize + 5 * density
        val availW = (w - pad - textLeft).coerceAtLeast(0f)
        val lm = labelPaint.fontMetrics
        val vm = valuePaint.fontMetrics
        val labelH = lm.descent - lm.ascent
        val valueH = vm.descent - vm.ascent
        val lineGap = 1 * density
        val totalH = labelH + lineGap + valueH
        val top = ((h - totalH) / 2f).coerceAtLeast(0f)
        val shownLabel = TextUtils.ellipsize(label, labelPaint, availW, TextUtils.TruncateAt.END).toString()
        val shownValue = TextUtils.ellipsize(value, valuePaint, availW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(shownLabel, textLeft, top - lm.ascent, labelPaint)
        canvas.drawText(shownValue, textLeft, top + labelH + lineGap - vm.ascent, valuePaint)
    }
}
