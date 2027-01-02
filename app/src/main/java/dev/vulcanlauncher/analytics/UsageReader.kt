package dev.vulcanlauncher.analytics

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Process
import dev.vulcanlauncher.model.App

/** Whether the user has granted MiniPad Usage Access (the special app-op behind PACKAGE_USAGE_STATS). */
fun Context.hasUsageAccess(): Boolean {
    val appOps = getSystemService(AppOpsManager::class.java) ?: return false
    val mode =
        if (Build.VERSION.SDK_INT >= 29)
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        else
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
    return mode == AppOpsManager.MODE_ALLOWED
}

// UsageEvents.Event constants are stable ints; using literals avoids NewApi around post-minSdk constants while keeping
// the same values Android defines.
private const val EVENT_FOREGROUND = 1 // MOVE_TO_FOREGROUND (and ACTIVITY_RESUMED)
private const val EVENT_BACKGROUND = 2 // MOVE_TO_BACKGROUND (and ACTIVITY_PAUSED)
private const val EVENT_SCREEN_OFF = 16 // SCREEN_NON_INTERACTIVE
private const val EVENT_KEYGUARD_SHOWN = 17
private const val EVENT_ACTIVITY_STOPPED = 23

/**
 * Reads Android's local usage events between [start] and [end] and maps the ones that matter to [UsageEvent]. Returns
 * an empty list if access is missing, the system query fails, or the device has no usage service.
 */
fun Context.readUsageEvents(start: Long, end: Long): List<UsageEvent> {
    val manager = getSystemService(UsageStatsManager::class.java) ?: return emptyList()
    val raw = runCatching { manager.queryEvents(start, end) }.getOrNull() ?: return emptyList()
    val out = ArrayList<UsageEvent>()
    val event = UsageEvents.Event()
    while (raw.hasNextEvent()) {
        raw.getNextEvent(event)
        val kind =
            when (event.eventType) {
                EVENT_FOREGROUND -> UsageEventKind.FOREGROUND
                EVENT_BACKGROUND,
                EVENT_ACTIVITY_STOPPED -> UsageEventKind.BACKGROUND
                EVENT_SCREEN_OFF,
                EVENT_KEYGUARD_SHOWN -> UsageEventKind.SCREEN_OFF
                else -> continue
            }
        val pkg = event.packageName ?: continue
        if (pkg.isEmpty()) continue
        out += UsageEvent(pkg, event.className.orEmpty(), kind, event.timeStamp)
    }
    return out
}

/**
 * Coarse Screen Time group for [app] from its manifest category (API 26+). Apps that don't declare one fall into Other,
 * so the chart never guesses from package names.
 */
fun usageCategoryOf(app: App): UsageCategory =
    when (app.info.applicationInfo.category) {
        ApplicationInfo.CATEGORY_GAME -> UsageCategory.GAMES
        ApplicationInfo.CATEGORY_SOCIAL -> UsageCategory.SOCIAL
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE -> UsageCategory.ENTERTAINMENT
        ApplicationInfo.CATEGORY_NEWS,
        ApplicationInfo.CATEGORY_MAPS,
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> UsageCategory.PRODUCTIVITY_FINANCE
        ApplicationInfo.CATEGORY_ACCESSIBILITY -> UsageCategory.UTILITIES
        else -> UsageCategory.OTHER
    }
