# Changelog

## 0.2.0-beta16

Android version code 17. All five languages (English, German, French, Spanish and Italian) were tested on the AYN Thor with HD texture packs enabled and disabled.

- Added Italian and expanded French and Spanish on Android to match German, including commentary, artwork, opponent nicknames, launcher dialogs and the battle panel.
- Added a language picker that remembers each imported ROM. All languages still require US v1.0.
- Extended RT64 texture matching and Stadium4x export to France, Spain and Italy. Added Italian to the Recompa manifest and desktop launcher.

## 0.2.0-beta15

Android version code 16. Manual backup and restore were tested on the AYN Thor.

- Added **Back up now** and **Restore** to the Android launcher. Automatic backups still run when the launcher opens and before play.
- Backups retain earlier versions, reuse identical copies and verify files with SHA-256. The launcher shows the verification time and status for each file.
- Restore individual Stadium or Game Boy saves by date, including older backups without checksums. The launcher asks for confirmation and backs up the current save before restoring.
- Restoring a Game Boy save disconnects the selected player’s previous save link and uses a separate local copy. The original file stays unchanged.

## 0.2.0-beta14

Android version code 15. Startup and controller changes were tested on the AYN Thor.

- Bundled the SDL controller database on Android and kept support for custom mappings.
- Android now tries an alternate audio driver if opening the system output fails. If audio remains unavailable, the game continues without sound.
- Fixed an intermittent Android startup exit when SDL listed a numeric audio device before the system output. Android now uses the default audio route regardless of device order.
- Updated the Recompa description and setup instructions for all four graphics profiles, German ROM artwork and optional HD texture packs.

## 0.2.0-beta13

Android version code 14. All four graphics profiles were tested on the AYN Thor with HD textures both enabled and disabled.

- Fixed a first-launch exit after toggling HD textures. The launcher saves settings before starting the game, skips redundant writes and prevents duplicate launches.
- Android keeps the previous game log (`stderr.previous.log`) and records startup settings in `launch.log`, including recent process exit reasons on Android 11 and later.

- Added two Android profiles at 1× native resolution, Vanilla (no MSAA) and Vanilla Enhanced (2× MSAA). Standard remains the default and existing Enhanced selections are preserved.
- Android loads localized menu, battle and minigame artwork directly from the selected German ROM. HD textures remain optional. Existing Stadium4x packs can still match localized artwork through their US texture keys.

## [0.2.0-beta12](https://github.com/exusxt/PokemonStadiumRecomp/releases/tag/0.2.0-beta12) — First public release of this fork

This Android release includes a signed ARM64 APK (version code 13). The gameplay and display changes were tested on the AYN Thor.

This entry covers [all changes](https://github.com/exusxt/PokemonStadiumRecomp/compare/47698c1afa9924fe42552229ccb464824cae12d4...fab214402ba5a6c0836141f48cbb8efd6aff38ae) since [upstream 0.2.0-beta5](https://github.com/bearfeet0511/PokemonStadiumRecomp/tree/47698c1afa9924fe42552229ccb464824cae12d4).

### Android updates

The launcher checks [this fork’s releases](https://github.com/exusxt/PokemonStadiumRecomp/releases) for updates, including pre-releases. It offers the APK with the highest version code above the installed version. If you have an earlier build, install beta12 manually once to switch update sources.

### German language support

- **Game text and launchers.** Select Deutsch alongside English, Español and Français on Android or desktop. The game reads German text and move names from your own German Pokémon Stadium ROM while continuing to run the US v1.0 game code. Text baked into menu artwork may still appear in English.
- **Android launcher.** German translations cover ROM selection, settings, save management, backups and update messages. The launcher checks the German ROM’s byte order, region and checksum and remembers it for future launches.
- **Battle panel.** The lower display now supports German controls, status labels and all 165 move names.
- **Pokémon names.** Android displays localized default names for all 151 species during team selection, in battle and on the lower display. The same lookup works with Spanish and French language ROMs. It never rewrites saves or player nicknames. A nickname identical to that species’ default US name will display as the localized name.
- **Opponent nicknames.** Built-in trainer teams use their original German Pokémon nicknames in both rounds and for the built-in quick battle teams. Player teams and rental pools remain unchanged.
- **Announcer and audio.** Android loads six German audio banks, including 657 announcer clips, from the German ROM. The US audio microcode remains unchanged. Trainer names and audio are validated separately, so a failed check falls back to US data only for the affected component.

### Android graphics

- **Enhanced graphics** raises the internal resolution from 3× to 4× and enables 2× MSAA. The default remains 3× with MSAA off.
- **HD textures** can be imported from compatible legacy GLideN64 `.htc` files in the launcher and switched on or off independently of Enhanced graphics. RT64 loads matching textures on demand and keeps the originals for unmatched textures. A failed import leaves the previously installed pack intact.

### Display fixes

- **Wake from sleep.** Fixed the black upper screen after closing and reopening the AYN Thor while audio and the lower display continued working. RT64 recreates the Vulkan surface and swapchain on resume, even when the display size stays the same.
- **Team selection.** Fixed colored and white rectangles behind the N64 buttons, hands and Poké Balls when choosing a team after the first Stadium battle.
- **Battle panel HP.** The lower display follows the main screen’s HP animation during damage and healing. It no longer reveals the result of an attack before it lands.

### Building from source

- Existing RT64 checkouts need patches 0009–0011 for Vulkan resume, sprite transparency and HTC texture replacement.
- Fixed the Windows PowerShell setup script so it can apply missing dependency patches and skip those already installed.
- Updated the setup and testing documentation for German ROMs and HD textures.
