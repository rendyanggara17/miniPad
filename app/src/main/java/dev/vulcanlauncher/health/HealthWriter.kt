package dev.vulcanlauncher.health

import android.app.Activity
import android.content.Context
import android.content.Intent

/** Minimum valid epoch timestamp (2014-01-01T00:00:00Z) required by HUAWEI Health Kit. */
const val HEALTH_MIN_EPOCH_MS = 1_388_534_400_000L

/** Minimum valid YYYYMMDD integer date for daily summation queries. */
const val HEALTH_MIN_DATE_YYYYMMDD = 20140101

/** Default data stream name for records created by Nexora Launcher. */
const val DEFAULT_HEALTH_STREAM_NAME = "nexora-health-sync"

enum class HealthMetricType(val isInterval: Boolean, val expectsInt: Boolean) {
    STEPS_DELTA(isInterval = true, expectsInt = true),
    BODY_WEIGHT(isInterval = false, expectsInt = false),
    HEIGHT(isInterval = false, expectsInt = false),
    HEART_RATE(isInterval = false, expectsInt = false),
    CALORIES_BURNT(isInterval = true, expectsInt = false),
}

sealed class HealthValue {
    data class IntValue(val value: Int) : HealthValue()

    data class FloatValue(val value: Float) : HealthValue()
}

data class HealthSampleInput(
    val type: HealthMetricType,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val value: HealthValue,
    val dataStreamName: String = DEFAULT_HEALTH_STREAM_NAME,
)

data class HealthWriteRequest(
    val samples: List<HealthSampleInput>,
    val upsertIfExists: Boolean = false,
)

data class HealthUpdateRequest(
    val sample: HealthSampleInput,
    val ownerPackage: String,
)

data class HealthDeleteRequest(
    val type: HealthMetricType,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val ownerPackage: String,
    val dataStreamName: String = DEFAULT_HEALTH_STREAM_NAME,
)

data class HealthReadRequest(
    val type: HealthMetricType,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val ownerPackageOnly: Boolean = false,
    val dataStreamName: String = DEFAULT_HEALTH_STREAM_NAME,
)

data class HealthSample(
    val type: HealthMetricType,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val value: HealthValue,
    val sourcePackage: String,
    val dataStreamName: String,
)

data class HealthWriteOutcome(
    val insertedCount: Int,
    val updatedCount: Int,
    val skippedIdempotentCount: Int,
    val synced: Boolean,
)

data class HealthAuthState(
    val agConnectConfigured: Boolean,
    val hmsAvailable: Boolean,
    val hmsStatusCode: Int,
    val signedIn: Boolean,
    val grantedScopes: Set<String>,
    val missingReadScopes: Set<String>,
    val missingWriteScopes: Set<String>,
) {
    val canRead: Boolean
        get() = agConnectConfigured && hmsAvailable && signedIn && missingReadScopes.isEmpty()

    val canWrite: Boolean
        get() = agConnectConfigured && hmsAvailable && signedIn && missingWriteScopes.isEmpty()
}

sealed class HealthKitError(
    message: String,
    val retryable: Boolean = false,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class NotConfiguredError(
        message: String = "AppGallery Connect is not configured (missing app/agconnect-services.json).",
    ) : HealthKitError(message)

    class HmsUnavailableError(
        val statusCode: Int,
        val isUserResolvable: Boolean,
        message: String = "HMS Core is unavailable or needs an update (code $statusCode).",
    ) : HealthKitError(message)

    class ScreenLockedError(
        message: String = "Device screen must be awake and unlocked during Health Kit operations.",
    ) : HealthKitError(message, retryable = true)

    class AuthRequiredError(
        val missingScopes: Set<String>,
        message: String = "Huawei ID Health Kit authorization is missing required scopes.",
    ) : HealthKitError(message)

    class ValidationError(message: String) : HealthKitError(message)

    class OwnershipError(message: String) : HealthKitError(message)

    class TransientError(message: String, cause: Throwable? = null) :
        HealthKitError(message, retryable = true, cause = cause)

    class ApiError(
        val statusCode: Int,
        message: String,
        retryable: Boolean = false,
        cause: Throwable? = null,
    ) : HealthKitError(message, retryable = retryable, cause = cause)
}

/**
 * Vendor-agnostic contract for reading, writing, updating, deleting, and syncing health records.
 *
 * Implementations (e.g. [HuaweiHealthKitWriter]) require an interactive [Activity] for Huawei ID extended authorization
 * and foreground DataController calls.
 */
interface HealthWriter {
    fun checkAuthState(context: Context): HealthAuthState

    fun resolveHmsAvailability(activity: Activity, requestCode: Int): Boolean

    fun buildSignInIntent(activity: Activity): Intent

    fun handleSignInResult(activity: Activity, data: Intent?, callback: (Result<HealthAuthState>) -> Unit)

    fun writeSamples(activity: Activity, request: HealthWriteRequest, callback: (Result<HealthWriteOutcome>) -> Unit)

    fun updateSample(activity: Activity, request: HealthUpdateRequest, callback: (Result<Unit>) -> Unit)

    fun deleteSamples(activity: Activity, request: HealthDeleteRequest, callback: (Result<Unit>) -> Unit)

