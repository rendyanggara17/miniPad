package dev.vulcanlauncher.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import dev.vulcanlauncher.HEALTH
import dev.vulcanlauncher.R
import dev.vulcanlauncher.SettingsActivity
import dev.vulcanlauncher.health.ActivityDay
import dev.vulcanlauncher.health.ActivitySummary
import dev.vulcanlauncher.health.BodySummary
import dev.vulcanlauncher.health.HealthAuthState
import dev.vulcanlauncher.health.HealthKitError
import dev.vulcanlauncher.health.HealthMetricType
import dev.vulcanlauncher.health.HealthValue
import dev.vulcanlauncher.health.HealthWriteRequest
import dev.vulcanlauncher.health.HeartDay
import dev.vulcanlauncher.health.HeartSummary
import dev.vulcanlauncher.health.SleepDay
import dev.vulcanlauncher.health.SleepSummary
import dev.vulcanlauncher.health.ZEPP_PACKAGE
import dev.vulcanlauncher.health.ZeppClient
import dev.vulcanlauncher.health.ZeppHealthException
import dev.vulcanlauncher.health.ZeppHealthSnapshot
import dev.vulcanlauncher.health.ZeppNotInstalledException
import dev.vulcanlauncher.health.ZeppTimeoutException
import dev.vulcanlauncher.health.clockTime
import dev.vulcanlauncher.health.dayOfMonthLabel
import dev.vulcanlauncher.health.durationMinutes
import dev.vulcanlauncher.health.formatHealthExportMarkdown
import dev.vulcanlauncher.health.friendlyHealthDate
import dev.vulcanlauncher.health.heartZoneLabel
import dev.vulcanlauncher.health.leadingNumber
import dev.vulcanlauncher.health.prettyDuration
import dev.vulcanlauncher.health.sleepStageLabel
import dev.vulcanlauncher.health.weightDisplay
import dev.vulcanlauncher.health.zeppSnapshotToHealthSamples
import dev.vulcanlauncher.navChevron
import dev.vulcanlauncher.settingsBadge
import dev.vulcanlauncher.ui.blend
import dev.vulcanlauncher.ui.cardFace
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import kotlin.math.roundToInt

private const val HUAWEI_HEALTH_PACKAGE = "com.huawei.health"
internal const val REQ_HEALTH_KIT_SIGNIN = 9401
internal const val REQ_HEALTH_KIT_HMS = 9402

/** A tiny wrapping row for health chips, so labels flow onto a second line instead of clipping on narrow screens. */
private class WrapRow(context: Context, private val hGap: Int, private val vGap: Int) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        val avail = maxOf(0, MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight)
        val childWidthSpec =
            if (mode == MeasureSpec.UNSPECIFIED) widthMeasureSpec
            else MeasureSpec.makeMeasureSpec(avail, MeasureSpec.AT_MOST)
        var x = 0
        var y = 0
        var rowH = 0
        var maxW = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            measureChild(child, childWidthSpec, heightMeasureSpec)
            val cw = child.measuredWidth
            val ch = child.measuredHeight
            if (x > 0 && mode != MeasureSpec.UNSPECIFIED && x + hGap + cw > avail) {
                y += rowH + vGap
                x = 0
                rowH = 0
            }
            if (x > 0) x += hGap
            x += cw
            maxW = maxOf(maxW, x)
            rowH = maxOf(rowH, ch)
        }
        val w = maxOf(maxW + paddingLeft + paddingRight, suggestedMinimumWidth)
        val h = y + rowH + paddingTop + paddingBottom
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val right = r - l - paddingRight
        var x = paddingLeft
        var y = paddingTop
        var rowH = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            val cw = child.measuredWidth
            val ch = child.measuredHeight
            if (x > paddingLeft && x + hGap + cw > right) {
                y += rowH + vGap
                x = paddingLeft
                rowH = 0
            }
            if (x > paddingLeft) x += hGap
            child.layout(x, y, x + cw, y + ch)
            x += cw
            rowH = maxOf(rowH, ch)
        }
    }
}

private data class HealthMetric(
    val kind: String,
    val icon: String,
    val title: String,
    val value: String,
    val detail: String,
)

private fun SettingsActivity.healthAccent(kind: String): Int =
    when (kind) {
        "steps" -> if (m3.dark) 0xFF6CB8FF.toInt() else 0xFF0A63D6.toInt()
        "energy",
        "awake" -> if (m3.dark) 0xFFFFB45E.toInt() else 0xFFB45309.toInt()
        "sleep" -> if (m3.dark) 0xFFB7A6FF.toInt() else 0xFF5B4BD6.toInt()
        "heart" -> if (m3.dark) 0xFFFF8FA8.toInt() else 0xFFC9184A.toInt()
        "deep" -> if (m3.dark) 0xFF9B98FF.toInt() else 0xFF4338CA.toInt()
        "light" -> if (m3.dark) 0xFF7CC4FF.toInt() else 0xFF0369A1.toInt()
        "rem" -> if (m3.dark) 0xFFF0A6FF.toInt() else 0xFF9333EA.toInt()
        "body" -> if (m3.dark) 0xFF5EEAD4.toInt() else 0xFF0F766E.toInt()
        else -> m3.onSurfaceVariant
    }

private fun SettingsActivity.healthBadgeColor(accent: Int): Int =
    if (m3.dark) blend(accent, Color.BLACK, 0.42f) else accent

private fun SettingsActivity.healthChip(
    label: CharSequence,
    icon: String? = null,
    accent: Int = m3.onSurfaceVariant,
): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rounded(blend(m3.surfaceContainer, accent, if (m3.dark) 0.22f else 0.13f), 15 * dp)
        setPaddingRelative((9 * dp).roundToInt(), (4 * dp).roundToInt(), (10 * dp).roundToInt(), (4 * dp).roundToInt())
        minimumHeight = (28 * dp).roundToInt()
        if (icon != null) {
            addView(
                ImageView(context).apply {
                    setImageDrawable(symbol(icon, accent, 13f))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((15 * dp).roundToInt(), (15 * dp).roundToInt()).apply {
                    marginEnd = (5 * dp).roundToInt()
                },
            )
        }
        addView(
            text(label, 12f, m3.onSurface, medium = true).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
        )
    }

