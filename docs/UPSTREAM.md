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
  `drawerRows=6`, `dockCols=7`, `iconShadow=on`, `dockBg=glass`, `dockShadow=on`,
  `drawerStyle=glass`, `searchBar=dockAbove`, `orientation=auto`.
- Original static launcher-drawn "Lagoon" backdrop (`ui/Wallpapers.kt`) shown behind MiniPad Glass
  home; it does not read or change the system wallpaper, and other themes restore the system
  wallpaper unchanged.
- Grouped light palette and glass tints (`ui/Palette.kt`, `home/Depth.kt`, `home/SearchBar.kt`,
  `home/Welcome.kt`, `settings/ColorEditor.kt`); squircle icon shadow rendering in `icons/IconView.kt`.
- Static **liquid-glass surface** drawing (`ui/Glass.kt`: `GlassDrawable` and pure `glassColors`,
  unit-tested in `ThemeTest`): an original code-drawn vertical translucent gradient, clipped top
  sheen, bottom inner shade, and gradient hairline rim with an outlined rounded shape for elevation
  shadow. No live blur, bitmap, or animation; it redraws with cached shaders on invalidation and
  adapts to light/dark and optional custom tint/opacity. Applied to MiniPad Glass only: compact
  home search pill (`home/SearchBar.kt`), glass dock capsule (`MainActivity.applyDockBackground`),
  drawer glass sheet and bottom search bar (`drawer/Drawer.kt`), folder windows and menus through
  `MainActivity.frost` when there is no Samsung view blur (with a matching menu arrow in
  `home/HomeMenus.kt`), and Now / Screen Time panels and grouped cards (`home/Now.kt`,
  `home/Analytics.kt`). Other looks keep their existing housing/surface drawing. Verified visually
  on the disposable Android 14 emulator (light/dark, portrait/landscape, home, drawer, folder,
  menu, Now and Screen Time views; `HomeStateCheck` passed) and on the MatePad Mini 2026-12-31 in
  dark mode (fresh home search pill and dock capsule, drawer sheet/search bar, long-press menu, Now
  and Screen Time panels/cards) plus Screen Time in light mode and landscape. Physical folder
  windows and frame-time/memory measurement remain pending.
- iPadOS-inspired MiniPad Settings (`SettingsUi.kt`, `ui/Kit.kt`): two-pane sidebar/detail layout at
  >=600 dp width, single-pane narrow flow below that, rounded-square category badges, grouped cards,
  search, child-page back navigation, and state retention across rotation.
- Landscape tablet dock stays as a centred compact bottom dock for MiniPad Glass
  (`MainActivity.sideDock`, `home/HomeChrome.kt`) instead of upstream's right-edge side dock; fresh
  layouts show seven dock slots by default and keep their own glass capsule. Existing installs that
  never stored a `dockCols` value keep four columns through the one-time `defaultsDock7` migration
  in `Looks.adoptDefaults` (an explicit stored width is untouched).
- MiniPad Glass draws the home search as a separate compact centred glass pill above the dock
  capsule (`home/SearchBar.kt` `compactSearchBar()`, `MainActivity.buildDock()`): same tap/search
  and long-press menu behavior, sized at up to 184 dp wide, with the dock background applied to a
  separate rail; a hosted search widget keeps the dock rail width. Default `searchBar` changed to
  `dockAbove` (schema synced).
- Gesture defaults now follow iPadOS-style navigation: `g_swipeUp=drawer`, `g_swipeDown=quickcontrols`,
  `g_swipeUp2=none`, `g_swipeDown2=none`, `g_swipeLeft=analytics`, `g_swipeRight=now` in
  `model/Actions.kt` (schema synced, 2026-12-31: left swipe opens Screen Time; swipe down now opens
  MiniPad Quick Controls, while `search` remains selectable and the home search pill/drawer search
  still reach search); swipe up opens the App Library-style drawer, swipe down on the home
  background opens the local Quick Controls panel, and two-finger vertical swipes no longer
  default to Huawei panels. Top-edge/status-bar swipes remain HarmonyOS system
  notification/Control Center gestures and are deliberately not intercepted
  (`HomeRoot.inGestureStrip`). Users can still remap every gesture in Settings -> Gestures.
- Swipe left past the last home page performs a live horizontal pull from the right edge
  (`Workspace.onLeftEdgePull`): by default it opens **Screen Time** (`analytics` action,
  `MainActivity.pullAnalytics`, `home/Analytics.kt`); remapping the gesture to `drawer` restores the
  app-drawer pull (`MainActivity.pullDrawerFromRight`, `DrawerMotion.pullHorizontal`). Swipe right
  on the first page keeps the existing live Now-page pull.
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
- Dock content is configurable from Settings → Dock → **Dock apps** (`settings/HomeSheets.kt`
  `dockAppsRow()` / `pickDockApps()`): tick apps up to the current `dockCols × dockPages`
  capacity (the existing `appSwitches()` picker gained an optional `max` cap) and reorder them on
  the existing `arrangeApps()` grid (`pageRows` override added for one dock row per page).
  `home/DockPlan.kt` `dockAppItems()` / `planDockApps()` list and replace the dock's app icons in
  order while preserving non-app dock items (widgets/actions), unresolved dock apps (for example an
  app in a locked Private Space) and existing icon/label overrides; unchosen installed apps are removed
  from the dock only, and apps beyond capacity are left out, never uninstalled/deleted. The caller
  passes **all** installed apps (`repo.apps.values`) as the resolver map; passing only the chosen
  subset caused unchosen old dock apps to be preserved as "unresolved" (fixed 2026-12-26).
