# NEXUS-ICON-STUDIO
An open-source Android icon studio bringing back the soul of classic design. 15,103 icon variants, 7 visual styles, launcher integration and powerful customization tools. No root required.

**Back when icons had a soul.**

Android 6.0+ · Version 2.0.2 Borealis · Seven collections · No root required

[Quick start](#quick-start) · [Collections](#collections) · [Icon Doctor](#icon-doctor) · [Build from source](#build-from-source) · [Contributing](#contributing) · [Licensing](#licensing)

Remember when a calendar icon looked like a little stack of paper, a camera had a polished lens, and even the corners of a button caught the light? Nexus Retro brings that attention to texture, depth, and detail to an Android home screen.

You can give the same set of apps a glossy 2007 finish, try a stitched leather frame, or strip the color away for a monochrome layout. The **Timeline** lets you explore those looks inside Studio before you change anything in your launcher. If one app still looks out of place, you can adjust it in the editor or use **Icon Doctor** to find out why the launcher missed it.

Nexus Retro is built in Kotlin and Java with Jetpack Compose and Android Views. The interface supports English, Persian, and Russian. The core gallery and editor work locally, and the six companion packs can be prepared from the installed app.

## Quick start

1. Install the Studio APK from a trusted build of this project. The Borealis build is named `Nexus-Borealis-2.0.2.apk`.
2. Open **Icon styles** or **Timeline**. Pick a collection and browse the gallery. Studio remembers your selection.
3. For **Original**, select the main Nexus pack in your launcher's icon settings. For another style, open **Settings → Icon pack plugins** in Studio and install the matching companion pack.
4. If Android asks for permission to install from Studio, allow it only if you trust the build. Return to Studio, tap **Install** again, and confirm the system prompt.
5. Open your launcher's icon pack settings and select the pack by name. Check a few familiar apps on your home screen.

> **Two settings control the result.** Studio remembers which collection you want to browse and export. Your launcher decides which installed pack appears on the home screen.

Already using a companion pack? After updating Studio, check **Icon pack plugins** for an update to that pack too. Switching back to your launcher's default icons leaves your Studio preferences intact.

## Collections

| Collection | Visual style | Icons in Borealis |
| --- | --- | ---: |
| Original | Classic illustrated icons with depth, highlights, and shadows | 7,505 |
| Glass 2007 | Curved reflections and polished edges | 1,505 |
| Leather 2010 | Warm borders and fine stitching | 1,505 |
| Steel 2012 | Brushed metal frames and hardware details | 1,505 |
| Prism 2026 | Bright gradients and translucent highlights | 1,505 |
| Nothing Mono | High-contrast monochrome artwork on circular tiles | 1,505 |
| Hyper 4 | A smaller collection for selected apps, including eight Nexus additions | 73 |

The seven collections contain **15,103 icon variants**. Original includes 2,000 Borealis designs and 4,000 Aurora designs plus the 1,505 shared with five companion packs. Hyper has its own catalog and leaves unsupported apps to the launcher's usual behavior. The years describe visual themes.

The standard launcher filter contains **21,256 component mappings**. Several launcher activities can point to the same design, so the number of mappings differs from the number of distinct apps.

## Inside the studio

### Compare a look before applying it

Shuffle the sample icons to see how a style handles different shapes and colors. Switch between your two most recent styles, then browse the full collection by category or search for an app. Studio keeps the sample selection for each pack on your device.

The **Prism** preview lets you drag a lens across sample icons, tap to recenter it, and compare the scene with the effect enabled or disabled. Blur, refraction, and opacity controls affect the Studio interface. Available effects depend on Android version, device capabilities, and performance settings.

### Make a custom icon

Choose an installed app in the editor and try a **Steel**, **Glass**, or **Classic** frame. Adjust gloss, corner radius, icon size, and shadow while watching the preview. If a symbol looks smaller than its neighbors, try increasing its size before changing the frame.

Save your result as a PNG or a ZIP containing the PNG. On Android 8.0 and later, supported launchers can also pin a custom shortcut. A pinned shortcut gives you a separate home-screen entry while the original app stays in the drawer.

### Use a Xiaomi theme workflow

Studio can export an icon-only MTZ for MIUI or HyperOS. Save the file locally or use the Themes handoff when a compatible handler is available. If your device supports local theme imports, select the icons component when applying the theme. Availability varies by firmware and region.

## Icon Doctor

Android launchers identify an app entry by its **package and activity**. A developer can change the activity in an update while keeping the same name and artwork. That explains how an icon can appear in the gallery yet fail to show up on the home screen.

For example, the Psiphon entry reported on an A142 uses this component.

```text
com.psiphon3/ca.psiphon.psiphon4.MainActivity
```

The part before the slash is the package. Everything after it identifies the launcher activity. Preserving both parts lets contributors reproduce the exact match.

### Report a missing icon

1. Select the affected collection in Studio and open **Icon Doctor**.
2. Enable **Only unmapped** and choose **Copy unmapped**.
3. Review the report before sharing. Remove unrelated apps and any device details you prefer to keep private.
4. Open an issue with the relevant lines and the actual version shown in Studio. In 3.3.1, the copied report header can still show an older version.

```text
Studio version    2.0.2 Borealis
Device            A142
Android           17
Launcher          com.nothing.launcher
Collection        Nothing Mono
App               Psiphon
Component         com.psiphon3/ca.psiphon.psiphon4.MainActivity
Observed          The launcher shows the original app icon.
```

### 2.0.2 Borealis

Simplified Home and renamed the style browser to Timeline.

### 2.0.1 Borealis

Home shortcuts and Settings now use tinted cards with contrasting icon badges.

### 2.0.0 Borealis

Open **Original → Borealis 2000** to browse the new icons. The 2,000 additions bring the catalog to 10,762 package IDs. The companion packs keep their existing artwork. The source includes the rendered icons and the one-time importer in tools/borealis2000.py, based on the same Lawnicons revision credited below.

Backups and MTZ exports skip Original-only icons when using a companion style. Icon Doctor checks the active collection. Home Preview loads and writes wallpapers off the main thread and keeps the previous file if encoding fails.

Both Actions workflows use updated tooling. Run `python3 tools/test-borealis.py` with a JDK before building to check category membership and style coverage.

### 1.0.2 Aurora



The floating dock now sits over a color band that responds to tab changes. Discover adds five tappable suggestions on Home and Styles.

### 1.0.1 Aurora · Hotfix

Find the new designs in Original → Gallery → Aurora 4000, or open Aurora 4000 from Release Vault. The 4,000 design files map to 7,553 additional package IDs. The six separately signed companion packs remain unchanged.

Press and slide across the floating dock to see a continuous mesh refract the labels and symbols.

The artwork import uses [Lawnicons at 06d4b78](https://github.com/LawnchairLauncher/lawnicons/tree/06d4b7884b61bacc9381d8b93a9796f2ec400a65) under Apache 2.0. See licenses/LAWNICONS-NOTICE.txt. All generated WebP files are included. No artwork generation step is needed to build. The optional tools/aurora4000.py documents the one-time conversion from the 1.0 catalog on Linux with librsvg, Python, Pillow and NumPy.

### 1.0 Aurora · Reboot

Aurora starts the new naming series. The Android package keeps its identity and advances from code 44 to 45. See Release Vault for the original series through 3.4.0. Companion packs retain their own versions.

- Drag across the floating dock to see a curved magnifier split the captions and glyphs. The four Nexus routes stay available in right-to-left layouts. Enable motion and the floating dock for this effect.
- Open a gallery icon and scrub through the four historical collections. Tap an unmapped app in Icon Doctor to generate an offline design. Icon DNA uses the installed app artwork with separate frame, shadow and palette presets. Save PNG or pin a shortcut on supported launchers.
- Home Preview compares a simulated grid with the themed result. Choose an image or use the system wallpaper accent. The palette applies to the preview and to new DNA compositions.
- Studio opening effects follow the chosen collection. Tilt highlights run in the editor and detail screen when the device has a gyroscope and motion is enabled.
- Frame timing adjusts the dock blur under load. The gallery warms up to four additional thumbnails after scrolling settles. Refresh rate remains under device control.

Build using JDK 17, Gradle 8.9, Android SDK 35 and Build Tools 35.0.0. Run the existing release workflow or execute `gradle :app:assembleRelease`. The source archive excludes signing keys. Run `python3 tools/test-aurora.py app/build/outputs/apk/release/app-release-unsigned.apk` after packaging.

### What changed in 3.4.0

- The floating dock adapts Glassgram and Glasmio navigation geometry and spring motion to the Nexus Prism renderer. See NOTICE and app/src/main/assets/glass-dock for credits and license terms.
- Tap to skip the new Studio opening animation, or select Minimal or Off in Appearance.
- Page transitions, touch feedback and the home preview use coordinated motion. Recent catalog results are cached to speed up style changes.
- The six companion packs retain their 3.3.1 versions.

### What changed in 3.3.1

This release adds exact launcher matches for **ComicScreen, Flow, Hamrah-E-Aval, Hitman GO, Muse, Open SSTP Client, Psiphon, and Teeny Titans 2** across all seven collections.

The Muse entry targets the specific Chromium WebAPK ID in the [A142 report](tools/a142-331.txt). If another installation uses a different ID, please include its component in your report.

All 56 app and collection combinations passed the mapping checks. The six companion APKs were also reconstructed from the signed Studio build and verified. Visual behavior on a physical A142 running Nothing Launcher remains unconfirmed.

## Build from source

The repository includes processed artwork and prebuilt launcher indexes. A standard Studio build can use them directly.

| Requirement | Project setting |
| --- | --- |
| JDK | 17 in CI |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| Android SDK | Platform 35 and Build Tools 35.0.0 |
| Minimum / target SDK | 23 / 34 |
| Application ID | `io.nexus.retroicons` |

Set `ANDROID_HOME` to your Android SDK directory and make sure Gradle is on your path. Run these commands from the repository root in a Bash shell.

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.0"
gradle --no-daemon :app:assembleRelease
```

The unsigned build is written to `app/build/outputs/apk/release/app-release-unsigned.apk`. For a local debug build, run `gradle :app:assembleDebug`.

### How companion packs work

Studio stores each pack's signed index alongside its WebP resources. When you request a pack, Studio rebuilds the APK from those bytes and checks the result against the expected SHA-256 digest before handing it to Android.

**For maintainers and forks**, the host checks the installed companion's signing identity. A locally signed host can report a signature mismatch with the bundled companions. For a fully independent distribution, build and sign all six companions with your own release key, regenerate their indexes, then rebuild and sign the host with the same key. Keep private keys and passwords outside the repository.

If you change artwork or launcher mappings, review [the pack builder](tools/build-style-packs.py) and [the index generator](tools/pack-index.py). Existing indexes describe the previous signed APKs. A host-only rebuild will leave companion mappings stale or cause a checksum failure when image bytes change.

### Verify a build

With Python 3, a JDK, and the Android SDK available, run the following from the project root. Replace the APK path if you are testing a signed release.

```bash
export APK="$PWD/app/build/outputs/apk/release/app-release-unsigned.apk"
PACKS="$(mktemp -d)"
bash tools/test-launcher.sh
python3 tools/test-style-packs.py "$APK" "$ANDROID_HOME" "$PACKS"
python3 tools/test-a142.py "$APK" "$PACKS"
```

These checks cover the packaged catalogs, launcher filters, companion reconstruction, signatures, alignment, and the eight A142 entries. For a device test, install the matching companion, select it in the launcher, and compare the home screen with the Studio preview.

## Contributing

- **Missing icons** — Include the component from Icon Doctor and the affected collection.
- **Artwork** — Share an original design or a source with clear redistribution terms. Include authorship and license information.
- **Launcher bugs** — Include your launcher version, Android version, pack version, steps to reproduce, and a cropped screenshot if useful.
- **Translations** — Include the screen name, current wording, and suggested replacement. For Persian, check alignment and mixed right-to-left and left-to-right text.

For code changes, keep the pull request focused and describe which checks you ran. If the change affects a companion pack, include results from the reconstruction tests.

## Licensing

The Nexus application code is licensed under **GPL-3.0-or-later**. See [COPYING](COPYING) for the license text and [NOTICE](NOTICE) for code attribution, including gesture work adapted from KernelSU contributors.

Artwork, fonts, trademarks, and reference data have separate terms. The application license grants no additional rights to third-party assets. The asset notes identify Apple artwork and Xiaomi-sourced images whose redistribution permissions require review before a public release. Verify those permissions or replace the affected files before redistributing a build or source archive.

- [Artwork credits and provenance](app/src/main/assets/ASSET_CREDITS.md)
- [Lawnicons attribution](licenses/LAWNICONS-NOTICE.txt)
- [Apache License 2.0](app/src/main/assets/Apache-2.0.txt)
- [Font licenses](app/src/main/assets/fonts/)

Nexus Retro is an independent project. Product names identify compatible apps, launchers, or visual references.

---

**Created by Kiyarash Farhid** · Made with nostalgia, curiosity, and questionable sleeping habits.
