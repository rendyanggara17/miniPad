# Installing MiniPad on HarmonyOS 4.3

Tested on the Huawei MatePad Mini (MLR-W09, HarmonyOS 4.3.0.118, Android 12 / API 31,
1600x2560 at 380 dpi) on 2026-12-25. Device facts are in
[`docs/device/HARMONYOS-43-BASELINE.md`](device/HARMONYOS-43-BASELINE.md).
The local Screen share feature documented below was added after that device test on 2026-12-26;
its working-tree build was installed on the tablet the same day and verified on Android 12 /
API 31 (consent, foreground notification, same-network stream, clipboard exchange, rotation,
Stop cleanup). Android 13+ notification permission, Android 14+ foreground-service type behavior,
system capture revocation, interactive desktop-browser GUI playback, and active-session resource
use remain unverified/unmeasured (see below). The Screen Time panel and the `g_swipeLeft=analytics` gesture default were added on 2026-12-31;
the working-tree debug APK was clean-installed on the tablet that day and the core flow was
verified on Android 12 / API 31 (fresh Welcome/7-app dock, glass surfaces, Today/7 Days Screen
Time in dark/light and portrait/landscape). The Usage access denied/revoked paths, aggregation
accuracy, and performance measurements remain pending (see below). The **Settings → Health** page
(direct local Zepp read, no permission, no Health Connect) was added on 2027-01-02 and verified on
the Android 14 / API 34 emulator (including with a temporary stub receiver implementing the
recorded Zepp broadcast protocol) and, once the tablet was attached later that day, physically on
the MatePad Mini against the real Zepp app (data read, Refresh, source launches, background read
and force-stopped graceful error; see below).

## 1. Build

From the repository root:

```sh
./tools/format.sh
./tools/check.sh
```

This runs formatting, unit tests, and the debug plus instrumentation builds. The debug APK is at
`app/build/outputs/apk/debug/app-debug.apk`.

MiniPad adds no runtime dependencies. Its working-tree APK adds four documented, opt-in
permissions for local Screen share (`INTERNET`, `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`), the optional special app-op
`PACKAGE_USAGE_STATS` for local Screen Time (granted through Android's Usage access settings, not
a runtime dialog; off until enabled there), the optional `SYSTEM_ALERT_WINDOW` special access for
Screen comfort/Ebook and `WRITE_SETTINGS` special access for the Quick Controls brightness slider,
and the existing one-time ADB `WRITE_SECURE_SETTINGS` grant (Hide clock/Ebook). The local Health
page adds no permission (only `<queries>` package visibility for Zepp and Huawei Health).
Everything else is unchanged from upstream Vulcan.
Verify the manifest with:

```sh
$ANDROID_HOME/build-tools/36.0.0/aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
```

## 2. Install

1. Connect the tablet over USB and confirm it appears before any other ADB command:

   ```sh
   adb devices -l
   adb -s <device-serial> install -r app/build/outputs/apk/debug/app-debug.apk
   ```

   Debug APKs are signed with the local machine's debug certificate. An install built on a
   different machine (or with a regenerated debug keystore) cannot update an existing install and
   fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`; uninstall the old package first (this removes
   its local prefs/layout, so back up first if needed) and then install. With the same certificate,
   later `adb install -r` updates succeed.

2. On this HarmonyOS build the first install shows two system prompts:
   - Android package installer (`com.android.packageinstaller`): tap **CONTINUE**.
   - AppGallery threat check (`com.huawei.appmarket` `InstallDistActivity`): wait until **INSTALL**
     is enabled, then tap it. The tablet is not downloading anything from the network; this is the
     HarmonyOS installer's local risk-check screen.

3. Press HOME. If prompted, choose MiniPad as the home app. Earlier MiniPad builds were selected
   as the default HOME on this tablet, but after the 2026-12-31 clean reinstall **Huawei Home**
   (`com.huawei.android.launcher/.unihome.UniHomeLauncher`) is the system default HOME:
   `cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
   reports it with `isDefault=true`. MiniPad is installed and can be launched from its icon or
   with `adb shell am start -W -n dev.vulcanlauncher/.MainActivity`; choose MiniPad as default
   through the system picker when wanted (never uninstall or disable Huawei Home).

