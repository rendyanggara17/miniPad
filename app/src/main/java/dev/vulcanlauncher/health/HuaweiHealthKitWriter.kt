package dev.vulcanlauncher.health

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import com.huawei.agconnect.AGConnectInstance
import com.huawei.hms.api.HuaweiApiAvailability
import com.huawei.hms.common.ApiException
import com.huawei.hms.common.api.CommonStatusCodes
import com.huawei.hms.hihealth.DataController
import com.huawei.hms.hihealth.HiHealthOptions
import com.huawei.hms.hihealth.HiHealthStatusCodes
import com.huawei.hms.hihealth.HuaweiHiHealth
import com.huawei.hms.hihealth.data.DataCollector
import com.huawei.hms.hihealth.data.DataType
import com.huawei.hms.hihealth.data.Field
import com.huawei.hms.hihealth.data.SamplePoint
import com.huawei.hms.hihealth.data.SampleSet
import com.huawei.hms.hihealth.data.Scopes
import com.huawei.hms.hihealth.options.DeleteOptions
import com.huawei.hms.hihealth.options.ReadOptions
import com.huawei.hms.hihealth.options.UpdateOptions
import com.huawei.hms.support.api.entity.auth.Scope
import com.huawei.hms.support.hwid.HuaweiIdAuthManager
import com.huawei.hms.support.hwid.request.HuaweiIdAuthParams
import com.huawei.hms.support.hwid.request.HuaweiIdAuthParamsHelper
import com.huawei.hms.support.hwid.result.AuthHuaweiId
import java.util.concurrent.TimeUnit

/**
 * HUAWEI Health Kit implementation of [HealthWriter] using HMS Core Health Kit (`com.huawei.hms:health:6.11.0.303`).
 *
 * Requires:
 * - `app/agconnect-services.json` and `com.huawei.agconnect` plugin applied
 * - Interactive [Activity] context for Huawei ID extended auth and foreground `DataController` calls
 * - Screen awake and unlocked during `DataController` calls
 */
class HuaweiHealthKitWriter : HealthWriter {
    private val main = Handler(Looper.getMainLooper())

    private fun isAgConnectConfigured(context: Context): Boolean {
        val instance =
            runCatching { AGConnectInstance.getInstance() }.getOrNull()
                ?: runCatching {
                    AGConnectInstance.initialize(context.applicationContext)
                    AGConnectInstance.getInstance()
                }
                    .getOrNull()
                ?: return false
        val appId = runCatching { instance.options?.getString("client/app_id") }.getOrNull()
        return !appId.isNullOrBlank()
    }

    private fun buildHiHealthOptions(): HiHealthOptions =
        HiHealthOptions.builder()
            .addDataType(DataType.DT_CONTINUOUS_STEPS_DELTA, HiHealthOptions.ACCESS_READ)
            .addDataType(DataType.DT_CONTINUOUS_STEPS_DELTA, HiHealthOptions.ACCESS_WRITE)
            .addDataType(DataType.DT_INSTANTANEOUS_BODY_WEIGHT, HiHealthOptions.ACCESS_READ)
            .addDataType(DataType.DT_INSTANTANEOUS_BODY_WEIGHT, HiHealthOptions.ACCESS_WRITE)
            .addDataType(DataType.DT_INSTANTANEOUS_HEIGHT, HiHealthOptions.ACCESS_READ)
            .addDataType(DataType.DT_INSTANTANEOUS_HEIGHT, HiHealthOptions.ACCESS_WRITE)
            .addDataType(DataType.DT_INSTANTANEOUS_HEART_RATE, HiHealthOptions.ACCESS_READ)
            .addDataType(DataType.DT_INSTANTANEOUS_HEART_RATE, HiHealthOptions.ACCESS_WRITE)
            .addDataType(DataType.DT_CONTINUOUS_CALORIES_BURNT, HiHealthOptions.ACCESS_READ)
            .addDataType(DataType.DT_CONTINUOUS_CALORIES_BURNT, HiHealthOptions.ACCESS_WRITE)
            .build()

    private fun requiredReadScopes(): Set<String> =
        setOf(
            Scopes.HEALTHKIT_STEP_READ,
            Scopes.HEALTHKIT_HEIGHTWEIGHT_READ,
            Scopes.HEALTHKIT_HEARTRATE_READ,
            Scopes.HEALTHKIT_CALORIES_READ,
        )

