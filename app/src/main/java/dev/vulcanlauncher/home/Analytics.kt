package dev.vulcanlauncher.home

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.analytics.AppUsage
import dev.vulcanlauncher.analytics.UsageCategory
import dev.vulcanlauncher.analytics.aggregateHourlyUsage
import dev.vulcanlauncher.analytics.aggregateUsage
import dev.vulcanlauncher.analytics.hasUsageAccess
import dev.vulcanlauncher.analytics.readUsageEvents
import dev.vulcanlauncher.analytics.usageCategoryOf
import dev.vulcanlauncher.analytics.weekStarts
import dev.vulcanlauncher.model.App
import dev.vulcanlauncher.ui.Palette
import dev.vulcanlauncher.ui.blend
import dev.vulcanlauncher.ui.cardFace
import dev.vulcanlauncher.ui.glassSheet
import dev.vulcanlauncher.ui.iconButton
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import dev.vulcanlauncher.ui.tonalButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

// Screen Time: an iPadOS/iOS-style App Analytics panel reached by swiping left past the last home page (or through
// any remapped gesture). Everything is local and calculated only when the panel opens or resumes; it never runs in
// the background. Usage Access is opt-in through Android's special-access screen.

/** The two ranges the panel shows: today's hourly breakdown, or the last seven days. */
internal enum class AnalyticsRange {
    TODAY,
    WEEK,
}

/** Opens Screen Time from a gesture or action, sliding in from the right. */
fun MainActivity.showAnalytics(slide: Boolean = true) {
    drawerOrNull?.hide(animate = false)
    val panel = AnalyticsPanel(this, m3)
    showOverlay(
        Overlay(OverlayKind.ANALYTICS, panel, exit = { done -> panel.exitOut(done) }) {
            chrome.setAnalyticsProgress(0f)
        },
    )
    panel.progress = 0f
    if (slide) panel.settle(true)
}

/**
 * Swipe left past home's last page: Screen Time follows the finger in from the right edge. [px] is how far it has been
 * pulled; on [end] it opens when flung left or released past a quarter of the width without a fling back.
 */
fun MainActivity.pullAnalytics(px: Float, vx: Float, end: Boolean): Boolean {
    val panel =
        overlay?.view as? AnalyticsPanel
            ?: if (end) return true
            else {
                showAnalytics(slide = false)
                overlay!!.view as AnalyticsPanel
            }
    val w = maxOf(1, root.width).toFloat()
    val fling = 500 * dp
    if (!end) panel.progress = minOf(1f, px / w) else panel.settle(vx < -fling || vx < fling && px > w / 4)
    return true
}

/**
 * The Screen Time page; [m3] is its palette. A rightward swipe anywhere (even over the scrolling content) drags the
 * page off to the right, home sharpening behind it; let go past a third of the width, or fling, and it closes,
 * otherwise it springs back.
 */
@SuppressLint("ViewConstructor")
class AnalyticsPanel(private val a: MainActivity, val m3: Palette) : FrameLayout(a) {
    private var anim: android.animation.ValueAnimator? = null
    private var settlingOpen = false

    /** Today's hourly view (default) or the last seven days; kept while the panel is open. */
    internal var range = AnalyticsRange.TODAY

    init {
        isClickable = true
        render()
    }

    /** Rebuilds the panel's contents (on first show and when home resumes, e.g. back from Usage access settings). */
    fun refresh() = render()

    private fun render() = a.fillAnalytics(this, m3)

    val isClosing
        get() = anim != null && !settlingOpen

    /** 0: off to the right, 1: open. Home sinks back, shifts a little left and fades out with it while attached. */
    var progress = 1f
        set(p) {
            field = p
            translationX = (1f - p) * a.root.width
            if (a.overlay?.view === this) a.chrome.setAnalyticsProgress(p)
        }