## 3. Choosing or changing the default home app

- Open the system **Default home app** screen:
  `adb shell am start -a android.settings.HOME_SETTINGS` (resolves to the permission controller's
  role picker), or navigate through HarmonyOS Settings to the home-app selector.
- Huawei Home, Kids Corner, and **Nexora Launcher** (the user-facing label of the MiniPad fork, package `dev.vulcanlauncher`) appear as choices on the tested tablet.
- The MiniPad home screen also has a **Huawei Home** shortcut tile. It opens the same system
  **Default home app** picker; it does not switch launchers silently or use privileged commands.
  The shortcut is included on fresh MiniPad layouts and added once to existing layouts.
- Never disable, uninstall, or modify Huawei Home or Huawei SystemUI. They must stay enabled so
  rollback is always one tap away.

## 4. Permissions and privacy

- MiniPad (user-facing label **Nexora Launcher**) has no ads, analytics, telemetry, remote configuration, accounts, cloud sync, or remote servers. Tapping the Settings profile header / **Huawei Account** subtitle only opens Huawei's own Huawei ID system page on devices where it exists; MiniPad does not sign in, read, store, or transmit account data, and the hand-off needs no permission. The circular avatar is a bundled owner-supplied drawable, not read from any account.
  Its own code uses `INTERNET` only for the opt-in local Screen share session described below; the
  bundled official HMS Core Health Kit library (for the opt-in Health Kit sync) adds
  `ACCESS_NETWORK_STATE` and can use HMS Core authorization/network only after AppGallery Connect
  configuration and Huawei ID authorization (until then it shows **Setup needed**). No network
  connection is made otherwise.
- The full permission table (including which sensitive permissions stay off until enabled in
  MiniPad settings) is in [`docs/PERMISSIONS.md`](PERMISSIONS.md).
- Optional features such as notification dots, contacts search, calendar on Now, location-based
  night mode, accessibility gestures, **Display over other apps** (`SYSTEM_ALERT_WINDOW`), or
  the one-time ADB `WRITE_SECURE_SETTINGS` grant remain off unless granted by the user as
  described in `docs/PERMISSIONS.md`.
- The iPadOS-style horizontal drawer/Now/Screen Time gestures, MiniPad Glass surfaces, dock picker,
  and the local **Frequently used** card add no runtime permissions of their own. "Usage info" in
  the Now card uses the launcher's own local launch counts without Usage Access.
- **Screen Time / App Analytics (2026-12-31):** swipe left past the last home page (default action
  `analytics`) or pick the Screen Time action in Settings → Gestures to open an iOS-style panel.
  **Today** (default) shows today's total, a 24-hour stacked bar chart and legend, and two apps
  per row with icon/name/today time; a **Today / 7 Days** toggle switches to the last 7 local days
  (week total, today, daily average, 7-day bar chart and two-column weekly app rows). Categories
  come from Android's `ApplicationInfo.category`; when the system provides none (common on
  HarmonyOS), the hourly chart/legend fall back to the top four apps today plus Other. It reads
  Android's local usage events only when the panel opens/resumes; nothing is stored or sent.
  Android treats `PACKAGE_USAGE_STATS` as a special app-op, so it stays **off** until you
  explicitly enable **Usage access** for MiniPad in Android settings (the panel explains this and
  has an **Open Usage access** button; Settings → Permissions also shows the state). Revoking
  Usage access returns the panel to the explanation. Because fresh installs store no `g_swipe*`
  keys, the default applies; if you prefer the drawer on left swipe, remap it in Settings →
  Gestures.