private fun SettingsActivity.healthHeroChip(label: CharSequence, icon: String? = null): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = rounded(0x33000000, 15 * dp)
        setPaddingRelative((9 * dp).roundToInt(), (4 * dp).roundToInt(), (10 * dp).roundToInt(), (4 * dp).roundToInt())
        minimumHeight = (28 * dp).roundToInt()
        if (icon != null) {
            addView(
                ImageView(context).apply {
                    setImageDrawable(symbol(icon, Color.WHITE, 13f))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((15 * dp).roundToInt(), (15 * dp).roundToInt()).apply {
                    marginEnd = (5 * dp).roundToInt()
                },
            )
        }
        addView(
            text(label, 11.5f, Color.WHITE, medium = true).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
        )
    }

private fun SettingsActivity.healthPillButton(
    label: String,
    icon: String?,
    bg: Int,
    fg: Int,
    onClick: () -> Unit,
): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = (40 * dp).roundToInt()
        setPaddingRelative((14 * dp).roundToInt(), 0, (15 * dp).roundToInt(), 0)
        background = pressable(rounded(bg, 20 * dp), 20 * dp, fg)
        contentDescription = label
        if (icon != null) {
            addView(
                ImageView(context).apply {
                    setImageDrawable(symbol(icon, fg, 15f))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((18 * dp).roundToInt(), (18 * dp).roundToInt()).apply {
                    marginEnd = (6 * dp).roundToInt()
                },
            )
        }
        addView(text(label, 13f, fg, medium = true).apply { maxLines = 1 })
        setOnClickListener { onClick() }
    }

private fun SettingsActivity.healthChipRow(chips: List<View>, topDp: Int = 8): View =
    WrapRow(this, (6 * dp).roundToInt(), (6 * dp).roundToInt()).apply {
        setPadding(0, (topDp * dp).roundToInt(), 0, 0)
        chips.forEach { addView(it) }
    }

private fun SettingsActivity.healthDivider(insetDp: Int = 16): View =
    View(this).apply {
        setBackgroundColor(m3.outlineVariant)
        layoutParams =
            LinearLayout.LayoutParams(-1, maxOf(1, dp.roundToInt())).apply {
                marginStart = (insetDp * dp).roundToInt()
                marginEnd = (insetDp * dp).roundToInt()
            }
    }

private fun SettingsActivity.healthCard(): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardFace(24 * dp, m3)
    }

private fun SettingsActivity.healthCardParams(topDp: Int = 0, bottomDp: Int = 8): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(
            (16 * dp).roundToInt(),
            (topDp * dp).roundToInt(),
            (16 * dp).roundToInt(),
            (bottomDp * dp).roundToInt(),
        )
    }

private fun SettingsActivity.healthSectionHeader(
    list: LinearLayout,
    icon: String,
    kind: String,
    title: String,
    trailing: String? = null,
) {
    val accent = healthAccent(kind)
    list.addView(
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(
                (32 * dp).roundToInt(),
                (20 * dp).roundToInt(),
                (24 * dp).roundToInt(),
                (8 * dp).roundToInt(),
            )
            addView(
                ImageView(context).apply {
                    setImageDrawable(settingsBadge(icon, healthBadgeColor(accent), 30f))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((30 * dp).roundToInt(), (30 * dp).roundToInt()),
            )
            addView(
                text(title, 17f, m3.onSurface, medium = true).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = (10 * dp).roundToInt() },
            )
            if (trailing != null) addView(healthChip(trailing, accent = accent))
        },
    )
}

private fun SettingsActivity.healthHighlights(items: List<Pair<String, String>>): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
        items.forEachIndexed { index, (label, value) ->
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(text(label, 11.5f, m3.onSurfaceVariant, medium = true))
                    addView(
                        text(value, if (items.size > 2) 18f else 20f, m3.onSurface, medium = true).apply {
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            setPadding(0, (3 * dp).roundToInt(), 0, 0)
                        },
                    )
                },
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (index > 0) marginStart = (12 * dp).roundToInt()
                },
            )
        }
    }

private fun SettingsActivity.healthEmptyRow(): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding((16 * dp).roundToInt(), (16 * dp).roundToInt(), (16 * dp).roundToInt(), (16 * dp).roundToInt())
        addView(
            ImageView(context).apply {
                setImageDrawable(symbol("info", m3.onSurfaceVariant, 18f))
                scaleType = ImageView.ScaleType.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((20 * dp).roundToInt(), (20 * dp).roundToInt()).apply {
                marginEnd = (8 * dp).roundToInt()
            },
        )
        addView(text(getString(R.string.health_no_records), 13f, m3.onSurfaceVariant))
    }

private fun SettingsActivity.healthHero(
    list: LinearLayout,
    snapshot: ZeppHealthSnapshot?,
    error: String?,
    loading: Boolean,
) {
    val start = if (m3.dark) 0xFF8E1440.toInt() else 0xFFC2185B.toInt()
    val end = if (m3.dark) 0xFF8A2C0A.toInt() else 0xFFC2410C.toInt()
    val hero =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background =
                GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(start, end)).apply {
                    cornerRadius = 28 * dp
                }
            setPadding((20 * dp).roundToInt(), (18 * dp).roundToInt(), (20 * dp).roundToInt(), (16 * dp).roundToInt())
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(
                        LinearLayout(context).apply {
                            orientation = LinearLayout.VERTICAL
                            val heroTitle =
                                if (healthDays == 7) getString(R.string.health_hero_title)
                                else getString(R.string.health_hero_title_days, healthDays)
                            addView(
                                text(heroTitle, 28f, Color.WHITE, medium = true).apply {
                                    maxLines = 1
                                    ellipsize = TextUtils.TruncateAt.END
                                },
                            )
                            addView(
                                text(getString(R.string.health_hero_subtitle_days, healthDays), 13f, Color.WHITE)
                                    .apply {
                                        setPadding(0, (4 * dp).roundToInt(), 0, 0)
                                        maxLines = 2
                                        ellipsize = TextUtils.TruncateAt.END
                                    },
                            )
                        },
                        LinearLayout.LayoutParams(0, -2, 1f),
                    )
                    addView(
                        ImageView(context).apply {
                            setImageDrawable(symbol("heart", Color.WHITE, 30f))
                            scaleType = ImageView.ScaleType.CENTER
                            background =
                                GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setColor(0x33FFFFFF)
                                }
                            contentDescription = null
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        },
                        LinearLayout.LayoutParams((60 * dp).roundToInt(), (60 * dp).roundToInt()).apply {
                            marginStart = (12 * dp).roundToInt()
                        },
                    )
                },
            )
            addView(
                WrapRow(context, (6 * dp).roundToInt(), (6 * dp).roundToInt()).apply {
                    setPadding(0, (14 * dp).roundToInt(), 0, 0)
                    addView(healthHeroChip(getString(R.string.health_chip_on_device), "shield"))
                    when {
                        loading -> addView(healthHeroChip(getString(R.string.health_refreshing), "refresh"))
                        error != null && snapshot == null ->
                            addView(healthHeroChip(getString(R.string.health_chip_unavailable), "info"))
                        snapshot != null -> addView(healthHeroChip(getString(R.string.health_chip_from_zepp), "check"))
                    }
                    if (!loading) {
                        for (daysOption in listOf(7, 14, 30)) {
                            val selected = healthDays == daysOption
                            addView(
                                healthPillButton(
                                    getString(R.string.health_range_days, daysOption),
                                    null,
                                    if (selected) Color.WHITE else 0x33FFFFFF,
                                    if (selected) (if (m3.dark) 0xFF7A1536.toInt() else 0xFFB11646.toInt())
                                    else Color.WHITE,
                                ) {
                                    if (healthDays != daysOption) {
                                        healthDays = daysOption
                                        requestHealthRefresh(force = true)
                                    }
                                },
                            )
                        }
                        addView(
                            healthPillButton(
                                getString(R.string.health_refresh_button),
                                "refresh",
                                Color.WHITE,
                                if (m3.dark) 0xFF7A1536.toInt() else 0xFFB11646.toInt(),
                            ) {
                                requestHealthRefresh()
                            },
                        )
                        if (snapshot != null) {
                            addView(
                                healthPillButton(
                                    getString(R.string.health_share_button),
                                    "share",
                                    0x33FFFFFF,
                                    Color.WHITE,
                                ) {
                                    shareHealthSummary(snapshot)
                                },
                            )
                        }
                    }
                },
            )
        }
    list.addView(
        hero,
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins((16 * dp).roundToInt(), (12 * dp).roundToInt(), (16 * dp).roundToInt(), (8 * dp).roundToInt())
        },
    )
}

