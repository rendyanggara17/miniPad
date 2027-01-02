# HarmonyOS 4.3 device baseline — Huawei MatePad Mini

Sanitized device facts collected over ADB on 2026-12-25. No serial numbers, account IDs, or other
personal identifiers are recorded here.

## Device and firmware

| Fact | Value | Source |
|---|---|---|
| Manufacturer | HUAWEI | `getprop ro.product.manufacturer` |
| Model / product | MLR-W09 | `getprop ro.product.model` |
| Device | HWMLR | `getprop ro.product.device` |
| Build display ID | `MLR-W09 4.3.0.118(C301E3R1P2)` | `getprop ro.build.display.id` |
| HarmonyOS | 4.3.0 | `getprop hw_sc.build.platform.version` |
| EMUI | EmotionUI_15.0.0 | `getprop ro.build.version.emui` |
| Android version | 12 | `getprop ro.build.version.release` |
| Android SDK / API | 31 | `getprop ro.build.version.sdk` |
| Security patch | 2021-10-05 | `getprop ro.build.version.security_patch` |
| CPU ABI | arm64-v8a | `getprop ro.product.cpu.abi` |
| RAM | 12,096,280 kB (~11.5 GiB) | `/proc/meminfo` |

## Display

| Fact | Value | Source |
|---|---|---|
| Physical size | 1600 x 2560 px | `wm size` |
| Density | 380 dpi | `wm density` |
| Approx. dp (portrait) | ~674 x 1078 dp | computed from size/density |
| Supported refresh rates | 60, 90, 120 Hz | `dumpsys display` |
| Active display mode during audit | 90 Hz (`mActiveSfDisplayMode`) | `dumpsys display` |
| Default/base mode | 60 Hz (`baseModeId=1`, primary range 0–60) | `dumpsys display` |
| `peak_refresh_rate` / `min_refresh_rate` | `null` / `null` | `settings get system` |
| Cutout | none reported (`DisplayCutout` insets all 0) | `dumpsys window displays` |
| Rotation during audit | `ROTATION_0` (portrait), auto-rotate off | `dumpsys window displays`, settings |
| Brightness during audit | 4 (manual mode) | `settings get system` |
| Battery during audit | 4 %, charging | `dumpsys battery` |

## Current HOME setup

| Fact | Value |
|---|---|
| Default HOME | `com.huawei.android.launcher/.unihome.UniHomeLauncher` |
| Huawei Home version | 14.5.0.670 (versionCode 140500670, minSdk 30, targetSdk 34) |
| User setup complete | 1 |
| Device provisioned | 1 |
| HOME activities installed | Huawei Home, Kids Corner (`com.huawei.kidsmode/.HomeActivity`), FallbackHome (`com.android.settings/.FallbackHome`) |
| Foreground after audit | Huawei Home restored with HOME key |

## Default-launcher selection

`android.settings.HOME_SETTINGS` resolves to
`com.android.permissioncontroller/.role.ui.HomeSettingsActivity`. Opening it on the tablet showed a
**Default home app** screen with the choices **Huawei Home** and **Kids Corner** (no third-party
launcher was installed at audit time). The role-based default-home picker is therefore present and
functional; after MiniPad was installed, MiniPad appeared as a choice and was selected (see
"Current HOME setup on MiniPad" below).

Rollback path: keep Huawei Home installed and enabled at all times, and switch back from this same
**Default home app** screen (or `adb shell cmd role add-role-holder android.app.role.HOME
com.huawei.android.launcher` only if the UI path is unavailable). Never disable or uninstall Huawei
Home or SystemUI.

## Compatibility notes and limitations

- Target device runs Android 12 (API 31) under HarmonyOS 4.3.0.118; upstream compiles/targets SDK 36
  with minSdk 26, so install and runtime behaviour on API 31 must be verified on this tablet.
- Security patch level reports 2021-10-05; this is recorded as reported and does not imply a missing
  HarmonyOS update.
- The tablet was at 4 % battery (charging) during the audit. Charge it before installation,
  performance runs, or battery tests; measurements taken now are not representative.
- Screen was in portrait (`ROTATION_0`) with auto-rotate off and brightness at 4 during the audit.
- No wireless ADB / mDNS services were used; connection is over USB. The tablet first appeared to
  macOS as a USB device without an ADB interface until USB debugging / file transfer mode was enabled.
- `cmd role get-role-holders android.app.role.HOME` is not supported by this HarmonyOS build
  (`Unknown command`); `cmd package resolve-activity --brief -a android.intent.action.MAIN -c
  android.intent.category.HOME` does report the active HOME activity.

## Runtime verification on MiniPad (2026-12-25)

- `./tools/format.sh` and `./tools/check.sh` pass (formatting, unit tests, debug and androidTest
  builds). Latest installed build on the device during this record is the working-tree debug APK
  (versionName `0.37.1`) with the dock and gesture-default changes.
- `adb install -r` succeeded after the package installer's **CONTINUE** and AppGallery's local
  risk-check **INSTALL** prompts.
- MiniPad was selected as the default HOME: `cmd package resolve-activity --brief -a
  android.intent.action.MAIN -c android.intent.category.HOME` reports
  `dev.vulcanlauncher/.MainActivity` with `isDefault=true`. Huawei Home remains installed and
  enabled for rollback.

### Current HOME setup on MiniPad

| Fact | Value (verified at doc update) |
|---|---|
| Default HOME | `dev.vulcanlauncher/.MainActivity` (`isDefault=true`) |
| MiniPad package | `dev.vulcanlauncher`, versionName `0.37.1`, debug build |
| Huawei Home package | `com.huawei.android.launcher` still installed |
| Display override | none; physical size 1600x2560 (`wm size`) |
| Orientation / theme / battery | portrait (`user_rotation=0`), night mode on, ~35% charging so far |
| Launcher prefs | device `shared_prefs/looks.xml` stores `defaultsDock7=on`, `dockCols=7`, `lockLayout=off`, `minipadHuaweiShortcut=on`; no stored `g_swipe*` keys, so the code gesture defaults apply. Re-checked on reconnect 2026-12-26: `shared_prefs/layout.xml` has 1 page and 7 dock items (Contacts, Maps, ChatGPT, Photos, Notepad, Brave, Music, at page -1 x=0..6), which were preserved untouched during the local Screen share verification |

