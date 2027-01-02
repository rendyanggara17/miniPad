# MiniPad roadmap — current state and next targets

Updated 2027-01-02. This file is the single place to check **what is true today** and **what comes next**.
Performance budgets and unverified items stay marked as pending until measured on the physical MatePad Mini;
see [`performance/minipad-results.md`](performance/minipad-results.md).

## Current condition (verified)

| Area | State |
|---|---|
| Upstream base | Vulcan Launcher snapshot `64b8fb6` (MIT), imported at commit `f4b9ddd` |
| Local commits | `fa8a454` device/stock baseline · `7fe415a` MiniPad Glass visual system + tablet settings · `3058245` docs · `b612c18` iPadOS-style horizontal swipes · `30aff13` MiniPad Glass drawer turns apps as horizontal pages · `43bdd42` home dock shown inside the app drawer · `39fe4ca` compact home search pill above dock + Huawei Home rollback shortcut |
| Build gate | `./tools/format.sh` and `./tools/check.sh` pass (formatting, unit tests including `share/ScreenShareServerTest`, `analytics/UsageStatsTest`, `home/ClockCardTest`, `home/ScreenComfortTest`, `home/QuickControlsLogicTest` and `health/ZeppHealthTest`, debug + androidTest builds). The clean debug APK (`./gradlew :app:clean :app:assembleDebug`) is **4,557,736 bytes** (versionName `0.37.1`, 2027-01-02, MD5 `c86665bc49cd7a5d7607343b764310a9`; an incremental `assembleDebug` without `:app:clean` can inject ~1.3 MB of zip gaps and is not code growth) and includes the Settings → Health direct local Zepp read with latest body composition, the launcher-local Health home widget (1×2 default, real Steps/Sleep/Heart/Weight/Active energy, Refresh, tap-to-Health), updated privacy policy (widget/body and opt-in HMS Health Kit sync), static MiniPad Glass clock/date/status card, the compact reworked top-right translucent Quick Controls (360 dp flat single-sheet glass with no module boxes or elevation shadow, content-wrapping height, tap-icon collapsible horizontal sliders incl. system brightness, media scrubber, three groups of live-state circular tiles, bottom explanatory note removed, outside-tap/swipe-up close) and Screen comfort/Ebook greyscale, the original Nexora launcher/search mark, the Outline/Bold icon style switch, Screen Time quarter grid lines, the Huawei Account settings hand-off, the macOS-inspired Settings layout, the Nexora Launcher user-facing label, and the bundled owner-photo profile avatar. The official HMS Core Health Kit library (`com.huawei.hms:health:6.11.0.303`) for the opt-in sync adds ~1.36 MB and `ACCESS_NETWORK_STATE` to the merged manifest (versus the earlier clean 3,193,194-byte Health-only APK). It declares the documented screen-share / Health Kit permissions (`INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE`), the optional special app-op `PACKAGE_USAGE_STATS`, the optional `SYSTEM_ALERT_WINDOW` (Screen comfort/Ebook) and `WRITE_SETTINGS` (Quick Controls brightness slider) special accesses, and the one-time ADB `WRITE_SECURE_SETTINGS` grant (Hide clock/Ebook greyscale); verified with `aapt2 dump permissions` (Health page/widget add no permission) |
| Device build | The 2026-12-31 working-tree debug APK (versionName `0.37.1`, 3,718,893 bytes) was clean-installed on the MatePad Mini on 2026-12-31 and subsequent builds updated over it with `adb install -r`, most recently the Nexora Launcher label + photo-avatar build (the old install was signed with a different debug certificate, so `adb install -r` failed `INSTALL_FAILED_UPDATE_INCOMPATIBLE`; the owner approved a clean reinstall without backup, and later updates succeeded). On Android 12 / API 31 verified: Screen share core flow (2026-12-26), fresh-install Welcome flow + default 7-app layout, static glass surfaces (home/drawer/menu/Now/Screen Time), the iOS-style Screen Time panel (Today/7 Days, dark/light, portrait/landscape), MiniPad Quick Controls dark portrait (swipe-down open, volume, real flashlight on/off, Wi-Fi/Bluetooth/Display System Settings tiles, notification-access link + back refresh, close/Back, no crash), and the 2027-01-01 Screen comfort/Ebook build (3,736,793 bytes, `adb install -r` succeeded 2027-01-01 01:31:35) dark portrait Quick Controls: permission-off notice + **Allow display access** opening HarmonyOS `Settings$OverlaySettingsActivity`, Minimum nits 85%/0%, Ebook setup dialog without `WRITE_SECURE_SETTINGS`, Ebook on 85%/15% + daltonizer mode 0/enabled 1, Ebook off cleanup, sliders 34%/7% with two touch-through overlay windows, X close/swipe pass-through and overlays persisting over Android Settings, zero-level overlay cleanup, Settings → Permissions **Display over other apps** row + note, no observed crash, and pre-test state restored (`screen_comfort.xml` 9%/8%, `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS` revoked, daltonizer -1/0). Active-session resource use and Android 13+/14+ runtime paths remain unmeasured/untested. On 2027-01-01 the expanded stateful Quick Controls + Nexora-mark build (3,755,434 bytes, versionName `0.37.1`) was installed with `adb install -r`; in light portrait Quick Controls showed live tiles (Wi-Fi On, Bluetooth Off, Battery 79%, Sound Ring, Focus Off) and holding Wi-Fi opened `Settings$WifiSettingsActivity` with the real network list, Back returned to the panel with the same state and Back closed; no crash and default HOME (Huawei Home)/prefs unchanged  On 2027-01-01 the clean working-tree APK (3,144,766 bytes, versionName `0.37.1`) was installed on both devices with `adb install -r` (tablet update time 17:42:38, emulator 17:42:28); on the tablet light portrait it showed the reworked top-right translucent compact Quick Controls, the four-slider **Volume & screen** card, the disabled brightness slider plus "Modify system settings is not allowed, so brightness cannot change yet." notice and **Allow brightness control** button; that button opened HarmonyOS `com.android.settings/.Settings$AppWriteSettingsActivity`; allowing `WRITE_SETTINGS` and returning rebuilt the panel with the slider enabled and dragging changed `screen_brightness` 11→127 (4%→50%, mode 0); state restored afterwards. On 2027-01-01 18:23–18:31 the flat/collapsible compact polish builds (3,147,638 → 3,147,718 → final 3,147,550 bytes) were installed with `adb install -r` (HarmonyOS unknown-sources warning continued with CONTINUE). Tablet light portrait verified the clean single glass sheet (no card boxes/inner rectangle), content-wrap height, Volume reveal/collapse, outside-tap and swipe-up close on 18:23; 18:28 showed the narrower 360 dp sheet and exposed truncated Wi-Fi/Timer subtitles; the final 18:31 string fix installed successfully but its final tablet screenshot check was not completed because another app was in the foreground. No MiniPad crash observed; Huawei Home still default HOME. On 2027-01-01 19:10 the bottom explanatory note was removed (`qs note` string deleted); the clean debug APK is 3,145,790 bytes (MD5 `0be5a10c46b7d76990662782b09d83be`) and was installed on both with `adb install -r`. Emulator dark landscape and tablet light portrait screenshots after scrolling showed the sheet ending cleanly after Quick actions with no note, untruncated "On · hold"/"Clock timers", and no crash; Huawei Home remained default HOME. On 2027-01-01 19:45 the static glass clock card build (3,149,722 bytes, MD5 `3402dca1417e3ad1ed2e1f90d2cafd38`) was installed on both with `adb install -r`; emulator verified 2x2 dark/light, date-only, compact 2x1 dark landscape/portrait, long-press menu (Resize/Date only/Remove), committed resize, alarm/calendar taps and no crash; tablet dark portrait with a temporary clock item showed the glass card (19:47, Friday, January 1 · Charging · 74%), long-press menu and resize frame, no crash; tablet compact resize drag, date-only and landscape were not verified there. Tablet prefs/layout were restored from backups (`layout.xml` MD5 `6543ba67de9eaf269de0bb0e73e4db9d`, `looks.xml` MD5 `2493f397de8c8597239c88e249f90c1e`), Huawei Home remained default HOME, and MiniPad returned to the background. |
| Default HOME | After the 2026-12-31 clean reinstall, **Huawei Home** (`com.huawei.android.launcher/.unihome.UniHomeLauncher`) is the current system default HOME (`cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME` reports it with `isDefault=true`). MiniPad is installed and was launched explicitly (`am start -W -n dev.vulcanlauncher/.MainActivity`) for testing; Huawei Home remains installed and enabled, and MiniPad's **Huawei Home** shortcut opens the system Default home app picker to choose either launcher |
| Device state at update | Fresh install (2026-12-31): 1600x2560 physical size (no `wm size` override), 380 dpi, portrait `user_rotation=0`, `accelerometer_rotation=0`, night mode `yes`. Fresh `looks.xml` stores `minipadHuaweiShortcut=on`, `defaultsDock7=on` and default-layout flags with no stored `g_swipe*` or `dockCols` keys (code defaults apply: `g_swipeDown=quickcontrols`, `g_swipeLeft=analytics`, `dockCols=7`); `layout.xml` has 1 page, home row Email / Settings / Huawei Home shortcut, and 7 dock apps (Contacts, GBox, Aloha, Photos, Calendar, Camera, Files). Usage Access (`GET_USAGE_STATS`) is `allow` (enabled during Screen Time testing), `POST_NOTIFICATIONS` is not granted. `SYSTEM_ALERT_WINDOW` is default/off, `WRITE_SECURE_SETTINGS` is currently granted via ADB (`adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS`, applied at the owner's request on 2027-01-01 so Ebook greyscale can be used automatically), `accessibility_display_daltonizer` is -1 and `..._enabled` 0, and `screen_comfort.xml` holds the pre-test dim 9% / warmth 8% levels (no Ebook key), restored after the 2027-01-01 Screen comfort test. Old prefs/layout were removed by the owner-approved clean reinstall |
| Visual defaults | MiniPad Glass: `accent=minipad`, `shape=squircle`, `iconSize=64`, `labelSize=13`, `drawerCols=5`, `drawerRows=6`, `dockCols=7` (fresh installs; existing installs without a stored width keep `4` via the `defaultsDock7` migration), `dockBg=glass`, `drawerStyle=glass`, `searchBar=dockAbove`, `orientation=auto`, `iconStyle=outline`; original static **Lagoon** backdrop drawn by the launcher (system wallpaper untouched); original static **liquid-glass** face (`ui/Glass.kt`: translucent gradient, top sheen, bottom shade, hairline rim; no blur/animation) on glass search pills, dock capsule, drawer sheet, folders, menus, Now and Screen Time cards |
| Liquid-glass polish | Implemented 2026-12-31 in `ui/Glass.kt` and applied only where MiniPad Glass is active (compact home search pill, dock capsule, glass drawer sheet/search bar, folder/menu `frost` glass when no Samsung blur, Now and Screen Time panels/cards, and the 2027-01-01 glass clock card); other looks keep their existing surfaces. Pure colour logic unit-tested in `ThemeTest`; emulator-verified on Android 14 / API 34 (light/dark, portrait/landscape, home, drawer, folder, menu, Now, Screen Time, `HomeStateCheck` all passed). Physically verified on the MatePad Mini (Android 12 / API 31, 2026-12-31) in dark mode for the fresh home search pill and dock capsule, glass drawer sheet/search bar, long-press menu, Now panel and Screen Time panel/cards, plus Screen Time in light mode and landscape. Folder windows on the physical tablet and frame timing/memory impact remain unverified |
| Glass clock card (M3 first step) | Implemented 2027-01-01 in `home/Glance.kt` (`glassClockView`, `GlassClockLayout`, `glassBig`, `clockCardCompact`, `CLOCK_CARD_COMPACT_DP = 112f`, `ClockCardTest`): on MiniPad Glass the clock home item is a static liquid-glass card (28 dp radius, 0.68 fill, 6 dp inset, no blur/animation/new permission/library) with large time, date and status/charging line; tall cards stack, cards under 112 dp use one compact horizontal row; existing alarm/calendar taps, long-press move/resize/remove menu and `glanceStyle=date` mode preserved; non-glass looks keep `plainClockView()`. **Emulator-verified (Android 14 / API 34):** 2x2 dark/light, date-only light, compact 2x1 dark landscape and portrait, long-press menu and Big clock/date toggle, resize + committed 2x1, alarm/calendar taps, no crash. **Physically verified (MatePad Mini, Android 12 / API 31, dark portrait):** temporary clock item rendered the glass card, long-press menu and resize frame; no crash; temporary layout restored and Huawei Home still default HOME. **Pending:** tablet compact resize (first scripted drag left 2x2), tablet date-only, light/landscape appearance and resource impact |
| Home / dock | Tablet-first adaptive layout; compact centred bottom glass dock capsule with a separate small, centred search pill above it in portrait and landscape; fresh layouts and existing installs include the **Huawei Home** default-picker shortcut tile; fresh layouts resolve dock apps from generic Android roles (Phone, Messages, Browser, Photos, Calendar, Camera, Files, then Clock/Music/Email/Maps/Calculator/Contacts fallbacks; no hard-coded packages). Settings → Dock → **Dock apps** picks/reorders up to `dockCols × dockPages` apps (existing picker `appSwitches` cap + `arrangeApps` grid), preserving widgets/non-app dock items and icon overrides; dock column/page changes and dock app edits respect `lockLayout` through Settings' own unlock sheet. On the fixed build, saving a dock edit on device replaced the old dock content with the newly chosen set (6 apps in `layout.xml`), confirming the unchosen-app removal fix. After the 2026-12-31 clean reinstall, the fresh Welcome flow produced 1 page and a 7-app dock (Contacts, GBox, Aloha, Photos, Calendar, Camera, Files; home tiles Email, Settings, Huawei Home shortcut), verifying the fresh-install 7-icon default layout on device; dock drag/reorder and multi-page dock paging remain unverified |
| Gestures | iPadOS-style defaults: `g_swipeUp=drawer`, `g_swipeDown=quickcontrols`, `g_swipeUp2=none`, `g_swipeDown2=none`, `g_swipeLeft=analytics`, `g_swipeRight=now`; swipe up live-pulls the App Library-style drawer, swipe down on the home background opens **MiniPad Quick Controls** (search remains available via the home search pill, drawer search, and remapping `g_swipeDown=search`), swipe left past the last page pulls **Screen Time** in from the right edge live (short pull springs back; remap to `drawer` restores the drawer pull), and swipe right on the first page pulls the Now page; all remappable in Settings → Gestures. Top-edge swipe down stays HarmonyOS notification/Control Center (system gesture area left untouched, not intercepted) |
| MiniPad Quick Controls | Implemented 2026-12-31, reworked and compact-polished 2027-01-01 (`home/QuickControls.kt` `QuickPanel`, `OverlayKind.QUICK`, `quickcontrols` action + `controls` symbol, schema synced, default `g_swipeDown=quickcontrols`): launcher-local **right-anchored floating translucent glass** panel (static `glassFace`, max width 360 dp, 8 dp top/right margins, 32 dp corners, fillOpacity 0.60, 10 dp padding, 38 dp circular tiles; four-tile rows become two columns on narrow widths). On MiniPad Glass the sheet is the only background: module cards draw no backgrounds, the sheet has no elevation (Android's shadow layer showed as an inner rectangular box on the translucent face), and it wraps content (`-2` + capped `BoundedScrollView`) so collapsing sliders shrinks the panel. Header: live clock/date, battery, Settings, Close. Media card: artwork, title/artist, previous/play-pause/next, scrubber when `METADATA_KEY_DURATION > 0` (`PlaybackState.position`/`seekTo`/`formatQuickTime`, notification-access session API with explanation + Settings when off). **Volume & screen**: four tappable icon items (Volume, Brightness, Reduce white point, Paper warmth) with live percentages; tapping one reveals a horizontal slider below (accordion, one open at a time, tap active icon to collapse); Brightness reads/writes `Settings.System.SCREEN_BRIGHTNESS` (0-255 as percent, manual mode, clamped 1-255) under optional `WRITE_SETTINGS` (disabled with notice + **Allow brightness control** opening `ACTION_MANAGE_WRITE_SETTINGS`; Settings → Permissions **Modify system settings** row); comfort rows use `ScreenComfort` (0-85% dim / 0-50% warmth, overlay-denied notices + **Allow display access**); **Minimum nits** and **Ebook greyscale** presets. Slider drags disallow ScrollView intercept. Tap outside closes, upward swipe closes (scrolls instead when content is scrollable). Wi-Fi subtitles "On · hold"/"Off · hold" and Timer "Clock timers" fit the tighter columns. Three groups of live-state tiles: Connectivity (Flashlight, Wi-Fi, Bluetooth, Airplane mode), System (Sound, Display, Battery, Focus), Quick actions (Screen Time, Timer, Calculator, Screen share); icons/subtitles follow live state (`Settings.Global` observer, `AudioManager.ringerMode`, battery receiver, `NotificationManager.currentInterruptionFilter`, torch callback). Wi-Fi tap opens `ACTION_WIFI` setting panel, hold opens full Wi-Fi settings; Sound/Display/Battery/Focus/Timer/Calculator open real panels/settings/apps with honest fallbacks; no fake switches, no service/permission/library additions beyond documented `WRITE_SETTINGS`; top edge stays HarmonyOS. Pure helpers `formatQuickTime`, `brightnessPercent`, `brightnessWriteValue`, `calculatorCandidate` covered by `QuickControlsLogicTest`. **Emulator-verified (Android 14 / API 34, 2027-01-01, landscape dark):** clean single glass sheet, no module boxes or inner rectangle, wrap height; collapsed rows, Volume reveal, scroll without dismissal, outside-tap/swipe-up close (brightness denied/allow flow and slider drags verified earlier on the reworked panel); final 360 dp build shows ~83 dp icon spacing (icon-edge gap ~45 dp, ~20% tighter than 420 dp) and untruncated "On · hold"; brightness 193/mode 0, `WRITE_SETTINGS` default, volume 12/15 restored; `HomeStateCheck` passed on the 17:42 build; no crash. **Physically verified (MatePad Mini, Android 12 / API 31, 2027-01-01, light portrait 1600x2560 @380 dpi):** 18:23 build clean single sheet fitted to content (no card boxes, no inner rectangle, no empty bottom), collapsed rows, Volume reveal `[640,797][1407,840]` + collapse, Brightness reveal, outside-tap/swipe-up close, earlier flows retained (iNews media card, Calculator `com.huawei.calculator/.Calculator`, Wi-Fi hold `Settings$WifiSettingsActivity`, live tiles); 18:28 build showed the 360 dp sheet with 328 dp content and ~83 dp icon spacing; final 18:31 build (subtitle fix) installed successfully, final tablet screenshot not taken because another app was foreground; no crash, Huawei Home default HOME. **Pending:** media transport/seek taps, tablet dark/landscape compact appearance, tablet brightness/comfort slider drags in revealed rows, tablet hold shortcuts beyond Wi-Fi, automatic-brightness initial state, non-English strings, resource impact |
| Nexora mark | Implemented 2027-01-01 (`res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `home/Welcome.kt` `NexoraMarkView`, `home/SearchBar.kt` `NexoraMark`, `tools/export-logo.py`): original rounded white N + aqua spark on a deep-navy → azure → aqua gradient replacing the upstream sunset; Welcome draws the N in with an aurora spark and the search pill uses the same geometry in light/dark tones; `docs/icon.svg`, `docs/icon.png`, `docs/apple-touch-icon.png`, `docs/favicon.ico` and Fastlane icon regenerated from the same vectors; docs/asset licenses updated. No Apple assets, fonts, or new permissions. Generated SVG/PNG exports were inspected; visual checks of the mark on device (launcher icon in Huawei Home app list, search pill, Welcome draw-in on fresh install) remain pending |
| Screen comfort + Ebook greyscale | Implemented 2027-01-01 (`home/ScreenComfort.kt`, Screen comfort card after volume in `home/QuickControls.kt`, `SYSTEM_ALERT_WINDOW` manifest permission, Settings → Permissions **Display over other apps** row/note; logic adapted from the owner's LumenMini utility `id.rendy.lumenmini`, no imported assets/libraries/dependencies): launcher-process-local touch-through `TYPE_APPLICATION_OVERLAY` dim (0-85%) and warm tint (0-50%) windows using `LayoutParams.alpha` and the Android 12+ combined-touch-opacity guard; no service, notification, polling, sensor, Accessibility, or background work. Levels persist in launcher-private `screen_comfort` SharedPreferences and reattach via `ScreenComfort.sync` on `MainActivity.onResume`; zero levels or missing overlay access removes/rejects the windows. **Minimum nits** preset = dim 85%, warmth 0, Ebook off; **Ebook greyscale** = dim 85%, warmth >=15%, and Android `Settings.Secure` monochrome color correction (`accessibility_display_daltonizer=0`, `..._enabled=1/0`) requiring overlay access plus the existing one-time ADB `WRITE_SECURE_SETTINGS` grant; missing grant shows an ADB setup dialog and changes nothing; turning Ebook off clears levels and monochrome; `sync` clears a stale Ebook flag if monochrome was turned off outside MiniPad. Pure `safeWindowAlphas` covered by `ScreenComfortTest`. **Emulator-verified (Android 14 / API 34, 2027-01-01):** card + both presets rendered; overlay permission off showed explanation/Allow display access and opened Android's Display over other apps page, and Back refreshed after `appops set ... SYSTEM_ALERT_WINDOW allow`; Minimum nits persisted 85/0/ebook false and added 2 overlay windows; Ebook without `WRITE_SECURE_SETTINGS` showed the exact `pm grant` setup dialog; after `pm grant`, Ebook persisted 85/15/true, wrote daltonizer mode 0/enabled 1, showed On; Ebook off restored 0/0/false and daltonizer enabled 0; sliders 40%/15%, touch pass-through to Quick Controls/X and while another app was foreground, and 0/0 cleanup removed the overlay windows; Settings → Permissions row/note shown; `HomeStateCheck` passed, no crash in logcat, emulator permissions/prefs/daltonizer reset afterwards. **Physically verified (MatePad Mini, Android 12 / API 31, 2027-01-01, dark portrait 1600x2560 @380 dpi):** installed the 2027-01-01 APK with `adb install -r`; the Screen comfort card rendered after volume, showing the pre-test stored 9%/8%. With `SYSTEM_ALERT_WINDOW` default, the card showed "Display over other apps is not allowed, so dimming and warmth cannot show yet." with **Allow display access**, which opened HarmonyOS's `com.android.settings/.Settings$OverlaySettingsActivity` ("Draw over other apps" list); Back returned to the still-open Quick Controls panel with the same off-state notice and no overlay windows. With the permission allowed, **Minimum nits** stored dim 85/warmth 0/ebook false; **Ebook greyscale** without `WRITE_SECURE_SETTINGS` showed the Setup needed dialog with the exact `pm grant` command and changed nothing; after `pm grant`, Ebook stored dim 85/warmth 15/ebook true, wrote `accessibility_display_daltonizer=0` and `..._enabled=1`, and showed "Ebook greyscale: On"; tapping Ebook off restored 0/0/false with daltonizer enabled 0 and removed the overlays. Sliders moved to 34%/7% and produced two `TYPE_APPLICATION_OVERLAY` windows with `NOT_FOCUSABLE NOT_TOUCHABLE` flags and alphas 0.289/0.0308; the X close button and swipe-down reopen worked through the overlays, the overlays stayed over Android Settings with Back returning home, and returning both sliders to 0% removed both windows (0 launcher overlay windows). Settings → Permissions showed **Display over other apps** (Allowed during testing) and the Screen comfort/Ebook note including the ADB command and process-lifetime caveat; no MiniPad crash was observed (`HomeStateCheck` did not run on the tablet because the test APK was not installed; it passed on the emulator). Tablet state was restored: `screen_comfort.xml` dim 9%/warmth 8% (no Ebook key), `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS` revoked, daltonizer mode -1/enabled 0, night mode yes, portrait rotation 0, Huawei Home still default HOME. **Pending:** non-English strings, process-death/reboot reattach and Ebook-stays-on-if-process-killed behavior, permission revocation while active, tablet light/landscape Screen comfort appearance, and memory/CPU/frame/battery impact |
| MiniPad icon style (M2) | Implemented 2026-12-31 (`icons/SymbolStyle.kt`, `icons/Symbols.kt` `SymbolStyle`, `VulcanActivity.symbolStyle()`, Settings → Look & feel → **MiniPad icon style** with preview thumbnails and radio sheet): two original code-drawn styles for the launcher's own symbols, **Outline** (default, fine rounded 2-unit strokes) and **Bold** (heavier 2.8-unit strokes, slightly larger dots). Applies to Settings/widget previews, home/action `GlyphIcon`s and action tiles, drawer/folder glyphs, Welcome and Quick Controls; third-party app icons and the existing `IconPack`/`ThemedIcons` app-icon settings are untouched. Stored `iconStyle` synced in `docs/schema/vulcan-backup-2.json`; `SymbolStyleTest` added, `LooksTest` budget 144; no new permission, library, or Apple/third-party assets. **Emulator-verified (Android 14 / API 34):** both sheet previews, Bold persisted `iconStyle=bold`, Settings/sidebar/home gear/Quick Controls glyphs visibly bolder, restored `outline`, `HomeStateCheck` passed. **Physically verified (MatePad Mini, Android 12 / API 31, 2026-12-31):** sheet opened, Bold persisted `iconStyle=bold` with updated Settings/sidebar previews, restoring Outline persisted `outline`, no MiniPad crash in logcat. Not yet visually checked on the tablet: Bold home/Quick Controls glyphs and light/landscape appearance |
| Branding | User-facing app label is **Nexora Launcher** (`app_name`, translatable=false; `aapt2 dump badging`: `application-label:'Nexora Launcher'`) and the About dialog attributes **MiniPad and Vulcan Launcher (MIT)**. Internal repo/codename and docs remain **MiniPad**; package stays `dev.vulcanlauncher` so updates, prefs, layout and default-HOME state are preserved; style/feature names (MiniPad Glass, MiniPad Quick Controls) stay. Default-home, permissions, welcome, screen-share notification/viewer page, analytics and Quick Controls notes use Nexora Launcher in the default English resources (other locales keep their existing translations) |
| Huawei Account link + Settings layout | Implemented 2026-12-31 (`SettingsUi.kt` `openHuaweiAccount()`, `accountHeader()`, `profileAvatar()`, `wideHero()`, `wideBackBar()`, `navChevron()`/`withChevron()`, strings `huawei_account*` plus new `settings_profile_default`/`cat_tabs`/`cat_drawer_folders`/`cat_colors`/`cat_icon_pack`; chevrons in `settings/ColorEditor.kt`, `GroupEditor.kt`, `SettingPatterns.kt`): macOS-inspired Settings layout with sidebar/narrow profile header (bundled circular profile photo `res/drawable-nodpi/profile_avatar.webp` from the owner-supplied photo — 192px, ~8 KB — with an original code-drawn gradient initial fallback, Android profile name via `UserManager.getUserName()` on Android 14+ or local "Owner" fallback, "Huawei Account" subtitle), pill search, vivid-blue selected row with white text, centred hero cards (large original `settingsBadge`, title, one-line description; depth-2 pages keep a compact back-only bar) and trailing chevrons on navigable/value rows. Tapping the profile header opens Huawei's own Huawei ID account center via exported `com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY` with `setPackage("com.huawei.hwid")`; no new permission, library, network call, account storage, account data access, or Apple asset/font/trademark. Shows "Huawei ID is not available on this device" when absent. **Physically verified on MatePad Mini (Android 12 / API 31, 2026-12-31):** dark portrait, light portrait and light landscape (1600x2560 / 2560x1600), "Owner" profile header visible, tapping it opened the signed-in Huawei ID account center (`com.huawei.hwid`; Personal info/Account security/Payment and purchases/Cloud/Find Device/Privacy center/Help/Settings/LOG OUT), Back returned to MiniPad Settings, no crash in logcat, default HOME/prefs/layout unchanged, night mode/rotation restored. **Emulator-verified (Android 14 / API 34):** wide dark and light landscape with the photo avatar, depth-2 Dock child page with back bar + hero, profile tap fallback toast, narrow single-pane (`wm size 480x800`) dark with profile header, and the About dialog showing Nexora Launcher + MiniPad/Vulcan MIT attribution; display override reset. **Brand/avatar build on tablet:** updated in place (`adb install -r`); dark and light portrait Settings showed the circular photo avatar; tapping the header opened Huawei ID and Back returned; `looks.xml` unchanged, Huawei Home still default HOME, night mode `yes`/rotation `0` restored; no crash. Not yet verified: new strings beyond English locales and frame-time/memory impact of the hero cards |
| Drawer | Opens from the right edge on swipe left; **MiniPad Glass turns apps as horizontal pages** (sideways swipe, page dots, no vertical scroll; `DrawerStyle.GLASS.paged`); search pill tap opens drawer with focused search field and vertical results list. The single home dock moves into a drawer slot above the drawer search bar (home placeholder prevents reflow; home's duplicate search pill hides there; dock hides during keyboard/search) and restores on close/rotation — **verified on device in portrait and landscape**; dock drag/reorder and multi-page dock paging inside the drawer remain untested |
| Now page | Offline date/clock, Media card, **Frequently used** card using existing local launch counts (no Usage Access permission), plus existing local calendar/contacts cards when the user opts in |
| Settings | MiniPad Settings two-pane layout at >=600 dp (sidebar + grouped cards + search + rotation state retention), single-pane below 600 dp; tested narrow layout at `wm size 700x1600` then reset |
| Privacy / resources | Working-tree build: no AndroidX/Compose/WebView/third-party runtime libraries except the official HMS Core Health Kit SDK bundled for the opt-in Health Kit sync (`com.huawei.hms:health:6.11.0.303`, which adds `ACCESS_NETWORK_STATE` and can use HMS Core auth/network only after AppGallery Connect configuration/authorization; until then it shows Setup needed), no polling, no live blur or animated wallpaper. The Health page and Health home widget add no permission/service/storage/network request and read Zepp's local exported receiver only on page open/Refresh or widget first appearance/resume-with-stale-data/Refresh, showing data in memory only (widget data lives in launcher-process memory). The project-owner Personal Super App policy (2027-01-01, `AGENTS.md`) now allows justified dependencies/permissions/network/background work for concrete personal features with truthful documentation, while keeping the documented safety rules. The opt-in local Screen share is the only network/foreground-service feature: it declares `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, and `POST_NOTIFICATIONS`, starts only after explicit user action + Android screen-capture consent, runs a visible-notification foreground service only during an active session, serves only private/site-local IPv4 addresses with a random token, stores no screen/clipboard data, and uses unencrypted local HTTP (documented). Screen Time adds only the optional special app-op `PACKAGE_USAGE_STATS`: it reads Android's local usage history only when the panel opens/resumes, records/stores nothing, sends nothing off-device, and has no service or background work. Screen comfort adds only the optional `SYSTEM_ALERT_WINDOW` special access (off until allowed) for launcher-process-local touch-through dim/warm windows (no service/notification/polling/sensor/background work; stored levels reattach on home resume after permission grants) and Ebook greyscale reuses the existing one-time ADB `WRITE_SECURE_SETTINGS` grant to toggle Android's global monochrome color correction (an explicit user action; Ebook stays off until tapped and can be turned off in Quick Controls or Android settings). No background service runs otherwise. **Owner decision 2026-12-25:** needed permissions are allowed in principle; every one is justified in `docs/PERMISSIONS.md`. Device verification on Android 12 (API 31) covered consent, foreground notification, stream/clipboard, rotation, and Stop cleanup; Android 13+ notification prompt and Android 14+ FGS behavior remain untested, and active-session memory/CPU/battery remain unmeasured |
| Screen share (local Wi-Fi) | Implemented and device-verified on the MatePad Mini (Android 12 / API 31, 2026-12-26): **Settings → Screen share** (`settings/ScreenSharePage.kt`) → Start → Android `MediaProjection` consent → `share/ScreenShareService` foreground session with ongoing notification (`STOP SHARING` action) serving a self-contained browser viewer (`share/ScreenShareServer`) with a throttled downscaled live JPEG stream and manual clipboard exchange over local HTTP. Verified consent prompt, tokenized viewer HTTP 200, continuous 800x1280 MJPEG frames (1280x800 after temporary landscape rotation and restored), max-2-viewer `503` third connection, browser→tablet POST and tablet→browser Send clipboard, Stop from Settings, Stop from notification, service/notification removal + closed port + idle UI, and no MiniPad crash in logcat. Captures only while at least one browser stream viewer is connected (code-gated; attach/detach gating not separately instrumented); random per-session URL/token, Host validation, 64 KiB in-memory clipboard. Not verified: Android 13+ notification permission and Android 14+ FGS type runtime paths, system-initiated capture revocation, interactive desktop-browser viewer rendering (endpoints exercised with curl from the Mac), and active-session resource use |
| Health (direct local Zepp read + latest body + Health widget + HMS Health Kit sync) | Direct Zepp read including **Body & composition** (`getProfile` `lastBodyMeasurement`: Weight 49.05 kg, BMI 19.2, body fat 11%, lean 43.89, muscle 41.82, bone 2.07, moisture 61%, protein 24%, visceral fat 2, height 160 cm, age 33, Male, Sat Jan 2; `getBodyMeasurements` returned empty records/trend so only the latest measurement is shown) and the launcher-local **Health home widget** (`health/HealthWidgetModel.kt`, `home/HealthWidget.kt`; 1×2 default resizable to 1×1, real Steps 1833 / Sleep 5h 26m / Heart 48 BPM / Weight 49.05 kg / Active energy 29 kcal, Refresh, tap-to-Settings → Health, reads only on first appearance, resume stale >5 min, or Refresh, in-memory only) are implemented and physically verified on the MatePad Mini (2027-01-02, temporary widget beside Readest Bookshelf widget; layout restored from backups). HMS Core Health Kit sync (`com.huawei.hms:health:6.11.0.303`, `health/HealthWriter.kt`, `HuaweiHealthKitWriter.kt`, `HealthWriteQueue.kt`, `ZeppToHealthMapper.kt`, `HealthWriterTest.kt`, `docs/HEALTH-KIT-SETUP.md`) implemented & installed on MatePad Mini (`7HBBB26519201978`) on 2027-01-02. **Verified:** formatting, `HealthWriterTest` + all unit tests, debug + androidTest APKs (final clean 4,557,736-byte APK includes HMS library and updated privacy text), and `isAgConnectConfigured()` checking `client/app_id` so missing `app/agconnect-services.json` shows **Setup needed** instead of triggering HMS Core Error 102. **Pending:** placing `app/agconnect-services.json` from AppGallery Connect (package `dev.vulcanlauncher`, debug SHA-256 `70:95:CC:FE:F3:0D:E2:F3:D1:18:AE:16:6C:58:69:58:1D:3F:ED:89:B0:69:48:1F:6A:F0:86:BB:F5:8F:A5:D8`, Health Kit scopes + test Huawei ID), rebuilding with `com.huawei.agconnect`, and verifying live `insert() -> syncAll()` in HUAWEI Health on-device; widget tablet landscape/1×1 resize/long-press/error states; final clean APK device install; direct Health page 20 s timeout/non-English/resource checks |
| Screen Time / App Analytics | Implemented and redesigned iOS-style (2026-12-31): left swipe past the last home page opens `home/Analytics.kt` (`AnalyticsPanel`, `OverlayKind.ANALYTICS`, remappable `analytics` action with `chart` symbol). Default **Today** tab shows the day total, a 24-hour stacked bar chart with right-side axis and 00/06/12/18 labels, a legend, and app rows in two columns (icon, name, today's time); the hourly chart draws dotted horizontal grid lines at 0/25/50/75/100% with labels only at 0/half/max (a 60m scale shows faint 15m and 45m lines; emulator-checked on 90m and tablet-checked on 60m). **Today / 7 Days** toggle keeps the weekly summary (week total, today, daily average, 7-day bar chart, two-column weekly rows). Categories derive from `ApplicationInfo.category` via `UsageReader.usageCategoryOf`; on HarmonyOS where categories are undefined, the hourly chart/legend truthfully falls back to top-4 apps + Other. Data comes from Android local `UsageEvents` (`analytics/UsageStats.kt`, `UsageReader.kt`) only on open/resume, with no storage or network. Usage access (`PACKAGE_USAGE_STATS` / `AppOpsManager`) is optional: denied state explains and opens `Settings.ACTION_USAGE_ACCESS_SETTINGS` on explicit tap; Settings → Permissions has a Usage access row/note. **Physically verified on MatePad Mini (Android 12 / API 31, 2026-12-31):** swipe-left open, Today default hourly stacked chart/legend/two-column app rows, 7 Days toggle, dark + light, portrait + landscape, swipe-right/Back close, no MiniPad crash; Usage access `allow` was set during testing. **Emulator-verified only (Android 14 / API 34):** denied explanation + Settings link, return-from-Settings refresh, `HomeStateCheck`, and category mapping with populated categories. Not yet verified: aggregation accuracy vs system usage data and performance/memory |
| Performance acceptance | **Not yet achieved/measured.** Only a preliminary post-install PSS snapshot exists (85,816 kB, not comparable to settled idle). Full three-trial protocol still outstanding |

### Verified vs pending on the tablet

- **Verified manually:** install/launch as default HOME, portrait + landscape, light + dark system theme,
  MiniPad Glass home with compact search pill above the separate dock capsule, horizontal swipe
  left/right and short-pull spring-back, earlier swipe-up no-op, drawer and Now page in both orientations,
  MiniPad Glass drawer horizontal paging and page indicator in portrait and landscape (vertical
  swipes do not scroll the drawer), search pill tap focusing "Search apps", search results, Now
  Frequently used card, Settings two-pane/narrow flow and rotation retention, dock reused inside the
  drawer above its search bar in portrait and landscape (home search hidden, dock hidden during
  search/keyboard, dock icon tap launches an app, restored on close/rotation), **Huawei Home**
  shortcut opening the system Default home app picker with Back returning to MiniPad unchanged,
  Huawei Home still present for rollback; the earlier build at that time had no `INTERNET` in its
  manifest. (The later working-tree Screen share build adds the documented permissions and was
  installed/verified on 2026-12-26 as recorded below and in
  `docs/device/HARMONYOS-43-BASELINE.md`.)
- **Verified on MatePad Mini (2026-12-26, gesture defaults; MiniPad was default HOME at that time,
  before the 2026-12-31 clean reinstall left Huawei Home as default):** no stored
  `g_swipe*` prefs. Swipe up from the home background opens the App Library-style drawer
  (horizontal pages, page dots, dock, "Search apps"); swipe down on the home background opens the
  search drawer with "Search apps" focused and the keyboard shown (`mInputShown=true`). Swipe down
  starting in the top system strip opens HarmonyOS notification/Control Center instead: that
  mandatory system gesture area is intentionally left to HarmonyOS (not intercepted), matching how
  iPadOS keeps top-edge gestures for system panels while Spotlight is middle-swipe-down. Temporary
  `lockLayout=on` was switched off in Settings and verified `lockLayout=off`.
- **Verified on MatePad Mini (2026-12-26, dock changes):** existing install migrated with
  `defaultsDock7=on`; Settings → Dock shows **Dock apps** with the current apps; the picker opens
  with the dock apps ticked; with `lockLayout` on, tapping Dock apps opens Settings' own **Layout
  locked** sheet, and **Unlock** opens the picker; that earlier installed build had no permission
  or manifest change (`aapt2 dump` confirmed no `INTERNET`). Device dock was changed to 7 columns/7 apps (Contacts, Maps, Aloha,
  Camera, ChatGPT, Gallery, Notepad) and persisted (`dockCols=7` in prefs). After installing
  the fixed build (`pickDockApps` now passes all installed apps), saving a Dock apps edit on device
  changed `layout.xml` to 6 apps (Contacts, Maps, ChatGPT, Photos, Notepad, Brave), confirming
  old unchosen dock apps are removed rather than preserved as unresolved. Fresh-install
  verification was completed on 2026-12-31 after the owner-approved clean reinstall: the Welcome
  flow (Get started → Start fresh → Make it yours with MiniPad Glass / Follow phone dark / Grid →
  Continue) produced 1 page and a 7-app dock from generic roles (Contacts, GBox, Aloha, Photos,
  Calendar, Camera, Files; home tiles Email, Settings, Huawei Home shortcut).
- **Verified on MatePad Mini (2026-12-26, local Screen share, Android 12 / API 31):** the
  working-tree debug APK was installed (`adb install -r` succeeded; manifest permissions and
  `exported=false` `mediaProjection` service confirmed with `aapt2`). In **Settings → Screen
  share**, **Start** opened Android's "Allow MiniPad to record/project the screen?" consent dialog;
  ALLOW started the foreground service with the ongoing "MiniPad screen sharing" notification
  (URL + STOP SHARING action). From the paired Mac over the local network, the tokenized viewer URL
  returned HTTP 200 and the stream served continuous 800x1280 downscaled JPEG frames; temporary
  landscape rotation produced 1280x800 frames and restored to 800x1280, with rotation prefs put
  back. Two concurrent streams were served while a third got `503 Service Unavailable`; browser
  clipboard POST appeared in Settings and a Settings **Send** round-tripped through `/clipboard`;
  Stop from Settings and Stop from the notification both removed the service and active
  notification, closed the port, and returned Settings to idle with no MiniPad crash in logcat.
  Default HOME, Huawei Home, prefs, and the 7-app dock were left unchanged. Not verified:
  Android 13+ notification permission and Android 14+ FGS type runtime paths, system revocation,
  real desktop-browser GUI playback/buttons (endpoints tested with curl), and active-session
  memory/CPU/battery.
- **Emulator verification (2026-12-31, Android 14 / API 34, disposable `emulator-5554`):** the
  working-tree debug APK with Screen Time installed; with Usage access off, a left swipe past the
  single home page opened Screen Time from the right edge with the explanation and **Open Usage
  access** button; tapping it opened `com.android.settings/.Settings$UsageAccessSettingsActivity`;
  after granting Usage access on the emulator with `appops set dev.vulcanlauncher GET_USAGE_STATS allow`
  and pressing Back, the panel refreshed with the weekly total, today
  and daily average, 7-day chart, and sorted app rows with weekly/today durations and bars (e.g.
  Nexora 61h 29m, Settings 1h 27m, Readest 23 min). Portrait, landscape (1600x2560 / 2560x1600),
  light and dark modes were visually checked; swipe-right closed the panel; `am instrument -e check
  homestate` passed all ANALYTICS open/rebuild/Back cases. Not yet verified on the physical tablet
  (Android 12 / API 31), nor performance/memory measured; aggregation accuracy against Android's
  own Digital Wellbeing figures was not compared.
- **Emulator verification (2026-12-31, static liquid-glass polish, Android 14 / API 34, disposable
  `emulator-5554`):** with `ui/Glass.kt` applied, the debug APK was installed and checked visually in
  light and dark modes, portrait and landscape, covering the home search pill, dock capsule, glass
  drawer sheet/search bar, folder window, long-press menu, Now page and Screen Time panel/cards;
  the glass rims, sheen and translucent gradients rendered without a blur and stayed readable over
  the Lagoon backdrop. `am instrument -w -e check homestate ...` passed all FOLDER, OVERVIEW, RESIZE,
  NOW, ANALYTICS, MENU and rebuild checks. Not yet verified on the physical tablet (Android 12 /
  API 31) and not performance/frame-time measured.
- **Emulator verification (2027-01-01, expanded stateful Quick Controls + Nexora mark, Android 14 / API 34, disposable `emulator-5554`):** installed the 3,755,434-byte debug APK and launched MiniPad. In dark landscape (2560x1600), swipe-down opened the glass Quick Controls panel with all 3 rows x 4 tiles rendered; live states showed Wi-Fi On, Bluetooth On, Airplane mode Off, Sound Ring, Battery 100% Charging (charging-highlighted), Focus Off, Flashlight Off. Tapping Wi-Fi opened `com.android.settings/.SettingsPanelActivity`; long-pressing Wi-Fi opened `com.android.settings/.Settings$WifiSettingsActivity` with "Saved networks", "Connected"/"AndroidWifi" and "Searching for networks..." (the full Wi-Fi list). Back returned to the still-open panel; `adb shell svc wifi disable` then Back refreshed the tile to "Off · Hold for list", and `adb shell svc wifi enable` while the panel was visible updated it live to "On · Hold for list" (ContentObserver); Wi-Fi was restored to on. Tapping Sound opened the sound panel and holding Sound opened `Settings$SoundSettingsActivity`; holding Timer opened DeskClock. No MiniPad crash observed; expanded tile icons/symbols (`plane`, `battery`, `timer`, `calculator`, `cast`, `vibrate`, `mute`) rendered. Not verified here: live media playback, tablet hold shortcuts beyond Wi-Fi, light/landscape visual review of the expanded tiles.
- **Physical MatePad Mini verification (2027-01-01, expanded stateful Quick Controls + Nexora mark, Android 12 / API 31, light portrait 1600x2560 @380 dpi):** installed the 3,755,434-byte debug APK over the existing install (`adb install -r` succeeded). Swipe down on home opened Quick Controls; the Screen comfort card showed 0%/0% (no overlay windows), and the 3x4 tiles rendered live state: Wi-Fi On, Bluetooth Off, Airplane mode Off, Sound Ring, Battery 79%, Focus Off, Flashlight Off. Holding Wi-Fi opened `com.android.settings/.Settings$WifiSettingsActivity` with the real network list (CONNECTED Mac Mini Rendy; AVAILABLE HUAWEI_E5577_5262, BAGAS, Gunungan10, Jogjatour-4G, Dahayu, V2029; Add network). Back returned to the still-open Quick Controls panel with the same state, and Back again closed it; `wifi_on=1`, `bluetooth_on=0`, `airplane_mode_on=0`, `zen_mode=0`; Huawei Home remained default HOME, night mode/rotation unchanged, no MiniPad crash observed. Pending: tablet hold shortcuts other than Wi-Fi, active media playback, dark/landscape expanded appearance, non-English strings, resource impact.
- **Emulator verification (2026-12-31, MiniPad Quick Controls, Android 14 / API 34, disposable
  `emulator-5554`):** installed the debug APK; swipe down from the home background opened the
  glass Quick Controls panel. Light portrait and dark landscape were visually checked; volume
  slider moved `STREAM_MUSIC` from 5 to 11 (73%); Wi-Fi/Bluetooth/Display tiles opened Android
  Settings' real `Settings$WifiSettingsActivity`, `ConnectedDeviceDashboardActivity` (Bluetooth)
  and `Settings$DisplaySettingsActivity` and returned to the still-open panel; the notification-
  access prompt button text was shown while access was off, then after granting access with
  `cmd notification allow_listener dev.vulcanlauncher/dev.vulcanlauncher.BadgeService` the
  reopened panel showed "Nothing is playing". Back/close returned home. Added `OverlayKind.QUICK`
  to `HomeStateCheck`; `am instrument ... -e check homestate` passed all QUICK open/setting/
  restart/Back cases plus the existing kinds. Not verified: active media-session playback
  controls, tablet light/landscape Quick Controls.
- **Emulator verification (2026-12-31, M2 icon style + Screen Time grid lines, Android 14 / API 34,
  disposable `emulator-5554`):** Settings → Look & feel showed the **MiniPad icon style** row with
  an Outline thumbnail; its sheet showed Outline/Bold previews and descriptions. Selecting Bold
  persisted `iconStyle=bold`, closed the sheet and immediately redrew Settings sidebar/home gear/
  Quick Controls glyphs in the heavier style; switching back to Outline persisted `outline` and
  restored the original glyphs. `HomeStateCheck` passed. On Screen Time the hourly chart showed
  five dotted horizontal levels (0/25/50/75/100%) with labels at 0, 45m and 90m on the 90m scale.
  Not verified on tablet: Bold home/Quick Controls glyphs, light/landscape Bold, light/landscape
  quarter-grid lines.
- **Physical MatePad Mini verification (2026-12-31, MiniPad Quick Controls, Android 12 / API 31):**
  installed the debug APK (`adb install -r`); fresh prefs still contained no stored `g_swipe*`.
  Swiping down on the home background opened the dark glass Quick Controls panel. Volume slider
  changed `STREAM_MUSIC` (index 3) from 4 to 14 (93%) and was restored to 4; the Flashlight tile
  turned the real torch On and then Off, with the tile label/icon following both states; Wi-Fi,
  Bluetooth and Display tiles opened `com.android.settings/.Settings$WifiSettingsActivity`,
  `.Settings$BluetoothSettingsActivity` and `.Settings$DisplaySettingsActivity` respectively and
  Back returned to the still-open panel; **Open notification access** opened
  `.Settings$NotificationAccessSettingsActivity` and Back returned to the panel; the X button and
  Back closed to home. No MiniPad crash in logcat; media volume and torch were restored; Huawei
  Home remains default HOME and the installed layout/dock were untouched. Not verified on the
  tablet: active media playback controls (notification access remains off there), light/landscape
  Quick Controls, and top-edge system gesture (code path unchanged; previously verified HarmonyOS).
- **Physical MatePad Mini verification (2026-12-31, M2 icon style + Screen Time grid, Android 12 /
  API 31):** installed the latest working-tree debug APK (`adb install -r`, 3,703,392 bytes) and
  opened Settings → Look & feel: the **MiniPad icon style** row and sheet rendered a clear Outline
  thumbnail and Bold preview; selecting Bold persisted `iconStyle=bold` and updated the sidebar
  and row summary, and switching back to Outline persisted `iconStyle=outline` (restored state).
  Opening Screen Time from the single home page (dark portrait, Today) showed the 60m scale with
  labels 0/30m/60m and the new faint dotted quarter lines at 15m and 45m; no MiniPad crash appeared
  in logcat. Tablet `looks.xml` now stores `iconStyle=outline` (same as the code default); Huawei
  Home remains default HOME and layout/dock were untouched. Not verified on the tablet: Bold
  home/Quick Controls glyphs and light/landscape appearance.
- **Settings layout redesign + profile avatar + Nexora Launcher label verification (2026-12-31):**
  **Emulator Android 14 / API 34, disposable `emulator-5554`:** installed the latest working-tree
  debug APK (`adb install -r`, 3,718,893 bytes; `aapt2 dump badging`: `application-label:'Nexora
  Launcher'`, package `dev.vulcanlauncher`); wide landscape showed the pill search, profile
  header (circular owner-photo avatar, "Owner", "Huawei Account"), vivid-blue selected row,
  centred Home screen hero card and thumbnail/swatch rows with trailing chevrons in both dark and
  light; tapping the App drawer category showed its hero, and Home screen → Dock (depth-2) showed
  a compact back-only bar plus the Dock hero; tapping the profile header with no Huawei ID
  installed showed the toast "Huawei ID is not available on this device" with no crash; narrow
  single-pane (`wm size 480x800`, dark) showed the profile header above the root card/list; the
  About dialog showed "Nexora Launcher" and the MiniPad + Vulcan Launcher (MIT) attribution.
  Display override reset to 1600x2560 @ 380 dpi, night mode restored to dark/landscape.
  **MatePad Mini Android 12 / API 31:** installed the layout redesign APK and then the branded
  build (`adb install -r`, 3,718,893 bytes) over the previous install; dark portrait, light
  portrait and light landscape (1600x2560 / 2560x1600) showed the profile header with "Owner"
  (API 31 uses the local fallback because `UserManager.getUserName()` is Android 14+), pill
  search, blue selected row, hero card and chevrons; the branded build's dark and light portrait
  Settings showed the circular photo avatar, and tapping the header opened Huawei's signed-in
  Huawei ID account center (`com.huawei.hwid`; HUAWEI ID, Personal info, Account security,
  Payment and purchases, Cloud with used storage, Find Device, Privacy center, Help, Settings,
  LOG OUT), with Back returning to the still-open Settings page and no MiniPad crash in logcat.
  Huawei Home remains default HOME (`isDefault=true`); `looks.xml` unchanged (`iconStyle=outline`,
  no stored `g_swipe*`, default-layout flags only); original night mode `yes` and portrait
  `user_rotation=0` restored.
- **Physical MatePad Mini verification (2026-12-31, clean install, Android 12 / API 31):** after
  the old differently-signed package was uninstalled (owner-approved clean reinstall, no backup),
  the working-tree debug APK (versionName `0.37.1`, 3.5 MiB) was installed and launched explicitly
  (Huawei Home remains default HOME). Welcome flow completed to fresh home (dark, MiniPad Glass);
  fresh 7-app dock verified. Left swipe past the single page opened Screen Time from the right
  edge; Usage access was enabled on the tablet (`GET_USAGE_STATS: allow`). Screen Time iOS-style
  redesign verified in dark/light and portrait/landscape (1600x2560 / 2560x1600): Today default
  with big total, 24-hour stacked bars with dotted grid/axis labels, legend (fallback top-4 apps +
  Other because HarmonyOS apps leave `ApplicationInfo.category` undefined) and two-column app rows
  with icon/name/today time; 7 Days toggle showed weekly total/today/daily average, 7-day bar
  chart and two-column weekly app rows; swipe-right/Back closed the panel; logcat showed no
  MiniPad crash. Static glass surfaces checked visually on the tablet in dark mode (home search
  pill, dock capsule, drawer sheet/search bar, long-press menu, Now panel, Screen Time panel/cards)
  and Screen Time in light mode + landscape. Swipe-down search opened with "Search apps" focused
  and keyboard shown; rotation/night settings were restored (`user_rotation=0`, `accelerometer_rotation=0`,
  night mode `yes`). Still not verified on the tablet: Usage access denied/revoked state and
  return-from-Settings refresh, folder-window glass, aggregation accuracy vs system usage data,
  populated-category mapping, and performance/memory.
- **Emulator verification of Screen comfort + Ebook greyscale (2027-01-01, Android 14 / API 34,
  `emulator-5554`):** installed the 2027-01-01 working-tree debug APK over the previous build and
  opened MiniPad Quick Controls; the Screen comfort card showed Reduce white point 0%, Paper
  warmth 0%, Minimum nits and Ebook greyscale. With Display over other apps initially not
  allowed, the card explained the state and **Allow display access** opened Android's Display over
  other apps Settings page for Nexora Launcher; after Back (and `appops set dev.vulcanlauncher
  SYSTEM_ALERT_WINDOW allow`) the panel rebuilt with permission active. Tapping **Minimum nits**
  wrote `dim_percent=85`, `warmth_percent=0`, `ebook_greyscale=false` to
  `shared_prefs/screen_comfort.xml`, added two overlay windows, and showed 85% / 0% with the
  preset highlighted. Tapping **Ebook greyscale** without `WRITE_SECURE_SETTINGS` showed the
  Setup needed dialog with `adb shell pm grant dev.vulcanlauncher
  android.permission.WRITE_SECURE_SETTINGS` and changed nothing; after granting via ADB and
  tapping again it wrote 85% / 15% / ebook true and `accessibility_display_daltonizer_enabled=1`,
  `accessibility_display_daltonizer=0`, with the On state shown and a visibly warm greyscale
  screen. Tapping Ebook off restored 0% / 0% / ebook false and daltonizer enabled 0. Sliders were
  moved to 40% dim / 15% warmth (2 overlay windows active), touches passed through the overlays
  to the Quick Controls controls and its X close button, the overlays remained over Android
  Settings then returned on HOME, and lowering both sliders back to 0 removed the overlay windows
  (0 launcher overlay windows). Settings → Permissions showed **Display over other apps** with
  its explanation and the Screen comfort/Ebook note including the ADB command. `HomeStateCheck`
  passed (`ALL HOME STATE CHECKS PASSED`) and logcat showed no MiniPad crash. Emulator state was
  restored after testing: `SYSTEM_ALERT_WINDOW` app-op `default`, `WRITE_SECURE_SETTINGS`
  revoked, `screen_comfort.xml` levels 0/false, daltonizer 0, display 1600x2560 @ 380 dpi, night
  mode `yes`.
- **Physical MatePad Mini verification of Screen comfort + Ebook greyscale (2027-01-01, Android 12
  / API 31, `7HBBB26519201978`):** installed the 2027-01-01 debug APK (`adb install -r` Success;
  `lastUpdateTime=2027-01-01 01:31:35`, versionName 0.37.1, 1600x2560 @380 dpi, dark portrait).
  Pre-test state was captured and later restored: `screen_comfort.xml` dim 9%/warmth 8% (no Ebook
  key), `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS` not granted, daltonizer enabled 0 /
  mode -1. Testing on the tablet: with `SYSTEM_ALERT_WINDOW` default, Quick Controls showed the
  Screen comfort card with "Display over other apps is not allowed, so dimming and warmth cannot
  show yet." and **Allow display access**; tapping it opened
  `com.android.settings/.Settings$OverlaySettingsActivity` ("Draw over other apps" list) and Back
  returned to the still-open Quick Controls panel with the notice still shown and 0 overlay
  windows. With the permission allowed: **Minimum nits** wrote dim 85/warmth 0/ebook false;
  **Ebook greyscale** without `WRITE_SECURE_SETTINGS` showed the "One-time setup needed" dialog
  with `adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS` and
  changed nothing; after `pm grant`, Ebook wrote dim 85/warmth 15/ebook true,
  `accessibility_display_daltonizer_enabled=1`, `accessibility_display_daltonizer=0`, and showed
  "Ebook greyscale: On"; tapping Ebook off restored 0/0/false with daltonizer enabled 0 and removed
  the overlay windows. Tapping the sliders to 34%/7% wrote those levels and produced two
  `dev.vulcanlauncher` `APPLICATION_OVERLAY` windows (`NOT_FOCUSABLE NOT_TOUCHABLE`, alphas
  0.289/0.0308); tapping the X close button worked through the overlay (focus returned to the
  home activity), swipe-down reopened Quick Controls, Android Settings opened on top with the
  overlays still present, and Back returned home; setting both sliders to 0% removed both overlay
  windows. Settings → Permissions showed **Display over other apps** (Allowed during testing) and
  the Screen comfort/Ebook note with the ADB command and process-lifetime caveat. The
  `HomeStateCheck` instrumentation could not run on the tablet (test APK not installed); it
  passed on the emulator. No MiniPad crash was observed during the tablet checks. State restored:
  `screen_comfort.xml` 9%/8% (no Ebook key), `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS`
  revoked, daltonizer mode -1/enabled 0, night mode `yes`, `user_rotation=0`,
  `accelerometer_rotation=0`, no overlay windows, Huawei Home still default HOME.
- **Emulator + physical verification (2027-01-01, reworked Quick Controls + brightness, clean APK
  3,144,766 bytes, versionName `0.37.1`):** installed on the disposable Android 14 / API 34
  emulator and the MatePad Mini (Android 12 / API 31) with `adb install -r`. **Emulator (landscape
  dark 2560x1600):** reworked panel opened top-right, narrower, more transparent and tightly
  padded, with four vertical sliders (Volume, Brightness, Reduce white point, Paper warmth); with
  `WRITE_SETTINGS` default the brightness slider was disabled at 76% (system value 193), the notice
  "Modify system settings is not allowed, so brightness cannot change yet." and **Allow brightness
  control** button appeared, tapping the slider changed nothing; opening the button's system page
  and allowing then returning rebuilt the panel with the slider enabled, taps changed brightness
  193→255→93 and drags changed 193→210→22 without scrolling the panel; restored 193/manual mode 0
  and `WRITE_SETTINGS` default; Settings → Permissions showed **Modify system settings** (Allow)
  next to **Display over other apps** with the brightness explanation. **Tablet (light portrait
  1600x2560 @380 dpi):** compact top-right translucent panel with 4-column tiles and active iNews
  media card (artwork, truncated title, "Official iNews", Previous/Pause/Next, 0:44→3:53 of 8:49;
  playback left untouched) rendered; with `WRITE_SETTINGS` default the brightness slider was
  disabled at 4% (`screen_brightness=11`), notice and **Allow brightness control** rendered, and
  the button opened `com.android.settings/.Settings$AppWriteSettingsActivity`; after allowing and
  Back the panel rebuilt with the slider enabled and a drag from the thumb changed
  `screen_brightness` 11→127 (4%→50%, manual mode 0); tablet state restored (`screen_brightness=11`,
  mode 0, `WRITE_SETTINGS` default, `SYSTEM_ALERT_WINDOW` default, volume 8, night mode no,
  rotation 0, `screen_comfort.xml` 0/0/false, daltonizer off, Huawei Home still default HOME);
  no MiniPad crash. Not verified: automatic-brightness initial state, media transport/seek taps,
  tablet dark/landscape reworked appearance, and resource impact.
- **Compact Quick Controls polish verification (2027-01-01, emulator + tablet):** builds
  3,147,638 (18:23, flat modules/no elevation/wrap height/scroll-aware swipe-up close),
  3,147,718 (18:28, 360 dp max width, 10 dp padding, 6 dp flat-glass card side inset, shorter
  spacing ~83 dp icon centers / ~45 dp icon gap) and 3,147,550 (18:31, Wi-Fi subtitles
  "On · hold"/"Off · hold" and Timer "Clock timers") were built clean and installed with
  `adb install -r` on the emulator and MatePad Mini. **Emulator (Android 14 / API 34, dark
  landscape):** 18:23 build showed no card boxes and no inner rectangle after removing sheet
  elevation; scrolling content stayed open, outside tap and header-area swipe-up closed; 18:31
  build showed the narrower sheet with untruncated "On · hold" and outside tap closed; restored
  brightness 193/mode 0, `WRITE_SETTINGS` default and volume 12/15. **Tablet (Android 12 / API
  31, light portrait):** 18:23 build showed a clean fitted sheet with no boxes/rectangle, Volume
  reveal/collapse (`[640,797][1407,840]`), Brightness reveal, outside-tap and swipe-up close; 18:28
  build displayed the 360 dp panel (328 dp content, ~83 dp icon centers) and exposed truncated
  Wi-Fi/Timer subtitles; 18:31 build installed successfully but its final tablet screenshot check
  was not completed because another app was in the foreground. The 19:10 build removed the
  Quick Controls bottom explanatory note and its string; emulator dark landscape and tablet light
  portrait screenshots after scrolling to the end showed the sheet ending cleanly after Quick
  actions, untruncated "On · hold"/"Clock timers", and no crash. No MiniPad crash in logcat;
  Huawei Home remained default HOME. Observed edge values left as found: tablet brightness 4/
  mode 0 (15 at start, changed during the round), `WRITE_SETTINGS` allow, volume 4/15, comfort
  0/0/ebook false; emulator restored to 193/mode 0, `WRITE_SETTINGS` default, volume 12/15.
- **Pending verification:** Screen comfort/Ebook non-English strings, process-death/reboot
  reattachment and the Ebook-stays-on-if-process-killed case, permission revocation while active,
  tablet light/landscape appearance, and memory/CPU/frame/battery impact; brightness slider
  automatic-brightness initial state, HarmonyOS-specific curves/max values, non-English strings and
  resource impact; Quick Controls media transport/seek tap interactions, tablet hold shortcuts
  beyond Wi-Fi, tablet dark/landscape reworked appearance; folder-window glass, frame timing and
  memory on the physical MatePad Mini; Screen Time denied/revoked and return-refresh paths plus
  aggregation accuracy/performance on the tablet; Bold icon style on the tablet's home/Quick
  Controls and light/landscape appearance (emulator verified); Screen Time quarter grid lines in
  tablet light/landscape (emulator verified); Settings hero-card frame-time/memory impact and new
  strings beyond English locales; dock drag/reorder and multi-page dock paging inside the drawer;
  two-widget hosting lifecycle/rotation/resize; split-screen/multi-window; hardware keyboard;
  stylus; system gesture navigation; release APK size <= 3 MB relaxed goal (clean debug APK is
  4,557,736 bytes after bundling the official HMS Health Kit library, 2027-01-02; a release build
  was not produced); glass clock card remaining
  tablet checks (compact resize, date-only, light/landscape, resource impact); active-session Screen share
  resource use and Android 13+/14+ paths; Health page on-device 20 s timeout path (force-stopped
  Zepp returned an immediate empty result), Health widget tablet landscape/1×1 resize/long-press
  menu/error states, final clean APK device install, non-English strings and resource impact
  (real-Zepp physical read including body, widget, background read, Refresh, source launches and
  force-stopped graceful error verified 2027-01-02; missing-app and stub-receiver paths verified
  on emulator); and the full
  performance, frame-timing, startup, memory,
  and battery comparison against Huawei Home.

## Referensi inspirasi iPadOS (arah, bukan aset)

Tujuh screenshot UI iPadOS yang dibagikan sebelumnya dipakai sebagai **inspirasi arah visual dan
interaksi**, bukan file yang disalin, di-commit, atau dibundel ke APK. Pemetaannya:

| Referensi inspirasi | Arah MiniPad |
|---|---|
| Home dengan clock/weather/widget stack | Kartu widget native/Now offline dengan penataan rapi; tanpa feed cuaca online |
| App Library berkategori | Polish drawer/tab/folder yang sudah ada agar lebih mudah dikelompokkan |
| Sidebar Settings + kartu terkelompok | Two-pane Settings sudah ada; penyempurnaan sidebar/kartu berikutnya |
| Control Center | **MiniPad Quick Controls (M1, selesai):** panel lokal glass statis yang dibuka swipe-down di latar home, hanya berisi kontrol nyata (media via notification access, volume, flashlight, tombol ke halaman Settings Wi-Fi/Bluetooth/Display); top edge tetap HarmonyOS; bukan pengganti SystemUI dan tanpa toggle palsu |
| Stage Manager / multitasking | **Batasan jujur:** floating multi-window/Stage Manager sejati tidak bisa dibuat launcher tanpa overlay/Accessibility/privileged access (terlarang); M5 hanya polish layar Overview/multi-halaman + pintasan/panduan split-screen multi-window HarmonyOS yang nyata dan terverifikasi |
| iPadOS 26 glass dock | Polish dock/surface glass statis; tanpa live blur/animasi wallpaper |
| Home sparse dengan widget | Penataan spacing/kartu widget native dalam batas dua widget |

## Next targets (in priority order)

The iPadOS reference screenshots were used as **direction only**; no Apple artwork, code, fonts, or
assets may be copied. All items below reuse the existing native Android/Vulcan architecture. Any
permission or network use requires a concrete documented feature need, user-facing explanation,
opt-in where applicable, and `docs/PERMISSIONS.md` update; services, live blur, or runtime
dependencies without documented need remain out of scope.

### P1 — Acceptance gates before more visual work

0. **Screen share device gate (done for Android 12 / API 31, 2026-12-26):** installed the
   working-tree APK and verified consent prompt, foreground notification, tokenized viewer/stream
   over local HTTP, MJPEG frames in portrait and landscape, max-2-viewer limit, clipboard both
   directions via Settings Send, Stop from Settings and from the notification, service/notification
   removal, closed port, and unchanged default HOME/prefs/7-app dock. Remaining before release:
   measure active-session memory/CPU/battery, cover Android 13+ notification permission and
   Android 14+ FGS type runtime paths on such devices, exercise system-initiated capture
   revocation, and confirm interactive playback/buttons in a real desktop browser GUI.
0b. **Screen Time device gate (core flow done on the MatePad Mini, Android 12 / API 31,
   2026-12-31):** installed the working-tree APK and verified left-swipe opening on the single
   home page, granted local Today/7-day totals and two-column per-app rows, hourly stacked chart
   + legend fallback, portrait/landscape, light/dark, swipe-right/Back close, and no crashes.
   Remaining before release: verify the Usage access denied/revoked state and Settings link,
   return-from-Settings refresh, aggregation accuracy against Android's usage data, populated
   category mapping, and open/resume memory/CPU cost.
1. Verify native widget hosting with **two lightweight widgets** across rotation, resize, provider
   update, launcher restart, and Home re-entry; confirm no lifecycle leaks or orphaned widget views.
2. Run the controlled comparison against Huawei Home under the protocol in
   [`performance/minipad-results.md`](performance/minipad-results.md): reboot before runs, three trials
   per configuration, matched brightness/refresh/wallpaper/apps, and record raw output.
3. Hit or explicitly document deviations from the budgets: settled idle PSS <= 30 MB, two-widget PSS
   <= 45 MB, Settings incremental PSS <= 25 MB, release APK target <= 3 MB, no idle CPU/battery
   regression, no jank regression on drawer open/scroll, folder open, or rotation.
4. Build and document a release APK only after the checks above pass, with install/rollback steps
   still valid.

### P2 — Ordered milestones (2026-12-31 request)

Urutan kerja dipilih agar perubahan kecil, bisa direview, dan tidak mengorbankan performa; setiap
milestone menunggu gate P1 di atas bila menyentuh area yang diukur. Referensi iPadOS hanya arah
visual, bukan aset yang disalin.

1. **M1 — MiniPad Quick Controls (implemented and verified 2026-12-31):** panel lokal swipe-down
   dari home dengan kontrol nyata saja (media lewat notification access yang sudah ada, volume,
   flashlight, tombol ke Settings Wi-Fi/Bluetooth/Display). Default `g_swipeDown=quickcontrols`,
   aksi tetap bisa di-remap, top edge tetap HarmonyOS. Detail verifikasi emulator + fisik ada di
   tabel kondisi saat ini dan `docs/device/HARMONYOS-43-BASELINE.md`. Sisa: uji kontrol media saat
   ada sesi aktif dan cek tablet light/landscape.
2. **M2 — Settings option to switch icon sets (implemented and verified 2026-12-31):** pilihan
   **MiniPad icon style** di Settings → Look & feel mengganti set simbol UI MiniPad antara gaya
   **Outline** (default, garis tipis original) dan **Bold** (garis lebih tebal dan dot lebih
   besar), keduanya digambar original dari `icons/Symbols.kt` lewat `icons/SymbolStyle.kt` tanpa
   aset Apple/SF Symbols atau paket ikon pihak ketiga. Tidak menambah permission dan tidak
   mengubah `IconPack`/`ThemedIcons` untuk ikon aplikasi. Sudah sinkron dengan `model/Looks.kt`,
   `docs/schema/vulcan-backup-2.json`, `SymbolStyleTest`, dan dokumentasi; tanpa library baru.
   Detail verifikasi emulator + fisik ada di tabel dan `docs/device/HARMONYOS-43-BASELINE.md`.
   Sisa: cek visual Bold di home/Quick Controls dan light/landscape pada tablet.
3. **M3 — Home screen polish (in progress; first step implemented 2027-01-01):** langkah pertama
   yang selesai adalah kartu clock/date/status glass statis untuk item clock di MiniPad Glass
   (`home/Glance.kt`, `ClockCardTest`), terverifikasi di emulator dan sebagian di tablet (detail
   di tabel); sisa M3: penataan grid/spacing tablet, polish dock/search pill/folder glass statis,
   dan penyempurnaan App Library-style drawer/tabs/folders/frequent row agar browsable dan cepat
   dicari; tanpa database, permission baru, live blur, atau animasi saat home tersembunyi. Jika
   kartu cuaca online dipertimbangkan, hanya setelah sumber data, privasi, justifikasi `INTERNET`,
   dan persetujuan owner didokumentasikan; tetap batasi dua widget untuk uji performa. Referensi
   gambar home screen baru yang dibagikan owner belum diimplementasikan sampai lingkupnya
   dikonfirmasi.
4. **M4 — Settings polish (redesign macOS-inspired selesai 2026-12-31):** layout dua-pane dan
   single-pane kini memakai header profil (avatar gradien inisial orisinal, nama profil Android,
   subjudul Huawei Account sebagai hand-off ke Huawei ID), pencarian pill, baris terpilih biru,
   kartu hero di kanan/root, bar kembali ringkas untuk halaman anak, dan chevron pada baris
   navigasi/nilai. Terverifikasi di emulator (gelap/terang, wide/narrow) dan tablet (gelap/terang,
   portrait/landscape). Sisa polish: cakupan lokalisasi string baru dan pengukuran frame-time/memori
   kartu hero; pertahankan pemisahan jelas antara preferensi launcher dengan tautan Settings sistem.
5. **M5 — Multi-screen / Overview & Now polish (dengan batasan OS):** polish layar Overview
   (preview halaman, penanda halaman, aksi cepat) dan kartu Now/Frequently used/Screen Time.
   **Tidak mungkin** membuat Stage Manager/floating multi-window sejati dari launcher tanpa
   layanan overlay, Accessibility, atau akses privileged — semuanya di luar cakupan. Yang boleh:
   membantu pengguna membuka fitur split-screen/multi-window HarmonyOS yang nyata hanya jika
   jalurnya terverifikasi di tablet, plus panduan manual yang jujur; jangan tampilkan kontrol
   palsu atau mengklaim mengubah window manager.
6. **Permintaan 2027-01-01 — Screen comfort + Ebook greyscale (implemented, emulator- and physically verified):**
   integrasi kode layar redup/hangat dari utilitas LumenMini milik owner ke kartu **Screen
   comfort** di MiniPad Quick Controls, plus preset **Minimum nits** dan **Ebook greyscale**
   (hardware monochrome Android). Lokal di proses launcher, overlay touch-through dengan batas
   opasitas Android 12+, tanpa service/notifikasi/polling/sensor/background work, tanpa library
   baru; permission opsional `SYSTEM_ALERT_WINDOW` dan grant ADB `WRITE_SECURE_SETTINGS` yang
   sudah ada untuk Hide clock didokumentasikan di `docs/PERMISSIONS.md`. Terverifikasi di
   emulator Android 14 / API 34 dan di MatePad Mini fisik (Android 12 / API 31, dark portrait,
   2027-01-01); string non-Inggris, perilaku process-death/reboot, dan pengukuran resource masih
   pending.

### Out of scope (do not implement)

- **Control Center replacement** (reference screenshot): the top-edge notification/Control Center
  belongs to HarmonyOS SystemUI and stays untouched. MiniPad Quick Controls (M1) is only a local
  launcher panel using real controls and links to real Android Settings; it must not fake system
  toggles, disable the system panel, or request privileged permissions.
- **Stage Manager / floating window manager** (reference screenshot): belongs to the OS/window
  manager. A launcher cannot create true floating multi-windows without overlay services,
  Accessibility access, or privileged/system APIs; all are prohibited. Do not add them to imitate
  it; any future shortcut/guidance may only point to real HarmonyOS multi-window/split-screen
  features verified on-device.
- Lock screen, notification shade, recents, or system Settings replacement.
- Online weather/news/remote feeds by default; any such feature must be opt-in, documented with
  its data source/privacy note, and must not break the offline default. Analytics, ads, telemetry,
  and personal-data collection remain forbidden.
- Apple proprietary assets, SF Pro, Apple icons/wallpapers, or copied iOS screenshots as shipped
  assets; fake toggles that do not change real system state.
- Always-on overlays, foreground/background services, polling loops, live blur, live wallpaper, or
  animation when the launcher is not visible.

### On hold — future owner requests (recorded, not implemented)

- None currently. The 2026-12-25 request for an iPad–Mac-style screen mirroring view and clipboard
  sharing was implemented as opt-in local Wi-Fi Screen share and verified on the Android 12 tablet
  on 2026-12-26 (see the current condition above and `docs/device/HARMONYOS-43-BASELINE.md`);
  Android 13+/14+ runtime paths, interactive desktop-browser GUI playback, system revocation, and
  active-session resource measurements remain open as documented. Any further network or
  background feature still needs its own justification, opt-in, and docs update.

## Milestone definition of done for the next release candidate

- `./tools/format.sh` and `./tools/check.sh` pass; no unjustified/undocumented permission or new
  dependency appears in the manifest/build files.
- Local Screen share consent, same-network viewing, clipboard exchange, rotation, Stop from
  Settings/notification, and after-stop cleanup are verified on the MatePad Mini (Android 12,
  2026-12-26); remaining limitations (Android 13+/14+ runtime paths, system revocation, desktop
  browser GUI playback, active-session resource use) are explicitly documented before release.
- Two-widget lifecycle and rotation are verified on the MatePad Mini.
- The three-trial performance/battery comparison is recorded with real raw numbers in
  `docs/performance/`, and any missed budget is documented rather than claimed as met.
- Portrait and landscape behavior for every UI change is verified; Huawei Home rollback remains
  one tap away.
- `docs/UPSTREAM.md`, `docs/INSTALL-HARMONYOS.md`, `docs/ASSET-LICENSES.md`, `docs/PERMISSIONS.md`,
  `docs/device/HARMONYOS-43-BASELINE.md`, and performance docs are updated to match the shipped
  build.