    /** Animates to open or closed (then removes the page). */
    fun settle(open: Boolean) {
        anim?.cancel()
        settlingOpen = open
        val alive = a.lifetime.token()
        anim =
            android.animation.ValueAnimator.ofFloat(progress, if (open) 1f else 0f).apply {
                duration = (120 + 200 * kotlin.math.abs((if (open) 1f else 0f) - progress)).toLong()
                interpolator = dev.vulcanlauncher.drawer.EASE
                addUpdateListener { if (alive()) progress = it.animatedValue as Float }
                addListener(
                    object : android.animation.AnimatorListenerAdapter() {
                        var cancelled = false

                        override fun onAnimationCancel(animation: android.animation.Animator) {
                            cancelled = true
                            if (anim === animation) {
                                anim = null
                                settlingOpen = false
                            }
                        }

                        override fun onAnimationEnd(animation: android.animation.Animator) {
                            if (anim === animation) {
                                anim = null
                                settlingOpen = false
                            }
                            if (cancelled || !alive()) return
                            if (!open && a.overlay?.view === this@AnalyticsPanel) a.closeOverlay(animate = false)
                        }
                    },
                )
                start()
            }
    }

    /** Slides this detached panel off to the right in the root overlay without writing back to home surfaces. */
    fun exitOut(done: () -> Unit) {
        anim?.cancel()
        settlingOpen = false
        if (progress <= 0f) {
            done()
            return
        }
        val alive = a.lifetime.token()
        var finished = false
        fun finish() {
            if (!finished) {
                finished = true
                done()
            }
        }
        anim =
            android.animation.ValueAnimator.ofFloat(progress, 0f).apply {
                duration = (120 + 200 * kotlin.math.abs(progress)).toLong()
                interpolator = dev.vulcanlauncher.drawer.EASE
                addUpdateListener {
                    if (!alive()) return@addUpdateListener
                    val p = it.animatedValue as Float
                    translationX = (1f - p) * a.root.width
                }
                addListener(
                    object : android.animation.AnimatorListenerAdapter() {
                        override fun onAnimationCancel(animation: android.animation.Animator) {
                            if (anim === animation) anim = null
                            finish()
                        }

                        override fun onAnimationEnd(animation: android.animation.Animator) {
                            if (anim === animation) anim = null
                            finish()
                        }
                    },
                )
                start()
            }
    }

    private val slop = android.view.ViewConfiguration.get(a).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var velocity: android.view.VelocityTracker? = null
    private var dragStart = 1f

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        velocity?.recycle()
        velocity = null
        super.onDetachedFromWindow()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX
                downY = ev.rawY
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downX
                if (dx > slop && dx > 2 * kotlin.math.abs(ev.rawY - downY)) {
                    anim?.cancel()
                    parent?.requestDisallowInterceptTouchEvent(true)
                    downX = ev.rawX // follow from here, without jumping the slop
                    dragStart = progress
                    velocity = android.view.VelocityTracker.obtain()
                    return true
                }
            }
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        val v = velocity ?: return super.onTouchEvent(ev)
        v.addMovement(ev)
        val x = ev.rawX - downX
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> progress = (dragStart - x / maxOf(1, width)).coerceIn(0f, 1f)
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                v.computeCurrentVelocity(1000)
                val fling = 1000 * a.dp
                val close =
                    ev.actionMasked == MotionEvent.ACTION_UP &&
                        (v.xVelocity > fling || v.xVelocity > -fling && x > width / 3f)
                v.recycle()
                velocity = null
                settle(!close)
            }
        }
        return true
    }
}

