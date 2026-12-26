# Upstream

MiniPad starts from the upstream **Vulcan Launcher** project.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/krishnanunnir/vulcan-launcher |
| Upstream license | MIT (see `LICENSE`) |
| Upstream branch | `main` |
| Upstream commit | `64b8fb64614d7e2abbcd526af12b121ef46b8090` |
| Upstream commit date | 2026-12-23T08:26:31Z |
| Snapshot date | 2026-12-25 |
| Remote `origin` | https://github.com/krishnanunnir/vulcan-launcher.git |

## How the snapshot was imported

Direct `git clone` from `github.com` was reset by the network (`Recv failure: Connection reset by peer`),
while `codeload.github.com` served the repository tarball. The source was therefore imported from
`https://codeload.github.com/krishnanunnir/vulcan-launcher/tar.gz/refs/heads/main` and committed as a
local Git snapshot. Upstream commit history is not present in this local repository; `origin` points at
upstream so history can be fetched when the network allows it.

The upstream `AGENTS.md` was preserved verbatim as `docs/UPSTREAM-AGENTS.md` before the project-specific
`AGENTS.md` was placed at the repository root.

## Local modifications (MiniPad)

- Replaced root `AGENTS.md` with MiniPad project instructions (upstream copy kept at `docs/UPSTREAM-AGENTS.md`).
- Added project docs: `docs/UPSTREAM.md`, `docs/ROADMAP.md`, `docs/ASSET-LICENSES.md`,
  `docs/INSTALL-HARMONYOS.md`, `docs/device/HARMONYOS-43-BASELINE.md`, and
  `docs/performance/{stock-baseline,minipad-results}.md`.
- Branding strings (`app_name` becomes MiniPad) and a new `minipad` accent choice.
- MiniPad Glass defaults in `model/Looks.kt` (synced in `docs/schema/vulcan-backup-2.json` and
  tests): `accent=minipad`, `shape=squircle`, `iconSize=64`, `labelSize=13`, `drawerCols=5`,
  `drawerRows=6`, `dockCols=4`, `iconShadow=on`, `dockBg=glass`, `dockShadow=on`,
  `drawerStyle=glass`, `searchBar=dockAbove`, `orientation=auto`.
- Original static launcher-drawn "Lagoon" backdrop (`ui/Wallpapers.kt`) shown behind MiniPad Glass
  home; it does not read or change the system wallpaper, and other themes restore the system
  wallpaper unchanged.
- Grouped light palette and glass tints (`ui/Palette.kt`, `home/Depth.kt`, `home/SearchBar.kt`,
  `home/Welcome.kt`, `settings/ColorEditor.kt`); squircle icon shadow rendering in `icons/IconView.kt`.
- iPadOS-inspired MiniPad Settings (`SettingsUi.kt`, `ui/Kit.kt`): two-pane sidebar/detail layout at
  >=600 dp width, single-pane narrow flow below that, rounded-square category badges, grouped cards,
  search, child-page back navigation, and state retention across rotation.
- Landscape tablet dock stays as a centred compact bottom dock for MiniPad Glass
  (`MainActivity.sideDock`, `home/HomeChrome.kt`) instead of upstream's right-edge side dock; the
  dock shows four slots by default and keeps its own glass capsule.
- MiniPad Glass draws the home search as a separate compact centred glass pill above the dock
  capsule (`home/SearchBar.kt` `compactSearchBar()`, `MainActivity.buildDock()`): same tap/search
  and long-press menu behavior, sized at up to 184 dp wide, with the dock background applied to a
  separate rail; a hosted search widget keeps the dock rail width. Default `searchBar` changed to
  `dockAbove` (schema synced).
- Gesture defaults now follow iPadOS-style horizontal navigation: `g_swipeUp=none`, `g_swipeLeft=drawer`,
  `g_swipeRight=now` in `model/Actions.kt`; users can still remap them in Settings -> Gestures.
- Swipe left past the last home page performs a live horizontal pull of the app drawer from the right
  edge (`Workspace.onLeftEdgePull`, `MainActivity.pullDrawerFromRight`, `DrawerMotion.pullHorizontal`),
  and the drawer slides horizontally instead of vertically for that gesture. Swipe right on the first
  page keeps the existing live Now-page pull.
- MiniPad Glass drawer (`drawerStyle=glass`) now shows its apps as horizontal pages with page dots
  (`DrawerStyle.paged`), using the existing paged-drawer path while keeping the glass tint, frequent
  row and bottom search pill; the style label is "Glass pages". Other drawer styles keep their
  vertical grid/list behavior.
