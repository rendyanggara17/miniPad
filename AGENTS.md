# AGENTS.md — MiniPad iPadOS-Inspired Launcher

## 1. Mission

Adapt the upstream **Vulcan Launcher** into **MiniPad**, a lightweight, tablet-first Android launcher for Huawei MatePad Mini running HarmonyOS 4.3.

The product goal is an iPadOS 26-inspired experience while preserving Android/HarmonyOS compatibility, responsiveness, privacy, and low resource use.

**Personal Super App policy (owner decision, 2026-12-25 / 2027-01-01):** Nexora Launcher is a personal-use super app on the owner's own tablet, not a public-store-only launcher. The owner explicitly allows AndroidX/Jetpack, third-party SDKs/libraries, networking, extra permissions, local databases, background work and direct integrations with other installed apps when a concrete personal feature needs them, subject to the safety rules below and truthful documentation. Features are still built to be reliable, responsive, private by default (no hidden collection/telemetry), and reversible.

This is a launcher/super-app project, **not** an operating-system replacement. Do not attempt to reproduce Apple's proprietary system code, assets, fonts, icons, or trademarks. Create original, legally usable visual assets inspired by broad design principles (translucency, rounded geometry, spacing, hierarchy), not copies of proprietary assets.

## 2. Upstream source and license

**Important when installing this file:** the upstream repository already contains its own root `AGENTS.md`. Before replacing the root file with this project-specific version, preserve the original as `docs/UPSTREAM-AGENTS.md`. Read it and keep its build, testing, formatting, architecture, safety, and contribution rules. Where this file records an explicit project-owner exception for the personal super app (AndroidX, third-party libraries, networking, permissions or direct app integrations), that exception governs; otherwise follow the stricter rule. Do not silently discard upstream instructions.

- Upstream repository: https://github.com/krishnanunnir/vulcan-launcher
- License: MIT. Preserve the upstream `LICENSE`, copyright notices, and attribution.
- Start from a fork or a dedicated clone of the upstream repository. Do not copy code from unrelated launchers.
- Record the upstream remote, branch, commit SHA, and date in `docs/UPSTREAM.md`.
- Keep upstream history where practical. Do not squash away or remove upstream attribution.
- Before changing code, inspect the current repository state and read:
  - `docs/UPSTREAM-AGENTS.md` (preserved upstream agent instructions)
  - `docs/ARCHITECTURE.md`
  - `PRODUCT.md`
  - `DESIGN.md`
  - `docs/SETTINGS-PATTERNS.md`
  - `docs/BUILDING.md`
  - `docs/PERMISSIONS.md`
- If upstream documentation paths have changed, locate the current equivalent and update this file rather than guessing.

## 3. Product priorities

Priority order:

1. Reliability on the target Huawei tablet.
2. Responsive interaction and smooth scrolling.
3. Low RAM, CPU, battery, APK size, and background activity.
4. iPadOS-inspired visual fidelity.
5. Additional customization features.

Do not sacrifice responsiveness or reliability for blur, parallax, elaborate animations, or decorative effects.

### Target experience

- Tablet-first home screen with adaptive portrait and landscape layouts.
- Configurable app grid, folders, and a compact dock.
- Original Liquid-Glass-inspired static icon treatment.
- Static wallpaper with correct crop and safe areas.
- Optional, limited widgets using Android's native widget hosting.
- App drawer with fast local search.
- Light and dark appearance.
- Settings UI with an iPad-like two-pane layout where screen width allows.
- Touch targets and spacing suitable for tablet use.

### Explicitly out of scope

- Replacing HarmonyOS SystemUI, Quick Settings, notification shade, lock screen, recents, or system Settings.
- Root, bootloader unlock, custom ROM, framework patching, or privileged permissions.
- Fake controls that appear to change system settings but do not.
- Always-on overlay services or persistent background processes solely for visual effects.
- Apple proprietary assets, SF Pro font files, Apple logos, or copied iOS screenshots as shipped assets.

## 4. Architecture constraints

- Preserve the upstream Vulcan architecture unless a measured, documented reason justifies a change.
- Prefer platform Android APIs and existing upstream patterns when they are sufficient, but this is a personal super app: AndroidX/Jetpack, third-party runtime libraries/SDKs, WebView, networking, databases and background services/workers are permitted for a documented personal feature. Record each dependency/feature in `docs/UPSTREAM.md`, `docs/ARCHITECTURE.md` and `docs/PERMISSIONS.md` as applicable.
- Keep features local-first unless a feature genuinely needs the network. Every network feature must explain what leaves the device, why, and how to turn it off; no hidden analytics, ads, crash-reporting or remote configuration. The existing opt-in local Wi-Fi Screen share and the direct on-device Zepp health read are local-only features.
- All permissions are allowed in principle (owner decision 2026-12-25) when a concrete feature needs them, with a written justification, user-facing explanation, truthful `docs/PERMISSIONS.md` entry, and runtime opt-in where applicable. Never use root, bootloader unlock, framework patching, or privileged/ADB-only hacks to bypass another app's security unless the owner explicitly requests and documents a reversible personal experiment.
- No database unless a feature demonstrably requires one; prefer existing persistence mechanisms or in-memory state for private data.
- Foreground/background services, polling or scheduled workers are allowed only for a real feature, must be visible/stoppable where they affect the user, and must stop when their session ends. The documented user-started, visible-notification `mediaProjection` foreground service for local Screen share and any explicitly started health refresh are examples. Do not run cosmetic effects in the background.
- Use native Android `AppWidgetHost`/`AppWidgetManager` support already present in the upstream project; do not build a parallel widget engine.
- Keep Settings Hub inside the launcher unless there is a strong technical reason to split it into another APK. Avoid unnecessary extra app processes.
- Do not create an Angular, React, Flutter, or Capacitor layer for launcher UI.
- Keep package identity (`dev.vulcanlauncher`), signing usable for in-place updates, min/target SDK and build tooling aligned with upstream unless a verified HarmonyOS compatibility or documented feature reason requires a change.
- Safety invariants remain: never disable/uninstall/alter Huawei Home, SystemUI or other system packages; never delete user data; never bypass another app's signature/allowlist checks with root or system modification; never show a fake control that does not do what it says. Provide a rollback path (Huawei Home remains installed and enabled).

## 5. HarmonyOS 4.3 compatibility

HarmonyOS is not identical to stock Android. Never assume an Android API behaves identically on the target tablet.

