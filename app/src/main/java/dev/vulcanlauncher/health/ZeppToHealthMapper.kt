package dev.vulcanlauncher.health

import java.time.LocalDate
import java.time.ZoneId

/**
 * Converts a [ZeppHealthSnapshot] into validated [HealthSampleInput] records ready for [HealthWriter.writeSamples].
 * Pure JVM-testable logic.
 */
fun zeppSnapshotToHealthSamples(
    snapshot: ZeppHealthSnapshot,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<HealthSampleInput> {
    val out = ArrayList<HealthSampleInput>()
    snapshot.activity?.days?.forEach { day ->
        val date = runCatching { LocalDate.parse(day.date.trim()) }.getOrNull() ?: return@forEach
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        if (startMs <= HEALTH_MIN_EPOCH_MS || endMs <= startMs) return@forEach

        leadingNumber(day.stepsText)
            ?.toInt()
            ?.takeIf { it > 0 }
            ?.let { steps ->
                out +=
                    HealthSampleInput(
                        type = HealthMetricType.STEPS_DELTA,
                        startTimeMs = startMs,
                        endTimeMs = endMs,
                        value = HealthValue.IntValue(steps),
                    )
            }
        leadingNumber(day.activeEnergy)
            ?.takeIf { it > 0f }
            ?.let { kcal ->
                out +=
                    HealthSampleInput(
                        type = HealthMetricType.CALORIES_BURNT,
                        startTimeMs = startMs,
                        endTimeMs = endMs,
                        value = HealthValue.FloatValue(kcal),
                    )
            }
    }
    snapshot.heart?.days?.forEach { day ->
        val date = runCatching { LocalDate.parse(day.date.trim()) }.getOrNull() ?: return@forEach
        val noonMs = date.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        if (noonMs <= HEALTH_MIN_EPOCH_MS) return@forEach
        val bpm = leadingNumber(day.restingHeartRate) ?: leadingNumber(day.average)
        if (bpm != null && bpm in 20f..300f) {
            out +=
                HealthSampleInput(
                    type = HealthMetricType.HEART_RATE,
                    startTimeMs = noonMs,
                    endTimeMs = noonMs,
                    value = HealthValue.FloatValue(bpm),
                )
        }
    }
    return out
}
