# v2.0.0

THE CONFIG FILE HAS BEEN OVERHAULED! DELETE AND RECREATE IT.

## Changes

### General

- Change stack sizes for each tier
  - Redstone: 128 -> 512
  - Lapis: 512 -> 4,096
  - Iron: 1,152 -> 32,768
  - Gold: 2,048 -> 262,144
  - Diamond: 3,200 -> 2,097,152
  - Emerald: 2,147,483,647 (Unchanged)
  - Configurable
- Slots can remember items even when they've been fully removed from the dank
  - Default Extraction/Placement Mode is therefore All by default
    - Previous extraction/placement modes will need to be reapplied if All isn't preferred
  - Right click to delete the ghost item
- Balance recipes
  - Since the stack sizes have been heavily buffed, make them more expensive
  - Higher tiers now require the previous tier to craft
  - Also to hopefully prevent so many leftover crafting items
  - Add config setting that restores the old recipes
- Danks' frames can be dyed
  - Similar to Leather armor; undye in a cauldron with water
  - Intended to make danks easier to differentiate at a glance in the inventory
- Using a filled bucket will put the empty bucket in the dank if it contains empty buckets

### Client

- The GUI functions more similarly to other inventories
  - Dragging to split items, double-clicking a partially-filled slot to pick up other similar items, etc.
- Added a contents preview
  - Could be broken in some GUIs that skip the PostText event
    - [WIP] Possibly can fix by making the preview not inline
- Overhauled tooltips
  - Can change formatting and visibility
- Customizable keys for dank actions
- [WIP] Add better localization _support_
  - [WIP] Still needs proper language files
- Change the selected color in the emerald dank to yellow to be more colorblindness friendly
- The framerate of the selected item rendered while the dank is held is no longer capped at 20 FPS
- Add Legacy settings from the original mod for elements like the HUD, tooltips, item glint, etc.
- Add more integrations (Mouse Tweaks, Inventory Tweaks, etc.)
- Dank actions are no longer hardcoded (but defaults have changed)

## Bug Fixes

- Glass pane Z fights with the frame of the model while looking in F5
- Docked danks won't void overflow when inserting through automation (AE2, etc.)