- Treat the actual MatePad Mini as the final compatibility authority.
- Do not hard-code a guessed Android API level, build number, resolution, density, package name, or device model.
- Collect device facts with ADB before device-specific work:
  - `adb devices -l`
  - `adb shell getprop ro.build.version.release`
  - `adb shell getprop ro.build.version.sdk`
  - `adb shell getprop ro.build.version.security_patch`
  - `adb shell wm size`
  - `adb shell wm density`
  - `adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
- Save sanitized results in `docs/device/HARMONYOS-43-BASELINE.md`. Do not include serial numbers, account identifiers, or other personal data.
- Verify whether third-party Home app selection is available in the tablet's Settings UI before attempting installation as default.
- Never disable, uninstall, or alter Huawei Home/SystemUI packages as part of normal setup.
- If default-launcher selection is blocked by firmware, stop and document the limitation. Do not bypass it with privileged commands.
- Test Wi-Fi, Bluetooth, notifications, rotation, split-screen/multitasking, keyboard input, and system gestures after each device installation.
- Provide a documented rollback path to Huawei Home before asking the user to switch launchers.

## 6. Visual design system

Create a coherent tablet design, not a phone UI stretched to tablet size.

### Layout

- Use responsive breakpoints based on available window width, not device model names.
- Support portrait and landscape.
- Use a tablet grid with configurable columns; initial defaults may be 6 columns in landscape and 5 in portrait, but validate visually on-device.
- Keep dock size and spacing proportional to available width.
- Respect system insets, display cutouts, gesture navigation areas, and keyboard visibility.
- Avoid fixed pixel coordinates. Use dp and measured container bounds.

### Visual language

- Use restrained translucency, subtle gradients, rounded surfaces, and soft shadows.
- Prefer static translucent assets or simple native drawing over real-time blur.
- Do not blur the full screen or animate wallpaper.
- Keep text contrast and accessibility intact in both light and dark modes.
- Use original icon artwork. Icons must remain recognizable at small sizes.
- Do not bundle assets downloaded from unofficial “iOS theme” APKs or asset packs unless their licenses are verified and compatible.

### Interaction

- Maintain native Android back behavior and accessibility semantics.
- Do not hijack edge gestures required by HarmonyOS navigation.
- Gestures must have visible, discoverable alternatives.
- Touch targets should be comfortably usable on a tablet.
- Do not make animations block input. Prefer short transitions and allow reduced-motion behavior.

## 7. Settings experience

The launcher may provide a two-pane, iPadOS-inspired **MiniPad Settings** screen for launcher-specific settings.

- Left pane: categories and search.
- Right pane: selected category and settings.
- On narrow portrait widths, collapse to a single-pane navigation flow.
- Clearly separate launcher preferences from actual Huawei system settings.
- For real system controls, use documented Android Settings actions/intents only when verified on-device.
- If an intent is unsupported, show a clear explanation and a manual navigation hint. Never show a fake working toggle.
- Do not claim to change Wi-Fi, Bluetooth, battery, privacy, notification, or security settings unless the system actually confirms the change.
- Keep settings count small. Prefer sensible defaults over many toggles.
- Preserve the upstream settings architecture and tests.

## 8. Performance budgets and measurement rules

These are **engineering goals**, not claims about current performance. Measure before and after each significant feature.

Reference goals for the MiniPad process (personal super-app features may exceed these when the owner-requested feature justifies it; record deviations honestly):

- Release APK: aim for <= 3 MB where feasible without dropping requested super-app features.
- Launcher process PSS at settled idle: aim for <= 30 MB.
- Launcher process PSS with two lightweight widgets visible: aim for <= 45 MB.
- Settings screen process PSS: aim for <= 25 MB incremental/observed app process footprint, measured consistently.
- No persistent background service unless a requested feature requires one, and it must be visible/stoppable.
- No periodic polling for clock, battery, weather, or system state when event-driven updates are available.
- No automatic or hidden background network access. Network features must be user-visible and documented.
- No continuous animation when the home screen is not visible.
- No visible regression in frame pacing, app launch latency, or battery drain versus stock.

Do not report a target as achieved until it has been measured on the physical MatePad Mini.

### Benchmark protocol

Compare **Stock Huawei Home** and **MiniPad** under equivalent conditions.

1. Record device firmware, battery level, display refresh setting, brightness, orientation, and running apps.
2. Reboot before each test run; allow the same settling period.
3. Use the same wallpaper, app set, widgets (where comparable), screen brightness, and test sequence.
4. Run at least three trials per configuration and report median plus range.
5. Separate launcher-process memory from total system memory. Record PSS and relevant heap/native breakdowns.
6. Measure CPU at idle and during the same scripted interactions.
7. Measure frame timing/jank during drawer opening, scrolling, folder opening, and orientation changes.
8. Measure cold and warm HOME startup separately.
9. Measure battery drain over a longer controlled period; a short test is not sufficient to claim battery improvement.
10. Record raw command output and test notes under `docs/performance/`. Do not fabricate, extrapolate, or selectively omit results.

Suggested ADB commands (confirm package/process names on the device):

```bash
adb shell dumpsys meminfo <package>
adb shell dumpsys cpuinfo
adb shell top -b -n 1
adb shell dumpsys gfxinfo <package> framestats
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell dumpsys batterystats --charged
```

Use Perfetto or Android Studio profiling when available. `dumpsys gfxinfo` may not capture all system-compositor work; state measurement limitations.

### Performance acceptance

A release candidate must:

- Have no repeatable increase in jank on core home interactions versus stock.
- Have no unexplained persistent CPU use while idle.
- Have no unexplained background wakeups.
- Have no material battery regression in the controlled test.
- Meet or explicitly document deviations from the memory goals.
- Remain responsive with two widgets and a populated app drawer.

If a visual feature causes a measurable regression, simplify or remove it.

## 9. Permissions and privacy

- Every permission needs a concrete feature, written justification, user-facing explanation, and truthful `docs/PERMISSIONS.md` entry. The owner allows permissions in principle (2026-12-25), including Usage Access, network access, health-related access and other personal integrations.
- Request sensitive permissions only when the user opts into the feature that needs them; optional permissions stay off until explicitly enabled.
- Do not collect, transmit, or log personal data covertly. Any off-device transfer must be an explicit, documented feature; local-only data (health reads, Screen Time, screen share) must stay on-device/in-memory unless the owner opts into storage/sync.
- Ads, analytics, telemetry and crash reporting are allowed only if explicitly requested and documented; none are added by default.
- Do not request Accessibility access for cosmetic gestures/overlays; if a requested personal automation needs it, document exactly what it reads/does and keep it opt-in.
- Do not spoof another app's package/signature or use root/privileged commands to bypass its security allowlist. If a direct integration is gated by the other app, document the limitation honestly and use only supported/exported interfaces.

## 10. Implementation workflow

Work in small, reviewable phases. Do not attempt a complete redesign in one change.

### Phase 0 — Repository and device audit

- Inspect Git status and remotes.
- Record upstream commit and license.
- Read the upstream architecture/product/design/build/permission docs.
- Build the unmodified upstream project.
- Capture device facts and stock benchmark.
- Verify third-party HOME selection manually.

Deliverables:
- `docs/UPSTREAM.md`
- `docs/device/HARMONYOS-43-BASELINE.md`
- `docs/performance/stock-baseline.md`

### Phase 1 — Fork validation

- Build and install unmodified upstream debug APK.
- Verify launch, app listing, icons, dock, rotation, and rollback.
- Do not redesign UI in this phase.

### Phase 2 — Tablet layout

- Implement responsive tablet grid and dock.
- Validate portrait, landscape, split-screen if supported, and gesture insets.
- Preserve app launch and widget behavior.

### Phase 3 — iPadOS-inspired visual layer

- Add original wallpaper presets and icon assets.
- Implement static glass-inspired surfaces.
- Avoid live blur, live wallpaper, and continuous effects.
- Add light/dark variants and accessibility contrast checks.

### Phase 4 — Widgets

- Reuse existing native widget hosting.
- Start with no more than two widgets.
- Verify widget resizing, provider lifecycle, rotation, and memory behavior.
- Do not build a weather backend or network-dependent widget.

### Phase 5 — MiniPad Settings

- Add the two-pane launcher settings experience.
- Keep system-setting links truthful and verified.
- Test back navigation, search, narrow width, and accessibility.

### Phase 6 — Benchmark and release candidate

- Repeat the stock comparison protocol.
- Fix regressions before adding features.
- Produce debug and release APKs only after all required checks pass.
- Document installation, default HOME selection, known limitations, and rollback.

## 11. Build, test, and coding standards

- Follow upstream `AGENTS.md`, `docs/BUILDING.md`, architecture, formatting, and test commands.
- Run the upstream project check script before declaring a task complete.
- Do not change Gradle, Kotlin, Java, SDK, or dependency versions without a concrete compatibility reason.
- Add unit tests for pure logic such as grid calculations, responsive breakpoints, settings mapping, and persistence.
- Test UI/device-specific behavior on an emulator first where possible, then on the physical MatePad Mini.
- Before every ADB operation, run `adb devices -l` and explicitly select the intended serial.
- Never wipe user data, uninstall Huawei system apps, disable system packages, or run destructive tests on the user's personal tablet.
- Do not install a debug APK over a release build without an explicit backup and test plan.
- Keep commits focused and explain any deviation from upstream architecture.

## 12. Required documentation

Keep these documents current:

- `docs/UPSTREAM.md` — source URL, MIT license, upstream remote, commit SHA, date, and local modifications.
- `docs/UPSTREAM-AGENTS.md` — original upstream agent instructions, preserved verbatim.
- `docs/ROADMAP.md` — current verified condition, pending checks, and prioritized next targets.
- `docs/device/HARMONYOS-43-BASELINE.md` — sanitized device/firmware facts and compatibility findings.
- `docs/performance/stock-baseline.md` — Huawei Home benchmark.
- `docs/performance/minipad-results.md` — MiniPad benchmark and comparison.
- `docs/INSTALL-HARMONYOS.md` — installation, default launcher selection, permissions, known limitations, and rollback.
- `docs/ASSET-LICENSES.md` — source and license for every bundled visual asset.

## 13. Definition of done

A task is complete only when:

- The project builds successfully.
- Relevant tests pass.
- No prohibited permission or dependency was added.
- Portrait and landscape behavior is verified for UI changes.
- No core launcher interaction regresses.
- Performance impact is measured or explicitly marked unmeasured.
- Documentation and asset attributions are updated.
- The user can return to Huawei Home without losing system functionality.

When uncertain, prefer the smallest reversible change. Never invent device compatibility or benchmark results.

## 14. Current MiniPad working-tree snapshot (2027-01-02)

Read [`docs/ROADMAP.md`](docs/ROADMAP.md) for the always-current verified/pending matrix and
[`docs/UPSTREAM.md`](docs/UPSTREAM.md) for local modifications before changing code. Status of the
current uncommitted working tree (on top of HEAD `7f1a8cd`):

- **Build gate:** `./tools/format.sh` and `ANDROID_HOME=$HOME/Library/Android/sdk ./tools/check.sh`
  pass (formatting, unit tests including `share/ScreenShareServerTest`,
  `analytics/UsageStatsTest`, `home/ClockCardTest`, `home/ScreenComfortTest`,
  `home/QuickControlsLogicTest` and `health/ZeppHealthTest`, debug + androidTest builds). The
  clean debug APK `app/build/outputs/apk/debug/app-debug.apk` (`./gradlew :app:clean
  :app:assembleDebug`) is versionName `0.37.1`, **4,557,736 bytes** (MD5
  `c86665bc49cd7a5d7607343b764310a9`, 2027-01-02; includes the Settings → Health direct local Zepp
  read with latest body composition, the launcher-local Health home widget, and the updated
  privacy policy covering the widget/body read and opt-in HMS Health Kit sync; the APK grew by
  ~1.36 MB from the prior 3,193,194-byte build because the official
  `com.huawei.hms:health:6.11.0.303` library is now bundled for the opt-in Health Kit sync; an
  incremental `assembleDebug` without `:app:clean` can inject ~1.3 MB of zip gaps into the same
  code — never report that inflated size as code growth; the earlier 2027-01-02 Health-only clean
  APK was 3,193,194 bytes with MD5 `fe6cbe052a4afd7d9e9a415c51590e82`, earlier builds were
  3,192,806 before that privacy text update and 3,149,722 / ~3.004 MiB on 2027-01-01 19:45 WIB
  with MD5 `3402dca1417e3ad1ed2e1f90d2cafd38` for the static clock card and Quick Controls
  bottom-note removal, 3,145,790 for the bottom-note removal, 3,147,550 for the compact polish,
  3,144,766 for the first reworked Quick Controls + brightness build, 3,147,638 for the
  flat/collapsible build, and 3,147,718 for the narrower 360 dp geometry; earlier rounds were
  3,755,434 bytes for expanded Quick Controls, 3,736,793 bytes for Screen comfort, and 3,718,893
  bytes for 2026-12-31). It declares the opt-in permissions
  `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`,
  `POST_NOTIFICATIONS`, `PACKAGE_USAGE_STATS` (optional special app-op), `SYSTEM_ALERT_WINDOW`
  (optional Display over other apps special access for Screen comfort/Ebook), `WRITE_SETTINGS`
  (optional Modify system settings special access for the Quick Controls brightness slider),
  `WRITE_SECURE_SETTINGS` (one-time ADB grant for Hide clock and Ebook greyscale), and
  `ACCESS_NETWORK_STATE` contributed by the bundled official HMS Core Health Kit SDK; verified
  with `aapt2 dump permissions`. The 2027-01-02 body/Health-widget debug build was installed on
  the physical MatePad Mini with `adb install -r` and verified (body card and temporary widget
  placement); the final clean 4,557,736-byte APK was built after the final privacy text edits and
  has not yet been installed. The 2027-01-02 3,193,194-byte Health build was installed on the
  disposable Android 14 / API 34 emulator and on the physical MatePad Mini with `adb install -r`
  (verified against real Zepp later on 2027-01-02); the earlier 2027-01-01 19:45 build
  (3,149,722 bytes, static glass clock card) and the earlier 19:10 build (3,145,790 bytes) were
  verified on both
  for the Quick Controls bottom-note removal, and the 18:31 compact polish build (3,147,550
  bytes) was installed the same way (the tablet install showed the HarmonyOS unknown-sources
  warning, continued with CONTINUE). A clean reinstall was done on 2026-12-31
  because the old install was signed with a different debug certificate
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`); the owner approved a clean reinstall without backup, and
  subsequent `adb install -r` updates work with the new certificate.