private fun MainActivity.fillAnalytics(panel: AnalyticsPanel, m3: Palette) {
    panel.removeAllViews()
    panel.background =
        if (m3.glass) glassSheet(m3.dark, tint = m3.surface.takeIf { "surface" in m3.ov }, fillOpacity = 0.8f)
        else android.graphics.drawable.ColorDrawable(m3.surface and 0xFFFFFF or 0xF5000000.toInt())
    val pad = (16 * dp).toInt()
    val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val header =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, insets.top + (10 * dp).toInt(), pad / 2, (8 * dp).toInt())
        }
    val title = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    title.addView(text(getString(R.string.analytics_title), 28f, m3.onSurface, medium = true))
    title.addView(
        text(
            getString(if (panel.range == AnalyticsRange.TODAY) R.string.analytics_today else R.string.analytics_week),
            14f,
            m3.onSurfaceVariant,
        ),
    )
    header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
    header.addView(iconButton("close", getString(R.string.analytics_close), m3.onSurfaceVariant) { closeOverlay() })
    column.addView(header)
    val scroll = ScrollView(this).apply { isFillViewport = true }
    val list =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, (4 * dp).toInt(), pad, insets.bottom + pad)
        }
    scroll.addView(list)
    column.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    panel.addView(column, FrameLayout.LayoutParams(-1, -1))

    if (!hasUsageAccess()) {
        analyticsMessage(
            list,
            m3,
            "chart",
            getString(R.string.analytics_no_access_title),
            getString(R.string.analytics_no_access_info),
            getString(R.string.analytics_open_usage_access),
        ) {
            openUsageAccessSettings()
        }
        addAnalyticsPrivacyNote(list, m3)
        return
    }

    val now = System.currentTimeMillis()
    val days = weekStarts(now, 7)
    val events = readUsageEvents(days.first() - 86_400_000L, now)
    val usage = aggregateUsage(events, days, now)
    val own = android.os.Process.myUserHandle()
    val byPkg = HashMap<String, App>()
    for (app in repo.apps.values) {
        val existing = byPkg[app.pkg]
        if (existing == null || existing.info.user != own && app.info.user == own) byPkg[app.pkg] = app
    }
    val rows = usage.mapNotNull { u -> byPkg[u.packageName]?.let { it to u } }
    if (rows.isEmpty()) {
        analyticsMessage(
            list,
            m3,
            "chart",
            getString(R.string.analytics_empty_title),
            getString(R.string.analytics_empty_info),
        )
        addAnalyticsPrivacyNote(list, m3)
        return
    }

    list.addView(
        analyticsRangeToggle(panel, m3),
        LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad * 3 / 4 },
    )

    val isToday = panel.range == AnalyticsRange.TODAY
    val categoryByPkg = HashMap<String, UsageCategory>()
    for ((app, _) in rows) categoryByPkg[app.pkg] = usageCategoryOf(app)
    val hourlyByCategory = aggregateHourlyUsage(events, days.last(), now, categoryOf = { pkg -> categoryByPkg[pkg] })
    val todayRows =
        rows
            .filter { it.second.todayMs > 0L }
            .sortedWith(compareByDescending<Pair<App, AppUsage>> { it.second.todayMs }.thenBy { it.first.pkg })

    val dailyTotals = LongArray(days.size)
    for ((_, u) in rows) {
        for (i in days.indices) dailyTotals[i] += u.dailyMs.getOrElse(i) { 0L }
    }
    val weekTotal = dailyTotals.sum()
    val todayTotal = dailyTotals.lastOrNull() ?: 0L

    if (isToday) {
        val summary = analyticsCard(m3, pad)
        summary.addView(text(getString(R.string.analytics_today), 14f, m3.primary, medium = true))
        summary.addView(bigUsageText(formatUsage(todayTotal), m3))
        if (todayTotal <= 0L) {
            summary.addView(
                text(getString(R.string.analytics_today_empty), 14f, m3.onSurfaceVariant).apply {
                    setPadding(0, (4 * dp).toInt(), 0, (2 * dp).toInt())
                },
            )
        } else {
            val categories = hourlyCategoryTotals(hourlyByCategory)
            val chartBuckets: List<LongArray>
            val legendEntries: List<AnalyticsSeries>
            if (categories.any { it.first != UsageCategory.OTHER }) {
                chartBuckets = hourlyByCategory
                legendEntries = categories.map {
                    AnalyticsSeries(categoryLabel(it.first), seriesColor(it.first.ordinal, m3.dark), it.second)
                }
            } else {
                // HarmonyOS apps usually leave ApplicationInfo.category undefined, so the hourly chart falls back to
                // the day's most-used apps (top four plus Other) instead of showing every bar as plain Other.
                val top = todayRows.take(4)
                val rest = todayRows.drop(4)
                val groupByPkg = HashMap<String, Int>()
                top.forEachIndexed { index, pair -> groupByPkg[pair.first.pkg] = index }
                val otherIndex = top.size
                val hasOther = rest.isNotEmpty()
                val usagePkgs = HashSet<String>().apply { for ((app, _) in rows) add(app.pkg) }
                chartBuckets =
                    aggregateHourlyUsage(
                        events,
                        days.last(),
                        now,
                        top.size + if (hasOther) 1 else 0,
                        { pkg ->
                            if (pkg !in usagePkgs) null else groupByPkg[pkg] ?: if (hasOther) otherIndex else null
                        },
                    )
                legendEntries =
                    ArrayList<AnalyticsSeries>().apply {
                        top.forEachIndexed { index, pair ->
                            add(
                                AnalyticsSeries(
                                    repo.label(pair.first),
                                    seriesColor(index, m3.dark),
                                    pair.second.todayMs,
                                ),
                            )
                        }
                        if (hasOther)
                            add(
                                AnalyticsSeries(
                                    getString(R.string.analytics_cat_other),
                                    seriesColor(otherIndex, m3.dark),
                                    rest.sumOf { it.second.todayMs },
                                ),
                            )
                    }
            }
            summary.addView(
                HourlyChartView(this, chartBuckets, m3),
                LinearLayout.LayoutParams(-1, (156 * dp).toInt()).apply { topMargin = pad * 3 / 4 },
            )
            if (legendEntries.isNotEmpty())
                summary.addView(
                    categoryLegend(legendEntries, m3),
                    LinearLayout.LayoutParams(-1, -2).apply { topMargin = pad },
                )
        }
        list.addView(summary)
    } else {
        // Overview: the week's total and a small seven-day bar chart, as Screen Time leads with.
        val summary = analyticsCard(m3, pad)
        summary.addView(text(getString(R.string.analytics_week_total), 14f, m3.primary, medium = true))
        summary.addView(
            bigUsageText(formatUsage(weekTotal), m3).apply { setPadding(0, (2 * dp).toInt(), 0, (10 * dp).toInt()) },
        )
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun stat(label: String, value: String) =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(text(label, 12f, m3.onSurfaceVariant))
                addView(text(value, 16f, m3.onSurface, medium = true))
            }
        stats.addView(stat(getString(R.string.analytics_today), formatUsage(todayTotal)))
        stats.addView(stat(getString(R.string.analytics_daily_average), formatUsage(weekTotal / days.size)))
        summary.addView(stats)

        val chartHeight = (92 * dp).toInt()
        val maxDay = maxOf(1L, dailyTotals.maxOrNull() ?: 1L)
        val chart = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val otherBar = blend(m3.primary, m3.surfaceContainer, 0.45f)
        for (i in days.indices) {
            val total = dailyTotals[i]
            val today = i == days.lastIndex
            val barColor =
                when {
                    total <= 0L -> m3.outlineVariant
                    today -> m3.primary
                    else -> otherBar
                }
            val height =
                if (total <= 0L) (4 * dp).roundToInt()
                else maxOf((6 * dp).roundToInt(), (chartHeight * total / maxDay).toInt())
            val dayColumn =
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    contentDescription =
                        getString(R.string.analytics_day_usage, dayFormat.format(Date(days[i])), formatUsage(total))
                }
            val barArea = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, chartHeight) }
            barArea.addView(
                View(this).apply { background = rounded(barColor, 9 * dp) },
                FrameLayout.LayoutParams((18 * dp).toInt(), height, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL),
            )
            dayColumn.addView(barArea)
            dayColumn.addView(
                text(
                        dayFormat.format(Date(days[i])),
                        12f,
                        if (today) m3.primary else m3.onSurfaceVariant,
                        medium = today,
                    )
                    .apply {
                        gravity = Gravity.CENTER
                        setPadding(0, (6 * dp).toInt(), 0, 0)
                    },
            )
            chart.addView(dayColumn)
        }
        summary.addView(chart, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (pad + pad / 2) })
        val categories = weeklyCategoryTotals(rows, categoryByPkg)
        if (categories.any { it.first != UsageCategory.OTHER }) {
            val entries = categories.map {
                AnalyticsSeries(categoryLabel(it.first), seriesColor(it.first.ordinal, m3.dark), it.second)
            }
            summary.addView(
                categoryLegend(entries, m3),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = pad + pad / 4 },
            )
        }
        list.addView(summary)
    }

    val shownRows = if (isToday) todayRows else rows
    if (shownRows.isNotEmpty()) {
        val appCard =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardFace(24 * dp, m3)
                layoutParams = LinearLayout.LayoutParams(-1, -2)
                setPadding((8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
            }
        // Two apps per row, icon beside name + time, as in iOS's Screen Time widget.
        shownRows.chunked(2).forEach { pair ->
            val gridRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (app, appUsage) ->
                gridRow.addView(appUsageRow(app, appUsage, isToday, m3), LinearLayout.LayoutParams(0, -2, 1f))
            }
            if (pair.size == 1) gridRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            appCard.addView(gridRow, LinearLayout.LayoutParams(-1, -2))
        }
        list.addView(appCard)
    }
    addAnalyticsPrivacyNote(list, m3)
}

