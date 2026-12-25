# Stock baseline — Huawei Home on MatePad Mini

Single-session snapshot collected on 2026-12-25 via ADB from the stock
`com.huawei.android.launcher` on HarmonyOS 4.3.0.118 (Android 12 / API 31, 1600x2560 at 380 dpi,
active 90 Hz mode). This is **not** the full three-trial comparison protocol required for release
acceptance; it is a Phase 0 reference and must be repeated under controlled conditions before any
performance claim.

## Conditions at capture

| Condition | Value |
|---|---|
| Firmware | `MLR-W09 4.3.0.118(C301E3R1P2)` |
| Battery | 4 %, charging |
| Brightness | 4 (manual) |
| Active display mode | 90 Hz (supported 60/90/120) |
| Orientation | Portrait (`ROTATION_0`), auto-rotate off |
| Launcher process uptime | 79,914,627 ms (~22.2 h) since last process start |
| Foreground | `com.huawei.android.launcher/.unihome.UniHomeLauncher` |
| Reboot before test | No |
| Trials | 1 snapshot |

## Memory (`dumpsys meminfo com.huawei.android.launcher`)

| Metric | kB | Approx. |
|---|---|---|
| Total PSS | 255,772 | ~249.8 MiB |
| Total RSS | 298,608 | ~291.6 MiB |
| Native Heap PSS | 30,495 | ~29.8 MiB |
| Dalvik Heap PSS | 10,754 | ~10.5 MiB |
| GL mtrack PSS | 91,752 | ~89.6 MiB |
| SwapPss dirty | 84,640 | ~82.7 MiB |

Raw header: `Pss 255772 / Private Dirty 139672 / Private Clean 26712 / SwapPss Dirty 84640 /
Rss 298608`.

## CPU

- `dumpsys cpuinfo`: `com.huawei.android.launcher` 0.4 % total (0.3 % user + 0.1 % kernel); system
  TOTAL 5.2 % at the sample.
- `top -b -n 1`: RES 197 MB, VIRT 45 GB, %CPU 0.0 at that instant, 1.6 % of memory.

## Frame timing (`dumpsys gfxinfo com.huawei.android.launcher`)

Cumulative stats since the launcher's stats window began (not a controlled interaction script):

| Metric | Value |
|---|---|
| Total frames rendered | 4,997 |
| Janky frames | 165 (3.30 %) |
| Janky frames (legacy) | 196 (3.92 %) |
| 50th percentile | 7 ms |
| 90th percentile | 13 ms |
| 95th percentile | 15 ms |
| 99th percentile | 26 ms |
| Missed vsync | 53 |
| Slow UI thread | 144 |
| Slow issue draw commands | 42 |
| Frame deadline missed | 165 |
| GPU 50th / 90th / 95th / 99th percentile | 3 / 11 / 11 / 13 ms |
| Pipeline | Skia (OpenGL) |

## Comparison targets from project rules (not yet measured for MiniPad)

- Release APK <= 3 MB (debug baseline upstream: 2.8 MB).
- MiniPad launcher process PSS at settled idle <= 30 MB; with two lightweight widgets <= 45 MB.
- Settings screen incremental PSS <= 25 MB.
- No network access, no background service, no polling loops, no continuous animation when hidden.
- Full comparison protocol requires reboot before each run, three trials per configuration, identical
  wallpaper/apps/widgets/brightness/sequence, and separate cold/warm HOME startup plus battery drain.

## Current status and next target

As of 2026-12-25, MiniPad has been installed and verified as default HOME on the MatePad Mini, but
the controlled three-trial comparison against this stock snapshot has **not** been run yet and no
performance budget is claimed as met. The next target is to repeat this baseline under the
controlled protocol with matched conditions for Huawei Home and MiniPad, recording settled idle PSS,
two-widget PSS, Settings incremental PSS, CPU, frame timing, cold/warm HOME startup, and battery drain
under `docs/performance/`. See [`minipad-results.md`](minipad-results.md) and
[`../ROADMAP.md`](../ROADMAP.md) for the full outstanding checklist.

## Limitations

- Battery was 4 % (charging); performance and power figures are provisional.
- Huawei Home was not reset to a controlled fresh state; home-screen content and wallpaper are the
  user's existing setup and are not reproduced here.
- Launcher process had been running ~22 h, so gfxinfo/cpu figures are cumulative samples, not
  per-interaction measurements.
- No widgets were added or verified for this snapshot; idle-with-widgets PSS remains to be measured.
