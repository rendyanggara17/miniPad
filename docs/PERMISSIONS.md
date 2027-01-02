# Privacy and permissions

Read the [privacy policy](privacy.html), also available offline in Settings → About → Privacy policy. Google Play preparation and submission steps are in [docs/play-store/RELEASE.md](play-store/RELEASE.md).

Upstream Vulcan has no internet permission and contains no ads, analytics, or crash reporting. MiniPad keeps that
privacy model: it has no ads, analytics, telemetry, crash-reporting SDKs, MiniPad accounts, remote configuration, or
remote servers. (Tapping the Settings profile header / **Huawei Account** subtitle is only a permission-free hand-off
to Huawei's own Huawei ID system page when that activity exists; MiniPad does not sign in, read,
store, or transmit account data, and the profile photo is a bundled drawable.) MiniPad's own code uses `INTERNET` solely for the opt-in **Settings → Screen share**
feature, which serves a temporary viewer page on the local Wi-Fi/LAN and sends nothing to the internet or to us.
The bundled official HMS Core Health Kit SDK (`com.huawei.hms:health:6.11.0.303`, used only by the opt-in Health Kit
sync) adds `ACCESS_NETWORK_STATE` in the merged manifest and can use HMS Core authorization/network flows only after
the user configures AppGallery Connect and authorizes Health Kit sync; until then that section shows **Setup needed**
and makes no authorization/data request. No MiniPad code sends analytics or personal data to any server of ours.
Anyone can inspect the manifest of an APK with `aapt2 dump permissions`.

**MiniPad note:** relative to the earlier installed MiniPad build, the working-tree build with local screen share
declares four new install-time permissions: `INTERNET`, `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_MEDIA_PROJECTION`, and `POST_NOTIFICATIONS` (see the table). The visual changes, launcher-drawn
backdrop, two-pane Settings, dock picker, gesture defaults, and local "Frequently used" card still add no permissions
of their own. The earlier "Frequently used" Now card uses the launcher's own local launch counts
without Usage Access. **As of 2026-12-31 the working-tree build adds the optional Screen Time
feature, which declares `PACKAGE_USAGE_STATS`** (an Android special app-op granted in Settings →
Usage access, never a runtime permission dialog): Screen Time reads Android's local usage events
only while its panel is open/resumes, shows Today's hourly stacked chart/legend and two-column app
list plus a 7-day summary on-device (categories from `ApplicationInfo.category`, with a top-apps
+ Other fallback when the system provides none), stores nothing, and sends nothing off-device.
Verified in the working-tree debug APK with
`aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk`. **On 2027-01-01 the working-tree
build adds Screen comfort/Ebook greyscale (Quick Controls), the reworked Quick Controls panel, and
the optional special access `SYSTEM_ALERT_WINDOW`** (Display over other apps; off until the user
allows it, never a runtime prompt) plus the existing one-time ADB `WRITE_SECURE_SETTINGS` grant for
Ebook's hardware monochrome color correction; later that day the Quick Controls rework also added a
system brightness slider backed by **optional special app access `WRITE_SETTINGS`** (Modify system
settings; off until the user allows it, never a runtime prompt; the slider is disabled with an
explanation and an Allow button until allowed, and dragging it writes only
`Settings.System.SCREEN_BRIGHTNESS` and switches `SCREEN_BRIGHTNESS_MODE` to manual while the user
drags). The clean working-tree debug APK on 2027-01-02 is **4,557,736 bytes** (versionName `0.37.1`,
MD5 `c86665bc49cd7a5d7607343b764310a9`, clean `:app:assembleDebug` after `:app:clean`;
the size grew by ~1.36 MB when the official `com.huawei.hms:health:6.11.0.303` Health Kit library was bundled for
the opt-in sync; `aapt2 dump permissions` shows `ACCESS_NETWORK_STATE` contributed by that library alongside the
previous permission set). The direct Zepp Health page and Health widget themselves add no permission, service,
storage, network request or background work; the Screen comfort logic is adapted from the owner's LumenMini utility
(no LumenMini assets or dependencies imported). Earlier this round the clean `3,144,766`-byte build
(2027-01-01) was installed on the MatePad Mini with `adb install -r`, and Screen comfort/Ebook, the
reworked Quick Controls and the brightness permission flow were verified on the emulator and
physically on the tablet (see below). The earlier Screen share build
(without `PACKAGE_USAGE_STATS`) was installed on the MatePad Mini (Android 12 / API 31) on
2026-12-26, and the main Screen share flow (consent prompt, foreground notification, local stream,
clipboard exchange, rotation, Stop from Settings/notification, cleanup) was verified there;
Android 13+ notification permission and Android 14+ foreground-service type runtime paths remain
untested. The 2026-12-31 clean-installed working-tree APK (with `PACKAGE_USAGE_STATS` and Screen
Time) was verified on that tablet for the granted Today/7 Days panel across dark/light and
portrait/landscape; Usage access was enabled there during testing. The denied/Settings-link and
return-refresh paths were verified on a disposable Android 14 / API 34 emulator only.

