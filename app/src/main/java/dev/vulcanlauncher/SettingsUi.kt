package dev.vulcanlauncher

import android.content.ComponentName
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import dev.vulcanlauncher.analytics.hasUsageAccess
import dev.vulcanlauncher.drawer.EASE
import dev.vulcanlauncher.health.HealthWriter
import dev.vulcanlauncher.health.HuaweiHealthKitWriter
import dev.vulcanlauncher.health.ZeppHealthSnapshot
import dev.vulcanlauncher.home.granted
import dev.vulcanlauncher.home.readForReview
import dev.vulcanlauncher.home.showImport
import dev.vulcanlauncher.icons.SHAPES
import dev.vulcanlauncher.icons.SHAPE_NAMES
import dev.vulcanlauncher.icons.customCorners
import dev.vulcanlauncher.icons.iconPacks
import dev.vulcanlauncher.importer.ImportedBackup
import dev.vulcanlauncher.importer.MAX_BACKUP_BYTES
import dev.vulcanlauncher.importer.RESTORING_WIDGETS
import dev.vulcanlauncher.importer.isJsonText
import dev.vulcanlauncher.importer.readAtMost
import dev.vulcanlauncher.model.BADGES
import dev.vulcanlauncher.model.Choice
import dev.vulcanlauncher.model.DEFAULT_PAGE_CHOICE
import dev.vulcanlauncher.model.DOCK_GROUP
import dev.vulcanlauncher.model.DRAWER
import dev.vulcanlauncher.model.DRAWER_FOLDERS
import dev.vulcanlauncher.model.FOCUS_TARGET
import dev.vulcanlauncher.model.FOLDERS
import dev.vulcanlauncher.model.GESTURES
import dev.vulcanlauncher.model.GESTURE_KEYS
import dev.vulcanlauncher.model.GROUP_TITLES
import dev.vulcanlauncher.model.GroupType
import dev.vulcanlauncher.model.HOME
import dev.vulcanlauncher.model.Item
import dev.vulcanlauncher.model.LOOK
import dev.vulcanlauncher.model.LOOKS
import dev.vulcanlauncher.model.LOOKS_BY_KEY
import dev.vulcanlauncher.model.NIGHT_MODES
import dev.vulcanlauncher.model.NIGHT_MODE_NAMES
import dev.vulcanlauncher.model.NOW
import dev.vulcanlauncher.model.PAGES_CHOICE
import dev.vulcanlauncher.model.PAGE_CHOICES
import dev.vulcanlauncher.model.PAGE_KEYS
import dev.vulcanlauncher.model.Reload
import dev.vulcanlauncher.model.SEARCH_GROUP
import dev.vulcanlauncher.model.SECTIONS
import dev.vulcanlauncher.model.TABS_GROUP
import dev.vulcanlauncher.model.actionName
import dev.vulcanlauncher.model.choiceName
import dev.vulcanlauncher.model.choiceValueName
import dev.vulcanlauncher.model.editLayout
import dev.vulcanlauncher.model.groupsFromJson
import dev.vulcanlauncher.model.groupsToJson
import dev.vulcanlauncher.model.importedLayout
import dev.vulcanlauncher.model.isDock
import dev.vulcanlauncher.model.isSchedule
import dev.vulcanlauncher.model.mergedGroups
import dev.vulcanlauncher.model.missingApps
import dev.vulcanlauncher.model.name
import dev.vulcanlauncher.model.scheduleName
import dev.vulcanlauncher.settings.COLORS
import dev.vulcanlauncher.settings.CONTRIBUTORS_PAGE
import dev.vulcanlauncher.settings.ICON_PACK_PAGE
import dev.vulcanlauncher.settings.REQ_HEALTH_KIT_HMS
import dev.vulcanlauncher.settings.REQ_HEALTH_KIT_SIGNIN
import dev.vulcanlauncher.settings.backupPage
import dev.vulcanlauncher.settings.badgesPage
import dev.vulcanlauncher.settings.colorsLink
import dev.vulcanlauncher.settings.colorsPage
import dev.vulcanlauncher.settings.confirmRestoreFile
import dev.vulcanlauncher.settings.contributorsPage
import dev.vulcanlauncher.settings.dockAfterLaunchRow
import dev.vulcanlauncher.settings.dockAppsRow
import dev.vulcanlauncher.settings.dockBackgroundRow
import dev.vulcanlauncher.settings.dockIconsLayoutRow
import dev.vulcanlauncher.settings.drawerAnimRow
import dev.vulcanlauncher.settings.drawerFastScrollRow
import dev.vulcanlauncher.settings.drawerFrequentRow
import dev.vulcanlauncher.settings.drawerGridIconsRow
import dev.vulcanlauncher.settings.drawerSearchRow
import dev.vulcanlauncher.settings.drawerSortRow
import dev.vulcanlauncher.settings.drawerStyleOpacityRow
import dev.vulcanlauncher.settings.folderGridRow
import dev.vulcanlauncher.settings.folderIconRow
import dev.vulcanlauncher.settings.folderLabelsRow
import dev.vulcanlauncher.settings.folderWindowRow
import dev.vulcanlauncher.settings.foldersLink
import dev.vulcanlauncher.settings.foldersPage
import dev.vulcanlauncher.settings.gestureActionRow
import dev.vulcanlauncher.settings.healthPage
import dev.vulcanlauncher.settings.hideAppsMenu
import dev.vulcanlauncher.settings.homeDefaultPageRow
import dev.vulcanlauncher.settings.homeFirstRow
import dev.vulcanlauncher.settings.homeGridPaddingRow
import dev.vulcanlauncher.settings.homeIconsLabelsRow
import dev.vulcanlauncher.settings.homeIndicatorRow
import dev.vulcanlauncher.settings.homeOrientationRow
import dev.vulcanlauncher.settings.homePagesRow
import dev.vulcanlauncher.settings.homeSearchBarRow
import dev.vulcanlauncher.settings.homeStatusBarRow
import dev.vulcanlauncher.settings.homeTransitionRow
import dev.vulcanlauncher.settings.homeWallpaperScrollRow
import dev.vulcanlauncher.settings.homeWidgetFrameRow
import dev.vulcanlauncher.settings.iconPackPage
import dev.vulcanlauncher.settings.launchScreenCaptureConsent
import dev.vulcanlauncher.settings.lookAppAnimRow
import dev.vulcanlauncher.settings.lookIconPackRow
import dev.vulcanlauncher.settings.lookIconShapeRow
import dev.vulcanlauncher.settings.lookIconStyleRow
import dev.vulcanlauncher.settings.lookNightModeRow
import dev.vulcanlauncher.settings.lookWiggleRow
import dev.vulcanlauncher.settings.nowPage
import dev.vulcanlauncher.settings.onHealthKitAuthResult
import dev.vulcanlauncher.settings.onHmsResolveResult
import dev.vulcanlauncher.settings.pickTheme
import dev.vulcanlauncher.settings.popupItemsRow
import dev.vulcanlauncher.settings.popupStyleRow
import dev.vulcanlauncher.settings.screenSharePage
import dev.vulcanlauncher.settings.searchEngineRow
import dev.vulcanlauncher.settings.sheetToggle
import dev.vulcanlauncher.settings.tabsLink
import dev.vulcanlauncher.settings.tabsPage
import dev.vulcanlauncher.share.ScreenShareService
import dev.vulcanlauncher.ui.PANEL_RADIUS
import dev.vulcanlauncher.ui.PANEL_REST
import dev.vulcanlauncher.ui.Toggle
import dev.vulcanlauncher.ui.blend
import dev.vulcanlauncher.ui.housing
import dev.vulcanlauncher.ui.iconButton
import dev.vulcanlauncher.ui.legend
import dev.vulcanlauncher.ui.listItem
import dev.vulcanlauncher.ui.pressable
import dev.vulcanlauncher.ui.readAsSwitch
import dev.vulcanlauncher.ui.rounded
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import dev.vulcanlauncher.ui.tonalButton
import kotlin.math.roundToInt
import org.json.JSONObject

// Settings: a screen of its own (SettingsActivity), as Launcher3's: categories, then one page per category. Picking a
// value opens a dialog; a change only marks home stale, and home is built again once, when it shows
// (MainActivity.onStart).

internal val CATEGORY_INFO =
    mapOf(
        HOME to ("home" to R.string.cat_home),
        DRAWER to ("apps" to R.string.cat_drawer),
        FOLDERS to ("folder" to R.string.cat_folders),
        LOOK to ("palette" to R.string.cat_look),
        BADGES to ("badge" to R.string.cat_badges),
        GESTURES to ("gesture" to R.string.cat_gestures),
        NOW to ("sun" to R.string.cat_now),
        SEARCH_GROUP to ("search" to R.string.cat_search),
    )

// Launcher pages under settings home, beside the categories.
const val BACKUP = "Backup"
const val PERMISSIONS = "Permissions"
const val SCREEN_SHARE = "ScreenShare"
const val HEALTH = "Health"

/** Colors sits under Look & feel and Dock under Home screen, as in Nova; Tabs and Folders under App drawer. */
internal val PARENT =
    mapOf(
        COLORS to LOOK,
        ICON_PACK_PAGE to LOOK,
        DOCK_GROUP to HOME,
        TABS_GROUP to DRAWER,
        DRAWER_FOLDERS to DRAWER,
    )

private fun depth(page: String) =
    when (page) {
        "" -> 0
        in PARENT -> 2
        else -> 1
    }

/** Where each settings page was scrolled when it was left for a deeper one, so back returns to the same spot. */
private val leftAt = mutableMapOf<String, Int>()

/**
 * Opens settings at [page] ("" for settings home), scrolled to the setting [focus] when given, and on the backup
 * [opened] from another app (named so) when given.
 */
