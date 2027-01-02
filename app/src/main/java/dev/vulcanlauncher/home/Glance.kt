package dev.vulcanlauncher.home

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.InsetDrawable
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.CalendarContract
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import dev.vulcanlauncher.BadgeService
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.ui.glassFace
import dev.vulcanlauncher.ui.text
import java.util.Date

// The clock: a home item showing the time, date and one line of status (the glance).

/** Whether MiniPad Glass shows the large clock in its card for [glanceStyle] (theme/"clock" yes, "date" no). */
internal fun glassClockBig(glanceStyle: String): Boolean = glanceStyle != "date"

/** Height (dp) under which a glass clock card lays its content out in one horizontal row. */
internal const val CLOCK_CARD_COMPACT_DP = 112f

/** Whether a glass clock card [heightDp] tall should use the compact horizontal layout. */
internal fun clockCardCompact(heightDp: Float): Boolean = heightDp < CLOCK_CARD_COMPACT_DP

/**
 * The clock item's view. MiniPad Glass draws a static liquid-glass card (large clock/date + status) that adapts to
 * short one-row widgets; other looks keep the Appliance/printed treatment ("glanceStyle" picks the style). The big
 * clock grows with the item, like a clock widget. The date or clock opens the calendar or clock; the status line is
 * filled by [Glance.update]. A long-press anywhere on it is the item's own (move, resize, remove).
 */
fun MainActivity.clockView(): View = if (m3.glass) glassClockView() else plainClockView()