**Owner decision (2026-12-25; expanded to the Personal Super App policy on 2027-01-01):** the project owner allowed needed permissions in principle, including Usage Access
and network access for concrete future features, and explicitly allows AndroidX/third-party SDKs, networking,
extra permissions, local databases, background work and direct integrations with installed apps for concrete
personal features on the owner's own tablet, subject to truthful documentation, privacy by default, reversibility
and the safety rules in `AGENTS.md`. On 2026-12-26 the requested iPad–Mac-style local screen
mirroring/clipboard request was implemented as the opt-in **local Wi-Fi Screen share** under that rule; it is
documented here with a user-facing explanation and stays off until the user starts a session. Core on-device
verification was completed on the Android 12 / API 31 MatePad Mini on 2026-12-26 (consent, foreground
notification/Stop, tokenized local stream, clipboard POST/Send, rotation, Stop cleanup; MiniPad remained default
HOME and Huawei Home stayed installed/enabled for rollback). Android 13+ notification permission, Android 14+
foreground-service type runtime behavior, system-initiated capture revocation, interactive desktop-browser GUI
playback, and active-session memory/CPU/battery measurements remain open. Every new permission or network feature must still have a concrete
feature need, a written justification, a user-facing explanation, an opt-in that keeps it off until the user enables
it where applicable, and an update to this table before release. Privacy rules still forbid remote analytics, ads,
telemetry, personal-data collection, and silent background capture. The local Screen Time panel is
computed on-device only from Android's own usage events when opened, and is never uploaded or
recorded by MiniPad.

Most permissions below stay **off until you turn on the feature that needs them**, and Vulcan/MiniPad says why when it asks.

