package dev.vulcanlauncher.home

import dev.vulcanlauncher.model.DOCK
import dev.vulcanlauncher.model.Item
import dev.vulcanlauncher.model.choiceOf
import dev.vulcanlauncher.model.intOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Multi-activity package matching for default home/dock icons (#179). */
class DefaultLayoutTest {
    private data class FakeApp(val pkg: String, val cls: String)

    private val oemContactsAndDialer =
        listOf(
            FakeApp("com.android.contacts", "com.android.contacts.activities.PeopleActivity"),
            FakeApp("com.android.contacts", "com.android.contacts.TwelveKeyDialer"),
            FakeApp("com.android.mms", "com.android.mms.ui.ConversationList"),
        )

    @Test
    fun exactClassMatchPicksDialerOverContactsInSamePackage() {
        val picked =
            pickDefaultActivity(
                oemContactsAndDialer,
                handlerPkg = "com.android.contacts",
                handlerCls = "com.android.contacts.TwelveKeyDialer",
                pkgOf = { it.pkg },
                clsOf = { it.cls },
                preferDialer = true,
            )
        assertEquals("com.android.contacts.TwelveKeyDialer", picked?.cls)
    }

    @Test
    fun targetActivityMatchWorksWhenHandlerIsAlias() {
        val picked =
            pickDefaultActivity(
                oemContactsAndDialer,
                handlerPkg = "com.android.contacts",
                handlerCls = "com.android.contacts.DialAlias",
                handlerTargetCls = "com.android.contacts.TwelveKeyDialer",
                pkgOf = { it.pkg },
                clsOf = { it.cls },
            )
        assertEquals("com.android.contacts.TwelveKeyDialer", picked?.cls)
    }

    @Test
    fun preferDialerPicksDialerWhenActionDialResolvesToInternalActivity() {
        val picked =
            pickDefaultActivity(
                oemContactsAndDialer,
                handlerPkg = "com.android.contacts",
                handlerCls = "com.android.contacts.InternalDialBridgeActivity",
                pkgOf = { it.pkg },
                clsOf = { it.cls },
                preferDialer = true,
            )
        assertEquals("com.android.contacts.TwelveKeyDialer", picked?.cls)
    }

    @Test
    fun dockFillPlanMovesGalleryFromHomeAndSkipsExistingOrFolderedApps() {
        val candidates = listOf("phone", "messages", "gallery", "browser", "calendar", "camera", "files", "clock")
        val plan =
            dockFillPlan(
                dockKeys = setOf("phone", "messages", "browser", "camera"),
                homeKeys = setOf("gallery", "mail"),
                folderKeys = setOf("calendar"),
                candidates = candidates,
                freeSlots = 3,
            )
        assertEquals(listOf("gallery" to true, "files" to false, "clock" to false), plan)
        assertEquals(
            emptyList<Pair<String, Boolean>>(),
            dockFillPlan(emptySet(), emptySet(), emptySet(), candidates, 0),
        )
    }

    @Test
    fun freeDockSlotsSkipsWideItems() {
        val dock = listOf(Item(DOCK, 1, 0, 2, 1), Item(DOCK, 5, 0, 1, 1))
        assertEquals(listOf(0, 3, 4, 6), freeDockSlots(dock, 7))
        assertEquals(emptyList<Int>(), freeDockSlots(dock, 0))
    }

    @Test
    fun defaultDockHasSevenColumns() {
        assertEquals("7", choiceOf("dockCols")!!.default)
        assertEquals(9, choiceOf("dockCols")!!.intOf("100000"))
    }

    @Test
    fun singleActivityPackageAndMissingPackageFallbackCleanly() {
        val sms =
            pickDefaultActivity(
                oemContactsAndDialer,
                handlerPkg = "com.android.mms",
                handlerCls = "com.android.mms.DifferentInternalActivity",
                pkgOf = { it.pkg },
                clsOf = { it.cls },
            )
        assertEquals("com.android.mms.ui.ConversationList", sms?.cls)
        assertNull(
            pickDefaultActivity(
                oemContactsAndDialer,
                handlerPkg = "com.missing.pkg",
                handlerCls = null,
                pkgOf = { it.pkg },
                clsOf = { it.cls },
            ),
        )
    }
}
