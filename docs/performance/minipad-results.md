# MiniPad performance results — status

Updated 2026-12-31. **No acceptance benchmark has been completed yet.** This file intentionally
records only verified facts and outstanding work; nothing below should be read as a claim that the
performance budgets in the project instructions have been met.

## Current condition

- Latest installed build on the device: the 2026-12-31 working-tree debug APK (versionName `0.37.1`,
  3.5 MiB / 3,718,893 bytes), clean-installed on the MatePad Mini on 2026-12-31 after the old
  differently-signed install failed `adb install -r` (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`; owner
  approved clean reinstall without backup), then updated in place with `adb install -r` through
  the latest Settings layout + Nexora Launcher label/photo-avatar build. It adds the local Screen Time panel
  (iOS-style Today hourly stacked chart with quarter dotted grid lines + 7 Days toggle with
  two-column app rows), static liquid-glass surfaces, the dock edits/gesture defaults, MiniPad
  Quick Controls, the original Outline/Bold MiniPad icon style, the Huawei Account settings hand-off through the Settings profile header (bundled owner-photo avatar), the Nexora Launcher user-facing label, and opt-in local Screen share. After the
  reinstall Huawei Home is the system default HOME; MiniPad was launched explicitly. Core Screen
  Time, static glass, and fresh-install flows were device-verified on Android 12 / API 31;
  active-session memory/CPU/GPU/battery use and Screen Time open/resume cost are **unmeasured**.
- Features active in that build: MiniPad Glass static surfaces (Lagoon backdrop drawn once, no live
  blur or wallpaper animation), compact bottom glass dock with a separate compact search pill above
  it, Settings → Dock → **Dock apps** content picker/reorder, seven-column default dock for fresh
  layouts (fresh 7-app dock verified on device), iPadOS-style gesture defaults (swipe up drawer,
  swipe down home-background MiniPad Quick Controls, swipe left Screen Time; top edge stays
  HarmonyOS notification/Control Center), MiniPad Quick Controls (real media/volume/torch/settings
  links only, no new permission), the original Outline/Bold MiniPad icon style (Settings → Look &
  feel), the permission-free Settings profile-header / Huawei Account hand-off to Huawei's own Huawei ID page (bundled circular avatar, device profile name),
  two-pane Settings, horizontal app pages inside the glass drawer,
  the same single home dock reused inside the drawer, and a Huawei Home default-picker shortcut
  tile. The pull uses translation/alpha only; no continuous animation runs when home is hidden.
  The installed build also has opt-in Settings → **Screen share** (local Wi-Fi HTTP/MJPEG viewer +
  manual clipboard bridge, foreground service only during an active session), runtime-tested on
  device for consent/stream/clipboard/rotation/Stop cleanup but not performance-benchmarked. The
  current working tree adds **Screen Time** (left swipe past the last page; local usage aggregation
  only when the panel opens/resumes behind the optional Usage access app-op; no storage, service,
  polling, or network), core-verified on the physical tablet on 2026-12-31. The 2027-01-01 working
  tree adds **Screen comfort + Ebook greyscale** in Quick Controls (launcher-process-local
  touch-through dim/warm overlay windows behind optional `SYSTEM_ALERT_WINDOW`, plus an explicit
  Ebook preset toggling Android's global monochrome color correction via the existing ADB
  `WRITE_SECURE_SETTINGS` grant; no service, notification, polling, sensor, or background work),
  emulator-verified on Android 14 / API 34 and physically core-verified on the MatePad Mini
  (Android 12 / API 31, dark portrait) on 2027-01-01; its memory/CPU/frame impact is
  **unmeasured** and its remaining tablet paths (process-death/reboot, light/landscape,
  permission revocation) are pending.
- Earlier commits `43bdd42` and `39fe4ca` plus the uncommitted working-tree dock/gesture changes
  were visually/interaction smoke-checked on device, but their memory/jank/battery impact is **not
  yet measured** through the controlled protocol. Those dock/gesture changes add no new permission,
  dependency, service, or continuous animation; measure before any acceptance claim.
- Default `blur` is off. No polling loop, dependency, or database was added. The working-tree
  Screen share feature adds four documented permissions (`INTERNET`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`) and one user-started
  `exported=false` media-projection foreground service; it does not run unless explicitly started
  and does not change the idle baseline's no-network behavior. Active-session CPU/GPU/memory/battery
  cost is **unmeasured**. Screen Time adds the optional `PACKAGE_USAGE_STATS` special app-op, no
  service and no storage; its synchronous on-open usage query cost is **unmeasured**. Screen
  comfort adds only the optional `SYSTEM_ALERT_WINDOW` special access (two process-local overlay
  windows only while levels are non-zero and the launcher process is alive) and Ebook reuses the
  one-time `WRITE_SECURE_SETTINGS` grant; no service or storage beyond launcher-private prefs, and
  its resource cost is **unmeasured**.