- Fresh default layouts (`home/DefaultLayout.kt` `defaultLayout()`) choose dock apps from generic
  Android intent/category roles resolved on the device (Phone, Messages, Browser, Photos, Calendar,
  Camera, Files, then Clock, Music, Email, Maps, Calculator and Contacts fallbacks), deduplicated
  and capped at `looks.dockCols`; no package names are hard-coded. On the MatePad Mini, generic
  roles resolve Phone, Browser, Photos, Calendar, Camera, Files and Clock; Messages/Notes do not
  resolve generically and can be added through the Dock apps picker.
- Dock layout edits from Settings respect `lockLayout`: when locked, `ensureLayoutUnlocked()`
  shows Settings' own unlock sheet (home's lock sheet is tied to home's window) and unlocks via
  `LayoutLock.unlock(relock)` without turning the lock off if automatic relock is kept. Pure logic
  is unit-tested (`DockPlanTest`, `DefaultLayoutTest`, `LooksTest`, `StoreTest`).
- **Screen Time / App Analytics** (2026-12-31, `analytics/UsageStats.kt`, `analytics/UsageReader.kt`,
  `home/Analytics.kt`, `OverlayKind.ANALYTICS`, `model/Actions.kt` `analytics` action + `chart`
  symbol, schema synced, `docs/PERMISSIONS.md` updated): swipe left past the last home page opens
  an iPadOS/iOS-style Screen Time panel. **Today** (default) shows the day's total, a 24-hour
  stacked bar chart (right-side axis, 00/06/12/18 labels), a legend, and two apps per row with
  icon/name/today time sorted by today's usage. A **Today / 7 Days** segmented toggle keeps the
  weekly summary (week total, today, daily average, 7-day bar chart, two-column weekly rows).
  Categories derive from `ApplicationInfo.category` (`UsageReader.usageCategoryOf`); when the
  system leaves categories undefined (observed for HarmonyOS apps on the tablet), the hourly chart
  and legend truthfully fall back to the top four apps today plus Other. Pure aggregation
  (`weekStarts`, `aggregateUsage`, `aggregateHourlyUsage`, `UsageCategory`) is JVM-tested in
  `UsageStatsTest`; `UsageReader` checks `AppOpsManager` and reads `UsageEvents` only when the panel
  opens/resumes, with no storage or network. Optional `PACKAGE_USAGE_STATS` special app-op stays
  off until the user enables Usage access in Android settings (the panel explains and links only
  on tap; Settings → Permissions has a Usage access row and note). Verified on the disposable
  Android 14 / API 34 emulator (left-swipe open, denied explanation + Settings link, granted
  totals/rows, portrait/landscape, light/dark, swipe-right/Back close, return refresh,
  `HomeStateCheck` ANALYTICS cases) and physically on the MatePad Mini (Android 12 / API 31,
  2026-12-31): Today default hourly stacked chart/legend/two-column app rows, 7 Days toggle,
  dark+light, portrait+landscape, swipe-left open, swipe-right/Back close, no crash in logcat.
  Hourly chart grid lines now appear at 0/25/50/75/100% of the scale (labels stay at 0/half/max),
  so a 60m axis adds faint 15m and 45m dotted lines; visually verified on the emulator (90m
  scale) and the tablet (60m scale, dark portrait Today).
  Still pending: denied/revoked state and return-refresh physically, populated-category mapping,
  aggregation accuracy against system usage figures, and performance/memory.
- **MiniPad Quick Controls** (2026-12-31, `home/QuickControls.kt`, `QuickPanel`,
  `OverlayKind.QUICK`, `model/Actions.kt` `quickcontrols` action + original `controls`/`volume`/
  `wifi`/`bluetooth` symbols, schema synced): swipe down on the home background opens a static
  glass panel of real controls only — media from the existing Now/BadgeService notification-access
  session API (explanation + Settings button when access is off), `AudioManager.STREAM_MUSIC`
  volume slider, shared `HomeMenus.toggleTorch()`/`CameraManager.TorchCallback` flashlight state,
  and Wi-Fi/Bluetooth/Display tiles that launch Android's real `ACTION_WIFI_SETTINGS`,
  `ACTION_BLUETOOTH_SETTINGS`, and `ACTION_DISPLAY_SETTINGS` pages. No fake toggles, no new
  permission, no service; the top edge still opens HarmonyOS. Home fades/sinks via
  `HomeChrome.quickProgress`; `Depth` follows the panel palette; Back/X slides it up. Verified on
  the disposable Android 14 / API 34 emulator (light portrait, dark landscape, volume 5→11, three
  real Settings tiles, notification-access prompt, granted empty state, Back/close,
  `HomeStateCheck` QUICK cases) and on the MatePad Mini 2026-12-31 (dark portrait: swipe-down open;
  volume 4→14 then restored; real torch On then Off with tile updated; Wi-Fi/Bluetooth/Display
  opened `Settings$WifiSettingsActivity`/`Settings$BluetoothSettingsActivity`/
  `Settings$DisplaySettingsActivity`; notification-access row opened and returned; X/Back closed;
  no crash). Not verified: active media playback controls, tablet light/landscape Quick Controls.