- **Screen comfort + Ebook greyscale (2027-01-01, Quick Controls):** swipe down on home to open
  MiniPad Quick Controls and scroll to the **Screen comfort** card. **Reduce white point**
  (0-85%) and **Paper warmth** (0-50%) draw touch-through dim/warm overlay windows and need
  Android's optional **Display over other apps** access for Nexora Launcher; the card explains
  the state and its **Allow display access** button opens the system page (Settings → Permissions
  also shows a **Display over other apps** row and note). The overlays exist only while the
  launcher process is alive, are removed when both sliders return to 0, and read no screen
  content. **Minimum nits** sets 85% dim, 0 warmth and Ebook off. **Ebook greyscale** sets 85%
  dim, at least 15% warmth and Android's global hardware monochrome color correction; it also
  needs the existing one-time computer grant
  `adb shell pm grant dev.vulcanlauncher android.permission.WRITE_SECURE_SETTINGS` (without it
  the preset shows a Setup needed dialog with the command and changes nothing). Turning Ebook
  off clears dim/warmth and disables Android's monochrome correction; the global setting can
  remain on if the launcher process is killed while Ebook is enabled, so turn it off in Quick
  Controls or Android accessibility settings when finished. Verified on the Android 14 / API 34
  emulator and on the physical MatePad Mini (Android 12 / API 31, dark portrait) on 2027-01-01;
  on HarmonyOS 4.3 the **Allow display access** button opens the system "Draw over other apps"
  list, where Nexora Launcher is allowed. Tablet light/landscape appearance, process-death/reboot
  reattachment, permission revocation while active, non-English strings, and resource impact
  remain pending.
- **Brightness slider (2027-01-01, Quick Controls):** swipe down on home to open MiniPad Quick
  Controls; the **Volume & screen** card shows four tappable icons (Volume, Brightness, Reduce
  white point, Paper warmth). Tap **Brightness** to reveal its horizontal slider row (tap again to
  collapse; one slider is open at a time). It needs Android's optional **Modify system settings**
  special access for Nexora Launcher (`WRITE_SETTINGS`): while access is off the slider is
  disabled, the revealed row explains
  "Modify system settings is not allowed, so brightness cannot change yet.", and **Allow brightness
  control** opens the system page (on HarmonyOS 4.3:
  `com.android.settings/.Settings$AppWriteSettingsActivity`; Settings → Permissions also lists a
  **Modify system settings** row with its own Allow button). After allowing and returning, the
  panel refreshes with the slider enabled; dragging writes the real system brightness and switches
  brightness mode to manual, matching Android's own brightness behavior. Verified on the Android 14
  / API 34 emulator and the physical MatePad Mini (Android 12 / API 31) on 2027-01-01: tablet
  drag changed `screen_brightness` 11→127 (4%→50%, manual mode), emulator taps/drag changed
  193→255→93→210→22, and both devices were restored to their pre-test values; the tablet state was
  `screen_brightness=11`, mode 0, `WRITE_SETTINGS` default. Adaptive/automatic brightness initial
  state, non-English strings, and resource impact remain unverified.
- Owner decision (2026-12-25; expanded to the **Personal Super App** policy on 2027-01-01, see
  `AGENTS.md`): needed permissions are allowed in principle. Local Screen share (2026-12-26),
  local Screen Time (2026-12-31), Screen comfort/Ebook and the Quick Controls brightness slider
  (2027-01-01), and the no-permission direct Zepp Health page (2027-01-02) are implemented under
  that rule; their permissions and justifications are documented in
  [`docs/PERMISSIONS.md`](PERMISSIONS.md), and all stay off until the user opts in. Any future
  permission must be documented there with its justification and kept off until the user opts in
  where applicable.

### Local Wi-Fi Screen share (Settings → Screen share)

1. Connect the tablet and the viewing computer/device to the same Wi-Fi/LAN network.
2. Open **Settings → Screen share**, then tap **Start**. On Android 13 and newer, allow
   notifications first so the required foreground-service notification is visible.