private fun MainActivity.analyticsCard(m3: Palette, pad: Int) =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardFace(24 * dp, m3)
        setPadding(pad + pad / 2, pad + pad / 2, pad + pad / 2, pad + pad / 2)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad * 3 / 4 }
    }

private fun MainActivity.analyticsRangeToggle(panel: AnalyticsPanel, m3: Palette): View {
    val track = if (m3.glass) blend(m3.surfaceContainer, m3.onSurface, 0.06f) else m3.surfaceHighest
    val row =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(track, 20 * dp)
            setPadding((3 * dp).toInt(), (3 * dp).toInt(), (3 * dp).toInt(), (3 * dp).toInt())
        }
    fun tab(label: String, range: AnalyticsRange) {
        val selected = panel.range == range
        val view =
            text(label, 14f, if (selected) m3.onPrimaryContainer else m3.onSurfaceVariant, medium = selected).apply {
                gravity = Gravity.CENTER
                isSelected = selected
                background =
                    if (selected) pressable(rounded(m3.primaryContainer, 17 * dp), 17 * dp, m3.onPrimaryContainer)
                    else pressable(null, 17 * dp, m3.onSurface)
                setOnClickListener {
                    if (panel.range != range) {
                        panel.range = range
                        panel.post { panel.refresh() }
                    }
                }
            }
        row.addView(view, LinearLayout.LayoutParams(0, (38 * dp).toInt(), 1f))
    }
    tab(getString(R.string.analytics_tab_today), AnalyticsRange.TODAY)
    tab(getString(R.string.analytics_tab_week), AnalyticsRange.WEEK)
    return row
}

