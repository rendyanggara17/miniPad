# MiniPad performance results — status

Updated 2026-12-25. **No acceptance benchmark has been completed yet.** This file intentionally
records only verified facts and outstanding work; nothing below should be read as a claim that the
performance budgets in the project instructions have been met.

## Current condition

- Latest installed build: debug APK from commit `39fe4ca` (versionName `0.37.1`), 3.5 MB, on the
  MatePad Mini with MiniPad as default HOME.
- Features currently active: MiniPad Glass static surfaces (Lagoon backdrop drawn once, no live blur
  or wallpaper animation), compact bottom glass dock with a separate compact search pill above it,
  two-pane Settings, iPadOS-style horizontal drawer/Now gesture pulls, horizontal app pages inside
  the glass drawer (using the existing paged-drawer path), the same single home dock reused inside
  the drawer, and a Huawei Home default-picker shortcut tile. The pull uses translation/alpha only;
  no continuous animation runs when home is hidden.
- Commits `43bdd42` (drawer dock) and `39fe4ca` (compact search pill + Huawei Home shortcut) are
  installed and visually/interaction smoke-checked on device, but their memory/jank/battery impact
  is **not yet measured** through the controlled protocol. They add no new permission, dependency,
  service, or continuous animation; measure before any acceptance claim.
- Default `blur` is off. No new permission, `INTERNET`, service, polling loop, dependency, or
  database was added.
- These facts reduce risk but **do not replace measurement**.

## What has been verified

| Check | Result | Evidence |
|---|---|---|
| Offline / no network permission | Verified | `aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk` lists no `INTERNET` |
| No always-on foreground service added | Verified in manifest | Manifest declares only upstream opt-in `NotificationListenerService` and `AccessibilityService` components; neither runs unless enabled by the user |
| Debug APK size | `3.5 MB` debug build | `app-debug.apk` after `./tools/check.sh`; release APK not built yet |
| Visual/interaction smoke test on device | Portrait/landscape home with compact search pill above dock, drawer dock, Huawei Home picker shortcut, light/dark home, drawer, two-pane and narrow Settings checked manually | ADB screenshots during implementation |

## Preliminary single-session process snapshot (not an acceptance result)

Measured immediately after a debug reinstall and launch on the MatePad Mini (HarmonyOS 4.3.0.118,
battery about 32% and charging, night mode on, portrait). Caches and app list were still settling:

- `dumpsys meminfo dev.vulcanlauncher` TOTAL PSS: **85,816 kB** at that moment.
- The project goal for settled idle PSS is <= 30 MB, and <= 45 MB with two widgets. The preliminary
  number is above that goal, but it is **not comparable** to a settled-idle result (fresh install,
  no controlled settling period, no reboot) and is not comparable to the stock snapshot either.

## Why the stock comparison is not yet valid

- The existing [`stock-baseline.md`](stock-baseline.md) is a single-session Phase 0 snapshot taken
  at 4% battery, 90 Hz, portrait, without reboot. The protocol requires at least three trials per
  configuration after a reboot, with matched brightness, refresh-rate setting, wallpaper/app set,
  widgets, and test sequence. That comparison run is the first performance next target in
  [`../ROADMAP.md`](../ROADMAP.md) and remains pending.
- MiniPad has not yet been measured through that same three-trial protocol for:
  - settled idle PSS (and two-widget PSS),
  - CPU at idle and through scripted interactions,
  - frame timing/jank during drawer open, scrolling, folder open, and rotation,
  - cold and warm HOME startup,
  - controlled battery drain,
  - Settings process footprint.

## Required protocol before any acceptance claim

1. Charge the tablet, record firmware/battery/brightness/refresh/orientation/running apps.
2. Reboot before each run and use the same settling period for Huawei Home and MiniPad.
3. Run at least three trials per configuration; report median and range with raw output under
   `docs/performance/`.
4. Measure PSS, CPU, frame timing, HOME startup latency, and long-duration battery drain, separating
   launcher-process memory from system-wide memory.
5. Measure with two lightweight widgets hosted by the native launcher path, including rotation and
   provider update, and record Settings incremental PSS.
6. Fix any regressions before marking the release candidate done, and update this file with the
   real numbers and limitations.

## Next measurement targets (see `docs/ROADMAP.md`)

| Target | Goal | Status |
|---|---|---|
| Release APK size | <= 3 MB where feasible | Not built/measured (debug 3.5 MB) |
| Settled idle launcher PSS | <= 30 MB | Pending controlled run |
| Two-widget launcher PSS | <= 45 MB | Pending widget setup + controlled run |
| Settings screen incremental PSS | <= 25 MB | Pending controlled run |
| Frame timing / jank | No repeatable regression vs Huawei Home on drawer open/scroll, folder open, rotation | Pending scripted comparison |
| HOME startup | Measure cold and warm start | Pending |
| Battery drain | Controlled longer run, no material regression; no unexplained idle CPU/wakeups | Pending |
| Widget lifecycle | Two widgets rotate/resize/update/restart cleanly | Pending device verification |
