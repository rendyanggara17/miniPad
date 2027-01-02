package dev.vulcanlauncher.home

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.AlarmClock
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
 * Picks the first resolvable, distinct app for each ordered role, up to [limit] dock icons. Each role lists generic
 * intent fallbacks in preference order; a role that resolves nothing (or only an app another role already picked) falls
 * through to the next role.
 */
internal fun <R, T> defaultDockSelection(
    roles: List<List<R>>,
    resolve: (R) -> T?,
    keyOf: (T) -> String,
    limit: Int,
): List<T> {
    if (limit <= 0) return emptyList()
    val picked = LinkedHashMap<String, T>()
    for (role in roles) {
        if (picked.size >= limit) break
        for (candidate in role) {
            val app = resolve(candidate) ?: continue
            val key = keyOf(app)
            if (key in picked) continue
            picked[key] = app
            break
        }
    }
    return picked.values.toList()
}

/** A fresh install's layout, as Nova sets it up: a seven-app iPadOS-style dock, mail above it, settings top right. */
fun MainActivity.defaultLayout(): MutableList<Item> {
    val me = repo.serial(Process.myUserHandle())
    val ownApps = repo.apps.values.filter { it.serial == me }
    fun role(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
    fun resolve(intent: Intent): App? {
        // The user's default first; with no default set, resolveActivity returns the chooser, so fall back to any
        // handler.
        val handlers =
            listOfNotNull(packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)) +
                packageManager.queryIntentActivities(intent, 0)
        val dialer = intent.action == Intent.ACTION_DIAL
        return handlers.firstNotNullOfOrNull { r ->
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
    fun apps(vararg intents: Intent) = intents.mapNotNull(::resolve).distinctBy { it.key }
    // iPadOS-style dock roles: Phone, Messages, Browser, Photos, Calendar, Camera, Files, then generic fallbacks for
    // devices without one of those handlers (Clock, Music, Mail, Maps, Calculator, Contacts). No package names are
    // hard-coded; whatever installed launcher activities answer the generic intents fill the dock.
    val dockRoles =
        listOf(
            listOf(Intent(Intent.ACTION_DIAL)),
            listOf(
                role(Intent.CATEGORY_APP_MESSAGING),
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                Intent(Intent.ACTION_SENDTO, Uri.parse("sms:")),
            ),
            listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://")),
                Intent(Intent.ACTION_VIEW, Uri.parse("http://")),
                role(Intent.CATEGORY_APP_BROWSER),
            ),
            listOf(role(Intent.CATEGORY_APP_GALLERY)),
            listOf(role(Intent.CATEGORY_APP_CALENDAR)),
            listOf(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                Intent(MediaStore.ACTION_VIDEO_CAPTURE),
            ),
            listOf(role(Intent.CATEGORY_APP_FILES)),
            listOf(Intent(AlarmClock.ACTION_SHOW_ALARMS)),
            listOf(Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER), role(Intent.CATEGORY_APP_MUSIC)),
            listOf(role(Intent.CATEGORY_APP_EMAIL)),
            listOf(role(Intent.CATEGORY_APP_MAPS)),
            listOf(role(Intent.CATEGORY_APP_CALCULATOR)),
            listOf(role(Intent.CATEGORY_APP_CONTACTS)),
        )
    val dock = defaultDockSelection(dockRoles, ::resolve, { it.key }, looks.dockCols)
    val home =
        apps(role(Intent.CATEGORY_APP_EMAIL), role(Intent.CATEGORY_APP_GALLERY)).filter { a ->
            dock.none { it.key == a.key }
        }
    return (dock.mapIndexed { i, a -> Item(DOCK, i, 0, pkg = a.pkg, cls = a.cls, user = a.serial) } +
            home.mapIndexed { i, a ->
                Item(0, i * sub, (looks.rows - 1) * sub, sub, sub, pkg = a.pkg, cls = a.cls, user = a.serial)
            } +
            Item(
                0,
                0,
                0,
                sub,
                sub,
                action = "homesettings",
                label = getString(R.string.huawei_home_shortcut),
            ) +
            Item(0, (looks.cols - 1) * sub, 0, sub, sub, action = "settings"))
        .toMutableList()
}
