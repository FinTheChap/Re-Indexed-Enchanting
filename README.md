<div align="center">

<img src="common/src/main/resources/assets/indexed/icon.png" width="128" alt="Mod icon">

# Re-Indexed Enchanting

**Build a library, choose your books, and see what you'll get before you pay.**

An enchanting overhaul for Minecraft on Fabric.

![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-5b8731)
![Fabric](https://img.shields.io/badge/Loader-Fabric-dbd0b4)
![Java 25](https://img.shields.io/badge/Java-25-e76f00)
[![MIT license](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

**[Download](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting/releases/latest)** · [Features](#features) · [Settings](#settings) · [Credits](#credits)

<img src="docs/images/library.png" width="800" alt="An enchanting table surrounded by bookshelves and chiseled bookshelves">

</div>

This mod continues [Indexed](https://github.com/Astrazoey/Indexed) by Astrazoey. It reworks the enchanting table, anvil and grindstone, and gives you more ways to find good books: villagers, structures and fishing.

> [!WARNING]
> Back up your world before you install this. It has not been tested on older worlds yet.

## See it in action

<div align="center">
<img src="docs/images/enchanting.gif" width="640" alt="Hovering over the three buttons shows three different results, then the sword is enchanted">
</div>

Hover over a button to see the exact result. If you like it, click it. If not, change the books in your shelves.

## Features

### Enchanting table

<img align="right" src="docs/images/table.png" width="360" alt="The enchanting table showing a full preview of the enchanted sword">

- Each button offers one random enchantment. Up to 15 bookshelves can each raise its level.
- Books in nearby **chiseled bookshelves** can be copied onto your gear.
- The table only gives level V if you have that level V book on a shelf.
- You need enough levels for the full price, but you only pay a tenth of it in levels and lapis.

Copied books wear out. Each copy has a 35% chance to lower the book by one level, until it is gone. Dungeons and Taverns books always lose a level.

<br clear="right">

### Chiseled bookshelves

Look at a book in a shelf to see what it is. Letters that fly from the shelf to the table have the colour of its books.

<img src="docs/images/chiseled-shelf.png" width="560" alt="Looking at a Sharpness V book in a chiseled bookshelf">

### Enchantment slots

Every item has a limited number of slots, and each enchantment level uses one. Go over the limit and the item is Overcharged: an anvil won't repair it any more.

| Material | Slots on a sword |
|---|---|
| Gold | 20 |
| Wood | 18 |
| Stone | 16 |
| Iron, copper | 14 |
| Diamond, netherite | 12 |

Most enchantments go up to level V, so you have to decide what matters most on each item. Curses give one slot back.

### Books

- **Plain books** are cheap, but the table only gives them half the level. They can't be levelled up or copied.
- **Gilded Books** get the full level, up to IV. Craft one with 5 gold ingots and a book.
- **Every enchantment has its own cover**, so you can find the right book at a glance.

<img src="docs/images/book-covers.png" width="480" alt="Many enchanted books, each with a different cover">

### Anvil and grindstone

<img align="right" src="docs/images/anvil.png" width="320" alt="Adding a Looting book to a sword in an anvil for 14 levels">

- Anvil prices depend on the enchantments of the result, up to 30 levels. Repeated use doesn't cost extra.
- One matching material repairs an item fully. **Vitalis** also repairs, without costing levels.
- Use an iron block on a damaged anvil to repair it.
- The grindstone gives XP based on the enchantments, but costs some durability.

<br clear="right">

### Crystal Globe

<img align="right" src="docs/images/crystal-globe.png" width="280" alt="A full Crystal Globe next to amethyst clusters">

Use enchanted items on the globe to take one level off each enchantment and charge it. Use a full globe with an empty hand to get XP and the **Enchanted** effect, which adds free levels at the enchanting table.

<br clear="right">

### Fishing

<img src="docs/images/fishing.png" width="560" alt="Fishing under a full moon with bait in the off hand">

- Hold **bait** in your off hand, such as seeds, berries or slimeballs. Better bait gives better catches.
- The Luck effect and a full moon also add to your bait power, up to 6.
- Rain and Conduit Power each count as 2 extra levels of Luck of the Sea.
- Each biome has its own finds and enchanted books.

Your fishing rod shows your current bait power:

<img src="docs/images/bait.png" width="400" alt="A fishing rod tooltip showing bait power 6 out of 6">

### Books around the world

- **Librarians** sell books that depend on their biome, so it pays to travel.
- **Structures** have books that match the place. For example, Mineshafts often have Fortune and Efficiency.
- **Swamp huts** have a chest, and stronghold libraries show an example enchanting setup.

### Mobs and XP

<img src="docs/images/mob-gear.png" width="640" alt="Zombies and skeletons in mixed, trimmed armor">

- Mobs wear mixed armor with trims and carry more kinds of weapons.
- Hostile mobs that spawn under the night sky drop twice as much XP.
- Bottles o' Enchanting can be crafted or brewed with sculk.

## Settings

Almost every new feature can be switched off or adjusted, either in the settings screen through [Mod Menu](https://modrinth.com/mod/modmenu) or in `config/indexed.json`. On a server, the server's settings decide the gameplay.

<img src="docs/images/settings.png" width="560" alt="The settings screen">

The book covers are a separate resource pack. Turn them off in the resource pack menu to get the normal look back.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.3.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Download the mod from the [releases page](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting/releases/latest) and put it in the same folder.

Servers need the mod too. It replaces the original Indexed, so don't install both.

**Optional:** [Mod Menu](https://modrinth.com/mod/modmenu) for the settings screen, and Dungeons and Taverns, whose enchantments are supported.

## World generation mods

Villagers and fishing also work with biomes added by other mods and datapacks. A Terralith desert has desert villagers, desert books and desert catches. Villagers already in your world stay as they are.

If a biome ends up in the wrong group, a datapack can fix it with the biome tags `indexed:villager_type/<type>`. The types are `desert`, `jungle`, `plains`, `savanna`, `snow`, `swamp` and `taiga`.

## Incompatible mods

These mods change the same parts of the game, so don't use them together with this one:

| Mod | Conflict |
|---|---|
| Easy Magic | Enchanting table |
| Enchanting Infuser | Enchanting table |
| Easy Anvils | Anvil |
| Grind Enchantments | Grindstone |
| Universal Enchants | Which enchantments can be combined |
| LevelZ | Anvil, enchanting table, fishing and player XP |

The game still starts with them, but the log shows a warning.

## Using it with other mods

**Mods that do the same thing as one of our features.** Both work at once, so turn ours off in the settings if it's too much:

| Other mod | Turn off |
|---|---|
| Anvil Restoration, or other anvil repair mods | Repair anvils |
| Mods that change what mobs wear | Varied mob gear |
| Mods that change how often mobs drop gear | Gear drop change |
| Mods that change XP levels | Linear XP |

**Mods with new enchantments.** The enchanting table only gives them by copying a book from a chiseled shelf, and the book loses a level each time. Level 4 librarians can sell them if the mod allows it.

**Mods with new tools and armor.** Their slots are set automatically, based on how enchantable the item is. You can set your own numbers in `config/indexed.json`.

## Building it yourself

You need Java 25.

```
./gradlew build
```

The mod file is saved in `fabric/build/libs`.

## Credits

- **Astrazoey** made the original [Indexed](https://github.com/Astrazoey/Indexed).
- **finthechap** maintains this version.
- **carl_classic** made [Enchanted Books: Re-covered](https://modrinth.com/resourcepack/enchanted-books-re-covered), which the book covers are based on. They are used with permission.

The code uses the [MIT license](LICENSE). The book covers have [their own license](fabric/src/main/resources/resourcepacks/book_covers/CREDITS.txt).
