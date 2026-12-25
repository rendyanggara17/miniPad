package dev.vulcanlauncher.home

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.CalendarContract
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import dev.vulcanlauncher.BadgeService
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.ui.text
import java.util.Date

// The clock: a home item showing the time, date and one line of status (the glance).

/** Tag on the MiniPad Glass clock card: its hold menu treats it as a big clock, without Appliance's " · " status. */
internal const val CLOCK_CARD_TAG = "clockCard"

/**
 * Whether the clock item shows its big face: the explicit style, or the theme's default (Appliance and MiniPad Glass;
 * other themes show the date only until "Big clock and date" is picked).
 */
internal fun clockIsBig(style: String, glass: Boolean, housing: Boolean): Boolean =
    when (style) {
        "clock" -> true
        "date" -> false
        else -> housing || glass
    }

/**
 * The clock item's view. Appliance: a large light clock over a printed legend (date · status); MiniPad Glass: the same
 * big clock and date in a static translucent card, with the status on its own line; otherwise the date over a status
 * line ("glanceStyle" picks either). The big clock grows with the item, like a clock widget. The date or clock opens
 * the calendar or clock; the status line is filled by [Glance.update]. A long-press anywhere on it is the item's own
 * (move, resize, remove).
 */
fun MainActivity.clockView() =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val big = clockIsBig(looks.str("glanceStyle"), m3.glass, m3.housing)
        val card = m3.glass && big
        gravity = if (card) Gravity.TOP else Gravity.BOTTOM
        tag = if (card) CLOCK_CARD_TAG else big
        val box = this
        // A part held is the box held: the box buzzes as Haptic feedback says, so the part doesn't as well.
        fun View.holdsBox() {
            isHapticFeedbackEnabled = false
            setOnLongClickListener { box.performLongClick() }
        }
        if (card) {
            val inset = (8 * dp).toInt()
            val radius = 28 * dp
            val fill =
                GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        if (m3.dark) intArrayOf(0xC71B232F.toInt(), 0xB5151B24.toInt())
                        else intArrayOf(0xD9FFFFFF.toInt(), 0xC7F4F7FB.toInt()),
                    )
                    .apply {
                        cornerRadius = radius
                        setStroke(maxOf(1, (dp / 2).toInt()), if (m3.dark) 0x2EFFFFFF else 0x1FFFFFFF)
                    }
            background = InsetDrawable(fill, inset, inset, inset, inset)
            clipToPadding = false
            setPadding(
                inset + (22 * dp).toInt(),
                inset + (14 * dp).toInt(),
                inset + (22 * dp).toInt(),
                inset + (14 * dp).toInt(),
            )
        } else setPadding((16 * dp).toInt(), (4 * dp).toInt(), (16 * dp).toInt(), (4 * dp).toInt())
        val color = if (card) m3.onSurface else looks.color("labelColor")
        val secondary = if (card) m3.onSurfaceVariant else color
        fun TextView.look() = apply {
            if (!card && looks.on("labelShadow")) setShadowLayer(4 * dp, 0f, dp, 0x66000000)
        }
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
                    background = null
                    format12Hour = "h:mm"
                    format24Hour = "HH:mm"
                    setAutoSizeTextTypeUniformWithConfiguration(20, 200, 2, android.util.TypedValue.COMPLEX_UNIT_SP)
                    gravity = if (card) Gravity.START or Gravity.TOP else Gravity.START or Gravity.BOTTOM
                    maxLines = 1
                    letterSpacing = if (card) -0.03f else -0.02f
                    includeFontPadding = false
                    setTextColor(color)
                    typeface = Typeface.create(if (card) "sans-serif" else "sans-serif-light", Typeface.NORMAL)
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
                    format12Hour = datePattern(if (card) "EEEEdMMMM" else "EEEdMMM")
                    format24Hour = format12Hour
                    textSize = if (card) 16f else 13f
                    if (card) setPadding(0, (2 * dp).toInt(), 0, 0)
                    else {
                        letterSpacing = 0.12f
                        isAllCaps = true
                        setPadding(0, (6 * dp).toInt(), 0, 0)
                    }
                } else {
                    format12Hour = datePattern("EEEEdMMMM")
                    format24Hour = format12Hour
                    textSize = 22f
                }
                maxLines = 1
                setTextColor(color)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                look()
                setOnClickListener { calendar() }
                holdsBox()
            },
            LinearLayout.LayoutParams(-2, -2),
        )
        if (big) addView(legend, LinearLayout.LayoutParams(-2, -2))
        else addView(legend.getChildAt(0).also { legend.removeAllViews() })
        (if (big && !card) legend else this).addView(
            TextView(context).apply {
                tag = "status"
                textSize = if (big) 13f else 15f
                if (big && !card) {
                    letterSpacing = 0.12f
                    isAllCaps = true
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(0, (6 * dp).toInt(), 0, 0)
                } else if (card) {
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                    setPadding(0, (2 * dp).toInt(), 0, 0)
                } else setPadding(0, (2 * dp).toInt(), 0, 0)
                setTextColor(if (card) secondary else if (big) color else color and 0xFFFFFF or 0xD9000000.toInt())
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                look()
                holdsBox()
            },
            LinearLayout.LayoutParams(-2, -2),
        )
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
