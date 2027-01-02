package dev.vulcanlauncher.home

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Color
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import dev.vulcanlauncher.BadgeService
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.SCREEN_SHARE
import dev.vulcanlauncher.drawer.EASE
import dev.vulcanlauncher.showSettings
import dev.vulcanlauncher.ui.Palette
import dev.vulcanlauncher.ui.cardFace
import dev.vulcanlauncher.ui.glassFace
import dev.vulcanlauncher.ui.iconButton
import dev.vulcanlauncher.ui.onHold
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import dev.vulcanlauncher.ui.tonalButton
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// MiniPad Quick Controls: a local panel of real, working controls opened by swiping down on the home background.
// The top system strip stays HarmonyOS. There are no fake toggles: Wi-Fi opens Android's own system Wi-Fi panel
// (real on/off switch and nearby networks) with Settings as fallback, Bluetooth and Display open their settings pages,
// volume and the flashlight act directly, and media uses the existing notification-access session API.

/** Maps Android's 0-255 screen brightness scale to a whole percentage for Quick Controls. */
internal fun brightnessPercent(value: Int, max: Int = BRIGHTNESS_MAX): Int =
    if (max <= 0) 0 else (((value.coerceIn(0, max).toLong() * 100L + max / 2) / max)).toInt()

/** Clamps a Quick Controls brightness value to Android's writable 1-255 range (0 would black out the screen). */
internal fun brightnessWriteValue(value: Int): Int = value.coerceIn(1, BRIGHTNESS_MAX)

internal const val BRIGHTNESS_MAX = 255

/** Formats a media position/duration as m:ss or h:mm:ss; negative or unknown values show 0:00. */
internal fun formatQuickTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.ROOT, "%d:%02d", m, s)
}

/** Whether a launcher activity looks like a calculator fallback when no APP_CALCULATOR intent resolves. */
internal fun calculatorCandidate(pkg: String, cls: String): Boolean =
    "calc" in pkg.lowercase(Locale.ROOT) || "calc" in cls.lowercase(Locale.ROOT)

/** Opens MiniPad Quick Controls from a gesture or action, sliding in from the top. */
fun MainActivity.showQuickControls(slide: Boolean = true) {
    drawerOrNull?.hide(animate = false)
    val panel = QuickPanel(this, m3)
    showOverlay(
        Overlay(OverlayKind.QUICK, panel, exit = { done -> panel.exitOut(done) }) {
            chrome.setQuickProgress(0f)
        },
    )
    panel.progress = if (slide) 0f else 1f
    if (slide) panel.settle(true)
}

/**
 * MiniPad Quick Controls. A downward swipe on home opens it from the top; the close button, Back, or closing the
 * overlay slides it back up. Home content fades behind the glass sheet through [HomeChrome], while the static backdrop
 * shows through.
 */
