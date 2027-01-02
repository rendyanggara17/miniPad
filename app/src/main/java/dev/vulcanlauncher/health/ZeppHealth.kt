package dev.vulcanlauncher.health

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Zepp's exported local health-export receiver (read-only). No Health Connect or Huawei Health API is used. */
const val ZEPP_PACKAGE = "com.huami.watch.hmwatchmanager"
const val ZEPP_MCP_ACTION = "com.huami.health.mcp.EXPORT_DATA"
const val ZEPP_MCP_EXTRA = "mcpRequest"
const val ZEPP_RECEIVER = "com.huami.health.matrix.context.broadcast.McpBroadcastReceiver"

open class ZeppHealthException(message: String) : Exception(message)

class ZeppNotInstalledException : Exception("Zepp is not installed")

class ZeppTimeoutException : Exception("Zepp did not respond")

data class ActivityDay(
    val date: String,
    val stepsText: String,
    val activeEnergy: String,
    val restingEnergy: String,
    val heartRateZones: Map<String, String>,
)

data class ActivitySummary(
    val days: List<ActivityDay>,
    val averageSteps: String,
    val averageActiveEnergy: String,
)

data class SleepStage(val name: String, val duration: String)

data class SleepDay(
    val date: String,
    val fallAsleepTime: String,
    val wakeUpTime: String,
    val duration: String,
    val stages: List<SleepStage>,
    val heartRate: String,
    val restingHeartRate: String,
)

data class SleepSummary(val days: List<SleepDay>, val averageDuration: String)

data class HeartDay(
    val date: String,
    val average: String,
    val range: String,
    val restingHeartRate: String,
)

data class HeartSummary(val days: List<HeartDay>)

data class BodySummary(
    val date: String = "",
    val dayOfWeek: String = "",
    val age: String = "",
    val gender: String = "",
    val height: String = "",
    val weight: String = "",
    val bmi: String = "",
    val bodyFatPercentage: String = "",
    val leanBodyMass: String = "",
    val muscle: String = "",
    val boneMass: String = "",
    val moisture: String = "",
    val proteinRate: String = "",
    val visceralFat: String = "",
) {
    /** Whether Zepp returned any body or profile value worth showing. */
    val hasData: Boolean
        get() =
            listOf(
                    date,
                    age,
                    gender,
                    height,
                    weight,
                    bmi,
                    bodyFatPercentage,
                    leanBodyMass,
                    muscle,
                    boneMass,
                    moisture,
                    proteinRate,
                    visceralFat,
                )
                .any { it.isNotBlank() }

    /** Whether Zepp returned a dated body-composition measurement (not just top-level profile weight/height). */
    val hasMeasurement: Boolean
        get() =
            listOf(
                    date,
                    bodyFatPercentage,
                    leanBodyMass,
                    muscle,
                    boneMass,
                    moisture,
                    proteinRate,
                    visceralFat,
                )
                .any { it.isNotBlank() }
}

data class ZeppHealthSnapshot(
    val activity: ActivitySummary? = null,
    val sleep: SleepSummary? = null,
    val heart: HeartSummary? = null,
    val body: BodySummary? = null,
    val errors: List<String> = emptyList(),
)

/** The inclusive ISO date range for the last [days] days ending on [today]. */
fun zeppDateRange(days: Int, today: LocalDate = LocalDate.now()): Pair<String, String> {
    val count = days.coerceAtLeast(1)
    return today.minusDays((count - 1).toLong()).toString() to today.toString()
}

/** JSON-RPC request understood by Zepp's exported MCP broadcast receiver. */
fun zeppMcpRequest(id: String, tool: String, startDate: String, endDate: String): String =
    zeppMcpRequestWithArguments(
        id,
        tool,
        JSONObject().put("startDate", startDate).put("endDate", endDate).put("needLast90Days", false),
    )

/** JSON-RPC request for a tool such as getProfile that takes no date arguments. */
fun zeppMcpRequestWithoutArguments(id: String, tool: String): String =
    zeppMcpRequestWithArguments(id, tool, JSONObject())

private fun zeppMcpRequestWithArguments(id: String, tool: String, arguments: JSONObject): String =
    JSONObject()
        .put("jsonrpc", "2.0")
        .put("id", id)
        .put("method", "tools/call")
        .put("params", JSONObject().put("name", tool).put("arguments", arguments))
        .toString()

