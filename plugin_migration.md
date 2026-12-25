# Moving the mod's features to the Paper plugin

Compares the Fabric mod (26.4.1) with the Paper plugin (for Minecraft 26.3 and 26.4.1). Written on 25 December 2026.

All four steps are built, as version 0.2.0 beta. It is not published yet.

## Already in the plugin

- [x] New enchanting table, with the finished item on each button
- [x] Copying books from chiseled bookshelves, and books that wear out
- [x] Level V for most enchantments
- [x] Text for the shelf book you look at
- [x] Book covers
- [x] Gilded Books
- [x] Slots and Overcharged
- [x] Anvil prices and repairs, Vitalis, and fixing anvils with iron blocks
- [x] Grindstone
- [x] Crystal Globe and the Enchanted effect
- [x] Fishing
- [x] Librarians and master fishermen
- [x] Chest loot, books in structures, the swamp hut chest and the library display
- [x] Forgery and the balance changes
- [x] Mob gear, night mobs and gear drops
- [x] The same XP for every level, and XP from sculk, ores and dying
- [x] Recipes for Bottles o' Enchanting and netherite scrap
- [x] Advancements, coloured letters and combat changes
- [x] Dungeons and Taverns support
- [x] Settings for all of these

## Missing

| Area | What the mod adds |
|---|---|
| Settings | Switches and numbers for almost everything. The plugin has them for its textures and for everything built so far. |

## Suggested order

Add settings for each part as it is built.

### Step 1: slots, anvil, grindstone and Vitalis

These depend on each other.

- [x] Slots and Overcharged
- [x] Anvil prices and repairs
- [x] Fixing anvils with iron blocks
- [x] Grindstone
- [x] Vitalis repairs

The grindstone counts 30 XP as one level, like the mod. This is a setting. Change it together with `per-level` under `xp`.

### Step 2: Crystal Globe

- [x] Recycling enchantments, XP and the Enchanted effect

Different from the mod:

- The Enchanted effect is Minecraft's Luck effect with a new name and icon, because a server can't add its own effect. Its loot bonus is removed.
- Luck from commands or other plugins also counts as Enchanted. Remember this for bait power in step 3, which uses Luck in the mod.
- A full globe ignores enchanted items. In the mod they still lose a level, without filling anything.
- The globe itself glows, but doesn't light up the blocks around it.
- A comparator can't read how full the globe is.
- Break and sparkle particles are normal Minecraft ones.

### Step 3: finding books and gear

- [x] Fishing
- [x] Librarians
- [x] Chest loot and structures

Different from the mod:

- Luck doesn't count for bait, because it is the Enchanted effect here. Bait and a full moon give at most 4 power instead of 6, so fished books go up to level IV instead of V.
- The fishing advancements and the "Fish Caught" statistic still follow the catch Minecraft would have given.
- The swamp hut chest and the library display are placed when all chunks around them exist, not while the structure is generated.
- `tools/make_data.py` copies the lists and loot tables from the mod. Run it again when they change there.

### Step 4: the rest

- [x] Mobs
- [x] XP and recipes
- [x] Forgery and balance changes
- [x] Dungeons and Taverns support
- [x] Advancements, coloured letters and combat changes

Different from the mod:

- Dungeons and Taverns: Photosynthesis still repairs Overcharged gear, because Paper doesn't tell plugins about repairs by enchantments.
- Its enchantments are changed through Minecraft's own code, because Paper has no way to do it. If one isn't what the plugin expects, for example after an update, it stays unchanged and the server log says so.
- `tools/make_data.py` has a list of its key trades for librarians. Check it when Dungeons and Taverns adds new ones.
- Other datapacks with new enchantments don't get the mod's special rules: they stay in the table if they allow it, and librarians don't sell them.
- Only mobs that spawn by themselves get varied gear, not those from spawners, trial spawners, commands or other plugins.
- XP from advancements, commands and plugins that give XP directly still counts Minecraft's own way, because the server doesn't tell plugins about it.
- Forgery does nothing in the enchantment itself. The plugin's anvil looks for it.
- If the plugin is removed, Forgery disappears from items. Everything else on them stays (tested).
- Fortune is worked out again when a block drops its items. Plugins that change drops before that may not work with it.
- The letters are small text displays, because a server can't color Minecraft's own letter particles. The player's particle setting doesn't hide them.
- The chainmail bonus belongs to the player or mob that wears it. The armor bar shows it, but the item's description doesn't.
- "Once in a Full Moon" needs bait power 4 instead of 6, because Luck doesn't count for bait here.
- The names of the advancements are always in English.
- Placed sculk is remembered in the chunk. If something other than a player or a piston moves or removes it, the mark can be wrong.

## How slots work

**Like the mod**

- The same slot numbers, which server owners could change in the plugin's config. For swords:

  | Material | Slots |
  |---|---|
  | Gold | 20 |
  | Wood | 18 |
  | Stone | 16 |
  | Iron or copper | 14 |
  | Diamond or netherite | 12 |

- Each enchantment level uses one slot. A curse gives one back.
- Items with too many enchantments are Overcharged. They still work, but can't be repaired, and Mending does nothing on them.
- Each enchanting table button shows the slots the item will use, such as "8/12". The orb uses the item's real slot number and turns purple for Overcharged.

**Different from the mod**

- **The "8/12" line on items:** the mod works it out when you look at an item. The plugin writes it onto the item as description text. Items the plugin hasn't seen yet, such as gear in a chest, get it when a player picks them up.
- **Removing the plugin:** that line stays on the items, unless `show-on-items` was switched off first. Their enchantments don't change.
- **The anvil:** the "Overcharged" label becomes a line on the finished item.

**Servers that already use the beta**

- Items keep all their enchantments, but items above their limit become Overcharged and can no longer be repaired.
- Say this clearly in the release notes. The setting `slots: enabled` turns slots off.

## Before each release

- [ ] Test on both Minecraft 26.3 and 26.4.1
- [ ] Check that no items are lost or duplicated in the menus
- [ ] Check items and worlds from the previous version
- [ ] Update the README and its "Not included yet" list