| What it's for | When it's used | Android permission |
|---|---|---|
| Opening the notification shade or quick settings with a gesture (only if the user assigns one; e.g. the default Swipe down now opens local Quick Controls). | If assigned, or from the status bar. | `EXPAND_STATUS_BAR` |
| **Uninstall** in an app's long-press menu. It only opens Android's own uninstall prompt, which you confirm. | Always available. Granted at install. | `REQUEST_DELETE_PACKAGES` |
| Notification dots and counts on icons, notifications in the long-press menu, and media controls on the Now page and in MiniPad Quick Controls. Notifications are counted in memory and never saved. | **Off** until you turn it on in Settings → Permissions. Quick Controls shows an explanation and a link to notification access while it is off. | Notification access (`BIND_NOTIFICATION_LISTENER_SERVICE`) |
| Showing Private Space (Android 15+) in its own drawer tab, and locking or unlocking it. Android only lists it to your default home app, and unlocking always asks for your screen lock. | Always available. Granted at install. | `ACCESS_HIDDEN_PROFILES` |
| Searching your contacts from the app drawer, and favourite contacts on the Now page. | Asked only when you turn one of those on. | `READ_CONTACTS` |
| Setting a timer or alarm from drawer search ("timer 5m"). Vulcan only hands the time to your clock app, which shows it before starting. | Always available. Granted at install. | `SET_ALARM` |
| Upcoming events on the Now page. | Asked only when you turn it on. | `READ_CALENDAR` |
| "Sunset to sunrise" night mode. It uses the last location your phone already knows and works out the sun times on the phone. | Asked only when you pick that mode. | `ACCESS_COARSE_LOCATION` |
| The screen lock, recent apps and power menu gestures (Android offers no other way). It can't read anything on your screen. | **Off** until you turn it on. | Accessibility service (`BIND_ACCESSIBILITY_SERVICE`, `canRetrieveWindowContent="false"`) |
| **Screen comfort** in MiniPad Quick Controls (swipe down on home): draws touch-through black dim (0-85%) and warm paper tint (0-50%) `TYPE_APPLICATION_OVERLAY` windows using `LayoutParams.alpha` and Android 12+'s combined touch-opacity limit so touches and gestures still pass through. Levels persist in launcher-private `screen_comfort` SharedPreferences and reattach on home resume; zero levels or missing access removes the windows. The overlay exists only while Nexora Launcher's process is alive (process death/reboot removes it until the next home resume), with no service, notification, polling, sensor, Accessibility, or background work; it never reads screen content. Optional special access **Display over other apps**; Settings → Permissions explains it. | **Off** until you allow **Display over other apps** for Nexora Launcher in Android settings (the Quick Controls card and Settings → Permissions both explain the state and offer the system page). The Minimum nits preset remains stored but cannot show until allowed. | `SYSTEM_ALERT_WINDOW` |
| **Brightness slider** in MiniPad Quick Controls (Volume & screen card): reads Android's `SCREEN_BRIGHTNESS` value (0-255, shown as a percent) and, while you drag it, writes the system screen brightness and sets `SCREEN_BRIGHTNESS_MODE` to manual. Writes only those two `Settings.System` keys on-device; no other setting is touched, no service or background work runs, and nothing is sent anywhere. Optional special access **Modify system settings**; without it the slider is disabled (`Settings.System.canWrite` false), changes nothing, and the card explains the state with an **Allow brightness control** button that opens Android's Modify system settings page (Settings → Permissions also shows the row). | **Off** until you allow **Modify system settings** for Nexora Launcher in Android settings. A raw drag writes brightness live while the panel is open; the value persists as Android's current manual brightness. Verified on the Android 14 / API 34 emulator and the physical MatePad Mini (Android 12 / API 31) on 2027-01-01, with state restored afterwards (see below). | `WRITE_SETTINGS` |
| Hiding the status bar clock on the home screen, and **Ebook greyscale** (Quick Controls) switching Android's hardware monochrome color correction (`Settings.Secure` `accessibility_display_daltonizer=0` + `accessibility_display_daltonizer_enabled`). Apps can't give themselves this: you grant it once from a computer with `adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS`. MiniPad only adds/removes the clock, and Ebook only runs when you tap its preset (turning it off clears the dim/warm levels and disables monochrome; the global monochrome setting can remain on if the launcher process dies while Ebook is enabled—turn it off in Quick Controls or Android accessibility settings). Without the grant, the Ebook toggle shows an ADB setup dialog and changes nothing. | Only if you grant it. Most people never need it. | `WRITE_SECURE_SETTINGS` |
| **Screen Time / App Analytics**: opens from a left swipe past the last home page (action `analytics`). Reads Android's local `UsageEvents` (foreground/background/screen-off) only when the panel opens or resumes, to compute Today's hourly stacked chart/legend, two-column app list, and the last 7 local days' per-app foreground totals on-device. App categories come from `ApplicationInfo.category` (falling back to top apps + Other when the system provides none). No history is stored, no service or background polling runs, and no data leaves the device or is shared with any SDK. Android treats `PACKAGE_USAGE_STATS` as a special app-op (`AppOpsManager.OPSTR_GET_USAGE_STATS`), not a runtime permission. | **Off** until you explicitly allow **Usage access** in Android settings (Settings → Usage access → MiniPad, or the panel's **Open Usage access** button; Settings → Permissions also shows the state). The panel explains when it is off; revoking it returns the panel to the explanation. | `PACKAGE_USAGE_STATS` |
| **Local Wi-Fi Screen share**: serves a self-contained viewer page, throttled downscaled live JPEG screen frames and a manual clipboard exchange to a web browser on the same local Wi-Fi/LAN. The session runs a local HTTP server on an ephemeral port with a random per-session link; the manifest declares `INTERNET` only for this local server, not for any remote host. The service is `exported="false"`, `foregroundServiceType="mediaProjection"`, never auto-restarted, and shows a visible ongoing notification with a Stop action. The browser and tablet exchange screen frames and clipboard text directly over unencrypted local HTTP; nothing is sent to the internet or saved. Clipboard text (up to 64 KiB) is handled in memory only. Use a trusted Wi-Fi network. | **Off** until you tap Start in **Settings → Screen share** and approve Android's screen-capture prompt. `POST_NOTIFICATIONS` is asked first on Android 13+ so the required foreground notification is visible; capture starts only after both steps and ends on Stop, notification Stop, system capture revocation, or service destruction. | `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS` |