- Verified manually on device (on the installed build before the 2026-12-31 gesture default change):
  portrait and landscape (`user_rotation` 0/1), light and dark system (`cmd uimode night no/yes`),
  home with MiniPad Glass backdrop, compact bottom dock and search pill, horizontal swipe left
  opening the drawer from the right edge (including partial-pull spring-back),
  swipe right opening the Now page with the locally counted "Frequently used" card, swipe up from
  the home background opening the App Library-style drawer, and swipe down on the home background
  opening the search drawer with "Search apps" focused and the keyboard shown. Swipe down from the
  top system strip opens HarmonyOS notification/Control Center; that system gesture area is not
  intercepted. After installing the fixed build on 2026-12-26, saving a Dock apps edit changed
  `layout.xml` to 6 apps (Contacts, Maps, ChatGPT, Photos, Notepad, Brave), confirming the caller
  fix removes unchosen old dock apps; on the later reconnect the device layout had 7 dock apps
  (Contacts, Maps, ChatGPT, Photos, Notepad, Brave, Music), left untouched during the Screen share
  tests. Launcher Settings two-pane and rotation state restore verified; tap on the search
  pill opens the drawer with the "Search apps" field focused.
- App drawer and Now page gestures were checked in portrait and landscape after installing the build
  containing the iPadOS-style gesture defaults. In the MiniPad Glass drawer, horizontal paging
  (swipe left/right, page dots in portrait and landscape, vertical swipe not scrolling) and search
  results were verified after commit `30aff13`.
- Narrow Settings layout tested with temporary `wm size 700x1600`, then reset with `wm size reset`
  back to 1600x2560.
- The APK manifest at that time had no `INTERNET` permission (verified with `aapt2 dump permissions`; this was the build installed before the local Screen share work).
- Still unverified on device: widget hosting lifecycle/rotation with two widgets,
  split-screen/multi-window, hardware keyboard, stylus, system gesture navigation, and the full
  performance/battery protocol (see `docs/performance/minipad-results.md` and `docs/ROADMAP.md` for
  the next-target checklist).

## Later build check (2026-12-25, commit `43bdd42`)

- `./tools/format.sh` and `./tools/check.sh` pass for commit `43bdd42` (home dock moved into the
  app drawer with unit tests for dock eligibility and visibility rules); debug APK and androidTest
  APK build successfully.
- The build was **not installed** during this update: `adb devices -l` reported the connected tablet
  as `unauthorized`, so no device state was changed and the latest installed build remains `30aff13`.
- Pending on device after re-authorizing USB debugging: install `43bdd42`, verify the dock appears
  inside the MiniPad Glass drawer in portrait and landscape (above the drawer search bar, without
  overlapping pages or blocking paging), hides while search/keyboard is active, dock taps/menus/
  drags and horizontal dock pages work inside the drawer, closing or rotating restores it on home,
  and both Huawei Home rollback and the prior features remain unaffected.


## Device re-check and visual verification (2026-12-25, commit `39fe4ca`)

- `adb devices -l` showed the tablet authorized again; installs used only the tested device, without
  touching Huawei Home or SystemUI packages.
- `./tools/format.sh` and `./tools/check.sh` passed; debug APK (`versionName 0.37.1`, 3.5 MB) from
  `39fe4ca` was installed with `adb install -r` after the same package-installer CONTINUE and
  AppGallery local risk-check prompts. `lastUpdateTime` confirmed the update.
- MiniPad remained default HOME (`dev.vulcanlauncher/.MainActivity`, `isDefault=true`). Device was
  back at physical 1600x2560, portrait `user_rotation=0`, night mode on, battery about 41% charging
  after tests.
- Verified manually in portrait and landscape: compact centred search pill above the separate glass
  dock capsule; tapping the pill opened the drawer with "Search apps" focused; search/keyboard hid
  the drawer dock; closing the keyboard/drawer restored home; horizontal swipe left past the last
  page opened the drawer, whose dock appeared above the drawer search bar with the home search pill
  hidden; tapping a dock icon in the drawer launched Contacts; rotation restored the dock to home.
- Verified the **Huawei Home** shortcut tile: tapping it opened
  `com.android.permissioncontroller/.role.ui.DefaultAppActivity` titled "Default home app" listing
  **Huawei Home**, **Kids Corner**, and **MiniPad** (MiniPad selected). Back returned to MiniPad
  without changing the default HOME.
- Still pending on device: dock drag/reorder and multi-page paging inside the embedded drawer dock,
  two-widget lifecycle/rotation/resize, split-screen/multi-window, hardware keyboard, stylus, system
  gesture navigation, and the controlled three-trial performance/memory/frame/battery comparison.


## Local Screen share verified on device (2026-12-26, Android 12 / API 31)

- `adb devices -l` showed the tablet authorized (HUAWEI MLR-W09, HarmonyOS 4.3.0.118, Android 12 /
  API 31, 1600x2560 at 380 dpi). The working-tree debug APK (versionName `0.37.1`, 3.4 MiB) was
  installed with `adb install -r` (succeeded; `lastUpdateTime` confirmed 2026-12-26 13:06 local
  time).
- `./tools/format.sh` and `./tools/check.sh` pass (formatting, unit tests including
  `ScreenShareServerTest`, debug and androidTest builds). `aapt2 dump permissions` lists
  `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`
  in addition to the earlier permissions; the manifest declares
  `dev.vulcanlauncher.share.ScreenShareService` with `android:exported="false"` and
  `android:foregroundServiceType="mediaProjection"`.
- Device state after tests: MiniPad remains default HOME (`dev.vulcanlauncher/.MainActivity`,
  `isDefault=true`); Huawei Home (`com.huawei.android.launcher`) remains installed and enabled;
  `looks.xml` still stores `defaultsDock7=on`, `dockCols=7`, `lockLayout=off`,
  `minipadHuaweiShortcut=on` with no stored `g_swipe*` keys; `layout.xml` still has 1 page and 7
  dock apps (Contacts, Maps, ChatGPT, Photos, Notepad, Brave, Music) untouched. Rotation test
  settings were restored (`accelerometer_rotation=0`, `user_rotation=0`; `wm size` physical
  1600x2560).