@SuppressLint("ViewConstructor")
class QuickPanel(private val a: MainActivity, val m3: Palette) : FrameLayout(a) {
    internal var scroll: ScrollView? = null
    private var anim: ValueAnimator? = null
    private var settlingOpen = false
    private var torchWatcher: ((Boolean) -> Unit)? = null
    private val stateUpdaters = mutableListOf<() -> Unit>()
    private var receiverRegistered = false
    private var observerRegistered = false
    private val settingsObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) = runStateUpdaters()
        }
    private val stateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = runStateUpdaters()
        }

    private var downX = 0f
    private var downY = 0f
    private var downInScroll = false

    init {
        isClickable = true
        setOnClickListener { a.closeOverlay() }
        render()
    }

    /**
     * Control Center-style dismissal: a tap on the dimmed home outside the sheet closes it (handled by the click
     * listener; the sheet consumes its own taps), and an upward swipe anywhere closes it too.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downInScroll =
                    scroll?.let { s ->
                        val p = IntArray(2)
                        s.getLocationOnScreen(p)
                        ev.rawX >= p[0] &&
                            ev.rawX < p[0] + s.width &&
                            ev.rawY >= p[1] &&
                            ev.rawY < p[1] + s.height &&
                            s.canScrollVertically(1)
                    } == true
            }
            MotionEvent.ACTION_UP -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                val threshold = 64 * resources.displayMetrics.density
                if (!downInScroll && dy <= -threshold && abs(dy) > abs(dx) * 1.4f && !isClosing) {
                    a.closeOverlay()
                    return true
                }
            }
            else -> {}
        }
        return super.dispatchTouchEvent(ev)
    }

    /** Rebuilds the panel's contents, e.g. after returning from notification access or a system settings page. */
    fun refresh() = render()

    private fun render() = a.fillQuickControls(this, m3)

    internal fun clearUpdaters() {
        stateUpdaters.clear()
    }

    internal fun addUpdater(updater: () -> Unit) {
        stateUpdaters += updater
    }

    private fun runStateUpdaters() {
        stateUpdaters.toList().forEach { runCatching { it() } }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!receiverRegistered) {
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                    addAction(Intent.ACTION_TIME_TICK)
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_DATE_CHANGED)
                }
            runCatching {
                if (Build.VERSION.SDK_INT >= 33)
                    a.registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                else a.registerReceiver(stateReceiver, filter)
            }
                .onSuccess { receiverRegistered = true }
        }
        if (!observerRegistered) {
            var any = false
            QUICK_GLOBALS.forEach { key ->
                runCatching {
                    a.contentResolver.registerContentObserver(
                        Settings.Global.getUriFor(key),
                        false,
                        settingsObserver,
                    )
                }
                    .onSuccess { any = true }
            }
            observerRegistered = any
        }
        runStateUpdaters()
    }

    /** Follows the flashlight state while this panel is attached. */
    internal fun watchTorch(listener: (Boolean) -> Unit) {
        torchWatcher?.let { if (a.homeMenus.torchListener === it) a.homeMenus.torchListener = null }
        torchWatcher = listener
        a.homeMenus.torchListener = listener
        a.homeMenus.startTorchWatch()
    }

    val isClosing
        get() = anim != null && !settlingOpen

    /** 0: off above the screen, 1: open. Home fades and sinks slightly with the slide. */
    var progress = 1f
        set(p) {
            field = p.coerceIn(0f, 1f)
            translationY = -(1f - field) * a.root.height
            if (a.overlay?.view === this) a.chrome.setQuickProgress(field)
        }

    fun settle(open: Boolean) {
        anim?.cancel()
        settlingOpen = open
        val alive = a.lifetime.token()
        anim =
            ValueAnimator.ofFloat(progress, if (open) 1f else 0f).apply {
                duration = (120 + 200 * abs((if (open) 1f else 0f) - progress)).toLong()
                interpolator = EASE
                addUpdateListener { if (alive()) progress = it.animatedValue as Float }
                addListener(
                    object : AnimatorListenerAdapter() {
                        var cancelled = false

                        override fun onAnimationCancel(animation: Animator) {
                            cancelled = true
                            if (anim === animation) {
                                anim = null
                                settlingOpen = false
                            }
                        }

                        override fun onAnimationEnd(animation: Animator) {
                            if (anim === animation) {
                                anim = null
                                settlingOpen = false
                            }
                            if (cancelled || !alive()) return
                            if (!open && a.overlay?.view === this@QuickPanel) a.closeOverlay(animate = false)
                        }
                    },
                )
                start()
            }
    }

    /** Slides this detached panel off the top in the root overlay without writing back to home surfaces. */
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
            ValueAnimator.ofFloat(progress, 0f).apply {
                duration = (120 + 200 * progress).toLong()
                interpolator = EASE
                addUpdateListener {
                    if (!alive()) return@addUpdateListener
                    val p = it.animatedValue as Float
                    translationY = -(1f - p) * a.root.height
                }
                addListener(
                    object : AnimatorListenerAdapter() {
                        override fun onAnimationCancel(animation: Animator) {
                            if (anim === animation) anim = null
                            finish()
                        }

                        override fun onAnimationEnd(animation: Animator) {
                            if (anim === animation) anim = null
                            finish()
                        }
                    },
                )
                start()
            }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        torchWatcher?.let { if (a.homeMenus.torchListener === it) a.homeMenus.torchListener = null }
        torchWatcher = null
        if (receiverRegistered) {
            runCatching { a.unregisterReceiver(stateReceiver) }
            receiverRegistered = false
        }
        if (observerRegistered) {
            runCatching { a.contentResolver.unregisterContentObserver(settingsObserver) }
            observerRegistered = false
        }
        super.onDetachedFromWindow()
    }
}

private val QUICK_GLOBALS =
    listOf(
        Settings.Global.WIFI_ON,
        Settings.Global.BLUETOOTH_ON,
        Settings.Global.AIRPLANE_MODE_ON,
    )

private class QuickTile(
    val view: LinearLayout,
    val icon: ImageView,
    val subtitle: TextView,
    val titleText: String,
    val symbolName: String,
    val holdText: String?,
)

private fun MainActivity.setQuickTile(
    tile: QuickTile,
    m3: Palette,
    active: Boolean,
    stateText: String,
    actionText: String,
    symbolName: String = tile.symbolName,
) {
    val tone = if (active) m3.onPrimary else m3.onSecondaryContainer
    tile.icon.setImageDrawable(symbol(symbolName, tone, 19f))
    tile.icon.background = rounded(if (active) m3.primary else m3.secondaryContainer, 19 * dp)
    tile.subtitle.text = stateText
    tile.view.contentDescription = "${tile.titleText}, $stateText. $actionText" + (tile.holdText?.let { ". $it" } ?: "")
}

/** A ScrollView that wraps its content up to [maxHeight] and scrolls only when the content is taller. */
private class BoundedScrollView(context: Context, private val maxHeight: Int) : ScrollView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val offered = MeasureSpec.getSize(heightMeasureSpec).takeIf { it > 0 } ?: maxHeight
        val cap = minOf(maxHeight, offered)
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(cap, MeasureSpec.AT_MOST),
        )
    }
}