private fun SettingsActivity.healthLoadingCard(list: LinearLayout) {
    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardFace(24 * dp, m3)
            setPadding((16 * dp).roundToInt(), (16 * dp).roundToInt(), (16 * dp).roundToInt(), (16 * dp).roundToInt())
            addView(
                ImageView(context).apply {
                    setImageDrawable(symbol("refresh", Color.WHITE, 22f))
                    scaleType = ImageView.ScaleType.CENTER
                    background =
                        GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(healthBadgeColor(healthAccent("steps")))
                        }
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((46 * dp).roundToInt(), (46 * dp).roundToInt()),
            )
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((12 * dp).roundToInt(), 0, 0, 0)
                    addView(text(getString(R.string.health_loading), 16f, m3.onSurface, medium = true))
                    addView(
                        text(getString(R.string.health_loading_info), 13f, m3.onSurfaceVariant).apply {
                            setPadding(0, (3 * dp).roundToInt(), 0, 0)
                        },
                    )
                },
                LinearLayout.LayoutParams(0, -2, 1f),
            )
        }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.healthErrorCard(list: LinearLayout, message: String) {
    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(m3.errorContainer, 24 * dp)
            setPadding((18 * dp).roundToInt(), (18 * dp).roundToInt(), (18 * dp).roundToInt(), (16 * dp).roundToInt())
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(
                        ImageView(context).apply {
                            setImageDrawable(symbol("info", m3.onError, 22f))
                            scaleType = ImageView.ScaleType.CENTER
                            background =
                                GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setColor(m3.error)
                                }
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        },
                        LinearLayout.LayoutParams((44 * dp).roundToInt(), (44 * dp).roundToInt()),
                    )
                    addView(
                        LinearLayout(context).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding((12 * dp).roundToInt(), 0, 0, 0)
                            addView(
                                text(getString(R.string.health_error_title), 16f, m3.onErrorContainer, medium = true),
                            )
                            addView(
                                text(message, 13f, m3.onErrorContainer).apply {
                                    setPadding(0, (3 * dp).roundToInt(), 0, 0)
                                    setLineSpacing(0f, 1.1f)
                                },
                            )
                        },
                        LinearLayout.LayoutParams(0, -2, 1f),
                    )
                },
            )
            addView(
                healthPillButton(getString(R.string.health_retry), "refresh", m3.error, m3.onError) {
                    requestHealthRefresh()
                },
                LinearLayout.LayoutParams(-2, -2).apply {
                    topMargin = (12 * dp).roundToInt()
                    marginStart = (56 * dp).roundToInt()
                },
            )
        }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.healthNoticeCard(list: LinearLayout, message: String) {
    val accent = m3.error
    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = rounded(blend(m3.surfaceContainer, accent, if (m3.dark) 0.20f else 0.10f), 18 * dp)
            setPadding((14 * dp).roundToInt(), (12 * dp).roundToInt(), (14 * dp).roundToInt(), (12 * dp).roundToInt())
            addView(
                ImageView(context).apply {
                    setImageDrawable(symbol("info", accent, 18f))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams((20 * dp).roundToInt(), (20 * dp).roundToInt()).apply {
                    marginEnd = (8 * dp).roundToInt()
                },
            )
            addView(
                text(message, 13f, m3.onSurface).apply { setLineSpacing(0f, 1.1f) },
                LinearLayout.LayoutParams(0, -2, 1f),
            )
        }
    list.addView(card, healthCardParams(bottomDp = 6))
}

private fun SettingsActivity.healthMetrics(snapshot: ZeppHealthSnapshot): List<HealthMetric> {
    val out = ArrayList<HealthMetric>()
    snapshot.activity?.let { activity ->
        val steps = activity.averageSteps.ifBlank { activity.days.lastOrNull()?.stepsText.orEmpty() }
        if (steps.isNotBlank()) {
            out +=
                HealthMetric(
                    kind = "steps",
                    icon = "steps",
                    title = getString(R.string.health_metric_steps),
                    value = steps,
                    detail =
                        getString(
                            if (activity.averageSteps.isNotBlank()) R.string.health_metric_daily_average
                            else R.string.health_metric_latest,
                        ),
                )
        }
        val energy = activity.averageActiveEnergy.ifBlank { activity.days.lastOrNull()?.activeEnergy.orEmpty() }
        if (energy.isNotBlank()) {
            out +=
                HealthMetric(
                    kind = "energy",
                    icon = "flame",
                    title = getString(R.string.health_metric_active),
                    value = energy,
                    detail =
                        getString(
                            if (activity.averageActiveEnergy.isNotBlank()) R.string.health_metric_daily_average
                            else R.string.health_metric_latest,
                        ),
                )
        }
    }
    snapshot.sleep?.let { sleep ->
        val sleepAvg = sleep.averageDuration.ifBlank { sleep.days.lastOrNull()?.duration.orEmpty() }
        if (sleepAvg.isNotBlank()) {
            out +=
                HealthMetric(
                    kind = "sleep",
                    icon = "bed",
                    title = getString(R.string.health_metric_sleep),
                    value = prettyDuration(sleepAvg),
                    detail =
                        getString(
                            if (sleep.averageDuration.isNotBlank()) R.string.health_metric_nightly_average
                            else R.string.health_metric_latest,
                        ),
                )
        }
    }
    snapshot.heart?.let { heart ->
        val latest = heart.days.lastOrNull()
        val restingDay = heart.days.asReversed().firstOrNull { it.restingHeartRate.isNotBlank() }
        val resting = restingDay?.restingHeartRate.orEmpty()
        val value = resting.ifBlank { latest?.average.orEmpty() }
        if (value.isNotBlank()) {
            out +=
                HealthMetric(
                    kind = "heart",
                    icon = "pulse",
                    title =
                        getString(
                            if (resting.isNotBlank()) R.string.health_metric_heart_resting
                            else R.string.health_metric_heart_average,
                        ),
                    value = value,
                    detail = getString(R.string.health_metric_latest),
                )
        }
    }
    return out
}

