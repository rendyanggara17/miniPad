# App and visual asset licenses

MiniPad ships no downloaded icon packs, wallpapers, fonts, or copied iOS/iPadOS screenshots.
Everything visual is either drawn by code at runtime or comes from the user's installed apps.

## Packaged in the APK

| Asset | Where it lives | Source and license |
|---|---|---|
| Launcher icon background / foreground | `app/src/main/res/drawable/ic_launcher_{background,foreground}.xml`, `mipmap-anydpi-v26/ic_launcher.xml` | Upstream Vulcan Launcher vector drawables, MIT (`LICENSE`) |
| Offline privacy policy text | `app/src/main/res/raw/privacy_policy.txt` | Upstream Vulcan Launcher text, MIT (`LICENSE`) |
| MiniPad Glass backdrop ("Lagoon") | `app/src/main/java/dev/vulcanlauncher/ui/Wallpapers.kt` | Original MiniPad code; drawn with `Canvas`/`LinearGradient`/`RadialGradient` at runtime. No bitmap, no live wallpaper, not Apple artwork |
| Action tile / search / symbol icons | `app/src/main/java/dev/vulcanlauncher/icons/Symbols.kt`, `icons/Icons.kt`, `icons/IconView.kt` | Original vector paths drawn on a 24-unit grid by MiniPad/Vulcan code. Not copied from Apple assets or icon-font files |
| App icons shown on home, dock, and drawer | Loaded at runtime through `PackageManager` | The user's installed apps. MiniPad bundles none of them and modifies none except applying a shape mask for display |
| Theme palettes, grouped surfaces, glass tints | `app/src/main/java/dev/vulcanlauncher/ui/Palette.kt`, `home/Depth.kt`, `model/Looks.kt` | Original MiniPad/Vulcan color values |
| Typography | System fonts (Roboto/system defaults) | No font files are bundled in the APK |

## Current condition (2026-12-25)

The installed MiniPad build uses only code-drawn original visuals: the Lagoon backdrop, static glass
surfaces, squircle icon masking, and original vector symbols (including the neutral gear tile added
for the MiniPad Settings shortcut). The default look uses the MiniPad code defaults (`accent=minipad`,
`shape=squircle`, `iconSize=64`, `labelSize=13`, `dockCols=4`, `dockBg=glass`, `drawerStyle=glass`).
Nothing from the iPadOS reference screenshots supplied for planning is bundled, committed as an
asset, or redistributed; they are used only to guide layout/interaction direction. Any future
original drawings or icons must be listed in the table below.

## Not shipped in the APK

- The upstream website/documentation images under `docs/` (for example `docs/wallpaper-*.jpg`,
  `docs/og-*.png`, screenshots) are part of the upstream repository snapshot and remain under the
  upstream MIT license. They are not packaged into the launcher.
- No Apple logo, SF Pro font, Apple wallpaper, iOS app icon, or copied iOS screenshot is included or
  required. MiniPad's look is an original interpretation of broad design ideas (translucent surfaces,
  rounded geometry, spacing, and hierarchy). See [`ROADMAP.md`](ROADMAP.md) for planned original
  visual work and out-of-scope proprietary items.