private fun MainActivity.fillQuickControls(panel: QuickPanel, m3: Palette) {
    panel.removeAllViews()
    panel.clearUpdaters()
    panel.setBackgroundColor(Color.TRANSPARENT)
    val pad = (10 * dp).toInt()
    val edge = (8 * dp).toInt()
    val radius = 32 * dp
    val sheetW = minOf(resources.displayMetrics.widthPixels - edge * 2, (360 * dp).toInt())
    val sheetBottom = insets.bottom + (48 * dp).toInt()
    val sheet =
        FrameLayout(this).apply {
            background =
                if (m3.glass)
                    glassFace(
                        radius,
                        dark = m3.dark,
                        tint = m3.surface.takeIf { "surface" in m3.ov },
                        fillOpacity = 0.60f,
                    )
                else rounded(m3.surface, radius)
            clipToOutline = true
            // No elevation: on a translucent glass sheet Android's shadow layer shows as an inner rectangular box.
            isClickable = true
            setOnClickListener {}
        }
    panel.addView(
        sheet,
        FrameLayout.LayoutParams(sheetW, -2).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = insets.top + edge
            rightMargin = edge
            bottomMargin = sheetBottom
        },
    )
    val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    sheet.addView(column, FrameLayout.LayoutParams(-1, -2))

    val activity = this
    val clock = text("", 26f, m3.onSurface, medium = true)
    val date = text("", 12f, m3.onSurfaceVariant)
    val batteryIcon =
        ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER
        }
    val batteryText = text("", 12f, m3.onSurfaceVariant, medium = true)
    fun updateClock() {
        val now = Date()
        clock.text = DateFormat.getTimeFormat(activity).format(now)
        date.text = DateFormat.getLongDateFormat(activity).format(now)
    }
    fun updateHeaderBattery() {
        val (percent, charging) = batterySnapshot()
        batteryIcon.setImageDrawable(
            symbol("battery", if (charging) m3.primary else m3.onSurfaceVariant, 18f),
        )
        batteryText.text =
            when {
                percent != null && charging -> getString(R.string.quick_battery_charging, percent)
                percent != null -> getString(R.string.quick_battery_level, percent)
                else -> getString(R.string.quick_battery)
            }
    }
    updateClock()
    updateHeaderBattery()
    panel.addUpdater(::updateClock)
    panel.addUpdater(::updateHeaderBattery)

    val header =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad + pad / 4, (10 * dp).toInt(), pad / 3, (6 * dp).toInt())
        }
    val clockColumn =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(clock)
            addView(date)
        }
    header.addView(clockColumn, LinearLayout.LayoutParams(0, -2, 1f))
    val batteryRow =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, (4 * dp).toInt(), 0)
        }
    batteryRow.addView(
        batteryIcon,
        LinearLayout.LayoutParams((18 * dp).toInt(), (24 * dp).toInt()),
    )
    batteryRow.addView(
        batteryText,
        LinearLayout.LayoutParams(-2, -2).apply { marginStart = (4 * dp).toInt() },
    )
    header.addView(batteryRow)
    header.addView(
        iconButton("settings", getString(R.string.settings), m3.onSurfaceVariant) {
            closeOverlay(animate = false)
            showSettings()
        },
    )
    header.addView(iconButton("close", getString(R.string.quick_close), m3.onSurfaceVariant) { closeOverlay() })
    column.addView(header)

    header.measure(
        View.MeasureSpec.makeMeasureSpec(sheetW, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
    )
    val rootHeight = if (root.height > 0) root.height else resources.displayMetrics.heightPixels
    val maxScroll =
        (rootHeight - insets.top - edge - sheetBottom - header.measuredHeight).coerceAtLeast((180 * dp).toInt())
    val scroll =
        BoundedScrollView(this, maxScroll).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
        }
    val list =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, (4 * dp).toInt(), pad, pad)
        }
    scroll.addView(list)
    column.addView(scroll, LinearLayout.LayoutParams(-1, -2))
    panel.scroll = scroll

    addQuickMedia(list, m3, pad)
    addQuickSliders(list, m3, pad)
    addQuickGroups(list, m3, pad, panel)
}

private data class QuickBattery(val percent: Int?, val charging: Boolean)

private fun MainActivity.batterySnapshot(): QuickBattery {
    val manager = getSystemService(BatteryManager::class.java)
    val percent = runCatching {
        manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
        .getOrDefault(-1)
        .takeIf { it in 0..100 }
    val charging = runCatching { manager.isCharging }.getOrDefault(false)
    return QuickBattery(percent, charging)
}

/**
 * A grouped module inside Quick Controls. On MiniPad Glass the panel sheet is the only surface and modules draw no
 * background boxes at all; other looks keep their existing grouped cards.
 */
private fun MainActivity.quickCard(title: String, m3: Palette, pad: Int): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = if (m3.glass) null else cardFace(24 * dp, m3)
        // On the flat glass sheet a tighter inset keeps the four icon columns close together.
        val inset = if (m3.glass) pad * 6 / 10 else pad
        setPadding(inset, pad, inset, pad)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = pad }
        addView(
            text(title, 12f, m3.primary, medium = true).apply {
                setPadding(0, 0, 0, (pad * 2 / 3).toInt())
            },
        )
    }