private fun JSONObject.obj(key: String): JSONObject? = if (has(key) && !isNull(key)) optJSONObject(key) else null

/** Reads a scalar or a nested value object (value/text/display/...) as display text. */
private fun valueText(value: Any?): String =
    when (value) {
        null,
        JSONObject.NULL -> ""
        is String -> value.trim()
        is Number,
        is Boolean -> value.toString()
        is JSONObject -> {
            val keys = listOf("text", "display", "formatted", "value", "average", "total", "duration", "range")
            keys
                .asSequence()
                .mapNotNull { key -> if (value.has(key) && !value.isNull(key)) valueText(value.opt(key)) else null }
                .firstOrNull { it.isNotEmpty() }
                .orEmpty()
        }
        is JSONArray ->
            (0 until value.length()).map { valueText(value.opt(it)) }.filter { it.isNotEmpty() }.joinToString(", ")
        else -> value.toString().trim()
    }

private fun JSONObject.textOf(key: String): String = valueText(opt(key))

private fun averageOf(root: JSONObject, key: String): String {
    val statistics = root.obj("statistics") ?: return ""
    return valueText(
        statistics.opt(key)?.let { node ->
            if (node is JSONObject) node.opt("average") ?: node.opt("value") ?: node else node
        },
    )
}

/** Unwraps the outer JSON-RPC reply and returns the inner tool payload text. */
fun extractZeppToolText(raw: String): String {
    if (raw.isBlank()) throw ZeppHealthException("Zepp returned an empty response")
    val root =
        try {
            JSONObject(raw)
        } catch (t: Throwable) {
            throw ZeppHealthException(raw.trim().take(240))
        }
    val error = root.obj("error")
    if (error != null) {
        val message = error.textOf("message").ifBlank { "Zepp error ${error.optInt("code")}" }
        throw ZeppHealthException(message)
    }
    val result = root.obj("result") ?: throw ZeppHealthException("Zepp response has no result")
    val content = result.optJSONArray("content") ?: throw ZeppHealthException("Zepp response has no content")
    val first = content.optJSONObject(0) ?: throw ZeppHealthException("Zepp response content is empty")
    val text = first.textOf("text")
    if (first.optBoolean("isError", false)) {
        throw ZeppHealthException(text.ifBlank { "Zepp tool call failed" })
    }
    if (text.isBlank()) throw ZeppHealthException("Zepp tool call returned no text")
    return text
}

fun parseActivityResponse(raw: String): ActivitySummary {
    val root = JSONObject(extractZeppToolText(raw))
    val records = root.optJSONArray("records") ?: JSONArray()
    val days = ArrayList<ActivityDay>(records.length())
    for (i in 0 until records.length()) {
        val r = records.optJSONObject(i) ?: continue
        val zones = LinkedHashMap<String, String>()
        val zoneObj = r.obj("heartRateZone")
        if (zoneObj != null) {
            for (key in HEART_RATE_ZONE_KEYS) {
                val v = zoneObj.textOf(key)
                if (v.isNotEmpty()) zones[key] = v
            }
            for (key in zoneObj.keys()) {
                if (key in zones) continue
                val v = zoneObj.textOf(key)
                if (v.isNotEmpty()) zones[key] = v
            }
        }
        days +=
            ActivityDay(
                date = r.textOf("date"),
                stepsText = r.textOf("steps"),
                activeEnergy = r.textOf("activeEnergy"),
                restingEnergy = r.textOf("restingEnergy"),
                heartRateZones = zones,
            )
    }
    return ActivitySummary(
        days = days.sortedBy { it.date },
        averageSteps = averageOf(root, "steps"),
        averageActiveEnergy = averageOf(root, "activeEnergy"),
    )
}

private val HEART_RATE_ZONE_KEYS =
    listOf(
        "relaxedDuration",
        "lightDuration",
        "intensiveDuration",
        "aerobicDuration",
        "anaerobicDuration",
        "vo2MaxDuration",
    )

private val SLEEP_STAGE_KEYS = listOf("deep", "light", "rem", "awake")

private fun stageDuration(stage: Any?): String =
    if (stage is JSONObject) {
        valueText(stage.opt("duration"))
            .ifBlank { valueText(stage.opt("averageDuration")) }
            .ifBlank { valueText(stage.opt("value")) }
    } else {
        valueText(stage)
    }