private fun SettingsActivity.healthMetricTile(metric: HealthMetric, wide: Boolean): View {
    val accent = healthAccent(metric.kind)
    val bg = blend(m3.surfaceContainer, accent, if (m3.dark) 0.16f else 0.08f)
    return LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(bg, 22 * dp, blend(bg, accent, if (m3.dark) 0.35f else 0.22f), dp)
        setPadding((14 * dp).roundToInt(), (14 * dp).roundToInt(), (14 * dp).roundToInt(), (13 * dp).roundToInt())
        addView(
            ImageView(context).apply {
                setImageDrawable(symbol(metric.icon, Color.WHITE, 19f))
                scaleType = ImageView.ScaleType.CENTER
                background =
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(healthBadgeColor(accent))
                    }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((38 * dp).roundToInt(), (38 * dp).roundToInt()),
        )
        addView(
            text(metric.title, 12f, m3.onSurfaceVariant, medium = true).apply {
                setPadding(0, (10 * dp).roundToInt(), 0, 0)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            },
        )
        addView(
            text(metric.value, if (wide) 21f else 24f, m3.onSurface, medium = true).apply {
                setPadding(0, (2 * dp).roundToInt(), 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
        )
        addView(
            text(metric.detail, 11f, m3.onSurfaceVariant).apply {
                setPadding(0, (2 * dp).roundToInt(), 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            },
        )
    }
}

private fun SettingsActivity.healthMetricGrid(list: LinearLayout, metrics: List<HealthMetric>) {
    if (metrics.isEmpty()) return
    val columns = if (resources.configuration.screenWidthDp >= 900) 4 else 2
    metrics.chunked(columns).forEachIndexed { rowIndex, items ->
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0 until columns) {
            val lp =
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (i > 0) marginStart = (10 * dp).roundToInt()
                }
            if (i < items.size) row.addView(healthMetricTile(items[i], wide = columns == 4), lp)
            else row.addView(View(this), lp)
        }
        list.addView(
            row,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(
                    (16 * dp).roundToInt(),
                    if (rowIndex == 0) (4 * dp).roundToInt() else 0,
                    (16 * dp).roundToInt(),
                    (10 * dp).roundToInt(),
                )
            },
        )
    }
}

/** A compact static 7-day bar chart drawn in code (no bitmap, blur or animation). */
private class HealthBarsView(
    context: Context,
    private val values: List<Float>,
    private val labels: List<String>,
    private val accent: Int,
    private val labelColor: Int,
    private val density: Float,
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bar = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (116f * density).roundToInt()
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val count = values.size
        if (count == 0) return
        val top = 8f * density
        val labelBand = 24f * density
        val bottom = height - labelBand
        val chartHeight = maxOf(1f, bottom - top)
        val slot = width.toFloat() / count
        val barWidth = minOf(22f * density, slot * 0.46f)
        val maxValue = values.maxOrNull()?.takeIf { it > 0f } ?: 1f
        val highlight = values.indexOfLast { it > 0f }
        for (index in 0 until count) {
            val value = values[index]
            val centerX = slot * index + slot / 2f
            paint.style = Paint.Style.FILL
            paint.color = accent
            if (value <= 0f) {
                paint.alpha = 46
                bar.set(centerX - barWidth / 2f, bottom - 2f * density, centerX + barWidth / 2f, bottom)
            } else {
                paint.alpha = if (index == highlight) 255 else 120
                val barHeight = maxOf(3.5f * density, chartHeight * (value / maxValue))
                bar.set(centerX - barWidth / 2f, bottom - barHeight, centerX + barWidth / 2f, bottom)
            }
            val radius = minOf(barWidth / 2f, 6f * density)
            canvas.drawRoundRect(bar, radius, radius, paint)
            paint.alpha = 255
            paint.color = labelColor
            paint.textSize = 10.5f * resources.displayMetrics.scaledDensity
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(labels.getOrElse(index) { "" }, centerX, height - 5f * density, paint)
        }
    }
}

private fun SettingsActivity.healthChart(
    title: String,
    kind: String,
    values: List<Float?>,
    labels: List<String>,
): View? {
    val numeric = values.map { it ?: 0f }
    if (numeric.none { it > 0f }) return null
    return HealthBarsView(this, numeric, labels, healthAccent(kind), m3.onSurfaceVariant, dp).apply {
        contentDescription = getString(R.string.health_chart_desc, title, numeric.size)
        layoutParams =
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins((12 * dp).roundToInt(), (2 * dp).roundToInt(), (12 * dp).roundToInt(), (4 * dp).roundToInt())
            }
    }
}

