# MiniPad roadmap — current state and next targets

Updated 2026-12-25. This file is the single place to check **what is true today** and **what comes next**.
Performance budgets and unverified items stay marked as pending until measured on the physical MatePad Mini;
see [`performance/minipad-results.md`](performance/minipad-results.md).

## Current condition (verified)

| Area | State |
|---|---|
| Upstream base | Vulcan Launcher snapshot `64b8fb6` (MIT), imported at commit `f4b9ddd` |
| Local commits | `fa8a454` device/stock baseline · `7fe415a` MiniPad Glass visual system + tablet settings · `3058245` docs · `b612c18` iPadOS-style horizontal swipes · `30aff13` MiniPad Glass drawer turns apps as horizontal pages · `43bdd42` home dock shown inside the app drawer · `39fe4ca` compact home search pill above dock + Huawei Home rollback shortcut · `8455deb` MiniPad Glass clock card + static glass menus/folders |
| Build gate | `./tools/format.sh` and `./tools/check.sh` pass (formatting, unit tests, debug + androidTest builds) |
| Device build | Latest installed APK is from `39fe4ca` (debug **3.5 MB**, versionName `0.37.1`) on the MatePad Mini; installed over the prior debug build and relaunched as HOME |
| Default HOME | MiniPad (`dev.vulcanlauncher/.MainActivity`) is the default HOME; Huawei Home remains installed and enabled, and the home **Huawei Home** shortcut tile opens the system Default home app picker for rollback |
| Device state at update | 1600x2560 physical size (no `wm size` override), portrait `user_rotation=0`, night mode on, battery ~41% charging |
| Visual defaults | MiniPad Glass: `accent=minipad`, `shape=squircle`, `iconSize=64`, `labelSize=13`, `drawerCols=5`, `drawerRows=6`, `dockCols=7`, `dockBg=glass`, `drawerStyle=glass`, `searchBar=dockAbove`, `orientation=auto`; original static **Lagoon** backdrop drawn by the launcher (system wallpaper untouched) |
| Home / dock | Tablet-first adaptive layout; compact centred bottom glass dock capsule with a separate small, centred search pill above it in portrait and landscape; fresh layouts and existing installs include the **Huawei Home** default-picker shortcut tile; fresh MiniPad Glass layouts open with a static translucent **2×2 clock card** at top left (existing MiniPad Glass installs get it once via the `minipadClock` one-time migration unless they already have a clock) with big time, full date, optional status line, and long-press Resize / Date only / Remove; fresh layouts and existing MiniPad Glass installs get the iPadOS-style **seven-icon dock** (Phone, Messages, Photos, Browser, Calendar, Camera, Files, Clock fallback) via `dockCols=7` and a one-time `minipadDock7` migration that moves an old home Gallery into a free dock slot |
| Glass surfaces | MiniPad Glass popup menus and folder popup windows use static translucent glass faces (cool white light / deep navy dark) with a hairline edge and soft shadow via `staticGlassTint`/`frost`, respecting folder opacity. The dock capsule, home search pill, drawer search bar, drawer tab panel (including wrapped rows), folder tiles, Now cards and Now clock card use the shared static `GlassCapsuleDrawable` / `folderGlass*` glass faces with top sheen and hairline rim (custom colours keep their own tint); no live blur, new dependency, or background work |
| Gestures | iPadOS-style defaults: `g_swipeUp=none`, `g_swipeLeft=drawer`, `g_swipeRight=now`; swipe left past the last page pulls the drawer in from the right edge live (short pull springs back); swipe right on the first page pulls the Now page; all remappable in Settings → Gestures |
| Drawer | Opens from the right edge on swipe left; **MiniPad Glass turns apps as horizontal pages** (sideways swipe, page dots, no vertical scroll; `DrawerStyle.GLASS.paged`); search pill tap opens drawer with focused search field and vertical results list. The single home dock moves into a drawer slot above the drawer search bar (home placeholder prevents reflow; home's duplicate search pill hides there; dock hides during keyboard/search) and restores on close/rotation — **verified on device in portrait and landscape**; dock drag/reorder and multi-page dock paging inside the drawer remain untested; fresh MiniPad Glass drawers and unarranged existing installs get **App Library-style smart folders** once via the `minipadLibrary` flag (same `smartCategories()` rules as Settings → Suggest folders, `keepInDrawer=false`) — emulator-verified that Photos & Images, Social & Communication and Tools folders appear as tiles; installs that already have folders or custom tabs are left untouched. MiniPad Glass drawer search bar and tab panel (wrapped rows included) use the shared static glass capsule, and the **Frequently used** row aligns with the paged app columns (`[0,204][320,399]` … in portrait; emulator-verified light/dark and landscape) |
| Now page | Offline date/clock, Media card, **Frequently used** card using existing local launch counts (no Usage Access permission), plus existing local calendar/contacts cards when the user opts in. In MiniPad Glass the clock/date header is a glass card and Frequently used icons carry scaled labels; full `AppWidgetHost` cards work through Add a card → Widget (emulator-verified with Analog + Digital clocks across rotation, resize, launcher restart and removal) |
| Settings | MiniPad Settings two-pane layout at >=600 dp (sidebar + grouped cards + search + rotation state retention), single-pane below 600 dp; tested narrow layout at `wm size 700x1600` then reset |
| Privacy / resources | Current build: no `INTERNET`, no new permissions, no AndroidX/Compose/WebView/third-party runtime libraries, no background service or polling, no live blur or animated wallpaper. **Owner decision 2026-12-25:** needed permissions are allowed in principle for future features, but each still needs justification, user-facing explanation, opt-in where applicable, and `docs/PERMISSIONS.md` update; the shipped build stays unchanged until then |
| Performance acceptance | **Not yet achieved/measured.** Only a preliminary post-install PSS snapshot exists (85,816 kB, not comparable to settled idle). Full three-trial protocol still outstanding |

### Verified vs pending on the tablet

- **Verified manually:** install/launch as default HOME, portrait + landscape, light + dark system theme,
  MiniPad Glass home with compact search pill above the separate dock capsule, horizontal swipe
  left/right and short-pull spring-back, swipe up no-op, drawer and Now page in both orientations,
  MiniPad Glass drawer horizontal paging and page indicator in portrait and landscape (vertical
  swipes do not scroll the drawer), search pill tap focusing "Search apps", search results, Now
  Frequently used card, Settings two-pane/narrow flow and rotation retention, dock reused inside the
  drawer above its search bar in portrait and landscape (home search hidden, dock hidden during
  search/keyboard, dock icon tap launches an app, restored on close/rotation), **Huawei Home**
  shortcut opening the system Default home app picker with Back returning to MiniPad unchanged,
  Huawei Home still present for rollback, no `INTERNET` in manifest.
- **Pending verification:** seven-icon dock layout and `minipadDock7` migration on the physical tablet (portrait and landscape, light and dark); dock drag/reorder and multi-page dock paging inside the drawer;
  two-widget hosting lifecycle/rotation/resize; split-screen/multi-window; hardware keyboard; stylus;
  system gesture navigation; release APK size; and the full performance, frame-timing, startup,
  memory, and battery comparison against Huawei Home.
- **Verified on emulator only (Android 14 / API 34 AVD at 1600×2560 @ 380 dpi):** MiniPad Glass
  2×2 clock card in portrait and landscape, light and dark, fresh-layout placement, long-press menu
  (Resize / Date only / Remove), style toggle back to big clock, and resizing down to one row; static
  glass popup menus and folder popup windows in portrait and landscape, light and dark (hairline
  edge, soft shadow, readable text, with the menu arrow matching the panel); the physical MatePad
  Mini verification is still pending.
- **Fixed on emulator (2026-12-25):** `drawercells` used to fail on the housing/glass/grid/pages
  styles because the embedded dock hid during a search before the query or IME was visible, so the
  content measurement recomputed the row height from the taller area. `Drawer.kt` now keeps the row
  height locked while the dock slot is hidden, and `DrawerCellsCheck` uses a 3×4 grid on the sparse
  emulator so its scroll assertion does not depend on inflated cells.
  `ANDROID_SERIAL=emulator-5554 ./tools/check.sh` now passes all checks (`gestures`, `pages`,
  `homestate`, `touch`, `drawercells`, `importer`) plus formatting, unit tests and both debug builds.
- **Verified on emulator only (2026-12-25, UI hierarchy):** the seven-icon dock upgrade (Phone,
  Messages, Gallery, Browser, Calendar, Camera, Files), applied through the `minipadDock7` migration
  on an existing MiniPad Glass install, lays out all seven evenly inside the centred pill in both
  portrait (1600×2560) and landscape (2560×1600), with no clipping; physical tablet verification is
  still pending.

## Referensi inspirasi iPadOS (arah, bukan aset)

Tujuh screenshot UI iPadOS yang dibagikan sebelumnya dipakai sebagai **inspirasi arah visual dan
interaksi**, bukan file yang disalin, di-commit, atau dibundel ke APK. Pemetaannya:

| Referensi inspirasi | Arah MiniPad |
|---|---|
| Home dengan clock/weather/widget stack | Kartu widget native/Now offline dengan penataan rapi; tanpa feed cuaca online |
| App Library berkategori | Polish drawer/tab/folder yang sudah ada agar lebih mudah dikelompokkan |
| Sidebar Settings + kartu terkelompok | Two-pane Settings sudah ada; penyempurnaan sidebar/kartu berikutnya |
| Control Center | **Di luar cakupan** — milik SystemUI HarmonyOS, jangan buat toggle palsu |
| Stage Manager / multitasking | **Di luar cakupan** — milik window manager OS, tanpa overlay/Accessibility |
| iPadOS 26 glass dock | Polish dock/surface glass statis; tanpa live blur/animasi wallpaper |
| Home sparse dengan widget | Penataan spacing/kartu widget native dalam batas dua widget |

## Next targets (in priority order)

The iPadOS reference screenshots were used as **direction only**; no Apple artwork, code, fonts, or
assets may be copied. All items below reuse the existing native Android/Vulcan architecture. Any
permission or network use requires a concrete documented feature need, user-facing explanation,
opt-in where applicable, and `docs/PERMISSIONS.md` update; services, live blur, or runtime
dependencies without documented need remain out of scope.

### P1 — Acceptance gates before more visual work

1. Verify native widget hosting with **two lightweight widgets** across rotation, resize, provider
   update, launcher restart, and Home re-entry; confirm no lifecycle leaks or orphaned widget views.
   **Progress (2026-12-26, emulator only):** added DeskClock **Analog clock (2×2)** and **Digital
   clock (3×2)** to the Now page through Add a card → Widget; both `AppWidgetHostView`s rendered and
   were reported in `dumpsys appwidget` for MiniPad. Rotated portrait→landscape→portrait (rotation
   recreates the launcher back on home; reopening Now shows both widgets), restarted the launcher and
   re-entered HOME then Now with both widgets intact, and long-press → Resize shrank the Analog card
   from `[85,1201][1515,1605]` to `[85,1201][1515,1372]` while the Digital card moved up cleanly.
   Removed both through the card menu; afterward no `AppWidgetHostView` or bound IDs remained. Full
   provider-update/reconfigure lifecycle, leak/PSS measurement, and the physical MatePad Mini run
   remain pending.
2. Run the controlled comparison against Huawei Home under the protocol in
   [`performance/minipad-results.md`](performance/minipad-results.md): reboot before runs, three trials
   per configuration, matched brightness/refresh/wallpaper/apps, and record raw output.
3. Hit or explicitly document deviations from the budgets: settled idle PSS <= 30 MB, two-widget PSS
   <= 45 MB, Settings incremental PSS <= 25 MB, release APK target <= 3 MB, no idle CPU/battery
   regression, no jank regression on drawer open/scroll, folder open, or rotation.
4. Build and document a release APK only after the checks above pass, with install/rollback steps
   still valid.

### P2 — iPadOS-inspired polish using existing components

1. **Home widgets / glass cards (from the clock-weather-stack and sparse-widget references):**
   use the existing native `AppWidgetHost` and existing Now cards for a clean clock/date/calendar
   card treatment and tidy tablet spacing. A weather card is possible only when the user already
   has a local/native widget provider, **or** later as an opt-in online card after a concrete data
   source, privacy note, `INTERNET` justification, and docs update are approved (owner allowed
   permissions in principle on 2026-12-25). Keep the two-widget performance test as the cap.
2. **App Library-style drawer (from the categorized grid reference):** refine the existing drawer
   tabs/folders/frequent row and spacing toward clearer grouped browsing and faster search, without a
   separate app, database, or new permission. Preserve the horizontal swipe-in, the MiniPad Glass
   horizontal app pages with page dots, and current grid/list options.
   **Progress (2026-12-25):** smart category folders are now created automatically once for MiniPad Glass
   when the drawer has no user folders or custom tabs, reusing the existing smart-folder engine
   (`model/Groups.kt` `smartCategories()`, moved out of `GroupEditor.kt`) and folder tiles / glass
   folder popup. New-app handling: after the first pass, `minipadLibraryKnown` (data, JSON array)
   remembers seen app keys and `smartGroupsForNewApps()` files only newly installed apps into
   existing smart folders — removed apps stay out, deleted/unmatched folders are never recreated.
   Installs that already had folders/tabs get `minipadLibrary=kept` and are untouched.
   Emulator-verified: simulated new Settings app re-filed into Tools; Clock removed from Tools stayed
   out; new Calendar with no existing Productivity folder stayed loose and created no folder.
   **Progress (2026-12-26):** the MiniPad Glass drawer tab strip (`DrawerTabs`) draws a static
   glass panel behind the tab chips, including wrapped rows (reusing `GlassCapsuleDrawable`, hidden
   for underline mode), so the selected tab pill sits inside the same milky-glass material as the
   dock and search bar. Emulator-verified in light and dark at 1600×2560 with three tabs
   (All apps / Work / Play) for selection/tapping and with 11 tabs wrapping onto two rows for the
   panel bounds, fill, sheen and rim; tab hit bounds are unchanged (bounds logic is unit-tested in
   `DrawerCellsTest.glassTabTrackSpansSingleAndWrappedRows`, covering empty, single-row and wrapped
   strips). The
   **Frequently used** row now drops its side inset in paged (MiniPad Glass) drawers so its icon slots
   line up exactly with the app pages below (verified at `[0,204][320,399]` … `[1280,204][1600,399]`
   matching the 320 px page columns); shortcut chips keep their side padding. Full
   `./tools/check.sh` (with `ANDROID_SERIAL=emulator-5554`; `pages` passed on rerun after its known
   hover-timing flake) passes. Remaining: further spacing polish.
3. **Settings sidebar polish (from the Settings sidebar reference):** keep the verified two-pane
   layout, refine sidebar grouping/search and grouped-card contrast in light/dark themes, and keep
   launcher preferences visibly separate from real system settings links.
   **Progress (2026-12-25):** `renderWideNav()` now draws each section as a raised rounded card
   (Launcher / Settings / System) with hairline row dividers, icon badges and a selected-row fill;
   real system links (Default home app) sit in their own System card with a trailing link glyph.
   Sidebar row padding, badge gap and trailing-glyph size were tightened so the longest system row
   (Default home app + link glyph) sits on one line in both themes. Emulator-verified at 1600×2560
   in light and dark that all rows fit the sidebar, selection updates the detail pane, and the
   existing wide search/scroll behavior is unchanged.
4. **Dock and folder glass polish (from the iPadOS 26 glass dock reference):** refine the static
   rounded/translucent dock, search pill, and folder surfaces with original drawing; no live blur
   and no continuous animation when home is hidden. Static glass for MiniPad Glass popup menus and
   folder popup windows is now in place and emulator-verified; continue polishing the dock capsule,
   search pill, and folder tiles/remaining surfaces when measurements allow.
   **Progress (2026-12-26):** the home/drawer dock capsule and MiniPad Glass search pill share
   `home/GlassDock.kt` `GlassCapsuleDrawable` — theme-aware milky glass gradient (light white / dark
   navy), a specular top sheen and a theme-aware hairline rim, with an outline so shadows follow the
   pill; custom `dockColor` keeps its original translucent tint. Folder tiles (`FolderIcon` via
   `folderFace`) use the same static glass fill (`folderGlassFill`, scaled by `folderAlpha`) with a
   sheen and glass rim when `m3.glass` follows the system folder colours; folder popup windows already
   use `frost()`; the drawers MiniPad Glass search bar now uses the same glass capsule as homes pill,
   and Now page cards (`Now.kt` `card()`) use the glass card face (custom `now` background keeps opaque
   cards, custom search bar colours untouched). The Now page clock/date header now sits in the same
   glass card face when MiniPad Glass follows the theme (custom `now` backgrounds keep the plain
   header). No live blur/animation added; Samsung `semBlur` path unchanged. Emulator-verified on the
   1600×2560 AVD: screenshot pixel sampling and crops in light and dark for the dock, search pill,
   drawer search bar, drawer smart-folder tiles and Now cards including the glass clock card
   (gradient fill, sheen and rim), plus UI-hierarchy checks that dock icons and folder tiles keep their
   bounds; physical tablet verification pending.
5. **Now / Frequently used / usage info presentation:** keep the current offline local launch
   counts by default; Usage Access (`PACKAGE_USAGE_STATS`) is now allowed in principle for a future
   opt-in richer usage/Screen Time-style card, after a concrete design, permission explanation, and
   `docs/PERMISSIONS.md` update. Improve card typography/spacing only if frame and memory
   measurements stay within budget.
   **Progress (2026-12-26):** the Now page clock/date header is now a MiniPad Glass card matching the
   other cards, and **Frequently used** apps show scaled labels under their icons so they stay
   recognizable; emulator-verified in light and dark at 1600×2560 with the clock text still exposed to
   accessibility and all five frequent app labels visible. Full `./tools/check.sh` (with
   `ANDROID_SERIAL=emulator-5554`) passes.

### Out of scope (do not implement)

- **Control Center replacement** (reference screenshot): belongs to HarmonyOS SystemUI. The launcher
  only exposes the existing status-bar/quick-settings expansion gesture; it must not fake system
  toggles or request privileged permissions.
- **Stage Manager / floating window manager** (reference screenshot): belongs to the OS/window
  manager. Do not add overlay services or Accessibility access to imitate it; any future guidance
  may only point to real HarmonyOS multi-window/split-screen features verified on-device.
- Lock screen, notification shade, recents, or system Settings replacement.
- Online weather/news/remote feeds by default; any such feature must be opt-in, documented with
  its data source/privacy note, and must not break the offline default. Analytics, ads, telemetry,
  and personal-data collection remain forbidden.
- Apple proprietary assets, SF Pro, Apple icons/wallpapers, or copied iOS screenshots as shipped
  assets; fake toggles that do not change real system state.
- Always-on overlays, foreground/background services, polling loops, live blur, live wallpaper, or
  animation when the launcher is not visible.

### On hold — future owner requests (recorded, not implemented)

- **Screen mirroring view and clipboard sharing (scrcpy/Lynsi-style)** — requested by the owner on
  2026-12-25 for later ("tapi nanti"). Not started: no code, dependency, permission, or network
  change was made for it. When planned, write a concrete design first and review it against
  `AGENTS.md`: prefer existing Android screen-capture/casting and clipboard APIs where HarmonyOS 4.3
  supports them; if a desktop/host companion or network connection is required, document the exact
  permission justification, privacy/consent behavior (visible user action, clipboard copy/paste
  confirmation, no silent background capture, no polling service), and update `docs/PERMISSIONS.md`
  before release. The default build stays offline until then.

## Milestone definition of done for the next release candidate

- `./tools/format.sh` and `./tools/check.sh` pass; no unjustified/undocumented permission or new
  dependency appears in the manifest/build files.
- Two-widget lifecycle and rotation are verified on the MatePad Mini.
- The three-trial performance/battery comparison is recorded with real raw numbers in
  `docs/performance/`, and any missed budget is documented rather than claimed as met.
- Portrait and landscape behavior for every UI change is verified; Huawei Home rollback remains
  one tap away.
- `docs/UPSTREAM.md`, `docs/INSTALL-HARMONYOS.md`, `docs/ASSET-LICENSES.md`, `docs/PERMISSIONS.md`,
  `docs/device/HARMONYOS-43-BASELINE.md`, and performance docs are updated to match the shipped
  build.