**Screen comfort and Ebook greyscale are opt-in Quick Controls presets.** **Minimum nits** sets
maximum white-point dim (85%), 0 warmth, and Ebook off. **Ebook greyscale** sets 85% dim, at least
15% warmth, and Android's hardware monochrome color correction, requiring both Display over other
apps and the one-time ADB `WRITE_SECURE_SETTINGS` grant. The dim/warm windows are touch-through
and stay only while the launcher process is alive; no notification, service, sensor, polling, or
screen-content access is involved. Settings → Permissions shows the **Display over other apps**
row and a note with the exact ADB command. Verified on the disposable Android 14 / API 34
emulator (2027-01-01) and on the physical MatePad Mini (Android 12 / API 31, 2027-01-01, dark
portrait): permission-off explanation/Allow display access (HarmonyOS opens
`com.android.settings/.Settings$OverlaySettingsActivity`, the "Draw over other apps" list),
Minimum nits (85%/0%), Ebook setup dialog without `WRITE_SECURE_SETTINGS`, Ebook on (85%/15%,
daltonizer mode 0/enabled 1) and off cleanup (0/0/false, daltonizer enabled 0), sliders at 34%/7%
with two touch-through overlay windows, X/swipe pass-through and overlays persisting over Android
Settings, zero-level overlay cleanup, Settings → Permissions row/note, and no observed crash;
tablet state was restored (pre-test `screen_comfort.xml` 9%/8%, `SYSTEM_ALERT_WINDOW` default,
`WRITE_SECURE_SETTINGS` revoked, daltonizer -1/0). Process-death/reboot reattachment, permission
revocation while active, tablet light/landscape appearance, non-English strings, and resource
impact remain pending. Ebook mode changes Android's global
display color correction, so it is not limited to the launcher; review it before leaving it on.
**Brightness slider (2027-01-01, Quick Controls Volume & screen card).** The slider is
honest about permission: with `WRITE_SETTINGS` at default it is disabled, shows the stored system
brightness percent, and the card shows "Modify system settings is not allowed, so brightness cannot
change yet." with **Allow brightness control**; on HarmonyOS 4.3 that button opened
`com.android.settings/.Settings$AppWriteSettingsActivity`. After allowing the special access and
returning, the panel rebuilt with the slider enabled, and dragging it changed
`screen_brightness` (tablet 11→127 = 4%→50%, manual mode 0; emulator 193→210→22 while restoring
afterwards). On the emulator a tap on the disabled slider left `screen_brightness` at 193; after
allowing, taps set 255 then 93 and a drag set 210 then 22. Settings → Permissions shows a
**Modify system settings** row with its Allow button. Tablet state was restored afterwards
(`screen_brightness=11`, mode `0`, `WRITE_SETTINGS` default). Not yet tested: initial
`SCREEN_BRIGHTNESS_MODE_AUTOMATIC` (adaptive brightness) display/drag behavior, HarmonyOS-specific
brightness curves or maximum values beyond 0-255, non-English strings, and resource impact.
**Huawei Account hand-off is not a permission.** Tapping the Settings profile header (with its **Huawei Account**
subtitle) launches Huawei's exported `com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY` interface with
`setPackage("com.huawei.hwid")`. MiniPad adds no permission for it, reads no account data, stores no account
credentials, and makes no network call; the circular avatar is a bundled drawable (`profile_avatar.webp`), and the
name is the Android device profile name or the local "Owner" fallback. It shows a clear unavailable message when
Huawei ID is absent. Verified on the MatePad Mini (Android 12 / API 31, 2026-12-31; dark/light portrait and light
landscape header) and the emulator fallback (Android 14 / API 34; wide dark/light and narrow dark).