fun MainActivity.showSettings(
    page: String = "",
    focus: String? = null,
    opened: String? = null,
    openedFile: String? = null,
) {
    // Its own task, as in Nova and Lawnchair: in home's task the Home gesture animated home away with it (#100).
    // Cleared each time so it opens on [page], not where it was left.
    startActivity(
        Intent(this, SettingsActivity::class.java)
            .putExtra("page", page)
            .putExtra("focus", focus)
            .putExtra("opened", opened)
            .putExtra("openedFile", openedFile)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
}

class SettingsActivity : VulcanActivity() {
    // ponytail: reads the launcher's live state (apps, drawer, widgets) from the activity under it. Brought back alone
    // after the process died, settings just closes (onCreate); a store-backed app model would let it stand alone.
    override val home
        get() = checkNotNull(MainActivity.running?.get())

    /** The page showing ("" for settings home), its panel and its scroll. */
    var page: String? = null
    var panel: View? = null
    var scroll: ScrollView? = null
    /** Two-pane settings (wide windows): the category highlighted in the sidebar and the search query. */
    internal var wideCategory = HOME
    internal var wideQuery = ""
    /** The two-pane shell, its sidebar nav list, detail pane and search field, kept while the page changes. */
    internal var wideShell: View? = null
    internal var wideNav: LinearLayout? = null
    internal var wideDetail: android.widget.FrameLayout? = null
    internal var wideSearch: EditText? = null
    internal var wideUpdatingText = false
    /** Holds the page panels, inside the system bars. */
    lateinit var pages: android.widget.FrameLayout
    private var leavingForChild = false
    private var userLeft = false
    internal var pendingBackup: Pair<String, String>? = null
    internal var pendingShareStart = false
    private var shareListener: (() -> Unit)? = null
    /** Memory-only Zepp health read state for Settings → Health (cleared when Settings closes). */
    internal var healthSnapshot: ZeppHealthSnapshot? = null
    internal var healthError: String? = null
    internal var healthLoading = false
    internal var healthRequested = false
    internal var healthRequestSeq = 0
    internal var healthDays = 7
    /** HUAWEI Health Kit writer and session sync status for Settings → Health. */
    internal val healthWriter: HealthWriter by lazy { HuaweiHealthKitWriter() }
    internal var healthSyncing = false
    internal var healthSyncStatus: String? = null
    internal var healthSyncError: String? = null
    internal var healthTodaySteps: String? = null

    override fun onCreate(state: android.os.Bundle?) {
        super.onCreate(state)
        val h = MainActivity.running?.get()
        if (h == null || h.isDestroyed) {
            finish()
            return
        }
        if (state == null) leftAt.clear()
        store = h.store
        looks = h.looks
        applyOrientation()
        recolor()
        // The system bars and the keyboard pad the pages; the window's surface colour runs on under them. Dialogs dim
        // the whole window (root), bars included.
        pages = android.widget.FrameLayout(this).apply { fitsSystemWindows = true }
        root = android.widget.FrameLayout(this).apply { addView(pages) }
        setContentView(root)
        bars()
        if (state != null) {
            wideCategory = state.getString("wideCategory", HOME)
            wideQuery = state.getString("wideQuery").orEmpty()
        }
        showPage(
            state?.getString("page") ?: intent.getStringExtra("page").orEmpty(),
            state?.getInt("scroll") ?: 0,
            restoring = state != null,
            focus = if (state == null) intent.getStringExtra("focus") else null,
        )
        val openedName = if (state == null) intent.getStringExtra("opened") else state.getString("openedName")
        val openedFile = if (state == null) intent.getStringExtra("openedFile") else state.getString("openedFile")
        if (openedName != null && openedFile != null) openBackup(openedName, openedFile)
    }

    /**
     * A setting changed: home is built again when it shows unless [reload] says it reads the setting when used, and
     * this page now, in the new colours and where it was.
     */
    fun changed(reload: Reload = Reload.REBUILD) {
        val h = MainActivity.running?.get()?.takeUnless { it.isDestroyed } ?: return finish()
        if (reload == Reload.REBUILD) h.stale = true
        applyOrientation()
        recolor()
        bars()
        refresh()
    }

    fun refresh() = page?.let { showPage(it, scroll?.scrollY ?: 0, restoring = true) }

    override fun onResume() {
        super.onResume()
        leavingForChild = false
        userLeft = false
        val h = MainActivity.running?.get()
        if (h == null || h.isDestroyed) {
            finish()
            return
        }
        val listener = { if (!isFinishing && !isDestroyed && page == SCREEN_SHARE) refresh() }
        shareListener = listener
        ScreenShareService.listener = listener
        // Back from the Android page that grants one, or from screen capture consent: show its new state. (Not on the
        // first resume: it was just built.)
        val searching = panel?.findViewWithTag<EditText>("settingsSearch")?.visibility == View.VISIBLE
        if (
            (page == PERMISSIONS || page == BADGES || page == SCREEN_SHARE || (page == "" && !searching)) &&
                panel?.isAttachedToWindow == true
        )
            refresh()
    }

    override fun onPause() {
        if (ScreenShareService.listener === shareListener) ScreenShareService.listener = null
        shareListener = null
        super.onPause()
    }

    override fun startActivity(intent: Intent?, options: android.os.Bundle?) {
        leavingForChild = true
        try {
            super.startActivity(intent, options)
        } catch (t: Throwable) {
            leavingForChild = false
            throw t
        }
    }

    @Deprecated("Plain Activity result API is fine without androidx")
    override fun startActivityForResult(intent: Intent?, requestCode: Int, options: android.os.Bundle?) {
        leavingForChild = true
        try {
            super.startActivityForResult(intent, requestCode, options)
        } catch (t: Throwable) {
            leavingForChild = false
            throw t
        }
    }

    /** Marks an outgoing runtime permission request so full-screen OEM permission sheets don't finish Settings. */
    internal fun requestPermissionsSafely(permissions: Array<String>, requestCode: Int) {
        leavingForChild = true
        try {
            requestPermissions(permissions, requestCode)
        } catch (t: Throwable) {
            leavingForChild = false
            throw t
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!leavingForChild) userLeft = true
    }

    override fun onStop() {
        super.onStop()
        // Settings is excluded from Recents: when the user leaves via Home/Recents instead of opening a picker or
        // system sub-screen, finish it so its ViewRootImpl and view tree aren't retained alongside MainActivity.
        // Keep Settings alive if a dialog/sheet (ColorEditor, GroupEditor, StyleLink) is open so brief switches
        // (e.g. copying a hex color or style link) don't discard unsaved edits.
        if (userLeft && !leavingForChild && !isChangingConfigurations && dialogs.isEmpty()) finish()
    }

    override fun onSaveInstanceState(out: android.os.Bundle) {
        super.onSaveInstanceState(out)
        page?.let {
            out.putString("page", it)
            out.putInt("scroll", scroll?.scrollY ?: 0)
        }
        out.putString("wideCategory", wideCategory)
        out.putString("wideQuery", wideQuery)
        pendingBackup?.let { (name, file) ->
            out.putString("openedName", name)
            out.putString("openedFile", file)
        }
    }

    override fun handleBack() {
        (panel?.tag as? Runnable)?.run() ?: finish()
    }

    /**
     * A permission a setting needs was refused. Once Android stops asking (after the second refusal), the request
     * returns at once with nothing shown, so the switch looked dead: offer Vulcan's App info, where it can be allowed.
     */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == MainActivity.REQ_SHARE_NOTIFICATIONS) {
            val start = pendingShareStart
            pendingShareStart = false
            if (start) launchScreenCaptureConsent()
            return
        }
        val perm = permissions.firstOrNull() ?: return
        if (
            grantResults.firstOrNull() != android.content.pm.PackageManager.PERMISSION_DENIED ||
                shouldShowRequestPermissionRationale(perm)
        )
            return
        dialog()
            .setMessage(R.string.permission_blocked)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.app_info) { _, _ ->
                runCatching {
                    startActivity(
                        Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", packageName, null),
                        ),
                    )
                }
            }
            .show()
    }

    /** After a restore, an import or a reset: home starts again from what was stored, and settings closes. */
    fun restartHome() {
        MainActivity.running?.get()?.takeUnless { it.isDestroyed }?.recreate()
        finish()
    }

    @Deprecated("Plain Activity result API is fine without androidx")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val h = MainActivity.running?.get()?.takeUnless { it.isDestroyed }
        if (h == null) {
            finish()
            return
        }
        if (shortcutMade(requestCode, resultCode, data)) return
        if (requestCode == MainActivity.REQ_SCREEN_SHARE) {
            if (resultCode == RESULT_OK && data != null) {
                ScreenShareService.start(this, resultCode, data)
                if (page == SCREEN_SHARE) refresh()
            } else toast(R.string.share_cancelled)
            return
        }
        if (requestCode == REQ_HEALTH_KIT_SIGNIN) {
            onHealthKitAuthResult(resultCode, data)
            return
        }
        if (requestCode == REQ_HEALTH_KIT_HMS) {
            onHmsResolveResult()
            return
        }
        val uri = data?.data?.takeIf { resultCode == RESULT_OK } ?: return
        when (requestCode) {
            MainActivity.REQ_BACKUP -> runCatching {
                    val bytes = store.export(h.repo.apps.values.toList()).toByteArray()
                    val out =
                        contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException("Could not open file")
                    out.use { it.write(bytes) }
                    // A provider that took the write and kept nothing leaves a file no restore can read (#167). Its
                    // size is -1 when the provider can't say; only a known 0 counts.
                    val size = runCatching { contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } }
                    if (size.getOrNull() == 0L) throw java.io.IOException(getString(R.string.backup_empty))
                }
                    .onSuccess { toast(R.string.backup_saved) }
                    .onFailure { toast(R.string.backup_failed, it.message) }
            MainActivity.REQ_RESTORE -> confirmRestoreFile(uri)
            MainActivity.REQ_BACKUP_FOLDER ->
                runCatching { store.setBackupFolder(uri) }
                    .onFailure { toast(R.string.backup_folder_failed) }
                    .onSuccess {
                        refresh()
                        // The copies go there now, so a folder that can't be written says so while the user is here.
                        Thread {
                            runCatching { if (!store.autoBackups[0].exists()) store.rotateAutoBackup() }
                            val ok = store.copyAutoBackupsToFolder()
                            runOnUiThread {
                                if (isFinishing || isDestroyed) return@runOnUiThread
                                toast(if (ok) R.string.backup_folder_saved else R.string.backup_folder_failed)
                                refresh()
                            }
                        }
                            .start()
                    }
            // The same review (and widget) steps as the first run, over home: settings closes onto them.
            MainActivity.REQ_DOC ->
                h.readForReview(uri)?.let {
                    h.showImport(it)
                    finish()
                }
        }
    }
}