- **Local screen share (implemented and device-verified on Android 12 / API 31, 2026-12-26):**
  Settings → **Screen share** (`settings/ScreenSharePage.kt`) starts a user-consented
  `MediaProjection` foreground session (`share/ScreenShareService.kt`, `exported=false`,
  `foregroundServiceType="mediaProjection"`) that serves a self-contained browser viewer page,
  throttled downscaled (max 1280 px) MJPEG stream and manual clipboard exchange over a local
  ephemeral-port HTTP server (`share/ScreenShareServer.kt`) on private/site-local IPv4 addresses
  with a random per-session token, IP-literal/localhost Host check, at most 2 stream viewers and
  64 KiB clipboard text in memory only. A visible ongoing notification has Stop and opens Settings;
  capture starts only after Start + Android screen-capture consent, registers its callback before
  VirtualDisplay (API 34+ rule), attaches the ImageReader listener only while a viewer is
  connected, and stops on Stop/revoke/onDestroy. Local HTTP is unencrypted (documented);
  `POST_NOTIFICATIONS` is asked on Android 13+ before consent. Permissions and justifications are
  recorded in `docs/PERMISSIONS.md`. On the MatePad Mini the working-tree debug APK was installed
  with `adb install -r`; the consent dialog ("Allow MiniPad to record/project the screen?") and
  ALLOW/foreground notification (STOP SHARING action, URL) were verified, tokenized viewer URL
  returned HTTP 200 and the stream produced continuous 800x1280 JPEG frames (1280x800 during
  temporary landscape rotation, restored), a third viewer got `503 Service Unavailable` while two
  streams ran, browser clipboard POST appeared in Settings and Settings Send round-tripped via
  `/clipboard`, and Stop from Settings and Stop from the notification both removed the service and
  active notification with the port refusing connections, idle Settings UI, no MiniPad crash in
  logcat, and default HOME/prefs/7-app dock unchanged. Not verified on the API 31 tablet:
  Android 13+ notification permission prompt, Android 14+ FGS type behavior, system-initiated
  capture revocation, interactive desktop-browser GUI playback/buttons (endpoints tested with curl
  from the paired Mac), attach/detach capture gating instrumentation, and active-session
  memory/CPU/battery measurements.
