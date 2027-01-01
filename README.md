# Pokémon Stadium Recomp for Android

[![Available on Recompa](https://recompa.app/badge-en.svg)](https://recompa.app/port/pokemon-stadium-recomp/)

> [!TIP]
> **This port doesn't work for you?** Try [Stadion](https://github.com/team-hippodrome/stadion) for single-screen devices or [Stadion DS](https://exusxt.github.io/stadion-ds/) for dual-screen devices.

## Full support for all four European language ROMs on Android

**Deutsch · Français · Español · Italiano · English**

As of beta16, the German, French, Spanish and Italian editions of Pokémon Stadium have the same localization features on Android. Each language includes the original announcer, game text, Pokémon and move names, opposing trainers’ nicknames, and artwork for menus, battles and minigames. The launcher and second-screen battle panel also follow your language choice.

**US v1.0 is required for every language.** Play in English with the US ROM alone, or add your own European language ROM using the [language picker](#choose-a-language). No HD texture pack is required.

All five languages were tested on the **AYN Thor** with HD textures both enabled and disabled. Single-screen devices can play without the battle panel. This fork builds on [bearfeet0511/PokemonStadiumRecomp](https://github.com/bearfeet0511/PokemonStadiumRecomp).

**[Release 0.2.0-beta16](https://github.com/exusxt/PokemonStadiumRecomp/releases/tag/0.2.0-beta16)** · [Full changelog](CHANGELOG.md) · [Recompa](#choose-this-fork-in-recompa) · [Android setup](#install-the-android-apk) · [HD texture packs](#import-your-own-hd-texture-pack)

**Install via Recompa** · Open [Pokémon Stadium in the Recompa catalog](https://recompa.app/port/pokemon-stadium-recomp/) and select `exusxt/PokemonStadiumRecomp` under **Versions of this port**.

| Download | Size | What you need it for |
| --- | ---: | --- |
| [Signed Android APK](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/StadiumRecomp-android-0.2.0-beta16-17.apk) | 371 MiB | Install the game launcher on ARM64 Android devices. |
| [Stadium4x Builder for Windows](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/Stadium4x-Builder-Windows.zip) | 215 MiB | Optional tool to create an HD texture pack from your own ROMs. |
| [Stadium4x Builder for Linux x86-64](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/Stadium4x-Builder-Linux-x86_64.tar.gz) | 109 MiB | Create an HD texture pack from your ROMs with Python 3.11 or newer. |
| [Recompa manifest](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/recompa.json) | 3 KiB | Recompa reads this automatically. Skip it for manual installation. |

No ROMs or ready-made texture packs are included. The [release notes](https://github.com/exusxt/PokemonStadiumRecomp/releases/tag/0.2.0-beta16) list SHA-256 checksums for all four downloads.

![A widescreen battle on the AYN Thor's top screen, with the battle panel on the bottom screen: the team with HP, and the active Pokémon's moves with PP and C-buttons](docs/screenshots/thor-battle.jpg)

## What’s new since beta12

### Beta16 (Android version code 17)

- **Full European language support.** Beta16 adds Italian and completes French and Spanish localization, bringing all four European language ROMs to the same feature level.
- **Language picker.** Import each regional ROM once, then switch languages from the launcher. Your own nicknames and save data stay unchanged.
- **HD textures.** RT64 can match regional artwork to existing packs. The Windows and Linux builders support all five languages.

### Beta15 (Android version code 16)

- **Back up now** saves Stadium and Game Boy progress on demand. The launcher shows when it verified each backup and flags any files it couldn’t copy. Automatic backups still run when you open the launcher and before you play.
- **Restore** lets you choose an individual save by date, including backups from older releases. The launcher asks for confirmation and backs up the current save before restoring.
- We tested [manual backup and restore](#back-up-and-restore-saves) on the **AYN Thor**.

### Beta14 (Android version code 15)

- **Startup and sound.** Fixed an intermittent exit when Android listed a numbered audio device first. The game now uses the system output, tries another driver if needed and continues without sound if both fail.
- **Controllers.** The APK includes 296 Android mappings from the SDL controller database. You can still supply your own mappings.
- **Recompa.** The catalog description and setup instructions now cover all four graphics profiles, German artwork and optional HD packs.

### Beta13 (Android version code 14)

- **German artwork.** Menus, battles and minigames load localized graphics directly from your German ROM, with or without an HD pack. Existing Stadium4x packs can still match German artwork using US texture keys.
- **Graphics profiles.** [Vanilla and Vanilla Enhanced](#choose-a-graphics-profile) added two native-resolution options. Standard remains the default. Existing Enhanced selections carry over.
- **Launcher.** Fixed a first-launch exit after toggling HD textures. The launcher saves settings before starting the game, avoids redundant writes and blocks duplicate launches.
- **Diagnostics.** The app keeps the previous run’s log in `stderr.previous.log` and records startup settings in `launch.log`. On Android 11 and later, it also records recent process exit reasons.

## Choose this fork in Recompa

1. Open [Pokémon Stadium on Recompa](https://recompa.app/port/pokemon-stadium-recomp/) or search for **Pokémon Stadium** in the Recompa app.
2. Under **Versions of this port**, choose the Pokémon Stadium Recomp entry by **exusxt**.
3. Check that the repository is `exusxt/PokemonStadiumRecomp` before installing. The `bearfeet0511/PokemonStadiumRecomp` entry is the upstream version.

## Install the Android APK

1. On a device with **Android 9 or newer, ARM64 and Vulkan**, download the [signed APK](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/StadiumRecomp-android-0.2.0-beta16-17.apk). Choose the APK under **Assets** if you use the release page.
2. Open the APK from **Downloads**. If prompted, allow that browser or file manager to install apps, then tap **Install**. You can turn the permission off again afterward.
3. Open **Stadium Recomp** and tap **Choose Pokémon Stadium ROM (US v1.0)**. Select your US v1.0 ROM. Revision A (v1.1) is unsupported.
4. Select **Choose backup folder** and pick a folder outside the app, such as a subfolder of Documents. This keeps backup copies accessible if you uninstall.
5. Press **Play**. In the launcher, use the D-pad to move, A to select, B to close and Start to play.

**Updating or switching builds.** If you use beta15 from this fork, install beta16 over the existing app. The Android launcher checks [this fork’s releases](https://github.com/exusxt/PokemonStadiumRecomp/releases) for newer APKs, including pre-releases. Install over your existing app if it uses the same signing key. If Android reports a signature conflict, **back up your saves and verify the copies before uninstalling**. Uninstalling removes the app’s private data.

### Back up and restore saves

Under **Save backups**, choose a writable folder outside the app. If you already have backups, choose the **parent** of the `StadiumRecomp` folder. Selecting a folder does not overwrite your saves.

- **Back up now** copies the Stadium save and local Game Boy saves for both players. Check the verification time and file list. Changed saves get separate versions. Identical copies are verified and reused. Automatic backups still run when the launcher opens and before play.
- **Restore** lists individual files by date. Select one and confirm the destination. The launcher checks its size and, for new backups, its SHA-256 checksum. Older backups have no checksum.
- Restoring Stadium first backs up the current save. For a Game Boy save, choose player 1 or 2. Restoration switches that player to a separate local copy and disconnects the previous save link. The original file stays unchanged. Future changes stay in the app until you link a file again.

### Choose a language

| Launcher language | Required base ROM | Additional language ROM | Android support |
| --- | --- | --- | --- |
| Deutsch | US v1.0 | Germany (NPOD) | Full |
| Français | US v1.0 | France (NPOF) | Full |
| Español | US v1.0 | Spain (NPOS) | Full |
| Italiano | US v1.0 | Italy (NPOI) | Full |
| English | US v1.0 | None | Full |

1. Select your US v1.0 ROM. English works with this ROM alone.
2. Tap **Language** and choose **Deutsch**, **Français**, **Español** or **Italiano**. When prompted, select your matching regional Pokémon Stadium ROM.
3. Tap **Play**. To switch back to English or another imported language, open **Language** again.

No HD pack is needed. A pack can contain text in a different language. Use a matching pack or disable HD textures to see the original regional artwork.

### Choose a graphics profile

Open **Settings → Graphics profile** in the Android launcher. You can change HD textures, widescreen battles and 60 fps independently of the profile.

| Profile | Internal resolution | Anti-aliasing (MSAA) |
| --- | --- | --- |
| Vanilla | 1× (native) | Off |
| Vanilla Enhanced | 1× (native) | 2× |
| Standard (default) | 3× | Off |
| Enhanced | 4× | 2× |

### Import your own HD texture pack

The Android launcher supports optional HD texture packs. **We do not distribute texture packs with the APK or as release downloads.**

1. Copy your own compatible legacy GLideN64 `.htc` file to your device. Leave it compressed and allow space for the extracted cache.
2. Open **Settings → Import HD textures (.htc)** and select the file. The launcher enables **HD textures** after a successful import.
3. Press **Play**. The game uses original artwork wherever the pack has no matching texture.

The importer supports gzip-compressed RGBA8 HTC files with 32-bit Rice keys. HTS files are unsupported.

### Build your own HD texture pack on Linux or Windows

Both downloads include two upscaling models and four workflows. Install [chaiNNer 0.26.1](https://github.com/chaiNNer-org/chaiNNer/releases/tag/v0.26.1) separately and add PyTorch in its Dependency Manager.

- **[Linux x86-64](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/Stadium4x-Builder-Linux-x86_64.tar.gz)** — Extract the archive, open a terminal in the extracted `Stadium4x-Builder` directory and run `./Stadium4x.sh`. The project goes in `~/Stadium4x`. You need Python 3.11 or newer. Pillow is bundled for CPython 3.13. On Debian or Ubuntu, install missing dependencies with `sudo apt install python3-pil zenity`. Zenity enables the optional file picker.
- **[Windows 11 x64](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta16/Stadium4x-Builder-Windows.zip)** — Extract the ZIP and run `Stadium4x.cmd`. Python is included. The project goes in `C:\Stadium4x`.

1. Choose **1** for German, **2** for English, **4** for French, **5** for Spanish or **6** for Italian. Select US v1.0 first, then the regional ROM if prompted.
2. Run workflows **01–04** in the project folder one at a time in chaiNNer. Keep the output paths unchanged.
3. Start the builder again and choose **3**. Transfer the resulting `.htc` file to Android and select **Settings → Import HD textures (.htc)**.

Keep the builder outside the project folder. Before exporting another language, move the completed project to a different folder.

[Builder setup and troubleshooting](tools/stadium4x/README.md)

## What this fork changes

The [changelog](CHANGELOG.md) covers all changes since [upstream beta5](https://github.com/bearfeet0511/PokemonStadiumRecomp/tree/47698c1afa9924fe42552229ccb464824cae12d4).

| Area | Changes in this fork |
| --- | --- |
| Localization | German, Spanish, French and Italian game text and launcher support on Android and desktop. Android also translates save management, backups, update messages and the battle panel, including all 165 move names. |
| Pokémon names | Android displays localized default names for all 151 species in team selection, battles and the lower panel using the selected language ROM. Player records and saves stay unchanged. A nickname identical to that species’ default US name displays as the localized name. |
| Trainer teams and commentary | Android loads localized opponent nicknames for both rounds and the built-in quick battle teams, plus six audio banks with 657 announcer clips (658 in Italian). Rental pools stay unchanged. If either archive fails validation, only that component falls back to US data. |
| Graphics | Choose from four [graphics profiles](#choose-a-graphics-profile). RT64 loads imported HD textures on demand. |
| Waking the device | Fixed the black upper screen after closing and reopening the Thor while audio and the lower screen continued working. |
| Team selection | Fixed colored and white rectangles behind N64 buttons, hands and Poké Balls after the first Stadium battle. |
| Battle panel | HP follows the upper screen’s damage and healing animation, so the lower display no longer reveals incoming damage early. |
| Windows setup | The PowerShell dependency installer now skips applied patches and handles missing patches correctly. |

## Other features

- **Native rendering.** The game's code is recompiled to native code (N64Recomp) and drawn with RT64 on Direct3D 12 or Vulkan.
- **Dual-screen battle panel** (Android, dual-screen devices). The second screen shows your team with HP and status and the active Pokémon's moves with PP and their buttons. Tap a move to use it, tap a team member twice to switch, and tap buttons on the team-pick screen. A dimmed Stadium logo the rest of the time.
- **Transfer Pak with real write-back.** Use your Pokémon Red, Blue or Yellow cart and save: Pokémon Lab storage and trades are saved straight to your own `.sav`, the same file your Game Boy emulator uses. No exporting. Two players, each with their own cart.
- **Gen1Recomp saves** (Windows for now). Use a [Gen1Recomp](https://github.com/bryanthaboi/gen1recomp) save slot as a cart; changes are merged back, keeping mod data such as nuzlocke tracking.
- **Widescreen battles** (experimental). Menus stay 4:3.
- **60 fps** (experimental). In-between frames while the game runs at its normal speed. On the AYN Thor, use Performance mode for smooth send-outs.
- **Save safety.** On Android, [back up and restore saves](#back-up-and-restore-saves) in a folder that survives uninstalling. The launcher keeps earlier versions and verifies new backups with SHA-256.
- **Online play** is available for testing in upstream Windows netplay builds.

## Game Boy saves

For the Transfer Pak, choose a Pokémon Red, Blue or Yellow ROM and its `.sav` for each player. Keep the save in Documents or Downloads so Android can access it. Stadium writes changes back to the linked file and reads changes from your Game Boy emulator the next time you press **Play**.

Stadium only accepts a Red/Blue/Yellow save that was made inside a Pokémon Center. A brand-new save may also need one PC box change in the Game Boy game before Stadium accepts it.

## Windows

This fork’s beta16 game build is for Android. The Windows download is the optional texture pack builder. The Windows builds below come from upstream and may differ from this fork. To use this fork’s desktop changes, [build from source](#building-from-source).

1. Download `PokemonStadiumRecomp-…-win64.zip` from [Releases](https://github.com/bearfeet0511/PokemonStadiumRecomp/releases) and unzip it anywhere.
2. Run `PokemonStadiumRecomp.exe`. The launcher asks for your Pokémon Stadium ROM the first time (`.z64`, `.n64` or `.v64`).
3. Optionally give each player a Game Boy cart (ROM + save) and a controller, then press **Play**.

Widescreen battles, 60 fps and the language are in the launcher's **Settings**. They are saved in `launcher.cfg` next to the exe.

## Controls

**Game controller** (Xbox-style layout; DualSense / DualShock and Android handhelds map the same way):

| N64 | Controller |
|-----|------------|
| A / B | A / B |
| Start | Start |
| L / R | Left / Right bumper |
| Z | Either trigger |
| D-Pad | D-Pad |
| Control Stick | Left stick |
| C-Buttons | Right stick |

**Keyboard** (Windows): `X`→A, `Z`→B, `Enter`→Start, `Q`→L, `E`→R, `Left-Shift`/`Space`→Z, arrow keys→D-Pad, `W`/`A`/`S`/`D`→Control Stick, `I`/`K`/`J`/`L`→C-Up/Down/Left/Right.

## Known issues

- Widescreen: trainer name boxes start at the screen edge and jump into place as they slide in, and some full-screen move effects (Surf's blue tint, Stun Spore and others) stop short of the screen edges. The team-confirm screen's fade stays 4:3; menus are 4:3 on purpose.
- 60 fps: some Pokémon look see-through or split for a moment when they move quickly (seen on Slowbro, Dragonite, Gastly).
- Regional ROM artwork and commentary are Android features. Desktop builds retain US graphics and audio.
- Android: GB Tower takes about 50 seconds to load and its picture is off-centre.
- Inherited from upstream: see [`ISSUES.md`](ISSUES.md).

## Troubleshooting

**Windows says the download is a virus, or SmartScreen blocks it.** This is a false positive. Recompiled N64 code doesn't look like normal compiler output, and the exe isn't code-signed (that needs a paid certificate). Restore the file or add an exclusion for its folder. If you'd rather not trust a prebuilt binary, build it yourself from source.

**No sound.** Audio follows your system's default output device. To pick another one: `PSR_AUDIO_DEVICE=<part of the device name>`.

**It closes straight away.** Usually the Direct3D 12 device couldn't start; the renderer then falls back to Vulkan automatically. If it still won't start, update your GPU drivers or force a backend with `PSR_GRAPHICS_API=vulkan` (or `d3d12`). A `last_error.log` is written next to the exe; please attach it to bug reports.

**Wrong ROM.** Only Pokémon Stadium US v1.0 works: MD5 `ed1378bc12115f71209a77844965ba50`, 32 MB. Rev A (v1.1) doesn't.

## Building from source

The full Windows and Android build steps, tool versions and project notes are in [`STADIUM.md`](STADIUM.md). In short: pret's disassembly is built in Docker to an ELF, N64Recomp turns it into C, and CMake builds that with N64ModernRuntime and RT64. Dependencies are fetched at pinned versions by `tools\setup_libs.ps1`, with this fork's fixes applied from `patches\`. Android is built with the NDK and Gradle by `tools\android_build.ps1`.

Existing RT64 checkouts need patches **0009–0011** for Vulkan resume, sprite transparency and HTC texture replacement.

## About upstream

SS Anne was created by mstan, who stopped maintaining it in August 2026 and welcomed forks; his reasons are in [the upstream README](https://github.com/mstan/PokemonStadiumRecomp#readme). Please send bug reports for this fork here rather than upstream.

## Credits

- [bearfeet0511/PokemonStadiumRecomp](https://github.com/bearfeet0511/PokemonStadiumRecomp), the upstream project for this fork.
- [SS Anne / PokemonStadiumRecomp](https://github.com/mstan/PokemonStadiumRecomp) and its [N64Recomp](https://github.com/mstan/N64Recomp), [N64ModernRuntime](https://github.com/mstan/N64ModernRuntime) and [rt64](https://github.com/mstan/rt64) forks, by mstan.
- [N64Recomp](https://github.com/N64Recomp/N64Recomp), N64ModernRuntime and [RT64](https://github.com/rt64/rt64), the recompilation toolchain and renderer.
- [pret/pokestadium](https://github.com/pret/pokestadium) and [pret/pokered](https://github.com/pret/pokered) disassemblies.
- [Goemon64Recomp-Android](https://github.com/ogdanimal/Goemon64Recomp-Android), whose Android work showed the way for RT64 on Android.
- Gen1Recomp save support uses code from BOIS CLUB GAMES, LLC's [Pokemon Gen 1 Recompilation Project](https://github.com/bryanthaboi/gen1recomp) (GPLv3 with additional terms; its license ships in `gen1recomp\LICENSE.MD`).
- [SDL2](https://www.libsdl.org/), and [LuaJIT](https://luajit.org/), which runs the save converter.

## License

GNU General Public License, version 3: see [`COPYING`](COPYING). Components keep their own licenses: N64ModernRuntime (GPL-3.0), N64Recomp (MIT), RT64 (MIT). The original game's assets are not included; a legal copy of the Pokémon Stadium (US v1.0) ROM is required to build or run this project.