3. Approve Android's system screen-capture prompt. A temporary local URL appears in Settings and
   in the ongoing notification; open it in a browser on the other device.
4. The browser page shows the tablet screen (`stream`) and a clipboard box:
   - **Send to tablet** puts the browser text on the tablet clipboard (up to 64 KiB; memory only).
   - **Load from tablet** reads the text last sent there by the tablet's **Send** button
     (Android 10+ prevents background apps from reading the clipboard continuously, so this is a
     manual action from the focused Settings page).
5. Tap **Stop** in Settings or the notification Stop action. Capture and the local server stop,
   and the notification is removed. The session also stops if Android revokes capture or the
   service is destroyed.

Notes/limitations: the link uses plain local HTTP (unencrypted) with a random per-session token,
so use a Wi-Fi network you trust; only private/site-local IPv4 addresses are shown; up to two
stream viewers are allowed; the screen is captured only while a viewer is connected; nothing is
uploaded, persisted, or sent outside the LAN. This is not a USB/scrcpy or internet relay tool.
On the MatePad Mini (Android 12 / API 31, 2026-12-26) the consent prompt, foreground notification
with STOP SHARING, tokenized viewer HTTP 200, live MJPEG frames in portrait and rotated landscape,
max-2-viewer `503`, clipboard POST and Settings Send round-trip, Stop from Settings and from the
notification, service/notification removal, closed port, and idle UI were verified; default HOME,
prefs, and the 7-app dock remained unchanged. Still unverified there: Android 13+ notification
permission and Android 14+ foreground-service type runtime paths, system-initiated capture
revocation, interactive playback/buttons in a desktop browser GUI (HTTP endpoints were tested with
curl from the paired Mac), and active-session memory/CPU/battery.

### Screen Time / App Analytics (left swipe past the last page)

1. Swipe left on the home background past the last page (on a single-page home, the home itself),
   or assign `analytics` to another gesture in Settings → Gestures. A short pull springs back.
2. If Usage access is off, the panel shows an explanation and **Open Usage access**. Tap it to open
   Android's Usage access settings, choose **MiniPad**, and enable it; return to MiniPad and the
   panel refreshes with totals and app rows.
3. The default **Today** view shows today's total, the 24-hour stacked bar chart with legend, and
   app rows in two columns. Tap **7 Days** in the segmented control for the weekly summary and
   7-day chart.
4. Tap the close button, swipe right on the panel, or press Back to dismiss it. It refreshes again
   when reopened or when you return from Android settings.

The panel only shows apps installed for the current user that have local usage in the selected
range; totals are foreground time from Android's `UsageEvents`. Verified on the MatePad Mini
(Android 12 / API 31, 2026-12-31): swipe-left open, granted Today/7 Days views, dark/light,
portrait/landscape, close gestures, and no crash; emulator-only so far: denied explanation +
Settings link and return-from-Settings refresh. Aggregation accuracy, populated app categories,
and performance/memory measurement remain pending.

### Health (Settings → Health, direct local Zepp read)

1. Install/sign in to the **Zepp** app (`com.huami.watch.hmwatchmanager`) on the tablet and let it
   sync your watch data. Nexora needs no Zepp login, no Health Connect setup and no extra Android
   permission.
2. Open **Settings → Health**. The page asks Zepp's exported local receiver
   (`com.huami.health.matrix.context.broadcast.McpBroadcastReceiver`) for the last 7 days of
   activity, main sleep and heart summaries, one read-only request at a time; **Refresh** repeats
   the read.
3. The results stay in memory for the Settings session only; leaving Settings clears them. Nothing
   is saved, uploaded, sent to any server, or shared with Health Connect or Huawei Health.