- Settings → Screen share consent: reached from the in-app Settings UI (Settings activity is
  unexported by design). Tapping **Start local screen share** opened Android's system consent
  dialog "Allow MiniPad to record/project the screen?" with DENY / ALLOW. Tapping ALLOW started
  `dev.vulcanlauncher/.share.ScreenShareService` as a foreground service (`isForeground=true`,
  foregroundId 4201, notification channel `minipad_screen_share`) with an ongoing "MiniPad screen
  sharing" notification showing the current local URL and a **STOP SHARING** action. Each session
  received a different ephemeral port and random token.
- Viewer and stream: from the paired Mac over the local network, HTTP GET of the tokenized viewer
  URL returned 200, and the tokenized `stream` endpoint produced continuous MJPEG frames with
  `image/jpeg` parts (about 80-85 KiB per sampled frame; 800x1280 JPEGs from the 1600x2560 portrait
  display, downscaled to max 1280 px). With two concurrent stream connections open, a third
  stream request returned `503 Service Unavailable` ("Too many viewers"), while both existing
  streams received frames.
- Clipboard: a browser POST of `CLIP-TEST-12345` to `/clipboard` appeared in Settings as
  "Clipboard from browser" and updated the tablet clipboard; tapping Settings **Send** read the
  tablet clipboard and published it, after which browser GET `/clipboard` returned
  `CLIP-TEST-12345`.
- Rotation while sharing: temporary `wm user-rotation lock 1` during an active session changed
  captured frames to 1280x800; restoring `wm user-rotation lock 0` returned frames to 800x1280
  without a service crash or logcat exception.
- Stop cleanup: tapping Settings **Stop sharing** ended the service and removed the active
  notification (0 `ServiceRecord`, 0 `NotificationRecord` for `dev.vulcanlauncher`), the viewer URL
  was refused, and Settings returned to the idle Start button. A second session stopped from the
  notification's **STOP SHARING** action likewise left 0 service records and 0 active
  notifications, with the URL refusing connections. No MiniPad `FATAL EXCEPTION` was logged
  during these tests.
- Not verified in this run / limitations: the target tablet runs Android 12 (API 31), so Android
  13+ runtime `POST_NOTIFICATIONS` prompt and Android 14+ foreground-service type behavior remain
  untested on this device; active-session memory/CPU/battery were not benchmarked; viewer-page
  rendering and clipboard buttons were exercised through HTTP requests (curl) from the Mac rather
  than a desktop browser GUI; system-initiated capture revocation was not exercised. Stream
  capture is gated to connected viewers in code, but attach/detach gating was not separately
  instrumented on device. Local HTTP/MJPEG and clipboard traffic is unencrypted; use trusted Wi-Fi
  and don't share the per-session link.

## Installed build — Screen Time / App Analytics + glass (2026-12-31, clean install on tablet)

- The 2026-12-31 working-tree debug APK (`versionName 0.37.1`, 3.5 MiB / 3,691,330 bytes) adds the
  local Screen Time panel (`home/Analytics.kt`, `analytics/UsageStats.kt`,
  `analytics/UsageReader.kt`), the remappable `analytics` action with the `chart` symbol, the
  default `g_swipeLeft=analytics`, the optional `PACKAGE_USAGE_STATS` special app-op, and the
  original static liquid-glass drawing (`ui/Glass.kt`). Manifest permissions were verified with
  `aapt2 dump permissions`: the four local Screen share permissions plus `PACKAGE_USAGE_STATS`.
- Install: the old installed build was signed with a different debug certificate, so
  `adb install -r` failed with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. The owner approved a clean
  reinstall without backup; the old package was uninstalled and this working-tree APK installed
  (subsequent `adb install -r` updates succeeded with the new certificate). MiniPad was launched
  explicitly with `am start -W -n dev.vulcanlauncher/.MainActivity`; the system default HOME
  remained **Huawei Home** (`com.huawei.android.launcher/.unihome.UniHomeLauncher`, `isDefault=true`),
  which stays installed and enabled for rollback.
- Fresh install / Welcome: `Get started` → `Start fresh` → `Make it yours` (MiniPad Glass, Follow
  phone / dark, Grid) → `Continue` produced a fresh home (dark, Lagoon backdrop, glass search pill
  and dock capsule, long-press glass menu) with 1 page and a 7-app dock resolved from generic roles:
  Contacts, GBox, Aloha, Photos, Calendar, Camera, Files (home tiles: Email, Settings, Huawei Home
  shortcut). Fresh `looks.xml` stores `minipadHuaweiShortcut=on`, `defaultsDock7=on` and
  default-layout flags with no stored `g_swipe*` or `dockCols` keys (code defaults apply);
  `layout.xml` holds 1 page. Old prefs/layout were removed by the approved clean reinstall.
- Screen Time (iOS-style redesign) on the tablet, Android 12 / API 31, 1600x2560 @ 380 dpi: Usage
  access was enabled on-device (`appops get dev.vulcanlauncher GET_USAGE_STATS` → `allow`). Swipe
  left past the single home page opened the panel from the right edge. Verified in dark and light
  mode, portrait and landscape (2560x1600): default **Today** tab shows the day total (e.g.
  `1h 43m`), a 24-hour stacked bar chart with dotted grid lines, right-side axis labels and
  00/06/12/18 labels, a legend, and two apps per row with icon/name/today duration sorted by
  today's time. Because HarmonyOS apps leave `ApplicationInfo.category` undefined, the chart and
  legend truthfully fell back to the top-4 apps today plus Other (e.g. Facebook, Threads, Bitget,
  AppGallery, Other). The **7 Days** toggle showed weekly total (`32h 16m`), today, daily average,
  the 7-day bar chart, and two-column weekly app rows (e.g. Facebook, Threads, Nexora, Brave).
  Swipe-right and Back closed the panel; logcat showed no MiniPad crash. Not verified on the
  tablet in this run: Usage access denied/revoked explanation + Settings link, return-from-Settings
  refresh (both emulator-verified), category mapping with populated `ApplicationInfo.category`,
  aggregation accuracy against Android's own usage figures, and memory/CPU cost.
