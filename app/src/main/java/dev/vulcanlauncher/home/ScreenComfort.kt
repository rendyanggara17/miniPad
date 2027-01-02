package dev.vulcanlauncher.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.input.InputManager
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.sqrt

/**
 * Launcher-local display comfort: a non-touchable black "reduce white point" overlay plus a warm paper tint, and the
 * optional hardware monochrome color correction used by Ebook mode. The overlay code is adapted from the owner's
 * LumenMini utility (id.rendy.lumenmini): opacity lives in LayoutParams.alpha so Android 12+ still lets touches through
 * an untrusted overlay (combined opacity <= InputManager.maximumObscuringOpacityForTouch). It runs in the launcher
 * process only while that process is alive: no service, no notification, no polling, no sensor, no background work. If
 * the process is killed the system removes the windows and the next home resume reattaches them from prefs.
 */
object ScreenComfort {
    const val MAX_DIM_PERCENT = 85
    const val MAX_WARMTH_PERCENT = 50
    const val EBOOK_WARMTH = 15
    const val MIN_NITS_DIM = MAX_DIM_PERCENT

    private const val PREFS = "screen_comfort"
    private const val KEY_DIM = "dim_percent"
    private const val KEY_WARMTH = "warmth_percent"
    private const val KEY_EBOOK = "ebook_greyscale"
    private const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val DALTONIZER_MODE = "accessibility_display_daltonizer"
    private const val DALTONIZER_MONOCHROMACY = 0

    private var dimView: View? = null
    private var warmView: View? = null
    private var dimParams: WindowManager.LayoutParams? = null
    private var warmParams: WindowManager.LayoutParams? = null

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun dimPercent(context: Context): Int = prefs(context).getInt(KEY_DIM, 0).coerceIn(0, MAX_DIM_PERCENT)

    fun warmthPercent(context: Context): Int = prefs(context).getInt(KEY_WARMTH, 0).coerceIn(0, MAX_WARMTH_PERCENT)

