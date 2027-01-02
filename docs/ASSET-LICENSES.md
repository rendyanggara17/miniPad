# App and visual asset licenses

MiniPad (user-facing label **Nexora Launcher**) ships no downloaded icon packs, wallpapers, fonts,
or copied iOS/iPadOS screenshots. Everything visual is drawn by code at runtime, comes from the
user's installed apps, or is the owner-supplied profile photo noted below.

## Packaged in the APK

| Asset | Where it lives | Source and license |
|---|---|---|
| Launcher icon background / foreground | `app/src/main/res/drawable/ic_launcher_{background,foreground}.xml`, `mipmap-anydpi-v26/ic_launcher.xml` | Original MiniPad/Nexora vector drawables authored for this fork: a deep-navy → azure → aqua gradient backdrop with a rounded white N and aqua spark inside the 66dp adaptive safe circle. No upstream sunset artwork, Apple asset, font, or downloaded artwork. Regenerate public exports with `python3 tools/export-logo.py` |
| Offline privacy policy text | `app/src/main/res/raw/privacy_policy.txt` | Upstream Vulcan Launcher text, MIT (`LICENSE`), with MiniPad additions (local Screen share and local Screen Time) |
| MiniPad Glass backdrop ("Lagoon") | `app/src/main/java/dev/vulcanlauncher/ui/Wallpapers.kt` | Original MiniPad code; drawn with `Canvas`/`LinearGradient`/`RadialGradient` at runtime. No bitmap, no live wallpaper, not Apple artwork |
| Action tile / search / symbol icons | `app/src/main/java/dev/vulcanlauncher/icons/Symbols.kt`, `icons/SymbolStyle.kt`, `icons/Icons.kt`, `icons/IconView.kt` | Original vector paths drawn on a 24-unit grid by MiniPad/Vulcan code; both MiniPad symbol styles (Outline and Bold) use the same original paths with different original stroke/dot weights. Not copied from Apple assets or icon-font files |
| App icons shown on home, dock, and drawer | Loaded at runtime through `PackageManager` | The user's installed apps. MiniPad bundles none of them and modifies none except applying a shape mask for display |
| Theme palettes, grouped surfaces, glass tints | `app/src/main/java/dev/vulcanlauncher/ui/Palette.kt`, `home/Depth.kt`, `model/Looks.kt` | Original MiniPad/Vulcan color values |
| Static liquid-glass face | `app/src/main/java/dev/vulcanlauncher/ui/Glass.kt` | Original MiniPad code; drawn with `Canvas`/`LinearGradient` at runtime (no bitmap, blur, or animation). Not Apple artwork |
| Local Screen share browser viewer page | `app/src/main/java/dev/vulcanlauncher/share/ScreenShareServer.kt` (`VIEWER_HTML`) | Original MiniPad HTML/CSS/JS generated in code and served only on the local network; no external assets, fonts, scripts, or Apple artwork |
| Settings profile avatar (Huawei Account header) | `app/src/main/res/drawable-nodpi/profile_avatar.webp` (192×192 circular WebP, ~8 KB) | Owner-supplied photo provided on 2026-12-31 for this launcher's profile icon, cropped/resized into a circular avatar by the project. Not from Apple, an icon pack, or a stock-photo library; no account data is read at runtime. A code-drawn gradient initial remains as the fallback |
| Typography | System fonts (Roboto/system defaults) | No font files are bundled in the APK |

## Current condition (2027-01-01)

The installed MiniPad build uses only code-drawn original visuals: the Lagoon backdrop, static glass
surfaces drawn by `ui/Glass.kt`, squircle icon masking, the original Nexora mark (white rounded N plus
aqua spark on the blue/teal adaptive backdrop used by the launcher icon, Welcome draw-in, and the
search-pill mark; exports under `docs/icon.svg`, `docs/icon.png`, `docs/apple-touch-icon.png`,
`docs/favicon.ico` and `fastlane/metadata/android/en-US/images/icon.png` are generated from the same
vectors by `tools/export-logo.py`), and original vector symbols (including the neutral gear tile added
for the MiniPad Settings shortcut and the original `screen`, `plane`, `battery`, `timer`, `calculator`,
`cast`, `vibrate`, and `mute` glyphs used by Screen share and Quick Controls). The
working-tree adds the original outlined `chart` symbol for Screen Time, the original Outline/Bold
symbol-style switch drawn from `icons/Symbols.kt` (no new image or font files), and the local
Screen share viewer page is also original in-code HTML/CSS/JS (no bundled assets). Screen Time
chart grid lines are drawn with Android `Canvas` in `home/Analytics.kt`, including the dotted
quarter-position guides (15m/45m on a 60m scale). Screen comfort/Ebook adds no visual asset or
font: the quick `moon`/`sun` symbols are drawn from the existing original symbol set, and
`home/ScreenComfort.kt` uses only Android system views/overlay windows (dim and warm colors) and
Android's built-in color correction; its overlay/alpha logic was adapted from the owner's
LumenMini utility (`id.rendy.lumenmini`) with no LumenMini assets, libraries, or dependencies
imported. The default look uses the MiniPad code defaults (`accent=minipad`,
`shape=squircle`, `iconSize=64`, `labelSize=13`, `dockCols=7`, `dockBg=glass`, `drawerStyle=glass`, `iconStyle=outline`).
Nothing from the iPadOS/macOS reference screenshots supplied for planning is bundled, committed as
an asset, or redistributed; the Settings profile avatar uses the owner-supplied photo listed above,
and the Huawei Account header bundles no Huawei logo or asset — it only hands off to Huawei's
installed UI. Any future original drawings or icons must be listed in the table below.

## Not shipped in the APK

- The upstream website/documentation images under `docs/` (for example `docs/wallpaper-*.jpg`,
  `docs/og-*.png`, screenshots) are part of the upstream repository snapshot and remain under the
  upstream MIT license. They are not packaged into the launcher.
- No Apple logo, SF Pro font, Apple wallpaper, iOS app icon, or copied iOS screenshot is included or
  required. MiniPad's look is an original interpretation of broad design ideas (translucent surfaces,
  rounded geometry, spacing, and hierarchy). See [`ROADMAP.md`](ROADMAP.md) for planned original
  visual work and out-of-scope proprietary items.
