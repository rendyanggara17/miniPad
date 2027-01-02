package dev.vulcanlauncher.health

import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthWriterTest {
    private val validStart = 1_767_312_000_000L // 2026-01-02T00:00:00Z
    private val validEnd = validStart + 3_600_000L

    @Test
    fun rejectsTimestampsAtOrBefore2014() {
        val err = runCatching { validateTimestampMs(HEALTH_MIN_EPOCH_MS, "startTimeMs") }.exceptionOrNull()
        assertTrue(err is HealthKitError.ValidationError)

        val errBefore = runCatching { validateTimestampMs(HEALTH_MIN_EPOCH_MS - 1L, "startTimeMs") }.exceptionOrNull()
        assertTrue(errBefore is HealthKitError.ValidationError)

        validateTimestampMs(HEALTH_MIN_EPOCH_MS + 1L, "startTimeMs")
    }

    @Test
    fun validatesIntervalAndInstantaneousTypes() {
        val eqErr = runCatching {
            validateInterval(HealthMetricType.STEPS_DELTA, validStart, validStart)
        }
            .exceptionOrNull()
        assertTrue(eqErr is HealthKitError.ValidationError)

        // Instantaneous types allow start == end
        validateInterval(HealthMetricType.HEART_RATE, validStart, validStart)
        validateInterval(HealthMetricType.BODY_WEIGHT, validStart, validStart)
        validateInterval(HealthMetricType.HEIGHT, validStart, validStart)
        // Interval types require end > start
        validateInterval(HealthMetricType.STEPS_DELTA, validStart, validEnd)
        validateInterval(HealthMetricType.CALORIES_BURNT, validStart, validEnd)
    }

    @Test
    fun enforcesTypedFieldsAndBounds() {
        val wrongSteps =
            HealthSampleInput(HealthMetricType.STEPS_DELTA, validStart, validEnd, HealthValue.FloatValue(100f))
        assertTrue(runCatching { validateSampleInput(wrongSteps) }.exceptionOrNull() is HealthKitError.ValidationError)

        val wrongWeight =
            HealthSampleInput(HealthMetricType.BODY_WEIGHT, validStart, validStart, HealthValue.IntValue(70))
        assertTrue(runCatching { validateSampleInput(wrongWeight) }.exceptionOrNull() is HealthKitError.ValidationError)

        val badHeight = HealthSampleInput(HealthMetricType.HEIGHT, validStart, validStart, HealthValue.FloatValue(170f))
        assertTrue(runCatching { validateSampleInput(badHeight) }.exceptionOrNull() is HealthKitError.ValidationError)

        validateSampleInput(
            HealthSampleInput(HealthMetricType.STEPS_DELTA, validStart, validEnd, HealthValue.IntValue(5000)),
        )
        validateSampleInput(
            HealthSampleInput(HealthMetricType.HEIGHT, validStart, validStart, HealthValue.FloatValue(1.72f)),
        )
        validateSampleInput(
            HealthSampleInput(HealthMetricType.BODY_WEIGHT, validStart, validStart, HealthValue.FloatValue(68.5f)),
        )
        validateSampleInput(
            HealthSampleInput(HealthMetricType.HEART_RATE, validStart, validStart, HealthValue.FloatValue(64f)),
        )
    }

    @Test
    fun enforcesOwnershipOnUpdateAndDelete() {
        validateOwnership("dev.vulcanlauncher", "dev.vulcanlauncher")
        val mismatch = runCatching { validateOwnership("dev.vulcanlauncher", "com.huawei.health") }.exceptionOrNull()
        assertTrue(mismatch is HealthKitError.OwnershipError)
        val blank = runCatching { validateOwnership("dev.vulcanlauncher", "") }.exceptionOrNull()
        assertTrue(blank is HealthKitError.OwnershipError)
    }

    @Test
    fun validatesDailySummationDateRange() {
        validateDateRangeYyyyMmDd(20260101, 20260102)
        assertTrue(
            runCatching { validateDateRangeYyyyMmDd(20131231, 20260102) }.exceptionOrNull()
                is HealthKitError.ValidationError,
        )
        assertTrue(
            runCatching { validateDateRangeYyyyMmDd(20260105, 20260102) }.exceptionOrNull()
                is HealthKitError.ValidationError,
        )
    }

    @Test
    fun detectsIdempotentMatchOnlyForSamePackageStreamAndWindow() {
        val candidate =
            HealthSampleInput(HealthMetricType.STEPS_DELTA, validStart, validEnd, HealthValue.IntValue(1200))
        val sameOwner =
            HealthSample(
                type = HealthMetricType.STEPS_DELTA,
                startTimeMs = validStart,
                endTimeMs = validEnd,
                value = HealthValue.IntValue(1100),
                sourcePackage = "dev.vulcanlauncher",
                dataStreamName = DEFAULT_HEALTH_STREAM_NAME,
            )
        val otherOwner = sameOwner.copy(sourcePackage = "com.huawei.health")
        val otherWindow = sameOwner.copy(endTimeMs = validEnd + 1000L)

        assertTrue(isIdempotentMatch(candidate, listOf(sameOwner), "dev.vulcanlauncher"))
        assertFalse(isIdempotentMatch(candidate, listOf(otherOwner), "dev.vulcanlauncher"))
        assertFalse(isIdempotentMatch(candidate, listOf(otherWindow), "dev.vulcanlauncher"))
    }

    @Test
    fun queueEncodesDecodesAndDropsExhaustedItems() {
        val s1 = HealthSampleInput(HealthMetricType.STEPS_DELTA, validStart, validEnd, HealthValue.IntValue(2500))
        val s2 = HealthSampleInput(HealthMetricType.HEART_RATE, validStart, validStart, HealthValue.FloatValue(62f))
        val merged = HealthWriteQueue.mergeEnqueue(emptyList(), listOf(s1, s2), "TRY_AGAIN_ERROR", nowMs = 1000L)
        assertEquals(2, merged.size)
        assertEquals(1, merged[0].attempts)

        val decoded = HealthWriteQueue.decode(HealthWriteQueue.encode(merged))
        assertEquals(merged, decoded)

        val exhausted = listOf(QueuedHealthWrite(s1, attempts = HealthWriteQueue.MAX_ATTEMPTS - 1))
        val afterMax = HealthWriteQueue.mergeEnqueue(exhausted, listOf(s1), "TRY_AGAIN_ERROR", nowMs = 2000L)
        assertTrue(afterMax.isEmpty())
    }

    @Test
    fun mapsZeppSnapshotToValidatedHealthSamples() {
        val snapshot =
            ZeppHealthSnapshot(
                activity =
                    ActivitySummary(
                        days = listOf(ActivityDay("2027-01-02", "8,123", "412 kcal", "1,500 kcal", emptyMap())),
                        averageSteps = "8,123",
                        averageActiveEnergy = "412 kcal",
                    ),
                heart = HeartSummary(days = listOf(HeartDay("2027-01-02", "72 bpm", "58-98", "60 bpm"))),
            )
        val samples = zeppSnapshotToHealthSamples(snapshot, ZoneOffset.UTC)
        assertEquals(3, samples.size)
        samples.forEach(::validateSampleInput)
        assertEquals(HealthMetricType.STEPS_DELTA, samples[0].type)
        assertEquals(HealthValue.IntValue(8123), samples[0].value)
        assertEquals(HealthMetricType.CALORIES_BURNT, samples[1].type)
        assertEquals(HealthValue.FloatValue(412f), samples[1].value)
        assertEquals(HealthMetricType.HEART_RATE, samples[2].type)
        assertEquals(HealthValue.FloatValue(60f), samples[2].value)
    }

    @Test
    fun computesLocalHealthInsightsAndMarkdownExport() {
        val snapshot =
            ZeppHealthSnapshot(
                activity =
                    ActivitySummary(
                        days =
                            listOf(
                                ActivityDay("2027-01-01", "4,000", "210 kcal", "1,400 kcal", emptyMap()),
                                ActivityDay("2027-01-02", "8,500", "410 kcal", "1,450 kcal", emptyMap()),
                            ),
                        averageSteps = "6,250",
                        averageActiveEnergy = "310 kcal",
                    ),
                sleep =
                    SleepSummary(
                        days =
                            listOf(
                                SleepDay(
                                    date = "2027-01-02",
                                    fallAsleepTime = "2027-01-01 23:30",
                                    wakeUpTime = "2027-01-02 06:45",
                                    duration = "7hours 15minutes",
                                    stages =
                                        listOf(
                                            SleepStage("deep", "1hours 30minutes"),
                                            SleepStage("rem", "1hours 10minutes"),
                                        ),
                                    heartRate = "55 BPM",
                                    restingHeartRate = "49 BPM",
                                ),
                            ),
                        averageDuration = "7hours 15minutes",
                    ),
                heart = HeartSummary(days = listOf(HeartDay("2027-01-02", "62 BPM", "48-92", "50 BPM"))),
            )
        val insights = computeHealthInsights(snapshot)
        assertEquals(12_500, insights.totalSteps)
        assertEquals("2027-01-02", insights.bestStepsDay?.date)
        assertEquals(50, insights.averageRestingHr)
        assertEquals(90, insights.averageSleepStageMinutes["deep"])
        assertEquals(70, insights.averageSleepStageMinutes["rem"])

        val md = formatHealthExportMarkdown(snapshot, days = 14)
        assertTrue(md.contains("# Health Summary (Last 14 Days)"))
        assertTrue(md.contains("Total steps: 12500"))
        assertTrue(md.contains("Best day: 2027-01-02 (8,500 steps)"))
        assertTrue(md.contains("Avg resting HR: 50 BPM"))
    }
}
