# AGENTS.md — MiniPad iPadOS-Inspired Launcher

## 1. Mission

Adapt the upstream **Vulcan Launcher** into **MiniPad**, a lightweight, tablet-first Android launcher for Huawei MatePad Mini running HarmonyOS 4.3.

The product goal is an iPadOS 26-inspired experience while preserving Android/HarmonyOS compatibility, responsiveness, privacy, and low resource use.

This is a launcher/theme project, **not** an operating-system replacement. Do not attempt to reproduce Apple's proprietary system code, assets, fonts, icons, or trademarks. Create original, legally usable visual assets inspired by broad design principles (translucency, rounded geometry, spacing, hierarchy), not copies of proprietary assets.

## 2. Upstream source and license

**Important when installing this file:** the upstream repository already contains its own root `AGENTS.md`. Before replacing the root file with this project-specific version, preserve the original as `docs/UPSTREAM-AGENTS.md`. Read it and keep its build, testing, formatting, architecture, safety, and contribution rules. If any upstream rule is stricter than this file, follow the stricter rule. Do not silently discard upstream instructions.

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
- Prefer platform Android APIs and existing upstream patterns.
- Do not introduce Jetpack Compose, AndroidX, third-party runtime libraries, WebView, networking, analytics, ads, crash-reporting SDKs, or remote configuration without first documenting the need and obtaining explicit project-owner approval.
- Keep the launcher offline-first. Add `android.permission.INTERNET` only for a concrete feature with a
  documented need and user-facing explanation; the project owner allowed permissions in principle on
  2026-12-25, but the current default build stays offline unless such a feature is added and documented.
- No database unless a feature demonstrably requires one. Prefer existing persistence mechanisms.
- No foreground service, background service, polling loop, or scheduled worker for cosmetic features.
- Use native Android `AppWidgetHost`/`AppWidgetManager` support already present in the upstream project; do not build a parallel widget engine.
- Keep Settings Hub inside the launcher unless there is a strong technical reason to split it into another APK. Avoid a second app process.
- Do not create an Angular, React, Flutter, or Capacitor layer for launcher UI.
- Keep package identity, signing, min/target SDK, and build tooling aligned with upstream unless a verified HarmonyOS compatibility issue requires a change.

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

Initial targets for the MiniPad process:

- Release APK: aim for <= 3 MB where feasible; do not compromise functionality solely to hit this number.
- Launcher process PSS at settled idle: aim for <= 30 MB.
- Launcher process PSS with two lightweight widgets visible: aim for <= 45 MB.
- Settings screen process PSS: aim for <= 25 MB incremental/observed app process footprint, measured consistently.
- No persistent background service.
- No periodic polling for clock, battery, weather, or system state when event-driven updates are available.
- No network access.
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

- Preserve upstream permission minimization. Do not request permissions without a concrete feature
  that needs them. The project owner allowed permissions in principle on 2026-12-25 (including
  Usage Access and network access), but every added permission still requires a written
  justification, user-facing explanation, and update to `docs/PERMISSIONS.md`.
- Never add contacts, location, notification listener, accessibility, or storage permissions for
  convenience; request them only when the user opts into the feature that needs them.
- Optional permissions must be off until the user explicitly enables the feature.
- Do not collect, transmit, or log personal data.
- Do not add analytics, telemetry, ads, crash reporting, or remote assets.
- Do not request Accessibility access just to imitate iOS gestures or draw visual overlays.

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