private fun SettingsActivity.renderActivity(list: LinearLayout, summary: ActivitySummary) {
    healthSectionHeader(
        list,
        "steps",
        "steps",
        getString(R.string.health_activity),
        summary.days.size.takeIf { it > 0 }?.let { getString(R.string.health_chip_days, it) },
    )
    val card = healthCard()
    val highlights = buildList {
        if (summary.averageSteps.isNotBlank()) add(getString(R.string.health_avg_steps_label) to summary.averageSteps)
        if (summary.averageActiveEnergy.isNotBlank())
            add(getString(R.string.health_avg_active_label) to summary.averageActiveEnergy)
    }
    var hasTop = false
    if (highlights.isNotEmpty()) {
        card.addView(healthHighlights(highlights))
        hasTop = true
    }
    healthChart(
            getString(R.string.health_activity),
            "steps",
            summary.days.map { leadingNumber(it.stepsText) },
            summary.days.map { dayOfMonthLabel(it.date) },
        )
        ?.let {
            card.addView(it)
            hasTop = true
        }
    if (hasTop && summary.days.isNotEmpty()) card.addView(healthDivider())
    if (summary.days.isEmpty()) {
        card.addView(healthEmptyRow())
    } else {
        summary.days.asReversed().forEachIndexed { index, day ->
            if (index > 0) card.addView(healthDivider())
            card.addView(activityDayRow(day))
        }
    }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.activityDayRow(day: ActivityDay): View {
    val column =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
        }
    val header =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    header.addView(
        text(friendlyHealthDate(day.date).ifEmpty { day.date }, 14f, m3.onSurfaceVariant, medium = true),
        LinearLayout.LayoutParams(0, -2, 1f),
    )
    if (day.stepsText.isNotBlank()) {
        header.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
                addView(
                    text(day.stepsText, 20f, m3.onSurface, medium = true).apply {
                        gravity = Gravity.END
                        maxLines = 1
                    },
                )
                addView(
                    text(getString(R.string.health_label_steps), 11f, m3.onSurfaceVariant).apply {
                        gravity = Gravity.END
                    },
                )
            },
        )
    }
    column.addView(header)
    val chips = ArrayList<View>()
    if (day.activeEnergy.isNotBlank())
        chips += healthChip(getString(R.string.health_active_energy, day.activeEnergy), "flame", healthAccent("energy"))
    if (day.restingEnergy.isNotBlank())
        chips +=
            healthChip(getString(R.string.health_resting_energy, day.restingEnergy), "flame", healthAccent("energy"))
    for ((key, value) in day.heartRateZones) chips +=
        healthChip(
            getString(R.string.health_zone, heartZoneLabel(key), prettyDuration(value)),
            "heart",
            healthAccent("heart"),
        )
    when {
        chips.isNotEmpty() -> column.addView(healthChipRow(chips))
        day.stepsText.isBlank() ->
            column.addView(
                text(getString(R.string.health_no_records), 13f, m3.onSurfaceVariant).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                },
            )
    }
    return column
}

private fun SettingsActivity.sleepStageAccent(stage: String): Int =
    when (stage.lowercase(java.util.Locale.ROOT)) {
        "deep" -> healthAccent("deep")
        "light" -> healthAccent("light")
        "rem" -> healthAccent("rem")
        "awake" -> healthAccent("awake")
        else -> healthAccent("sleep")
    }

private fun SettingsActivity.renderSleep(list: LinearLayout, summary: SleepSummary) {
    healthSectionHeader(
        list,
        "moon",
        "sleep",
        getString(R.string.health_sleep),
        summary.days.size.takeIf { it > 0 }?.let { getString(R.string.health_chip_days, it) },
    )
    val card = healthCard()
    var hasTop = false
    if (summary.averageDuration.isNotBlank()) {
        card.addView(
            healthHighlights(
                listOf(getString(R.string.health_avg_sleep_label) to prettyDuration(summary.averageDuration)),
            ),
        )
        hasTop = true
    }
    healthChart(
            getString(R.string.health_sleep),
            "sleep",
            summary.days.map { durationMinutes(it.duration) },
            summary.days.map { dayOfMonthLabel(it.date) },
        )
        ?.let {
            card.addView(it)
            hasTop = true
        }
    if (hasTop && summary.days.isNotEmpty()) card.addView(healthDivider())
    if (summary.days.isEmpty()) {
        card.addView(healthEmptyRow())
    } else {
        summary.days.asReversed().forEachIndexed { index, day ->
            if (index > 0) card.addView(healthDivider())
            card.addView(sleepDayRow(day))
        }
    }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.sleepDayRow(day: SleepDay): View {
    val column =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
        }
    val header =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    header.addView(
        text(friendlyHealthDate(day.date).ifEmpty { day.date }, 14f, m3.onSurfaceVariant, medium = true),
        LinearLayout.LayoutParams(0, -2, 1f),
    )
    if (day.duration.isNotBlank()) {
        header.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
                addView(
                    text(prettyDuration(day.duration), 20f, m3.onSurface, medium = true).apply {
                        gravity = Gravity.END
                        maxLines = 1
                    },
                )
                addView(
                    text(getString(R.string.health_label_sleep), 11f, m3.onSurfaceVariant).apply {
                        gravity = Gravity.END
                    },
                )
            },
        )
    }
    column.addView(header)
    val chips = ArrayList<View>()
    val asleep = clockTime(day.fallAsleepTime)
    val wake = clockTime(day.wakeUpTime)
    if (asleep.isNotEmpty() && wake.isNotEmpty())
        chips += healthChip(getString(R.string.health_sleep_time, asleep, wake), "clock", healthAccent("sleep"))
    for (stage in day.stages) chips +=
        healthChip(
            getString(R.string.health_sleep_stage, sleepStageLabel(stage.name), prettyDuration(stage.duration)),
            "moon",
            sleepStageAccent(stage.name),
        )
    if (day.heartRate.isNotBlank())
        chips += healthChip(getString(R.string.health_sleep_hr, day.heartRate), "heart", healthAccent("heart"))
    if (day.restingHeartRate.isNotBlank())
        chips +=
            healthChip(
                getString(R.string.health_sleep_resting_hr, day.restingHeartRate),
                "heart",
                healthAccent("heart"),
            )
    when {
        chips.isNotEmpty() -> column.addView(healthChipRow(chips))
        day.duration.isBlank() ->
            column.addView(
                text(getString(R.string.health_no_records), 13f, m3.onSurfaceVariant).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                },
            )
    }
    return column
}

