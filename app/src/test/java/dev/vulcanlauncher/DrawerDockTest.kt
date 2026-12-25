package dev.vulcanlauncher

import dev.vulcanlauncher.drawer.drawerDockShown
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The home dock's reuse inside the app drawer: which layouts show it, and when its drawer slot is visible. */
class DrawerDockTest {
    @Test
    fun dockCanMoveIntoDrawerWhenEnabledAndNotASideDock() {
        assertTrue(canShowDockInDrawer(sideDock = false, dockOn = true))
        assertFalse(canShowDockInDrawer(sideDock = true, dockOn = true))
        assertFalse(canShowDockInDrawer(sideDock = false, dockOn = false))
        assertFalse(canShowDockInDrawer(sideDock = true, dockOn = false))
    }

    @Test
    fun drawerDockHidesForKeyboardSearchOrHiddenDock() {
        assertTrue(drawerDockShown(true, keyboard = 0, searching = false, searchFocused = false, dockVisible = true))
        assertFalse(drawerDockShown(false, keyboard = 0, searching = false, searchFocused = false, dockVisible = true))
        assertFalse(drawerDockShown(true, keyboard = 1, searching = false, searchFocused = false, dockVisible = true))
        assertFalse(drawerDockShown(true, keyboard = 0, searching = true, searchFocused = false, dockVisible = true))
        assertFalse(drawerDockShown(true, keyboard = 0, searching = false, searchFocused = true, dockVisible = true))
        assertFalse(drawerDockShown(true, keyboard = 0, searching = false, searchFocused = false, dockVisible = false))
    }
}
