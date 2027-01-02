package dev.vulcanlauncher.health

/** One compact metric shown by the launcher-local Health home widget. */
data class WidgetMetric(val kind: String, val value: String)

/** Pure layout decision for the Health widget at a given content area (dp). */
data class HealthWidgetSpec(
    val columns: Int,
    val visibleCount: Int,
    val showTitle: Boolean,
    val showSubtitle: Boolean,
    val headerHeightDp: Float,
)

/** A weight string from Zepp, adding kg only when the value has no unit yet. */
fun weightDisplay(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    if (text.any { it.isLetter() } || text.contains('%')) return text
    return "$text kg"
}

/** Metrics for the Health widget, from real snapshot data only; order puts core body info before active energy. */
fun healthWidgetMetrics(snapshot: ZeppHealthSnapshot?): List<WidgetMetric> {
    if (snapshot == null) return emptyList()
    val out = ArrayList<WidgetMetric>()
    snapshot.activity?.let { activity ->
        val raw = activity.averageSteps.ifBlank { activity.days.lastOrNull()?.stepsText.orEmpty() }
        // The tile already labels this "Steps", so drop a trailing unit word to keep the count readable in a 1x2 cell.
        val steps = raw.replace(Regex("(?i)\\s*steps?\\s*$"), "").trim()
        if (steps.isNotBlank()) out += WidgetMetric("steps", steps)
    }
    snapshot.sleep?.let { sleep ->
        val duration = sleep.averageDuration.ifBlank { sleep.days.lastOrNull()?.duration.orEmpty() }
        if (duration.isNotBlank()) out += WidgetMetric("sleep", prettyDuration(duration))
    }
    snapshot.heart?.let { heart ->
        val latest = heart.days.lastOrNull()
        val resting =
            heart.days.asReversed().firstOrNull { it.restingHeartRate.isNotBlank() }?.restingHeartRate.orEmpty()
        val value = resting.ifBlank { latest?.average.orEmpty() }
        if (value.isNotBlank()) out += WidgetMetric("heart", value)
    }
    snapshot.body?.let { body ->
        val weight = weightDisplay(body.weight)
        if (weight.isNotBlank()) out += WidgetMetric("weight", weight)
    }
    snapshot.activity?.let { activity ->
        val energy = activity.averageActiveEnergy.ifBlank { activity.days.lastOrNull()?.activeEnergy.orEmpty() }
        if (energy.isNotBlank()) out += WidgetMetric("energy", energy)
    }
    return out
}

/**
 * Chooses columns and how many metrics fit in [contentWidthDp] × [contentHeightDp]. Narrow cells get one compact
 * column; wider cells get at most two columns; very short cells show just the first metric(s).
 */
fun healthWidgetSpec(contentWidthDp: Float, contentHeightDp: Float, metricCount: Int): HealthWidgetSpec {
    val width = contentWidthDp.coerceAtLeast(0f)
    val height = contentHeightDp.coerceAtLeast(0f)
    val columns = if (metricCount > 1 && width >= 150f) 2 else 1
    val headerH = if (width >= 132f) 40f else 36f
    val gap = 4f
    val minTileH = 22f
    val tileArea = height - headerH - gap
    val rows = (((tileArea + gap) / (minTileH + gap)).toInt()).coerceAtLeast(1)
    val visible = if (metricCount <= 0) 0 else minOf(metricCount, rows * columns).coerceAtLeast(1)
    return HealthWidgetSpec(
        columns = columns,
        visibleCount = visible,
        showTitle = width >= 56f,
        showSubtitle = width >= 168f,
        headerHeightDp = headerH,
    )
}