- Static liquid glass on the tablet: dark-mode fresh home search pill and dock capsule, glass
  drawer sheet/search bar, long-press menu card/arrow with glass, Now panel, and Screen Time
  panel/cards were visually verified; Screen Time was also checked in light mode and landscape.
  Swipe-down on the home background opened search with "Search apps" focused and the keyboard
  shown. Folder-window glass, frame pacing, and memory impact remain unverified on the tablet.
- Emulator checks (Android 14 / API 34, `emulator-5554`, 1600x2560 @ 380 dpi) remain the evidence
  for: Screen Time denied explanation opening `Settings$UsageAccessSettingsActivity`, grant via
  `appops set dev.vulcanlauncher GET_USAGE_STATS allow` then Back refresh, portrait/landscape and
  light/dark, `HomeStateCheck` ANALYTICS open/rebuild/Back cases, and all glass surfaces including
  folder windows (`HomeStateCheck` FOLDER/OVERVIEW/RESIZE/NOW/ANALYTICS/QUICK/MENU/rebuild passed).
- MiniPad Quick Controls (2026-12-31, emulator Android 14 / API 34 and physical MatePad Mini
  Android 12 / API 31): after `adb install -r` of the working-tree build (3,703,165 bytes), swipe
  down on the home background opened the glass Quick Controls panel (dark portrait on tablet).
  On the emulator (light portrait + dark landscape) the volume slider moved `STREAM_MUSIC` from
  5 to 11, the Wi-Fi, Bluetooth and Display tiles opened the real Settings activities, the
  access-off prompt showed and after granting notification access the panel showed "Nothing is
  playing", and Back/close returned home. On the MatePad Mini volume moved `STREAM_MUSIC` 4→14
  and was restored to 4; the Flashlight tile turned the real torch On then Off with the tile
  following; Wi-Fi/Bluetooth/Display opened `.Settings$WifiSettingsActivity`,
  `.Settings$BluetoothSettingsActivity`, `.Settings$DisplaySettingsActivity`; the notification
  access row opened `.Settings$NotificationAccessSettingsActivity` and Back returned to the still
  open panel; X and Back closed to home; logcat showed no MiniPad crash; volume/torch were
  restored and shared prefs still stored no `g_swipe*` keys. The earlier fresh-install search
  swipe-down observation below is now superseded by the new `g_swipeDown=quickcontrols` default;
  search remains via the home search pill, drawer search, or remapping. Not yet verified on the
  tablet: active media playback controls (notification access is off there), light/landscape
  Quick Controls, and the top-edge HarmonyOS strip after this change (code path unchanged).
- MiniPad icon style M2 + Screen Time quarter grid (2026-12-31, emulator Android 14 / API 34 and
  physical MatePad Mini Android 12 / API 31): after `adb install -r` of the latest working-tree
  build (3,703,392 bytes), Settings → Look & feel → **MiniPad icon style** showed Outline/Bold
  previews; on the emulator selecting Bold persisted `iconStyle=bold` and redrew Settings sidebar,
  home gear tile and Quick Controls glyphs bolder, then switching back persisted `outline` and
  `HomeStateCheck` passed. On the tablet the sheet opened, Bold persisted `iconStyle=bold` with
  the Settings summary updated, and switching back persisted `iconStyle=outline` (restored); no
  MiniPad crash in logcat. Screen Time Today on the tablet (dark portrait, 60m axis) showed the new
  faint dotted lines at 15m and 45m alongside 0/30m/60m labels; the emulator (90m axis) showed the
  quarter levels at 0/25/50/75/100%. Tablet `looks.xml` now explicitly stores `iconStyle=outline`
  (same as the default); Huawei Home remains default HOME and layout/dock were untouched. Not yet
  visually verified on the tablet: Bold home/Quick Controls glyphs, light/landscape Bold, and
  light/landscape Screen Time quarter-grid lines.
- Huawei Account hand-off (2026-12-31, emulator Android 14 / API 34 and physical MatePad Mini
  Android 12 / API 31): installed the latest working-tree debug APK (3,703,843 bytes) with
  `adb install -r`. On the tablet (dark portrait, Settings two-pane) the new **Huawei Account**
  row appeared under SETTINGS; tapping it opened the signed-in Huawei ID account center in
  `com.huawei.hwid` (HUAWEI ID, Personal info, Account security, Payment and purchases, Cloud,
  Find Device, Privacy center, Help, Settings, LOG OUT), and Back returned to the still-open
  MiniPad Settings page with no MiniPad crash in logcat. On the emulator the row appeared in the
  wide sidebar and in the narrow single-pane list (`wm size 480x960`, landscape); without Huawei
  ID installed, tapping showed the "Huawei ID is not available on this device" toast and no
  crash (display override reset to 1600x2560 @ 380 dpi). No new permission, library, network
  call, or account data access was added. Huawei Home remains default HOME; tablet prefs/layout
  were unchanged (`iconStyle=outline`, no stored `g_swipe*`). Not yet visually verified on the
  tablet: light mode and landscape appearance.
- Settings layout redesign + Nexora Launcher label + photo avatar (2026-12-31, emulator Android 14 /
  API 34 and physical MatePad Mini Android 12 / API 31): installed the working-tree debug APK
  (3,718,893 bytes; `aapt2 dump badging` reports `application-label:'Nexora Launcher'`, package
  `dev.vulcanlauncher`). Emulator: wide dark/light Settings with pill search, profile header
  (circular photo avatar, "Owner", "Huawei Account"), vivid-blue selected row, hero card,
  thumbnail/swatch rows with chevrons; depth-2 Dock page with compact back bar + Dock hero;
  profile tap without Huawei ID showed "Huawei ID is not available on this device"; narrow
  single-pane (`wm size 480x800`, dark) showed the profile header; About dialog showed "Nexora
  Launcher" and MiniPad + Vulcan Launcher (MIT) attribution; display override reset. Tablet
  (`adb install -r` over the prior build): dark/light portrait and light landscape showed the
  photo avatar, hero card and chevrons; tapping the profile header opened the signed-in Huawei ID
  account center and Back returned to Settings; no MiniPad crash in logcat; Huawei Home stayed
  default HOME; `looks.xml` unchanged (`iconStyle=outline`, no stored `g_swipe*`); night mode
  `yes` and portrait `user_rotation=0` restored. New strings beyond English and hero-card
  performance/memory remain unverified.