**Health (direct Zepp read, no permission, implemented 2027-01-02).** Settings → Health
(`settings/HealthPage.kt`, `health/ZeppHealth.kt`, `health/ZeppClient.kt`) reads recent activity,
sleep and heart summaries plus the latest body measurements
directly from the installed Zepp app (`com.huami.watch.hmwatchmanager`) by sending explicit
read-only ordered broadcasts (`com.huami.health.mcp.EXPORT_DATA`, extra `mcpRequest`) to Zepp's
exported on-device receiver
`com.huami.health.matrix.context.broadcast.McpBroadcastReceiver`. The manifest adds only package
`<queries>` entries for `com.huami.watch.hmwatchmanager` and `com.huawei.health` (for package
visibility and the Open Zepp / Open Huawei Health launch rows); it adds **no permission**, no
service, no background work, no network access, no storage and no Health Connect connection. The
read runs only when the Health page is opened or **Refresh** is tapped, asks for the last 7 days
from `getActivity`, `getMainSleep` and `getHeart`, and requests `getProfile` for the latest body
measurement (`lastBodyMeasurement`: weight, height, BMI, body fat, lean/muscle/bone mass,
moisture, protein, visceral fat; `getBodyMeasurements` returned empty records/trend on the tested
tablet, so only the latest measurement is shown and no history/trend is claimed). The parsed
summaries stay in Settings memory only (cleared when Settings closes), and show honest
loading/error/partial-error states (missing Zepp, timeout, JSON-RPC/tool errors). **Health home
widget** (`health/HealthWidgetModel.kt`, `home/HealthWidget.kt`, launcher-local `Item(action =
"health")`, not a system AppWidget) shows the real in-memory snapshot metrics (Steps, Sleep,
Heart, Weight, Active energy) and requests Zepp only when it first appears on the home screen,
when home resumes with data older than five minutes, or on its Refresh button; its data stays in
launcher-process memory only, is never stored/networked, and is cleared when the launcher process
ends. The widget shows loading/partial/error states (Zepp missing, timeout, generic) and taps open
Settings → Health. The new `health_*` UI strings are English-only; pure request/parser/widget
logic is covered by `health/ZeppHealthTest`. The Health page **Export** button is user-triggered:
it builds a local Markdown summary and hands it to Android's share sheet only after an explicit
tap; MiniPad itself sends nothing. **Huawei Health
limitation (documented, not worked around):** Huawei Health (`com.huawei.health`) restricts direct
third-party provider/bridge access to allowlisted packages and signed callers, and its Health
Connect integration does not expose a read permission for this data, so Nexora cannot read from
or write Zepp data into Huawei Health. The page says so truthfully and its Open Huawei Health
row only launches Huawei Health when installed; no root, private-data, signing-bypass or UI
automation hack is used. **Verification:** the Zepp MCP broadcast protocol was probed on the
physical MatePad Mini via ADB shell (`getActivity`, `getMainSleep`, `getHeart` returned JSON for a
recent date range; other tools/arguments returned empty results or `-32001` requiring explicit
dates). The working-tree 2027-01-02 build was verified on the disposable Android 14 / API 34
emulator: opening Settings → Health with no Zepp installed showed the loading/error state
("Zepp is not installed on this tablet") plus Refresh and both source rows; after installing a
temporary stub receiver implementing the recorded protocol, Refresh produced three app-originated
ordered-broadcast replies and rendered the ACTIVITY, SLEEP and HEART sections (averages, daily
rows, zones, stages, vitals, dates); the stub was uninstalled afterwards and no MiniPad crash was
seen. Later on 2027-01-02 the physical MatePad Mini was attached and the earlier 3,193,194-byte
Health debug APK was installed with `adb install -r` (the later body/Health-widget debug build was
installed over it for the body card/widget check; the final clean 4,557,736-byte APK awaits a
device install): Settings → Health opened and rendered real Zepp
(v10.11.4-play) data read by the app itself — ACTIVITY averages plus daily steps/energy/zone
rows, SLEEP sleep time/duration/stages/vitals rows and HEART average/range/resting rows; tapping
**Refresh** re-fetched successfully; **Open Zepp** launched
`com.huami.watch.hmwatchmanager/com.xiaomi.hm.health.activity.MainTabActivity` and **Open Huawei
Health** launched `com.huawei.health/com.huawei.health.MainActivity`, with Back returning to the
still-open Health page; after force-stopping Zepp the page showed the graceful error "Zepp
returned no data (result 0)" with Refresh available (no crash); relaunching Zepp and returning to
Health loaded real data again with Zepp backgrounded. On the same tablet the body/widget build's
Settings → Health rendered the real Body & composition card from Zepp `getProfile`
(Weight 49.05 kg, BMI 19.2, body fat 11%, lean body mass 43.89, muscle mass 41.82, bone mass
2.07, moisture 61%, protein rate 24%, visceral fat 2, height 160 cm, age 33, gender Male, dated
Sat, Jan 2), and a temporary Health home widget beside the installed Readest Bookshelf widget
showed real Steps 1833, Sleep 5h 26m, Heart 48 BPM, Weight 49.05 kg and Active energy 29 kcal in
light and dark portrait; tapping the widget opened Settings → Health. No MiniPad crash was in
logcat, Huawei Health was only launched (not modified), and Huawei Home remained the default HOME.
**Not yet verified:** the full 20 s timeout path on a device (force-stopped Zepp returned an
immediate empty result), widget landscape, 1×1 resize, long-press menu and error states on the
physical tablet, non-English strings, and resource impact.