- **Health — direct local Zepp read, body composition + Health home widget, no Health Connect (implemented 2027-01-02; emulator-verified and physically verified on the MatePad Mini against real Zepp):** Settings → **Health** (`settings/HealthPage.kt`, `health/ZeppHealth.kt`, `health/ZeppClient.kt`, `SettingsUi.kt` `HEALTH`, new code-drawn `heart` symbol, English-only `health_*` strings, manifest package `<queries>` for `com.huami.watch.hmwatchmanager` and `com.huawei.health`) reads recent activity, main sleep, heart and latest body measurements directly from the installed Zepp app by sending sequential explicit read-only ordered broadcasts (`com.huami.health.mcp.EXPORT_DATA`, extra `mcpRequest`) to Zepp's exported `com.huami.health.matrix.context.broadcast.McpBroadcastReceiver` (JSON-RPC `tools/call` `getActivity`/`getMainSleep`/`getHeart` plus argument-free `getProfile`, inclusive last 7 days, 20 s timeout), parsing `result.content[0].text` and showing ACTIVITY / SLEEP / HEART / **Body & composition** panels (weight, BMI, body fat, lean/muscle/bone mass, moisture, protein, visceral fat, height, age, gender, measurement date from `getProfile` top-level profile + `lastBodyMeasurement`; `getBodyMeasurements` returned empty records/trend, so only the latest measurement is shown and no history/trend is claimed), averages/daily rows/zones/stages/vitals, Refresh, Export (user-triggered local Markdown via Android share sheet), Open Zepp/Open Huawei Health rows, and truthful privacy/Huawei-limitation notes. Uses **no Health Connect, no Zepp login, no new permission, no service, no storage, no network and no Huawei Health read/write**; data stays in memory for that Settings session. **Health home widget** (`health/HealthWidgetModel.kt`, `home/HealthWidget.kt`, `model/Store.kt` `isHealth`, `MainActivity` wiring, `HomeMenus.addHealth()`, resizable 1×2 default/1×1 min via `WidgetFlow`, excluded from dock in `DragController`, schema `action: health`): launcher-local static glass card showing real metrics (Steps, Sleep, Heart latest resting/average, Weight, Active energy), Refresh icon, tap-to-open Settings → Health, loading/partial/missing/timeout/generic/empty states; reads Zepp only on first appearance, `onResume` when in-memory data is older than `HEALTH_WIDGET_STALE_MS` (5 minutes), or explicit Refresh; no storage/network/background worker. Huawei Health (`com.huawei.health`) restricts direct provider/bridge callers to allowlisted signed apps and its Health Connect integration exposes no read permission for this data, so the page documents that limitation and never attempts to bypass it (no root/private-data/signature/UI-automation hacks); Open Huawei Health only launches the app if installed. Pure request/parser/formatting/widget logic covered by `health/ZeppHealthTest`. **Emulator (Android 14 / API 34, 2027-01-02):** missing-Zepp error state ("Zepp is not installed on this tablet"), Refresh and both source rows rendered; after installing a temporary stub receiver implementing the recorded protocol, Refresh produced the three app-originated ordered broadcasts and rendered all activity/sleep/heart sections; stub uninstalled, no MiniPad crash. The Zepp protocol itself was verified on the physical MatePad Mini via ADB shell earlier (2027-01-02) for `getActivity`/`getMainSleep`/`getHeart` and date-range rules, and `getProfile` returned live body data. **Physical MatePad Mini (Android 12 / API 31, attached later on 2027-01-02, Health debug APK installed with `adb install -r`):** Settings → Health loaded real Zepp v10.11.4-play data from the app — ACTIVITY averages/daily rows/zones, SLEEP time/duration/stages/vitals, HEART average/range/resting; the body/widget build rendered the Body & composition card (Weight 49.05 kg, BMI 19.2, body fat 11%, lean 43.89, muscle 41.82, bone 2.07, moisture 61%, protein 24%, visceral fat 2, height 160 cm, age 33, gender Male, dated Sat, Jan 2); a temporary Health home widget placed beside the installed Readest Bookshelf widget at (4,1,1,2) showed Steps 1833, Sleep 5h 26m, Heart 48 BPM, Weight 49.05 kg and Active energy 29 kcal in light and dark portrait, and tapping it opened Settings → Health; Refresh re-fetched; Open Zepp launched `com.huami.watch.hmwatchmanager/com.xiaomi.hm.health.activity.MainTabActivity` and Open Huawei Health launched `com.huawei.health/com.huawei.health.MainActivity`, with Back returning to the open Health page; after force-stopping Zepp the page showed the graceful error "Zepp returned no data (result 0)" with Refresh (no crash); relaunching Zepp and returning to Health restored reads with Zepp backgrounded; no MiniPad crash in logcat, Huawei Health only launched (not modified), temporary layout restored, Huawei Home remained default HOME. Not yet verified: on-device 20 s timeout path (force-stopped Zepp returned immediate result 0), widget landscape/1×1 resize/long-press menu/error states on the physical tablet, Zepp-foreground-while-MiniPad-reads timing, non-English strings, and resource impact.
- **HUAWEI Health Kit write/update/delete/read/sync (implemented 2027-01-02; JVM-tested and compiled against `com.huawei.hms:health:6.11.0.303`; awaiting `app/agconnect-services.json` for on-device auth & sync):** `settings.gradle.kts` adds `https://developer.huawei.com/repo/`, `build.gradle.kts` adds `com.huawei.agconnect:agcp:1.9.6.301`, and `app/build.gradle.kts` adds `com.huawei.hms:health:6.11.0.303` (applying `com.huawei.agconnect` automatically when `app/agconnect-services.json` exists, git-ignored). The bundled library adds `ACCESS_NETWORK_STATE` to the merged manifest and ~1.36 MB to the clean debug APK (now 4,557,736 bytes); it can use HMS Core auth/network only after configuration/authorization, and until then the section shows **Setup needed**. `health/HealthWriter.kt` defines the vendor-agnostic `HealthWriter` interface, typed `HealthValue` (`IntValue`/`FloatValue`), timestamp validation (`> 2014-01-01T00:00:00Z`), ownership enforcement (`callerPackage == ownerPackage`), and idempotency matching; `health/HuaweiHealthKitWriter.kt` implements `DataController` insert/update/delete/read/today+daily summation/`syncAll()`/`clearAll()`, checks `AGConnectInstance` `client/app_id` (so missing `agconnect-services.json` shows **Setup needed** instead of triggering HMS Core Error 102 `UpdateStubActivity`), requires an interactive `Activity`, enforces awake/unlocked screen + `FLAG_KEEP_SCREEN_ON`, and enqueues transient failures in `health/HealthWriteQueue.kt`; `health/ZeppToHealthMapper.kt` maps `ZeppHealthSnapshot` for **Settings → Health → Huawei Health Kit Sync** (`settings/HealthPage.kt`, `SettingsUi.kt`). Unit-tested in `health/HealthWriterTest.kt`; see `docs/HEALTH-KIT-SETUP.md` (debug SHA-256 `70:95:CC:FE:F3:0D:E2:F3:D1:18:AE:16:6C:58:69:58:1D:3F:ED:89:B0:69:48:1F:6A:F0:86:BB:F5:8F:A5:D8`, package `dev.vulcanlauncher`, internal testing target). Updated debug APK installed on MatePad Mini (`7HBBB26519201978`) on 2027-01-02; live Huawei ID authorization and `insert() -> syncAll()` remain pending until `app/agconnect-services.json` is placed.
- **Dock defaults and migration:** fresh layouts default to seven dock columns
  (`Looks` `dockCols=7`, synced in `docs/schema/vulcan-backup-2.json` and `LooksTest`); existing
  installs that never stored `dockCols` keep four columns through the one-time `defaultsDock7`
  migration, and explicit stored values are untouched. Fresh layouts choose initial dock apps by
  resolving generic Android roles in `home/DefaultLayout.kt` (Phone, Messages, Browser, Photos,
  Calendar, Camera, Files, then Clock/Music/Email/Maps/Calculator/Contacts fallbacks; no hard-coded
  packages), deduped and capped at `looks.dockCols`. Messages/Notes do not resolve generically on
  the MatePad Mini and need manual picker selection.
- **Dock editing:** Settings → Dock → **Dock apps** (`settings/HomeSheets.kt` `dockAppsRow()` /
  `pickDockApps()`) uses `appSwitches(..., max = dockCols × dockPages)` to tick up to capacity and
  `arrangeApps(..., columns = dockCols, pageRows = 1)` to order the selected apps. `home/DockPlan.kt`
  `dockAppItems()` / `planDockApps()` applies the edit: widgets/non-app dock items, unresolved dock
  apps (absent from the installed-app map, e.g. locked Private Space) and existing label/icon
  overrides are preserved; unchosen **installed** apps are removed from the dock only, never
  uninstalled. **Caller invariant:** pass `repo.apps.values` (all installed apps), not just the
  chosen list, as `planDockApps`'s `apps` map; passing only chosen apps caused unchosen old dock
  apps to be preserved as unresolved and was fixed on 2026-12-26. Dock columns/pages and dock app
  edits respect `lockLayout` via Settings' own `ensureLayoutUnlocked()` sheet. The fixed build was
  installed on the MatePad Mini, and a saved Dock apps edit on device changed `layout.xml` to 6
  dock apps (Contacts, Maps, ChatGPT, Photos, Notepad, Brave), confirming unchosen old dock apps
  are now removed. After the 2026-12-31 clean reinstall, the Welcome flow (Get started → Start
  fresh → Make it yours with MiniPad Glass / Follow phone dark / Grid → Continue) produced 1 home
  page and a fresh 7-app dock resolved from generic roles: Contacts, GBox, Aloha, Photos,
  Calendar, Camera, Files (home tiles: Email, Settings, Huawei Home shortcut); fresh-install
  7-icon layout is therefore verified, while dock drag/reorder and multi-page dock paging remain
  unverified.
- **Gesture defaults:** `model/Actions.kt` `GESTURE_DEFAULTS` sets `g_swipeUp=drawer`,
  `g_swipeDown=quickcontrols`, `g_swipeUp2=none`, `g_swipeDown2=none`, `g_swipeLeft=analytics`,
  `g_swipeRight=now` (schema synced, `LooksTest` covers defaults; explicit stored `g_swipe*`
  values are untouched). Swipe up from home background opens the App Library-style drawer; swipe
  down on home background opens **MiniPad Quick Controls** (the search pill and drawer search
  still reach search, and `search` remains remappable); swipe left past the last page pulls
  **Screen Time** in from the right edge (the app drawer remains reachable by swipe up or by
  remapping); swipe right on the first page opens Now. Top-edge/status bar swipes remain HarmonyOS
  Notification/Control Center; `HomeRoot.inGestureStrip` deliberately does not intercept that
  mandatory system gesture area. All actions remain remappable in Settings → Gestures.