private fun SettingsActivity.renderHeart(list: LinearLayout, summary: HeartSummary) {
    healthSectionHeader(
        list,
        "pulse",
        "heart",
        getString(R.string.health_heart),
        summary.days.size.takeIf { it > 0 }?.let { getString(R.string.health_chip_days, it) },
    )
    val card = healthCard()
    if (summary.days.isEmpty()) {
        card.addView(healthEmptyRow())
    } else {
        val chart =
            healthChart(
                getString(R.string.health_heart),
                "heart",
                summary.days.map { leadingNumber(it.average) },
                summary.days.map { dayOfMonthLabel(it.date) },
            )
        if (chart != null) {
            card.addView(chart)
            card.addView(healthDivider())
        }
        summary.days.asReversed().forEachIndexed { index, day ->
            if (index > 0) card.addView(healthDivider())
            card.addView(heartDayRow(day))
        }
    }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.heartDayRow(day: HeartDay): View {
    val column =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
        }
    val header =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    header.addView(
        text(friendlyHealthDate(day.date).ifEmpty { day.date }, 14f, m3.onSurfaceVariant, medium = true),
        LinearLayout.LayoutParams(0, -2, 1f),
    )
    if (day.average.isNotBlank()) {
        header.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
                addView(
                    text(day.average, 20f, m3.onSurface, medium = true).apply {
                        gravity = Gravity.END
                        maxLines = 1
                    },
                )
                addView(
                    text(getString(R.string.health_label_average), 11f, m3.onSurfaceVariant).apply {
                        gravity = Gravity.END
                    },
                )
            },
        )
    }
    column.addView(header)
    val chips = ArrayList<View>()
    if (day.range.isNotBlank())
        chips += healthChip(getString(R.string.health_heart_range, day.range), "pulse", healthAccent("heart"))
    if (day.restingHeartRate.isNotBlank())
        chips +=
            healthChip(getString(R.string.health_heart_resting, day.restingHeartRate), "heart", healthAccent("heart"))
    when {
        chips.isNotEmpty() -> column.addView(healthChipRow(chips))
        day.average.isBlank() ->
            column.addView(
                text(getString(R.string.health_no_records), 13f, m3.onSurfaceVariant).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                },
            )
    }
    return column
}

private fun SettingsActivity.renderBody(list: LinearLayout, body: BodySummary) {
    healthSectionHeader(
        list,
        "person",
        "body",
        getString(R.string.health_body),
        body.date.takeIf { it.isNotBlank() }?.let { friendlyHealthDate(it) },
    )
    val card = healthCard()
    val highlights = buildList {
        if (body.weight.isNotBlank()) add(getString(R.string.health_body_weight) to weightDisplay(body.weight))
        if (body.bmi.isNotBlank()) add(getString(R.string.health_body_bmi) to body.bmi)
        if (body.bodyFatPercentage.isNotBlank()) add(getString(R.string.health_body_fat) to body.bodyFatPercentage)
    }
    var hasTop = false
    if (highlights.isNotEmpty()) {
        card.addView(healthHighlights(highlights))
        hasTop = true
    }
    val accent = healthAccent("body")
    val chips = ArrayList<View>()
    fun chip(label: String, value: String, icon: String = "person") {
        if (value.isBlank()) return
        chips += healthChip(getString(R.string.health_zone, label, value), icon, accent)
    }
    chip(getString(R.string.health_body_lean), body.leanBodyMass)
    chip(getString(R.string.health_body_muscle), body.muscle)
    chip(getString(R.string.health_body_bone), body.boneMass)
    chip(getString(R.string.health_body_moisture), body.moisture)
    chip(getString(R.string.health_body_protein), body.proteinRate)
    chip(getString(R.string.health_body_visceral), body.visceralFat)
    chip(getString(R.string.health_body_height), body.height)
    chip(getString(R.string.health_body_age), body.age)
    chip(getString(R.string.health_body_gender), body.gender)
    if (chips.isNotEmpty()) {
        if (hasTop) card.addView(healthDivider())
        card.addView(
            WrapRow(this, (6 * dp).roundToInt(), (6 * dp).roundToInt()).apply {
                setPadding(
                    (16 * dp).roundToInt(),
                    (14 * dp).roundToInt(),
                    (16 * dp).roundToInt(),
                    (14 * dp).roundToInt(),
                )
                chips.forEach { addView(it) }
            },
        )
    } else if (!hasTop) {
        card.addView(healthEmptyRow())
    }
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.healthSources(list: LinearLayout) {
    healthSectionHeader(list, "apps", "steps", getString(R.string.health_sources))
    val card = healthCard()
    card.addView(
        healthSourceRow(
            ZEPP_PACKAGE,
            "chart",
            "steps",
            getString(R.string.health_open_zepp),
            getString(R.string.health_open_zepp_info),
        ) {
            openHealthSource(ZEPP_PACKAGE, R.string.health_zepp_name)
        },
    )
    card.addView(healthDivider())
    card.addView(
        healthSourceRow(
            HUAWEI_HEALTH_PACKAGE,
            "heart",
            "heart",
            getString(R.string.health_open_huawei),
            getString(R.string.health_open_huawei_info),
        ) {
            openHealthSource(HUAWEI_HEALTH_PACKAGE, R.string.health_huawei_name)
        },
    )
    list.addView(card, healthCardParams(bottomDp = 8))
}

private fun SettingsActivity.healthSourceRow(
    packageName: String,
    fallbackIcon: String,
    fallbackKind: String,
    title: String,
    summary: String,
    onClick: () -> Unit,
): View {
    val appIcon = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = (64 * dp).roundToInt()
        setPaddingRelative(
            (16 * dp).roundToInt(),
            (10 * dp).roundToInt(),
            (16 * dp).roundToInt(),
            (10 * dp).roundToInt(),
        )
        background = pressable(null)
        setOnClickListener { onClick() }
        addView(
            ImageView(context).apply {
                if (appIcon != null) {
                    setImageDrawable(appIcon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                } else {
                    setImageDrawable(settingsBadge(fallbackIcon, healthBadgeColor(healthAccent(fallbackKind)), 38f))
                    scaleType = ImageView.ScaleType.CENTER
                }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((38 * dp).roundToInt(), (38 * dp).roundToInt()).apply {
                marginEnd = (12 * dp).roundToInt()
            },
        )
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(
                    text(title, 16f, m3.onSurface, medium = true).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    },
                )
                addView(
                    text(summary, 13f, m3.onSurfaceVariant).apply {
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, (2 * dp).roundToInt(), 0, 0)
                    },
                )
            },
            LinearLayout.LayoutParams(0, -2, 1f),
        )
        addView(navChevron())
    }
}

private fun SettingsActivity.healthNotes(list: LinearLayout) {
    val card =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background =
                rounded(
                    blend(m3.surfaceContainer, m3.onSurface, if (m3.dark) 0.02f else 0.01f),
                    22 * dp,
                    m3.outlineVariant,
                    dp,
                )
            setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
            addView(healthNoteRow("shield", getString(R.string.health_privacy_note)))
            addView(
                View(this@healthNotes).apply { setBackgroundColor(m3.outlineVariant) },
                LinearLayout.LayoutParams(-1, maxOf(1, dp.roundToInt())).apply {
                    topMargin = (12 * dp).roundToInt()
                    bottomMargin = (12 * dp).roundToInt()
                },
            )
            addView(healthNoteRow("info", getString(R.string.health_huawei_note)))
        }
    list.addView(card, healthCardParams(topDp = 4, bottomDp = 16))
}