**Health Kit sync (`com.huawei.hms:health:6.11.0.303`, implemented 2027-01-02; pending `app/agconnect-services.json` for on-device auth).** Settings → Health also includes an opt-in **Huawei Health Kit Sync** section (`health/HealthWriter.kt`, `health/HuaweiHealthKitWriter.kt`, `health/HealthWriteQueue.kt`, `health/ZeppToHealthMapper.kt`) using the official HMS Core Health Kit SDK (never direct database writes). It requires AppGallery Connect setup (`app/agconnect-services.json`, SHA-256 fingerprint, Health Kit scopes), interactive Huawei ID extended authorization (`ACCESS_READ` / `ACCESS_WRITE` for Steps, Height/Weight, Heart Rate, and Calories), and an awake/unlocked foreground screen during `DataController` calls; transient write failures are queued locally in `health_write_queue` SharedPreferences for user-triggered retry. See `docs/HEALTH-KIT-SETUP.md`.

Nothing else. `INTERNET` is used by MiniPad's code only for the opt-in local Screen share above; the bundled HMS
Core Health Kit SDK adds `ACCESS_NETWORK_STATE` and can use network/HMS Core authorization only when the opt-in
Health Kit sync is configured and authorized. The direct Zepp Health page and Health widget add no permission and send
no network request. Screen Time performs no network access and adds no service: it is a
local-only, on-open read of Android's usage history gated by the optional `PACKAGE_USAGE_STATS` app-op.
Screen comfort performs no network access and adds no service: it draws optional process-local
touch-through overlay windows behind `SYSTEM_ALERT_WINDOW`, and Ebook greyscale uses the one-time
`WRITE_SECURE_SETTINGS` grant. The optional Quick Controls brightness slider writes only Android's
`SCREEN_BRIGHTNESS` value (and manual mode) behind the `WRITE_SETTINGS` special access and performs
no network access or background work. App shortcuts need Vulcan to be your default home app, which is your choice
rather than a permission. The `<queries>` entries in the manifest (launcher apps, widget providers, icon packs,
shortcut creators, voice and web search, the maps, YouTube and app store apps a search can open,
and the Zepp / Huawei Health packages used by Settings → Health) only let
Vulcan see those apps. A backup you send is handed to the app you pick for that one file; a backup opened in
Vulcan from another app is read once and changes nothing until you confirm. The Dock apps picker edits only the
launcher layout and never uninstalls or disables apps. Any new permission must be added to this table (see
[CLAUDE.md](../CLAUDE.md)).
