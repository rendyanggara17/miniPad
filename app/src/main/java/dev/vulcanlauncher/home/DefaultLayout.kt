package dev.vulcanlauncher.home

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.model.App
import dev.vulcanlauncher.model.DOCK
import dev.vulcanlauncher.model.Item

// What a fresh install puts on home.

/**
 * Matches a resolved intent handler (`handlerPkg`, `handlerCls`, `handlerTargetCls`) against launchable [candidates],
 * preferring exact component/target activity matches over arbitrary package matches. Prevents multi-activity packages
 * like `com.android.contacts` (which exposes both Contacts and Phone/Dialer on Vivo/iQOO/MIUI) from picking the
 * Contacts tab for `ACTION_DIAL` (#179).
 */
internal fun <T> pickDefaultActivity(
    candidates: List<T>,
    handlerPkg: String,
    handlerCls: String?,
    handlerTargetCls: String? = null,
    pkgOf: (T) -> String,
    clsOf: (T) -> String,
    preferDialer: Boolean = false,
): T? {
    val inPkg = candidates.filter { pkgOf(it) == handlerPkg }
    if (inPkg.isEmpty()) return null
    if (inPkg.size == 1) return inPkg[0]
    if (!handlerCls.isNullOrEmpty()) {
        inPkg
            .firstOrNull { clsOf(it) == handlerCls }
            ?.let {
                return it
            }
    }
    if (!handlerTargetCls.isNullOrEmpty()) {
        inPkg
            .firstOrNull { clsOf(it) == handlerTargetCls }
            ?.let {
                return it
            }
    }
    if (preferDialer) {
        inPkg
            .firstOrNull {
                val simple = clsOf(it).substringAfterLast('.').lowercase()
                ("dial" in simple || "phone" in simple) && "contact" !in simple && "people" !in simple
            }
            ?.let {
                return it
            }
    }
    return inPkg[0]
}

/**
 * The iPadOS-inspired fresh layout: a full tablet-first dock (seven icons by default), mail and photos above it, the
 * clock card on MiniPad Glass, and settings top right.
 */
fun MainActivity.defaultLayout(): MutableList<Item> {
    val glass = m3.glass
    fun role(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
    val dock = defaultDockCandidates().take(looks.dockCols)
    val home =
        defaultApps(role(Intent.CATEGORY_APP_EMAIL), role(Intent.CATEGORY_APP_GALLERY)).filter { a ->
            dock.none { it.key == a.key }
        }
    // MiniPad Glass opens with the clock card as a 2×2 widget at top left, home apps and Settings beside it, and the
    // Huawei Home shortcut under the apps: an iPadOS-like tablet arrangement instead of keeping everything at the
    // bottom.
    val clock = if (glass) listOf(Item(0, 0, 0, 2 * sub, 2 * sub, action = "clock")) else emptyList()
    val homeY = if (glass) 0 else (looks.rows - 1) * sub
    val homeX = if (glass) 2 else 0
    val actionX = if (glass) 2 * sub else 0
    val actionY = if (glass) sub else 0
    return (dock.mapIndexed { i, a -> Item(DOCK, i, 0, pkg = a.pkg, cls = a.cls, user = a.serial) } +
            clock +
            home.mapIndexed { i, a ->
                Item(0, (homeX + i) * sub, homeY, sub, sub, pkg = a.pkg, cls = a.cls, user = a.serial)
            } +
            Item(
                0,
                actionX,
                actionY,
                sub,
                sub,
                action = "homesettings",
                label = getString(R.string.huawei_home_shortcut),
            ) +
            Item(0, (looks.cols - 1) * sub, actionY, sub, sub, action = "settings"))
        .toMutableList()
}

/**
 * Apps for the default dock, in iPadOS-like order: Phone, Messages, Photos, Browser, Calendar, Camera, Files, then
 * Clock as a fallback when a vendor ROM lacks Files. Missing roles are skipped; callers cap at `looks.dockCols`.
 */
internal fun MainActivity.defaultDockCandidates(): List<App> =
    defaultApps(
        Intent(Intent.ACTION_DIAL),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://")),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_FILES),
        Intent("android.intent.action.SHOW_ALARMS"),
    )

/** Resolves each of [intents] to one own-profile app, handling multi-activity packages as an OEM launcher does. */
private fun MainActivity.defaultApps(vararg intents: Intent): List<App> {
    val me = repo.serial(Process.myUserHandle())
    val ownApps = repo.apps.values.filter { it.serial == me }
    return intents
        .mapNotNull { intent ->
            // The user's default first; with no default set, resolveActivity returns the chooser, so fall back
            // to any handler.
            val handlers =
                listOfNotNull(packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)) +
                    packageManager.queryIntentActivities(intent, 0)
            val dialer = intent.action == Intent.ACTION_DIAL
            handlers.firstNotNullOfOrNull { r ->
                pickDefaultActivity(
                    ownApps,
                    r.activityInfo.packageName,
                    r.activityInfo.name,
                    r.activityInfo.targetActivity,
                    pkgOf = { it.pkg },
                    clsOf = { it.cls },
                    preferDialer = dialer,
                )
            }
        }
        .distinctBy { it.key }
}

/** Free single-cell slots in the first dock row, accounting for dock items wider than one cell. */
internal fun freeDockSlots(dock: List<Item>, cols: Int): List<Int> =
    (0 until cols).filter { x -> dock.none { it.y == 0 && it.x <= x && x < it.x + it.w } }

/**
 * What to add when filling an existing MiniPad Glass dock once ([dockFillPlan]): missing default candidates up to
 * [freeSlots]. A candidate already on home is moved to the dock (the old default had Gallery on home) instead of being
 * duplicated; one inside a folder or hidden isn't touched.
 */
internal fun dockFillPlan(
    dockKeys: Set<String>,
    homeKeys: Set<String>,
    folderKeys: Set<String>,
    candidates: List<String>,
    freeSlots: Int,
): List<Pair<String, Boolean>> {
    val out = mutableListOf<Pair<String, Boolean>>()
    for (key in candidates) {
        if (out.size >= freeSlots.coerceAtLeast(0)) break
        if (key in dockKeys || key in folderKeys) continue
        out += key to (key in homeKeys)
    }
    return out
}
