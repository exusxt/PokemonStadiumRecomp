# Pokémon Stadium Recomp for Android

Play Pokémon Stadium natively on Android with German commentary, optional HD textures and a second-screen battle panel. This fork builds on [bearfeet0511/PokemonStadiumRecomp](https://github.com/bearfeet0511/PokemonStadiumRecomp). Its first public release was tested on the **AYN Thor**. Single-screen devices can play without the battle panel.

**[Release 0.2.0-beta11](https://github.com/exusxt/PokemonStadiumRecomp/releases/tag/0.2.0-beta11)** · [Full changelog](CHANGELOG.md) · [Android setup](#install-the-android-apk) · [HD texture setup](#install-the-hd-texture-pack)

| Download | Size | What you need it for |
| --- | ---: | --- |
| [Signed Android APK](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta11/StadiumRecomp-android-0.2.0-beta11-12.apk) | 371 MiB | Install the game launcher on ARM64 Android devices. |
| [HD texture pack](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta11/POKEMON_STADIUM_HIRESTEXTURES.htc) | 164 MiB | Optional replacement artwork for menus and other supported textures. |

**You need your own Pokémon Stadium US v1.0 ROM**, even if you play in German. No game ROM is included. The [release notes](https://github.com/exusxt/PokemonStadiumRecomp/releases/tag/0.2.0-beta11) list SHA-256 checksums for both downloads.

![A widescreen battle on the AYN Thor's top screen, with the battle panel on the bottom screen: the team with HP, and the active Pokémon's moves with PP and C-buttons](docs/screenshots/thor-battle.jpg)

## Install the Android APK

1. On a device with **Android 9 or newer, ARM64 and Vulkan**, download the [signed APK](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta11/StadiumRecomp-android-0.2.0-beta11-12.apk). Choose the APK under **Assets** if you use the release page.
2. Open the APK from **Downloads**. If prompted, allow that browser or file manager to install apps, then tap **Install**. You can turn the permission off again afterward.
3. Open **Stadium Recomp** and tap **Choose Pokémon Stadium ROM (US v1.0)**. Select your US v1.0 ROM. Revision A (v1.1) is unsupported.
4. Select **Choose backup folder** and pick a folder outside the app, such as a subfolder of Documents. This keeps backup copies accessible if you uninstall.
5. Press **Play**. In the launcher, use the D-pad to move, A to select, B to close and Start to play.

**Updating or switching builds:** The published beta11 APK checks the upstream project. For your first update from beta11, manually install a newer APK from [our releases](https://github.com/exusxt/PokemonStadiumRecomp/releases). Starting with beta12, the Android launcher checks this fork for newer APKs, including pre-releases. Install over your existing app if it uses the same signing key. If Android reports a signature conflict, **back up your saves and verify the copies before uninstalling**. Uninstalling removes the app’s private data.

### Play in German

After selecting the US ROM, open **Language** and tap **Choose the German, Spanish or French Pokémon Stadium ROM**. Select your German copy. The launcher checks its region and checksum, remembers the file and switches to **Deutsch**. Press **Spielen** to start. You can use the same flow for Spanish or French game text.

The US v1.0 game code still runs. On Android, the German ROM supplies the game text, Pokémon and move names, built-in trainer nicknames and commentary. Words embedded in artwork may remain in English.

## Install the HD texture pack

1. Download [POKEMON_STADIUM_HIRESTEXTURES.htc](https://github.com/exusxt/PokemonStadiumRecomp/releases/download/0.2.0-beta11/POKEMON_STADIUM_HIRESTEXTURES.htc) to your Android device. **Leave the file compressed.** Allow about **375 MiB of free space** for the imported cache in addition to the download.
2. In the launcher, open **Settings → Import HD textures (.htc)** or **Einstellungen → HD-Texturen importieren (.htc)**.
3. Select the downloaded file and wait for confirmation. The linked pack contains **4,865 textures**. A successful import turns **HD textures** on automatically.
4. Press **Play** and check the Stadium selection screen or Kids Club. To compare with the original artwork, turn **HD textures** off in the launcher and start the game again. You can re-enable it without importing again.

The **HD textures** switch replaces matching artwork. **Enhanced graphics** changes rendering resolution and edge smoothing. You can use either option on its own. If a texture has no match, the game uses the original.

The importer supports legacy gzip-compressed HTC packs with 29-byte records, RGBA8 pixels and 32-bit Rice keys. Other HTC variants and HTS files are unsupported. If an import fails, the previously installed pack remains available.

## What this fork changes

The [first-release changelog](CHANGELOG.md) covers all changes since [upstream beta5](https://github.com/bearfeet0511/PokemonStadiumRecomp/tree/47698c1afa9924fe42552229ccb464824cae12d4).

| Area | Changes in this fork |
| --- | --- |
| German localization | German game text and launcher support on Android and desktop. Android also translates save management, backups, update messages and the battle panel, including all 165 move names. |
| Pokémon names | Android displays localized default names for all 151 species in team selection, battles and the lower panel using German, Spanish or French ROMs. Player records and saves stay unchanged. A nickname identical to that species’ default US name displays as the localized name. |
| Trainer teams and commentary | Android loads German opponent nicknames for both rounds and the built-in quick battle teams, plus six audio banks with 657 announcer clips. Rental pools stay unchanged. If either archive fails validation, only that component falls back to US data. |
| Graphics | Optional **Enhanced graphics** raises internal resolution from 3× to 4× and enables 2× MSAA. The default stays at 3× with MSAA off. RT64 loads imported HD textures on demand. |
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
- **Save safety.** Automatic backups every session; on Android, saves can also be copied to a folder of your choice that survives uninstalling.
- **Online play** is available for testing in upstream Windows netplay builds.

## Game Boy saves

For the Transfer Pak, choose a Pokémon Red, Blue or Yellow ROM and its `.sav` for each player. Keep the save in Documents or Downloads so Android can access it. Stadium writes changes back to the linked file and reads changes from your Game Boy emulator the next time you press **Play**.

Stadium only accepts a Red/Blue/Yellow save that was made inside a Pokémon Center. A brand-new save may also need one PC box change in the Game Boy game before Stadium accepts it.

## Windows

This fork’s beta11 release ships an Android APK only. The Windows builds below come from upstream and may differ from this fork. To use this fork’s desktop changes, [build from source](#building-from-source).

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
- Words embedded in menu graphics stay in English. The announcer stays in English except when using German on Android.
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