    private fun requiredWriteScopes(): Set<String> =
        setOf(
            Scopes.HEALTHKIT_STEP_WRITE,
            Scopes.HEALTHKIT_HEIGHTWEIGHT_WRITE,
            Scopes.HEALTHKIT_HEARTRATE_WRITE,
            Scopes.HEALTHKIT_CALORIES_WRITE,
        )

    private fun readScopeFor(type: HealthMetricType): String =
        when (type) {
            HealthMetricType.STEPS_DELTA -> Scopes.HEALTHKIT_STEP_READ
            HealthMetricType.BODY_WEIGHT,
            HealthMetricType.HEIGHT -> Scopes.HEALTHKIT_HEIGHTWEIGHT_READ
            HealthMetricType.HEART_RATE -> Scopes.HEALTHKIT_HEARTRATE_READ
            HealthMetricType.CALORIES_BURNT -> Scopes.HEALTHKIT_CALORIES_READ
        }

    private fun writeScopeFor(type: HealthMetricType): String =
        when (type) {
            HealthMetricType.STEPS_DELTA -> Scopes.HEALTHKIT_STEP_WRITE
            HealthMetricType.BODY_WEIGHT,
            HealthMetricType.HEIGHT -> Scopes.HEALTHKIT_HEIGHTWEIGHT_WRITE
            HealthMetricType.HEART_RATE -> Scopes.HEALTHKIT_HEARTRATE_WRITE
            HealthMetricType.CALORIES_BURNT -> Scopes.HEALTHKIT_CALORIES_WRITE
        }

    private fun bothScopeFor(type: HealthMetricType): String =
        when (type) {
            HealthMetricType.STEPS_DELTA -> Scopes.HEALTHKIT_STEP_BOTH
            HealthMetricType.BODY_WEIGHT,
            HealthMetricType.HEIGHT -> Scopes.HEALTHKIT_HEIGHTWEIGHT_BOTH
            HealthMetricType.HEART_RATE -> Scopes.HEALTHKIT_HEARTRATE_BOTH
            HealthMetricType.CALORIES_BURNT -> Scopes.HEALTHKIT_CALORIES_BOTH
        }

    private fun hasScope(granted: Set<String>, requiredReadOrWrite: String, type: HealthMetricType): Boolean =
        requiredReadOrWrite in granted || bothScopeFor(type) in granted

    private fun toHmsDataType(type: HealthMetricType): DataType =
        when (type) {
            HealthMetricType.STEPS_DELTA -> DataType.DT_CONTINUOUS_STEPS_DELTA
            HealthMetricType.BODY_WEIGHT -> DataType.DT_INSTANTANEOUS_BODY_WEIGHT
            HealthMetricType.HEIGHT -> DataType.DT_INSTANTANEOUS_HEIGHT
            HealthMetricType.HEART_RATE -> DataType.DT_INSTANTANEOUS_HEART_RATE
            HealthMetricType.CALORIES_BURNT -> DataType.DT_CONTINUOUS_CALORIES_BURNT
        }

    private fun toHmsField(type: HealthMetricType): Field =
        when (type) {
            HealthMetricType.STEPS_DELTA -> Field.FIELD_STEPS_DELTA
            HealthMetricType.BODY_WEIGHT -> Field.FIELD_BODY_WEIGHT
            HealthMetricType.HEIGHT -> Field.FIELD_HEIGHT
            HealthMetricType.HEART_RATE -> Field.FIELD_BPM
            HealthMetricType.CALORIES_BURNT -> Field.FIELD_CALORIES
        }

    private fun fromHmsDataType(dataType: DataType?): HealthMetricType? =
        when (dataType) {
            DataType.DT_CONTINUOUS_STEPS_DELTA,
            DataType.DT_CONTINUOUS_STEPS_TOTAL -> HealthMetricType.STEPS_DELTA
            DataType.DT_INSTANTANEOUS_BODY_WEIGHT -> HealthMetricType.BODY_WEIGHT
            DataType.DT_INSTANTANEOUS_HEIGHT -> HealthMetricType.HEIGHT
            DataType.DT_INSTANTANEOUS_HEART_RATE -> HealthMetricType.HEART_RATE
            DataType.DT_CONTINUOUS_CALORIES_BURNT,
            DataType.DT_CONTINUOUS_CALORIES_BURNT_TOTAL -> HealthMetricType.CALORIES_BURNT
            else -> null
        }