/** [focus]: a setting's key (from a search); the page opens with that row centred and briefly highlighted. */
fun SettingsActivity.showPage(page: String, scroll: Int = 0, restoring: Boolean = false, focus: String? = null) {
    if (isTwoPane()) {
        showWidePage(page, scroll, restoring, focus)
        return
    }
    // Page to page, the old page stays until the new one covers it.
    val old = panel
    val backward = old != null && !restoring && depth(page) < depth(this.page!!)
    val samePage = old != null && page == this.page
    if (old != null && !restoring && !backward && !samePage) this.scroll?.let { leftAt[this.page!!] = it.scrollY }
    val list =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, (16 * dp).toInt())
        }
    var search: ((String) -> Unit)? = null
    when (page) {
        "" -> search = settingsHome(list)
        BADGES -> badgesPage(list)
        NOW -> nowPage(list)
        COLORS -> colorsPage(list, restoring)
        ICON_PACK_PAGE -> iconPackPage(list)
        BACKUP -> backupPage(list)
        PERMISSIONS -> permissionsPage(list)
        SCREEN_SHARE -> screenSharePage(list)
        HEALTH -> healthPage(list)
        TABS_GROUP -> tabsPage(list)
        DRAWER_FOLDERS -> foldersPage(list)
        CONTRIBUTORS_PAGE -> contributorsPage(list)
        else -> settingsCategory(page, list)
    }
    val maxW = (640 * dp).roundToInt()
    val container =
        object : android.widget.FrameLayout(this) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val mode = MeasureSpec.getMode(widthMeasureSpec)
                    val w = MeasureSpec.getSize(widthMeasureSpec)
                    val clamped =
                        if (mode != MeasureSpec.UNSPECIFIED && w > maxW) MeasureSpec.makeMeasureSpec(maxW, mode)
                        else widthMeasureSpec
                    super.onMeasure(clamped, heightMeasureSpec)
                }
            }
            .apply { addView(list, android.widget.FrameLayout.LayoutParams(-1, -2)) }
    val scrollView =
        ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(container, android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL))
        }
    val title =
        text(
                getString(
                    when (page) {
                        "" -> R.string.settings
                        COLORS -> R.string.custom_colors
                        ICON_PACK_PAGE -> R.string.set_iconPack
                        BACKUP -> R.string.backup_restore
                        PERMISSIONS -> R.string.permissions
                        SCREEN_SHARE -> R.string.screen_share
                        HEALTH -> R.string.health_title
                        CONTRIBUTORS_PAGE -> R.string.contributors
                        else -> GROUP_TITLES.getValue(page)
                    },
                ),
                22f,
            )
            .apply {
                setPaddingRelative((8 * dp).toInt(), 0, 0, 0)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
    // Settings home, as One UI: a search button in the bar turns the title into the search field.
    val field = search?.let { onQuery ->
        EditText(this).apply {
            tag = "settingsSearch"
            visibility = View.GONE
            hint = getString(R.string.settings_search)
            setSingleLine()
            textSize = 18f
            setTextColor(m3.onSurface)
            setHintTextColor(m3.onSurfaceVariant)
            background = null
            setPaddingRelative((8 * dp).toInt(), 0, 0, 0)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            addTextChangedListener(
                object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) {
                        onQuery(s.toString())
                        scrollView.scrollTo(0, 0)
                    }

                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}

                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                },
            )
        }
    }
    val ime = getSystemService(android.view.inputmethod.InputMethodManager::class.java)
    val searchButton = field?.let { f ->
        iconButton("search", getString(R.string.settings_search), m3.onSurface) { v ->
            v.visibility = View.GONE
            title.visibility = View.GONE
            f.visibility = View.VISIBLE
            f.requestFocus()
            ime.showSoftInput(f, 0)
        }
    }
    // Back closes an open search before it leaves the page.
    val back = Runnable {
        if (field?.visibility == View.VISIBLE) {
            ime.hideSoftInputFromWindow(field.windowToken, 0)
            field.setText("")
            field.visibility = View.GONE
            title.visibility = View.VISIBLE
            searchButton?.visibility = View.VISIBLE
        } else if (page == "") finish() else PARENT[page].orEmpty().let { showPage(it, leftAt[it] ?: 0) }
    }
    val panel =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(m3.surface)
            isClickable = true
            addView(
                LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = (64 * dp).toInt() // not a fixed height: a large font scale would cut the title off
                    setPadding((4 * dp).toInt(), 0, (4 * dp).toInt(), 0)
                    addView(iconButton("back", getString(R.string.back), m3.onSurface) { back.run() })
                    addView(title, LinearLayout.LayoutParams(0, -2, 1f))
                    field?.let { addView(it, LinearLayout.LayoutParams(0, -1, 1f)) }
                    searchButton?.let { addView(it) }
                },
                LinearLayout.LayoutParams(-1, -2),
            )
            addView(scrollView, LinearLayout.LayoutParams(-1, 0, 1f))
            tag = back
        }
    // Drop any previous pages still fading out so rapid navigation never leaks view trees in pages.
    for (i in pages.childCount - 1 downTo 0) {
        val child = pages.getChildAt(i)
        if (child !== old) {
            child.animate().cancel()
            pages.removeViewAt(i)
        }
    }
    old?.animate()?.cancel()
    // Back: the parent page goes under the current one, which slides away to uncover it.
    pages.addView(panel, if (old == null) 0 else pages.indexOfChild(old) + if (backward) 0 else 1)
    this.panel = panel
    this.page = page
    this.scroll = scrollView
    // Before the first frame, not after it (post): drawn once at the top, a rebuilt page flashed other rows.
    if (scroll > 0 || focus != null)
        scrollView.viewTreeObserver.addOnPreDrawListener(
            object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    scrollView.viewTreeObserver.removeOnPreDrawListener(this)
                    val target = focus?.let { FOCUS_TARGET[it] ?: it }
                    val row = target?.let { list.findViewWithTag<View>(it) }
                    if (row == null) scrollView.scrollTo(0, scroll)
                    else {
                        val r = android.graphics.Rect().also(row::getDrawingRect)
                        list.offsetDescendantRectToMyCoords(row, r)
                        scrollView.scrollTo(0, r.centerY() - scrollView.height / 2)
                        // As Android's settings: the found row lights up, then fades.
                        row.background?.setHotspot(row.width / 2f, row.height / 2f)
                        row.isPressed = true
                        row.postDelayed({ row.isPressed = false }, 700)
                    }
                    return true
                }
            },
        )
    // Pages slide; Android's "Remove animations" turns this off along with the system's own transitions.
    // From the end side, mirrored in a right-to-left language.
    val shift = 32 * dp * if (resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
    when {
        // The first page comes with the screen, in the system's own animation.
        old == null -> {}
        // A setting changed, or the page is refreshed: at once.
        restoring || samePage -> pages.removeView(old)
        // The parent stays put under it.
        backward -> {
            old.animate()
                .alpha(0f)
                .translationX(shift)
                .setDuration(150)
                .setInterpolator(EASE)
                .withEndAction { pages.removeView(old) }
                .start()
        }
        else -> {
            panel.alpha = 0f
            panel.translationX = shift
            panel
                .animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(150)
                .setInterpolator(EASE)
                .withEndAction { pages.removeView(old) }
                .start()
        }
    }
}

// ---- Two-pane (iPadOS-style) settings for wide windows ----

/** A white glyph on a coloured rounded square, as in iPadOS Settings. */
private class SettingsBadgeDrawable(
    private val glyph: Drawable,
    color: Int,
    private val size: Int,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val rect = android.graphics.RectF()

    override fun getIntrinsicWidth() = size

    override fun getIntrinsicHeight() = size

    override fun draw(canvas: Canvas) {
        val b = bounds
        val s = minOf(b.width(), b.height()).toFloat()
        val l = b.left + (b.width() - s) / 2f
        val t = b.top + (b.height() - s) / 2f
        rect.set(l, t, l + s, t + s)
        canvas.drawRoundRect(rect, s * 0.27f, s * 0.27f, paint)
        val g = s * 0.57f
        val gl = l + (s - g) / 2f
        val gt = t + (s - g) / 2f
        glyph.setBounds(gl.roundToInt(), gt.roundToInt(), (gl + g).roundToInt(), (gt + g).roundToInt())
        glyph.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        glyph.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        glyph.colorFilter = colorFilter
    }

    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** The iPadOS-style settings badge for [name]: a white glyph on a coloured rounded square. */
internal fun VulcanActivity.settingsBadge(name: String, color: Int, sizeDp: Float = 30f): Drawable =
    SettingsBadgeDrawable(symbol(name, Color.WHITE, sizeDp * 0.56f), color, (sizeDp * dp).roundToInt())

/** iPadOS-inspired colours for settings categories and launcher rows. */
internal fun settingsColor(key: String): Int =
    when (key) {
        HOME -> 0xFF0A7AFF.toInt()
        DRAWER -> 0xFF4A5AD8.toInt()
        FOLDERS -> 0xFFD96B10.toInt()
        LOOK -> 0xFFC9397B.toInt()
        SEARCH_GROUP,
        DOCK_GROUP,
        "dock" -> 0xFF0B8C9C.toInt()
        GESTURES -> 0xFF2E8B4E.toInt()
        NOW -> 0xFFB07A0C.toInt()
        BADGES -> 0xFFD23B32.toInt()
        BACKUP -> 0xFF5C6B8A.toInt()
        PERMISSIONS -> 0xFF0F8A74.toInt()
        SCREEN_SHARE -> 0xFF2563EB.toInt()
        HEALTH -> 0xFFE14B6A.toInt()
        CONTRIBUTORS_PAGE -> 0xFF8E44AD.toInt()
        "huaweiAccount" -> 0xFFC5221F.toInt()
        "language" -> 0xFF4A5AD8.toInt()
        "restart" -> 0xFF2E8B4E.toInt()
        else -> 0xFF6B7280.toInt()
    }

/** The device profile name shown in Settings' account header; blank names fall back to the local label. */
internal fun VulcanActivity.settingsProfileName(): String =
    runCatching {
        // UserManager.getUserName() arrived in Android 14; older devices use the local fallback label.
        if (android.os.Build.VERSION.SDK_INT >= 34) getSystemService(android.os.UserManager::class.java)?.userName
        else null
    }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotEmpty() } ?: getString(R.string.settings_profile_default)

/** The bundled circular profile photo, with an original gradient initial as a fallback; it reads no account data. */
private fun SettingsActivity.profileAvatar(name: String): View {
    getDrawable(R.drawable.profile_avatar)?.let { photo ->
        return ImageView(this).apply {
            setImageDrawable(photo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }
    val base = settingsColor("huaweiAccount")
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    return android.widget.TextView(this).apply {
        text = initial
        textSize = 20f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        background =
            GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(blend(base, Color.WHITE, 0.18f), base),
                )
                .apply { shape = GradientDrawable.OVAL }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
}

/** The macOS-style account header at the top of the sidebar: avatar, the Android profile name, and "Huawei Account". */
private fun SettingsActivity.accountHeader(): View {
    val name = settingsProfileName()
    val subtitle = getString(R.string.huawei_account)
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative((20 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), (10 * dp).toInt())
        background = pressable(null, 14 * dp)
        contentDescription = "$name, $subtitle"
        setOnClickListener { openHuaweiAccount() }
        addView(
            profileAvatar(name),
            LinearLayout.LayoutParams((48 * dp).roundToInt(), (48 * dp).roundToInt()),
        )
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPaddingRelative((12 * dp).toInt(), 0, 0, 0)
                addView(
                    text(name, 16f, m3.onSurface, medium = true).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    },
                )
                addView(
                    text(subtitle, 13f, m3.onSurfaceVariant).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding(0, (2 * dp).toInt(), 0, 0)
                    },
                )
            },
            LinearLayout.LayoutParams(0, -2, 1f),
        )
    }
}

/** A small trailing chevron for a settings row that opens another page or sheet. */
fun SettingsActivity.navChevron(): View =
    ImageView(this).apply {
        setImageDrawable(symbol("right", m3.onSurfaceVariant, 16f))
        scaleType = ImageView.ScaleType.CENTER
        alpha = 0.55f
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        layoutParams = LinearLayout.LayoutParams((20 * dp).roundToInt(), (20 * dp).roundToInt())
    }

/** A row's existing trailing view, when it has one, followed by its chevron. */
fun SettingsActivity.withChevron(first: View? = null): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        if (first != null) {
            val lp = first.layoutParams
            addView(
                first,
                LinearLayout.LayoutParams(lp?.width ?: -2, lp?.height ?: -2).apply {
                    marginEnd = (10 * dp).toInt()
                },
            )
        }
        addView(navChevron())
    }