- Device state after tests: Huawei Home default HOME; MiniPad foreground via explicit start;
  `user_rotation=0`, `accelerometer_rotation=0`, night mode `yes` restored; `GET_USAGE_STATS:
  allow`; `POST_NOTIFICATIONS` not granted; `looks.xml` stores `iconStyle=outline` (default
  restored after the M2 check).

## Screen comfort + Ebook greyscale emulator verification (2027-01-01, Android 14 / API 34)

The working-tree APK is `3,736,793` bytes (`versionName 0.37.1`) with `SYSTEM_ALERT_WINDOW` added
to the manifest (`aapt2 dump permissions` also confirms `WRITE_SECURE_SETTINGS`,
`PACKAGE_USAGE_STATS`, the four Screen share permissions, and no new service).
`./tools/format.sh` and `./tools/check.sh` pass (449 unit tests including `ScreenComfortTest`,
debug + androidTest builds). It was first verified on the disposable Android 14 / API 34 emulator
(`emulator-5554`, results below) and later updated over the MatePad Mini with `adb install -r` and
verified physically there (next section).

- `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk` succeeded; the
  emulator was 1600x2560 @ 380 dpi, landscape rotation 1, night mode yes.
- Swipe down on home opened Quick Controls; the new **Screen comfort** card after volume showed
  Reduce white point (0%), Paper warmth (0%), **Minimum nits** and **Ebook greyscale**.
- Initially `SYSTEM_ALERT_WINDOW` was default/not granted. Tapping **Allow display access**
  opened `com.android.settings/.spa.SpaActivity` on the Display over other apps page for Nexora
  Launcher; Back returned to the still-open Quick Controls panel. After `adb -s emulator-5554
  shell appops set dev.vulcanlauncher SYSTEM_ALERT_WINDOW allow` and Back, the panel refreshed,
  the permission warning/button was gone, and the card controls were active.
- **Minimum nits**: `shared_prefs/screen_comfort.xml` stored `dim_percent=85`,
  `warmth_percent=0`, `ebook_greyscale=false`; two `dev.vulcanlauncher` overlay windows were
  added alongside the activity; UI showed 85% / 0% and the highlighted preset.
- **Ebook greyscale without `WRITE_SECURE_SETTINGS`**: tapping it showed the **Setup needed**
  dialog with `adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS`;
  no settings/prefs changed.
- After `adb -s emulator-5554 shell pm grant dev.vulcanlauncher
  android.permission.WRITE_SECURE_SETTINGS`, tapping **Ebook greyscale** stored
  `dim_percent=85`, `warmth_percent=15`, `ebook_greyscale=true`; `settings get secure
  accessibility_display_daltonizer_enabled` → `1` and `accessibility_display_daltonizer` → `0`;
  the pill showed "Ebook greyscale: On" with content-desc "Ebook greyscale, On" and the screen
  appeared warm greyscale. Tapping it again restored `dim_percent=0`, `warmth_percent=0`,
  `ebook_greyscale=false` and daltonizer enabled `0`/mode `0`.
- Sliders moved to 40% dim / 15% warmth with overlay windows active; touches passed through to
  Quick Controls controls and its X close button, and the two overlay windows stayed active
  over Android Settings (`am start -a android.settings.SETTINGS`) before returning HOME. Both
  sliders returned to 0/0 removed the overlay windows (0 `dev.vulcanlauncher` overlay windows;
  only the activity remained).
