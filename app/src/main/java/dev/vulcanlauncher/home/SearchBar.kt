package dev.vulcanlauncher.home

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.model.ACTION_SYMBOLS
import dev.vulcanlauncher.model.actionName
import dev.vulcanlauncher.model.searchIconsOf
import dev.vulcanlauncher.ui.Palette
import dev.vulcanlauncher.ui.blend
import dev.vulcanlauncher.ui.glassFace
import dev.vulcanlauncher.ui.housing
import dev.vulcanlauncher.ui.onHold
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import dev.vulcanlauncher.ui.well

/**
 * A search bar colour under this alpha (half) shows more wallpaper than colour: its text is white, as home's labels.
 */
const val SEARCH_SEE_THROUGH = 128

/**
 * Search bar on the home screen, an Appliance part: a raised housing pill with a machined rim, the glyph and label
 * printed on it, and the mic as a key sunk in a round well. Tap opens drawer search, the mic starts voice search.
 */
fun MainActivity.searchBar(): View {
    val height = 52 * dp
    widgetFlow.searchBarWidgetView()?.let { hosted ->
        return FrameLayout(this).apply {
            val p = (16 * dp).toInt()
            val v = (4 * dp).toInt()
            setPadding(p, v, p, v)
            clipToPadding = false
            addView(hosted, FrameLayout.LayoutParams(-1, height.toInt()))
        }
    }
    val pill =
        searchPill(height).apply {
            onHold { searchBarMenu() }
        }
    // Swipe up from the bar is home's (HomeTouch pulls the drawer up); a tap or hold stays the pill's.
    return FrameLayout(this).apply {
        val p = (16 * dp).toInt()
        // Room under the pill for its shadow.
        setPadding(p, p / 2, p, (10 * dp).toInt())
        clipToPadding = false
        addView(pill, FrameLayout.LayoutParams(-1, height.toInt()))
    }
}

/**
 * MiniPad Glass home search: a small, centred glass pill above the dock, as on iPhone. Same tap/search and long-press
 * search menu as [searchBar], without the full-width strip or the wrapper's shadow padding.
 */
fun MainActivity.compactSearchBar(): View {
    val height = 44 * dp
    val pill =
        searchPill(height).apply {
            onHold { searchBarMenu() }
        }
    return FrameLayout(this).apply {
        clipToPadding = false
        addView(pill, FrameLayout.LayoutParams(-1, height.toInt()))
    }
}

/** Ink that reads on a search bar of [color]: [behind]'s where the bar is mostly see-through, else dark on light. */
fun searchInk(color: Int, behind: Int): Int =
    if (color ushr 24 < SEARCH_SEE_THROUGH) behind else if (isLight(color)) 0xFF2A2A28.toInt() else Color.WHITE

private fun isLight(color: Int) =
    (color shr 16 and 0xFF) * 0.299 + (color shr 8 and 0xFF) * 0.587 + (color and 0xFF) * 0.114 > 150

/**
 * Vulcan's search pill, [height] tall, as Search bar's style and colour draw it: a tap opens the drawer's search, its
 * mic voice search. Home's bar and the Now page's search card.
 */
fun MainActivity.searchPill(height: Float, palette: Palette = m3): LinearLayout {
    val system = looks.str("searchColor") == "system"
    val color = themed("searchColor", palette.surface)
    val alpha = Color.alpha(color)
    val translucent = !system && alpha < 255
    // MiniPad Glass: the system search bar is a see-through capsule with a hairline edge, not an opaque slab.
    val glassPill = palette.glass && system
    val light = isLight(color)
    val ink = if (system) palette.onSurface else searchInk(color, Color.WHITE)
    val ink2 = if (system) palette.onSurfaceVariant else ink and 0xFFFFFF or 0xB3000000.toInt()
    val radius =
        when (looks.str("searchStyle")) {
            "rect" -> 0f
            "rounded" -> 14 * dp
            else -> height / 2
        }
    val key = 40 * dp
    return LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        if (glassPill) {
            background = glassFace(radius, palette.dark, fillOpacity = 0.88f)
            elevation = 0f
        } else if (translucent) {
            background = rounded(color, radius, if (alpha < 40) 0x33FFFFFF else 0, dp)
            elevation = 0f
        } else {
            housing(this, radius, color)
            elevation = 6 * dp
        }
        background = pressable(background, radius, ink)
        // The logo and the buttons at the end, as Nova's search bar (searchIcons, T1-10).
        val (logo, buttons) = searchIconsOf(looks.str("searchIcons"))
        setPadding((18 * dp).toInt(), 0, ((if (buttons.isEmpty()) 18 else 6) * dp).toInt(), 0)
        when (logo) {
            "search" -> symbol("search", ink, 22f)
            "vulcan" -> NexoraMark(ink, (26 * dp).toInt(), (18 * dp).toInt())
            else -> null
        }?.let { mark ->
            addView(
                ImageView(context).apply { setImageDrawable(mark) },
                LinearLayout.LayoutParams(-2, -2).apply { marginEnd = (14 * dp).toInt() },
            )
        }
        addView(
            text(getString(R.string.search), 15f, ink2).apply {
                setSingleLine()
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(0, -2, 1f),
        )
        val wellColor =
            when {
                glassPill -> if (palette.dark) 0x24FFFFFF else 0x14000000
                system -> palette.well
                translucent -> (ink and 0xFFFFFF) or ((maxOf(alpha / 6, 28)) shl 24)
                else -> blend(color, Color.BLACK, if (light) 0.07f else 0.3f)
            }
        for ((i, b) in buttons.withIndex()) addView(
            ImageView(context).apply {
                setImageDrawable(symbol(ACTION_SYMBOLS[b] ?: "bolt", ink, 20f))
                contentDescription = actionName(b)
                scaleType = ImageView.ScaleType.CENTER
                background = pressable(well(minOf(radius, key / 2), wellColor), minOf(radius, key / 2), ink)
                setOnClickListener { homeMenus.perform(b) }
            },
            LinearLayout.LayoutParams(key.toInt(), key.toInt()).apply {
                if (i > 0) marginStart = (6 * dp).toInt()
            },
        )
        setOnClickListener { homeMenus.perform("search") }
    }
}