fun parseSleepResponse(raw: String): SleepSummary {
    val root = JSONObject(extractZeppToolText(raw))
    val records = root.optJSONArray("records") ?: JSONArray()
    val days = ArrayList<SleepDay>(records.length())
    for (i in 0 until records.length()) {
        val r = records.optJSONObject(i) ?: continue
        val stages = ArrayList<SleepStage>()
        val stageObj = r.obj("stages")
        if (stageObj != null) {
            for (key in SLEEP_STAGE_KEYS) {
                val duration = stageDuration(stageObj.opt(key))
                if (duration.isNotEmpty()) stages += SleepStage(key, duration)
            }
            for (key in stageObj.keys()) {
                if (SLEEP_STAGE_KEYS.any { it == key }) continue
                val duration = stageDuration(stageObj.opt(key))
                if (duration.isNotEmpty()) stages += SleepStage(key, duration)
            }
        }
        val vitals = r.obj("vitals")
        days +=
            SleepDay(
                date = r.textOf("date"),
                fallAsleepTime = r.textOf("fallAsleepTime"),
                wakeUpTime = r.textOf("wakeUpTime"),
                duration = r.textOf("sleepDuration"),
                stages = stages,
                heartRate = valueText(vitals?.opt("heartRate")),
                restingHeartRate = valueText(vitals?.opt("restingHeartRate")),
            )
    }
    return SleepSummary(
        days = days.sortedBy { it.date },
        averageDuration = averageOf(root, "duration"),
    )
}

private fun heartRateRange(value: Any?): String {
    if (value !is JSONObject) return ""
    return valueText(value.opt("range")).ifBlank {
        val min = valueText(value.opt("min")).ifBlank { valueText(value.opt("minimum")) }
        val max = valueText(value.opt("max")).ifBlank { valueText(value.opt("maximum")) }
        if (min.isNotEmpty() && max.isNotEmpty()) "$min-$max" else ""
    }
}

private fun heartRateAverage(value: Any?): String =
    if (value is JSONObject) {
        valueText(value.opt("average")).ifBlank { valueText(value.opt("value")) }
    } else {
        valueText(value)
    }

fun parseHeartResponse(raw: String): HeartSummary {
    val root = JSONObject(extractZeppToolText(raw))
    val records = root.optJSONArray("records") ?: JSONArray()
    val days = ArrayList<HeartDay>(records.length())
    for (i in 0 until records.length()) {
        val r = records.optJSONObject(i) ?: continue
        val hr = r.opt("heartRate")
        val resting = r.opt("sleepRestingHeartRate") ?: r.opt("restingHeartRate")
        days +=
            HeartDay(
                date = r.textOf("date"),
                average = heartRateAverage(hr),
                range = heartRateRange(hr),
                restingHeartRate = valueText(resting),
            )
    }
    return HeartSummary(days = days.sortedBy { it.date })
}

/**
 * Parses getProfile's payload, which carries the profile's height/weight/BMI/age plus [lastBodyMeasurement] with
 * weight, body-fat %, lean body mass, muscle, bone mass, moisture, protein rate and visceral fat.
 */
fun parseProfileResponse(raw: String): BodySummary {
    val root = JSONObject(extractZeppToolText(raw))
    val last = root.obj("lastBodyMeasurement")
    fun value(key: String): String = last?.textOf(key).orEmpty().ifBlank { root.textOf(key) }
    return BodySummary(
        date = last?.textOf("date").orEmpty(),
        dayOfWeek = last?.textOf("dayOfWeek").orEmpty(),
        age = root.textOf("age"),
        gender = root.textOf("gender"),
        height = value("height"),
        weight = value("weight"),
        bmi = value("bmi"),
        bodyFatPercentage = last?.textOf("bodyFatPercentage").orEmpty(),
        leanBodyMass = last?.textOf("leanBodyMass").orEmpty(),
        muscle = last?.textOf("muscle").orEmpty(),
        boneMass = last?.textOf("boneMass").orEmpty(),
        moisture = last?.textOf("moisture").orEmpty(),
        proteinRate = last?.textOf("proteinRate").orEmpty(),
        visceralFat = last?.textOf("visceralFat").orEmpty(),
    )
}

/** Turns Zepp's "3hours24minutes" / "5minutes (1%)" duration strings into compact "3h 24m" / "5m (1%)". */
fun prettyDuration(raw: String): String =
    Regex("""(\d+)\s*hours?\s*""")
        .replace(raw.trim()) { "${it.groupValues[1]}h " }
        .let { Regex("""(\d+)\s*minutes?\s*""").replace(it) { m -> "${m.groupValues[1]}m " } }
        .replace(Regex("""\s+"""), " ")
        .replace(Regex("""\s+([),])"""), "$1")
        .trim()