/** The hero card data for a settings page: its badge glyph, colour key and one-line description. */
private data class SettingsHero(val icon: String, val colorKey: String, val description: Int)

private fun settingsHero(page: String): SettingsHero? =
    when (page) {
        HOME,
        DRAWER,
        FOLDERS,
        LOOK,
        SEARCH_GROUP,
        GESTURES,
        NOW,
        BADGES -> CATEGORY_INFO[page]?.let { (icon, info) -> SettingsHero(icon, page, info) }
        DOCK_GROUP -> SettingsHero("dock", DOCK_GROUP, R.string.cat_dock)
        TABS_GROUP -> SettingsHero("tabs", DRAWER, R.string.cat_tabs)
        DRAWER_FOLDERS -> SettingsHero("folder", FOLDERS, R.string.cat_drawer_folders)
        COLORS -> SettingsHero("palette", LOOK, R.string.cat_colors)
        ICON_PACK_PAGE -> SettingsHero("apps", LOOK, R.string.cat_icon_pack)
        BACKUP -> SettingsHero("archive", BACKUP, R.string.backup_restore_info)
        PERMISSIONS -> SettingsHero("shield", PERMISSIONS, R.string.permissions_info)
        SCREEN_SHARE -> SettingsHero("screen", SCREEN_SHARE, R.string.share_summary)
        HEALTH -> SettingsHero("heart", HEALTH, R.string.health_summary)
        CONTRIBUTORS_PAGE -> SettingsHero("person", CONTRIBUTORS_PAGE, R.string.contrib_info)
        else -> null
    }

/** macOS-style detail header card: large badge, page title and description, centred over the page's panels. */
private fun SettingsActivity.wideHero(page: String): View? {
    val spec = settingsHero(page) ?: return null
    return LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        housing(this, 22 * dp)
        setPadding((24 * dp).toInt(), (20 * dp).toInt(), (24 * dp).toInt(), (20 * dp).toInt())
        addView(
            ImageView(context).apply {
                setImageDrawable(settingsBadge(spec.icon, settingsColor(spec.colorKey), 54f))
                scaleType = ImageView.ScaleType.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((68 * dp).roundToInt(), (68 * dp).roundToInt()),
        )
        addView(
            text(pageTitle(page), 26f, m3.onSurface, medium = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, (12 * dp).toInt(), 0, 0)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
        )
        addView(
            text(getString(spec.description), 14f, m3.onSurfaceVariant).apply {
                gravity = Gravity.CENTER
                setPadding(0, (6 * dp).toInt(), 0, 0)
                maxLines = 3
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
        )
    }
}

/** A compact back-only bar for child pages; the page's own title lives in its hero card. */
private fun SettingsActivity.wideBackBar(back: Runnable): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative((8 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), 0)
        addView(
            iconButton("back", getString(R.string.back), m3.onSurface) {
                hideWideKeyboard()
                back.run()
            },
        )
    }

/** At or above this window width, Settings shows the category sidebar and the selected page side by side. */
internal const val TWO_PANE_MIN_WIDTH = 600

/** Whether the current window is wide enough for the two-pane settings layout. */
internal fun SettingsActivity.isTwoPane() = resources.configuration.screenWidthDp >= TWO_PANE_MIN_WIDTH

/** The top-level category a settings page belongs to (a child page's parent, or the page itself). */
internal fun rootCategory(page: String): String {
    var p = page
    while (true) {
        val parent = PARENT[p] ?: return p
        p = parent
    }
}

/** The heading shown at the top of a settings page. */
internal fun SettingsActivity.pageTitle(page: String): String =
    when (page) {
        "" -> getString(R.string.settings)
        COLORS -> getString(R.string.custom_colors)
        ICON_PACK_PAGE -> getString(R.string.set_iconPack)
        BACKUP -> getString(R.string.backup_restore)
        PERMISSIONS -> getString(R.string.permissions)
        SCREEN_SHARE -> getString(R.string.screen_share)
        HEALTH -> getString(R.string.health_title)
        CONTRIBUTORS_PAGE -> getString(R.string.contributors)
        else -> getString(GROUP_TITLES[page] ?: 0)
    }

/** Settings matching [q] by title, summary or category name, for the search results page. */
internal fun SettingsActivity.settingsSearchHits(q: String): List<Choice> {
    val iconPack = Choice(LOOK, "iconPack", R.string.set_iconPack, "", listOf(""))
    val words = q.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return (listOf(iconPack) + LOOKS + PAGE_CHOICES).filter { c ->
        c.group in GROUP_TITLES &&
            shows(c) &&
            run {
                val haystack =
                    listOf(c.title, c.info, GROUP_TITLES.getValue(c.group))
                        .filter { it != 0 }
                        .joinToString(" ") { getString(it) }
                words.all { w -> haystack.contains(w, ignoreCase = true) }
            }
    }
}

/** Wide Settings entry point called from [showPage]. */
fun SettingsActivity.showWidePage(page: String, scroll: Int = 0, restoring: Boolean = false, focus: String? = null) {
    val detailPage =
        when {
            page.isNotEmpty() -> page
            wideCategory.isNotEmpty() -> wideCategory
            else -> HOME
        }
    wideCategory = if (page == "") rootCategory(detailPage) else rootCategory(page)
    this.page = detailPage
    // Rebuild the shell so recolours and refreshes show in both panes.
    val old = wideShell
    if (old != null) pages.removeView(old)
    val sideW = (if (resources.configuration.screenWidthDp >= 900) 300 else 232) * dp
    val side =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(m3.surfaceContainer, 0f)
        }
    val search =
        EditText(this).apply {
            tag = "wideSettingsSearch"
            hint = getString(R.string.settings_search)
            setSingleLine()
            textSize = 15f
            setTextColor(m3.onSurface)
            setHintTextColor(m3.onSurfaceVariant)
            minHeight = (44 * dp).toInt()
            setPaddingRelative((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
            compoundDrawablePadding = (8 * dp).toInt()
            setCompoundDrawablesRelative(
                symbol("search", m3.onSurfaceVariant, 18f).apply { setBounds(0, 0, intrinsicWidth, intrinsicHeight) },
                null,
                null,
                null,
            )
            background =
                rounded(
                    if (m3.housing) m3.well else blend(m3.surface, m3.onSurface, if (m3.dark) 0.12f else 0.07f),
                    22 * dp,
                )
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            if (wideQuery.isNotEmpty()) setText(wideQuery)
            addTextChangedListener(
                object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}

                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}

                    override fun afterTextChanged(s: Editable?) {
                        if (wideUpdatingText) return
                        wideQuery = s.toString()
                        if (wideQuery.isBlank()) renderWideDetail(wideCategory, 0, null)
                        else renderWideSearch(wideQuery)
                    }
                },
            )
        }
    wideSearch = search
    side.addView(
        search,
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins((14 * dp).toInt(), (16 * dp).toInt(), (14 * dp).toInt(), (4 * dp).toInt())
        },
    )
    side.addView(
        accountHeader(),
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins((6 * dp).toInt(), (4 * dp).toInt(), (6 * dp).toInt(), (2 * dp).toInt())
        },
    )
    val nav = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    wideNav = nav
    side.addView(
        ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(nav, android.widget.FrameLayout.LayoutParams(-1, -2))
        },
        LinearLayout.LayoutParams(-1, 0, 1f),
    )
    val detail =
        android.widget.FrameLayout(this).apply {
            setBackgroundColor(m3.surface)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
    wideDetail = detail
    val shell =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(m3.surface, 0f)
            addView(side, LinearLayout.LayoutParams(sideW.roundToInt(), -1))
            addView(
                View(context).apply { setBackgroundColor(m3.outlineVariant) },
                LinearLayout.LayoutParams(maxOf(1, dp.roundToInt()), -1),
            )
            addView(detail, LinearLayout.LayoutParams(0, -1, 1f))
        }
    wideShell = shell
    pages.addView(shell, android.widget.FrameLayout.LayoutParams(-1, -1))
    renderWideNav()
    if (wideQuery.isNotEmpty()) renderWideSearch(wideQuery) else renderWideDetail(detailPage, scroll, focus)
}

/** Fills the sidebar with the category list and launcher actions, highlighting [wideCategory]. */
internal fun SettingsActivity.renderWideNav() {
    val nav = wideNav ?: return
    val scrollY = (nav.parent as? ScrollView)?.scrollY ?: 0
    nav.removeAllViews()
    val pad = (8 * dp).toInt()
    fun section(title: Int?) {
        if (title == null) return
        nav.addView(
            legend(getString(title), 11f, m3.onSurfaceVariant).apply {
                setPaddingRelative((28 * dp).toInt(), (14 * dp).toInt(), (16 * dp).toInt(), (6 * dp).toInt())
            },
        )
    }
    fun select(page: String) {
        wideUpdatingText = true
        wideSearch?.setText("")
        wideUpdatingText = false
        wideQuery = ""
        wideCategory = rootCategory(page)
        renderWideNav()
        renderWideDetail(page, 0, null)
    }
    fun row(pageKey: String, iconName: String, label: CharSequence, selected: Boolean, onClick: () -> Unit) {
        val ink = if (selected) Color.WHITE else m3.onSurface
        val bg =
            if (selected) pressable(rounded(0xFF0A6ED1.toInt(), 12 * dp), 12 * dp, Color.WHITE)
            else pressable(null, 12 * dp, ink)
        nav.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = (48 * dp).toInt()
                setPaddingRelative((12 * dp).toInt(), 0, (12 * dp).toInt(), 0)
                background = bg
                addView(
                    ImageView(context).apply {
                        setImageDrawable(settingsBadge(iconName, settingsColor(pageKey), 29f))
                        scaleType = ImageView.ScaleType.CENTER
                    },
                    LinearLayout.LayoutParams((30 * dp).toInt(), (30 * dp).toInt()).apply {
                        marginEnd = (12 * dp).toInt()
                    },
                )
                addView(
                    text(label, 16f, ink, medium = selected).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    },
                    LinearLayout.LayoutParams(0, -2, 1f),
                )
                setOnClickListener { onClick() }
            },
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins((12 * dp).toInt(), (2 * dp).toInt(), (12 * dp).toInt(), (2 * dp).toInt())
            },
        )
    }
    section(R.string.panel_launcher)
    val categories = listOf(HOME, DRAWER, FOLDERS, LOOK, SEARCH_GROUP, GESTURES, NOW, BADGES)
    for (name in categories) {
        val info = CATEGORY_INFO.getValue(name)
        row(name, info.first, getString(GROUP_TITLES.getValue(name)), wideCategory == name) { select(name) }
    }
    section(R.string.settings)
    row(BACKUP, "archive", getString(R.string.backup_restore), wideCategory == BACKUP) { select(BACKUP) }
    row(SCREEN_SHARE, "screen", getString(R.string.screen_share), wideCategory == SCREEN_SHARE) {
        select(SCREEN_SHARE)
    }
    row(HEALTH, "heart", getString(R.string.health_title), wideCategory == HEALTH) { select(HEALTH) }
    row(PERMISSIONS, "shield", getString(R.string.permissions), wideCategory == PERMISSIONS) { select(PERMISSIONS) }
    row(CONTRIBUTORS_PAGE, "person", getString(R.string.contributors), wideCategory == CONTRIBUTORS_PAGE) {
        select(CONTRIBUTORS_PAGE)
    }
    row("language", "globe", getString(R.string.language), false) { pickLanguage() }
    row("defaultHome", "home", getString(R.string.default_home), false) {
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            .onFailure { toast(R.string.no_app_handles) }
    }
    row("restart", "refresh", getString(R.string.restart), false) { restartHome() }
    row("about", "info", getString(R.string.about), false) {
        dialog()
            .setTitle(R.string.app_name)
            .setIcon(R.mipmap.ic_launcher)
            .setMessage(R.string.about_text)
            .setNeutralButton(R.string.privacy_policy) { _, _ -> showPrivacyPolicy() }
            .setPositiveButton(R.string.ok, null)
            .show()
    }
    nav.setPadding(0, 0, 0, pad)
    (nav.parent as? ScrollView)?.scrollTo(0, scrollY)
}