Notes/limitations: this reads **Zepp**'s own on-device export; it does not integrate with Huawei
Health. Huawei Health (`com.huawei.health`) restricts direct provider/bridge access to allowlisted
callers and its Health Connect integration exposes no read permission for this data, so Nexora
cannot read Huawei Health's data or write Zepp data into Huawei Health. The page says so honestly
and its **Open Huawei Health** row only launches the app when installed; **Open Zepp** launches
Zepp. No root, private-data, signature/allowlist bypass or UI automation is used. If Zepp is not
installed the page shows "Zepp is not installed on this tablet."; if a tool fails or Zepp does not
answer within 20 s the page shows an error/partial-error message while other sections can still
display. Verified on the disposable Android 14 / API 34 emulator (2027-01-02): missing-Zepp error
state, and with a temporary stub receiver implementing the recorded broadcast protocol, a
Refresh produced the three app-originated ordered broadcasts and rendered the activity, sleep and
heart panels, averages, daily rows, zones, stages and vitals; the stub was uninstalled afterwards
and no MiniPad crash was observed. The Zepp protocol itself was probed on the physical MatePad
Mini via ADB shell (2027-01-02) and `getActivity`/`getMainSleep`/`getHeart` returned JSON for a
recent date range. Later on 2027-01-02 the physical MatePad Mini was attached: the same
earlier 3,193,194-byte Health debug APK was installed with `adb install -r` (a later body/widget debug build was also installed for the Body & composition card and temporary Health home widget check; the final clean 4,557,736-byte APK with bundled HMS Health Kit library and final privacy text awaits a device install), and **Settings → Health loaded real
Zepp (v10.11.4-play) data from the app** — ACTIVITY averages/daily rows/zones, SLEEP
time/duration/stages/vitals and HEART average/range/resting — with **Refresh** re-fetching
successfully, **Open Zepp** launching Zepp's `MainTabActivity` and **Open Huawei Health** launching
Huawei Health's `MainActivity` (Back returned to the open Health page). After force-stopping Zepp
the page showed the graceful error "Zepp returned no data (result 0)" with Refresh available and
no crash; relaunching Zepp and returning to Health loaded data again with Zepp backgrounded.
Huawei Home remained default and Huawei Health was only launched, not modified. **Still
unverified on the physical tablet:** the full 20 s timeout path (force-stopped Zepp returned an
immediate empty result), non-English strings, and resource impact.

## 5. Verified behavior and known limitations

Verified on the tablet:

- Installation, launch, portrait/landscape rotation, light and dark system themes.
- MiniPad Glass home with original launcher-drawn Lagoon backdrop (no system wallpaper change),
  squircle icons, and a centred compact glass dock capsule with a separate, small, centred search
  pill above it in portrait and landscape. Tapping the compact search pill opens the drawer with the
  "Search apps" field focused. On the clean-installed 2026-12-31 build the static glass surfaces
  were visually verified on the tablet in dark mode (home search pill, dock capsule, drawer
  sheet/search bar, long-press menu, Now panel, Screen Time panel/cards), plus Screen Time in light
  mode and landscape.
- Fresh install (2026-12-31, clean reinstall after the signing certificate changed): the Welcome
  flow (`Get started` → `Start fresh` → `Make it yours` with MiniPad Glass, Follow phone/dark,
  Grid → `Continue`) produced 1 page and a 7-app dock resolved from generic roles (Contacts, GBox,
  Aloha, Photos, Calendar, Camera, Files; home tiles Email, Settings, Huawei Home shortcut). The
  system default HOME after the reinstall is **Huawei Home**; MiniPad was launched explicitly for
  testing.