/** Extracts "HH:mm" from Zepp's "2027-01-01 04:41" timestamps. */
fun clockTime(raw: String): String = raw.trim().substringAfterLast(' ').trim()

/** Formats an ISO date like "2027-01-01" as "Fri, Jan 1"; leaves other text untouched. */
fun friendlyHealthDate(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    return runCatching {
        LocalDate.parse(text.take(10)).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
        .getOrElse { text }
}

/** The first number in formatted health text, e.g. "8,123" or "412 kcal" -> 8123 and 412; null when absent. */
fun leadingNumber(raw: String): Float? {
    val match = Regex("""\d[\d,]*(?:\.\d+)?""").find(raw) ?: return null
    return match.value.replace(",", "").toFloatOrNull()
}

/** Duration in minutes from Zepp's "7hours 30minutes" or pretty "7h 30m" text; null when neither is present. */
fun durationMinutes(raw: String): Float? {
    val hours = Regex("""(\d+)\s*(?:hours?|h)\b""").find(raw)
    val minutes = Regex("""(\d+)\s*(?:minutes?|m)\b""").find(raw)
    if (hours == null && minutes == null) return null
    val h = hours?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
    val m = minutes?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
    return h * 60f + m
}

/** Day-of-month label for chart axes ("2027-01-02" -> "2"); empty when the date is not ISO. */
fun dayOfMonthLabel(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    return runCatching { LocalDate.parse(text.take(10)).dayOfMonth.toString() }.getOrDefault("")
}

/** Human label for a Zepp heart-rate-zone key. */
fun heartZoneLabel(key: String): String =
    when (key) {
        "relaxedDuration" -> "Relaxed"
        "lightDuration" -> "Light"
        "intensiveDuration" -> "Intensive"
        "aerobicDuration" -> "Aerobic"
        "anaerobicDuration" -> "Anaerobic"
        "vo2MaxDuration" -> "VO2 max"
        else -> key.removeSuffix("Duration").replaceFirstChar { it.uppercase() }.ifEmpty { key }
    }

/** Human label for a Zepp sleep-stage key. */
fun sleepStageLabel(key: String): String =
    when (key) {
        "deep" -> "Deep"
        "light" -> "Light"
        "rem" -> "REM"
        "awake" -> "Awake"
        else -> key.replaceFirstChar { it.uppercase() }
    }

data class HealthInsights(
    val totalSteps: Int,
    val bestStepsDay: ActivityDay?,
    val averageRestingHr: Int?,
    val averageSleepStageMinutes: Map<String, Int>,
)

/** Computes local-only summary insights from a [ZeppHealthSnapshot]. */
fun computeHealthInsights(snapshot: ZeppHealthSnapshot): HealthInsights {
    val activityDays = snapshot.activity?.days.orEmpty()
    var totalSteps = 0
    var bestDay: ActivityDay? = null
    var bestSteps = -1
    for (day in activityDays) {
        val steps = leadingNumber(day.stepsText)?.toInt() ?: 0
        if (steps > 0) {
            totalSteps += steps
            if (steps > bestSteps) {
                bestSteps = steps
                bestDay = day
            }
        }
    }
    val restingHrs = snapshot.heart?.days.orEmpty().mapNotNull { leadingNumber(it.restingHeartRate)?.toInt() }
    val avgResting = if (restingHrs.isNotEmpty()) (restingHrs.sum().toFloat() / restingHrs.size).toInt() else null

    val stageBuckets = LinkedHashMap<String, MutableList<Int>>()
    for (day in snapshot.sleep?.days.orEmpty()) {
        for (stage in day.stages) {
            val mins = durationMinutes(stage.duration)?.toInt() ?: continue
            stageBuckets.getOrPut(stage.name) { ArrayList() }.add(mins)
        }
    }
    val avgStages = stageBuckets.mapValues { (_, list) -> (list.sum().toFloat() / list.size).toInt() }
    return HealthInsights(
        totalSteps = totalSteps,
        bestStepsDay = bestDay,
        averageRestingHr = avgResting,
        averageSleepStageMinutes = avgStages,
    )
}

/** Formats a [ZeppHealthSnapshot] into a clean Markdown report for offline sharing/export. */
fun formatHealthExportMarkdown(snapshot: ZeppHealthSnapshot, days: Int): String = buildString {
    val insights = computeHealthInsights(snapshot)
    append("# Health Summary (Last ").append(days).append(" Days)\n\n")
    snapshot.activity?.let { act ->
        append("## Activity\n")
        if (act.averageSteps.isNotBlank()) append("- Avg steps: ").append(act.averageSteps).append('\n')
        if (act.averageActiveEnergy.isNotBlank())
            append("- Avg active energy: ").append(act.averageActiveEnergy).append('\n')
        if (insights.totalSteps > 0) append("- Total steps: ").append(insights.totalSteps).append('\n')
        insights.bestStepsDay?.let { best ->
            append("- Best day: ").append(best.date).append(" (").append(best.stepsText).append(" steps)\n")
        }
        for (day in act.days.asReversed()) {
            append("  - ").append(day.date).append(": ").append(day.stepsText.ifBlank { "-" }).append(" steps")
            if (day.activeEnergy.isNotBlank()) append(" · ").append(day.activeEnergy)
            append('\n')
        }
        append('\n')
    }
    snapshot.sleep?.let { sleep ->
        append("## Sleep\n")
        if (sleep.averageDuration.isNotBlank())
            append("- Avg sleep: ").append(prettyDuration(sleep.averageDuration)).append('\n')
        if (insights.averageSleepStageMinutes.isNotEmpty()) {
            val stages =
                insights.averageSleepStageMinutes.entries.joinToString(" · ") { (k, m) ->
                    "${sleepStageLabel(k)} ${m / 60}h ${m % 60}m"
                }
            append("- Avg stages: ").append(stages).append('\n')
        }
        for (day in sleep.days.asReversed()) {
            append("  - ").append(day.date).append(": ").append(prettyDuration(day.duration).ifBlank { "-" })
            if (day.fallAsleepTime.isNotBlank() && day.wakeUpTime.isNotBlank()) {
                append(" (")
                    .append(clockTime(day.fallAsleepTime))
                    .append("–")
                    .append(clockTime(day.wakeUpTime))
                    .append(')')
            }
            append('\n')
        }
        append('\n')
    }
    snapshot.heart?.let { heart ->
        append("## Heart\n")
        insights.averageRestingHr?.let { append("- Avg resting HR: ").append(it).append(" BPM\n") }
        for (day in heart.days.asReversed()) {
            append("  - ").append(day.date).append(": avg ").append(day.average.ifBlank { "-" })
            if (day.restingHeartRate.isNotBlank()) append(" · resting ").append(day.restingHeartRate)
            if (day.range.isNotBlank()) append(" · range ").append(day.range)
            append('\n')
        }
        append('\n')
    }
    snapshot.body
        ?.takeIf { it.hasData }
        ?.let { body ->
            append("## Body\n")
            if (body.date.isNotBlank()) append("- Measured: ").append(body.date).append('\n')
            body.weight.takeIf { it.isNotBlank() }?.let { append("- Weight: ").append(weightDisplay(it)).append('\n') }
            body.bmi.takeIf { it.isNotBlank() }?.let { append("- BMI: ").append(it).append('\n') }
            body.bodyFatPercentage.takeIf { it.isNotBlank() }?.let { append("- Body fat: ").append(it).append('\n') }
            body.leanBodyMass.takeIf { it.isNotBlank() }?.let { append("- Lean body mass: ").append(it).append('\n') }
            body.muscle.takeIf { it.isNotBlank() }?.let { append("- Muscle: ").append(it).append('\n') }
            body.boneMass.takeIf { it.isNotBlank() }?.let { append("- Bone mass: ").append(it).append('\n') }
            body.moisture.takeIf { it.isNotBlank() }?.let { append("- Moisture: ").append(it).append('\n') }
            body.proteinRate.takeIf { it.isNotBlank() }?.let { append("- Protein rate: ").append(it).append('\n') }
            body.visceralFat.takeIf { it.isNotBlank() }?.let { append("- Visceral fat: ").append(it).append('\n') }
            if (body.height.isNotBlank()) append("- Height: ").append(body.height).append('\n')
            if (body.age.isNotBlank()) append("- Age: ").append(body.age).append('\n')
            if (body.gender.isNotBlank()) append("- Gender: ").append(body.gender).append('\n')
        }
}
    .trimEnd()