- MiniPad Glass settings shortcut uses a neutral rounded-square gear tile labelled "Settings"
  (new original `gear` symbol in `icons/Symbols.kt`); the general settings symbol is unchanged.
- The home dock is reused inside the app drawer (commit `43bdd42`): when the drawer opens,
  `MainActivity.embedDockInDrawer` moves the one `dockBox` into a bottom `Drawer` slot above its
  search bar, leaves a same-height hidden placeholder in home's layout so pages do not reflow, hides
  home's search pill stacked in the dock box (the drawer has its own search bar), and hides the
  drawer dock while the keyboard is up or a search is active. Closing/teardown restores the dock and
  search pill to home. Side docks and a disabled dock are unchanged. Verified on the tablet in
  portrait and landscape (placement, hide during search/keyboard, dock icon tap, restore on close and
  rotation).
- Home includes a **Huawei Home** shortcut item (`action="homesettings"`, house icon) that opens the
  system Default home app picker via the existing `MainActivity.homeSettingsIntents()`
  (`android.settings.HOME_SETTINGS`). It is added to fresh default layouts (`home/DefaultLayout.kt`)
  and once to existing layouts via the `minipadHuaweiShortcut` looks flag, without a new permission or
  privileged command. Verified on the tablet that the picker lists Huawei Home, Kids Corner, and
  MiniPad and that Back leaves MiniPad as default HOME.
- MiniPad Glass home opens with a static translucent **2×2 clock/date card** at top left
  (`home/Glance.kt` `clockView`, `clockIsBig`, `CLOCK_CARD_TAG`, `home/DefaultLayout.kt`): original
  rounded glass-style fill and hairline drawn locally, no blur or live wallpaper; fresh layouts
  include it, existing MiniPad Glass installs get it once via the `minipadClock` looks flag, and
  removing it does not bring it back. Long-press Resize / Date only / Remove and the clock-style
  toggle keep working, and the status line shows without Appliance's " · " prefix. Verified on the
  Android 14 emulator in portrait/landscape and light/dark; physical MatePad Mini verification is
  still pending.
- MiniPad Glass uses an iPadOS-style **seven-icon dock** (`dockCols=7` default): `DefaultLayout.kt`
  `defaultDockCandidates()` orders Phone, Messages, Photos, Browser, Calendar, Camera, Files (Clock
  fallback), fresh layouts fill the dock from it, and existing MiniPad Glass installs get missing roles
  once via `dockFillPlan` / `freeDockSlots` and the `minipadDock7` looks flag (an old home Gallery moves
  into the dock; apps in folders are untouched; no INTERNET or new dependency). Verified on the Android 14
  emulator via UI hierarchy in portrait and landscape; physical MatePad Mini verification is still pending.
- MiniPad Glass drawers with no user folders or custom tabs get **App Library-style smart folders** once:
  `model/Groups.kt` now hosts the shared `VulcanActivity.smartCategories()` (moved from
  `settings/GroupEditor.kt`) and `canAutoCreateLibrary()`, and `MainActivity.loadItems` runs
  `smartGroups(..., keepInDrawer = false)` behind the `minipadLibrary` looks flag (`on`, or `kept` when
  the drawer already had folders/tabs). Folder tiles appear in the existing paged glass drawer and open in
  the existing glass folder popup; existing arranged drawers are left unchanged. Emulator-verified
  (Photos & Images, Social & Communication, Tools). After the first pass, data key `minipadLibraryKnown`
  (JSON array, added to `JSON_DATA_KEYS`) tracks seen app keys and `smartGroupsForNewApps()` files only
  newly installed apps into existing smart folders: removed apps stay out and deleted/unmatched folders
  are never created. Emulator-verified by simulated install/removal scenarios; unit test
  `miniPadLibraryFilesOnlyNewAppsIntoExistingFolders`.
- `Drawer.kt` / `DrawerCells.kt` lock the drawer row height while the embedded dock slot is hidden, fixing
  the `drawercells` on-device failure; `DrawerCellsCheck` uses a 3×4 grid on sparse emulators so its scroll
  assertion no longer depends on inflated cells.