private fun MainActivity.addQuickMedia(list: LinearLayout, m3: Palette, pad: Int) {
    val card = quickCard(getString(R.string.quick_media), m3, pad)
    list.addView(card)
    val sessions = runCatching {
        getSystemService(MediaSessionManager::class.java)
            .getActiveSessions(ComponentName(this, BadgeService::class.java))
    }
    if (sessions.isFailure) {
        card.addView(text(getString(R.string.quick_media_no_access), 14f, m3.onSurfaceVariant))
        card.addView(
            tonalButton(getString(R.string.quick_media_access), m3) {
                runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    .onFailure { toast(R.string.no_app_handles) }
            },
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = (12 * dp).toInt() },
        )
        return
    }
    val session = sessions.getOrNull()?.firstOrNull()
    if (session == null) {
        card.addView(text(getString(R.string.quick_media_none), 14f, m3.onSurfaceVariant))
        return
    }
    val md = session.metadata
    val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: getString(R.string.now_playing)
    val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
    val body = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)?.let { bitmap ->
        body.addView(
            ImageView(this).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = rounded(m3.surfaceHigh, 12 * dp)
                clipToOutline = true
            },
            LinearLayout.LayoutParams((56 * dp).toInt(), (56 * dp).toInt()).apply {
                marginEnd = (12 * dp).toInt()
            },
        )
    }
    val textColumn =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(
                text(title, 16f, m3.onSurface, medium = true).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },
            )
            if (artist.isNotEmpty())
                addView(
                    text(artist, 13f, m3.onSurfaceVariant).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    },
                )
        }
    body.addView(textColumn, LinearLayout.LayoutParams(0, -2, 1f))
    body.addView(
        iconButton("prev", getString(R.string.media_previous), m3.onSurfaceVariant) {
            session.transportControls.skipToPrevious()
        },
    )
    val button = (44 * dp).toInt()
    body.addView(
        ImageView(this).apply {
            var on = session.playbackState?.state == PlaybackState.STATE_PLAYING
            fun show() {
                setImageDrawable(symbol(if (on) "pause" else "play", m3.onPrimary))
                contentDescription = getString(if (on) R.string.media_pause else R.string.media_play)
            }
            show()
            scaleType = ImageView.ScaleType.CENTER
            background = pressable(rounded(m3.primary, button / 2f), button / 2f, m3.onPrimary)
            setOnClickListener {
                if (on) session.transportControls.pause() else session.transportControls.play()
                on = !on
                show()
            }
        },
        LinearLayout.LayoutParams(button, button),
    )
    body.addView(
        iconButton("next", getString(R.string.media_next), m3.onSurfaceVariant) {
            session.transportControls.skipToNext()
        },
    )
    card.addView(body)
    val duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    if (duration > 0L) {
        val position = session.playbackState?.position?.takeIf { it >= 0L } ?: 0L
        val elapsed = text(formatQuickTime(position), 11f, m3.onSurfaceVariant)
        val total = text(formatQuickTime(duration), 11f, m3.onSurfaceVariant)
        val seek =
            SeekBar(this).apply {
                max = 1000
                progress = ((position.toFloat() / duration).coerceIn(0f, 1f) * 1000f).roundToInt()
                contentDescription = getString(R.string.quick_media_position)
                progressTintList = ColorStateList.valueOf(m3.slider)
                thumbTintList = ColorStateList.valueOf(m3.slider)
                progressBackgroundTintList = ColorStateList.valueOf(m3.outlineVariant)
                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                            if (fromUser) elapsed.text = formatQuickTime((value / 1000f * duration).toLong())
                        }

                        override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                        override fun onStopTrackingTouch(seekBar: SeekBar?) {
                            val target = ((seekBar?.progress ?: 0) / 1000f * duration).toLong()
                            session.transportControls.seekTo(target)
                            elapsed.text = formatQuickTime(target)
                        }
                    },
                )
            }
        val progressRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        progressRow.addView(elapsed)
        progressRow.addView(
            seek,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = (6 * dp).toInt()
                marginEnd = (6 * dp).toInt()
            },
        )
        progressRow.addView(total)
        card.addView(progressRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (4 * dp).toInt() })
    }
}

private fun MainActivity.openOverlayAccessSettings() {
    val pkg = Uri.parse("package:$packageName")
    if (
        !startFirst(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg),
        )
    )
        toast(R.string.no_app_handles)
}

private class QuickSliderControl(
    val key: String,
    val iconName: String,
    val item: LinearLayout,
    val icon: ImageView,
    val valueView: TextView,
    val reveal: LinearLayout,
    val seek: SeekBar,
)

