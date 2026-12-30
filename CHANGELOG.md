# Changelog

## (3.x.x) Unreleased

- Rename modules to `jemu-app`, `jemu-core`, and `jemu-frontend`.
- Add button to reset settings to their default values.
- Save settings value to file on modifications.
- Added new core: Space Invaders arcade system:
    - Supports 2 players, coin insertion, player number selection, DIP switch settings (extra lives, hide coin info, difficulty).
    - Added setting to select the 4 file paths for each ROM chip data.
    - Added setting to select the sound effect directory.

- NES:
  - Update the bundled `nes20db.xml` database file from latest post in https://forums.nesdev.org/viewtopic.php?p=310787#p310787.
  - Add support for the Action53 mapper cartridge.
  - Add support for iNES mapper 38 (BNROM and NINA-001/002).
  - Added "Use Database" setting to select whether the database should always be used, if it should only be used if the `.nes` does not have a NES 2.0 header, or never.
  - Emulate the MMC3 $C001 write glitch.
  
- MEGA-CHIP:
  - Change the default IPF from `3000` to `5000`.
  - Add collision detection when drawing font sprites with mega mode on, by setting `vF` to 1.

- SUPER-CHIP
  - Change the small and big font offsets to $00 and $50 for the HP48 based variants.
  - Implement quirk where FX75 and FX85 only support v0-v7 on the legacy SUPER-CHIP 1.0 and SUPER-CHIP 1.1 variants.

- XO-CHIP
  - Change the small and big font offsets to $00 and $50.

- Atari 2600: 
  - Properly bind the `S` and `K` keys to the down button of joysticks 0 and 1, respectively.

## 2.0.0

- Add Atari 2600 core, with support for left and right joysticks, and a [cartridge database](https://github.com/munsie/vcs_cart_db) for game metadata.
- Add Commodore 64 core, with support for joystick, cartridge, and tape support.
- Add a new CHIP-8 system category, containing the newly added cores:
  - CHIP-8
  - STRICT CHIP-8
  - CHIP-8X
  - CHIP-48
  - SUPER-CHIP 1.0
  - SUPER-CHIP 1.1
  - SUPER-CHIP MODERN
  - XO-CHIP
  - MEGA-CHIP
  - HyperWaveCHIP-64
- The VIP CHIP-8 and VIP CHIP-8X system options have been moved to the new CHIP-8 category.
- Remove `bin` file extension for the COSMAC-VIP and RCA Studio II cores.
- Add support for the `nes20db` database file for retrieving NES game metadata.
- Add per-system settings:
  - Added Game Boy palette settings when playing with the DMG.
  - Added Atari 2600 settings for controlling the console switches, and overriding the TV format and cartridge type.
- When adjusting the window size based on the selected video size, take into account the system's pixel aspect ratio or the selected aspect ratio setting.
- NES: Fix bug where resetting the core while a game with NV-RAM was running and hotswapping the cartridge with another game that also has NV-RAM, would make the previous game write its saved data to the save file of the new game, thereby destroying the new game's saved data.
- Add new settings window.

## 1.0.0

- Initial release