private fun MainActivity.bigUsageText(value: String, m3: Palette) =
    text(value, 42f, m3.onSurface).apply {
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
    }

private fun hourlyCategoryTotals(hourly: List<LongArray>): List<Pair<UsageCategory, Long>> =
    UsageCategory.entries
        .map { cat -> cat to hourly.sumOf { it[cat.ordinal] } }
        .filter { it.second > 0L }
        .sortedWith(compareByDescending<Pair<UsageCategory, Long>> { it.second }.thenBy { it.first.ordinal })

private fun weeklyCategoryTotals(
    rows: List<Pair<App, AppUsage>>,
    categoryByPkg: Map<String, UsageCategory>,
): List<Pair<UsageCategory, Long>> =
    UsageCategory.entries
        .map { cat ->
            cat to rows.filter { categoryByPkg[it.first.pkg] == cat }.sumOf { it.second.weekMs }
        }
        .filter { it.second > 0L }
        .sortedWith(compareByDescending<Pair<UsageCategory, Long>> { it.second }.thenBy { it.first.ordinal })

/** One legend entry: a category or fallback app name, its series colour and its foreground time. */
private data class AnalyticsSeries(val label: String, val color: Int, val ms: Long)

private fun MainActivity.categoryLegend(
    totals: List<AnalyticsSeries>,
    m3: Palette,
): View {
    val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    totals.chunked(3).forEachIndexed { rowIndex, chunk ->
        val row =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams =
                    LinearLayout.LayoutParams(-1, -2).apply {
                        if (rowIndex > 0) topMargin = (12 * dp).toInt()
                    }
            }
        chunk.forEach { entry ->
            val item =
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                }
            item.addView(
                text(entry.label, 13f, entry.color, medium = true).apply {
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                },
            )
            item.addView(
                text(formatUsage(entry.ms), 16f, m3.onSurface).apply {
                    setPadding(0, (2 * dp).toInt(), 0, 0)
                },
            )
            row.addView(item)
        }
        repeat(3 - chunk.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
        column.addView(row)
    }
    return column
}

private fun MainActivity.categoryLabel(category: UsageCategory): String =
    getString(
        when (category) {
            UsageCategory.PRODUCTIVITY_FINANCE -> R.string.analytics_cat_productivity
            UsageCategory.SOCIAL -> R.string.analytics_cat_social
            UsageCategory.ENTERTAINMENT -> R.string.analytics_cat_entertainment
            UsageCategory.GAMES -> R.string.analytics_cat_games
            UsageCategory.UTILITIES -> R.string.analytics_cat_utilities
            UsageCategory.OTHER -> R.string.analytics_cat_other
        },
    )

/**
 * Original flat iOS-inspired series colours in the same order as [UsageCategory] (also used for the app fallback),
 * brightened for dark glass and darkened for light cards.
 */