- Gestures (2026-12-31 builds on the tablet): no `g_swipe*` keys are stored, so code defaults
  apply (`g_swipeDown=quickcontrols`, `g_swipeLeft=analytics`). On the fresh-install build swipe
  left past the single home page opened Screen Time from the right edge, swipe right on the first
  page opened Now, swipe down on the home background opened search with the field focused and
  keyboard shown, and swipe up opened the App Library-style drawer. After installing the MiniPad
  Quick Controls build (2026-12-31), swipe down on the home background opens **MiniPad Quick
  Controls** instead (verified dark portrait on the tablet); search remains available from the
  home search pill, drawer search, or by remapping. Inside the MiniPad Glass drawer, apps are
  arranged as horizontal pages (swipe sideways, page dots; vertical swipes do not scroll the
  drawer), with the search pill still showing vertical search results. Swipe down from the top
  system strip still opens HarmonyOS Notification/Control Center; that system gesture area is
  intentionally not intercepted. All actions remain remappable in Settings → Gestures.
- **MiniPad Quick Controls** (default `g_swipeDown=quickcontrols`): a right-anchored floating
  translucent glass panel (static `glassFace`, max **360 dp** wide with 8 dp top/right margins,
  32 dp corners, 10 dp padding and a flat single-sheet body — no module card boxes and no inner
  rectangle) showing a live clock/date header (battery, Settings, Close), a media card (artwork,
  title/artist, previous/play-pause/next and a scrubber when duration is known, from optional
  notification access), a **Volume & screen** card (Volume, Brightness, Reduce white point, Paper
  warmth icons; tap one to reveal its horizontal slider, one at a time, tap again to collapse;
  plus Minimum nits/Ebook greyscale presets) and three groups of live-state circular tiles:
  Connectivity (Flashlight, Wi-Fi, Bluetooth, Airplane mode), System (Sound, Display, Battery,
  Focus) and Quick actions (Screen Time, Timer, Calculator, Screen share). Because sliders start
  collapsed the sheet wraps its content and is shorter. Tap outside the panel or swipe up to
  close it (swiping up over scrollable content scrolls instead). Tile icons/subtitles follow real
  on/off, battery, ringer and focus state (Wi-Fi subtitles "On · hold"/"Off · hold", Timer "Clock
  timers" to fit the narrower columns); Wi-Fi tap opens Android's system Wi-Fi panel and holding Wi-Fi opens the full Wi-Fi
  network list; other tiles open real Android panels/settings or apps (Timer/Calculator have
  intent plus calculator fallback, verified on the tablet opening
  `com.huawei.calculator/.Calculator`). No fake toggles, no new service; top edge still opens
  HarmonyOS Notification/Control Center. Verified on the emulator (Android 14 / API 34, dark
  landscape) and MatePad Mini (Android 12 / API 31, light portrait): the compact top-right glass
  panel rendered without module boxes or inner rectangle, content-wrapped height, slider rows
  collapsed/expanded (Volume reveal/collapse; Brightness reveal on the tablet), outside-tap and
  swipe-up closed, scrolling content stayed open, live tiles/actions worked (brightness
  permission flow and slider drags were verified earlier on the reworked panel), and active media
  metadata/scrubber rendered on the tablet (title "Kuba Tak Gentar Hadapi AS!…", "Official iNews",
  artwork, pause control, 0:44→3:53 of 8:49). The final 18:31 narrow build (3,147,550 bytes)
  was installed on both; emulator confirmed the 360 dp spacing (~20% tighter icon gap) and
  untruncated "On · hold". The 2027-01-01 19:10 build (3,145,790 bytes) removed the bottom
  explanatory note and its string; after `adb install -r` on both, emulator dark landscape and
  tablet light portrait screenshots scrolled to the end showed the sheet ending cleanly after
  Quick actions with untruncated "On · hold"/"Clock timers" and no crash. Not yet verified:
  tapping media transport/seek controls, tablet dark/landscape appearance of the compact panel,
  tablet revealed-row slider drags, hold shortcuts beyond those tested, non-English strings, and
  resource impact.
- **Glass clock card (implemented 2027-01-01):** on MiniPad Glass the clock home item is an
  original static liquid-glass card with large time, date and status/charging line; it stacks on
  tall items and switches to a compact horizontal row under 112 dp; existing alarm/calendar taps
  and long-press Resize/Date only/Remove menu remain. Verified on the Android 14 / API 34
  emulator (2x2 dark/light, date-only, compact 2x1, resize, menu/taps) and on the MatePad Mini
  dark portrait (temporary clock item rendered card/menu/resize frame; no crash; layout restored,
  Huawei Home still default HOME). Tablet compact resize, date-only, light/landscape appearance
  and resource impact are not yet verified. Latest clean debug APK is 3,149,722 bytes (MD5
  `3402dca1417e3ad1ed2e1f90d2cafd38`).
- **Nexora Launcher label and Settings profile**: the Android app label is now **Nexora
  Launcher** (`app_name`), while the repository/codename stays MiniPad and the package stays
  `dev.vulcanlauncher` so updates, prefs, layout and default-HOME choice carry over. The About
  dialog credits MiniPad and Vulcan Launcher (MIT). The macOS-inspired Settings layout has a
  profile header (circular bundled photo avatar, device profile name or "Owner" fallback,
  **Huawei Account** subtitle), pill search, blue selected sidebar row, centred hero cards, a
  compact back-only bar on depth-2 pages, and trailing chevrons on navigable/value rows. Tapping
  the profile header opens the system Huawei ID account center (Personal info, Account security,
  Payment and purchases, Cloud, Find Device, Privacy center, Help, Settings, LOG OUT) through
  Huawei's exported `com.huawei.hwid.ACTION_INNER_CENTER_ACTIVITY` activity. It adds no
  permission, library, network access, or account data access; if the Huawei ID activity is
  missing it shows "Huawei ID is not available on this device". Verified on the MatePad Mini
  (Android 12 / API 31: dark/light portrait and light landscape layout; photo avatar; tapping
  the header opened the signed-in Huawei ID page and Back returned to Settings; no crash; default
  HOME/prefs/layout untouched; night mode/rotation restored) and on the emulator (wide dark/light,
  depth-2 back bar + hero, narrow layout, About attribution, missing-Huawei-ID fallback toast).
  New strings beyond English and hero-card performance/memory impact remain unverified.
- **MiniPad icon style** (default `iconStyle=outline`, new 2026-12-31): Settings → Look & feel →
  **MiniPad icon style** switches the launcher's own symbols between two original code-drawn
  styles, **Outline** and **Bold**; no downloaded icon packs, Apple assets, or new permissions are
  involved, and third-party app icons stay unchanged. Verified on the emulator (Android 14 /
  API 34) and switched Bold→Outline on the tablet (Android 12 / API 31), restoring the default;
  Bold on tablet home/Quick Controls and light/landscape remain visually unverified.
- **Screen Time chart grid**: the Today hourly chart now draws faint dotted horizontal lines at
  quarter positions too (15m and 45m on a 60m scale), with labels kept at 0 / half / max; visually
  checked on the emulator and on the tablet (dark portrait 60m scale).
- Dock content is editable from **Settings → Dock → Dock apps**: tick up to `dockCols × dockPages` apps
  and reorder them in the arrange grid (a second Save). Unchosen installed dock apps are removed from the
  dock only (never uninstalled), while widgets, non-app items and unresolved/locked apps stay put and
  existing label/icon overrides are preserved. Fresh installs default to seven dock columns and
  resolved seven dock apps on the tablet after the 2026-12-31 clean reinstall (see above). Earlier,
  saving a dock edit on the fixed build changed `layout.xml` to the newly chosen 6-app set
  (Contacts, Maps, ChatGPT, Photos, Notepad, Brave), confirming old unchosen dock apps are no
  longer preserved.
- Local Screen share (2026-12-26, Android 12 / API 31): the working-tree build installed with
  `adb install -r` opened Android's "Allow MiniPad to record/project the screen?" prompt from
  Settings → Screen share → Start; ALLOW started the foreground `ScreenShareService` with the
  ongoing "MiniPad screen sharing" notification showing the local URL and STOP SHARING. From the
  paired Mac on the local network, the tokenized viewer URL returned HTTP 200 and the stream
  served continuous 800x1280 downscaled JPEG frames (1280x800 during a temporary landscape
  rotation, restored to 800x1280; rotation settings restored). Two concurrent streams were served
  while a third got `503 Service Unavailable`. Browser clipboard POST appeared in Settings and
  Settings Send read the tablet clipboard back into `/clipboard`. Stop from Settings and Stop
  from the notification both removed the service and active notification, closed the port, and
  returned Settings to idle, with no MiniPad crash in logcat. Default HOME, Huawei Home
  installed/enabled, prefs, and the 7-app dock were unchanged.
- Screen Time / App Analytics (2026-12-31, **verified on the MatePad Mini, Android 12 / API 31**):
  Usage access was enabled on the tablet (`GET_USAGE_STATS: allow`); a left swipe past the single
  home page opened the panel. The **Today** default showed the big day total (e.g. `1h 43m`), a
  24-hour stacked bar chart with dotted grid, right-side axis and 00/06/12/18 labels, a legend
  (top-4 apps + Other fallback because HarmonyOS apps leave `ApplicationInfo.category` undefined),
  and two-column app rows with icon, name and today's duration. Tapping **7 Days** showed the
  weekly total, today, daily average, 7-day bar chart and two-column weekly app rows. Verified in
  dark and light, portrait and landscape (1600x2560 / 2560x1600), swipe-left open, swipe-right/Back
  close, and no MiniPad crash in logcat. Emulator-verified only: denied-access explanation +
  **Open Usage access** opening `Settings$UsageAccessSettingsActivity`, return refresh after grant,
  portrait/landscape and light/dark, `HomeStateCheck` ANALYTICS cases, and category mapping with
  populated categories. Aggregation accuracy against Android's own usage data and performance/
  memory remain unmeasured.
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
- Local Screen share remaining paths: Android 13+ notification runtime permission and Android 14+
  foreground-service type behavior (tablet is API 31), system-initiated capture revocation,
  interactive desktop-browser GUI playback/buttons (HTTP endpoints were verified with curl from
  the paired Mac, not a browser GUI), attach/detach capture gating instrumentation, and
  active-session memory/CPU/battery measurement.
- Screen Time / App Analytics remaining paths on the physical tablet: Usage access
  denied/revoked explanation and Settings link, return-from-Settings refresh, aggregation accuracy
  versus Android's usage data, populated `ApplicationInfo.category` mapping, and performance/memory
  cost. Folder-window glass and glass frame-time/memory impact also remain unverified on the
  tablet.
- Health page on the physical tablet: app-originated reads against the real Zepp app (versus the
  ADB-probed protocol and emulator stub), Zepp foreground/background/force-stopped behavior,
  timeout path on a device, and resource impact.
- Full three-trial performance, memory, frame-timing, and battery comparison against Huawei Home.
  See [`docs/performance/minipad-results.md`](performance/minipad-results.md) for current status.
- Long-duration stability or battery drain.

## 6. Next targets

The prioritized roadmap is in [`docs/ROADMAP.md`](ROADMAP.md). Immediate next targets are the
remaining Screen Time checks (denied/revoked, accuracy, performance), the two-widget verification,
and the controlled performance/battery comparison, followed by native-only iPadOS-inspired polish
(widget/glass cards, App Library-style drawer grouping, Settings sidebar, dock/folder surfaces,
Now card presentation). Also finish device verification of the implemented local Screen share
feature mentioned above.
Control Center replacement, Stage Manager/window management, and Apple proprietary assets are
explicitly out of scope. Online weather/news and remote usage data are not in the default build;
if added later they must be opt-in, documented with their permission/data-source/privacy needs, and
must not break the offline default. Any future feature uses a new permission or network access only
for a concrete documented need, records it in `docs/PERMISSIONS.md`, keeps it opt-in where
applicable, and updates `docs/ASSET-LICENSES.md` if anything changes.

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