- **Nexora mark (implemented 2027-01-01):** original rounded white N + aqua spark on a
  deep-navy → azure → aqua gradient replacing the upstream sunset in
  `res/drawable/ic_launcher_background.xml`/`ic_launcher_foreground.xml`, Welcome `NexoraMarkView`
  draw-in, search-pill `NexoraMark` adaptive tones, `tools/export-logo.py`, and regenerated
  `docs/icon.svg`/`icon.png`/`apple-touch-icon.png`/`favicon.ico`/Fastlane icon; no Apple assets,
  fonts, or new permissions; attribution updated in `docs/ASSET-LICENSES.md`, `PRODUCT.md`,
  `DESIGN.md`, and `docs/BUILDING.md`. Generated exports inspected; on-device visual checks
  (launcher icon in Huawei Home app list, search pill, Welcome draw-in on fresh install) pending.
- **MiniPad Quick Controls (implemented 2026-12-31, reworked and compact-polished 2027-01-01;
  emulator-verified and physically verified on the MatePad Mini):** remappable `quickcontrols`
  action (`controls` original symbol), default `g_swipeDown=quickcontrols`, `home/QuickControls.kt`
  (`QuickPanel`, `OverlayKind.QUICK`) — a launcher-local **right-anchored floating translucent
  glass** panel of real controls only (static `glassFace`, max width 360 dp, 8 dp top/right
  margins, 32 dp radius, fillOpacity 0.60, 10 dp padding, 38 dp circular tiles; narrow widths
  drop four-tile rows to two columns). On MiniPad Glass the sheet is the only background: modules
  draw no card backgrounds and the sheet has no elevation because Android's shadow layer rendered
  as a visible inner rectangular box on the translucent face; the sheet wraps its content (`-2`
  with a `BoundedScrollView` capped to the available height) so hiding sliders visibly shrinks the
  panel instead of leaving an empty bottom area. Inside the 360 dp sheet the four icon columns are
  about 83 dp apart (icon-edge gap ~45 dp, ~20% tighter than the earlier 420 dp sheet). Header:
  live clock/date, battery, Settings, Close. Media card: artwork, title/artist,
  Previous/Play-Pause/Next, and a scrubber when `METADATA_KEY_DURATION > 0`
  (`PlaybackState.position`, `seekTo`, `formatQuickTime`), using the existing Now/BadgeService
  notification-access session API (explanation + Settings button when access is off).
  **Volume & screen** card: four tappable icon items (Volume, Brightness, Reduce white point,
  Paper warmth) showing live percentages; tapping one reveals a horizontal slider row below
  (accordion: one open at a time, tapping the active icon collapses it; 0-85%/0-50% comfort rows
  backed by `ScreenComfort`) plus **Minimum nits** and **Ebook greyscale** presets. Brightness
  slider: reads `Settings.System.SCREEN_BRIGHTNESS` (0-255 as percent) and writes manual mode +
  clamped 1-255 while dragging under optional `WRITE_SETTINGS`; when not allowed the revealed row
  shows a disabled slider, the notice "Modify system settings is not allowed, so brightness cannot
  change yet." and **Allow brightness control** opening `Settings.ACTION_MANAGE_WRITE_SETTINGS`;
  Settings → Permissions has a **Modify system settings** row. Overlay-denied notices + **Allow
  display access** appear inside the revealed Reduce white point/Paper warmth rows. Slider drags
  call `requestDisallowInterceptTouchEvent(true)` so the ScrollView does not steal them. Tapping
  outside the sheet closes the panel and an upward swipe closes it (swipe-up over scrollable
  content scrolls instead of closing). Wi-Fi state subtitles are shortened to "On · hold" / "Off ·
  hold" and Timer's to "Clock timers" so they fit the tighter columns without ellipsis; the
  bottom explanatory note was removed (2027-01-01) so the sheet ends cleanly after the icon grid. Three groups of circular tiles:
  Connectivity (Flashlight, Wi-Fi, Bluetooth, Airplane mode), System (Sound, Display, Battery,
  Focus), Quick actions (Screen Time, Timer, Calculator, Screen share). Tile icons/subtitles
  follow live state via `Settings.Global.WIFI_ON`/`BLUETOOTH_ON`/`AIRPLANE_MODE_ON`
  (ContentObserver), `AudioManager.ringerMode`, battery level/charging (runtime receiver),
  `NotificationManager.currentInterruptionFilter`, and the torch callback; `MainActivity.onResume`
  refreshes an open panel. Wi-Fi tap opens `Settings.Panel.ACTION_WIFI` (Settings fallback) and
  hold opens `ACTION_WIFI_SETTINGS` (full network list); Sound tap/hold opens volume panel/sound
  settings; Battery/Focus/Timer hold shortcuts; all tiles open real settings pages/apps or local
  panels with honest fallbacks; calculator has a `calc` package/class fallback; no fake switches,
  no new service, top edge stays HarmonyOS. Pure helpers `formatQuickTime`, `brightnessPercent`,
  `brightnessWriteValue`, `calculatorCandidate` covered by `QuickControlsLogicTest`. **Verified
  (2027-01-01, emulator Android 14 / API 34 dark landscape):** flat single-sheet panel with no
  card boxes and no inner rectangle (removing elevation fixed the rectangular shadow layer),
  content-wrapping height, tap-icon collapsed slider rows, Volume reveal, scrolling content
  without dismissal, outside-tap and swipe-up dismissal, restored 193/mode 0/`WRITE_SETTINGS`
  default and 12/15 volume, no crash (brightness denied/Allow flow and drags had been verified
  earlier on the reworked panel);
  earlier flows retained (Wi-Fi tap/hold, live refresh, Sound, Timer, Calculator toast, Screen
  Time, live tiles, Close/Back, `HomeStateCheck` passed on the 17:42 build). On the 18:31 final
  360 dp build: clean single sheet, no inner box, 4-column spacing ~83 dp (icon gap ~45 dp), Wi-Fi
  subtitle "On · hold" no longer truncated, outside tap closed. **Verified physically (MatePad
  Mini, Android 12 / API 31, 2027-01-01, light portrait 1600x2560 @380 dpi):** the 18:23 build
  showed one clean glass sheet fitted to content (no empty bottom area, no card boxes, no inner
  rectangle), collapsed slider rows, Volume reveal at `[640,797][1407,840]` and re-tap collapse,
  Brightness reveal (enabled), outside-tap and swipe-up close (earlier collapsible build), earlier flows retained (active
  iNews media card, Calculator `com.huawei.calculator/.Calculator`, Wi-Fi hold
  `Settings$WifiSettingsActivity`, live tiles); the 18:28 narrower build showed the 360 dp sheet
  with 328 dp content and ~83 dp icon spacing on the tablet, exposing truncated Wi-Fi/Timer
  subtitles that the final 18:31 string build shortened. On the 19:10 build the bottom
  explanatory note was removed (string `quick_settings_note` also removed): emulator dark
  landscape and tablet light portrait screenshots after scrolling to the end showed the sheet
  ending cleanly after the Quick actions row with no note text, untruncated "On · hold" and
  "Clock timers", and no MiniPad crash. Not yet verified: media transport/seek taps, tablet
  dark/landscape appearance of the compact panel, tablet brightness/comfort slider drags in the
  new revealed rows, tablet hold shortcuts beyond Wi-Fi, automatic-brightness initial state,
  non-English strings, resource impact.
