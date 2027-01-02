package dev.vulcanlauncher.home

import dev.vulcanlauncher.model.DOCK
import dev.vulcanlauncher.model.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockPlanTest {
    private fun key(name: String) = "pkg.$name/cls.$name/0"

    private fun app(name: String) = DockApp(key(name), "pkg.$name", "cls.$name", 0)

    @Test
    fun dockAppItemsAreAppsLeftToRightAndPageByPage() {
        val items =
            listOf(
                Item(DOCK - 1, 0, 0, pkg = "b", cls = "B"),
                Item(DOCK, 2, 0, pkg = "c", cls = "C"),
                Item(DOCK, 2, 0, widgetId = 4),
                Item(DOCK, 0, 0, pkg = "a", cls = "A", label = "Renamed"),
                Item(0, 0, 0, pkg = "home", cls = "Home"),
            )
        assertEquals(listOf("a", "c", "b"), dockAppItems(items).map { it.pkg })
        assertEquals("Renamed", dockAppItems(items).first { it.pkg == "a" }.label)
    }

    @Test
    fun planReplacesAppsInOrderPreservingWidgetsAndOverrides() {
        val home = Item(0, 0, 0, pkg = "home", cls = "Home")
        val oldA = Item(DOCK, 0, 0, pkg = "pkg.a", cls = "cls.a", label = "My A")
        val oldB = Item(DOCK, 1, 0, pkg = "pkg.b", cls = "cls.b")
        val widget = Item(DOCK, 3, 0, widgetId = 9)
        val unknown = Item(DOCK, 4, 0, pkg = "locked", cls = "Private")
        val names = listOf("a", "b", "c", "d", "e", "f")
        val apps = names.associate { key(it) to app(it) }
        val out =
            planDockApps(
                items = listOf(home, oldA, oldB, widget, unknown, Item(DOCK - 1, 0, 0, pkg = "pkg.e", cls = "cls.e")),
                chosen = listOf("c", "a", "d", "b", "e", "a").map(::key),
                apps = apps,
                dockCols = 3,
                dockPages = 2,
            )
        // Non-dock items, the widget and the unresolved app stay put.
        assertTrue(home in out && widget in out && unknown in out)
        // Old b was not chosen, so it is gone; old a keeps its label where it is re-placed.
        val dock = out.filter { it.page < 0 }
        val bs = dock.filter { it.pkg == "pkg.b" }
        assertEquals(1, bs.size)
        assertEquals("", bs.single().label)
        assertEquals(listOf(widget, unknown), dock.filter { it.widgetId >= 0 || it.pkg == "locked" })
        val placed =
            dock.filter { it.pkg in names.map { n -> "pkg.$n" } }.sortedWith(compareBy({ -1 - it.page }, { it.x }))
        assertEquals(listOf("pkg.c", "pkg.a", "pkg.d", "pkg.b", "pkg.e"), placed.map { it.pkg })
        assertEquals(listOf(0, 1, 2, 0, 1), placed.map { it.x })
        assertEquals(listOf(DOCK, DOCK, DOCK, DOCK - 1, DOCK - 1), placed.map { it.page })
        assertEquals("My A", placed.first { it.pkg == "pkg.a" }.label)
        assertEquals(Item(page = DOCK, x = 2, y = 0, pkg = "pkg.d", cls = "cls.d"), placed.first { it.pkg == "pkg.d" })
    }

    @Test
    fun planCapsAtDockCapacityAndRemovesUnchosenApps() {
        val old = Item(DOCK, 0, 0, pkg = "pkg.old", cls = "cls.old")
        val apps = listOf("a", "b", "c", "old").associate { key(it) to app(it) }
        val out = planDockApps(listOf(old), listOf("a", "b", "c").map(::key), apps, dockCols = 2, dockPages = 1)
        assertEquals(listOf("pkg.a", "pkg.b"), dockAppItems(out).map { it.pkg })
        assertFalse(out.any { it.pkg == "pkg.old" || it.pkg == "pkg.c" })
    }
}