/** Builds [page] into the detail pane, replacing any previous detail or search results. */
internal fun SettingsActivity.renderWideDetail(page: String, scroll: Int = 0, focus: String? = null) {
    val detail = wideDetail ?: return
    this.page = page
    val back = Runnable {
        if (wideQuery.isNotEmpty()) {
            clearWideSearch()
            renderWideDetail(page, 0, null)
        } else {
            val parent = PARENT[page]
            if (parent != null) {
                wideCategory = rootCategory(parent)
                renderWideNav()
                renderWideDetail(parent, 0, null)
            } else finish()
        }
    }
    detail.removeAllViews()
    val column =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            if (depth(page) == 2) addView(wideBackBar(back), LinearLayout.LayoutParams(-1, -2))
        }
    detail.addView(column, android.widget.FrameLayout.LayoutParams(-1, -1))
    val list =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, (24 * dp).toInt())
        }
    wideHero(page)?.let { hero ->
        list.addView(
            hero,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (4 * dp).toInt())
            },
        )
    }
    when (page) {
        BADGES -> badgesPage(list)
        NOW -> nowPage(list)
        COLORS -> colorsPage(list, restoring = false)
        ICON_PACK_PAGE -> iconPackPage(list)
        BACKUP -> backupPage(list)
        PERMISSIONS -> permissionsPage(list)
        SCREEN_SHARE -> screenSharePage(list)
        HEALTH -> healthPage(list)
        TABS_GROUP -> tabsPage(list)
        DRAWER_FOLDERS -> foldersPage(list)
        CONTRIBUTORS_PAGE -> contributorsPage(list)
        else -> settingsCategory(if (page.isEmpty()) HOME else page, list)
    }
    val maxW = (760 * dp).roundToInt()
    val container =
        object : android.widget.FrameLayout(this) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val mode = MeasureSpec.getMode(widthMeasureSpec)
                    val w = MeasureSpec.getSize(widthMeasureSpec)
                    val clamped =
                        if (mode != MeasureSpec.UNSPECIFIED && w > maxW) MeasureSpec.makeMeasureSpec(maxW, mode)
                        else widthMeasureSpec
                    super.onMeasure(clamped, heightMeasureSpec)
                }
            }
            .apply { addView(list, android.widget.FrameLayout.LayoutParams(-1, -2)) }
    val scrollView =
        ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(container, android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL))
        }
    column.addView(scrollView, LinearLayout.LayoutParams(-1, 0, 1f))
    detail.tag = back
    panel = detail
    this.scroll = scrollView
    if (scroll > 0 || focus != null)
        scrollView.viewTreeObserver.addOnPreDrawListener(
            object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    scrollView.viewTreeObserver.removeOnPreDrawListener(this)
                    val target = focus?.let { FOCUS_TARGET[it] ?: it }
                    val row = target?.let { list.findViewWithTag<View>(it) }
                    if (row == null) scrollView.scrollTo(0, scroll)
                    else {
                        val r = android.graphics.Rect().also(row::getDrawingRect)
                        list.offsetDescendantRectToMyCoords(row, r)
                        scrollView.scrollTo(0, r.centerY() - scrollView.height / 2)
                        row.background?.setHotspot(row.width / 2f, row.height / 2f)
                        row.isPressed = true
                        row.postDelayed({ row.isPressed = false }, 700)
                    }
                    return true
                }
            },
        )
}

/** The detail pane's fixed heading: an optional back button and the large page title. */
private fun SettingsActivity.wideHeader(title: String, hasBack: Boolean, back: Runnable): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = (64 * dp).toInt()
        setPaddingRelative(
            (if (hasBack) 4 else 20) * dp.toInt(),
            (12 * dp).toInt(),
            (20 * dp).toInt(),
            (4 * dp).toInt(),
        )
        if (hasBack)
            addView(
                iconButton("back", getString(R.string.back), m3.onSurface) {
                    hideWideKeyboard()
                    back.run()
                },
            )
        addView(
            text(title, 28f, m3.onSurface, medium = true).apply {
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                if (hasBack) marginStart = (4 * dp).toInt()
            },
        )
    }

/** Shows the settings matching [q] in the detail pane, leaving the sidebar field focused. */
internal fun SettingsActivity.renderWideSearch(q: String) {
    val detail = wideDetail ?: return
    detail.removeAllViews()
    val hide = Runnable {
        clearWideSearch()
        renderWideDetail(wideCategory, 0, null)
    }
    detail.tag = hide
    val column =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(wideHeader(getString(R.string.sec_results), true, hide), LinearLayout.LayoutParams(-1, -2))
        }
    detail.addView(column, android.widget.FrameLayout.LayoutParams(-1, -1))
    val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val hits = settingsSearchHits(q)
    if (hits.isEmpty()) {
        list.addView(
            text(getString(R.string.settings_no_match), 15f, m3.onSurfaceVariant).apply {
                gravity = Gravity.CENTER
                setPadding(0, (40 * dp).toInt(), 0, 0)
            },
        )
    } else {
        panel(
            list,
            null,
            hits.map { c ->
                listItem(
                    null,
                    getString(c.title),
                    getString(GROUP_TITLES.getValue(c.group)),
                    trailing = navChevron(),
                ) { v ->
                    hideWideKeyboard()
                    hide.run()
                    val page = c.group
                    wideCategory = rootCategory(page)
                    renderWideNav()
                    renderWideDetail(page, 0, focus = c.key)
                }
            },
        )
    }
    val maxW = (760 * dp).roundToInt()
    val container =
        object : android.widget.FrameLayout(this) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val mode = MeasureSpec.getMode(widthMeasureSpec)
                    val w = MeasureSpec.getSize(widthMeasureSpec)
                    val clamped =
                        if (mode != MeasureSpec.UNSPECIFIED && w > maxW) MeasureSpec.makeMeasureSpec(maxW, mode)
                        else widthMeasureSpec
                    super.onMeasure(clamped, heightMeasureSpec)
                }
            }
            .apply { addView(list, android.widget.FrameLayout.LayoutParams(-1, -2)) }
    val scrollView =
        ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(container, android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL))
        }
    column.addView(scrollView, LinearLayout.LayoutParams(-1, 0, 1f))
    panel = detail
    scroll = scrollView
}

private fun SettingsActivity.clearWideSearch() {
    wideUpdatingText = true
    wideSearch?.setText("")
    wideUpdatingText = false
    wideQuery = ""
}

private fun SettingsActivity.hideWideKeyboard() {
    val field = wideSearch ?: return
    getSystemService(android.view.inputmethod.InputMethodManager::class.java)
        .hideSoftInputFromWindow(field.windowToken, 0)
}

/** Builds the settings home into [page]; returns the search: given a query, its matches replace the page. */
private fun SettingsActivity.settingsHome(page: LinearLayout): (String) -> Unit {
    val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    list.addView(
        accountHeader(),
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins((8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), 0)
        },
    )
    list.addView(nameplate())
    page.addView(results)
    page.addView(list)
    val search = { q: String ->
        results.removeAllViews()
        list.visibility = if (q.isBlank()) View.VISIBLE else View.GONE
        if (q.isNotBlank()) {
            val hits = settingsSearchHits(q)
            if (hits.isEmpty())
                results.addView(
                    text(getString(R.string.settings_no_match), 15f, m3.onSurfaceVariant).apply {
                        gravity = Gravity.CENTER
                        setPadding(0, (32 * dp).toInt(), 0, 0)
                    },
                )
            else
                panel(
                    results,
                    null,
                    hits.map { c ->
                        listItem(
                            null,
                            getString(c.title),
                            getString(GROUP_TITLES.getValue(c.group)),
                            trailing = navChevron(),
                        ) { v ->
                            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                                .hideSoftInputFromWindow(v.windowToken, 0)
                            showPage(c.group, focus = c.key)
                        }
                    },
                )
        }
    }
    fun category(name: String) =
        CATEGORY_INFO.getValue(name).let { (icon, info) ->
            listItem(
                settingsBadge(icon, settingsColor(name)),
                getString(GROUP_TITLES.getValue(name)),
                getString(info),
                badge = true,
            ) {
                showPage(name)
            }
        }
    panel(
        list,
        getString(R.string.settings),
        listOf(HOME, DRAWER, FOLDERS, LOOK, SEARCH_GROUP, GESTURES, NOW, BADGES).map(::category),
    )
    panel(
        list,
        getString(R.string.panel_launcher),
        listOf(
            listItem(
                settingsBadge("globe", settingsColor("language")),
                getString(R.string.language),
                L10n.currentLanguageTag(this)?.let(L10n::nativeLanguageName) ?: getString(R.string.language_system),
                badge = true,
            ) {
                pickLanguage()
            },
            listItem(
                settingsBadge("archive", settingsColor(BACKUP)),
                getString(R.string.backup_restore),
                getString(R.string.backup_restore_info),
                badge = true,
            ) {
                showPage(BACKUP)
            },
            listItem(
                settingsBadge("screen", settingsColor(SCREEN_SHARE)),
                getString(R.string.screen_share),
                getString(R.string.share_summary),
                badge = true,
            ) {
                showPage(SCREEN_SHARE)
            },
            listItem(
                settingsBadge("heart", settingsColor(HEALTH)),
                getString(R.string.health_title),
                getString(R.string.health_summary),
                badge = true,
            ) {
                showPage(HEALTH)
            },
            listItem(
                settingsBadge("shield", settingsColor(PERMISSIONS)),
                getString(R.string.permissions),
                getString(R.string.permissions_info),
                badge = true,
            ) {
                showPage(PERMISSIONS)
            },
            listItem(
                settingsBadge("home", settingsColor("defaultHome")),
                getString(R.string.default_home),
                getString(
                    if (runCatching { home.launcherApps.hasShortcutHostPermission() }.getOrDefault(false))
                        R.string.default_home_is
                    else R.string.default_home_info,
                ),
                badge = true,
            ) {
                runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                    .onFailure { toast(R.string.no_app_handles) }
            },
            listItem(
                settingsBadge("refresh", settingsColor("restart")),
                getString(R.string.restart),
                null,
                badge = true,
            ) {
                restartHome()
            },
            listItem(
                settingsBadge("person", settingsColor(CONTRIBUTORS_PAGE)),
                getString(R.string.contributors),
                getString(R.string.contrib_info),
                badge = true,
            ) {
                showPage(CONTRIBUTORS_PAGE)
            },
            listItem(
                settingsBadge("info", settingsColor("about")),
                getString(R.string.about),
                null,
                badge = true,
            ) {
                dialog()
                    .setTitle(R.string.app_name)
                    .setIcon(R.mipmap.ic_launcher)
                    .setMessage(R.string.about_text)
                    .setNeutralButton(R.string.privacy_policy) { _, _ -> showPrivacyPolicy() }
                    .setPositiveButton(R.string.ok, null)
                    .show()
            },
        ),
    )
    return search
}