- **Screen comfort + Ebook greyscale in Quick Controls (implemented 2027-01-01; emulator- and
  physically verified on the MatePad Mini):** new launcher-local `home/ScreenComfort.kt` (logic adapted from the
  owner's LumenMini utility, `id.rendy.lumenmini`; no LumenMini assets or dependencies imported)
  and a **Screen comfort** card after the volume control in `home/QuickControls.kt`. Two
  touch-through `TYPE_APPLICATION_OVERLAY` windows (black dim 0-85%, warm paper tint 0-50%) use
  `LayoutParams.alpha` (never `View.alpha`) and the Android 12+ combined-touch-opacity cap from
  LumenMini, so touches still pass through; the launcher uses no service, notification, polling,
  sensor, Accessibility, or background work. Levels persist in the launcher-private
  `screen_comfort` SharedPreferences and `MainActivity.onResume` calls `ScreenComfort.sync` to
  reattach them; zero levels or missing overlay access detaches/rejects the windows. **Minimum
  nits** sets dim 85%, warmth 0, Ebook off. **Ebook greyscale** sets dim 85%, warmth >=15% and
  writes Android's `Settings.Secure` monochrome display correction
  (`accessibility_display_daltonizer=0`, `..._enabled=1/0`), requiring the existing one-time ADB
  `WRITE_SECURE_SETTINGS` grant plus overlay access; without the grant it shows an ADB setup
  dialog and changes nothing, and turning Ebook off clears the levels and monochrome.
  `ScreenComfort.sync` also clears a stale Ebook flag if Android's monochrome was turned off
  outside MiniPad. New manifest permission `SYSTEM_ALERT_WINDOW` (optional special access, off
  until allowed); Settings → Permissions gained a **Display over other apps** row and an honest
  Screen comfort/Ebook note; new English strings only. Emulator (Android 14 / API 34, fresh build):
  Screen comfort card and both presets rendered; overlay access initially off showed the
  explanation/Allow display access button and opened Android's Display over other apps page;
  after `appops set ... SYSTEM_ALERT_WINDOW allow` and Back the panel refreshed; Minimum nits
  persisted dim 85/warmth 0/ebook false and added two overlay windows; Ebook without
  `WRITE_SECURE_SETTINGS` showed the setup dialog with the exact `pm grant` command; after
  `pm grant`, Ebook persisted dim 85/warmth 15/ebook true, wrote daltonizer mode 0/enabled 1 and
  showed the On state; toggling Ebook off restored dim 0/warmth 0/ebook false and
  daltonizer enabled 0; sliders changed 40%/15%, touches passed through to Quick Controls and the
  X close button, the overlays stayed over another app, and returning sliders to 0 removed the
  windows (0 launcher overlay windows); Settings → Permissions showed the Display over other apps
  row and comfort note; `HomeStateCheck` passed, no MiniPad crash in logcat, and emulator
  `SYSTEM_ALERT_WINDOW`/`WRITE_SECURE_SETTINGS` were reset to default/revoked with prefs zeroed
  and daltonizer off. **MatePad Mini (Android 12 / API 31, 2027-01-01, 1600x2560 @380 dpi, dark
  portrait):** installed the 2027-01-01 working-tree APK (`adb install -r`); Quick Controls
  Screen comfort card rendered after volume (pre-test `screen_comfort.xml` held dim 9% / warmth
  8% and was restored afterwards). With `SYSTEM_ALERT_WINDOW` at default, the card showed
  "Display over other apps is not allowed, so dimming and warmth cannot show yet." and **Allow
  display access** opened HarmonyOS's `com.android.settings/.Settings$OverlaySettingsActivity`
  ("Draw over other apps" list); Back returned to the still-open Quick Controls panel with the
  same off-state notice and no overlay windows. With the permission allowed, **Minimum nits**
  stored dim 85% / warmth 0% / ebook false; **Ebook greyscale** without
  `WRITE_SECURE_SETTINGS` showed the Setup needed dialog with the exact `adb shell pm grant
  dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS` command and changed nothing;
  after `pm grant`, Ebook stored dim 85% / warmth 15% / ebook true, wrote
  `accessibility_display_daltonizer=0` and `..._enabled=1`, and showed "Ebook greyscale: On";
  tapping Ebook off restored dim 0% / warmth 0% / ebook false and daltonizer enabled 0 and
  removed the overlay windows. Sliders set to 34% / 7% produced two `TYPE_APPLICATION_OVERLAY`
  windows with flags `NOT_FOCUSABLE NOT_TOUCHABLE` and alphas 0.289 / 0.0308; tapping the X close
  button and swiping down to reopen Quick Controls still worked through the overlays, the
  overlays stayed over Android Settings with Back returning home, and returning both sliders to
  0% removed them (0 launcher overlay windows). Settings → Permissions showed **Display over
  other apps** (Allowed during testing) and the Screen comfort/Ebook note with the ADB command
  and process-lifetime caveat; no MiniPad crash was observed (`HomeStateCheck` is emulator-only
  because the test APK is not installed on the tablet). Tablet state restored to the pre-test
  state: `screen_comfort.xml` dim 9% / warmth 8% (no Ebook key), `SYSTEM_ALERT_WINDOW` default,
  `WRITE_SECURE_SETTINGS` revoked, daltonizer mode -1 / enabled 0, night mode yes, portrait
  rotation 0, 0 overlay windows, Huawei Home still default HOME. Not yet verified: non-English
  translations of the new strings, process-death/reboot reattachment, the
  Ebook-stays-on-if-process-killed case, permission revocation while active, tablet
  light/landscape Screen comfort appearance, and memory/CPU/frame/battery impact.
- **MiniPad icon style (M2, implemented 2026-12-31; emulator-verified and partially physically
  verified):** new `iconStyle` choice in Settings → Look & feel → **MiniPad icon style** with two
  original code-drawn styles: **Outline** (default, fine rounded 2-unit strokes) and **Bold**
  (heavier 2.8-unit strokes and slightly larger dots). Implemented in `icons/SymbolStyle.kt`,
  `icons/Symbols.kt` (`SymbolStyle`), and `VulcanActivity.symbolStyle()`; the selected style is
  used by Settings/widget previews, home/action `GlyphIcon`s and action tiles, drawer/folder
  glyphs, Welcome and Quick Controls. Third-party app icons and the existing `IconPack` /
  `ThemedIcons` settings are unchanged; no new permission, library, or Apple/third-party asset
  was added. Schema synced and covered by `SymbolStyleTest`; `LooksTest` settings budget is now
  144. **Emulator (Android 14 / API 34):** Look & feel row/sheet previews rendered both styles;
  selecting Bold persisted `iconStyle=bold` and visibly bolded Settings sidebar, home gear tile
  and Quick Controls glyphs; switching back restored `outline`; `HomeStateCheck` passed.
  **MatePad Mini (Android 12 / API 31, 2026-12-31):** opening the sheet, selecting Bold
  persisted `iconStyle=bold` and updated Settings/sidebar previews, and switching back restored
  `outline`; no MiniPad crash in logcat. Not yet visually verified on the tablet: Bold home/Quick
  Controls glyphs and light/landscape appearance.
- **User-facing brand + profile photo + Huawei Account hand-off + macOS-inspired Settings layout
  (implemented and verified 2026-12-31):** the user-facing app label is **Nexora Launcher**
  (`app_name`, translatable=false) with the About text attributing MiniPad and Vulcan Launcher
  (MIT); the repository/codename remains **MiniPad**, docs/internal names stay MiniPad, and the
  package stays `dev.vulcanlauncher` so tablet updates, prefs, layout and default-HOME state are
  unchanged. Style/feature names such as **MiniPad Glass** and **MiniPad Quick Controls** stay.
  The Settings two-pane sidebar and narrow root open with a profile header — a bundled circular
  profile photo (`res/drawable-nodpi/profile_avatar.webp`, an owner-supplied photo cropped/resized
  to a 192px circular WebP, ~8 KB, with the original gradient-initial avatar kept as code
  fallback), the Android profile name and the **Huawei Account** subtitle — replacing the former
  standalone Huawei Account sidebar/list rows. Tapping the header calls `openHuaweiAccount()`,
  which hands off to Huawei's own Huawei ID account center (Personal info, Account security,
  Payment and purchases, Cloud, Find Device, Privacy center, Help, Settings, LOG OUT) via the
  exported Huawei intent `com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY` with
  `setPackage("com.huawei.hwid")`. MiniPad adds no permission, library, network call, account
  storage, or account data access; the avatar is bundled (not read from any account), and the
  name comes from `UserManager.getUserName()` on Android 14+ with the local string
  `settings_profile_default` ("Owner") on older versions. The sidebar
  search is a pill, the selected row is vivid blue with white text, root and child pages show a
  centred hero card (large original `settingsBadge`, page title, one-line description; depth-2
  pages keep a compact back-only bar instead of a duplicate title), and navigable/value rows
  carry a trailing chevron (`navChevron()`/`withChevron()`). New English strings
  `settings_profile_default`, `cat_tabs`, `cat_drawer_folders`, `cat_colors`, `cat_icon_pack`.
  **MatePad Mini (Android 12 / API 31, 2026-12-31):** verified dark portrait, light portrait and
  light landscape (1600x2560 / 2560x1600): profile header and "Owner" name visible, tapping the
  header opened the signed-in Huawei ID account center in `com.huawei.hwid`, Back returned to
  the still-open MiniPad Settings page, no MiniPad crash in logcat, default HOME/prefs/layout
  unchanged, night mode/rotation restored to dark/portrait. The later branded build
  (`aapt2 dump badging`: `application-label:'Nexora Launcher'`, package `dev.vulcanlauncher`)
  was updated over the tablet with `adb install -r`; dark and light portrait Settings showed the
  circular photo avatar, tapping it again opened Huawei ID / Back returned, `looks.xml` stayed
  unchanged (`iconStyle=outline`, no stored `g_swipe*`, default-layout flags only), Huawei Home
  remained default HOME, and night mode `yes` / portrait `user_rotation=0` were restored.
  **Emulator (Android 14 / API 34, disposable):** verified wide dark and light landscape with
  the photo avatar, depth-2 page back bar + hero, profile tap without Huawei ID shows "Huawei ID
  is not available on this device" with no crash, narrow single-pane (`wm size 480x800`) dark
  with profile header, and the About dialog showing "Nexora Launcher" with MiniPad + Vulcan
  Launcher (MIT) attribution; display override reset afterwards. Not yet checked: new-string
  translations beyond English, hero-card memory/frame-time impact.
