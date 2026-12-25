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
  builds). Debug APK built at 3.5 MB. Latest installed build is from commit `30aff13`
  (versionName `0.37.1`).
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
| Launcher prefs | device `shared_prefs/looks.xml` only stores migration flags, so MiniPad code defaults apply |

- Verified manually on device: portrait and landscape (`user_rotation` 0/1), light and dark system
  (`cmd uimode night no/yes`), home with MiniPad Glass backdrop, compact bottom dock and search pill,
  horizontal swipe left opening the drawer from the right edge (including partial-pull spring-back),
  swipe right opening the Now page with the locally counted "Frequently used" card, and swipe up no
  longer opening the drawer; launcher Settings two-pane and rotation state restore. Tap on the search
  pill opens the drawer with the "Search apps" field focused.
- App drawer and Now page gestures were checked in portrait and landscape after installing the build
  containing the iPadOS-style gesture defaults. In the MiniPad Glass drawer, horizontal paging
  (swipe left/right, page dots in portrait and landscape, vertical swipe not scrolling) and search
  results were verified after commit `30aff13`.
- Narrow Settings layout tested with temporary `wm size 700x1600`, then reset with `wm size reset`
  back to 1600x2560.
- The APK manifest has no `INTERNET` permission (verified with `aapt2 dump permissions`).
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