    fun readSamples(activity: Activity, request: HealthReadRequest, callback: (Result<List<HealthSample>>) -> Unit)

    fun readTodaySummation(
        activity: Activity,
        type: HealthMetricType,
        callback: (Result<HealthSample?>) -> Unit,
    )

    fun readDailySummation(
        activity: Activity,
        type: HealthMetricType,
        startDate: Int,
        endDate: Int,
        callback: (Result<List<HealthSample>>) -> Unit,
    )

    fun syncAll(activity: Activity, callback: (Result<Unit>) -> Unit)

    fun clearAll(activity: Activity, callback: (Result<Unit>) -> Unit)

    fun pendingQueueCount(context: Context): Int

    fun flushPendingQueue(activity: Activity, callback: (Result<Int>) -> Unit)
}

/** Validates that [epochMs] is strictly after 2014-01-01T00:00:00Z. */
fun validateTimestampMs(epochMs: Long, label: String = "timestamp") {
    if (epochMs <= HEALTH_MIN_EPOCH_MS) {
        throw HealthKitError.ValidationError("$label must be after 2014-01-01 (got $epochMs).")
    }
}

/** Validates a start/end interval for [type] and ensures both timestamps are after 2014-01-01. */
fun validateInterval(type: HealthMetricType, startTimeMs: Long, endTimeMs: Long) {
    validateTimestampMs(startTimeMs, "startTimeMs")
    validateTimestampMs(endTimeMs, "endTimeMs")
    if (type.isInterval) {
        if (endTimeMs <= startTimeMs) {
            throw HealthKitError.ValidationError(
                "${type.name} requires endTimeMs ($endTimeMs) > startTimeMs ($startTimeMs).",
            )
        }
    } else if (endTimeMs < startTimeMs) {
        throw HealthKitError.ValidationError(
            "${type.name} requires endTimeMs ($endTimeMs) >= startTimeMs ($startTimeMs).",
        )
    }
}

/** Validates field type, value bounds, stream name, and timestamps for [sample]. */
fun validateSampleInput(sample: HealthSampleInput) {
    validateInterval(sample.type, sample.startTimeMs, sample.endTimeMs)
    if (sample.dataStreamName.isBlank()) {
        throw HealthKitError.ValidationError("dataStreamName must not be blank.")
    }
    if (sample.type.expectsInt) {
        val v =
            (sample.value as? HealthValue.IntValue)?.value
                ?: throw HealthKitError.ValidationError("${sample.type.name} requires an IntValue.")
        if (v <= 0) throw HealthKitError.ValidationError("${sample.type.name} value must be positive (got $v).")
    } else {
        val v =
            (sample.value as? HealthValue.FloatValue)?.value
                ?: throw HealthKitError.ValidationError("${sample.type.name} requires a FloatValue.")
        if (!v.isFinite() || v <= 0f) {
            throw HealthKitError.ValidationError("${sample.type.name} value must be finite and positive (got $v).")
        }
        when (sample.type) {
            HealthMetricType.HEIGHT ->
                if (v < 0.3f || v > 3.0f) {
                    throw HealthKitError.ValidationError("HEIGHT must be in meters (0.3..3.0, got $v).")
                }
            HealthMetricType.BODY_WEIGHT ->
                if (v < 1f || v > 500f) {
                    throw HealthKitError.ValidationError("BODY_WEIGHT must be in kg (1..500, got $v).")
                }
            HealthMetricType.HEART_RATE ->
                if (v < 20f || v > 300f) {
                    throw HealthKitError.ValidationError("HEART_RATE must be in bpm (20..300, got $v).")
                }
            else -> Unit
        }
    }
}

/** Enforces that only records owned by [callerPackage] can be updated or deleted. */
fun validateOwnership(callerPackage: String, recordOwnerPackage: String) {
    if (callerPackage.isBlank() || callerPackage != recordOwnerPackage) {
        throw HealthKitError.OwnershipError(
            "Only records created by $callerPackage can be modified or deleted (owner was '$recordOwnerPackage').",
        )
    }
}

/** Validates YYYYMMDD integer date range for daily summation queries. */
fun validateDateRangeYyyyMmDd(startDate: Int, endDate: Int) {
    if (startDate < HEALTH_MIN_DATE_YYYYMMDD || endDate < HEALTH_MIN_DATE_YYYYMMDD) {
        throw HealthKitError.ValidationError("Dates must be >= $HEALTH_MIN_DATE_YYYYMMDD (got $startDate..$endDate).")
    }
    if (endDate < startDate) {
        throw HealthKitError.ValidationError("endDate ($endDate) must be >= startDate ($startDate).")
    }
}

/**
 * Checks whether [candidate] already exists in [existing] for the same [callerPackage], type, stream, and time window.
 * Used for idempotency before calling insert().
 */
fun isIdempotentMatch(
    candidate: HealthSampleInput,
    existing: List<HealthSample>,
    callerPackage: String,
): Boolean = existing.any { item ->
    item.type == candidate.type &&
        item.sourcePackage == callerPackage &&
        item.dataStreamName == candidate.dataStreamName &&
        item.startTimeMs == candidate.startTimeMs &&
        item.endTimeMs == candidate.endTimeMs
}