- **Screen Time / App Analytics (implemented; iOS-style redesign installed and physically
  verified on Android 12 / API 31 on 2026-12-31):** left swipe past the last home page (new
  remappable action `analytics` with the `chart` symbol) or `HomeMenus.perform("analytics")` opens
  `home/Analytics.kt` (`AnalyticsPanel`, `OverlayKind.ANALYTICS`, right-edge slide-in,
  right-swipe/Back/Close to dismiss, home fade/mirror chrome state and system-bar palette). The
  default **Today** tab shows the day's total, a 24-hour stacked bar chart (right-side axis and
  00/06/12/18 labels) and a legend, plus an app list in two columns per row (icon, name, today's
  time) sorted by today's usage. A segmented **Today / 7 Days** toggle keeps the weekly summary
  (week total, today, daily average, 7-day bar chart, 2-column weekly app list). Categories come
  from `ApplicationInfo.category` via `UsageReader.usageCategoryOf`; when the system leaves
  categories undefined (normal for HarmonyOS apps on this tablet), the hourly chart/legend
  truthfully fall back to the top four apps today plus Other instead of showing all usage as
  Other. Pure aggregation lives in `analytics/UsageStats.kt` (`weekStarts`, `aggregateUsage`,
  `aggregateHourlyUsage`, `UsageCategory`) with unit tests in `analytics/UsageStatsTest.kt`;
  `UsageReader` checks `AppOpsManager` usage access and reads local `UsageEvents`
  foreground/background/screen-off events only when the panel opens/resumes; nothing is recorded
  or sent anywhere. Usage access stays opt-in: the panel explains when it is off and opens
  `Settings.ACTION_USAGE_ACCESS_SETTINGS` only on explicit tap; Settings → Permissions also shows
  a Usage access row and note. The hourly chart draws dotted horizontal grid lines at
  0/25/50/75/100% of the scale with axis labels only at 0/half/max, so a 60m scale also shows
  faint 15m and 45m lines; visually checked on the emulator (90m scale, dark landscape) and
  physically on the tablet (60m scale, dark portrait Today). Physically verified on the MatePad
  Mini: Today default with hourly stacked chart/legend/two-column app rows (dark + light,
  portrait + landscape 1600x2560 / 2560x1600), 7 Days toggle/weekly chart, swipe-left open and
  swipe-right/Back close, no MiniPad crash in logcat; Usage access was set `allow` there during
  testing. Emulator-verified only:
  denied-access explanation/Settings link, return-from-Settings refresh, `HomeStateCheck`, and
  category mapping with populated categories (tablet apps all had undefined category). Not yet
  verified: aggregation accuracy versus Android/Digital Wellbeing, and performance/memory.
- **Liquid-glass polish (implemented; emulator-verified and partially physically verified):**
  `ui/Glass.kt` adds an original static `GlassDrawable` (`glassColors` pure logic unit-tested in
  `ThemeTest`): translucent vertical gradient, clipped top sheen, bottom inner shade, gradient
  hairline rim and outline for elevation shadow, with no blur/bitmap/animation. Applied only on
  MiniPad Glass: compact home search pill (`home/SearchBar.kt`), dock capsule
  (`MainActivity.applyDockBackground`), glass drawer sheet and bottom search bar
  (`drawer/Drawer.kt`), folder windows and menus via `MainActivity.frost` when there is no Samsung
  view blur (with matching menu arrow `home/HomeMenus.kt`), and Now / Screen Time panels and
  grouped cards (`home/Now.kt`, `home/Analytics.kt`). Other looks keep their existing
  housing/surface drawing. Verified on the disposable Android 14 / API 34 emulator (light/dark,
  portrait/landscape, home, drawer, folder, menu, Now, Screen Time; `HomeStateCheck` passed) and
  physically on the MatePad Mini 2026-12-31 in dark mode (fresh home search pill and dock capsule,
  glass drawer sheet/search bar, long-press menu arrow/card, Now panel, Screen Time panel/cards)
  plus Screen Time in light mode and landscape. Folder windows and overall frame-time/memory
  impact remain unverified on the physical tablet.
- **Static glass clock card / M3 first step (implemented 2027-01-01; emulator-verified and
  partially physically verified):** on MiniPad Glass the clock home item now draws an original
  static liquid-glass card via `home/Glance.kt` (`glassClockView`, responsive `GlassClockLayout`,
  `glassBig(glanceStyle) = glanceStyle != "date"`, `clockCardCompact(heightDp) =
  heightDp < CLOCK_CARD_COMPACT_DP` where `CLOCK_CARD_COMPACT_DP = 112f`): large time, date and
  status/charging line (existing `Glance` update/tap semantics retained; time tap opens alarms,
  date tap opens calendar, long-press opens the item menu with Resize/Date only/Remove, and the
  `glanceStyle=date` date-only mode still works). Tall cards stack vertically; cards under 112 dp
  tall lay out in one compact horizontal row. Built from existing static `glassFace` (no blur,
  animation, wallpaper change, new permission, library, or service); non-glass looks keep their
  existing `plainClockView()`. Pure helpers covered by `home/ClockCardTest`. **Emulator (Android 14
  / API 34):** verified dark and light landscape 2x2 cards, date-only light, compact 2x1 dark
  landscape and dark portrait, long-press menu and Big clock/date toggle, resize frame and
  committed 2x1 resize, time tap→DeskClock, date tap→Calendar, no MiniPad crash; prefs/layout
  restored. **MatePad Mini (Android 12 / API 31, dark portrait 1600x2560 @380 dpi):** a temporary
  clock item in `layout.xml` rendered the static glass card (19:47, Friday, January 1 · Charging ·
  74%) with existing home/dock items; long-press menu and resize frame opened, no crash. The first
  scripted drag did not shrink the clock (stayed 2x2); tablet date-only toggle, landscape rendering
  and compact resize remain unverified on the physical tablet. Temporary tablet layout/looks were
  restored from backups after testing, Huawei Home remains default HOME, and the tablet returned
  to Huawei Home.
