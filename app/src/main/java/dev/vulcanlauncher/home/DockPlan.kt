package dev.vulcanlauncher.home

import dev.vulcanlauncher.model.DOCK
import dev.vulcanlauncher.model.Item
import dev.vulcanlauncher.model.dockIndex
import dev.vulcanlauncher.model.isDock

/** An installed launchable app a dock plan may place; [key] matches [Item.appKey]. */
data class DockApp(val key: String, val pkg: String, val cls: String, val user: Long)

/** The app icons currently in the dock, left to right and page by page. Widgets and shortcuts are not included. */
fun dockAppItems(items: List<Item>): List<Item> =
    items.filter { isDock(it.page) && it.isApp }.sortedWith(compareBy<Item>({ dockIndex(it.page) }, { it.x }))

/**
 * Replaces the dock's app icons with [chosen] in order, filling free dock cells left to right and then page by page.
 * [apps] is every installed launchable app keyed by [DockApp.key], not just the chosen ones: an existing dock app is
 * removed when it is in [apps] but not [chosen], while one absent from [apps] (for example an app in a locked Private
 * Space) is unresolved and keeps its cell. Non-app dock items (widgets, shortcuts, actions) keep their cells too, and
 * [chosen] fills around them. Apps already in the dock keep their label/icon overrides; apps beyond the [dockCols] ×
 * [dockPages] capacity are left out.
 */
fun planDockApps(
    items: List<Item>,
    chosen: List<String>,
    apps: Map<String, DockApp>,
    dockCols: Int,
    dockPages: Int,
): List<Item> {
    if (dockCols <= 0 || dockPages <= 0) return items
    val dock = items.filter { isDock(it.page) }
    val known = dock.filter { it.isApp && it.appKey in apps }
    val oldByKey = known.associateBy { it.appKey }
    // Keep everything in the dock that is not a removable app: widgets/actions/shortcuts and apps we can't resolve.
    val preserved = dock.filterNot { it.isApp && it.appKey in apps }
    val occupied =
        preserved
            .mapNotNull { item ->
                val page = dockIndex(item.page)
                val x = item.x
                if (page in 0 until dockPages && x in 0 until dockCols) page to x else null
            }
            .toSet()
    val slots = sequence {
        for (p in 0 until dockPages) for (x in 0 until dockCols) if ((p to x) !in occupied) yield(p to x)
    }
        .iterator()
    val placed = ArrayList<Item>()
    val seen = HashSet<String>()
    for (key in chosen) {
        if (!seen.add(key)) continue
        val app = apps[key] ?: continue
        if (!slots.hasNext()) break
        val (page, x) = slots.next()
        val base = oldByKey[key] ?: Item(DOCK, 0, 0, pkg = app.pkg, cls = app.cls, user = app.user)
        placed += base.copy(page = -1 - page, x = x, y = 0, w = 1, h = 1)
    }
    return items.filterNot { isDock(it.page) } + preserved + placed
}