- **MiniPad icon style switch (M2)** (2026-12-31, `icons/SymbolStyle.kt`, `icons/Symbols.kt`
  `SymbolStyle`, `VulcanActivity.symbolStyle()`, `settings/LookSheets.kt` `lookIconStyleRow`,
  `model/Looks.kt` `iconStyle`, schema synced): Settings → Look & feel → **MiniPad icon style**
  switches the launcher's own code-drawn symbols between two original styles, **Outline**
  (default, fine rounded 2-unit strokes) and **Bold** (2.8-unit strokes, slightly larger dots),
  with drawn previews in the row and radio sheet. The style applies to Settings/widget previews,
  home/action `GlyphIcon`s and action tiles, drawer/folder glyphs, Welcome and Quick Controls;
  third-party app icons and the existing `IconPack`/`ThemedIcons` settings are untouched. No new
  permission, library, or Apple/third-party asset; `SymbolStyleTest` added and `LooksTest` budget
  raised to 144. Emulator-verified (Android 14 / API 34: both previews, Bold persisted
  `iconStyle=bold`, Settings/sidebar/home gear/Quick Controls glyphs bolder, restored `outline`,
  `HomeStateCheck` passed) and physically on the MatePad Mini (Android 12 / API 31, 2026-12-31:
  sheet opened, Bold persisted `iconStyle=bold` with Settings summary updated, restore Outline
  persisted `outline`, no crash). Still pending visually on the tablet: Bold home/Quick Controls
  glyphs and light/landscape appearance.
