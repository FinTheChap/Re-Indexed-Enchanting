# Moving the mod's features to the Paper plugin

Compares the Fabric mod (26.4.1) with the Paper plugin (for Minecraft 26.3 and 26.4.1). Written on 25 December 2026.

Steps 1 to 3 are built, as version 0.2.0 beta. They are not published yet. Nothing under "Missing" has been built or tested in the plugin yet. The notes on what is possible are expectations.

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
- [x] Settings for all of these

## Missing

| Area | What the mod adds |
|---|---|
| Enchantments | Forgery, the balance changes and Dungeons and Taverns support |
| Mobs | Mixed armor, trims, more weapons and higher drop chances |
| XP | The same XP for every level, double XP from night mobs, and sculk XP |
| Recipes | Bottles o' Enchanting from sculk, and netherite ingots back to scrap |
| Extras | Advancements, coloured letters from shelves, chainmail bonus and other small combat changes |
| Settings | Switches and numbers for almost everything. The plugin has them for its textures and for steps 1 to 3. |

Probably the hardest: Forgery and the same XP for every level.

## Suggested order

Add settings for each part as it is built.

### Step 1: slots, anvil, grindstone and Vitalis

These depend on each other.

- [x] Slots and Overcharged
- [x] Anvil prices and repairs
- [x] Fixing anvils with iron blocks
- [x] Grindstone
- [x] Vitalis repairs

The grindstone counts 30 XP as one level, like the mod. This is a setting, because levels in the plugin still need the normal amount of XP.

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
- Forgery is missing from the librarians' lists until step 4, and so are the Dungeons and Taverns chests and books.
- The swamp hut chest and the library display are placed when all chunks around them exist, not while the structure is generated.
- `tools/make_data.py` copies the lists and loot tables from the mod. Run it again when they change there.

### Step 4: the rest

- [ ] Mobs
- [ ] XP and recipes
- [ ] Forgery, balance changes and Dungeons and Taverns support
- [ ] Advancements, coloured letters and combat changes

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
