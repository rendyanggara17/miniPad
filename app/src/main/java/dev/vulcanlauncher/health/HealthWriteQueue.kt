package dev.vulcanlauncher.health

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class QueuedHealthWrite(
    val sample: HealthSampleInput,
    val attempts: Int = 0,
    val lastError: String = "",
    val enqueuedAtMs: Long = 0L,
)

/**
 * Pure serialization and bounded retry-queue logic for transient Health Kit write failures. Stored in launcher-private
 * SharedPreferences so no database dependency is needed.
 */
object HealthWriteQueue {
    private const val PREFS = "health_write_queue"
    private const val KEY_ITEMS = "items"
    const val MAX_QUEUE_SIZE = 50
    const val MAX_ATTEMPTS = 5

    fun encode(items: List<QueuedHealthWrite>): String {
        val arr = JSONArray()
        for (item in items) {
            val s = item.sample
            val obj =
                JSONObject()
                    .put("type", s.type.name)
                    .put("start", s.startTimeMs)
                    .put("end", s.endTimeMs)
                    .put("stream", s.dataStreamName)
                    .put("attempts", item.attempts)
                    .put("lastError", item.lastError)
                    .put("enqueuedAt", item.enqueuedAtMs)
            when (val v = s.value) {
                is HealthValue.IntValue -> obj.put("vType", "int").put("vInt", v.value)
                is HealthValue.FloatValue -> obj.put("vType", "float").put("vFloat", v.value.toDouble())
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<QueuedHealthWrite> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<QueuedHealthWrite>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val type = runCatching { HealthMetricType.valueOf(obj.optString("type")) }.getOrNull() ?: continue
            val start = obj.optLong("start", -1L)
            val end = obj.optLong("end", -1L)
            val stream = obj.optString("stream", DEFAULT_HEALTH_STREAM_NAME)
            val value =
                when (obj.optString("vType")) {
                    "int" -> HealthValue.IntValue(obj.optInt("vInt", 0))
                    "float" -> HealthValue.FloatValue(obj.optDouble("vFloat", 0.0).toFloat())
                    else -> continue
                }
            val sample = HealthSampleInput(type, start, end, value, stream)
            if (runCatching { validateSampleInput(sample) }.isFailure) continue
            out +=
                QueuedHealthWrite(
                    sample = sample,
                    attempts = obj.optInt("attempts", 0).coerceAtLeast(0),
                    lastError = obj.optString("lastError", ""),
                    enqueuedAtMs = obj.optLong("enqueuedAt", 0L),
                )
        }
        return out
    }

    fun mergeEnqueue(
        existing: List<QueuedHealthWrite>,
        newSamples: List<HealthSampleInput>,
        error: String,
        nowMs: Long,
    ): List<QueuedHealthWrite> {
        val list = existing.toMutableList()
        for (sample in newSamples) {
            val idx = list.indexOfFirst {
                it.sample.type == sample.type &&
                    it.sample.startTimeMs == sample.startTimeMs &&
                    it.sample.endTimeMs == sample.endTimeMs &&
                    it.sample.dataStreamName == sample.dataStreamName
            }
            if (idx >= 0) {
                val prev = list[idx]
                list[idx] = prev.copy(sample = sample, attempts = prev.attempts + 1, lastError = error.take(200))
            } else {
                list +=
                    QueuedHealthWrite(sample = sample, attempts = 1, lastError = error.take(200), enqueuedAtMs = nowMs)
            }
        }
        val active = list.filter { it.attempts < MAX_ATTEMPTS }
        return if (active.size <= MAX_QUEUE_SIZE) active else active.takeLast(MAX_QUEUE_SIZE)
    }

    fun load(context: Context): List<QueuedHealthWrite> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return decode(prefs.getString(KEY_ITEMS, null))
    }

    fun save(context: Context, items: List<QueuedHealthWrite>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ITEMS, encode(items)).apply()
    }

    fun enqueue(
        context: Context,
        samples: List<HealthSampleInput>,
        error: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val updated = mergeEnqueue(load(context), samples, error, nowMs)
        save(context, updated)
    }

    fun clear(context: Context) {
        save(context, emptyList())
    }
}
