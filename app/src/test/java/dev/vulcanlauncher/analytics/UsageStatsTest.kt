package dev.vulcanlauncher.analytics

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageStatsTest {
    @Test
    fun weekStartsReturnsSevenLocalMidnightsOldestFirst() {
        val utc = TimeZone.getTimeZone("UTC")
        val cal =
            Calendar.getInstance(utc).apply {
                clear()
                set(2026, Calendar.DECEMBER, 31, 15, 30, 0)
            }
        val starts = weekStarts(cal.timeInMillis, 7, utc)
        assertEquals(7, starts.size)
        val expected =
            listOf(
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 25)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 26)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 27)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 28)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 29)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 30)
                    }
                    .timeInMillis,
                Calendar.getInstance(utc)
                    .apply {
                        clear()
                        set(2026, Calendar.DECEMBER, 31)
                    }
                    .timeInMillis,
            )
        assertEquals(expected, starts)
        assertTrue(starts.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun aggregatesClippedPerDayForegroundTimePerPackage() {
        val days = listOf(1_000L, 2_000L, 3_000L)
        val events =
            listOf(
                // Already in the foreground before the window opens: clipped to the window start.
                UsageEvent("a", "x", UsageEventKind.FOREGROUND, 500),
                UsageEvent("a", "x", UsageEventKind.BACKGROUND, 1_500),
                // Activity handover inside one package counts once, not twice.
                UsageEvent("a", "x", UsageEventKind.FOREGROUND, 1_800),
                UsageEvent("a", "y", UsageEventKind.FOREGROUND, 1_900),
                UsageEvent("a", "x", UsageEventKind.BACKGROUND, 2_500),
                UsageEvent("a", "y", UsageEventKind.BACKGROUND, 3_300),
                // Screen off closes an active app; a later activity continues, still active at windowEnd.
                UsageEvent("b", "", UsageEventKind.FOREGROUND, 3_500),
                UsageEvent("b", "", UsageEventKind.SCREEN_OFF, 3_600),
                UsageEvent("b", "", UsageEventKind.FOREGROUND, 3_700),
                // Duplicate foreground for the same activity is ignored.
                UsageEvent("b", "", UsageEventKind.FOREGROUND, 3_750),
                // After the window ends: ignored.
                UsageEvent("c", "", UsageEventKind.FOREGROUND, 4_200),
            )
        val usage = aggregateUsage(events, days, 4_000L)
        assertEquals(listOf("a", "b"), usage.map { it.packageName })
        val a = usage[0]
        assertEquals(listOf(700L, 1_000L, 300L), a.dailyMs)
        assertEquals(2_000L, a.weekMs)
        assertEquals(300L, a.todayMs)
        val b = usage[1]
        assertEquals(listOf(0L, 0L, 400L), b.dailyMs)
        assertEquals(400L, b.weekMs)
        assertEquals(400L, b.todayMs)
    }

    @Test
    fun screenOffWithNoForegroundAppAndEmptyWindowsAreHarmless() {
        assertTrue(aggregateUsage(emptyList(), emptyList(), 10_000L).isEmpty())
        assertTrue(aggregateUsage(emptyList(), listOf(10_000L), 10_000L).isEmpty())
        val usage =
            aggregateUsage(
                listOf(
                    UsageEvent("a", "x", UsageEventKind.SCREEN_OFF, 2_000),
                    UsageEvent("a", "x", UsageEventKind.BACKGROUND, 2_100),
                ),
                listOf(1_000L, 2_000L),
                3_000L,
            )
        assertTrue(usage.isEmpty())
    }

    @Test
    fun hourlyUsageSplitsAcrossLocalHoursAndCategories() {
        val utc = TimeZone.getTimeZone("UTC")
        val dayStart = 0L // 1970-01-01 00:00 UTC
        val hour = 3_600_000L
        val minute = 60_000L
        val events =
            listOf(
                UsageEvent("social", "x", UsageEventKind.FOREGROUND, dayStart + 30 * minute),
                UsageEvent("tools", "x", UsageEventKind.FOREGROUND, dayStart + 45 * minute),
                UsageEvent("social", "x", UsageEventKind.BACKGROUND, dayStart + 2 * hour + 15 * minute),
                UsageEvent("tools", "x", UsageEventKind.BACKGROUND, dayStart + hour + 20 * minute),
                // Unknown packages (not in the panel's apps) are ignored entirely.
                UsageEvent("unknown", "x", UsageEventKind.FOREGROUND, dayStart + hour),
                UsageEvent("unknown", "x", UsageEventKind.BACKGROUND, dayStart + hour + 10 * minute),
            )
        val categories = mapOf("social" to UsageCategory.SOCIAL, "tools" to UsageCategory.UTILITIES)
        val buckets = aggregateHourlyUsage(events, dayStart, dayStart + 3 * hour, { categories[it] }, utc)
        assertEquals(24, buckets.size)
        // 00:30–01:00: social 30m; 00:45–01:00: tools 15m.
        assertEquals(30 * minute, buckets[0][UsageCategory.SOCIAL.ordinal])
        assertEquals(15 * minute, buckets[0][UsageCategory.UTILITIES.ordinal])
        // 01:00–02:00: social 60m; 01:00–01:20: tools 20m.
        assertEquals(60 * minute, buckets[1][UsageCategory.SOCIAL.ordinal])
        assertEquals(20 * minute, buckets[1][UsageCategory.UTILITIES.ordinal])
        // 02:00–02:15: social 15m.
        assertEquals(15 * minute, buckets[2][UsageCategory.SOCIAL.ordinal])
        assertEquals(0L, buckets[0][UsageCategory.OTHER.ordinal])
        assertTrue(buckets.drop(3).all { row -> row.all { it == 0L } })
    }

    @Test
    fun hourlyUsageClipsToDayAndHandlesEmptyWindows() {
        val utc = TimeZone.getTimeZone("UTC")
        val hour = 3_600_000L
        assertTrue(
            aggregateHourlyUsage(emptyList(), 0L, 0L, { UsageCategory.OTHER }, utc).all { row -> row.all { it == 0L } },
        )
        // Foreground before the day starts and still active 30m into the day; screen off closes it at 00:50.
        val buckets =
            aggregateHourlyUsage(
                listOf(
                    UsageEvent("a", "x", UsageEventKind.FOREGROUND, -hour),
                    UsageEvent("a", "x", UsageEventKind.SCREEN_OFF, 50 * 60_000L),
                ),
                0L,
                hour,
                { UsageCategory.OTHER },
                utc,
            )
        assertEquals(50 * 60_000L, buckets[0][UsageCategory.OTHER.ordinal])
        assertTrue(buckets.drop(1).all { row -> row.all { it == 0L } })
    }

    @Test
    fun multipleScreensAndScreenOffCloseAllActivePackages() {
        val usage =
            aggregateUsage(
                listOf(
                    UsageEvent("a", "x", UsageEventKind.FOREGROUND, 1_000),
                    UsageEvent("b", "x", UsageEventKind.FOREGROUND, 1_100),
                    UsageEvent("a", "x", UsageEventKind.SCREEN_OFF, 1_500),
                    UsageEvent("a", "x", UsageEventKind.FOREGROUND, 1_600),
                    UsageEvent("a", "x", UsageEventKind.BACKGROUND, 1_900),
                ),
                listOf(1_000L),
                2_000L,
            )
        assertEquals(listOf("a", "b"), usage.map { it.packageName })
        assertEquals(800L, usage[0].weekMs)
        assertEquals(400L, usage[1].weekMs)
        assertEquals(800L, usage[0].todayMs)
        assertEquals(400L, usage[1].todayMs)
    }
}