internal fun SettingsActivity.pickLanguage() {
    val tags = L10n.availableLanguages(resources)
    val current = L10n.currentLanguageTag(this)
    val selected = if (current == null) 0 else (L10n.matchLanguageIndex(current, tags) + 1).coerceAtLeast(0)
    val labels = (listOf(getString(R.string.language_system)) + tags.map(L10n::nativeLanguageName)).toTypedArray()
    sheet()
        .setTitle(R.string.language)
        .setSingleChoiceItems(labels, selected) { d, which ->
            d.dismiss()
            val next = if (which == 0) null else tags[which - 1]
            if (next == current) return@setSingleChoiceItems
            L10n.setLanguage(this, next)
            if (android.os.Build.VERSION.SDK_INT < 33) {
                MainActivity.running?.get()?.takeUnless { it.isDestroyed }?.recreate()
                recreate()
            }
        }
        .show()
}

private val SettingsActivity.versionName
    get() = packageManager.getPackageInfo(packageName, 0).versionName

/** Rows on one raised face, divided by hairlines, under a printed legend: one panel of the appliance. */
fun SettingsActivity.panel(list: LinearLayout, title: String?, rows: List<View>) {
    if (title != null)
        list.addView(
            legend(title, 12f).apply {
                setPaddingRelative((32 * dp).toInt(), (20 * dp).toInt(), (16 * dp).toInt(), (8 * dp).toInt())
            },
        )
    list.addView(
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            housing(this, PANEL_RADIUS * dp)
            elevation = PANEL_REST * dp
            clipToOutline = true
            setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
            rows.forEachIndexed { i, row ->
                // The hairline starts under the text, past a row's icon well.
                if (i > 0)
                    addView(
                        View(context).apply { setBackgroundColor(m3.outlineVariant) },
                        LinearLayout.LayoutParams(-1, maxOf(1, (dp / 2).roundToInt())).apply {
                            marginStart =
                                ((if ((rows[i - 1] as? LinearLayout)?.getChildAt(0) is ImageView) 72 else 16) * dp)
                                    .toInt()
                            marginEnd = (16 * dp).toInt()
                        },
                    )
                addView(row)
            }
        },
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(
                (16 * dp).toInt(),
                if (title == null) (8 * dp).toInt() else 0,
                (16 * dp).toInt(),
                (8 * dp).toInt(),
            )
        },
    )
}

/** The rating plate at the top of settings: the name and version, printed on a raised face. */
private fun SettingsActivity.nameplate() =
    LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        housing(this, PANEL_RADIUS * dp)
        elevation = PANEL_REST * dp
        setPadding((20 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt())
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(
                    text(getString(R.string.app_name), 34f).apply {
                        typeface =
                            android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
                        letterSpacing = -0.02f
                    },
                )
                addView(
                    legend(getString(R.string.version, versionName), 11f, m3.onSurfaceVariant).apply {
                        setPadding(0, (6 * dp).toInt(), 0, 0)
                    },
                )
            },
            LinearLayout.LayoutParams(0, -2, 1f),
        )
        addView(
            ImageView(context).apply {
                setImageResource(R.mipmap.ic_launcher)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams((64 * dp).toInt(), (64 * dp).toInt()).apply {
                marginStart = (16 * dp).toInt()
            },
        )
        layoutParams =
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins((16 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), (4 * dp).toInt())
            }
    }

/** Android 17 ignores `icon_blacklist`'s `clock` token, so Hide the status bar clock is hidden on API 37+. */
internal fun SettingsActivity.shows(c: Choice) = c.key != "hideClock" || android.os.Build.VERSION.SDK_INT < 37

internal fun SettingsActivity.settingsCategory(group: String, list: LinearLayout) {
    val choices = LOOKS.filter { it.group == group && shows(it) }
    fun pickNamed(c: Choice) {
        val names = c.values.indices.map { choiceName(c, it) }
        val checked = c.values.indexOf(looks[c])
        val onPick =
            android.content.DialogInterface.OnClickListener { d, j ->
                d.dismiss()
                applyChoice(c, c.values[j])
                changed(c.reload)
            }
        sheet()
            .setTitle(c.title)
            .setSingleChoiceItems(names.toTypedArray(), checked, onPick)
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
    fun pick(c: Choice) =
        when {
            c.key == "accent" ->
                pickTheme(c) {
                    applyChoice(c, it)
                    changed()
                }
            else -> pickNamed(c)
        }
    fun row(c: Choice): View =
        when {
            c.values.toSet() == setOf("on", "off") -> {
                if (c.key in listOf("dockBehindNav", "dockOverlay", "dockInfinite") && !looks.dockOn) {
                    sheetToggle(
                        getString(c.title),
                        getString(R.string.dock_off_unused),
                        checked = looks[c] == "on",
                        enabled = false,
                    ) {}
                } else if (c.key == "dockInfinite" && looks.dockPages < 2) {
                    sheetToggle(
                        getString(c.title),
                        getString(R.string.dock_infinite_single_page),
                        checked = looks[c] == "on",
                        enabled = false,
                    ) {}
                } else {
                    val toggle = Toggle(this, looks[c] == "on")
                    listItem(
                            null,
                            getString(c.title),
                            if (c.info != 0) getString(c.info) else null,
                            trailing = toggle,
                        ) {
                            toggle.checked = !toggle.checked
                            applyChoice(c, if (toggle.checked) "on" else "off")
                            if (c.key == "dock" || c.key == "webSearch") refresh()
                        }
                        .apply { readAsSwitch(toggle) }
                }
            }
            c.action -> gestureActionRow(c)
            else ->
                listItem(null, getString(c.title), valueName(c), trailing = withChevron(swatch(c))) {
                    pick(c)
                }
        }.apply { tag = c.key }
    val byKey = choices.associateBy { it.key }
    fun link(key: String): View? =
        when (key) {
            // Consolidated Home screen rows (HomeSheets.kt)
            "cols+rows+subgrid+pageMargin" -> homeGridPaddingRow()
            "iconSize+labels+labelSize+labelColor+labelFont+labelLines+labelShadow" -> homeIconsLabelsRow()
            "searchBar+searchStyle+searchIcons+searchColor" -> homeSearchBarRow()
            "@pages" -> homePagesRow().apply { tag = "pages" }
            "@defaultPage" -> homeDefaultPageRow().apply { tag = "defaultPage" }
            "indicator+indicatorColor" -> homeIndicatorRow()
            "scrollEffect" -> homeTransitionRow()
            "wallpaperScroll" -> homeWallpaperScrollRow()
            "widgetRadius+widgetPadding+widgetOverlap" -> homeWidgetFrameRow()
            "statusBar+darkStatusIcons+hideClock" -> homeStatusBarRow()
            "orientation" -> homeOrientationRow()
            "@dock" ->
                listItem(
                    settingsBadge("dock", settingsColor(DOCK_GROUP)),
                    getString(R.string.group_dock),
                    getString(R.string.cat_dock),
                    trailing = navChevron(),
                    badge = true,
                ) {
                    showPage(DOCK_GROUP)
                }
            // Consolidated Dock subpage rows (HomeSheets.kt)
            "@dockApps" -> dockAppsRow()
            "dockCols+dockPages+dockIconSize+dockLabels+dockPadding" -> dockIconsLayoutRow()
            "dockBg+dockColor+dockAlpha+dockShadow" -> dockBackgroundRow()
            "dockAfterLaunch" -> dockAfterLaunchRow()
            // Consolidated App drawer rows (DrawerSheets.kt)
            "drawerStyle+drawerAlpha+drawerTheme" -> drawerStyleOpacityRow()
            "drawerCols+drawerRows+drawerGridLand+drawerIconSize+drawerLabels+drawerLabelSize" -> drawerGridIconsRow()
            "drawerSearch+pullToSearch+showKeyboard" -> drawerSearchRow()
            "drawerAnim" -> drawerAnimRow()
            "drawerSort" -> drawerSortRow()
            "frequent" -> drawerFrequentRow()
            "fastScroll" -> drawerFastScrollRow()
            // Consolidated Folders rows (FolderSheets.kt)
            "folderPreview+folderBg+folderClip+folderFirstBig+folderIconColor" -> folderIconRow()
            "folderWindow+folderScroll+folderColor+folderAlpha+folderRadius" -> folderWindowRow()
            "folderCols+folderRows" -> folderGridRow()
            "folderIconSize+folderNames+folderLabelSize+folderLabelFont+folderLabelColor" -> folderLabelsRow()
            // Consolidated Look & feel rows (LookSheets.kt)
            "iconPack+themedIcons+autogen" -> lookIconPackRow()
            "shape+reshape+normalize+iconShadow+legacyIcons" -> lookIconShapeRow()
            "iconStyle" -> lookIconStyleRow()
            "nightMode+nightStart+nightEnd" -> lookNightModeRow()
            "launchAnim" -> lookAppAnimRow()
            "popupStyle" -> popupStyleRow()
            "popupItems" -> popupItemsRow()
            "wiggle" -> lookWiggleRow()
            // Consolidated Search & Gestures rows (SearchNowSheets.kt, GestureSheets.kt)
            "searchEngine" -> searchEngineRow()
            "homeFirst" -> homeFirstRow()
            "@hidden" ->
                listItem(
                    settingsBadge("hide", settingsColor("hidden")),
                    getString(R.string.hidden_apps),
                    getString(R.string.hidden_apps_info),
                    trailing = navChevron(),
                    badge = true,
                ) {
                    hideAppsMenu()
                }
            "@tabs" -> tabsLink()
            "@folders" -> foldersLink()
            "@colors" -> colorsLink()
            else -> byKey[key]?.let(::row)
        }?.apply { if (tag == null) tag = key }
    val sections = SECTIONS[group] ?: return panel(list, null, choices.map(::row))
    for ((title, keys) in sections) keys
        .mapNotNull(::link)
        .takeIf { it.isNotEmpty() }
        ?.let { panel(list, getString(title), it) }
}

/** A colour setting's current colour as a small circle, or null for other settings. */
internal fun SettingsActivity.swatch(c: Choice): View? {
    if (!c.values.any { it.startsWith("#") }) return null
    return View(this).apply {
        background =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                // "system" on a housing-coloured part shows the housing it really draws in.
                setColor(
                    when (looks[c]) {
                        "system" ->
                            when {
                                !m3.housing -> m3.primary
                                c.key == "folderColor" -> m3.surfaceHigh
                                c.key in listOf("dockColor", "searchColor") -> m3.surface
                                else -> m3.primary
                            }
                        "minipad" -> m3.primary
                        "appliance" -> m3.signal
                        "wallpaper" -> m3.primary
                        "amoled" -> 0xFF000000.toInt()
                        else -> looks.color(c.key)
                    },
                )
                // A visible ring: a housing-coloured swatch on a housing card was otherwise invisible. Not the outline:
                // it vanished on dark cards and matched the Dividers swatch.
                setStroke((1.5f * dp).toInt(), m3.onSurfaceVariant)
            }
        layoutParams = LinearLayout.LayoutParams((24 * dp).toInt(), (24 * dp).toInt())
    }
}