- These facts reduce risk but **do not replace measurement**.

## What has been verified

| Check | Result | Evidence |
|---|---|---|
| Network use limited to opt-in local Screen share | Manifest verified; Android 12 runtime smoke-verified | Earlier installed tablet build had no `INTERNET`; current working-tree `aapt2 dump permissions` lists `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS` (documented in `docs/PERMISSIONS.md` for local Screen share only) plus the optional special app-op `PACKAGE_USAGE_STATS` for local Screen Time, the optional `SYSTEM_ALERT_WINDOW` special access for process-local Screen comfort overlays, and the one-time ADB `WRITE_SECURE_SETTINGS` grant (Hide clock/Ebook greyscale). On the MatePad Mini (Android 12 / API 31) the session started only after Settings Start + system screen-capture consent, served a local-network HTTP viewer/stream + clipboard endpoints, and stopped cleanly from Settings and the notification (port closed). No remote server/telemetry; Android 13+/14+ runtime paths and active-session resource use unverified/unmeasured. Screen Time was core-verified on the MatePad Mini (Android 12 / API 31, 2026-12-31) with the granted Today/7 Days panel in dark/light and portrait/landscape; denied/revoked paths were emulator-verified, and it has no network access |
| No always-on foreground service added | Verified in manifest + device runtime smoke | Manifest declares upstream opt-in `NotificationListenerService` and `AccessibilityService` plus `share.ScreenShareService` (`exported=false`, `foregroundServiceType="mediaProjection"`), which starts only after explicit user action + system consent and shows an ongoing notification. On device `ScreenShareService` was foreground only during active sessions, and after Stop from Settings/notification `dumpsys activity services` showed 0 service records and 0 active `dev.vulcanlauncher` notifications; none runs automatically |
| Debug APK size | 3.56 MiB (3,736,793 bytes) current debug build | `app-debug.apk` after `./tools/check.sh` (working-tree Screen comfort/Ebook + Screen Time + glass + Quick Controls + M2 icon style + quarter-grid + Settings layout + Nexora Launcher label + profile avatar build, 2027-01-01; `aapt2 dump badging` shows `application-label:'Nexora Launcher'` and `aapt2 dump permissions` shows `SYSTEM_ALERT_WINDOW`; updated with `adb install -r` on the emulator and on the MatePad Mini on 2027-01-01, `lastUpdateTime=2027-01-01 01:31:35`); the Screen comfort/Ebook addition is about +17.9 KB with no new library, service, or asset; release APK not built yet |
| Visual/interaction smoke test on device | Portrait/landscape home with compact search pill above dock, drawer dock, Huawei Home picker shortcut, light/dark home, drawer, two-pane and narrow Settings checked manually on earlier builds; local Screen share consent/stream/clipboard/rotation/Stop flow checked on the installed Screen share build; 2026-12-31 clean install verified fresh Welcome + 7-app dock, dark static glass home/drawer/menu/Now/Screen Time, Screen Time Today/7 Days in dark/light and portrait/landscape; later 2026-12-31 builds verified MiniPad Quick Controls (dark portrait on tablet; light/dark and controls on emulator) and the M2 Outline/Bold icon-style switch (emulator + tablet Settings sheet/persistence/restore) plus Screen Time 15m/45m dotted lines (tablet 60m scale, emulator 90m scale) the Huawei Account settings hand-off / Settings profile header (tablet signed-in Huawei ID page opened/Back returned in dark/light portrait and light landscape; emulator wide dark/light, depth-2 back bar + hero, narrow dark, About attribution, unavailable toast), the bundled photo avatar; 2027-01-01 emulator verified Quick Controls Screen comfort/Ebook (permission-off prompt + Display over other apps page, Minimum nits, Ebook setup dialog/grant/On, Ebook off cleanup, slider touch pass-through, zero-level cleanup, Settings → Permissions row/note, `HomeStateCheck`, no crash) and later that day the tablet verified the same core flow in dark portrait (permission-off notice + Allow display access opening HarmonyOS `Settings$OverlaySettingsActivity`; Minimum nits 85/0; Ebook setup dialog without grant; after grant Ebook 85/15 + daltonizer mode 0/enabled 1; Ebook off cleanup; sliders 34/7 with two touch-through overlay windows; X/swipe pass-through and overlays staying over Android Settings; zero-level window cleanup; Settings → Permissions row/note; no observed crash; pre-test state restored) | ADB/curl verification recorded in `docs/device/HARMONYOS-43-BASELINE.md`. Local Screen share active-session memory/CPU/battery is **not** included in this smoke test. Screen Time denied/revoked + return-refresh paths were smoke-verified only on a disposable Android 14 / API 34 emulator; Screen comfort/Ebook were smoke-verified on the emulator and dark-portrait core flow on the MatePad Mini; physical aggregation accuracy, tablet light/landscape Screen comfort, process-death/reboot paths, and performance/memory are pending |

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
| Release APK size | <= 3 MB where feasible | Not built/measured (current debug 3.56 MiB / 3,736,793 bytes) |
| Settled idle launcher PSS | <= 30 MB | Pending controlled run |
| Two-widget launcher PSS | <= 45 MB | Pending widget setup + controlled run |
| Settings screen incremental PSS | <= 25 MB | Pending controlled run |
| Frame timing / jank | No repeatable regression vs Huawei Home on drawer open/scroll, folder open, rotation | Pending scripted comparison |
| HOME startup | Measure cold and warm start | Pending |
| Battery drain | Controlled longer run, no material regression; no unexplained idle CPU/wakeups | Pending |
| Widget lifecycle | Two widgets rotate/resize/update/restart cleanly | Pending device verification |
| Screen share | Consent, same-Wi-Fi viewer, clipboard, rotation, Stop cleanup work; active-session resource use measured and not excessive | Runtime flow verified on Android 12 / API 31 (2026-12-26: consent, notification, tokenized viewer/stream, clipboard POST/Send round-trip, rotation, 2-viewer cap, Stop from Settings/notification cleanup); active-session memory/CPU/battery unmeasured; interactive desktop-browser GUI and Android 13+/14+ paths unverified |
| Screen Time / App Analytics | Panel opens on left swipe; local totals/rows accurate; open/resume cost acceptable; verified on the physical tablet | Physical MatePad Mini smoke (Android 12 / API 31, 2026-12-31): swipe-left open, Today hourly stacked chart/legend (top-app fallback)/two-column app rows, 7 Days weekly summary, dark/light, portrait/landscape, swipe-right/Back close, no crash. Emulator smoke (Android 14 / API 34): denied explanation + Settings link, return refresh, `HomeStateCheck`. Aggregation accuracy comparison and memory/CPU/battery cost pending |
| Screen comfort / Ebook greyscale | Touch-through dim/warm overlays with combined-opacity cap; presets work; no service/polling; resource cost measured and not excessive | Core flow verified on the disposable Android 14 / API 34 emulator and dark portrait on the physical MatePad Mini (Android 12 / API 31, 2027-01-01): permission-off explanation + Display over other apps page, Minimum nits 85/0, Ebook setup dialog without grant, Ebook 85/15 + daltonizer mode 0/enabled 1 after grant, Ebook off cleanup, sliders (40/15 emulator, 34/7 tablet) with touch pass-through and overlays over another app, zero-level window cleanup, Settings → Permissions row/note, `HomeStateCheck` on emulator, no observed crash, state restored. Pending: tablet light/landscape, process-death/reboot reattachment, permission revocation while active, memory/CPU/frame/battery cost |