private fun MainActivity.plainClockView() =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.BOTTOM
        val big =
            when (looks.str("glanceStyle")) {
                "clock" -> true
                "date" -> false
                else -> m3.housing
            }
        tag = big
        val box = this
        // A part held is the box held: the box buzzes as Haptic feedback says, so the part doesn't as well.
        fun View.holdsBox() {
            isHapticFeedbackEnabled = false
            setOnLongClickListener { box.performLongClick() }
        }
        setPadding((16 * dp).toInt(), (4 * dp).toInt(), (16 * dp).toInt(), (4 * dp).toInt())
        val color = looks.color("labelColor")
        fun TextView.look() = apply { if (looks.on("labelShadow")) setShadowLayer(4 * dp, 0f, dp, 0x66000000) }
        val calendar = {
            runCatching {
                startActivity(
                    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            Unit
        }
        if (big) {
            addView(
                TextClock(context).apply {
                    format12Hour = "h:mm"
                    format24Hour = "HH:mm"
                    setAutoSizeTextTypeUniformWithConfiguration(20, 200, 2, android.util.TypedValue.COMPLEX_UNIT_SP)
                    gravity = Gravity.START or Gravity.BOTTOM
                    maxLines = 1
                    letterSpacing = -0.02f
                    includeFontPadding = false
                    setTextColor(color)
                    typeface = android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
                    look()
                    setOnClickListener {
                        runCatching {
                            startActivity(
                                Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                    holdsBox()
                },
                LinearLayout.LayoutParams(-1, 0, 1f),
            )
        }
        // Appliance: date and status on one printed legend line ("MON 19 OCT · CHARGED"); otherwise two lines.
        val legend = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        legend.addView(
            TextClock(context).apply {
                if (big) {
                    format12Hour = datePattern("EEEdMMM")
                    format24Hour = format12Hour
                    textSize = 13f
                    letterSpacing = 0.12f
                    isAllCaps = true
                    setPadding(0, (6 * dp).toInt(), 0, 0)
                } else {
                    format12Hour = datePattern("EEEEdMMMM")
                    format24Hour = format12Hour
                    textSize = 22f
                }
                maxLines = 1
                setTextColor(color)
                typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                look()
                setOnClickListener { calendar() }
                holdsBox()
            },
            LinearLayout.LayoutParams(-2, -2),
        )
        if (big) addView(legend, LinearLayout.LayoutParams(-2, -2))
        else addView(legend.getChildAt(0).also { legend.removeAllViews() })
        (if (big) legend else this).addView(
            TextView(context).apply {
                tag = "status"
                textSize = if (big) 13f else 15f
                if (big) {
                    letterSpacing = 0.12f
                    isAllCaps = true
                    typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                    setPadding(0, (6 * dp).toInt(), 0, 0)
                } else setPadding(0, (2 * dp).toInt(), 0, 0)
                setTextColor(if (big) color else color and 0xFFFFFF or 0xD9000000.toInt())
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                look()
                holdsBox()
            },
            LinearLayout.LayoutParams(-2, -2),
        )
    }

/**
 * MiniPad Glass clock: a static glass card with theme ink instead of wallpaper labels, and a compact horizontal mode.
 */
private fun MainActivity.glassClockView(): View {
    val big = glassClockBig(looks.str("glanceStyle"))
    val calendar = {
        runCatching {
            startActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }
    val clock =
        if (big)
            TextClock(this).apply {
                format12Hour = "h:mm"
                format24Hour = "HH:mm"
                setAutoSizeTextTypeUniformWithConfiguration(14, 200, 2, TypedValue.COMPLEX_UNIT_SP)
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                maxLines = 1
                letterSpacing = -0.02f
                includeFontPadding = false
                setTextColor(m3.onSurface)
                typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                setOnClickListener {
                    runCatching {
                        startActivity(
                            Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
            }
        else null
    val date =
        TextClock(this).apply {
            format12Hour = datePattern("EEEEdMMMM")
            format24Hour = format12Hour
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            setTextColor(if (big) m3.primary else m3.onSurface)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = if (big) 0.02f else 0f
            setOnClickListener { calendar() }
        }
    val status =
        TextView(this).apply {
            tag = "status"
            setTextColor(m3.onSurfaceVariant)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
        }
    val inset = (6 * dp).toInt()
    val padX = (16 * dp).toInt()
    val padY = (10 * dp).toInt()
    val card =
        GlassClockLayout(this, big, clock, date, status).apply {
            background =
                InsetDrawable(
                    glassFace(28 * dp, m3.dark, fillOpacity = 0.68f),
                    inset,
                    inset,
                    inset,
                    inset,
                )
            setPadding(inset + padX, inset + padY, inset + padX, inset + padY)
        }
    // A part held is the card held: the card buzzes as Haptic feedback says, so the part doesn't as well.
    fun View.holdsBox() {
        isHapticFeedbackEnabled = false
        setOnLongClickListener { card.performLongClick() }
    }
    clock?.holdsBox()
    date.holdsBox()
    status.holdsBox()
    card.tag = big
    return card
}

/**
 * Responsive body of the MiniPad Glass clock card. Tall cards stack the clock over its date/status legend; short
 * one-row widgets put the clock beside the date and status (or the date beside the status in date-only style). Pure
 * manual measure/layout keeps TextClock auto-sizing exact and avoids building two view trees for rotation/resize.
 */
private class GlassClockLayout(
    context: Context,
    val big: Boolean,
    private val clock: TextClock?,
    private val date: TextClock,
    val status: TextView,
) : ViewGroup(context) {
    private val density = resources.displayMetrics.density
    private val gap = (8 * density).toInt()
    private val lineGap = (2 * density).toInt()
    private var horizontal = false
    private var rawStatus: String? = null

    init {
        if (clock != null) addView(clock, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(date, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(status, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        applyTypography()
    }

    override fun generateDefaultLayoutParams(): LayoutParams =
        LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    fun setStatus(text: String?) {
        rawStatus = text
        status.visibility = if (text == null) View.GONE else View.VISIBLE
        applyStatusText()
        requestLayout()
    }

    private fun applyTypography() {
        date.textSize = if (big) 14f else if (horizontal) 22f else 30f
        date.gravity =
            if (horizontal && big) Gravity.END or Gravity.CENTER_VERTICAL else Gravity.START or Gravity.CENTER_VERTICAL
        date.letterSpacing = if (big) 0.02f else 0f
    }

    private fun applyStatusText() {
        val text = rawStatus
        status.textSize = if (horizontal) 12f else 13f
        status.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        status.text =
            when {
                text == null -> null
                big && !horizontal -> "· $text"
                else -> text
            }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        val h = MeasureSpec.getSize(heightSpec)
        val compact = clockCardCompact(h / density)
        if (compact != horizontal) {
            horizontal = compact
            applyTypography()
            applyStatusText()
        }
        val aw = (w - paddingLeft - paddingRight).coerceAtLeast(0)
        val ah = (h - paddingTop - paddingBottom).coerceAtLeast(0)
        if (horizontal) measureHorizontal(aw, ah) else measureVertical(aw, ah)
        setMeasuredDimension(w, h)
    }

    private fun measureHorizontal(aw: Int, ah: Int) {
        if (big && clock != null) {
            val maxColumn = (aw * 0.58f).toInt().coerceAtLeast(0)
            date.measure(
                MeasureSpec.makeMeasureSpec(maxColumn, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
            )
            val rightW = date.measuredWidth.coerceAtLeast(if (status.visibility != View.GONE) 1 else 0)
            // Natural status width decides the column; both views are then measured to that column.
            var statusW = 0
            if (status.visibility != View.GONE) {
                status.measure(
                    MeasureSpec.makeMeasureSpec(maxColumn, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
                )
                statusW = status.measuredWidth
            }
            val column = maxOf(rightW, statusW)
            date.measure(
                MeasureSpec.makeMeasureSpec(column, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
            )
            if (status.visibility != View.GONE) {
                status.measure(
                    MeasureSpec.makeMeasureSpec(column, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
                )
            }
            clock.measure(
                MeasureSpec.makeMeasureSpec((aw - column - gap).coerceAtLeast(0), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.EXACTLY),
            )
        } else {
            date.measure(
                MeasureSpec.makeMeasureSpec((aw * 0.68f).toInt().coerceAtLeast(0), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
            )
            if (status.visibility != View.GONE) {
                val remaining = (aw - date.measuredWidth - gap).coerceAtLeast(0)
                status.measure(
                    MeasureSpec.makeMeasureSpec(remaining, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
                )
            }
        }
    }

    private fun measureVertical(aw: Int, ah: Int) {
        if (big && clock != null) {
            val legendMax = if (status.visibility != View.GONE) (aw * 0.58f).toInt() else aw
            date.measure(
                MeasureSpec.makeMeasureSpec(legendMax.coerceAtLeast(0), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
            )
            if (status.visibility != View.GONE) {
                val remaining = (aw - date.measuredWidth - lineGap).coerceAtLeast(0)
                status.measure(
                    MeasureSpec.makeMeasureSpec(remaining, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
                )
            }
            val legendH = maxOf(date.measuredHeight, if (status.visibility != View.GONE) status.measuredHeight else 0)
            clock.measure(
                MeasureSpec.makeMeasureSpec(aw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((ah - legendH - lineGap).coerceAtLeast(0), MeasureSpec.EXACTLY),
            )
        } else {
            date.measure(
                MeasureSpec.makeMeasureSpec(aw, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
            )
            if (status.visibility != View.GONE) {
                status.measure(
                    MeasureSpec.makeMeasureSpec(aw, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(ah, MeasureSpec.AT_MOST),
                )
            }
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val left = paddingLeft
        val top = paddingTop
        val aw = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val ah = (height - paddingTop - paddingBottom).coerceAtLeast(0)
        if (horizontal) layoutHorizontal(left, top, aw, ah) else layoutVertical(left, top, aw, ah)
    }

    private fun layoutHorizontal(left: Int, top: Int, aw: Int, ah: Int) {
        if (big && clock != null) {
            val column =
                maxOf(
                    date.measuredWidth,
                    if (status.visibility != View.GONE) status.measuredWidth else 0,
                )
            val clockW = (aw - column - gap).coerceAtLeast(0)
            clock.layout(left, top, left + clockW, top + ah)
            val columnLeft = left + aw - column
            if (status.visibility == View.GONE) {
                val dy = top + (ah - date.measuredHeight) / 2
                date.layout(columnLeft, dy, columnLeft + column, dy + date.measuredHeight)
            } else {
                val total = date.measuredHeight + lineGap + status.measuredHeight
                val startY = top + ((ah - total) / 2).coerceAtLeast(0)
                date.layout(columnLeft, startY, columnLeft + column, startY + date.measuredHeight)
                val sy = startY + date.measuredHeight + lineGap
                status.layout(columnLeft, sy, columnLeft + column, sy + status.measuredHeight)
            }
            return
        }
        val dy = top + (ah - date.measuredHeight) / 2
        date.layout(left, dy, left + date.measuredWidth, dy + date.measuredHeight)
        if (status.visibility != View.GONE) {
            val sw = status.measuredWidth
            val sy = top + (ah - status.measuredHeight) / 2
            status.layout(left + aw - sw, sy, left + aw, sy + status.measuredHeight)
        }
    }

    private fun layoutVertical(left: Int, top: Int, aw: Int, ah: Int) {
        if (big && clock != null) {
            val legendH = maxOf(date.measuredHeight, if (status.visibility != View.GONE) status.measuredHeight else 0)
            val clockH = (ah - legendH - lineGap).coerceAtLeast(0)
            clock.layout(left, top, left + aw, top + clockH)
            val legendTop = top + ah - legendH
            val dy = legendTop + (legendH - date.measuredHeight) / 2
            date.layout(left, dy, left + date.measuredWidth, dy + date.measuredHeight)
            if (status.visibility != View.GONE) {
                val sx = left + date.measuredWidth + lineGap
                val sy = legendTop + (legendH - status.measuredHeight) / 2
                status.layout(sx, sy, sx + status.measuredWidth, sy + status.measuredHeight)
            }
            return
        }
        val total = date.measuredHeight + if (status.visibility != View.GONE) lineGap + status.measuredHeight else 0
        var y = top + (ah - total).coerceAtLeast(0)
        date.layout(left, y, left + date.measuredWidth, y + date.measuredHeight)
        y += date.measuredHeight + lineGap
        if (status.visibility != View.GONE)
            status.layout(left, y, left + status.measuredWidth, y + status.measuredHeight)
    }
}

/** The clock views on home, from [MainActivity.views]. */
val MainActivity.clocks
    get() = views.filterKeys { it.isClock }.values

/**
 * One worker for the glance line's lookups (a media-session and a calendar query), which are binder and provider calls.
 */
private val glanceWorker =
    java.util.concurrent
        .ThreadPoolExecutor(
            1,
            1,
            10L,
            java.util.concurrent.TimeUnit.SECONDS,
            java.util.concurrent.LinkedBlockingQueue(),
        ) { r ->
            Thread(r, "vulcan-glance").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
        }
        .apply { allowCoreThreadTimeOut(true) }

/** The clock's status line (the glance). Home keeps one, as `glance`. */
class Glance(private val a: MainActivity) {
    /** The last answer. */
    private var status: Pair<String, (() -> Unit)?>? = null

    /** The number of the latest lookup. */
    @Volatile private var asked = 0

    /**
     * Refreshes the glance status line: what's playing, else the next event today, else charging, else nothing. The
     * last answer is shown at once (a clock just rendered keeps its line), and the new one is looked up off the UI
     * thread.
     */
    fun update() {
        if (a.clocks.isEmpty()) return
        show(status)
        val mine = ++asked
        glanceWorker.execute {
            if (asked != mine) return@execute // a newer update is queued behind this one
            val s = runCatching { a.glanceStatus() }.getOrNull()
            a.runOnUiThread {
                if (asked == mine && !a.isDestroyed) {
                    status = s
                    show(s)
                }
            }
        }
    }

    private fun show(status: Pair<String, (() -> Unit)?>?) {
        val (text, tap) = status ?: (null to null)
        for (c in a.clocks) {
            if (c is GlassClockLayout) {
                c.setStatus(text)
                c.status.setOnClickListener(tap?.let { f -> View.OnClickListener { f() } })
                continue
            }
            val line = c.findViewWithTag<TextView>("status") ?: continue
            line.text = if (text != null && c.tag == true) " · $text" else text
            line.visibility = if (text == null) View.GONE else View.VISIBLE
            line.setOnClickListener(tap?.let { f -> View.OnClickListener { f() } })
        }
    }
}

private fun MainActivity.glanceStatus(): Pair<String, (() -> Unit)?>? {
    // Media sessions are readable only with notification access (the badge service).
    runCatching {
        getSystemService(MediaSessionManager::class.java)
            .getActiveSessions(ComponentName(this, BadgeService::class.java))
            .firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
    }
        .getOrNull()
        ?.let { c ->
            val md = c.metadata
            val what =
                listOfNotNull(
                        md?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE),
                        md?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST),
                    )
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifEmpty { getString(R.string.now_playing) }
            val action = c.sessionActivity
            return "♪  $what" to
                {
                    action?.let { runCatching { it.sendAllowed() } }
                    Unit
                }
        }
    if (granted(Manifest.permission.READ_CALENDAR))
        runCatching {
            val now = System.currentTimeMillis()
            val endOfDay =
                java.util.Calendar.getInstance()
                    .apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 23)
                        set(java.util.Calendar.MINUTE, 59)
                        set(java.util.Calendar.SECOND, 59)
                    }
                    .timeInMillis
            val uri =
                CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .also {
                        ContentUris.appendId(it, now)
                        ContentUris.appendId(it, endOfDay)
                    }
                    .build()
            contentResolver
                .query(
                    uri,
                    arrayOf(
                        CalendarContract.Instances.EVENT_ID,
                        CalendarContract.Instances.TITLE,
                        CalendarContract.Instances.BEGIN,
                    ),
                    "${CalendarContract.Instances.ALL_DAY}=0 AND ${CalendarContract.Instances.VISIBLE}=1 AND ${CalendarContract.Instances.SELF_ATTENDEE_STATUS}!=${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED} AND ${CalendarContract.Instances.END}>?",
                    arrayOf(now.toString()),
                    "${CalendarContract.Instances.BEGIN} ASC",
                )
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val id = c.getLong(0)
                        val at =
                            if (c.getLong(2) <= now) getString(R.string.now_now)
                            else android.text.format.DateFormat.getTimeFormat(this).format(Date(c.getLong(2)))
                        return "$at  ${c.getString(1) ?: ""}" to
                            {
                                runCatching {
                                    startActivity(
                                        Intent(
                                                Intent.ACTION_VIEW,
                                                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
                                            )
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                                Unit
                            }
                    }
                }
        }
    val b = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level =
        b.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) * 100 /
            maxOf(1, b.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100))
    return when (b.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)) {
        android.os.BatteryManager.BATTERY_STATUS_CHARGING -> getString(R.string.charging, level) to null
        android.os.BatteryManager.BATTERY_STATUS_FULL -> getString(R.string.charged) to null
        else -> null
    }
}
