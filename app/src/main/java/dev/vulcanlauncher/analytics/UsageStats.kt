package dev.vulcanlauncher.analytics

import java.util.Calendar
import java.util.TimeZone

/** The activity event kinds MiniPad reduces Android's UsageEvents to. */
enum class UsageEventKind {
    FOREGROUND,
    BACKGROUND,
    SCREEN_OFF,
}

/** One foreground/background/screen-off event from Android's local usage history. */
data class UsageEvent(
    val packageName: String,
    val activity: String,
    val kind: UsageEventKind,
    val timeMs: Long,
)

/** Coarse iOS-style Screen Time groups, assigned from each app's manifest category. */
enum class UsageCategory {
    PRODUCTIVITY_FINANCE,
    SOCIAL,
    ENTERTAINMENT,
    GAMES,
    UTILITIES,
    OTHER,
}

/** One app's foreground time over the window, with its per-day split (oldest day first, today last). */
data class AppUsage(
    val packageName: String,
    val weekMs: Long,
    val todayMs: Long,
    val dailyMs: List<Long>,
)

/**
 * Local midnights of the last [days] days ending with the day containing [nowMs], oldest first. Uses [zone] so a DST
 * change stays on real local midnights.
 */
fun weekStarts(nowMs: Long, days: Int = 7, zone: TimeZone = TimeZone.getDefault()): List<Long> {
    require(days > 0) { "days must be positive" }
    val cal = Calendar.getInstance(zone)
    cal.timeInMillis = nowMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val today = cal.timeInMillis
    return (days - 1 downTo 0).map { back ->
        cal.timeInMillis = today
        cal.add(Calendar.DAY_OF_MONTH, -back)
        cal.timeInMillis
    }
}

/** A foreground session clipped to the aggregation window. */
private data class ForegroundInterval(val packageName: String, val startMs: Long, val endMs: Long)

/**
 * Foreground intervals from [events], clipped to [windowStart]..[windowEnd]. One session per package starts at its
 * first foreground event, extends across activity handovers, and ends when the last foreground activity stops, the
 * screen turns off, or the window ends.
 */
private fun foregroundIntervals(
    events: List<UsageEvent>,
    windowStart: Long,
    windowEnd: Long,
): List<ForegroundInterval> {
    if (windowEnd <= windowStart) return emptyList()
    class Session(val start: Long) {
        val activities = HashSet<String>()
    }

    val active = HashMap<String, Session>()
    val intervals = ArrayList<ForegroundInterval>()
    fun add(pkg: String, from: Long, to: Long) {
        val start = maxOf(from, windowStart)
        val end = minOf(to, windowEnd)
        if (end > start) intervals += ForegroundInterval(pkg, start, end)
    }

    val ordered = events.filter { it.timeMs <= windowEnd && it.packageName.isNotEmpty() }.sortedBy { it.timeMs }
    for (event in ordered) {
        val pkg = event.packageName
        when (event.kind) {
            UsageEventKind.FOREGROUND -> {
                val session = active.getOrPut(pkg) { Session(event.timeMs) }
                session.activities += event.activity
            }
            UsageEventKind.BACKGROUND -> {
                val session = active[pkg] ?: continue
                if (!session.activities.remove(event.activity)) continue
                if (session.activities.isEmpty()) {
                    add(pkg, session.start, event.timeMs)
                    active.remove(pkg)
                }
            }
            UsageEventKind.SCREEN_OFF -> {
                for ((p, session) in active) add(p, session.start, event.timeMs)
                active.clear()
            }
        }
    }
    for ((pkg, session) in active) add(pkg, session.start, windowEnd)
    return intervals
}

/**
 * Foreground time per package from [events] within [dayStarts] (oldest local midnight first) up to [windowEnd].
 *
 * Intervals are clipped to the window, split across day boundaries, and counted once per package even while one
 * activity hands over to another (an active-activity set per package). A screen-off/keyguard event closes whatever was
 * foreground. Packages with no foreground time are omitted; results sort by weekly time, then package name.
 */
fun aggregateUsage(
    events: List<UsageEvent>,
    dayStarts: List<Long>,
    windowEnd: Long,
): List<AppUsage> {
    if (dayStarts.isEmpty() || windowEnd <= dayStarts.first()) return emptyList()
    val windowStart = dayStarts.first()
    val daily = HashMap<String, LongArray>()

    for (interval in foregroundIntervals(events, windowStart, windowEnd)) {
        val days = daily.getOrPut(interval.packageName) { LongArray(dayStarts.size) }
        for (i in dayStarts.indices) {
            val dayStart = maxOf(dayStarts[i], windowStart)
            val dayEnd =
                minOf(
                    if (i + 1 < dayStarts.size) dayStarts[i + 1] else windowEnd,
                    windowEnd,
                )
            if (dayEnd <= dayStart) continue
            val overlap = minOf(interval.endMs, dayEnd) - maxOf(interval.startMs, dayStart)
            if (overlap > 0) days[i] += overlap
        }
    }

    return daily.entries
        .map { (pkg, days) ->
            AppUsage(
                packageName = pkg,
                weekMs = days.sum(),
                todayMs = days.last(),
                dailyMs = days.toList(),
            )
        }
        .filter { it.weekMs > 0 }
        .sortedWith(compareByDescending<AppUsage> { it.weekMs }.thenBy { it.packageName })
}

/**
 * Foreground time per local hour (0..23) of the day starting at [dayStart], clipped to [windowEnd], grouped into
 * [UsageCategory] buckets. The result is 24 rows of [UsageCategory.entries] sizes. Packages that [categoryOf] maps to
 * null are ignored, so only the apps shown in the panel are charted.
 */
fun aggregateHourlyUsage(
    events: List<UsageEvent>,
    dayStart: Long,
    windowEnd: Long,
    categoryOf: (String) -> UsageCategory?,
    zone: TimeZone = TimeZone.getDefault(),
): List<LongArray> =
    aggregateHourlyUsage(events, dayStart, windowEnd, UsageCategory.entries.size, { categoryOf(it)?.ordinal }, zone)

/**
 * Generic hourly breakdown: 24 rows of [groupCount] slots, using [groupOf]'s 0..<[groupCount] index for each package
 * (or null to ignore it). Used both for category buckets and for the app-grouped fallback when the system provides no
 * app categories.
 */
fun aggregateHourlyUsage(
    events: List<UsageEvent>,
    dayStart: Long,
    windowEnd: Long,
    groupCount: Int,
    groupOf: (String) -> Int?,
    zone: TimeZone = TimeZone.getDefault(),
): List<LongArray> {
    val buckets = List(24) { LongArray(groupCount) }
    if (windowEnd <= dayStart || groupCount <= 0) return buckets
    val dayCal =
        Calendar.getInstance(zone).apply {
            timeInMillis = dayStart
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    val dayEnd = (dayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
    val limit = minOf(windowEnd, dayEnd)
    val cal = Calendar.getInstance(zone)
    for (interval in foregroundIntervals(events, dayStart, limit)) {
        val group = groupOf(interval.packageName) ?: continue
        if (group !in 0 until groupCount) continue
        var segStart = interval.startMs
        while (segStart < interval.endMs) {
            cal.timeInMillis = segStart
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.HOUR_OF_DAY, 1)
            var boundary = cal.timeInMillis
            // Calendar arithmetic always advances on a DST fall-back; guard against a frozen clock anyway.
            if (boundary <= segStart) boundary = segStart + 3_600_000L
            val segEnd = minOf(interval.endMs, boundary)
            buckets[hour][group] += segEnd - segStart
            segStart = segEnd
        }
    }
    return buckets
}