    fun setDimPercent(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_DIM, value.coerceIn(0, MAX_DIM_PERCENT)).apply()
    }

    fun setWarmthPercent(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_WARMTH, value.coerceIn(0, MAX_WARMTH_PERCENT)).apply()
    }

    /** True when the user left Ebook greyscale on (Android's hardware monochrome is also checked). */
    fun ebookEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_EBOOK, false)

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun overlayWanted(context: Context): Boolean = dimPercent(context) > 0 || warmthPercent(context) > 0

    /** Attach or update the windows for the stored levels; false when overlay permission is missing or rejected. */
    fun apply(context: Context): Boolean {
        val app = context.applicationContext
        val dim = dimPercent(app)
        val warmth = warmthPercent(app)
        if (dim <= 0 && warmth <= 0) {
            detach()
            return true
        }
        if (!canDrawOverlays(app)) {
            detach()
            return false
        }
        val wm = app.getSystemService(WindowManager::class.java) ?: return false
        return try {
            if (dimView == null) {
                dimView = View(app).apply { setBackgroundColor(Color.BLACK) }
                dimParams = overlayParams().apply { alpha = 0f }
                wm.addView(dimView, dimParams)
            }
            if (warmView == null) {
                warmView = View(app).apply { setBackgroundColor(Color.rgb(255, 179, 71)) }
                warmParams = overlayParams().apply { alpha = 0f }
                wm.addView(warmView, warmParams)
            }
            val maxOpacity =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    app.getSystemService(InputManager::class.java)?.maximumObscuringOpacityForTouch ?: 0.8f
                } else {
                    1f
                }
            val (dimAlpha, warmAlpha) = safeWindowAlphas(dim, warmth, maxOpacity)
            setWindowAlpha(wm, dimView, dimParams, dimAlpha)
            setWindowAlpha(wm, warmView, warmParams, warmAlpha)
            true
        } catch (_: Throwable) {
            detach()
            false
        }
    }

    /** Re-attach stored levels on home resume, or clear stray windows when both levels are zero. */
    fun sync(context: Context) {
        val app = context.applicationContext
        // If Android's color correction was switched off outside MiniPad, drop the stale Ebook flag.
        if (ebookEnabled(app) && !monochromeActive(app)) {
            prefs(app).edit().putBoolean(KEY_EBOOK, false).apply()
        }
        if (overlayWanted(app)) apply(app) else detach()
    }

    /** Remove the windows without changing the stored levels (e.g. when the launcher activity goes away). */
    fun detach() {
        val wm = dimView?.context?.getSystemService(WindowManager::class.java)
        dimView?.let { runCatching { wm?.removeView(it) } }
        warmView?.let { runCatching { wm?.removeView(it) } }
        dimView = null
        warmView = null
        dimParams = null
        warmParams = null
    }

    /** Whether Android's hardware monochrome color correction is currently on. */
    fun monochromeActive(context: Context): Boolean = runCatching {
        val resolver = context.applicationContext.contentResolver
        Settings.Secure.getInt(resolver, DALTONIZER_ENABLED, 0) == 1 &&
            Settings.Secure.getInt(resolver, DALTONIZER_MODE, -1) == DALTONIZER_MONOCHROMACY
    }
        .getOrDefault(false)

    fun hasWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /**
     * Minimum-nits preset: maximum white-point dim, no warmth, Ebook off. Stores 85% even when overlay access is
     * missing so it takes effect when access is granted; returns whether the overlay is active now.
     */
    fun applyMinimumNits(context: Context): Boolean {
        val app = context.applicationContext
        val wasEbook = ebookEnabled(app)
        if (wasEbook && monochromeActive(app) && hasWriteSecureSettings(app)) setMonochromeEnabled(app, false)
        val ebookStillOn = wasEbook && monochromeActive(app)
        prefs(app)
            .edit()
            .putInt(KEY_DIM, MIN_NITS_DIM)
            .putInt(KEY_WARMTH, 0)
            .putBoolean(KEY_EBOOK, ebookStillOn)
            .apply()
        return apply(app)
    }

    /**
     * Ebook greyscale preset: maximum dim plus paper warmth and Android's hardware monochrome. Refuses (false, nothing
     * changed) unless both overlay access and WRITE_SECURE_SETTINGS are granted and the writes succeed.
     */
    fun applyEbookMode(context: Context): Boolean {
        val app = context.applicationContext
        if (!canDrawOverlays(app) || !hasWriteSecureSettings(app)) return false
        if (!setMonochromeEnabled(app, true)) return false
        val p = prefs(app)
        p.edit()
            .putInt(KEY_DIM, MIN_NITS_DIM)
            .putInt(KEY_WARMTH, maxOf(warmthPercent(app), EBOOK_WARMTH))
            .putBoolean(KEY_EBOOK, true)
            .apply()
        if (!apply(app)) {
            setMonochromeEnabled(app, false)
            p.edit().putBoolean(KEY_EBOOK, false).apply()
            return false
        }
        return true
    }

    /** Turns Ebook greyscale off and clears the overlay levels; returns whether hardware monochrome is off. */
    fun clearEbookMode(context: Context): Boolean {
        val app = context.applicationContext
        val wasEbook = ebookEnabled(app)
        prefs(app).edit().putBoolean(KEY_EBOOK, false).putInt(KEY_DIM, 0).putInt(KEY_WARMTH, 0).apply()
        detach()
        val off = if (wasEbook && monochromeActive(app)) setMonochromeEnabled(app, false) else true
        return off
    }

    /** Switch Android's monochrome color correction; false without WRITE_SECURE_SETTINGS or if the write fails. */
    fun setMonochromeEnabled(context: Context, enabled: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
                val resolver = context.applicationContext.contentResolver
                if (enabled) {
                    Settings.Secure.putInt(resolver, DALTONIZER_MODE, DALTONIZER_MONOCHROMACY)
                    Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, 1)
                    monochromeActive(context)
                } else {
                    Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, 0)
                    !monochromeActive(context)
                }
            }
            .getOrDefault(false)
    }

    private fun overlayParams(): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            )
            .apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

    private fun setWindowAlpha(
        wm: WindowManager,
        view: View?,
        params: WindowManager.LayoutParams?,
        alpha: Float,
    ) {
        if (view == null || params == null || params.alpha == alpha) return
        params.alpha = alpha
        runCatching { wm.updateViewLayout(view, params) }
    }
}

/**
 * The two window alphas from LumenMini: max 85% dim, 50% warmth, with a guard that keeps the combined opacity within
 * the platform's touch pass-through limit. Every window also stays <= 0.8 on Android 12+.
 */
internal fun safeWindowAlphas(dimPercent: Int, warmthPercent: Int, maxOpacity: Float = 0.8f): Pair<Float, Float> {
    var dimAlpha = (dimPercent.coerceIn(0, ScreenComfort.MAX_DIM_PERCENT) / 100f) * 0.85f
    var warmAlpha = (warmthPercent.coerceIn(0, ScreenComfort.MAX_WARMTH_PERCENT) / 100f) * 0.44f
    val cap = maxOpacity.coerceIn(0f, 1f)
    val remaining = 1f - cap
    val product = (1f - dimAlpha) * (1f - warmAlpha)
    if (product > 0f && product < remaining) {
        val scale = sqrt(remaining / product)
        var dim = 1f - (1f - dimAlpha) * scale
        var warm = 1f - (1f - warmAlpha) * scale
        if (dim < 0f) {
            dim = 0f
            warm = minOf(warm, cap)
        } else if (warm < 0f) {
            warm = 0f
            dim = minOf(dim, cap)
        }
        dimAlpha = dim
        warmAlpha = warm
    }
    return dimAlpha.coerceIn(0f, 1f) to warmAlpha.coerceIn(0f, 1f)
}