private fun MainActivity.addQuickSliders(list: LinearLayout, m3: Palette, pad: Int) {
    val card = quickCard(getString(R.string.quick_sliders), m3, pad)
    list.addView(card)
    var dim = ScreenComfort.dimPercent(this)
    var warmth = ScreenComfort.warmthPercent(this)
    val overlayAllowed = ScreenComfort.canDrawOverlays(this)
    val audio = getSystemService(AudioManager::class.java)
    val volumeMax = maxOf(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
    val volumeNow = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, volumeMax)
    var brightness = runCatching {
        Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }
        .getOrDefault(128)
        .coerceIn(0, BRIGHTNESS_MAX)
    val brightnessAllowed = Settings.System.canWrite(this)

    // Sliders stay collapsed until their icon is tapped (one open at a time) so the panel uses much less height.
    val controls = LinkedHashMap<String, QuickSliderControl>()
    var activeKey: String? = null

    fun choose(key: String?) {
        activeKey = if (key != null && key == activeKey) null else key
        controls.values.forEach { c ->
            val on = c.key == activeKey
            c.item.isSelected = on
            c.icon.setImageDrawable(symbol(c.iconName, if (on) m3.onPrimary else m3.onSecondaryContainer, 18f))
            c.icon.background = rounded(if (on) m3.primary else m3.secondaryContainer, 18 * dp)
            c.reveal.visibility = if (on) View.VISIBLE else View.GONE
        }
    }

    val iconRow =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

    fun addControl(
        key: String,
        iconName: String,
        titleRes: Int,
        max: Int,
        initial: Int,
        enabled: Boolean = true,
        extra: ((LinearLayout) -> Unit)? = null,
        valueLabel: (Int) -> String,
        onChange: (Int) -> Unit,
    ) {
        val title = getString(titleRes)
        val valueView =
            text(valueLabel(initial), 11f, m3.onSurfaceVariant, medium = true).apply {
                gravity = Gravity.CENTER
            }
        val icon =
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER
                setImageDrawable(symbol(iconName, m3.onSecondaryContainer, 18f))
                background = rounded(m3.secondaryContainer, 18 * dp)
            }
        val item =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding((2 * dp).toInt(), (4 * dp).toInt(), (2 * dp).toInt(), (4 * dp).toInt())
                background = pressable(null, 18 * dp)
                isClickable = true
                contentDescription = "$title, ${valueLabel(initial)}"
                setOnClickListener { choose(key) }
            }
        item.addView(icon, LinearLayout.LayoutParams((36 * dp).toInt(), (36 * dp).toInt()))
        item.addView(
            text(title, 11f, m3.onSurface, medium = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                minLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, (4 * dp).toInt(), 0, 0)
            },
            LinearLayout.LayoutParams(-1, -2),
        )
        item.addView(valueView, LinearLayout.LayoutParams(-1, -2))

        val reveal =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                setPadding(0, (pad / 2).toInt(), 0, 0)
            }
        val rowValue =
            text(valueLabel(initial), 12f, m3.onSurfaceVariant, medium = true).apply {
                gravity = Gravity.CENTER
                minWidth = (44 * dp).toInt()
            }
        val seek =
            SeekBar(this).apply {
                this.max = max
                progress = initial
                contentDescription = title
                progressTintList = ColorStateList.valueOf(m3.slider)
                thumbTintList = ColorStateList.valueOf(m3.slider)
                progressBackgroundTintList = ColorStateList.valueOf(m3.outlineVariant)
                isEnabled = enabled
                if (!enabled) alpha = 0.45f
                // Keep drags on the slider from scrolling the panel instead of changing the value.
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                            val label = valueLabel(value)
                            valueView.text = label
                            rowValue.text = label
                            item.contentDescription = "$title, $label"
                            if (fromUser) onChange(value)
                        }

                        override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                    },
                )
            }
        val sliderRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
        sliderRow.addView(seek, LinearLayout.LayoutParams(0, -2, 1f))
        sliderRow.addView(rowValue, LinearLayout.LayoutParams(-2, -2).apply { marginStart = (6 * dp).toInt() })
        reveal.addView(sliderRow, LinearLayout.LayoutParams(-1, -2))
        extra?.invoke(reveal)

        iconRow.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        controls[key] = QuickSliderControl(key, iconName, item, icon, valueView, reveal, seek)
    }

    addControl(
        key = "volume",
        iconName = "volume",
        titleRes = R.string.quick_volume,
        max = volumeMax,
        initial = volumeNow,
        valueLabel = { getString(R.string.quick_volume_percent, it * 100 / volumeMax) },
    ) { value ->
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
    }
    addControl(
        key = "brightness",
        iconName = "brightness",
        titleRes = R.string.quick_brightness,
        max = BRIGHTNESS_MAX,
        initial = brightness,
        enabled = brightnessAllowed,
        extra = { box ->
            if (!brightnessAllowed) {
                box.addView(
                    text(getString(R.string.quick_brightness_notice), 13f, m3.onSurfaceVariant).apply {
                        setPadding(0, (pad / 2).toInt(), 0, (pad / 4).toInt())
                    },
                )
                box.addView(
                    tonalButton(getString(R.string.quick_brightness_allow), m3) { openWriteSettingsAccess() },
                    LinearLayout.LayoutParams(-2, -2),
                )
            }
        },
        valueLabel = { getString(R.string.quick_volume_percent, brightnessPercent(it)) },
    ) { value ->
        if (brightnessAllowed) {
            runCatching {
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    brightnessWriteValue(value),
                )
            }
            brightness = brightnessWriteValue(value)
        }
    }
    val comfortExtra: (LinearLayout) -> Unit = { box ->
        if (!overlayAllowed) {
            box.addView(
                text(getString(R.string.quick_comfort_overlay_missing), 13f, m3.onSurfaceVariant).apply {
                    setPadding(0, (pad / 2).toInt(), 0, (pad / 4).toInt())
                },
            )
            box.addView(
                tonalButton(getString(R.string.quick_comfort_overlay_allow), m3) { openOverlayAccessSettings() },
                LinearLayout.LayoutParams(-2, -2),
            )
        }
    }
    addControl(
        key = "dim",
        iconName = "moon",
        titleRes = R.string.quick_comfort_dim,
        max = ScreenComfort.MAX_DIM_PERCENT,
        initial = dim,
        extra = comfortExtra,
        valueLabel = { getString(R.string.quick_comfort_percent, it) },
    ) { value ->
        dim = value
        ScreenComfort.setDimPercent(this, value)
        ScreenComfort.apply(this)
    }
    addControl(
        key = "warmth",
        iconName = "sun",
        titleRes = R.string.quick_comfort_warmth,
        max = ScreenComfort.MAX_WARMTH_PERCENT,
        initial = warmth,
        extra = comfortExtra,
        valueLabel = { getString(R.string.quick_comfort_percent, it) },
    ) { value ->
        warmth = value
        ScreenComfort.setWarmthPercent(this, value)
        ScreenComfort.apply(this)
    }

    card.addView(iconRow, LinearLayout.LayoutParams(-1, -2))
    controls.values.forEach { card.addView(it.reveal, LinearLayout.LayoutParams(-1, -2)) }

    fun modePill(label: Int, active: Boolean, onClick: () -> Unit) =
        text(getString(label), 13f, if (active) m3.onPrimary else m3.onSecondaryContainer, medium = true).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            minHeight = (36 * dp).toInt()
            setPadding((8 * dp).toInt(), 0, (8 * dp).toInt(), 0)
            background =
                pressable(
                    rounded(if (active) m3.primary else m3.secondaryContainer, 18 * dp),
                    18 * dp,
                    if (active) m3.onPrimary else m3.onSecondaryContainer,
                )
            setOnClickListener { onClick() }
        }

    lateinit var minPill: TextView
    lateinit var ebookPill: TextView

    fun syncLevels() {
        dim = ScreenComfort.dimPercent(this)
        warmth = ScreenComfort.warmthPercent(this)
        controls["dim"]?.seek?.progress = dim
        controls["warmth"]?.seek?.progress = warmth
    }

    fun refreshModes() {
        val ebookOn = ScreenComfort.ebookEnabled(this) && ScreenComfort.monochromeActive(this)
        val minOn = !ebookOn && dim == ScreenComfort.MIN_NITS_DIM && warmth == 0
        minPill.text = getString(R.string.quick_comfort_min_nits)
        minPill.setTextColor(if (minOn) m3.onPrimary else m3.onSecondaryContainer)
        minPill.background =
            pressable(
                rounded(if (minOn) m3.primary else m3.secondaryContainer, 18 * dp),
                18 * dp,
                if (minOn) m3.onPrimary else m3.onSecondaryContainer,
            )
        ebookPill.text = getString(if (ebookOn) R.string.quick_comfort_ebook_on else R.string.quick_comfort_ebook)
        ebookPill.contentDescription =
            getString(R.string.quick_comfort_ebook) + ", " + getString(if (ebookOn) R.string.on else R.string.off)
        ebookPill.setTextColor(if (ebookOn) m3.onPrimary else m3.onSecondaryContainer)
        ebookPill.background =
            pressable(
                rounded(if (ebookOn) m3.primary else m3.secondaryContainer, 18 * dp),
                18 * dp,
                if (ebookOn) m3.onPrimary else m3.onSecondaryContainer,
            )
    }

    val modes =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (pad * 3 / 4).toInt(), 0, 0)
        }
    minPill =
        modePill(R.string.quick_comfort_min_nits, false) {
            ScreenComfort.applyMinimumNits(this)
            syncLevels()
            refreshModes()
            if (!ScreenComfort.canDrawOverlays(this)) toast(R.string.quick_comfort_overlay_needed)
        }
    ebookPill =
        modePill(R.string.quick_comfort_ebook, false) {
            val ebookOn = ScreenComfort.ebookEnabled(this) && ScreenComfort.monochromeActive(this)
            if (ebookOn) {
                val off = ScreenComfort.clearEbookMode(this)
                syncLevels()
                refreshModes()
                if (!off) toast(R.string.quick_comfort_ebook_off_failed)
            } else {
                if (!ScreenComfort.hasWriteSecureSettings(this)) {
                    dialog()
                        .setTitle(R.string.setup_needed)
                        .setMessage(getString(R.string.quick_comfort_ebook_help, packageName))
                        .setPositiveButton(R.string.ok, null)
                        .show()
                    return@modePill
                }
                if (!ScreenComfort.canDrawOverlays(this)) {
                    toast(R.string.quick_comfort_overlay_needed)
                    openOverlayAccessSettings()
                    return@modePill
                }
                if (!ScreenComfort.applyEbookMode(this)) toast(R.string.quick_comfort_ebook_failed)
                syncLevels()
                refreshModes()
            }
        }
    modes.addView(minPill, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = (pad / 2).toInt() })
    modes.addView(ebookPill, LinearLayout.LayoutParams(0, -2, 1f))
    card.addView(modes)
    refreshModes()
}