private fun SettingsActivity.healthNoteRow(icon: String, body: String): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.TOP
        addView(
            ImageView(context).apply {
                setImageDrawable(symbol(icon, m3.onSurfaceVariant, 18f))
                scaleType = ImageView.ScaleType.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((20 * dp).roundToInt(), (20 * dp).roundToInt()).apply {
                topMargin = (2 * dp).roundToInt()
                marginEnd = (10 * dp).roundToInt()
            },
        )
        addView(
            text(body, 13f, m3.onSurfaceVariant).apply {
                setLineSpacing(2 * dp, 1f)
                maxLines = 12
            },
            LinearLayout.LayoutParams(0, -2, 1f),
        )
    }

/**
 * Settings → Health: an on-demand, read-only view of Zepp's recent activity, sleep and heart data. It asks Zepp's
 * exported local broadcast receiver for the data directly, holds it only in memory, and never touches Health Connect,
 * the network or Huawei Health's gated data.
 */
fun SettingsActivity.healthPage(list: LinearLayout) {
    if (!healthRequested && !healthLoading) {
        healthRequested = true
        startHealthFetch()
    }
    val snapshot = healthSnapshot
    val error = healthError
    val loading = healthLoading
    healthHero(list, snapshot, error, loading)
    when {
        loading && snapshot == null -> healthLoadingCard(list)
        error != null && snapshot == null -> healthErrorCard(list, error)
        snapshot != null -> {
            if (!snapshot.errors.isNullOrEmpty()) {
                healthNoticeCard(list, getString(R.string.health_partial_errors, snapshot.errors.joinToString("\n")))
            } else if (error != null) {
                healthNoticeCard(list, error)
            }
            val metrics = healthMetrics(snapshot)
            if (metrics.isNotEmpty()) {
                val days =
                    maxOf(
                        snapshot.activity?.days?.size ?: 0,
                        snapshot.sleep?.days?.size ?: 0,
                        snapshot.heart?.days?.size ?: 0,
                    )
                healthSectionHeader(
                    list,
                    "chart",
                    "steps",
                    getString(R.string.health_overview),
                    days.takeIf { it > 0 }?.let { getString(R.string.health_chip_days, it) },
                )
                healthMetricGrid(list, metrics)
            }
            snapshot.activity?.let { renderActivity(list, it) }
            snapshot.sleep?.let { renderSleep(list, it) }
            snapshot.heart?.let { renderHeart(list, it) }
            snapshot.body?.takeIf { it.hasData }?.let { renderBody(list, it) }
        }
    }
    healthHuaweiKitSection(list, snapshot)
    healthSources(list)
    healthNotes(list)
}

private fun SettingsActivity.healthHuaweiKitSection(list: LinearLayout, snapshot: ZeppHealthSnapshot?) {
    val auth: HealthAuthState = healthWriter.checkAuthState(this)
    if (!auth.agConnectConfigured) return
    val queuedCount = healthWriter.pendingQueueCount(this)
    val badgeText =
        when {
            !auth.agConnectConfigured -> getString(R.string.health_kit_badge_setup)
            !auth.hmsAvailable -> getString(R.string.health_kit_badge_hms)
            !auth.canWrite -> getString(R.string.health_kit_badge_auth)
            else -> getString(R.string.health_kit_badge_ready)
        }
    healthSectionHeader(list, "heart", "heart", getString(R.string.health_kit_title), badgeText)

    val card = healthCard()
    val body =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).roundToInt(), (14 * dp).roundToInt(), (16 * dp).roundToInt(), (14 * dp).roundToInt())
        }

    val statusLine =
        when {
            !auth.agConnectConfigured -> getString(R.string.health_kit_not_configured)
            !auth.hmsAvailable -> getString(R.string.health_kit_hms_unavailable, auth.hmsStatusCode)
            !auth.signedIn -> getString(R.string.health_kit_sign_in_needed)
            !auth.canWrite -> getString(R.string.health_kit_scopes_missing, auth.missingWriteScopes.size)
            healthSyncing -> getString(R.string.health_kit_syncing)
            else -> getString(R.string.health_kit_ready_summary)
        }
    body.addView(text(statusLine, 13.5f, m3.onSurface).apply { setLineSpacing(2 * dp, 1f) })

    healthSyncStatus
        ?.takeIf { it.isNotBlank() }
        ?.let { msg ->
            body.addView(
                text(msg, 12.5f, healthAccent("steps"), medium = true).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                },
            )
        }
    healthSyncError
        ?.takeIf { it.isNotBlank() }
        ?.let { err ->
            body.addView(
                text(err, 12.5f, m3.error).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                    setLineSpacing(1 * dp, 1f)
                },
            )
        }
    healthTodaySteps
        ?.takeIf { it.isNotBlank() }
        ?.let { steps ->
            body.addView(
                text(getString(R.string.health_kit_today_steps, steps), 12.5f, m3.onSurfaceVariant).apply {
                    setPadding(0, (6 * dp).roundToInt(), 0, 0)
                },
            )
        }

    val actions =
        WrapRow(this, (8 * dp).roundToInt(), (8 * dp).roundToInt()).apply {
            setPadding(0, (12 * dp).roundToInt(), 0, 0)
        }
    when {
        !auth.agConnectConfigured -> Unit
        !auth.hmsAvailable -> {
            actions.addView(
                healthPillButton(
                    getString(R.string.health_kit_fix_hms),
                    "refresh",
                    healthAccent("heart"),
                    Color.WHITE,
                ) {
                    healthWriter.resolveHmsAvailability(this, REQ_HEALTH_KIT_HMS)
                },
            )
        }
        !auth.canWrite -> {
            actions.addView(
                healthPillButton(
                    getString(R.string.health_kit_authorize),
                    "shield",
                    healthAccent("heart"),
                    Color.WHITE,
                ) {
                    healthSyncError = null
                    runCatching { startActivityForResult(healthWriter.buildSignInIntent(this), REQ_HEALTH_KIT_SIGNIN) }
                        .onFailure { t ->
                            healthSyncError = t.message ?: getString(R.string.health_error_generic)
                            refresh()
                        }
                },
            )
        }
        else -> {
            if (!healthSyncing) {
                actions.addView(
                    healthPillButton(
                        getString(R.string.health_kit_sync_zepp),
                        "refresh",
                        healthAccent("heart"),
                        Color.WHITE,
                    ) {
                        syncZeppToHuaweiHealth(snapshot)
                    },
                )
                actions.addView(
                    healthPillButton(
                        getString(R.string.health_kit_read_today),
                        "steps",
                        blend(m3.surfaceContainer, healthAccent("steps"), if (m3.dark) 0.28f else 0.14f),
                        m3.onSurface,
                    ) {
                        readHuaweiTodaySteps()
                    },
                )
                if (queuedCount > 0) {
                    actions.addView(
                        healthPillButton(
                            getString(R.string.health_kit_retry_queue, queuedCount),
                            "refresh",
                            m3.errorContainer,
                            m3.onErrorContainer,
                        ) {
                            flushHuaweiHealthQueue()
                        },
                    )
                }
            }
        }
    }
    if (actions.childCount > 0) body.addView(actions)
    card.addView(body)
    list.addView(card, healthCardParams(bottomDp = 8))
}