    override fun checkAuthState(context: Context): HealthAuthState {
        val agcOk = isAgConnectConfigured(context)
        val availability = HuaweiApiAvailability.getInstance()
        val hmsCode = runCatching { availability.isHuaweiMobileServicesAvailable(context) }.getOrDefault(-1)
        val hmsOk = hmsCode == 0
        if (!agcOk || !hmsOk) {
            return HealthAuthState(
                agConnectConfigured = agcOk,
                hmsAvailable = hmsOk,
                hmsStatusCode = hmsCode,
                signedIn = false,
                grantedScopes = emptySet(),
                missingReadScopes = requiredReadScopes(),
                missingWriteScopes = requiredWriteScopes(),
            )
        }
        val auth = runCatching { HuaweiIdAuthManager.getExtendedAuthResult(buildHiHealthOptions()) }.getOrNull()
        val granted = auth?.authorizedScopes?.mapNotNull { it.scopeUri }?.toSet().orEmpty()
        val missingRead =
            HealthMetricType.entries
                .filter { !hasScope(granted, readScopeFor(it), it) }
                .map { readScopeFor(it) }
                .toSet()
        val missingWrite =
            HealthMetricType.entries
                .filter { !hasScope(granted, writeScopeFor(it), it) }
                .map { writeScopeFor(it) }
                .toSet()
        return HealthAuthState(
            agConnectConfigured = true,
            hmsAvailable = true,
            hmsStatusCode = hmsCode,
            signedIn = auth != null,
            grantedScopes = granted,
            missingReadScopes = missingRead,
            missingWriteScopes = missingWrite,
        )
    }

    override fun resolveHmsAvailability(activity: Activity, requestCode: Int): Boolean {
        val availability = HuaweiApiAvailability.getInstance()
        val code = runCatching { availability.isHuaweiMobileServicesAvailable(activity) }.getOrDefault(-1)
        if (code == 0) return true
        if (availability.isUserResolvableError(code)) {
            availability.resolveError(activity, code, requestCode)
        }
        return false
    }

    override fun buildSignInIntent(activity: Activity): Intent {
        val scopes =
            listOf(
                Scope(Scopes.HEALTHKIT_STEP_BOTH),
                Scope(Scopes.HEALTHKIT_HEIGHTWEIGHT_BOTH),
                Scope(Scopes.HEALTHKIT_HEARTRATE_BOTH),
                Scope(Scopes.HEALTHKIT_CALORIES_BOTH),
            )
        val params =
            HuaweiIdAuthParamsHelper(HuaweiIdAuthParams.DEFAULT_AUTH_REQUEST_PARAM)
                .setId()
                .setAccessToken()
                .setScopeList(scopes)
                .createParams()
        return HuaweiIdAuthManager.getService(activity, params).signInIntent
    }

    override fun handleSignInResult(activity: Activity, data: Intent?, callback: (Result<HealthAuthState>) -> Unit) {
        if (data == null) {
            deliver(
                callback,
                Result.failure(HealthKitError.AuthRequiredError(requiredWriteScopes(), "Sign-in cancelled.")),
            )
            return
        }
        val task = HuaweiIdAuthManager.parseAuthResultFromIntent(data)
        task
            .addOnSuccessListener { deliver(callback, Result.success(checkAuthState(activity))) }
            .addOnFailureListener { e -> deliver(callback, Result.failure(mapError(e))) }
    }