/** [c]'s value now: the page settings are home's layout's, the rest are in [Looks]. */
internal fun SettingsActivity.valueOf(c: Choice) =
    when (c) {
        PAGES_CHOICE -> home.pageLayout.pages.toString()
        DEFAULT_PAGE_CHOICE -> home.pageLayout.defaultPage.toString()
        else -> looks[c]
    }

internal fun SettingsActivity.valueName(c: Choice) =
    when {
        c.action -> actionName(looks[c], home.repo::appLabel)
        // Under the Appliance look, "system" on a housing-coloured part draws in the housing colour.
        m3.housing && looks[c] == "system" && c.key in listOf("dockColor", "searchColor", "folderColor") ->
            getString(R.string.housing_follows_theme)
        c.isSchedule -> scheduleName(valueOf(c)) ?: valueOf(c)
        else -> valueOf(c).let { v -> choiceValueName(c, v).ifEmpty { getString(R.string.none) } }
    }

/**
 * Saves a setting, asking for a permission it needs first; home is built again when it shows if [Choice.reload] needs
 * it.
 */
internal fun SettingsActivity.applyChoice(c: Choice, value: String) {
    val h = MainActivity.running?.get()?.takeUnless { it.isDestroyed }
    if (h == null) {
        finish()
        return
    }
    if (value == valueOf(c)) return
    // Pages and the default page are part of home's layout, stored with it; home is built again when it shows.
    when (c) {
        PAGES_CHOICE -> h.editLayout(redraw = false) { it.withPages(value.toInt()) }
        DEFAULT_PAGE_CHOICE -> h.editLayout(redraw = false) { it.withDefault(value.toInt()) }
        else -> looks[c] = value
    }
    if (c.reload == Reload.REBUILD) h.stale = true
    val perm =
        when {
            value == "on" && c.key in listOf("contactSearch", "nowContacts") ->
                android.Manifest.permission.READ_CONTACTS
            value == "on" && c.key in listOf("nowCalendar", "calendarSearch") ->
                android.Manifest.permission.READ_CALENDAR
            c.key == "nightMode" && value == "sun" -> android.Manifest.permission.ACCESS_COARSE_LOCATION
            else -> null
        }
    when {
        c.key == "hideClock" && value != "off" && !granted(android.Manifest.permission.WRITE_SECURE_SETTINGS) ->
            dialog()
                .setTitle(R.string.setup_needed)
                .setMessage(getString(R.string.hide_clock_help, packageName))
                .setPositiveButton(R.string.ok, null)
                .show()
        perm != null && !granted(perm) -> requestPermissionsSafely(arrayOf(perm), MainActivity.REQ_PERMISSION)
    }
}

// ---- Backup, permissions ----

/**
 * Says how many restored icons home is about to drop because their apps aren't installed; the backup file still has
 * them.
 */
fun VulcanActivity.toastMissing() {
    val n = missingApps(store.load(looks.sub).items, home.repo::uninstalled)
    if (n > 0) toast(resources.getQuantityString(R.plurals.restore_missing, n, n))
}

/**
 * A backup opened from another app ([EntryActivity], [name] as that app gave it, stored in unique temp file
 * [fileName]): Vulcan's own restores once confirmed, another launcher's goes to the import review, as when picked here.
 */
private fun SettingsActivity.openBackup(name: String, fileName: String) {
    val file = EntryActivity.opened(this, fileName) ?: return
    val app = applicationContext
    Thread {
        val exists = file.isFile
        val head =
            if (exists)
                runCatching { file.inputStream().use { ByteArray(64).let { b -> b.copyOf(maxOf(0, it.read(b))) } } }
                    .getOrNull()
            else null
        runOnUiThread {
            if (isFinishing || isDestroyed || !exists) {
                if (!isChangingConfigurations) EntryActivity.deleteAsync(app, fileName)
                return@runOnUiThread
            }
            val uri = android.net.Uri.fromFile(file)
            if (head?.let(::isJsonText) == true) {
                pendingBackup = name to fileName
                dialog()
                    .setTitle(R.string.restore_from_file)
                    .setMessage(name)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.restore) { _, _ ->
                        pendingBackup = null
                        restoreBackup(uri, ::restartHome)
                    }
                    .setOnDismissListener {
                        if (!isChangingConfigurations) {
                            pendingBackup = null
                            EntryActivity.deleteAsync(app, fileName)
                        }
                    }
                    .show()
            } else {
                home.readForReview(uri)?.let {
                    home.showImport(it)
                    finish()
                }
                EntryActivity.deleteAsync(app, fileName)
            }
        }
    }
        .start()
}

/** Restores a backup or applies an older style file, then [restart] rebuilds home. */
fun VulcanActivity.restoreBackup(uri: android.net.Uri, restart: () -> Unit) {
    runCatching {
        val stream = contentResolver.openInputStream(uri) ?: throw java.io.IOException("Could not open file")
        store.import(
            stream.use { it.readAtMost(MAX_BACKUP_BYTES, getString(R.string.backup_too_large)) }.decodeToString(),
            home.repo::mainActivity,
        )
    }
        .onSuccess { result ->
            if (result.rejected.isNotEmpty()) toast(R.string.skipped_settings, result.rejected.joinToString())
            // Widget IDs belong to the install that made them; drop the ones this install doesn't own.
            if (result.replacedLayout) {
                home.widgetFlow.dropForeignWidgets()
                toastMissing()
            }
            // Android opens a shortcut only for the launcher that pinned it: after a fresh install, none are.
            home.repinShortcuts()
            restart()
        }
        .onFailure { toast(R.string.restore_failed, it.message) }
}

/** One line of the review: a name and what it holds. [signal] marks the one that needs a step from the user later. */
class ReviewRow(val label: String, val value: String, val signal: Boolean = false)

/**
 * The review's text: an optional warning, what comes over, what stays behind (often nothing), and what Vulcan keeps.
 */
class ImportNote(val warning: String?, val comes: List<ReviewRow>, val stays: List<ReviewRow>, val kept: String)

fun VulcanActivity.importNote(backup: ImportedBackup): ImportNote {
    val layout = backup.layout
    val s = backup.settings
    val name = getString(backup.name)
    fun count(id: Int, n: Int, vararg args: Any) = resources.getQuantityString(id, n, *args)
    val (dock, home) = layout.items.filter { !it.isWidgetSlot }.partition { isDock(it.page) }
    val dockPages = dock.map { it.page }.distinct().size
    // A page holding only a widget is a page too.
    val pages = (layout.items.filter { !isDock(it.page) }.maxOfOrNull { it.page } ?: 0) + 1
    val held =
        listOfNotNull(
            home.count { !it.folder }.takeIf { it > 0 }?.let { count(R.plurals.review_apps, it, it) },
            home.count { it.folder }.takeIf { it > 0 }?.let { count(R.plurals.review_folders, it, it) },
            pages.takeIf { it > 1 && home.isNotEmpty() }?.let { count(R.plurals.review_pages, it, it) },
        )
    val cols = s["cols"]?.toIntOrNull()
    val rows = s["rows"]?.toIntOrNull()
    val drawer = backup.drawer
    val drawerParts =
        listOfNotNull(
            s["drawerCols"]?.toIntOrNull()?.let { n -> count(R.plurals.review_columns, n, n) },
            drawer.groups
                .count { it.type == GroupType.TAB }
                .takeIf { it > 0 }
                ?.let { n -> count(R.plurals.review_tabs, n, n) },
            drawer.groups
                .count { it.type == GroupType.FOLDER }
                .takeIf { it > 0 }
                ?.let { n -> count(R.plurals.review_folders, n, n) },
        )
    val gestures = s.keys.count { it in GESTURE_KEYS || it == "homeButton" }
    // The Settings sections whose values the import changes (T3-18); gestures have their own row.
    val changed =
        s.filter { (k, v) -> k !in PAGE_KEYS && k in LOOKS_BY_KEY && looks.str(k) != v }
            .keys
            .map { LOOKS_BY_KEY.getValue(it).group }
            .toSet()
    val changedSections = GROUP_TITLES.filterKeys { it in changed && it != GESTURES }.values.map(::getString).distinct()
    fun onOffName(v: String) = getString(if (v == "on") R.string.on else R.string.off)
    val dockOff = s["dock"] == "off"
    val comes =
        listOfNotNull(
            held
                .takeIf { it.isNotEmpty() }
                ?.let {
                    ReviewRow(
                        getString(R.string.review_row_home),
                        getString(R.string.review_where, it.joinToString(", ")) +
                            (s["defaultPage"]
                                ?.toIntOrNull()
                                ?.takeIf { it > 0 }
                                ?.let { getString(R.string.review_grid_start, it + 1) } ?: ""),
                    )
                },
            if (dockOff) ReviewRow(getString(R.string.review_row_dock), getString(R.string.off))
            else
                dock.size
                    .takeIf { it > 0 }
                    ?.let { n ->
                        ReviewRow(
                            getString(R.string.review_row_dock),
                            if (dockPages > 1) count(R.plurals.review_icons_pages, n, n, dockPages)
                            else count(R.plurals.review_icons, n, n),
                        )
                    },
            layout.widgets
                .takeIf { it > 0 }
                ?.let { n ->
                    ReviewRow(
                        getString(R.string.review_row_widgets),
                        getString(R.string.review_widgets_later, n),
                        signal = true,
                    )
                },
            if (cols == null || rows == null) null
            else
                ReviewRow(
                    getString(R.string.review_row_grid),
                    getString(R.string.review_grid, cols, rows) +
                        (if (layout.subgrid) getString(R.string.review_grid_half) else ""),
                ),
            drawerParts
                .takeIf { it.isNotEmpty() }
                ?.let { ReviewRow(getString(R.string.review_row_drawer), it.joinToString(", ")) },
            drawer.hidden.size
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(getString(R.string.hidden_apps), count(R.plurals.review_apps, n, n)) },
            drawer.labels.size
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(getString(R.string.review_row_renamed), count(R.plurals.review_apps, n, n)) },
            drawer.icons.size
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(getString(R.string.review_row_icons), count(R.plurals.review_apps, n, n)) },
            listOfNotNull(
                    s["labels"]?.let { getString(R.string.review_labels_home, onOffName(it)) },
                    s["dockLabels"]?.let {
                        getString(R.string.review_labels_dock, onOffName(if (it == "off") it else "on"))
                    },
                )
                .takeIf { it.isNotEmpty() }
                ?.let { ReviewRow(getString(R.string.set_labels), it.joinToString(", ")) },
            s["folderCols"]?.toIntOrNull()?.let { n ->
                ReviewRow(getString(R.string.group_folders), count(R.plurals.review_columns, n, n))
            },
            gestures
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(getString(R.string.sec_gestures), count(R.plurals.review_gestures, n, n)) },
            changedSections
                .takeIf { it.isNotEmpty() }
                ?.let { ReviewRow(getString(R.string.review_row_settings), it.joinToString(", ")) },
            s["iconPack"]?.let { pkg ->
                ReviewRow(
                    getString(R.string.set_iconPack),
                    iconPacks(this).firstOrNull { it.first == pkg }?.second ?: pkg,
                )
            },
            s["shape"]
                ?.let { v ->
                    SHAPES.indexOf(v).takeIf { it >= 0 }?.let { getString(SHAPE_NAMES[it]) }
                        ?: getString(R.string.shape_custom).takeIf { customCorners(v) != null }
                }
                ?.let { ReviewRow(getString(R.string.set_shape), it) },
            NIGHT_MODES.indexOf(s["nightMode"])
                .takeIf { it >= 0 }
                ?.let { ReviewRow(getString(R.string.set_nightMode), getString(NIGHT_MODE_NAMES[it])) },
        )
    val stays =
        listOfNotNull(
            layout.skipped
                .takeIf { it > 0 }
                ?.let { n ->
                    ReviewRow(count(R.plurals.review_items_count, n, n), getString(R.string.review_only_in, name))
                },
            layout.missing
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(count(R.plurals.review_apps, n, n), getString(R.string.review_not_installed)) },
            layout.missingWidgets
                .takeIf { it > 0 }
                ?.let { n ->
                    ReviewRow(count(R.plurals.review_widgets, n, n), getString(R.string.review_widget_unavailable))
                },
            layout.shortcuts
                .takeIf { it > 0 }
                ?.let { n ->
                    ReviewRow(count(R.plurals.review_shortcuts, n, n), getString(R.string.review_shortcut_kind))
                },
            backup.gesturesLeft
                .takeIf { it > 0 }
                ?.let { n ->
                    ReviewRow(count(R.plurals.review_gestures, n, n), getString(R.string.review_only_in, name))
                },
            layout.noRoom
                .takeIf { it > 0 }
                ?.let { n -> ReviewRow(count(R.plurals.review_items_count, n, n), getString(R.string.review_no_room)) },
            if (backup.wallpaper) ReviewRow(getString(R.string.wallpaper), getString(R.string.review_wallpaper))
            else null,
            if (backup.settingsLeft)
                ReviewRow(getString(R.string.review_row_settings_left), getString(R.string.review_only_in, name))
            else null,
        )
    return ImportNote(
        when {
            backup.damaged -> getString(R.string.review_damaged)
            backup.newer -> getString(R.string.review_newer, name)
            else -> null
        },
        comes,
        stays,
        getString(
            if (changed.isNotEmpty() || "iconPack" in s || "nightMode" in s) R.string.review_kept_rest
            else R.string.review_kept,
        ),
    )
}