private fun MainActivity.openWriteSettingsAccess() {
    val pkg = Uri.parse("package:$packageName")
    if (
        !startFirst(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkg),
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg),
        )
    )
        toast(R.string.no_app_handles)
}

private fun MainActivity.quickTile(
    m3: Palette,
    pad: Int,
    symbolName: String,
    title: String,
    subtitle: String,
    holdText: String? = null,
    longPress: (() -> Unit)? = null,
    onClick: () -> Unit,
): QuickTile {
    val iconSize = (38 * dp).toInt()
    val icon =
        ImageView(this).apply {
            setImageDrawable(symbol(symbolName, m3.onSecondaryContainer, 19f))
            scaleType = ImageView.ScaleType.CENTER
            background = rounded(m3.secondaryContainer, iconSize / 2f)
        }
    val subtitleView =
        text(subtitle, 10f, m3.onSurfaceVariant).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
    val view =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((3 * dp).toInt(), (5 * dp).toInt(), (3 * dp).toInt(), (5 * dp).toInt())
            background = pressable(null, 18 * dp)
            contentDescription = "$title, $subtitle" + (holdText?.let { ". $it" } ?: "")
            minimumHeight = (76 * dp).toInt()
            if (longPress != null) onHold { longPress() }
            setOnClickListener { onClick() }
        }
    view.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))
    view.addView(
        text(title, 11f, m3.onSurface, medium = true).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, (4 * dp).toInt(), 0, 0)
        },
    )
    view.addView(subtitleView)
    return QuickTile(view, icon, subtitleView, title, symbolName, holdText)
}