/**
 * The Nexora mark for the search bar: the launcher icon's rounded N and aurora spark (ic_launcher_foreground.xml), in
 * adaptive brand tones that read on both light and dark search bars.
 */
private class NexoraMark(private val ink: Int, private val w: Int, private val h: Int) :
    android.graphics.drawable.Drawable() {
    private val light = (ink shr 16 and 0xFF) * 0.299f + (ink shr 8 and 0xFF) * 0.587f + (ink and 0xFF) * 0.114f < 150f
    private val n =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) 0xFF0A5FD0.toInt() else 0xFFE8F8FF.toInt()
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }
    private val spark =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) 0xFF13B8C9.toInt() else 0xFF9BEEFF.toInt()
        }
    private val path =
        android.graphics.Path().apply {
            moveTo(35f, 70f)
            lineTo(35f, 42f)
            lineTo(65f, 70f)
            lineTo(65f, 42f)
        }
    private val sparkPath =
        android.graphics.Path().apply {
            moveTo(72f, 31.6f)
            quadTo(72.8f, 35.2f, 76.4f, 36f)
            quadTo(72.8f, 36.8f, 72f, 40.4f)
            quadTo(71.2f, 36.8f, 67.6f, 36f)
            quadTo(71.2f, 35.2f, 72f, 31.6f)
            close()
        }

    override fun draw(canvas: android.graphics.Canvas) {
        // The icon art (N plus spark) sits inside x 31.25..76.4, y 38.25..73.75 of its 108-unit canvas.
        val s = minOf(bounds.width() / 47f, bounds.height() / 37f)
        val x = bounds.left + (bounds.width() - 46f * s) / 2f - 31f * s
        val y = bounds.top + (bounds.height() - 36f * s) / 2f - 38f * s
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(s, s)
        n.strokeWidth = 7.5f
        canvas.drawPath(path, n)
        canvas.drawPath(sparkPath, spark)
        canvas.restore()
    }

    override fun getIntrinsicWidth() = w

    override fun getIntrinsicHeight() = h

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}

    @Deprecated("Deprecated in Java") override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}

/**
 * Long-press menu for the persistent home search bar: swap in any search widget, restore Vulcan's, or open home menu.
 */
internal fun MainActivity.searchBarMenu() {
    val hasWidget = widgetFlow.searchBarWidgetId.let { it > 0 && awm.getAppWidgetInfo(it) != null }
    val items =
        buildList<Pair<String, () -> Unit>> {
            add(getString(R.string.search_bar_replace) to { widgetFlow.pickWidget(target = WidgetTarget.SEARCH_BAR) })
            if (hasWidget)
                add(
                    getString(R.string.search_bar_restore) to
                        {
                            if (locked) layoutLock.ask() else widgetFlow.setSearchBarWidget(-1)
                        },
                )
            add(getString(R.string.search_bar_home_menu) to { homeMenus.homeMenu() })
        }
    sheet()
        .setTitle(R.string.set_searchBar)
        .setItems(items.map { it.first }.toTypedArray()) { _, i -> items[i].second() }
        .show()
}

/**
 * The Pages hint on two lines, broken at its last " · " rather than mid-phrase, with ⌂ drawn as the same house icon
 * that marks the home page under its thumbnail.
 */
internal fun MainActivity.pagesHint(): CharSequence {
    val raw = getString(R.string.pages_hint)
    val cut = raw.lastIndexOf(" · ")
    val text =
        if (cut < 0) raw
        else
            raw.substring(0, cut) +
                "\n" +
                raw.substring(cut + 3).replaceFirstChar { it.titlecase(java.util.Locale.getDefault()) }
    return android.text.SpannableString(text).apply {
        val at = text.indexOf('⌂')
        if (at >= 0) {
            val s = (16 * dp).toInt()
            setSpan(
                android.text.style.ImageSpan(
                    symbol("home", 0xB3FFFFFF.toInt(), 16f).apply { setBounds(0, 0, s, s) },
                    if (android.os.Build.VERSION.SDK_INT >= 29) android.text.style.DynamicDrawableSpan.ALIGN_CENTER
                    else android.text.style.DynamicDrawableSpan.ALIGN_BOTTOM,
                ),
                at,
                at + 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
    }
}
