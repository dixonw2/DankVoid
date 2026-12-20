# /dank/void

A continuation of the mod [/dank/null](https://www.curseforge.com/minecraft/mc-mods/dank-null) by p455w0rd to fix bugs and add features.

Versions ≥ 2.0.0 **_do not_** require [p455w0rd's Library](https://www.curseforge.com/minecraft/mc-mods/p455w0rds-library). Versions below 2.0.0 still do.

![main_screenshot](https://github.com/user-attachments/assets/416499c7-f7f7-4fd3-bf12-a4948e52f382)

---

Have a problem, an idea, or just want to provide general feedback? Please let me know [here](https://github.com/dixonw2/DankVoid/issues)!

## Changes

### General

- Expanded mod integration
  - Mouse/Inventory Tweaks, Inventory BOGO Sorter
- Added sorting
  - Manual, mod, name, quantity
  - Can move slots around in manual
- Danks are dyeable
  - Similar to leather armor; wash off in a cauldron
- Slots now remember their items
  - Right click deletes the ghost item
  - Because of this, extraction/placement modes default to All now
- Dank slot sizes are configurable with new defaults
  - Redstone: 128 → 512
  - Lapis: 512 → 4,096
  - Iron: 1,152 → 32,768
  - Gold: 2,048 → 262,144
  - Diamond: 3,200 → 2,097,152
  - Emerald: 2,147,483,647 (Unchanged)
- Updated recipes
  - More expensive to account for the new stack size defaults
  - Also made them so that there aren't so many leftover crafting items (notably colored glass/glass panes)
  - Legacy recipes can be enabled via config
    - If a modpack changed the recipes, enabling legacy recipes should restore them
- Added a whitelist/blacklist for items that can be inserted into the dank
- The Ore Dictionary functionality works consistently now
  - If Ore Dictionary is enabled for an item, then anything that is picked up/inserted into the dank that has that ore dictionary tag will auto convert to that item
  - Can add an item to the dank that shares the ore dictionary tag by manually putting it into the dank
  - Will attempt to insert the item into an existing slot first, then try converting for ore dictionary
- Emptying/filling a bucket will move the emptied/filled bucket to another dank slot automatically if it's already in the dank

### Client

- The dank GUI functions more similarly to a traditional inventory GUI
  - Double clicking to pick up similar items, Shift Double Clicking to extract multiple of the same type, etc.
- Overhauled tooltips/HUD
  - Tooltip visibility and formatting can be customized
  - Legacy options available via config
  - Credit to [Bank Storage](https://www.curseforge.com/minecraft/mc-mods/bank-storage) for inspiration for the HUD
- HUD can be repositioned via config screen
- Opening the dank by sneak + clicking can be toggled
- Opening the dank by sneak + clicking only works when the player isn't looking at a block
  - If the player is near an edge where they could fall off if the GUI opens, the player must not be trying to move
- Dank action keys (change placement mode, select, etc.) can be rebound
  - Defaults have changed
- Added a contents preview to the tooltip for the dank
- Emerald dank selected item color changed to be more colorblind friendly
- Selected item that rotates in the dank is no longer capped to 20 FPS

### Bug Fixes

- The dank begins to flicker after a while
- Integer overflow deletes a slot's item
- Config screen won't save values after opening it once
- Full slots won't accept and void items using the GUI
- Count tooltip shows for slots with at least 1000 items instead of 10000
- Critical RCE vulnerability
  - Credit to [jbredwards](https://github.com/p455w0rds-MC-Mods/DankNull/pull/364)
- Glass panes Z-fight with the frame while in third person
- Preventing the GUI from opening while a player is near an edge only checks if the block beneath the player is air; could still allow players to open the GUI and fall if it's any other block and that block doesn't have a full collision box

## Upgrading from /dank/null

**This mod is compatible with existing worlds and modpacks that use /dank/null, but please make a backup just in case!**

If /dank/null is already installed, place this mod in the mods folder and remove the DankNull jar. If /dank/null was the only mod that used p455w0rd's Library, it may be removed. If anything was changed in DankNull.cfg, those changes will need to be added again to DankVoid.cfg. As noted above, the danks now default to All for extraction/placement modes, and existing danks _will_ need to have their modes changed again if All isn't preferred.