- **Device state (2026-12-31 clean reinstall; 2027-01-01 reworked Quick Controls + brightness
  testing, tablet attached):** Huawei Home
  (`com.huawei.android.launcher/.unihome.UniHomeLauncher`) is currently the system default HOME
  (`cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
  reports it with `isDefault=true`); MiniPad is installed and was launched explicitly
  (`am start -W -n dev.vulcanlauncher/.MainActivity`) for testing. Huawei Home remains installed
  and enabled, and MiniPad's **Huawei Home** home-screen shortcut opens the system Default home
  app picker. Device lock state/PIN is user-controlled; do not run destructive ADB commands or
  disable system packages. Fresh-install prefs verified 2026-12-31: `looks.xml` stores
  `minipadHuaweiShortcut=on`, `defaultsDock7=on` and default-layout flags, with no stored `g_swipe*`
  or `dockCols` keys (code defaults apply: `g_swipeDown=quickcontrols`, `g_swipeLeft=analytics`,
  `dockCols=7`); `layout.xml` has 1 page, 1 home row (Email, Settings, Huawei Home shortcut) and 7
  dock apps (Contacts, GBox, Aloha, Photos, Calendar, Camera, Files). After the 2026-12-31 M2/Glyph
  test the tablet `looks.xml` also stores `iconStyle=outline` (same as code default). The clean
  2027-01-01 19:45 working-tree APK (3,149,722 bytes, versionName 0.37.1, MD5
  `3402dca1417e3ad1ed2e1f90d2cafd38`, static glass clock card) is installed on the tablet via
  `adb install -r` and the emulator; the temporary clock `layout.xml`/`looks.xml` used for the
  tablet check were restored byte-for-byte from pre-test backups (`layout.xml` MD5
  `6543ba67de9eaf269de0bb0e73e4db9d`, `looks.xml` MD5 `2493f397de8c8597239c88e249f90c1e`)
  after `am force-stop`, and Huawei Home is still default HOME. At the end of the 2027-01-01
  Quick Controls verification the tablet was in light
  portrait (`user_rotation=0`, night mode `yes`), `screen_brightness=4` with manual mode 0
  (observed changing during the session; 15 at the start, 4 at the end), `WRITE_SETTINGS` allow
  (left as observed), `SYSTEM_ALERT_WINDOW` default, volume 4/15, `screen_comfort.xml` dim 0 /
  warmth 0 / ebook false, `accessibility_display_daltonizer` 0 / enabled 0, no overlay windows,
  Quick Controls closed, Huawei Home still default HOME; the emulator ended with brightness 193 /
  mode 0, `WRITE_SETTINGS` default, volume 12/15, Quick Controls closed. `WRITE_SECURE_SETTINGS` was granted on the tablet via
  `adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS` at the owner's
  request on 2027-01-01 (`granted=true`) so Ebook can be used automatically. Usage Access
  (`GET_USAGE_STATS`) is `allow` (enabled during Screen Time testing); `POST_NOTIFICATIONS` not
  granted. The old prefs/layout were intentionally removed by the approved clean reinstall. On
  2027-01-02 the 3,193,194-byte Health debug APK was installed on the disposable Android 14 /
  API 34 emulator and, after the tablet was attached later that day, updated on the physical
  MatePad Mini with `adb install -r`; Health was physically verified against real Zepp
  v10.11.4-play (read, Refresh, both source launches, force-stopped graceful error, restored
  background read). The body/Health-widget debug build was installed on the same tablet later on
  2027-01-02 with `adb install -r`: Settings → Health rendered the real Body & composition card
  from Zepp `getProfile` and a temporary Health home widget beside the installed Readest
  Bookshelf widget showed real Steps/Sleep/Heart/Weight/Active energy in light and dark portrait,
  with tap opening Settings → Health; no MiniPad crash appeared and the temporary widget layout
  was restored from backups. The emulator Health test used a temporary stub Zepp package
  (`com.huami.watch.hmwatchmanager`) that was uninstalled afterwards and the emulator was stopped
  after the test; no MiniPad crash was seen. Tablet state after the widget check: Huawei Home still
  default HOME, light portrait (`user_rotation=0`, night mode `no`), `layout.xml`/`looks.xml`
  restored to pre-widget MD5s `fa8cc0de81104673c622c9fd197950b5`/`7b6f3930bbbd44095f6c439823edfd03`,
  `com.huami.watch.hmwatchmanager` v10.11.4-play installed, `com.huawei.health` v17.0.11.300 only
  launched (not modified), MiniPad force-stopped, no permission changes were made by the Health
  test. The final clean 4,557,736-byte APK (including final privacy text and HMS Health Kit
  library) was built after that tablet check and has not yet been installed.
- **Pending / not yet verified:** Health page on-device 20 s timeout path (force-stopped Zepp
  returned an immediate empty result), Health widget tablet landscape, 1×1 resize, long-press
  menu and error states (light/dark portrait data and tap verified; pure widget model tested),
  non-English strings and resource impact (real-Zepp physical read including body + widget,
  background read, Refresh, source launches and force-stopped graceful error verified 2027-01-02,
  plus emulator missing-app + stub-receiver verification); local Screen share remaining paths (Android 13+ notification
  permission prompt and Android 14+ FGS type runtime behavior, system-initiated capture
  revocation, interactive desktop-browser GUI playback/buttons, attach/detach capture gating
  instrumentation, and active-session memory/CPU/battery); Screen Time remaining paths (physical
  tablet Usage access denied/revoked state and return-from-Settings refresh; aggregation accuracy
  versus system usage data; populated-category mapping; performance/memory) and static
  liquid-glass folder windows/frame-time/memory impact on the physical tablet; dock drag/reorder
  and multi-page dock paging inside the drawer; two-widget hosting lifecycle/rotation; Quick
  Controls media transport/seek taps, automatic-brightness initial state, tablet hold shortcuts
  beyond Wi-Fi, tablet dark/landscape reworked appearance; glass clock card remaining physical
  checks (tablet compact resize, date-only mode, landscape/light appearance, drag/scroll impact);
  Nexora mark on-device visuals; Bold icon
  style on the physical tablet's home/Quick Controls and light/landscape appearance
  (emulator-verified); Screen Time quarter-grid lines in light/landscape on the tablet
  (emulator-verified); Settings layout locale coverage beyond English and its frame-time/memory
  impact; new app-brand/Quick Controls/Health strings in non-English locales;
  split-screen/multi-window; hardware keyboard; stylus; system gesture navigation; Screen
  comfort/Ebook remaining paths
  (process-death/reboot reattachment and the Ebook-stays-on-if-process-killed case, permission
  revocation while active, tablet light/landscape appearance, non-English strings, memory/CPU/
  frame/battery impact); relaxed release APK size <= 3 MB goal (clean debug APK is 4,557,736
  bytes after bundling the official HMS Health Kit library, 2027-01-02; no release build
  produced); and the full three-trial
  performance/frame-timing/startup/memory/battery protocol versus Huawei Home (see
  `docs/performance/minipad-results.md`). Never claim these are met until measured on the
  physical tablet.
- **New 2026-12-31/2027-01-01 requests / ordered milestones:** MiniPad Quick Controls (M1), the
  original icon-style switch (M2, Outline/Bold; no Apple assets), the Screen Time quarter grid
  lines, the Huawei Account hand-off, the macOS-inspired Settings layout (profile header, pill
  search, blue selected row, hero cards, chevrons), the **Nexora Launcher** user-facing brand,
  the bundled owner-photo profile avatar, and the LumenMini-derived Screen comfort + Ebook
  greyscale Quick Controls integration, and the reworked top-right translucent Quick Controls with
  the system brightness slider are implemented and verified above, and the 2027-01-01 Quick
  Controls compact polish (single flat glass sheet with no module boxes or elevation shadow,
  content-wrapping height, tap-icon collapsible sliders, tap-outside/swipe-up dismissal, 360 dp
  panel with ~20% tighter icon spacing and unclipped Wi-Fi/Timer subtitles) is implemented and
  verified on the emulator and tablet as recorded above (earlier items on emulator and tablet as
  recorded). The first **M3** step — the static MiniPad Glass clock/date/status card — is
  implemented and emulator-verified with partial physical verification as recorded above. The
  2027-01-02 **direct local Zepp Health** page is implemented and verified on the emulator
  (missing-app and stub-receiver protocol paths) and on the physical MatePad Mini against real
  Zepp (data read, Refresh, source launches, background read, force-stopped graceful error), and
  the **Personal Super App** policy is recorded in sections 1–4, 8–9 of this file, `PRODUCT.md`,
  and the privacy/permissions docs. The 2027-01-02 follow-up added Zepp `getProfile` **Body &
  composition** in Settings → Health and a launcher-local **Health home widget** beside the
  installed Readest Bookshelf widget, with documentation/verification recorded above; the final
  clean APK is 4,557,736 bytes (MD5 `c86665bc49cd7a5d7607343b764310a9`) after the HMS Health Kit
  library and final privacy text. Still queued in `docs/ROADMAP.md`: remaining **M3** Home screen
  polish, **M4** remaining Settings polish, **M5** multi-screen/
  Overview polish with honest system limitations. True Stage Manager-style floating multi-window is not implementable by a launcher
  without prohibited overlay/Accessibility/privileged access; only real HarmonyOS split-screen/
  multi-window entry points/guidance and Overview polish are in scope.
- **Docs map:** `docs/ROADMAP.md` (verified condition + prioritized next steps),
  `docs/UPSTREAM.md` (upstream snapshot + every local modification), `docs/device/HARMONYOS-43-BASELINE.md`
  (sanitized device facts + verification log), `docs/INSTALL-HARMONYOS.md` (install/default HOME/
  permissions/rollback), `docs/PERMISSIONS.md`, `docs/ASSET-LICENSES.md`,
  `docs/ARCHITECTURE.md` (dock planning, usage analytics, settings files), `docs/performance/*`,
  `docs/privacy.html`, `docs/permissions.html`, and `app/src/main/res/raw/privacy_policy.txt`. Keep
  them in sync
  with each code change and record new verification or limitations truthfully.