/**
 * Stores an imported layout and its settings in place of the current ones, and adds its drawer to this one (tabs and
 * folders by name, hidden apps, app names); home is rebuilt after (restart).
 */
fun VulcanActivity.applyImport(backup: ImportedBackup) {
    val (layout, settings) = backup.layout to backup.settings
    // The home this replaces stays restorable from Settings; like Store.import, nothing is replaced if that can't be
    // saved.
    runCatching { store.rotateAutoBackup() }
        .onFailure {
            toast(R.string.import_failed, it.message)
            return
        }
    home.items.flatMap { it.widgetIds }.forEach(home.host::deleteAppWidgetId)
    // The page count goes with the items, below.
    settings.forEach { (k, v) -> if (k !in PAGE_KEYS) looks[k] = v }
    looks["subgrid"] = if (layout.subgrid) "on" else "off"
    val drawer = backup.drawer
    // A Nova drawer-only custom icon writes into Vulcan's app-wide `custom` map; pin imported home/dock items that had
    // no home custom icon to their app's own icon so they don't inherit the drawer icon.
    fun keepOwnIcon(item: Item): Item {
        val children = if (item.children.isNotEmpty()) item.children.map(::keepOwnIcon) else item.children
        val icon =
            if (item.isApp && item.icon.isEmpty() && item.appKey in drawer.icons) "app:${item.pkg}/${item.cls}"
            else item.icon
        return if (icon == item.icon && children === item.children) item
        else item.copy(icon = icon, children = children)
    }
    val importedItems = if (drawer.icons.isEmpty()) layout.items else layout.items.map(::keepOwnIcon)
    store.editLayout(if (layout.subgrid) 2 else 1) {
        importedLayout(
            importedItems,
            settings["pages"]?.toIntOrNull(),
            settings["defaultPage"]?.toIntOrNull() ?: it.defaultPage,
        )
    }
    store.data
        .edit()
        .apply {
            if (drawer.groups.isNotEmpty())
                putString(
                    "groups",
                    groupsToJson(mergedGroups(groupsFromJson(store.data.getString("groups", "[]")!!), drawer.groups)),
                )
            if (layout.widgets > 0) putBoolean(RESTORING_WIDGETS, true)
        }
        .commit()
    if (drawer.hidden.isNotEmpty()) store.putStrings("hidden", store.strings("hidden") + drawer.hidden)
    if (drawer.labels.isNotEmpty() || drawer.icons.isNotEmpty())
        store.putObj(
            "custom",
            store.obj("custom").apply {
                drawer.labels.forEach { (key, label) ->
                    put(key, (optJSONObject(key) ?: JSONObject().put("icon", "")).put("label", label))
                }
                drawer.icons.forEach { (key, icon) ->
                    put(key, (optJSONObject(key) ?: JSONObject().put("label", "")).put("icon", icon))
                }
            },
        )
    // The same pins as these, from what was just stored; it waits for onResume when Vulcan isn't the default home app
    // yet.
    home.repinShortcuts()
}

/**
 * Opens Huawei's own Huawei ID account center (payment, cloud, security) from MiniPad Settings. MiniPad only hands off
 * with an exported Huawei intent; it never reads or stores account data and needs no permission for this.
 */
private fun SettingsActivity.openHuaweiAccount() {
    val intent = Intent("com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY").setPackage("com.huawei.hwid")
    runCatching { startActivity(intent) }.onFailure { toast(R.string.huawei_account_unavailable) }
}

/** What Vulcan may reach outside itself, each with its state; a row opens the Android page that changes it. */
private fun SettingsActivity.permissionsPage(list: LinearLayout) {
    val badgeCn = ComponentName(this, BadgeService::class.java)
    val badgeGranted =
        if (android.os.Build.VERSION.SDK_INT >= 27)
            runCatching {
                    getSystemService(android.app.NotificationManager::class.java)
                        .isNotificationListenerAccessGranted(badgeCn)
                }
                .getOrDefault(false)
        else {
            val listeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
            badgeCn.flattenToString() in listeners || badgeCn.flattenToShortString() in listeners
        }
    val isHome = runCatching { home.launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
    data class Perm(
        val icon: String,
        val title: Int,
        val info: Int,
        val on: Boolean,
        val action: String,
        val data: Uri? = null,
        val onText: Int = R.string.perm_allowed,
        val offText: Int = R.string.perm_allow,
    )
    val perms =
        listOf(
            Perm(
                "notifications",
                R.string.perm_notifications,
                R.string.perm_notifications_info,
                badgeGranted,
                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
            ),
            Perm(
                "lock",
                R.string.perm_accessibility,
                R.string.perm_accessibility_info,
                ActionService.instance != null,
                Settings.ACTION_ACCESSIBILITY_SETTINGS,
            ),
            Perm(
                "chart",
                R.string.perm_usage_access,
                R.string.perm_usage_access_info,
                hasUsageAccess(),
                Settings.ACTION_USAGE_ACCESS_SETTINGS,
            ),
            Perm(
                "home",
                R.string.perm_default,
                R.string.perm_default_info,
                isHome,
                Settings.ACTION_HOME_SETTINGS,
                onText = R.string.perm_is_default,
                offText = R.string.perm_set_default,
            ),
            Perm(
                "moon",
                R.string.perm_overlay,
                R.string.perm_overlay_info,
                Settings.canDrawOverlays(this),
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            ),
            Perm(
                "brightness",
                R.string.perm_write_settings,
                R.string.perm_write_settings_info,
                Settings.System.canWrite(this),
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:$packageName"),
            ),
        )
    list.addView(
        text(getString(R.string.perm_intro), 14f, m3.onSurfaceVariant).apply {
            setPadding((32 * dp).toInt(), (8 * dp).toInt(), (32 * dp).toInt(), 0)
        },
    )
    panel(
        list,
        getString(R.string.perm_count, perms.count { it.on }, perms.size),
        perms.map { p ->
            val open: () -> Unit = {
                if (p.action == Settings.ACTION_ACCESSIBILITY_SETTINGS && !p.on) requestActionAccess()
                else {
                    val intent = Intent(p.action).apply { if (p.data != null) data = p.data }
                    runCatching { startActivity(intent) }.onFailure { toast(R.string.no_app_handles) }
                }
            }
            // Granted: a quiet check and a word. Not granted: the one button on the row.
            val state =
                if (p.on)
                    LinearLayout(this).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        addView(
                            ImageView(context).apply { setImageDrawable(symbol("check", m3.onSurfaceVariant, 18f)) },
                        )
                        addView(
                            text(getString(p.onText), 14f, m3.onSurfaceVariant).apply {
                                setPaddingRelative((4 * dp).toInt(), 0, 0, 0)
                            },
                        )
                    }
                else tonalButton(getString(p.offText), onClick = open)
            listItem(
                symbol(p.icon, m3.onPrimaryContainer),
                getString(p.title),
                getString(p.info),
                trailing = state,
                tonalIcon = true,
            ) {
                open()
            }
        },
    )
    list.addView(
        text(getString(R.string.perm_usage_access_note), 13f, m3.onSurfaceVariant).apply {
            setPadding((32 * dp).toInt(), (12 * dp).toInt(), (32 * dp).toInt(), 0)
        },
    )
    list.addView(
        text(getString(R.string.perm_comfort_note, packageName), 13f, m3.onSurfaceVariant).apply {
            setPadding((32 * dp).toInt(), (12 * dp).toInt(), (32 * dp).toInt(), 0)
        },
    )
    list.addView(
        text(getString(R.string.perm_screen_share_note), 13f, m3.onSurfaceVariant).apply {
            setPadding((32 * dp).toInt(), (12 * dp).toInt(), (32 * dp).toInt(), (16 * dp).toInt())
        },
    )
}
