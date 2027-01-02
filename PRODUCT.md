# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
People leaving a heavy or untrusted launcher: Nova first, and also Lawnchair and Octopi. They depend on that depth (grids, gestures, icon packs, drawer groups, backups) but no longer want ads, trackers or an activity logger running on their home screen. They want a launcher they can install and trust, and import their old setup into, without losing the features they rely on.

## Product Purpose
Vulcan is an Android home-screen launcher written from scratch. It covers what people use Nova for, with no remote network access at all. It succeeds when a Nova user can switch over, import their backup, and not miss anything, while knowing that nothing the launcher does can leave the phone. (The MiniPad fork, shipped to the user under the label **Nexora Launcher**, is a **personal-use super app** on the owner's own tablet per the owner's 2026-12-25 / 2027-01-01 decision: it adds the iPadOS/macOS-inspired tablet UI, one explicitly started local-Wi-Fi Screen share feature, an opt-in local Screen Time panel that reads Android's local usage events only while open, optional Quick Controls Screen comfort/Ebook presets using process-local touch-through dim/warm overlays and Android's global monochrome color correction, an optional Quick Controls brightness slider that writes the system screen brightness under Modify system settings special access, and an on-demand **Health** page plus launcher-local **Health home widget** that read Zepp's local exported activity/sleep/heart/latest-body data directly on-device with no Health Connect, no network and no extra permission. Settings → Health also offers an optional official HMS Core **Huawei Health Kit sync** whose library adds `ACCESS_NETWORK_STATE` and is inactive/showing Setup needed until `app/agconnect-services.json` is supplied and Huawei ID scopes are authorized; the direct Zepp health read sends nothing to the internet or to a developer.)

## Positioning
Upstream has no `INTERNET` permission, and the Permissions table in docs/PERMISSIONS.md justifies every permission it does request. Privacy is a property of the manifest, not a policy promise. The MiniPad fork declares `INTERNET` (plus the documented foreground-service/notification permissions) for opt-in local Wi-Fi Screen share, which starts only after user action and Android screen-capture consent, and the optional bundled HMS Health Kit sync after configuration/authorization, the optional `PACKAGE_USAGE_STATS` special app-op only for local Screen Time (off until enabled in Android settings), the optional `SYSTEM_ALERT_WINDOW` special access plus existing one-time ADB `WRITE_SECURE_SETTINGS` grant for Screen comfort/Ebook in Quick Controls, and the optional `WRITE_SETTINGS` special access for the Quick Controls brightness slider (all off until explicitly allowed/granted; no service, notification, or screen reading). The bundled official HMS Core Health Kit library adds `ACCESS_NETWORK_STATE` in the merged manifest. The Health page and Health home widget are read-only and local: they send explicit ordered broadcasts to Zepp's exported on-device receiver only when the page opens/refreshes or the widget first appears/resumes with data older than five minutes/refreshes, keep the result in memory for that Settings session or launcher process, and add no permission; Huawei Health's own gated data is not read or written. The upstream base is a full launcher in a sub-megabyte download with zero third-party libraries, and it starts faster and uses less memory than the launchers it replaces. It matches Nova's feature depth and comes with its own calm default look, not a Nova clone or an iOS clone. Under the Personal Super App policy the fork may add AndroidX/third-party libraries, services, permissions or databases when a concrete personal feature needs them, with truthful documentation and no hidden analytics, ads or telemetry.

## Operating Context
- Used hundreds of times a day as the phone's home screen: one-handed, quick glances, launching apps, gestures, drag and drop.
- Users arrive with a Nova, Lawnchair or Octopi backup and expect it to import cleanly.
- Distributed through F-Droid, Obtainium and the APK on GitHub releases: open source, no proprietary dependencies, reproducible builds.
- The website, vulcanlauncher.dev (source in `docs/`), carries the landing page, the privacy page and the style designer at `/design/`.
- Runs on stock Android and OEM skins. Samsung One UI is the primary test device, and some platform features (cross-window blur) behave differently there.

## Capabilities and Constraints
- The hard rules (local-first by default, justified documented permissions, no hidden analytics/ads/telemetry, no Nova code) are in `AGENTS.md` (which records the owner's Personal Super App exception) and `CLAUDE.md`. Architecture is in `docs/ARCHITECTURE.md`; what's out of scope is in docs/GUIDE.md.
- Optional permissions stay off until the user turns on the feature that needs them.
- The Personal Super App policy permits AndroidX/third-party SDKs, networking, extra permissions, databases, background work and direct integrations with installed apps when a documented personal feature needs them, provided each is reversible, private by default, and truthfully documented.

## Brand Commitments
- Upstream name: Vulcan (never "Vulcan Launcher"). Package `dev.vulcanlauncher`.
- MiniPad fork user-facing label: **Nexora Launcher** (`app_name`), with MiniPad/Vulcan Launcher (MIT) attribution in About; repository/codename and docs stay MiniPad and the package stays `dev.vulcanlauncher` so updates, prefs and default-HOME state carry over. Style names such as MiniPad Glass stay.
- Logo: the original Nexora mark — a rounded white N with an aqua spark on a deep-navy → azure → aqua backdrop. It replaced the upstream sunset in the launcher icon, Welcome draw-in, search pill, and generated docs/store exports; it uses no Apple asset, font, or trademark.
- The native foreground and background vectors in `app/src/main/res/drawable/ic_launcher_foreground.xml` and `ic_launcher_background.xml` are the logo source. `docs/icon.svg` and the other public assets are exports regenerated together by `python3 tools/export-logo.py`; see `docs/BUILDING.md`.
- Voice: plain and factual, especially about permissions and privacy. It says what the launcher does and doesn't do, without marketing.
- The Vulcan look is the default. Every Nova-style option stays available in settings.

## Evidence on Hand
- Permission claims (upstream has no `INTERNET`; MiniPad declares it only for opt-in local Screen share, plus optional `PACKAGE_USAGE_STATS` for local Screen Time and the documented optional special accesses; the Health page adds no permission) can be checked with `aapt2 dump permissions` on any release APK.
- Performance figures are not published in the README or on the website. `tools/perf/release-check.sh` measures them for the release gate.
- Don't invent user counts, testimonials or press.

## Product Principles
1. **Calm by default, power on demand.** Opinionated defaults that work out of the box. Nova-level depth is in settings, never in the way.
2. **Nothing leaves the phone unless the feature says so.** Personal features are local-first: the Zepp health read, Screen Time and screen share stay on-device (or on the local network for screen share). Any future network feature must be explicit, documented and reversible.
3. **Earn every permission.** Ask only when the user turns on the feature that needs it, and say why in plain words.
4. **Don't strand a Nova user.** Parity and a clean import come before novelty.
5. **Platform first, super app where justified.** Use what Android already provides before adding code or dependencies; under the Personal Super App policy add a dependency or permission only when a concrete personal feature needs it.

## Accessibility & Inclusion
No product-specific requirement established yet. Follow Android platform accessibility norms (touch targets, TalkBack labels, font scaling).