internal fun SettingsActivity.onHealthKitAuthResult(resultCode: Int, data: Intent?) {
    if (resultCode != Activity.RESULT_OK && data == null) {
        healthSyncError = getString(R.string.health_kit_auth_cancelled)
        if (page == HEALTH) refresh()
        return
    }
    healthWriter.handleSignInResult(this, data) { result ->
        if (isFinishing || isDestroyed) return@handleSignInResult
        result
            .onSuccess { state ->
                healthSyncError =
                    if (state.canWrite) null
                    else getString(R.string.health_kit_scopes_missing, state.missingWriteScopes.size)
                if (state.canWrite) healthSyncStatus = getString(R.string.health_kit_authorized_ok)
            }
            .onFailure { t -> healthSyncError = t.message ?: getString(R.string.health_error_generic) }
        if (page == HEALTH) refresh()
    }
}

internal fun SettingsActivity.onHmsResolveResult() {
    if (page == HEALTH) refresh()
}

private fun SettingsActivity.syncZeppToHuaweiHealth(snapshot: ZeppHealthSnapshot?) {
    if (healthSyncing) return
    if (snapshot == null) {
        healthSyncError = getString(R.string.health_kit_no_zepp_data)
        refresh()
        return
    }
    val samples = zeppSnapshotToHealthSamples(snapshot)
    if (samples.isEmpty()) {
        healthSyncError = getString(R.string.health_kit_no_zepp_data)
        refresh()
        return
    }
    healthSyncing = true
    healthSyncError = null
    healthSyncStatus = null
    refresh()
    healthWriter.writeSamples(this, HealthWriteRequest(samples, upsertIfExists = true)) { result ->
        if (isFinishing || isDestroyed) return@writeSamples
        healthSyncing = false
        result
            .onSuccess { outcome ->
                healthSyncStatus =
                    getString(
                        R.string.health_kit_sync_done,
                        outcome.insertedCount,
                        outcome.updatedCount,
                        outcome.skippedIdempotentCount,
                    )
                healthSyncError = null
            }
            .onFailure { t ->
                healthSyncError =
                    if (t is HealthKitError && t.retryable) {
                        "${t.message} (${getString(R.string.health_kit_queued_hint)})"
                    } else {
                        t.message ?: getString(R.string.health_error_generic)
                    }
            }
        if (page == HEALTH) refresh()
    }
}

private fun SettingsActivity.readHuaweiTodaySteps() {
    if (healthSyncing) return
    healthSyncing = true
    healthSyncError = null
    refresh()
    healthWriter.readTodaySummation(this, HealthMetricType.STEPS_DELTA) { result ->
        if (isFinishing || isDestroyed) return@readTodaySummation
        healthSyncing = false
        result
            .onSuccess { sample ->
                val count = (sample?.value as? HealthValue.IntValue)?.value ?: 0
                healthTodaySteps = count.toString()
            }
            .onFailure { t -> healthSyncError = t.message ?: getString(R.string.health_error_generic) }
        if (page == HEALTH) refresh()
    }
}

private fun SettingsActivity.flushHuaweiHealthQueue() {
    if (healthSyncing) return
    healthSyncing = true
    healthSyncError = null
    refresh()
    healthWriter.flushPendingQueue(this) { result ->
        if (isFinishing || isDestroyed) return@flushPendingQueue
        healthSyncing = false
        result
            .onSuccess { count -> healthSyncStatus = getString(R.string.health_kit_queue_flushed, count) }
            .onFailure { t -> healthSyncError = t.message ?: getString(R.string.health_error_generic) }
        if (page == HEALTH) refresh()
    }
}

/** Starts one Zepp read on the main thread; late replies from older/superseded reads are ignored. */
internal fun SettingsActivity.startHealthFetch(force: Boolean = false) {
    if (healthLoading && !force) return
    val seq = ++healthRequestSeq
    healthLoading = true
    healthError = null
    val app = applicationContext
    ZeppClient.fetch(app, days = healthDays) { result ->
        if (isFinishing || isDestroyed || seq != healthRequestSeq) return@fetch
        healthLoading = false
        result
            .onSuccess { snapshot ->
                healthSnapshot = snapshot
                healthError = null
            }
            .onFailure { t -> healthError = healthErrorText(t) }
        if (page == HEALTH) refresh()
    }
}

/** Explicit user refresh: rebuild immediately to show the loading state, then ask Zepp. */
internal fun SettingsActivity.requestHealthRefresh(force: Boolean = false) {
    healthRequested = true
    if (healthLoading && !force) return
    startHealthFetch(force = force)
    refresh()
}

private fun SettingsActivity.shareHealthSummary(snapshot: ZeppHealthSnapshot) {
    val report = formatHealthExportMarkdown(snapshot, healthDays)
    val intent =
        Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.health_share_subject, healthDays))
            .putExtra(Intent.EXTRA_TEXT, report)
    runCatching { startActivity(Intent.createChooser(intent, getString(R.string.health_share_chooser))) }
        .onFailure { toast(getString(R.string.health_error_generic)) }
}

private fun SettingsActivity.healthErrorText(t: Throwable): String =
    when (t) {
        is ZeppNotInstalledException -> getString(R.string.health_zepp_missing)
        is ZeppTimeoutException -> getString(R.string.health_timeout)
        is ZeppHealthException -> t.message?.takeIf { it.isNotBlank() } ?: getString(R.string.health_error_generic)
        else -> t.message?.takeIf { it.isNotBlank() } ?: getString(R.string.health_error_generic)
    }

private fun SettingsActivity.openHealthSource(packageName: String, label: Int) {
    val intent = packageManager.getLaunchIntentForPackage(packageName)
    if (intent == null) {
        toast(getString(R.string.health_app_unavailable, getString(label)))
        return
    }
    runCatching { startActivity(intent) }
        .onFailure { toast(getString(R.string.health_app_unavailable, getString(label))) }
}