- Settings → Permissions showed **Display over other apps** ("Screen dim and paper warmth in
  Quick Controls; off until you allow it") and the Screen comfort/Ebook note including the
  `WRITE_SECURE_SETTINGS` ADB command and the process-lifetime limitation.
- `adb -s emulator-5554 shell am instrument -w -e check homestate
  dev.vulcanlauncher.test/dev.vulcanlauncher.DeviceCheck` ended with `ALL HOME STATE CHECKS
  PASSED`; logcat crash buffer and `FATAL EXCEPTION` search showed no MiniPad crash.
- Emulator restoration: `appops set dev.vulcanlauncher SYSTEM_ALERT_WINDOW default`,
  `pm revoke dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS`,
  `screen_comfort.xml` zero/false, `accessibility_display_daltonizer_enabled=0`; Quick Controls
  closed and MiniPad home foreground. Display 1600x2560 @ 380 dpi, landscape rotation 1 and night
  mode yes unchanged.
- Not verified on the emulator/tablet: permission revocation while active, process-death/reboot
  reattachment, Android's monochrome remaining on if the launcher process is killed while Ebook
  is enabled, non-English labels, tablet light/landscape Screen comfort appearance, and
  memory/CPU/frame/battery impact.

## Screen comfort + Ebook greyscale physical MatePad Mini verification (2027-01-01, Android 12 / API 31)

The MatePad Mini (`7HBBB26519201978`, MLR-W09, Android 12 / API 31, 1600x2560 @380 dpi, dark
portrait `user_rotation=0`, `accelerometer_rotation=0`, night mode `yes`) was attached later on
2027-01-01. The 2027-01-01 working-tree APK (3,736,793 bytes, versionName `0.37.1`) was updated
over the 2026-12-31 build with `adb -s 7HBBB26519201978 install -r
app/build/outputs/apk/debug/app-debug.apk` (Success; `lastUpdateTime=2027-01-01 01:31:35`).
Before testing, `screen_comfort.xml` already held `dim_percent=9` and `warmth_percent=8` (no
Ebook key); `SYSTEM_ALERT_WINDOW` was default, `WRITE_SECURE_SETTINGS` was `granted=false`, and
`accessibility_display_daltonizer_enabled` was `0` with mode `-1`. These pre-test values were
restored after testing.

- Swipe down on home opened Quick Controls; the **Screen comfort** card after volume showed
  Reduce white point (9%), Paper warmth (8%), **Minimum nits** and **Ebook greyscale**.
- With `SYSTEM_ALERT_WINDOW` at default, the card showed "Display over other apps is not allowed,
  so dimming and warmth cannot show yet." and **Allow display access**. Tapping **Allow display
  access** opened `com.android.settings/.Settings$OverlaySettingsActivity` ("Draw over other
  apps" list); Back returned to the still-open Quick Controls panel with the same off-state
  notice and no overlay windows.
- With `SYSTEM_ALERT_WINDOW` allowed:
  - **Minimum nits** stored `dim_percent=85`, `warmth_percent=0`, `ebook_greyscale=false` and
    showed 85% / 0% with the preset highlighted.
  - **Ebook greyscale without `WRITE_SECURE_SETTINGS`** showed the **One-time setup needed**
    dialog containing `adb shell pm grant dev.vulcanlauncher
    android.permission.WRITE_SECURE_SETTINGS` and changed nothing (prefs stayed 85/0/false,
    daltonizer enabled stayed 0).
  - After `adb -s 7HBBB26519201978 shell pm grant dev.vulcanlauncher
    android.permission.WRITE_SECURE_SETTINGS`, tapping **Ebook greyscale** stored
    `dim_percent=85`, `warmth_percent=15`, `ebook_greyscale=true`;
    `accessibility_display_daltonizer_enabled=1`, `accessibility_display_daltonizer=0`; the pill
    showed "Ebook greyscale: On" (`content-desc` "Ebook greyscale, On") and the screen appeared
    warm greyscale. Tapping it again restored `dim_percent=0`, `warmth_percent=0`,
    `ebook_greyscale=false`, daltonizer enabled `0`/mode `0`, and removed the overlay windows.
  - Tapping the sliders to 34% dim / 7% warmth wrote those levels and produced two
    `dev.vulcanlauncher` `TYPE_APPLICATION_OVERLAY` windows with flags
    `NOT_FOCUSABLE NOT_TOUCHABLE LAYOUT_IN_SCREEN LAYOUT_NO_LIMITS HARDWARE_ACCELERATED` and
    alphas 0.289 / 0.0308. Tapping the X close button worked through the overlays and returned
    focus to `MainActivity`; swipe-down reopened Quick Controls; launching Android Settings
    (`am start -a android.settings.SETTINGS`) left the overlays present over Settings, and Back
    returned to MiniPad home. Returning both sliders to 0% removed both overlay windows (only
    `MainActivity` and the system wallpaper remained).
- Settings → Permissions showed **Display over other apps** ("Screen dim and paper warmth in
  Quick Controls; off until you allow it", Allowed during testing) and the Screen comfort/Ebook
  note with the `pm grant` command and process-lifetime caveat.
- No MiniPad crash was observed (app stayed foreground; crash buffer empty at the end of the
  run). `HomeStateCheck` could not run on the tablet because the androidTest APK is not installed
  (`INSTRUMENTATION_FAILED: ... Unable to find instrumentation info`); it passed on the emulator.
- Restored state: `screen_comfort.xml` back to pre-test `dim_percent=9` / `warmth_percent=8`
  (no Ebook key), `SYSTEM_ALERT_WINDOW` default, `WRITE_SECURE_SETTINGS` revoked,
  `accessibility_display_daltonizer=-1` / `..._enabled=0`, 0 launcher overlay windows, Quick
  Controls closed, MiniPad home foreground, Huawei Home still default HOME, night mode `yes`,
  `user_rotation=0`, `accelerometer_rotation=0`, `GET_USAGE_STATS` still `allow`,
  `POST_NOTIFICATIONS` still not granted.
- Still pending on the tablet: process-death/reboot reattachment and the
  Ebook-stays-on-if-process-killed case, permission revocation while active, light/landscape
  Screen comfort appearance, non-English strings, and memory/CPU/frame/battery impact.
- After that verification, at the owner's request on 2027-01-01, the tablet was granted
  `WRITE_SECURE_SETTINGS` with `adb -s 7HBBB26519201978 shell pm grant dev.vulcanlauncher
  android.permission.WRITE_SECURE_SETTINGS` (`granted=true`) so the Ebook greyscale preset can be
  used automatically. At that moment `SYSTEM_ALERT_WINDOW` remained default, `screen_comfort.xml`
  remained 9%/8% with no Ebook key, `accessibility_display_daltonizer` remained -1 and
  `..._enabled` 0.

## 2027-01-01 — Expanded stateful Quick Controls + Nexora mark (emulator and tablet)

- Installed the working-tree debug APK (3,755,434 bytes, versionName `0.37.1`) on the disposable
  Android 14 / API 34 emulator (`emulator-5554`) and the MatePad Mini
  (`adb -s 7HBBB26519201978 install -r` succeeded on both).
- **Emulator (landscape dark 2560x1600):** Quick Controls rendered all three rows of four tiles
  (Flashlight, Wi-Fi, Bluetooth, Airplane mode; Sound, Display, Battery, Focus; Screen Time,
  Timer, Calculator, Screen share). Live tile states showed Wi-Fi On, Bluetooth On, Sound Ring,
  Battery 100% Charging, Focus Off, Flashlight Off. Tapping Wi-Fi opened
  `com.android.settings/.SettingsPanelActivity` (system Wi-Fi panel); long-pressing Wi-Fi opened
  `com.android.settings/.Settings$WifiSettingsActivity` with the full network list (Saved networks,
  AndroidWifi connected, "Searching for networks..."). Back returned to the still-open panel;
  `svc wifi disable` + Back refreshed the Wi-Fi tile to "Off · Hold for list", and `svc wifi
  enable` while the panel was visible updated it live to "On · Hold for list" (ContentObserver);
  Wi-Fi was restored to on. Sound tap opened the sound panel and Sound hold opened
  `Settings$SoundSettingsActivity`; Timer hold opened DeskClock. Back/close returned home; no
  MiniPad crash was observed.
- **MatePad Mini (Android 12 / API 31, light portrait 1600x2560 @380 dpi):** swipe down on home
  opened Quick Controls; the Screen comfort card showed 0%/0%, and tiles showed live state
  (Wi-Fi On, Bluetooth Off, Airplane mode Off, Sound Ring, Battery 79%, Focus Off, Flashlight Off).
  Holding Wi-Fi opened `com.android.settings/.Settings$WifiSettingsActivity` with the real network
  list (CONNECTED Mac Mini Rendy; AVAILABLE HUAWEI_E5577_5262, BAGAS, Gunungan10, Jogjatour-4G,
  Dahayu, V2029; Add network). Back returned to the still-open Quick Controls panel with the same
  state; Back again closed it to MiniPad home. `settings get global` stayed `wifi_on=1`,
  `bluetooth_on=0`, `airplane_mode_on=0`, `zen_mode=0`; Huawei Home remained default HOME;
  night mode/rotation unchanged; no MiniPad crash observed. Pre-test state was not altered
  beyond opening/closing the panel and system Wi-Fi settings.
- **Pending:** on-device visual checks of the new Nexora mark (launcher icon in Huawei Home app
  list, search pill, Welcome draw-in on fresh install); tablet hold shortcuts other than Wi-Fi;
  expanded Quick Controls in tablet dark/landscape; active media playback controls; non-English
  strings; resource impact.


## 2027-01-01 — Reworked top-right Quick Controls + brightness slider (emulator and tablet)

- Installed the clean working-tree debug APK (**3,144,766 bytes**, versionName `0.37.1`, MD5
  `9b84311ebc4f15d0d2f11a1103073f4d`, `:app:clean :app:assembleDebug`) on the disposable Android 14
  / API 34 emulator and the MatePad Mini with `adb install -r` (tablet update time 17:42:38,
  emulator 17:42:28). `aapt2 dump permissions` additionally lists `WRITE_SETTINGS` (alongside
  `SYSTEM_ALERT_WINDOW`, `PACKAGE_USAGE_STATS`, the four Screen share permissions, and
  `WRITE_SECURE_SETTINGS`); label remains `Nexora Launcher`, package `dev.vulcanlauncher`.
- **Emulator (Android 14 / API 34, landscape dark 2560x1600):** the Quick Controls panel is now a
  narrower, more transparent, top-right floating glass sheet with tight padding, four vertical
  sliders in the **Volume & screen** card (Volume, Brightness, Reduce white point, Paper warmth),
  media card and three groups of four circular tiles. With `WRITE_SETTINGS` at default the
  Brightness slider was disabled (`enabled=false`) at 76% (system 193), the notice "Modify system
  settings is not allowed, so brightness cannot change yet." and **Allow brightness control**
  appeared, and tapping the disabled slider left system brightness at 193. After allowing the
  special access (via `appops set dev.vulcanlauncher WRITE_SETTINGS allow` during testing) and
  Back, the panel rebuilt with the slider enabled and the notice gone; taps changed
  `screen_brightness` 193→255→93 and, after the slider touch fix, vertical drags on the thumb
  changed 193→210→22 without scrolling the panel (mode stayed 0). Restored brightness 193, mode 0
  and `WRITE_SETTINGS` default. Settings → Permissions showed the new **Modify system settings**
  row ("Brightness slider in Quick Controls; off until you allow it") with **Allow**, next to
  **Display over other apps**, and the brightness explanation. `HomeStateCheck`/format/unit tests
  (including `QuickControlsLogicTest`) passed; no MiniPad crash in logcat.
- **MatePad Mini (Android 12 / API 31, 2027-01-01, light portrait 1600x2560 @380 dpi):** swipe
  down on home opened the reworked top-right translucent panel; rendered were the live clock/date
  and battery header, the active media card (artwork, truncated iNews title, "Official iNews",
  Previous/Pause/Next controls, scrubber 0:44→3:53 of 8:49), the four-quadrant Volume & screen card
  with disabled Brightness at 4% (`screen_brightness=11`), notice "Modify system settings is not
  allowed, so brightness cannot change yet.", **Allow brightness control** and the live 4-column
  tiles (Wi-Fi On, Bluetooth Off, etc.). Tapping **Allow brightness control** opened
  `com.android.settings/.Settings$AppWriteSettingsActivity`; after allowing `WRITE_SETTINGS` and
  pressing Back, the panel rebuilt with the Brightness slider enabled (`enabled=true`) and dragging
  it changed `screen_brightness` 11→127 (4%→50%, mode 0). Playback was left untouched. An earlier
  check on the same panel confirmed the calculator fallback opens
  `com.huawei.calculator/com.huawei.calculator.Calculator` and holding Wi-Fi opens
  `Settings$WifiSettingsActivity`. Tablet state restored afterwards: `screen_brightness=11`, mode
  0, `WRITE_SETTINGS` default ("No operations"), `SYSTEM_ALERT_WINDOW` default, volume 8/15,
  `screen_comfort.xml` dim 0 / warmth 0 / ebook false, daltonizer 0/0, night mode no,
  `user_rotation=0`, Wi-Fi on/Bluetooth off/Airplane off/Focus off unchanged, Huawei Home still
  default HOME, `WRITE_SECURE_SETTINGS` still granted; no MiniPad crash observed.
- **Not verified / pending:** media Previous/Play-Pause/Next/seek tap interactions; tablet
  dark/landscape appearance of the reworked panel; tablet hold shortcuts beyond Wi-Fi; initial
  `SCREEN_BRIGHTNESS_MODE_AUTOMATIC` (adaptive brightness) behavior; HarmonyOS-specific brightness
  curves/max values beyond 0-255; non-English strings for new/updated strings; and
  memory/CPU/frame-time/battery impact.

## 2027-01-01 — Compact flat Quick Controls + collapsible sliders (emulator and tablet)

- Clean debug builds installed with `adb install -r` on the Android 14 / API 34 emulator and the
  MatePad Mini (Android 12 / API 31; unknown-sources warning continued with CONTINUE): 3,147,638
  bytes at 18:23 WIB (flat modules/no elevation/wrap height/collapsible sliders/outside-tap and
  swipe-up close), 3,147,718 bytes at 18:28 (max width 360 dp, 10 dp padding, 6 dp flat-glass
  card inset, ~83 dp icon centers / ~45 dp icon gaps), and final **3,147,550 bytes** at 18:31 WIB
  (MD5 `65de5a002ce3e5aef0b01a1aa4cbc8b5`; Wi-Fi subtitles "On · hold"/"Off · hold", Timer "Clock
  timers"). `./tools/format.sh` and `./tools/check.sh` pass (formatting, unit tests including
  `QuickControlsLogicTest`, debug + androidTest builds); no new permission, library, service, or
  asset.
- **Emulator (Android 14 / API 34, dark landscape 2560x1600):** the sheet is a single flat glass
  panel with no module card backgrounds and no inner rectangular box (the sheet's `elevation`
  was removed because Android's shadow layer rendered as an inner rectangle on the translucent
  face); the sheet wraps its height. Slider rows start collapsed; tapping Volume revealed its
  horizontal slider; scrolling content upward did not close the panel; tapping outside and
  swiping up (18:23 dismissal build) closed it; brightness denied/Allow flow and slider drags
  were verified earlier on the reworked panel. Final 18:31 build showed the 360 dp panel, ~83 dp
  icon spacing (~20% tighter icon-edge gap), untruncated "On · hold", and outside tap closed.
  Restored brightness 193 / manual mode 0, `WRITE_SETTINGS` default, volume 12/15, panel closed;
  no MiniPad crash in logcat.
- **MatePad Mini (Android 12 / API 31, light portrait 1600x2560 @380 dpi):** the 18:23 build
  rendered one clean glass sheet fitted to its content (no card boxes, no inner rectangle, no
  empty white bottom area); Volume reveal appeared at `[640,797][1407,840]` and re-tapping
  collapsed it, Brightness revealed its row, outside tap and upward swipe closed the panel;
  earlier flows retained (active iNews media card, Calculator, Wi-Fi hold network list, live
  tiles). The 18:28 build displayed the 360 dp panel (328 dp content width, ~83 dp icon centers)
  and exposed truncated Wi-Fi/Timer subtitles; the final 18:31 string build installed
  successfully, but its final tablet screenshot check was not completed because another app was
  in the foreground. No MiniPad crash observed; Huawei Home remained default HOME. Tablet values
  observed at the end: brightness 4/manual mode 0 (15 at the start of the round), `WRITE_SETTINGS`
  allow (left as observed), volume 4/15, `screen_comfort.xml` 0/0/ebook false, daltonizer 0/0,
  `user_rotation=0`, `ui_night_mode=1`, no overlay windows, Quick Controls closed.
- **Pending:** final tablet screenshot of the 18:31 subtitle fix; media
  Previous/Play-Pause/Next/seek tap interactions; tablet dark/landscape compact appearance;
  tablet brightness/comfort slider drags in the revealed rows; tablet hold shortcuts beyond
  Wi-Fi; automatic-brightness initial state; non-English strings; resource impact.

## 2027-01-01 — Static glass clock card (emulator and tablet)

- Implemented an original static liquid-glass clock/date/status card for the clock home item on
  MiniPad Glass (`home/Glance.kt` `glassClockView`/`GlassClockLayout`, `ClockCardTest`; 28 dp
  radius, 0.68 fill, 6 dp inset, no blur/animation/new permission/library/service; non-glass
  looks unchanged). The card stacks time/date/status on tall items and switches to one horizontal
  row below 112 dp; existing alarm/calendar taps, long-press menu (Resize/Date only/Remove) and
  date-only mode remain.
- Build gate: `./tools/format.sh` and
  `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
  ANDROID_HOME=$HOME/Library/Android/sdk ./tools/check.sh` pass (formatting, unit tests including
  `ClockCardTest`, debug + androidTest builds); clean debug APK (`./gradlew :app:clean
  :app:assembleDebug`) is **3,149,722 bytes** (versionName `0.37.1`, MD5
  `3402dca1417e3ad1ed2e1f90d2cafd38`, built 2027-01-01 19:45 WIB) and was installed on both the
  MatePad Mini and the Android 14 / API 34 emulator with `adb install -r`; no new permissions
  were added.
- **Emulator (Android 14 / API 34, landscape dark/light and portrait dark):** verified 2x2 glass
  card in dark and light landscape, date-only light, long-press menu (Resize/Date only/Big clock
  and date/Remove), toggle back to Big clock, resize frame and committed 2x1 resize, compact 2x1
  dark landscape and dark portrait layout, time tap opening DeskClock and date tap opening
  Calendar, no MiniPad crash in logcat; prefs/layout restored from backups.
- **MatePad Mini (Android 12 / API 31, dark portrait 1600x2560 @380 dpi):** backed up
  `layout.xml` and `looks.xml`, force-stopped MiniPad, temporarily injected one clock item
  (`action="clock"`, x=1 y=0 w=2 h=2) and launched home cleanly. The static glass card rendered
  (`19:47`, `Friday, January 1 · Charging · 74%`) alongside the existing Email/Settings/Huawei
  Home tiles and 7-app dock; long-press menu (Resize/Date only/Remove) and the resize frame
  opened; the first bottom-handle drag did not shrink the item (remained w2 h2); no MiniPad crash
  in logcat. **Not verified on tablet:** compact resize, date-only mode, light/landscape
  appearance. After testing, `am force-stop` and restored both prefs files byte-for-byte
  (`layout.xml` MD5 `6543ba67de9eaf269de0bb0e73e4db9d`, `looks.xml` MD5
  `2493f397de8c8597239c88e249f90c1e`), returned Home, and confirmed Huawei Home
  (`com.huawei.android.launcher/.unihome.UniHomeLauncher`) remains the default HOME.
- **Pending:** tablet compact resize/date-only/light/landscape verification and memory/CPU/
  frame/battery impact.