    private fun requireReadyController(
        activity: Activity,
        requiredTypes: Set<HealthMetricType>,
        requireWrite: Boolean,
        requireRead: Boolean,
    ): DataController {
        if (!isAgConnectConfigured(activity)) throw HealthKitError.NotConfiguredError()
        val availability = HuaweiApiAvailability.getInstance()
        val hmsCode = availability.isHuaweiMobileServicesAvailable(activity)
        if (hmsCode != 0) {
            throw HealthKitError.HmsUnavailableError(hmsCode, availability.isUserResolvableError(hmsCode))
        }
        val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (pm?.isInteractive == false || km?.isKeyguardLocked == true) {
            throw HealthKitError.ScreenLockedError()
        }
        val options = buildHiHealthOptions()
        val auth: AuthHuaweiId =
            HuaweiIdAuthManager.getExtendedAuthResult(options)
                ?: throw HealthKitError.AuthRequiredError(
                    if (requireWrite) requiredWriteScopes() else requiredReadScopes(),
                    "Please sign in with Huawei ID to authorize Health Kit.",
                )
        val granted = auth.authorizedScopes?.mapNotNull { it.scopeUri }?.toSet().orEmpty()
        val missing = LinkedHashSet<String>()
        for (type in requiredTypes) {
            if (requireRead) {
                val r = readScopeFor(type)
                if (!hasScope(granted, r, type)) missing += r
            }
            if (requireWrite) {
                val w = writeScopeFor(type)
                if (!hasScope(granted, w, type)) missing += w
            }
        }
        if (missing.isNotEmpty()) {
            throw HealthKitError.AuthRequiredError(missing, "Missing Health Kit scopes: ${missing.joinToString()}")
        }
        return HuaweiHiHealth.getDataController(activity, auth)
    }

