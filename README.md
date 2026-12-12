# /dank/void

A continuation of the mod [/dank/null](https://www.curseforge.com/minecraft/mc-mods/dank-null) by p455w0rd to fix bugs and add features. Versions below v2.0.0 require [p455w0rd's Library](https://www.curseforge.com/minecraft/mc-mods/p455w0rds-library).

<img width="1490" height="977" alt="main_screenshot" src="https://github.com/user-attachments/assets/9c009739-3366-4b32-a985-f97200c43059" />

## Changes

### v1.8.0

- Added the ability to manually move as many items as possible to the player by holding an item and shift + double clicking a slot
- Emptying a slot will move the other items forward
- Added manual and automatic sorting
  - Auto-sorting is disabled by default
  - Sort mode is insert-order by default
    - Four modes: insertion, mod, name, quantity

### v1.9.0

- Overhauled the HUD to remove superfluous information (enabled by default)
  - Legacy HUD config option added for the original
  - Credit to [Bank Storage](https://www.curseforge.com/minecraft/mc-mods/bank-storage) for inspiration
- The HUD (both new and legacy) are movable using the config screen
- Added the ability to always show tooltips (disabled by default)
  - The original /dank/null mod always displayed them
  - Holding Shift now shows all tooltips
  - Holding a key (Ctrl, Alt, etc.) will show the relevant action tooltip
- Make auto-sorting enabled by default
- Inventory Bogo Sorter compatibility
  - Show locked slots while in GUI
  - Sorting the player's inventory while the dank is open
  - Move all to dank
  - Move similar to, from dank
  - Move single to dank
  - **Note**: For right now, LCtrl and LMenu (LAlt) are still hardcoded dank actions. If you use the default keybinds for Bogo Sorter, moving similar _from_ the dank requires the slot to be selected first, and moving a single item _from_ the dank isn't possible. If the keybinds were changed to a non-hardcoded dank action, the Bogo Sorter action works.
- Added ability to toggle shift + clicking to open the GUI
  - Enabled be default

### v2.0.0

## Bug Fixes

### v1.8.0

- The dank begins to flicker after a while
- Integer overflow deletes a slot's item
- Config screen won't save values after opening it once
- Full slots won't accept and void items using the GUI
- Count tooltip shows for slots with at least 1000 items instead of 10000

### v1.9.0

- Opening the dank by sneak + clicking is finicky
  - Sneak clicking will now only open the dank if the player isn't looking at a block
  - If a player isn't looking at a block but they're close to the edge of a block where they could fall, it will only open if the player isn't moving.
- Critical RCE vulnerability
  - Credit to [jbredwards](https://github.com/p455w0rds-MC-Mods/DankNull/pull/364)

### v1.9.1

- Vanilla logs and Bedrock have the ore dictionary tag "railBed"
  - My best guess is that this was leftover from debugging
- Ore Dictionary mode enabled for an item won't automatically pick up and convert items nor allow them to be inserted into existing slots
  - Can bypass Ore Dictionary insertion by manually placing an item into the dank (i.e. oak wood in dank with ore dictionary enabled would normally convert all other logWood to the oak; can put another logWood into the dank by picking up the stack and clicking in an empty slot). If multiple items in the dank share the same ore dictionary name, then the dank will prioritize not-full slots.
- [DV] Quantity tooltip does not show at exactly 10000 items

### v2.0.0

- Mod rewrite
- Mouse Tweaks support

## Upgrading from /dank/null (and /dank/void < v2.0.0)

**This mod _should_ be compatible with existing worlds, but please make a backup first just in case!**

If /dank/null is installed already, simply place this mod in the mods folder and remove the DankNull jar. This mod uses DankVoid.cfg, so DankNull.cfg may be deleted. If upgrading to a version of /dank/void ≥ v2.0.0 and p455w0rd's Library was installed only because of the /dank/null dependency, it may be deleted. For upgrading from a previous version to one ≥ v2.0.0, Danks will keep their inventory, but previously-customized dank settings like extraction/placement modes have been changed, so those will need to be set again, as the new default for extraction and placement is set to All now that there's a memory system for slots.

If you're upgrading from a version of /dank/void below v2.0.0, I recommend deleting the existing DankVoid.cfg file and allow it to get recreated, as it has been overhauled.

**Modpack developers (and players that upgrade themselves):**

If the modpack previously changed the recipe of /dank/null items for versions < v2.0.0, legacyRecipes set to true should restore the custom recipes. The new recipes (and the new generic panel core) were made because I've always found that having leftover colored glass and colored glass panes you likely will never use is a bit dissatisfying.

If it changed each dank's capacity for versions < v2.0.0, the capacity should be updated via the config now (and you'll likely see an error that the script can't run against the original /dank/null method to change it when you load a world). If any other bugs occur, please let me know. 
