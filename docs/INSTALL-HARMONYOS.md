# Installing MiniPad on HarmonyOS 4.3

Tested on the Huawei MatePad Mini (MLR-W09, HarmonyOS 4.3.0.118, Android 12 / API 31,
1600x2560 at 380 dpi) on 2026-12-25. Device facts are in
[`docs/device/HARMONYOS-43-BASELINE.md`](device/HARMONYOS-43-BASELINE.md).

## 1. Build

From the repository root:

```sh
./tools/format.sh
./tools/check.sh
```

This runs formatting, unit tests, and the debug plus instrumentation builds. The debug APK is at
`app/build/outputs/apk/debug/app-debug.apk`.

MiniPad adds no runtime dependencies and requests no new permissions compared with upstream
Vulcan. The APK manifest contains **no `INTERNET` permission**; verify with:

```sh
$ANDROID_HOME/build-tools/36.0.0/aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
```

## 2. Install

1. Connect the tablet over USB and confirm it appears before any other ADB command:

   ```sh
   adb devices -l
   adb -s <device-serial> install -r app/build/outputs/apk/debug/app-debug.apk
   ```

2. On this HarmonyOS build the first install shows two system prompts:
   - Android package installer (`com.android.packageinstaller`): tap **CONTINUE**.
   - AppGallery threat check (`com.huawei.appmarket` `InstallDistActivity`): wait until **INSTALL**
     is enabled, then tap it. The tablet is not downloading anything from the network; this is the
     HarmonyOS installer's local risk-check screen.

3. Press HOME. If prompted, choose MiniPad as the home app. On the tested tablet MiniPad was
   successfully selected as the default HOME activity:
   `cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
   reported `dev.vulcanlauncher/.MainActivity` with `isDefault=true`.

## 3. Choosing or changing the default home app

- Open the system **Default home app** screen:
  `adb shell am start -a android.settings.HOME_SETTINGS` (resolves to the permission controller's
  role picker), or navigate through HarmonyOS Settings to the home-app selector.
- Huawei Home, Kids Corner, and MiniPad appear as choices on the tested tablet.
- The MiniPad home screen also has a **Huawei Home** shortcut tile. It opens the same system
  **Default home app** picker; it does not switch launchers silently or use privileged commands.
  The shortcut is included on fresh MiniPad layouts and added once to existing layouts.
- Never disable, uninstall, or modify Huawei Home or Huawei SystemUI. They must stay enabled so
  rollback is always one tap away.

## 4. Permissions and privacy

- MiniPad has no network permission and no ads, analytics, telemetry, or remote configuration.
- The full permission table (including which sensitive permissions stay off until enabled in
  MiniPad settings) is in [`docs/PERMISSIONS.md`](PERMISSIONS.md). No new permission was added for
  MiniPad's visual changes, backdrop, or two-pane settings.
- Optional features such as notification dots, contacts search, calendar on Now, location-based
  night mode, accessibility gestures, or `WRITE_SECURE_SETTINGS` remain off unless granted by the
  user as described in `docs/PERMISSIONS.md`.
- The iPadOS-style horizontal drawer/Now gestures, MiniPad Glass surfaces, and the local
  **Frequently used** card add no permissions. "Usage info" uses the launcher's own local launch
  counts; it does not request Usage Access (`PACKAGE_USAGE_STATS`).
- Owner decision (2026-12-25): needed permissions are allowed in principle for future features
  (including Usage Access or network-backed cards), but the shipped build above adds none. Any
  future permission must be documented in [`docs/PERMISSIONS.md`](PERMISSIONS.md) with its
  justification and kept off until the user opts in where applicable.

## 5. Verified behavior and known limitations

Verified on the tablet:

- Installation, launch as default HOME, portrait/landscape rotation, light and dark system themes.
- MiniPad Glass home with original launcher-drawn Lagoon backdrop (no system wallpaper change),
  squircle icons, and a centred compact glass dock capsule with a separate, small, centred search
  pill above it in portrait and landscape. Tapping the compact search pill opens the drawer with the
  "Search apps" field focused.
- App drawer opens iPadOS-style by pulling left past the last home page (the drawer slides in from the right
  edge; a short pull springs back), with swiping up from home no longer opening it by default. Inside the
  MiniPad Glass drawer, apps are arranged as horizontal pages (swipe sideways, page dots; vertical swipes
  do not scroll the drawer), with the search pill still showing vertical search results.
- The single home dock is reused inside the drawer above its search bar (commit `43bdd42`): verified
  installed on the tablet in portrait and landscape, with the home search pill hidden there, the dock
  hidden while the keyboard/search is active, dock icon taps launching apps, and the dock restored on
  drawer close and rotation.
- The home **Huawei Home** shortcut tile opens the system **Default home app** picker in portrait and
  landscape; Back returns to MiniPad without changing the current default HOME.
- Swiping right from the first home page pulls in the Now page with offline cards including the locally
  counted "Frequently used" usage row (no usage-access permission requested).
- Launcher Settings: two-pane layout on wide/tablet widths, single-pane flow on narrow width
  (required width check below 600 dp), search, back navigation, and rotation state retention.
- Switching to another theme restores the system wallpaper and upstream dock behavior.

Not yet fully verified, and therefore not claimed:

- Dock drag/reorder and multi-page dock paging while the dock is embedded in the drawer; long-press
  menus on the embedded drawer dock.
- Two-widget hosting lifecycle and rotation behavior under MiniPad.
- Split-screen/multi-window, hardware keyboard, stylus, and system gesture navigation checks.
- Full three-trial performance, memory, frame-timing, and battery comparison against Huawei Home.
  See [`docs/performance/minipad-results.md`](performance/minipad-results.md) for current status.
- Long-duration stability or battery drain.

## 6. Next targets

The prioritized roadmap is in [`docs/ROADMAP.md`](ROADMAP.md). Immediate next targets are the
two-widget verification and controlled performance/battery comparison, followed by native-only
iPadOS-inspired polish (widget/glass cards, App Library-style drawer grouping, Settings sidebar,
dock/folder surfaces, Now card presentation). Control Center replacement, Stage Manager/window
management, and Apple proprietary assets are explicitly out of scope. Online weather/news and
richer usage info are not in the default build; if added later they must be opt-in, documented with
their permission/data-source/privacy needs, and must not break the offline default. Any future
feature uses a new permission or network access only for a concrete documented need, records it in
`docs/PERMISSIONS.md`, keeps it opt-in where applicable, and updates `docs/ASSET-LICENSES.md` if
anything changes.

## 7. Rollback to Huawei Home

1. On MiniPad, tap the **Huawei Home** shortcut tile on the home screen (or open MiniPad Settings ->
   **Default home app**, or run `adb shell am start -a android.settings.HOME_SETTINGS`). This opens
   the system **Default home app** picker.
2. Select **Huawei Home**. Press HOME to confirm the stock launcher is back.
3. Optionally uninstall MiniPad (`adb uninstall dev.vulcanlauncher`) after switching back. Do not
   uninstall or disable Huawei Home, SystemUI, or other system packages.

The tested device used a temporary display override (`wm size 700x1600`) only to exercise the
narrow settings layout; it was reset to the physical 1600x2560 size afterward. If a similar test is
performed, always run `adb shell wm size reset` when done.