    private fun acquireKeepScreenOn(activity: Activity): () -> Unit {
        val window = activity.window ?: return {}
        val alreadyOn = (window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        if (!alreadyOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        return {
            if (!alreadyOn && !activity.isDestroyed && !activity.isFinishing) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    private fun buildCollector(context: Context, type: HealthMetricType, streamName: String): DataCollector =
        DataCollector.Builder()
            .setPackageName(context)
            .setDataType(toHmsDataType(type))
            .setDataStreamName(streamName)
            .setDataGenerateType(DataCollector.DATA_TYPE_RAW)
            .build()

    private fun buildSamplePoint(collector: DataCollector, input: HealthSampleInput): SamplePoint {
        val field = toHmsField(input.type)
        val builder = SamplePoint.Builder(collector)
        if (input.type.isInterval || input.endTimeMs > input.startTimeMs) {
            builder.setTimeInterval(input.startTimeMs, input.endTimeMs, TimeUnit.MILLISECONDS)
        } else {
            builder.setSamplingTime(input.startTimeMs, TimeUnit.MILLISECONDS)
        }
        when (val v = input.value) {
            is HealthValue.IntValue -> builder.setFieldValue(field, v.value)
            is HealthValue.FloatValue -> builder.setFieldValue(field, v.value)
        }
        return builder.build()
    }

    private fun toHealthSample(point: SamplePoint, type: HealthMetricType): HealthSample? {
        val field =
            when (type) {
                HealthMetricType.STEPS_DELTA ->
                    if (point.dataType == DataType.DT_CONTINUOUS_STEPS_TOTAL) Field.FIELD_STEPS
                    else Field.FIELD_STEPS_DELTA
                HealthMetricType.CALORIES_BURNT ->
                    if (point.dataType == DataType.DT_CONTINUOUS_CALORIES_BURNT_TOTAL) Field.FIELD_CALORIES_TOTAL
                    else Field.FIELD_CALORIES
                else -> toHmsField(type)
            }
        val rawVal = point.getFieldValue(field) ?: return null
        val typedValue =
            if (type.expectsInt) HealthValue.IntValue(rawVal.asIntValue())
            else HealthValue.FloatValue(rawVal.asFloatValue())
        val startMs = point.getStartTime(TimeUnit.MILLISECONDS)
        val endMs = point.getEndTime(TimeUnit.MILLISECONDS)
        val collector = point.dataCollector
        return HealthSample(
            type = type,
            startTimeMs = startMs,
            endTimeMs = if (endMs > 0L) endMs else startMs,
            value = typedValue,
            sourcePackage = collector?.packageName.orEmpty(),
            dataStreamName = collector?.dataStreamName.orEmpty(),
        )
    }

    override fun writeSamples(
        activity: Activity,
        request: HealthWriteRequest,
        callback: (Result<HealthWriteOutcome>) -> Unit,
    ) {
        if (request.samples.isEmpty()) {
            deliver(callback, Result.success(HealthWriteOutcome(0, 0, 0, synced = true)))
            return
        }
        val controller =
            try {
                request.samples.forEach(::validateSampleInput)
                requireReadyController(
                    activity = activity,
                    requiredTypes = request.samples.map { it.type }.toSet(),
                    requireWrite = true,
                    requireRead = true,
                )
            } catch (t: Throwable) {
                if (t is HealthKitError && t.retryable) {
                    HealthWriteQueue.enqueue(activity, request.samples, t.message.orEmpty())
                }
                deliver(callback, Result.failure(t))
                return
            }

        val releaseScreen = acquireKeepScreenOn(activity)
        val grouped = request.samples.groupBy { it.type to it.dataStreamName }.entries.toList()
        var inserted = 0
        var updated = 0
        var skipped = 0

        fun finishSuccess() {
            controller
                .syncAll()
                .addOnSuccessListener {
                    releaseScreen()
                    deliver(callback, Result.success(HealthWriteOutcome(inserted, updated, skipped, synced = true)))
                }
                .addOnFailureListener { e ->
                    releaseScreen()
                    val mapped = mapError(e)
                    if (mapped.retryable) {
                        HealthWriteQueue.enqueue(activity, request.samples, mapped.message.orEmpty())
                    }
                    deliver(callback, Result.failure(mapped))
                }
        }

        fun processGroup(index: Int) {
            if (index >= grouped.size) {
                finishSuccess()
                return
            }
            val (key, items) = grouped[index]
            val (type, streamName) = key
            val collector = buildCollector(activity, type, streamName)
            val minStart = items.minOf { it.startTimeMs }
            val maxEnd = items.maxOf { it.endTimeMs }
            val readOpts =
                ReadOptions.Builder().read(collector).setTimeRange(minStart, maxEnd, TimeUnit.MILLISECONDS).build()

            fun applyGroup(existing: List<HealthSample>) {
                val toInsert = ArrayList<HealthSampleInput>()
                val toUpdate = ArrayList<HealthSampleInput>()
                for (item in items) {
                    if (isIdempotentMatch(item, existing, activity.packageName)) {
                        if (request.upsertIfExists) toUpdate += item else skipped++
                    } else {
                        toInsert += item
                    }
                }
                fun runUpdates(uIndex: Int) {
                    if (uIndex >= toUpdate.size) {
                        processGroup(index + 1)
                        return
                    }
                    val u = toUpdate[uIndex]
                    val uSet = SampleSet.create(collector).apply { addSample(buildSamplePoint(collector, u)) }
                    val uOpts =
                        UpdateOptions.Builder()
                            .setTimeInterval(u.startTimeMs, u.endTimeMs, TimeUnit.MILLISECONDS)
                            .setSampleSet(uSet)
                            .build()
                    controller
                        .update(uOpts)
                        .addOnSuccessListener {
                            updated++
                            runUpdates(uIndex + 1)
                        }
                        .addOnFailureListener { e ->
                            releaseScreen()
                            val mapped = mapError(e)
                            if (mapped.retryable) {
                                HealthWriteQueue.enqueue(activity, toUpdate.drop(uIndex), mapped.message.orEmpty())
                            }
                            deliver(callback, Result.failure(mapped))
                        }
                }

                if (toInsert.isEmpty()) {
                    runUpdates(0)
                    return
                }
                val sampleSet = SampleSet.create(collector)
                for (item in toInsert) sampleSet.addSample(buildSamplePoint(collector, item))
                controller
                    .insert(sampleSet)
                    .addOnSuccessListener {
                        inserted += toInsert.size
                        runUpdates(0)
                    }
                    .addOnFailureListener { e ->
                        releaseScreen()
                        val mapped = mapError(e)
                        if (mapped.retryable) {
                            HealthWriteQueue.enqueue(activity, toInsert + toUpdate, mapped.message.orEmpty())
                        }
                        deliver(callback, Result.failure(mapped))
                    }
            }

            controller
                .read(readOpts)
                .addOnSuccessListener { reply ->
                    val existing =
                        reply.sampleSets.flatMap { set ->
                            set.samplePoints.mapNotNull { toHealthSample(it, type) }
                        }
                    applyGroup(existing)
                }
                .addOnFailureListener { e ->
                    val status = (e as? ApiException)?.statusCode
                    if (
                        status == HiHealthStatusCodes.NONEXISTENT_DATA_COLLECTOR_ERROR ||
                            status == HiHealthStatusCodes.NO_DATA_COLLECTOR_ERROR
                    ) {
                        applyGroup(emptyList())
                    } else {
                        releaseScreen()
                        val mapped = mapError(e)
                        if (mapped.retryable) {
                            HealthWriteQueue.enqueue(activity, items, mapped.message.orEmpty())
                        }
                        deliver(callback, Result.failure(mapped))
                    }
                }
        }
        processGroup(0)
    }

    override fun updateSample(activity: Activity, request: HealthUpdateRequest, callback: (Result<Unit>) -> Unit) {
        val controller =
            try {
                validateOwnership(activity.packageName, request.ownerPackage)
                validateSampleInput(request.sample)
                requireReadyController(activity, setOf(request.sample.type), requireWrite = true, requireRead = false)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        val collector = buildCollector(activity, request.sample.type, request.sample.dataStreamName)
        val sampleSet = SampleSet.create(collector).apply { addSample(buildSamplePoint(collector, request.sample)) }
        val options =
            UpdateOptions.Builder()
                .setTimeInterval(request.sample.startTimeMs, request.sample.endTimeMs, TimeUnit.MILLISECONDS)
                .setSampleSet(sampleSet)
                .build()
        controller
            .update(options)
            .addOnSuccessListener {
                controller
                    .syncAll()
                    .addOnSuccessListener {
                        releaseScreen()
                        deliver(callback, Result.success(Unit))
                    }
                    .addOnFailureListener { e ->
                        releaseScreen()
                        deliver(callback, Result.failure(mapError(e)))
                    }
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun deleteSamples(activity: Activity, request: HealthDeleteRequest, callback: (Result<Unit>) -> Unit) {
        val controller =
            try {
                validateOwnership(activity.packageName, request.ownerPackage)
                validateInterval(request.type, request.startTimeMs, request.endTimeMs)
                requireReadyController(activity, setOf(request.type), requireWrite = true, requireRead = false)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        val collector = buildCollector(activity, request.type, request.dataStreamName)
        val options =
            DeleteOptions.Builder()
                .addDataCollector(collector)
                .setTimeInterval(request.startTimeMs, request.endTimeMs, TimeUnit.MILLISECONDS)
                .build()
        controller
            .delete(options)
            .addOnSuccessListener {
                controller
                    .syncAll()
                    .addOnSuccessListener {
                        releaseScreen()
                        deliver(callback, Result.success(Unit))
                    }
                    .addOnFailureListener { e ->
                        releaseScreen()
                        deliver(callback, Result.failure(mapError(e)))
                    }
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun readSamples(
        activity: Activity,
        request: HealthReadRequest,
        callback: (Result<List<HealthSample>>) -> Unit,
    ) {
        val controller =
            try {
                validateInterval(request.type, request.startTimeMs, request.endTimeMs)
                requireReadyController(activity, setOf(request.type), requireWrite = false, requireRead = true)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        val builder = ReadOptions.Builder().setTimeRange(request.startTimeMs, request.endTimeMs, TimeUnit.MILLISECONDS)
        if (request.ownerPackageOnly) {
            builder.read(buildCollector(activity, request.type, request.dataStreamName))
        } else {
            builder.read(toHmsDataType(request.type))
        }
        controller
            .read(builder.build())
            .addOnSuccessListener { reply ->
                releaseScreen()
                val samples =
                    reply.sampleSets.flatMap { set ->
                        set.samplePoints.mapNotNull { toHealthSample(it, request.type) }
                    }
                deliver(callback, Result.success(samples))
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun readTodaySummation(
        activity: Activity,
        type: HealthMetricType,
        callback: (Result<HealthSample?>) -> Unit,
    ) {
        val controller =
            try {
                requireReadyController(activity, setOf(type), requireWrite = false, requireRead = true)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        controller
            .readTodaySummation(toHmsDataType(type))
            .addOnSuccessListener { set ->
                releaseScreen()
                val first = set.samplePoints.firstOrNull()?.let { toHealthSample(it, type) }
                deliver(callback, Result.success(first))
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun readDailySummation(
        activity: Activity,
        type: HealthMetricType,
        startDate: Int,
        endDate: Int,
        callback: (Result<List<HealthSample>>) -> Unit,
    ) {
        val controller =
            try {
                validateDateRangeYyyyMmDd(startDate, endDate)
                requireReadyController(activity, setOf(type), requireWrite = false, requireRead = true)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        controller
            .readDailySummation(toHmsDataType(type), startDate, endDate)
            .addOnSuccessListener { set ->
                releaseScreen()
                val samples = set.samplePoints.mapNotNull { toHealthSample(it, type) }
                deliver(callback, Result.success(samples))
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun syncAll(activity: Activity, callback: (Result<Unit>) -> Unit) {
        val controller =
            try {
                requireReadyController(activity, emptySet(), requireWrite = false, requireRead = false)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        controller
            .syncAll()
            .addOnSuccessListener {
                releaseScreen()
                deliver(callback, Result.success(Unit))
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun clearAll(activity: Activity, callback: (Result<Unit>) -> Unit) {
        val controller =
            try {
                requireReadyController(activity, emptySet(), requireWrite = false, requireRead = false)
            } catch (t: Throwable) {
                deliver(callback, Result.failure(t))
                return
            }
        val releaseScreen = acquireKeepScreenOn(activity)
        controller
            .clearAll()
            .addOnSuccessListener {
                releaseScreen()
                deliver(callback, Result.success(Unit))
            }
            .addOnFailureListener { e ->
                releaseScreen()
                deliver(callback, Result.failure(mapError(e)))
            }
    }

    override fun pendingQueueCount(context: Context): Int = HealthWriteQueue.load(context).size

    override fun flushPendingQueue(activity: Activity, callback: (Result<Int>) -> Unit) {
        val queued = HealthWriteQueue.load(activity)
        if (queued.isEmpty()) {
            deliver(callback, Result.success(0))
            return
        }
        HealthWriteQueue.clear(activity)
        writeSamples(activity, HealthWriteRequest(queued.map { it.sample }, upsertIfExists = false)) { result ->
            result
                .onSuccess { outcome ->
                    deliver(callback, Result.success(outcome.insertedCount + outcome.skippedIdempotentCount))
                }
                .onFailure { t -> deliver(callback, Result.failure(t)) }
        }
    }

    private fun mapError(e: Throwable): HealthKitError {
        if (e is HealthKitError) return e
        val code = (e as? ApiException)?.statusCode ?: -1
        return when (code) {
            HiHealthStatusCodes.NO_AUTHORITY_ERROR,
            HiHealthStatusCodes.UNKNOWN_AUTH_ERROR,
            HiHealthStatusCodes.HEALTH_APP_NOT_AUTHORISED,
            HiHealthStatusCodes.NON_HEALTH_USER,
            CommonStatusCodes.SIGN_IN_REQUIRED ->
                HealthKitError.AuthRequiredError(
                    emptySet(),
                    e.message ?: "Huawei Health Kit authorization required (code $code).",
                )
            HiHealthStatusCodes.TRY_AGAIN_ERROR,
            HiHealthStatusCodes.NO_NETWORK,
            CommonStatusCodes.INTERNAL_ERROR,
            CommonStatusCodes.NETWORK_ERROR,
            CommonStatusCodes.TIMEOUT ->
                HealthKitError.TransientError(e.message ?: "Transient Health Kit error (code $code).", e)
            HiHealthStatusCodes.MISMATCH_PACKAGE_NAME_ERROR,
            HiHealthStatusCodes.APP_MISMATCH_ERROR ->
                HealthKitError.OwnershipError(e.message ?: "Package/ownership mismatch (code $code).")
            else ->
                HealthKitError.ApiError(
                    statusCode = code,
                    message = e.message ?: "Health Kit error (code $code).",
                    retryable = false,
                    cause = e,
                )
        }
    }

    private fun <T> deliver(callback: (Result<T>) -> Unit, result: Result<T>) {
        if (Looper.myLooper() == Looper.getMainLooper()) callback(result) else main.post { callback(result) }
    }
}