- Two-pane Settings sidebar (`SettingsUi.kt` `renderWideNav()`) groups rows into raised rounded cards per
  section (Launcher, Settings, System) with hairline dividers, icon badges, a selected-row fill, and a
  trailing link glyph on real system settings links; the system link card keeps Default home app visibly
  separate from launcher preferences. Row padding, badge gap and trailing-glyph size are tightened so the
  longest system row fits on one line. Emulator-verified at 1600×2560 in portrait in light and dark;
  narrow layout check still pending.
- MiniPad Glass glass capsule polish: `home/GlassDock.kt` provides `GlassCapsuleDrawable` with
  theme-aware translucent gradient fill (`dockGlassFill`), top sheen, hairline rim (`dockGlassEdge`,
  `dockGlassSheen`) and a rounded outline. `MainActivity.applyDockBackground` uses it for
  `DockBg.GLASS` (custom `dockColor` keeps its original tint; Samsung `semBlur` path unchanged) and
  `SearchBar.kt` `searchPill()` uses the same capsule for the MiniPad Glass search pill. Folder tiles
  (`Folders.kt` `FolderIcon` via `folderFace`) use `folderGlassFill` (scaled by `folderAlpha`) with the
  same sheen and rim when `m3.glass` has system folder colours. Unit-tested in `GlassSurfaceTest`;
  emulator-verified via pixel sampling and screenshot crops in light and dark (dock, search pill,
  drawer smart-folder tiles).
- MiniPad Glass paged drawer **Frequently used** row now aligns its icon columns to the app pages
  below (no side inset in `buildFrequent` for paged drawers; shortcut chips keep their padding).
  Emulator-verified at 1600×2560.
- MiniPad Glass drawer tab strip draws a static glass panel behind the tab chips, including wrapped
  rows (`DrawerTabs` in `drawer/Drawer.kt`, reusing `GlassCapsuleDrawable`; hidden in underline
  mode) so the selected tab pill reads as glass like the dock and search bar. Emulator-verified in
  light and dark at 1600×2560 with a single row and with 11 tabs wrapping onto two rows.
- MiniPad Glass Now page clock/date header is now a glass card like the other Now cards, and the
  Frequently used card shows scaled app labels under its icons; custom `now` backgrounds keep the
  plain clock header. Emulator-verified in light and dark at 1600×2560.
- MiniPad Glass drawer search bar and Now cards now use the shared glass capsule/card face:
  `Drawer.kt` uses `GlassCapsuleDrawable` for the drawer search bar (custom `searchColor` untouched) and
  `Now.kt` `card()` uses it for Now page cards when `m3.glass` has no custom `now` background, so
  media/frequent/widget cards match the light/dark glass system while custom Now backgrounds keep
  opaque cards. Emulator-verified in light and dark at 1600×2560.
- MiniPad Glass popup menus and folder popup windows now draw static translucent glass faces
  (`home/Depth.kt` `staticGlassTint`/`frost`, `home/HomeMenus.kt` menu card and arrow fill) with a
  hairline edge and soft shadow instead of the appliance housing; folder opacity scales the static
  tint. No live blur, no new dependency or permission. Unit test added in `home/GlassSurfaceTest.kt`;
  verified on the Android 14 emulator in portrait and landscape, light and dark; physical MatePad
  Mini verification is still pending.
- Owner requested on 2026-12-25, for later, screen-mirroring view and clipboard sharing in the
  spirit of scrcpy/Lynsi. It is recorded as deferred in `docs/ROADMAP.md` and not implemented yet;
  no code, dependency, permission, or network change was added.
- No third-party dependencies, Gradle/SDK changes, network permissions, background services, or
  proprietary Apple assets were added.

## Current condition and next targets

As of commit `39fe4ca` (2026-12-25): `./tools/format.sh` and `./tools/check.sh` pass (formatting,
unit tests, debug and androidTest builds). The latest installed build on the MatePad Mini is the
debug APK from `39fe4ca`, with MiniPad as the default HOME and the MiniPad Glass compact search pill
above the dock, dock reused inside the drawer, Huawei Home rollback shortcut, Lagoon backdrop,
two-pane Settings, iPadOS-style horizontal drawer/Now gestures, and horizontal glass-drawer pages
described above. Huawei Home remains installed and enabled for rollback. No performance acceptance
claim has been made yet. The project owner allowed needed permissions in principle for future
features (2026-12-25), but the current build adds none.

Current verified facts, pending checks, and the prioritized next targets (widget verification,
performance/battery protocol, iPadOS-inspired polish within native constraints, and explicitly
out-of-scope Control Center/Stage Manager) are tracked in [`docs/ROADMAP.md`](ROADMAP.md).