private fun seriesColor(index: Int, dark: Boolean): Int =
    when (index) {
        0 -> if (dark) 0xFF5AA9FF.toInt() else 0xFF0A66C2.toInt()
        1 -> if (dark) 0xFF40C8C6.toInt() else 0xFF007A78.toInt()
        2 -> if (dark) 0xFFFF9F0A.toInt() else 0xFFB45F00.toInt()
        3 -> if (dark) 0xFFBF5AF2.toInt() else 0xFF8944AB.toInt()
        4 -> if (dark) 0xFFFFD60A.toInt() else 0xFF7A5B00.toInt()
        else -> if (dark) 0xFF9A9AA0.toInt() else 0xFF5F5F66.toInt()
    }

private val AXIS_STEPS_MINUTES = longArrayOf(5, 10, 15, 30, 60, 90, 120, 180, 240, 360, 480, 720, 1080, 1440)

private fun axisCeiling(ms: Long): Long {
    val minutes = maxOf(1L, (ms + 59_999L) / 60_000L)
    for (step in AXIS_STEPS_MINUTES) if (minutes <= step) return step * 60_000L
    return ((minutes + 59L) / 60L) * 3_600_000L
}

private fun MainActivity.formatAxisDuration(ms: Long): String {
    val minutes = (ms / 60_000L).coerceAtLeast(0L)
    return when {
        minutes == 0L -> "0"
        minutes < 180L -> "${minutes}m"
        minutes % 60L == 0L -> "${minutes / 60L}h"
        else -> "${minutes / 60L}h${minutes % 60L}m"
    }
}

/** 24 stacked hourly bars with dotted grid lines and a compact right-hand axis, drawn in code without animation. */
private class HourlyChartView(
    private val a: MainActivity,
    hourlyBuckets: List<LongArray>,
    private val m3: Palette,
) : View(a) {
    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity
    private val buckets = hourlyBuckets
    private val hourTotals = LongArray(24) { hourlyBuckets[it].sum() }
    private val axisMaxMs = axisCeiling(hourTotals.maxOrNull() ?: 0L)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1f, density * 0.75f)
            color = m3.outlineVariant
            pathEffect = DashPathEffect(floatArrayOf(3 * density, 3 * density), 0f)
        }
    private val labelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = m3.onSurfaceVariant
            textSize = 11f * scaledDensity
        }
    private val barColors = (0 until (hourlyBuckets.firstOrNull()?.size ?: 0)).map { seriesColor(it, m3.dark) }
    private val path = Path()
    private val rect = RectF()

    init {
        contentDescription = a.getString(R.string.analytics_hourly_summary, a.formatUsage(hourTotals.sum()))
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val labelW = 36f * density
        val labelH = 18f * density
        val chartLeft = 2f * density
        val chartRight = w - labelW
        val chartTop = 4f * density
        val chartBottom = h - labelH
        val chartH = chartBottom - chartTop
        if (chartH <= 0f || chartRight <= chartLeft) return

        labelPaint.textAlign = Paint.Align.LEFT
        // Five evenly spaced dotted lines: baseline, quarters, half and top. Quarter lines (such as 15m and 45m
        // on a 60m scale) are lighter and carry no label, keeping the axis to 0 / half / max.
        for (i in 0..4) {
            val frac = i / 4f
            val y = chartBottom - chartH * frac
            linePaint.alpha = if (i == 0) 0x80 else if (i % 2 == 0) 0x55 else 0x33
            canvas.drawLine(chartLeft, y, chartRight, y, linePaint)
            if (i % 2 == 0) {
                val valueMs = (axisMaxMs * frac).toLong()
                val baseline = (y + labelPaint.textSize * 0.35f).coerceIn(labelPaint.textSize, h - 2 * density)
                canvas.drawText(a.formatAxisDuration(valueMs), chartRight + 6f * density, baseline, labelPaint)
            }
        }
        labelPaint.textAlign = Paint.Align.CENTER
        val slot = (chartRight - chartLeft) / 24f
        for (hour in intArrayOf(0, 6, 12, 18)) {
            val cx = chartLeft + slot * (hour + 0.5f)
            canvas.drawText(String.format(Locale.US, "%02d", hour), cx, h - 3f * density, labelPaint)
        }
        val barW = (slot * 0.48f).coerceAtLeast(2f * density)
        val radius = min(barW / 2f, 2.5f * density)
        for (hour in 0..23) {
            val total = hourTotals[hour]
            if (total <= 0L) continue
            val cx = chartLeft + slot * (hour + 0.5f)
            val left = cx - barW / 2f
            val right = cx + barW / 2f
            val barH = chartH * (total.toFloat() / axisMaxMs.toFloat())
            val bottom = chartBottom
            val topY = bottom - barH
            path.reset()
            rect.set(left, topY, right, bottom)
            path.addRoundRect(rect, radius, radius, Path.Direction.CW)
            val save = canvas.save()
            canvas.clipPath(path)
            var y = bottom
            for (c in buckets[hour].indices) {
                val ms = buckets[hour][c]
                if (ms <= 0L) continue
                val segH = barH * (ms.toFloat() / total.toFloat())
                barPaint.color = barColors[c]
                canvas.drawRect(left, y - segH, right, y, barPaint)
                y -= segH
            }
            canvas.restoreToCount(save)
        }
    }
}

