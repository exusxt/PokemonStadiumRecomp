# Changelog

## 0.2.0-beta12 — Android (version code 13)

- The Android launcher now checks [this fork’s releases](https://github.com/exusxt/PokemonStadiumRecomp/releases) for updates, including pre-releases. It offers the APK with the highest version code above the installed version.
- **Upgrading from beta11:** Install beta12 manually once. The published beta11 APK still checks the upstream repository. After upgrading, the launcher can find future updates from this fork.

## 0.2.0-beta11 — First public release of this fork

This release brings German game text and commentary, optional HD textures, and dual-screen fixes to Android. The signed ARM64 APK uses version code 12 and was tested on the AYN Thor.

The changes below cover the full [comparison with the original project](https://github.com/exusxt/PokemonStadiumRecomp/compare/47698c1afa9924fe42552229ccb464824cae12d4...987f110ab3a985417fbcc49950fc7c68d44484ad), from upstream [0.2.0-beta5](https://github.com/bearfeet0511/PokemonStadiumRecomp/tree/47698c1afa9924fe42552229ccb464824cae12d4) through this fork’s first public build. Beta6 through beta10 were local builds.

### German language support

- **Game text and launchers.** Select Deutsch alongside English, Español and Français on Android or desktop. The game reads German text and move names from your own German Pokémon Stadium ROM while continuing to run the US v1.0 game code. Text baked into menu artwork may still appear in English.
- **Android launcher.** German translations cover ROM selection, settings, save management, backups and update messages. The launcher checks the German ROM’s byte order, region and checksum and remembers it for future launches.
- **Battle panel.** The lower display now supports German controls, status labels and all 165 move names.
- **Pokémon names.** Android displays localized default names for all 151 species during team selection, in battle and on the lower display. The same lookup works with Spanish and French language ROMs. It never rewrites saves or player nicknames. A nickname identical to that species’ default US name will display as the localized name.
- **Opponent nicknames.** Built-in trainer teams use their original German Pokémon nicknames in both rounds and for the built-in quick battle teams. Player teams and rental pools remain unchanged.
- **Announcer and audio.** Android loads six German audio banks, including 657 announcer clips, from the German ROM. The US audio microcode remains unchanged. Trainer names and audio are validated separately, so a failed check falls back to US data only for the affected component.

### Android graphics and texture packs

- **Enhanced graphics** raises the internal resolution from 3× to 4× and enables 2× MSAA. The default remains 3× with MSAA off.
- **HD textures** can be imported from the launcher and switched on or off independently of Enhanced graphics. RT64 loads matching textures on demand and keeps the originals for unmatched textures. A failed import leaves the previously installed pack intact.

### Display fixes

- **Wake from sleep.** Fixed the black upper screen after closing and reopening the AYN Thor while audio and the lower display continued working. RT64 recreates the Vulkan surface and swapchain on resume, even when the display size stays the same.
- **Team selection.** Fixed colored and white rectangles behind the N64 buttons, hands and Poké Balls when choosing a team after the first Stadium battle.
- **Battle panel HP.** The lower display follows the main screen’s HP animation during damage and healing. It no longer reveals the result of an attack before it lands.

### Building from source

- Existing RT64 checkouts need patches 0009–0011 for Vulkan resume, sprite transparency and HTC texture replacement.
- Fixed the Windows PowerShell setup script so it can apply missing dependency patches and skip those already installed.
- Updated the setup and testing documentation for German ROMs and HD textures.