- **User-facing brand + profile photo + Huawei Account hand-off + macOS-inspired Settings layout
  (2026-12-31)** (`SettingsUi.kt` `openHuaweiAccount()`, `accountHeader()`, `profileAvatar()`,
  `navChevron()`, `withChevron()`, `wideHero()`, `wideBackBar()`, `settingsProfileName()`,
  `huawei_account*` strings, new `settings_profile_default`/`cat_tabs`/`cat_drawer_folders`/
  `cat_colors`/`cat_icon_pack` strings, chevrons wired in `settings/ColorEditor.kt`,
  `settings/GroupEditor.kt`, `settings/SettingPatterns.kt`): the user-facing app label is
  **Nexora Launcher** (`app_name`, translatable=false) and the About text attributes MiniPad and
  Vulcan Launcher (MIT); repo/codename, docs and package (`dev.vulcanlauncher`) stay unchanged,
  along with style/feature names such as MiniPad Glass and MiniPad Quick Controls. Several
  user-facing app-name strings (default home, permissions, welcome, notifications, screen-share
  viewer page title/hint, analytics, Quick Controls note) now say Nexora Launcher, with the
  `ScreenShareServerTest` expectation updated. The Settings sidebar and narrow root start with a
  profile header (bundled owner-supplied photo avatar `res/drawable-nodpi/profile_avatar.webp`,
  an original circular crop/resize; the code-drawn gradient initial remains as fallback; Android
  profile name from `UserManager.getUserName()` on Android 14+ or the local "Owner" fallback on
  older versions, "Huawei Account" subtitle). Tapping the header opens Huawei's own Huawei ID account center via
  the exported `com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY` intent with
  `setPackage("com.huawei.hwid")` (resolved activity: Huawei's exported `HwIDCenterActivity`); the
  former standalone Huawei Account sidebar/root-list rows were removed. No new permission,
  library, network access, account storage, account data access, or Apple asset/font/trademark;
  the avatar is the owner-supplied photo bundled as a circular 192px WebP (with the code-drawn
  gradient initial kept as fallback). MiniPad only hands off to Huawei's system UI
  and shows "Huawei ID is not available on this device" if the activity is missing. The sidebar
  search became a pill, the selected row is vivid blue with white text, root/child pages show a
  centred hero card (large original `settingsBadge`, title, one-line description; depth-2 pages
  use a compact back-only bar), and navigable/value rows show a trailing chevron. Verified on the
  MatePad Mini (Android 12 / API 31, 2026-12-31: dark portrait, light portrait and light landscape
  screenshots; profile tap opened the signed-in Huawei ID page and Back returned to Settings, no
  crash, default HOME/prefs/layout unchanged, night/rotation restored) and on the disposable
  Android 14 / API 34 emulator (wide dark/light landscape with photo avatar, depth-2 child page
  with back bar + hero, profile tap fallback toast, narrow 480x800 dark single-pane, About dialog
  showing Nexora Launcher + MiniPad/Vulcan MIT attribution; `aapt2 dump badging` showed
  `application-label:'Nexora Launcher'` and package `dev.vulcanlauncher`; display override reset).
  The branded build was updated over the tablet, where the dark/light profile header showed the
  photo avatar and tapping it again opened Huawei ID / Back returned; prefs/layout/default HOME
  stayed unchanged. Remaining: non-English coverage for the new strings and hero-card
  performance/memory impact.
- Opt-in local Wi-Fi **Screen share** (Settings → Screen share, `settings/ScreenSharePage.kt`,
  `share/ScreenShareService.kt`, `share/ScreenShareServer.kt`, `EntryActivity` notification
  action, `SettingsUi` hooks, manifest service + four permissions): user-started after Android's
  MediaProjection consent, foreground service with visible notification/Stop, local ephemeral
  HTTP server on private IPv4 addresses with random per-session token and Host validation, a
  self-contained browser viewer page, throttled JPEG stream (downscaled to max 1280 px), up to 2 viewers, and manual 64 KiB
  clipboard exchange in memory only. Unit-tested on the JVM (`ScreenShareServerTest`) and
  device-verified on the MatePad Mini (Android 12 / API 31, 2026-12-26): consent dialog, foreground
  notification with STOP SHARING action, tokenized viewer HTTP 200 + continuous 800x1280 portrait /
  1280x800 landscape MJPEG frames, third viewer `503`, clipboard POST/Send round trip, Stop from
  Settings and from notification with service/notification removal and closed port, rotation
  restored, default HOME/prefs/7-app dock unchanged. Not yet verified there: Android 13+
  notification permission and Android 14+ foreground-service type runtime paths, system-initiated
  capture revocation, interactive desktop-browser GUI playback/buttons (endpoints exercised with
  curl), and active-session memory/CPU/battery.
- **Screen comfort + Ebook greyscale in Quick Controls** (2027-01-01, `home/ScreenComfort.kt`,
  Screen comfort card in `home/QuickControls.kt`, `SYSTEM_ALERT_WINDOW` manifest permission,
  Settings → Permissions row/note): launcher-process-local touch-through black dim (0-85%) and
  warm tint (0-50%) overlay windows using `LayoutParams.alpha` and the Android 12+ combined
  touch-opacity cap; no service, notification, polling, sensor, or background work. Adapted from
  the owner's LumenMini utility (`id.rendy.lumenmini`); no LumenMini code library, assets, or
  dependencies were added. **Minimum nits** preset = 85% dim, 0 warmth; **Ebook greyscale** preset
  = 85% dim, warmth >=15%, and Android's `Settings.Secure` monochrome display correction via the
  existing one-time ADB `WRITE_SECURE_SETTINGS` grant (setup dialog when absent; turning Ebook off
  clears levels and monochrome). Levels live in `screen_comfort` SharedPreferences and reattach on
  `MainActivity.onResume` through `ScreenComfort.sync`; zero levels or missing overlay access
  removes the windows. Unit-tested `safeWindowAlphas` (`ScreenComfortTest`), emulator-verified on
  Android 14 / API 34 and physically verified on the MatePad Mini (Android 12 / API 31, dark
  portrait, 2027-01-01): permission-off explanation + Display over other apps page (HarmonyOS
  `OverlaySettingsActivity`), Minimum nits (85% dim / 0% warmth), Ebook setup dialog without
  `WRITE_SECURE_SETTINGS`, Ebook on (85% dim / 15% warmth / true, daltonizer mode 0/enabled 1)
  and off cleanup (0/0/false, daltonizer enabled 0), sliders at 34%/7% with two
  `TYPE_APPLICATION_OVERLAY` windows (`NOT_FOCUSABLE NOT_TOUCHABLE`, alphas 0.289/0.0308),
  touch-through X close/swipe and overlays staying over Android Settings, zero-level window
  cleanup, Settings → Permissions row/note, `HomeStateCheck` on the emulator, no observed crash;
  emulator and tablet state restored afterwards (tablet `screen_comfort.xml` restored to its
  pre-test dim 9% / warmth 8%, `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS` revoked,
  daltonizer enabled 0/mode -1). Not yet verified on the tablet: process-death/reboot
  reattachment, the Ebook-stays-on-if-process-killed case, permission revocation while active,
  light/landscape appearance, non-English strings, and resource impact.
- No third-party dependencies, Gradle/SDK changes, or proprietary Apple assets were added. The
  working-tree local Screen share adds four documented permissions (`INTERNET`,
  `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`) and one
  `exported=false` media-projection foreground service; Screen Time adds the optional special
  app-op `PACKAGE_USAGE_STATS` (local usage history only while its panel is open); Screen comfort
  adds the optional special access `SYSTEM_ALERT_WINDOW` (off until allowed) and Ebook greyscale
  reuses the existing one-time ADB `WRITE_SECURE_SETTINGS` grant (also used by Hide clock); see
  `docs/PERMISSIONS.md`. No remote server, remote analytics/telemetry, or always-on service
  exists.

- **Expanded stateful Quick Controls + hold for Wi-Fi list** (2027-01-01, `home/QuickControls.kt`,
  `icons/Symbols.kt`, `res/values/strings.xml`): added two more tile rows (3 x 4 total) with original
  `plane`/`battery`/`timer`/`calculator`/`cast`/`vibrate`/`mute` symbols: Airplane mode, Sound,
  Battery, Focus, Screen Time, Timer and Screen share alongside Flashlight, Wi-Fi, Bluetooth and
  Display. Tile icons/subtitles follow real state via `Settings.Global.WIFI_ON`/`BLUETOOTH_ON`/
  `AIRPLANE_MODE_ON`, `AudioManager.ringerMode`, battery level/charging, and
  `NotificationManager.currentInterruptionFilter`, updated in place by a ContentObserver plus a
  runtime battery/ringer receiver while the panel is attached (and refreshed on home resume). Wi-Fi
  tap still opens Android's `Settings.Panel.ACTION_WIFI` (with `ACTION_WIFI_SETTINGS` fallback);
  holding Wi-Fi opens `Settings.ACTION_WIFI_SETTINGS`, the full Wi-Fi settings page with network
  list. Sound opens `Settings.Panel.ACTION_VOLUME`, holding opens `ACTION_SOUND_SETTINGS`; Focus
  opens `android.settings.ZEN_MODE_SETTINGS`, holding opens
  `ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`; Timer holds to `ACTION_SHOW_ALARMS`; Battery holds
  to `android.intent.action.POWER_USAGE_SUMMARY` with battery-saver/settings fallbacks. No new
  permission, library, or service. Verified on the Android 14 / API 34 emulator (landscape dark:
  3x4 tile layout with live On/Off/Ring/charging states; Wi-Fi tap opened
  `com.android.settings.panel.SettingsPanelActivity`; Wi-Fi long-press opened
  `Settings$WifiSettingsActivity` showing the network list; `svc wifi disable` refreshed the tile
  to Off after Back and `svc wifi enable` updated it live to On while visible; Wi-Fi restored on;
  Sound tap/hold opened sound panel/Sound settings; Timer hold opened DeskClock). Verified on the
  MatePad Mini (Android 12 / API 31, 2027-01-01, light portrait 1600x2560 @380 dpi): installed the
  new APK (`adb install -r`), all tiles rendered with live state (Wi-Fi On, Bluetooth Off, Battery
  79%, Sound Ring, Focus Off), holding Wi-Fi opened
  `com.android.settings/.Settings$WifiSettingsActivity` listing the connected and available
  networks, Back returned to the still-open Quick Controls panel with the same state, then Back
  closed to MiniPad home; prefs/connectivity/default HOME (Huawei Home) unchanged, no crash
  observed. Not verified: tablet light-mode tile hold actions other than Wi-Fi, live media
  playback controls, non-English strings, and resource impact.
- **Reworked top-right Quick Controls + brightness slider + media scrubber** (2027-01-01,
  `home/QuickControls.kt`, `SettingsUi.kt`, `icons/Symbols.kt`, `res/values/strings.xml`,
  `AndroidManifest.xml`): the Quick Controls panel is now a narrower, more transparent,
  right-anchored floating glass sheet (max 420 dp wide, 8 dp top/right margins, 32 dp radius,
  `glassFace` fillOpacity 0.60 with 0.36 cards, 12 dp padding, 38 dp circular tiles, four-tile rows
  in two columns on narrow widths) with a live clock/date header (battery, Settings, Close), a media
  card with session artwork/title/artist, Previous/Play-Pause/Next and a scrubber when duration is
  known (`PlaybackState.position`, `seekTo`, `formatQuickTime`), a **Volume & screen** card with
  four vertical sliders (Volume, Brightness, Reduce white point, Paper warmth), Minimum nits/Ebook
  greyscale presets, and three groups of live-state tiles (Connectivity: Flashlight, Wi-Fi,
  Bluetooth, Airplane mode; System: Sound, Display, Battery, Focus; Quick actions: Screen Time,
  Timer, Calculator, Screen share). Vertical slider drags request disallow-intercept so the
  ScrollView does not steal them. The new Brightness slider reads/writes Android's
  `Settings.System.SCREEN_BRIGHTNESS` (0-255, shown as percent; writes clamped 1-255 and set
  `SCREEN_BRIGHTNESS_MODE_MANUAL`) under the new optional special access
  `WRITE_SETTINGS` (off until allowed; when off the slider is disabled with a notice and an **Allow
  brightness control** button opening `Settings.ACTION_MANAGE_WRITE_SETTINGS`, and Settings →
  Permissions gained a **Modify system settings** row). New original `brightness` symbol and
  English strings; pure helpers `brightnessPercent`/`brightnessWriteValue` covered by
  `QuickControlsLogicTest`; no new library, service, or network access. Verified on the Android 14
  / API 34 emulator and the physical MatePad Mini (Android 12 / API 31) on 2027-01-01: emulator
  denied state (disabled 76% slider, notice, button) and enabled state (taps 193→255→93, drags
  193→210→22 without panel scrolling, restored 193/mode 0), Settings → Permissions row with
  explanation; tablet light portrait showed the compact top-right translucent panel, 4-column
  tiles, active iNews media metadata/scrubber (0:44→3:53 of 8:49, pause control), denied brightness
  notice/button opening `com.android.settings/.Settings$AppWriteSettingsActivity`, then after
  allowing a drag changed `screen_brightness` 11→127 (4%→50%, mode 0) with state restored
  afterwards (brightness 11/mode 0, `WRITE_SETTINGS` default, `SYSTEM_ALERT_WINDOW` default, volume
  8, night no, rotation 0, no crash, Huawei Home still default HOME). Not yet verified: media
  transport/seek taps, tablet dark/landscape reworked appearance, automatic-brightness initial
  state, tablet hold shortcuts beyond Wi-Fi, non-English strings, resource impact.
- **Compact flat Quick Controls polish** (2027-01-01, `home/QuickControls.kt`,
  `res/values/strings.xml`): the right-anchored glass sheet is now max **360 dp** wide (was
  420 dp) with 10 dp padding and a 6 dp flat-glass card side inset, bringing the four icon columns
  to ~83 dp centers (~45 dp icon-edge gap, ~20% tighter); modules on MiniPad Glass draw no card
  backgrounds, the sheet has no elevation (Android's shadow layer had rendered as an inner
  rectangular box on the translucent face), and the sheet wraps its content (`-2` with a
  `BoundedScrollView` capped to available height) so hiding sliders shrinks the panel. The
  **Volume & screen** sliders are collapsed behind their icon items (Volume, Brightness, Reduce
  white point, Paper warmth) and open one horizontal slider row at a time on tap (tap again to
  collapse; rows show live percentages and permission/overlay notices when needed). Tapping
  outside the sheet closes it; an upward swipe closes it unless starting on scrollable content
  (then it scrolls). Tapping Brightness while Volume was open closes Volume. Wi-Fi subtitles are
  shortened to "On · hold"/"Off · hold" and Timer to "Clock timers" so narrow tile columns show
  no ellipsis; the bottom explanatory note was removed so the sheet ends cleanly after the icon
  grid. Verified on
  the disposable Android 14 / API 34 emulator (dark landscape; clean single sheet, no rectangle,
  compact height, Volume reveal, outside-tap/swipe-up close, scroll without closing, 360 dp
  geometry and untruncated labels on the final 3,147,550-byte build; the later 2027-01-01 19:10
  build removed the bottom explanatory note and its string, and the sheet ended cleanly after
  the Quick actions row on both emulator dark landscape and tablet light portrait) and on the
  MatePad Mini (Android 12 / API 31, light portrait; 18:23 build single clean sheet, no
  rectangle/empty bottom, Volume reveal/collapse, outside-tap/swipe-up close; 18:28 build showed
  the 360 dp sheet and exposed truncated Wi-Fi/Timer subtitles; 18:31 final string fix installed;
  19:10 build verified end-of-sheet clean bottom and untruncated "On · hold"/"Clock timers").
  No new permission, library, or service; final clean debug build 3,145,790 bytes (MD5
  `0be5a10c46b7d76990662782b09d83be`, 19:10 WIB). Not yet verified: tablet brightness/comfort
  slider drags in revealed rows, media transport/seek taps, tablet dark/landscape compact
  appearance, automatic-brightness initial state, non-English strings, resource impact.
- **Static glass clock card / M3 first step** (2027-01-01, `home/Glance.kt` `glassClockView`,
  `GlassClockLayout`, `glassBig`, `clockCardCompact`, `CLOCK_CARD_COMPACT_DP`; `ClockCardTest`):
  on MiniPad Glass the clock home item now draws an original static liquid-glass card (tall and
  compact layouts, 28 dp radius, 0.68 fill, 6 dp inset, no blur/animation/new permission/library/
  service) showing large time, date and the existing status/charging line; cards under 112 dp
  tall switch to one horizontal row; alarm/calendar taps, long-press menu (Resize/Date only/
  Remove), `glanceStyle=date` mode and move/resize are retained; non-glass looks keep
  `plainClockView()`. **Emulator (Android 14 / API 34):** dark/light 2x2, date-only, compact 2x1
  dark landscape/portrait, menu toggle, resize + committed 2x1, alarm/calendar taps, no crash;
  prefs/layout restored. **MatePad Mini (Android 12 / API 31, dark portrait):** a temporary clock
  item rendered the glass card (`19:47`, `Friday, January 1 · Charging · 74%`), long-press menu
  and resize frame; no crash; the scripted compact-resize drag left it 2x2; tablet date-only and
  landscape were not verified. Prefs/layout restored from backups; Huawei Home still default.
  Clean debug APK **3,149,722 bytes** (MD5 `3402dca1417e3ad1ed2e1f90d2cafd38`, 2027-01-01 19:45
  WIB).
- **Direct local Zepp Health page (activity, sleep, heart + latest body) + Health home widget + Personal Super App policy** (2027-01-02,
  `health/ZeppHealth.kt`, `health/ZeppClient.kt`, `health/HealthWidgetModel.kt`, `home/HealthWidget.kt`,
  `settings/HealthPage.kt`, `SettingsUi.kt`, `model/Store.kt` `isHealth`, `home/HomeMenus.kt`,
  `home/WidgetFlow.kt`, `home/DragController.kt`, schema `action: health`,
  `icons/Symbols.kt` `heart` glyph, `strings.xml` English `health_*` strings, manifest package
  `<queries>` for `com.huami.watch.hmwatchmanager` and `com.huawei.health`):
  Settings → Health reads recent activity, main sleep, heart and latest body measurements directly from the
  installed Zepp app by sending explicit read-only ordered broadcasts (`com.huami.health.mcp.EXPORT_DATA`,
  extra `mcpRequest`) sequentially to Zepp's exported
  `com.huami.health.matrix.context.broadcast.McpBroadcastReceiver` and parsing the JSON-RPC
  `result.content[0].text` payload (7-day inclusive range, 20 s timeout, loading/error/partial-error
  states, in-memory session state only, Refresh, Export markdown via Android share sheet, Open Zepp/Open Huawei Health launch rows, privacy
  and Huawei Health limitation notes). `getProfile` supplies the latest `lastBodyMeasurement`
  (weight, height, BMI, body fat, lean/muscle/bone mass, moisture, protein, visceral fat, date)
  and profile age/gender for the **Body & composition** card; `getBodyMeasurements` returned empty
  records/trend on the tested tablet, so only the latest measurement is shown and no history/trend
  is claimed. The **Health home widget** is a launcher-local block (`Item(action = "health")`,
  excluded from dock, default 1×2 resizable to 1×1) showing real Steps, Sleep, Heart, Weight and
  Active energy metrics with Refresh, tap-to-Health, loading/partial/error states; it reads Zepp
  only on first appearance, on resume when in-memory data is older than 5 minutes, or on Refresh,
  and stores nothing. It uses **no Health Connect, no account, no new permission,
  no service, no storage, no network and no Huawei Health read/write**: Huawei Health's
  provider/bridge restricts callers to allowlisted signed apps and its Health Connect integration
  exposes no read permission for this data, so that limitation is stated honestly and not
  bypassed. Pure request/parser/formatting/widget logic is covered by `health/ZeppHealthTest`.
  Verified on the disposable Android 14 / API 34 emulator: missing-Zepp error state, source rows,
  and—after installing a temporary stub receiver implementing the recorded protocol—app-originated
  Refresh produced the three ordered broadcasts and rendered all activity/sleep/heart panels
  (averages, daily rows, zones, stages, vitals); stub uninstalled afterwards, no crash. The Zepp
  MCP protocol was also probed on the physical MatePad Mini via ADB shell (`getActivity`,
  `getMainSleep`, `getHeart` returned JSON; malformed/unsupported arguments returned errors/empty).
  Later on 2027-01-02 the physical tablet was attached and the 3,193,194-byte Health debug APK was
  installed with `adb install -r`: app-originated reads from Settings → Health rendered real Zepp
  v10.11.4-play activity, sleep and heart panels, Refresh re-fetched, Open Zepp/Open Huawei Health
  launched the respective apps and Back returned to the Health page, force-stopping Zepp produced
  the graceful "Zepp returned no data (result 0)" error with Refresh (no crash), and relaunching
  Zepp restored reads with Zepp backgrounded. The later body/widget debug build added the real
  **Body & composition** card (Weight 49.05 kg, BMI 19.2, body fat 11%, lean 43.89, muscle 41.82,
  bone 2.07, moisture 61%, protein 24%, visceral fat 2, height 160 cm, age 33, Male, Sat Jan 2) and
  a temporary Health widget beside the installed Readest Bookshelf widget at (4,1,1,2) showing
  Steps 1833, Sleep 5h 26m, Heart 48 BPM, Weight 49.05 kg and Active energy 29 kcal in light/dark
  portrait, tap opening Settings → Health; tablet layout was restored afterwards. Huawei Home
  stayed default and Huawei Health was only launched. Not yet verified: full 20 s timeout path on
  a device (force-stopped Zepp returned an immediate empty result), widget landscape/1×1
  resize/long-press/error states on the tablet, final clean APK device install, non-English
  strings, and resource impact. Also on 2027-01-01/02 the project-owner
  **Personal Super App policy** (`AGENTS.md` §1–4, 8–9; `PRODUCT.md`; privacy docs) explicitly
  allows AndroidX/third-party SDKs, networking, extra permissions, local databases, background
  work and direct integrations with installed apps for concrete personal features on the owner's
  tablet, subject to truthful documentation, privacy by default, reversibility and the unchanged
  safety rules (no root/bootloader/framework patching, never disable Huawei/SystemUI packages, no
  fake controls or bypassing another app's signature/allowlist checks).
- **HUAWEI Health Kit write/update/delete/read/sync** (2027-01-02, `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `health/HealthWriter.kt`, `health/HuaweiHealthKitWriter.kt`, `health/HealthWriteQueue.kt`, `health/ZeppToHealthMapper.kt`, `settings/HealthPage.kt`, `SettingsUi.kt`, `docs/HEALTH-KIT-SETUP.md`, `health/HealthWriterTest.kt`): added `https://developer.huawei.com/repo/`, `com.huawei.agconnect:agcp:1.9.6.301` (applied when `app/agconnect-services.json` is present), and `com.huawei.hms:health:6.11.0.303` under the Personal Super App policy. Provides `HealthWriter` abstraction, `DataController` insert/update/delete/read/summations/`syncAll()`/`clearAll()`, timestamp (`> 2014-01-01`) and ownership checks, idempotency reads before `insert()`, awake/unlocked screen guard + `FLAG_KEEP_SCREEN_ON`, and a SharedPreferences retry queue for transient errors. `isAgConnectConfigured()` checks `client/app_id` so missing `app/agconnect-services.json` shows **Setup needed** instead of triggering HMS Core Error 102. The bundled official library adds `ACCESS_NETWORK_STATE` to the merged manifest and ~1.36 MB to the clean debug APK (final clean debug APK 4,557,736 bytes) and can use HMS Core authorization/network only after configuration/authorization; the updated privacy policy discloses the library, the opt-in sync and its local retry queue. On-device Huawei ID auth and live `insert() -> syncAll()` remain pending until `app/agconnect-services.json` is placed.
- **Original Nexora mark** (2027-01-01, `res/drawable/ic_launcher_background.xml`,
  `ic_launcher_foreground.xml`, `home/Welcome.kt` `NexoraMarkView`, `home/SearchBar.kt`
  `NexoraMark`, `tools/export-logo.py`, regenerated `docs/icon.svg`, `docs/icon.png`,
  `docs/apple-touch-icon.png`, `docs/favicon.ico`, `fastlane/metadata/android/en-US/images/icon.png`):
  replaced the upstream sunset launcher icon with an original rounded white N plus aqua spark on a
  deep-navy → azure → aqua gradient; Welcome now draws the N in with an aurora spark and the search
  pill uses the same geometry in light/dark adaptive tones. No Apple/third-party assets or fonts.
  Regenerated docs/store exports from the vectors; docs attribution updated (`docs/ASSET-LICENSES.md`,
  `PRODUCT.md`, `DESIGN.md`, `docs/BUILDING.md`). The regenerated `docs/icon.png` export was inspected visually; on-device visual
  verification of the mark (launcher icon in Huawei Home's app list, search pill, Welcome draw-in
  on a fresh install) remains pending.

## Current condition and next targets

As of the working tree on 2027-01-02: `./tools/format.sh` and `./tools/check.sh` pass (formatting,
unit tests including `ScreenShareServerTest`, `UsageStatsTest`, `ClockCardTest`,
`ScreenComfortTest`, `QuickControlsLogicTest` and `health/ZeppHealthTest`, debug and androidTest
builds) for the dock defaults/picker/lock changes, iPadOS-style gesture defaults, local Screen
share, Screen Time, the reworked Quick Controls with brightness slider, the compact flat Quick
Controls polish, Screen comfort/Ebook, the static glass clock card, and the direct Zepp Health
page above. The clean working-tree debug APK for 2027-01-02 is **4,557,736 bytes**
(versionName `0.37.1`, MD5 `c86665bc49cd7a5d7607343b764310a9`, clean `:app:clean :app:assembleDebug`; includes the
Health page/body card, Health home widget, final updated privacy policy and bundled HMS Health Kit
library; earlier builds were 3,193,194 bytes for the Health-only page with MD5
`fe6cbe052a4afd7d9e9a415c51590e82`, 3,192,806 bytes before the privacy
text update, 3,149,722 bytes on 2027-01-01 19:45 WIB — MD5
`3402dca1417e3ad1ed2e1f90d2cafd38`, 3,145,790 for the bottom-note removal, 3,147,550 for the
compact polish, 3,144,766 bytes for the first rework, 3,147,638 for flat/collapsible, 3,147,718
for the 360 dp geometry; an incremental packaging pass without `:app:clean` inflated the same code
with zip gaps; earlier rounds were 3,755,434 bytes for expanded stateful Quick Controls,
3,736,793 bytes for Screen comfort, and 3,718,893 bytes for the 2026-12-31 build). It adds
`SYSTEM_ALERT_WINDOW` and `WRITE_SETTINGS` alongside `PACKAGE_USAGE_STATS` and the four Screen
share permissions, plus `ACCESS_NETWORK_STATE` from the bundled official HMS Core Health Kit SDK;
`WRITE_SECURE_SETTINGS` (Hide clock, now also Ebook greyscale) was already
declared; the direct Health page/widget add no permission. The 2027-01-02 Health build was verified on the
disposable Android 14 / API 34 emulator (missing-Zepp error UI, source rows and stub-receiver full
activity/sleep/heart rendering from app-originated ordered broadcasts) and, after the physical
MatePad Mini was attached later that day, installed there with `adb install -r`: Settings → Health
loaded real Zepp v10.11.4-play data, Refresh worked, Open Zepp/Open Huawei Health launched their
apps and Back returned, force-stopped Zepp showed the graceful "Zepp returned no data (result 0)"
error with Refresh, and relaunching Zepp restored reads; no crash, Huawei Health untouched/only
launched, Huawei Home still default. The later body/widget build rendered the Body & composition
card and a temporary Health home widget beside the installed Readest Bookshelf widget (real
Steps/Sleep/Heart/Weight/Active energy in light and dark portrait; tap opened Settings → Health)
and the layout was restored afterwards; the final clean 4,557,736-byte APK was built after that
and awaits device install. The clean 3,149,722-byte build (static glass clock card) was installed with
`adb install -r` on the MatePad Mini and the emulator on 2027-01-01; the emulator verified the
clock card layouts/menu/taps and the tablet verified the dark-portrait card, menu and resize frame
(tablet compact resize/date-only/landscape still pending); tablet prefs/layout were restored and
Huawei Home remains default. The earlier 3,145,790-byte build was verified on both
for the Quick Controls clean lower edge after Quick actions, untruncated "On · hold"/"Clock
timers" and no crash; the compact Quick Controls polish was verified on the emulator and on the
tablet through the polish builds (see the polish bullet above and the roadmap;
automatic-brightness, media transport/seek taps, tablet dark/landscape compact appearance,
tablet revealed-row slider drags, non-English strings and resource use still pending). The
2026-12-31 build was clean-installed on the MatePad Mini on 2026-12-31 after the old
differently-signed install failed `adb install -r` with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (the
owner approved a clean reinstall without backup; later `adb install -r` updates of the new build
succeeded). The 2027-01-01 Screen comfort build was installed with `adb install -r` and verified
on the MatePad Mini on 2027-01-01 (dark portrait) as well as on the disposable Android 14 /
API 34 emulator. Screen Time and the
static liquid-glass faces (`ui/Glass.kt`) were verified on a disposable Android 14 / API 34
emulator (light/dark, portrait/landscape, home, drawer, folder, menu, Now and Screen Time views,
plus `HomeStateCheck`) and are now physically verified on the MatePad Mini for the core flows:
fresh-install Welcome + 7-icon default dock, dark static glass on home/drawer/menu/Now/Screen
Time, and the iOS-style Screen Time panel in dark/light and portrait/landscape (Usage access
enabled there during testing). Still pending physically: folder-window glass, Screen Time
denied/revoked + return-refresh, aggregation accuracy, populated categories, and performance/
memory. After the clean reinstall **Huawei Home** is the system default HOME; MiniPad is installed
and was launched explicitly, and its **Huawei Home** shortcut opens the system Default home app
picker. Fresh install uses code defaults (7 dock columns, `g_swipeDown=quickcontrols`,
`g_swipeLeft=analytics`) with no stored `g_swipe*` or `dockCols` keys; `layout.xml` holds 1 page
and 7 dock apps (Contacts, GBox, Aloha, Photos, Calendar, Camera, Files). MiniPad Quick Controls
was additionally emulator-verified and physically verified on the MatePad Mini on 2026-12-31
(dark portrait; remaining active-media/light+landscape checks pending), and the M2 Outline/Bold
icon-style switch plus Screen Time's quarter dotted grid lines were emulator-verified and
physically checked on the tablet on 2026-12-31 (Bold restored to the default Outline). The
Huawei Account hand-off through the new Settings profile header was additionally verified on the
tablet in dark/light portrait and light landscape (opens Huawei's real signed-in Huawei ID account
center, Back returns to Settings), with the missing-Huawei-ID fallback, depth-2 back bar and
narrow layout verified on the emulator. Local Screen share was verified on that Android 12 / API 31
tablet on 2026-12-26: consent dialog, foreground notification with STOP SHARING, tokenized viewer
HTTP 200 and continuous MJPEG stream (800x1280 portrait, 1280x800 during temporary landscape
rotation, restored), third viewer `503`, clipboard POST and Settings Send round-trip, Stop from
Settings and from the notification with service/notification removal and closed port, and no
MiniPad crash in logcat. Its active-session memory/CPU/battery remain unmeasured; Android 13+
notification permission, Android 14+ FGS type behavior, system capture revocation, and
interactive desktop-browser GUI playback/buttons were not exercised. No performance acceptance
claim has been made yet. The project owner allowed needed permissions in principle (2026-12-25);
the Screen share feature uses documented opt-in permissions with a visible session notification,
Screen Time uses the optional local `PACKAGE_USAGE_STATS` app-op, and Screen comfort/Ebook use
the optional `SYSTEM_ALERT_WINDOW` special access and the existing one-time ADB
`WRITE_SECURE_SETTINGS` grant. Screen comfort/Ebook were verified on the Android 14 emulator and
the physical MatePad Mini on 2027-01-01; process-death/reboot reattachment, permission revocation
while active, the Ebook-stays-on-if-process-killed case, tablet light/landscape appearance,
non-English strings, and resource impact remain pending.

Current verified facts, pending checks, and the prioritized next targets (widget verification,
performance/battery protocol, iPadOS-inspired polish within native constraints, and explicitly
out-of-scope Control Center/Stage Manager) are tracked in [`docs/ROADMAP.md`](ROADMAP.md).