private fun MainActivity.appUsageRow(app: App, usage: AppUsage, today: Boolean, m3: Palette): View {
    val row =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
            contentDescription =
                if (today) getString(R.string.analytics_app_today_summary, repo.label(app), formatUsage(usage.todayMs))
                else
                    getString(
                        R.string.analytics_app_summary,
                        repo.label(app),
                        formatUsage(usage.weekMs),
                        formatUsage(usage.todayMs),
                    )
        }
    val iconSize = (40 * dp).toInt()
    val icon =
        ImageView(this).apply {
            setImageDrawable(repo.icon(app))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
    row.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize).apply { marginEnd = (10 * dp).toInt() })

    val textColumn =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
    textColumn.addView(
        text(repo.label(app), 15f, m3.onSurface, medium = true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        },
    )
    textColumn.addView(
        text(formatUsage(if (today) usage.todayMs else usage.weekMs), 13f, m3.onSurfaceVariant).apply {
            setPadding(0, (2 * dp).toInt(), 0, 0)
        },
    )
    row.addView(textColumn)
    return row
}

private fun MainActivity.formatUsage(ms: Long): String {
    val totalMin = ms / 60_000L
    if (totalMin <= 0L) return getString(if (ms > 0L) R.string.analytics_under_min else R.string.analytics_zero)
    val hours = totalMin / 60
    val minutes = totalMin % 60
    return when {
        hours > 0 && minutes > 0 -> getString(R.string.analytics_duration_hm, hours, minutes)
        hours > 0 -> getString(R.string.analytics_duration_h, hours)
        else -> getString(R.string.analytics_duration_m, minutes)
    }
}

private fun MainActivity.analyticsMessage(
    list: LinearLayout,
    m3: Palette,
    iconName: String,
    title: String,
    info: String,
    buttonLabel: String? = null,
    onButton: (() -> Unit)? = null,
) {
    val pad = (16 * dp).toInt()
    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardFace(24 * dp, m3)
            setPadding(pad + pad / 2, pad + pad / 2, pad + pad / 2, pad + pad / 2)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad * 3 / 4 }
        }
    val iconSize = (56 * dp).toInt()
    card.addView(
        ImageView(this).apply {
            setImageDrawable(symbol(iconName, m3.onPrimaryContainer, 28f))
            scaleType = ImageView.ScaleType.CENTER
            background = rounded(m3.primaryContainer, 16 * dp)
        },
        LinearLayout.LayoutParams(iconSize, iconSize),
    )
    card.addView(
        text(title, 20f, m3.onSurface, medium = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, (14 * dp).toInt(), 0, (6 * dp).toInt())
        },
    )
    card.addView(text(info, 14f, m3.onSurfaceVariant).apply { gravity = Gravity.CENTER })
    if (buttonLabel != null && onButton != null)
        card.addView(
            tonalButton(buttonLabel, m3, onButton),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = (16 * dp).toInt() },
        )
    list.addView(card)
}

private fun MainActivity.addAnalyticsPrivacyNote(list: LinearLayout, m3: Palette) {
    list.addView(
        text(getString(R.string.analytics_privacy_note), 13f, m3.onSurfaceVariant).apply {
            setPadding((8 * dp).toInt(), (4 * dp).toInt(), (8 * dp).toInt(), 0)
        },
    )
}

private fun MainActivity.openUsageAccessSettings() {
    runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        .onFailure { toast(R.string.analytics_usage_settings_failed) }
}
