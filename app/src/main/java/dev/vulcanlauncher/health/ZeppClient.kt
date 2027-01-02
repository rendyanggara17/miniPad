package dev.vulcanlauncher.health

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reads Zepp's health data directly on the device by sending an ordered explicit broadcast to Zepp's exported
 * [ZEPP_RECEIVER]. This is a read-only, local-only path: no Health Connect, no network and no Huawei Health write.
 */
object ZeppClient {
    private const val TIMEOUT_MS = 20_000L

    fun isZeppInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(ZEPP_PACKAGE, 0)
    }
        .isSuccess

    fun createRequest(tool: String, days: Int = 7): String {
        val (start, end) = zeppDateRange(days)
        return zeppMcpRequest("health-${System.nanoTime()}", tool, start, end)
    }

    /**
     * Fetches activity, main sleep, heart and body/profile summaries, one tool at a time. Delivery is always on the
     * main thread. A missing Zepp app or a timeout fails the whole read immediately; a single tool's JSON-RPC error is
     * recorded in [ZeppHealthSnapshot.errors] so the other sections can still show.
     */
    fun fetch(context: Context, days: Int = 7, callback: (Result<ZeppHealthSnapshot>) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        val app = context.applicationContext
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { fetch(app, days, callback) }
            return
        }
        if (!isZeppInstalled(app)) {
            main.post { callback(Result.failure(ZeppNotInstalledException())) }
            return
        }

        val tools = listOf("getActivity", "getMainSleep", "getHeart", "getProfile")
        val errors = LinkedHashSet<String>()
        var activity: ActivitySummary? = null
        var sleep: SleepSummary? = null
        var heart: HeartSummary? = null
        var body: BodySummary? = null

        fun next(index: Int) {
            if (index >= tools.size) {
                callback(
                    Result.success(
                        ZeppHealthSnapshot(
                            activity = activity,
                            sleep = sleep,
                            heart = heart,
                            body = body,
                            errors = errors.toList(),
                        ),
                    ),
                )
                return
            }
            val tool = tools[index]
            requestTool(app, tool, days) { result ->
                val error = result.exceptionOrNull()
                if (error is ZeppNotInstalledException || error is ZeppTimeoutException) {
                    callback(Result.failure(error))
                    return@requestTool
                }
                result
                    .onSuccess { raw ->
                        try {
                            when (tool) {
                                "getActivity" -> activity = parseActivityResponse(raw)
                                "getMainSleep" -> sleep = parseSleepResponse(raw)
                                "getHeart" -> heart = parseHeartResponse(raw)
                                "getProfile" -> body = parseProfileResponse(raw)
                            }
                        } catch (t: Throwable) {
                            errors += (t.message ?: "Could not read $tool").take(240)
                        }
                    }
                    .onFailure { t -> errors += (t.message ?: "Could not read $tool").take(240) }
                next(index + 1)
            }
        }
        next(0)
    }

    /** Sends one JSON-RPC request and returns Zepp's raw reply. [callback] is called once on the main thread. */
    fun requestTool(context: Context, tool: String, days: Int = 7, callback: (Result<String>) -> Unit) {
        val handler = Handler(Looper.getMainLooper())
        val app = context.applicationContext
        if (!isZeppInstalled(app)) {
            handler.post { callback(Result.failure(ZeppNotInstalledException())) }
            return
        }
        val request =
            if (tool == "getProfile") zeppMcpRequestWithoutArguments("health-${System.nanoTime()}", tool)
            else createRequest(tool, days)
        val intent = Intent(ZEPP_MCP_ACTION).setPackage(ZEPP_PACKAGE).putExtra(ZEPP_MCP_EXTRA, request)
        val done = AtomicBoolean(false)
        lateinit var timeout: Runnable
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) {
                    if (!done.compareAndSet(false, true)) return
                    handler.removeCallbacks(timeout)
                    val raw = getResultData()
                    if (raw.isNullOrBlank()) {
                        callback(
                            Result.failure(
                                ZeppHealthException("Zepp returned no data (result ${getResultCode()})"),
                            ),
                        )
                    } else {
                        callback(Result.success(raw))
                    }
                }
            }
        timeout = Runnable {
            if (done.compareAndSet(false, true)) callback(Result.failure(ZeppTimeoutException()))
        }
        handler.postDelayed(timeout, TIMEOUT_MS)
        try {
            app.sendOrderedBroadcast(intent, null, receiver, handler, Activity.RESULT_CANCELED, null, null)
        } catch (t: Throwable) {
            if (done.compareAndSet(false, true)) {
                handler.removeCallbacks(timeout)
                handler.post { callback(Result.failure(t)) }
            }
        }
    }
}