private fun MainActivity.addQuickGroups(list: LinearLayout, m3: Palette, pad: Int, panel: QuickPanel) {
    val gap = pad / 2
    val gridColumns = if (resources.configuration.screenWidthDp >= 480) 4 else 2

    fun addGroup(title: Int, tiles: List<View>, columns: Int) {
        val card = quickCard(getString(title), m3, pad)
        tiles.chunked(columns).forEachIndexed { rowIndex, rowTiles ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowTiles.forEachIndexed { i, tile ->
                row.addView(
                    tile,
                    LinearLayout.LayoutParams(0, -2, 1f).apply {
                        if (i < rowTiles.lastIndex) marginEnd = gap
                    },
                )
            }
            repeat(columns - rowTiles.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            }
            card.addView(
                row,
                LinearLayout.LayoutParams(-1, -2).apply { if (rowIndex > 0) topMargin = gap },
            )
        }
        list.addView(card)
    }

    fun intGlobal(key: String): Int = runCatching { Settings.Global.getInt(contentResolver, key, 0) }.getOrDefault(0)

    fun openFirst(vararg intents: Intent): Boolean =
        startFirst(*intents).also { ok ->
            if (!ok) toast(R.string.no_app_handles)
        }

    fun openCalculator() {
        val direct = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        if (startFirst(direct)) return
        val fallback = runCatching {
            packageManager
                .queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                    0,
                )
                .map { it.activityInfo }
                .firstOrNull { calculatorCandidate(it.packageName, it.name) }
        }
            .getOrNull()
        if (fallback != null) {
            val launch =
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(fallback.packageName, fallback.name)
            if (startFirst(launch)) return
        }
        toast(R.string.no_app_handles)
    }

    // Connectivity group: flashlight, Wi-Fi, Bluetooth, Airplane mode. Icons/state follow the real system values;
    // Android's own panels and settings carry the switches. Wi-Fi tap opens the system Wi-Fi panel, holding it opens
    // the full network list.
    val torch =
        quickTile(m3, pad, "flashlight", getString(R.string.quick_flashlight), getString(R.string.off)) {
            homeMenus.toggleTorch()
        }
    fun showTorch(on: Boolean) {
        torch.icon.setImageDrawable(symbol("flashlight", if (on) m3.onPrimary else m3.onSecondaryContainer, 19f))
        torch.icon.background = rounded(if (on) m3.primary else m3.secondaryContainer, 19 * dp)
        torch.subtitle.setText(if (on) R.string.on else R.string.off)
        torch.view.contentDescription =
            "${getString(R.string.quick_flashlight)}, ${getString(if (on) R.string.on else R.string.off)}"
    }
    showTorch(homeMenus.torchOn)
    panel.watchTorch(::showTorch)

    val wifi =
        quickTile(
            m3,
            pad,
            "wifi",
            getString(R.string.quick_wifi),
            getString(R.string.quick_state_off),
            longPress = { openFirst(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS)) },
        ) {
            openFirst(Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS))
        }
    fun updateWifi() {
        val on = intGlobal(Settings.Global.WIFI_ON) == 1
        setQuickTile(
            wifi,
            m3,
            on,
            getString(if (on) R.string.quick_wifi_state_on else R.string.quick_wifi_state_off),
            getString(R.string.quick_wifi_panel),
        )
    }
    updateWifi()
    panel.addUpdater(::updateWifi)

    val bluetooth =
        quickTile(
            m3,
            pad,
            "bluetooth",
            getString(R.string.quick_bluetooth),
            getString(R.string.quick_state_off),
        ) {
            openFirst(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
    fun updateBluetooth() {
        val on = intGlobal(Settings.Global.BLUETOOTH_ON) == 1
        setQuickTile(
            bluetooth,
            m3,
            on,
            getString(if (on) R.string.quick_state_on else R.string.quick_state_off),
            getString(R.string.quick_bluetooth_settings),
        )
    }
    updateBluetooth()
    panel.addUpdater(::updateBluetooth)

    val airplane =
        quickTile(
            m3,
            pad,
            "plane",
            getString(R.string.quick_airplane),
            getString(R.string.quick_state_off),
        ) {
            openFirst(
                Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
            )
        }
    fun updateAirplane() {
        val on = intGlobal(Settings.Global.AIRPLANE_MODE_ON) == 1
        setQuickTile(
            airplane,
            m3,
            on,
            getString(if (on) R.string.quick_state_on else R.string.quick_state_off),
            getString(R.string.quick_system_settings),
        )
    }
    updateAirplane()
    panel.addUpdater(::updateAirplane)
    addGroup(R.string.quick_connectivity, listOf(torch.view, wifi.view, bluetooth.view, airplane.view), gridColumns)

    // System group: sound state, display, battery readout and focus state.
    fun systemTile(symbolName: String, title: Int, subtitle: Int, vararg intents: Intent): View =
        quickTile(m3, pad, symbolName, getString(title), getString(subtitle)) {
                openFirst(*intents)
            }
            .view
    fun localTile(symbolName: String, title: Int, subtitle: Int, action: () -> Unit): View =
        quickTile(m3, pad, symbolName, getString(title), getString(subtitle)) { action() }.view

    val audio = getSystemService(AudioManager::class.java)
    val sound =
        quickTile(
            m3,
            pad,
            "volume",
            getString(R.string.quick_sound),
            getString(R.string.quick_state_ring),
            holdText = getString(R.string.quick_sound_hold),
            longPress = {
                openFirst(Intent(Settings.ACTION_SOUND_SETTINGS), Intent(Settings.Panel.ACTION_VOLUME))
            },
        ) {
            openFirst(Intent(Settings.Panel.ACTION_VOLUME), Intent(Settings.ACTION_SOUND_SETTINGS))
        }
    fun updateSound() {
        val mode = runCatching { audio.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        val (symbolName, state) =
            when (mode) {
                AudioManager.RINGER_MODE_SILENT -> "mute" to getString(R.string.quick_state_silent)
                AudioManager.RINGER_MODE_VIBRATE -> "vibrate" to getString(R.string.quick_state_vibrate)
                else -> "volume" to getString(R.string.quick_state_ring)
            }
        setQuickTile(
            sound,
            m3,
            mode != AudioManager.RINGER_MODE_SILENT,
            state,
            getString(R.string.quick_sound_panel),
            symbolName,
        )
    }
    updateSound()
    panel.addUpdater(::updateSound)

    val display =
        systemTile(
            "screen",
            R.string.quick_display,
            R.string.quick_system_settings,
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
        )

    val battery =
        quickTile(
            m3,
            pad,
            "battery",
            getString(R.string.quick_battery),
            getString(R.string.quick_system_settings),
            holdText = getString(R.string.quick_battery_hold),
            longPress = {
                openFirst(
                    Intent("android.intent.action.POWER_USAGE_SUMMARY"),
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS),
                )
            },
        ) {
            openFirst(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
        }
    fun updateBattery() {
        val (percent, charging) = batterySnapshot()
        val subtitle =
            when {
                percent != null && charging -> getString(R.string.quick_battery_charging, percent)
                percent != null -> getString(R.string.quick_battery_level, percent)
                else -> getString(R.string.quick_system_settings)
            }
        setQuickTile(
            battery,
            m3,
            charging,
            subtitle,
            getString(R.string.quick_battery_panel),
        )
    }
    updateBattery()
    panel.addUpdater(::updateBattery)

    val notificationManager = getSystemService(NotificationManager::class.java)
    val focus =
        quickTile(
            m3,
            pad,
            "moon",
            getString(R.string.quick_focus),
            getString(R.string.quick_state_off),
            holdText = getString(R.string.quick_focus_hold),
            longPress = {
                openFirst(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    Intent("android.settings.ZEN_MODE_SETTINGS"),
                    Intent(Settings.ACTION_SETTINGS),
                )
            },
        ) {
            openFirst(
                Intent("android.settings.ZEN_MODE_SETTINGS"),
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
        }
    fun updateFocus() {
        val on = runCatching {
            notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }
            .getOrDefault(false)
        setQuickTile(
            focus,
            m3,
            on,
            getString(if (on) R.string.quick_state_on else R.string.quick_state_off),
            getString(R.string.quick_focus_settings),
        )
    }
    updateFocus()
    panel.addUpdater(::updateFocus)
    addGroup(R.string.quick_group_system, listOf(sound.view, display, battery.view, focus.view), gridColumns)

    // Quick actions: launcher features and system apps, all real destinations.
    val timer =
        quickTile(
            m3,
            pad,
            "timer",
            getString(R.string.quick_timer),
            getString(R.string.quick_timer_panel),
            holdText = getString(R.string.quick_timer_hold),
            longPress = {
                openFirst(
                    Intent(AlarmClock.ACTION_SHOW_ALARMS),
                    Intent(AlarmClock.ACTION_SHOW_TIMERS),
                )
            },
        ) {
            openFirst(
                Intent(AlarmClock.ACTION_SHOW_TIMERS),
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
            )
        }
    val actions =
        listOf(
            localTile("chart", R.string.quick_screen_time, R.string.quick_screen_time_panel) {
                closeOverlay(animate = false)
                showAnalytics()
            },
            timer.view,
            quickTile(
                    m3,
                    pad,
                    "calculator",
                    getString(R.string.quick_calculator),
                    getString(R.string.quick_calculator_app),
                ) {
                    openCalculator()
                }
                .view,
            localTile("cast", R.string.quick_screen_share, R.string.quick_screen_share_page) {
                closeOverlay(animate = false)
                showSettings(page = SCREEN_SHARE)
            },
        )
    addGroup(R.string.quick_actions, actions, gridColumns)
}
