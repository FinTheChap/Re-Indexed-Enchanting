# Re-Indexed Enchanting

Re-Indexed Enchanting is a Fabric mod that makes enchanting in Minecraft less random. You collect enchanted books, put them on shelves around your enchanting table, and the table can copy them onto your gear. Before you pay, you see exactly what you will get.

There is also a [plugin for Paper servers](#paper-plugin-beta), so players can join without installing the mod.

<img src="docs/images/enchanting.gif" width="640" alt="Each button of the enchanting table shows a different finished sword. One is clicked and the sword is enchanted.">

**Download the mod** for [Minecraft 26.4.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/26.4.1), [Minecraft 26.3](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/26.3.6), [Minecraft 1.21.11](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.21.11), [Minecraft 1.21.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.21.1.1) or [Minecraft 1.20.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.20.1). See [how to install it](#how-to-install).

> **Back up your world before you add this mod.** It has not been tested on older worlds yet.

## What changes

- **Enchanting table:** shows the finished item before you pay. Normally you only see part of the result.
- **Bookshelves:** can also hold enchanted books for the table to copy.
- **Highest level:** V for most enchantments, even ones that normally stop earlier, such as Looting.
- **Slots:** limit how many enchantments fit on one item, so you choose what matters most.
- **Anvil:** no longer gets more expensive each time you use the same item.
- **Librarians:** sell different books in each biome.
- **Fishing:** depends on your bait, the weather and the biome.

## How to enchant

1. **Place an enchanting table with bookshelves around it.** Up to 15 bookshelves count. Each one can raise the level you are offered.
2. **Add chiseled bookshelves and put enchanted books in them.** Keep the normal bookshelves too, because they are what finds the books.
3. **Put your item and some lapis lazuli in the table.** You get three offers.
4. **Move your mouse over each button.** You see the finished item.
5. **Click the one you want.** If you don't like any of them, change the books on your shelves.

<img src="docs/images/table.png" width="440" alt="A button in the enchanting table shows a sword with Sharpness II, Bane of Arthropods V and Looting V">

**What it costs:** you need the full number of levels, but only pay a tenth of it. For an offer of 20 you need level 20, and pay 2 levels and 2 lapis lazuli.

**How to get level V:** the table stops at level IV. To get Sharpness V, you need a Sharpness V book in a chiseled bookshelf. A few stop earlier at the table, even with a book: Unbreaking at III, Mending at II and Forgery at I.

**Books wear out:** each time a book is copied, it has a 35% chance to lose a level. A level I book that loses its level is gone.

## Features

### Bookshelves you can read

Look at a book in a chiseled bookshelf to see its name and enchantments. Every enchantment also has its own book cover, so you can find the right one quickly.

<img src="docs/images/chiseled-shelf.png" width="560" alt="Looking at a book in a chiseled bookshelf shows that it is Sharpness V">

<img src="docs/images/book-covers.png" width="480" alt="A chest full of enchanted books, each with a different cover">

### Enchantment slots

Each item has a number of slots, and each enchantment level uses one. For example, Sharpness V and Looting V use 10 of the 12 slots on a diamond sword.

| Sword material | Slots |
|---|---|
| Gold | 20 |
| Wood | 18 |
| Stone | 16 |
| Iron or copper | 14 |
| Diamond or netherite | 12 |

An item with too many enchantments is **Overcharged**. It still works, but you can't repair it and Mending stops working. A curse gives you one slot back.

### Gilded Books

The table can enchant two kinds of book:

- **Normal book:** gets only half the level. The table can't copy it from a shelf.
- **Gilded Book:** gets the full level, up to IV, and can be copied from a shelf. Craft it with 4 gold ingots and a book. It can't get Unbreaking.

### Anvil and grindstone

<img src="docs/images/anvil.png" width="360" alt="Adding a Looting book to a diamond sword in an anvil for 14 levels">

- **Anvil price:** depends on the enchantments of the finished item, and is never more than 30 levels.
- **Repairs:** one matching material, such as a diamond, repairs an item fully. This costs levels.
- **Repairs without levels:** use **Vitalis** instead. Craft 4 of them with an amethyst shard, a copper ingot and lapis lazuli.
- **Broken anvils:** use an iron block on a chipped or damaged anvil to fix it.
- **Grindstone:** gives more XP for better enchantments, but takes a quarter of the item's durability. It never breaks the item.

### Crystal Globe

<img src="docs/images/crystal-globe.png" width="360" alt="A glowing Crystal Globe on a stand">

The Crystal Globe turns enchantments you don't need into a bonus for the enchanting table.

1. Use enchanted items or books on the globe. Each enchantment loses one level and may fill the globe a little.
2. When the globe is full, use it with an empty hand.
3. You get XP and the **Enchanted** effect for 5 minutes. While you have it, the table gives you extra levels for free, up to IV.

Craft it with 4 amethyst shards, 3 glass, a diamond and an iron ingot.

### Fishing

<img src="docs/images/fishing.png" width="640" alt="Fishing at night under a full moon, with bait in the off hand">

Hold bait in your off hand to catch better things. Each catch uses one.

| Bait | Power |
|---|---|
| Most seeds, rotten flesh | +1 |
| Spider eyes, sweet berries, glow berries | +2 |
| Slimeballs, glow ink sacs | +3 |

The Luck effect adds up to 2 more, and a full moon adds 1. Rain and Conduit Power help as well. Your fishing rod shows your current bait power.

Treasure depends on the biome you fish in, and so do the enchanted books.

### Finding enchanted books

- **Librarians** sell different books in each biome, so it's worth visiting other villages.
- **Structures** have books that fit the place. Mineshafts often have Fortune and Efficiency, for example.
- **Swamp huts** now have a chest.
- **Stronghold libraries** have a small example of an enchanting room, with a few books you can take.

### Mobs and XP

<img src="docs/images/mob-gear.png" width="640" alt="Zombies wearing different mixes of armor with colorful trims">

- Mobs wear mixed armor, sometimes with trims, and use more kinds of weapons.
- Monsters that spawn outside at night drop twice as much XP.
- Every level needs the same amount of XP, so high levels are easier to reach.
- You can craft or brew Bottles o' Enchanting with sculk.

## Settings

Don't like a feature? You can turn almost all of them off, or change their numbers. Install [Mod Menu](https://modrinth.com/mod/modmenu) to get a settings screen, or edit `config/indexed.json`. On a server, the server's settings are used.

The new book covers are a resource pack. To get the normal covers back, turn off "Re-Indexed book covers" in the resource pack menu.

## How to install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.4.1, 26.3, 1.21.11, 1.21.1 or 1.20.1.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) and this mod ([26.4.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/26.4.1), [26.3](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/26.3.6), [1.21.11](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.21.11), [1.21.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.21.1.1) or [1.20.1](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/1.20.1)). Pick the files for your Minecraft version.
3. Put both files in your `mods` folder.

For multiplayer, the server and every player need the mod. Remove the original Indexed mod first, because this one replaces it.

## Paper plugin (beta)

Do you run a [Paper](https://papermc.io/downloads/paper) server? The plugin brings almost everything from the mod to Minecraft 26.3 and 26.4.1. **Players don't need to install anything.**

<img src="https://raw.githubusercontent.com/FinTheChap/Re-Indexed-Enchanting/Paper-Plugin/docs/menu.png" width="480" alt="The plugin's enchanting menu. A button shows a diamond sword with Sharpness V and Unbreaking III, for 2 lapis lazuli and 2 levels.">

**How it works**

- **Everything runs on the server.** When players join, the server sends them the textures for the menu, book covers and new items. They should accept them.
- **The enchanting table opens the plugin's own menu.** It looks like the normal one, and every button shows the finished item before you pay.
- **Shelf books work like in the mod.** Look at one to see its name and enchantments as floating text. The table can copy it onto your gear, and it can wear out.
- **Slots are written on the item,** for example "8/12".
- **The other features are included too:** the anvil and grindstone, Forgery, Gilded Books, Vitalis, the Crystal Globe, fishing, librarians, chest loot, mob gear, XP changes, advancements and Dungeons and Taverns support.

**What differs from the mod**

- The Enchanted effect replaces Minecraft's Luck effect, so Luck doesn't improve fishing. Fished books go up to level IV instead of V.
- Settings are in `plugins/Re-Indexed/config.yml`. There is no settings screen.

**How to install it**

1. Back up your world. Don't use the plugin in a world made with the Fabric mod, because the mod's own items and blocks don't carry over.
2. Put the [plugin](https://github.com/FinTheChap/Re-Indexed-Enchanting/releases/tag/paper-0.2.0-beta) in the server's `plugins` folder and restart the server. Spigot doesn't work.
3. Open port **8163** (TCP), so players can download the textures. You can change the port in the settings.

Minecraft 26.3 may crash while loading a server's textures. 26.4.1 was more stable in our tests. The plugin hasn't been tested with Bedrock players or on large servers.

[Full plugin instructions](https://github.com/FinTheChap/Re-Indexed-Enchanting/tree/Paper-Plugin#readme)

## Using other mods

**These work well together**

- **Dungeons and Taverns:** its enchantments have their own book covers, and you can copy them from shelves. On Minecraft 1.20.1 it only adds structures, no enchantments.
- **Terralith and Geophilic:** villagers and fishing fit their biomes.

**Don't use these together with this mod.** They change the same things:

| Mod | What clashes |
|---|---|
| Easy Magic | Enchanting table |
| Enchanting Infuser | Enchanting table |
| Easy Anvils | Anvil |
| Grind Enchantments | Grindstone |
| Universal Enchants | Which enchantments can be combined |
| LevelZ | Anvil, enchanting table, fishing and XP |

<details>
<summary><b>More about other mods and datapacks</b></summary>

**Mods that do the same as one of our features.** Both will work at once. If that's too much, turn ours off in the settings:

| If the other mod changes | Turn this off |
|---|---|
| Anvil repairs | Repair anvils |
| What mobs wear | Varied mob gear |
| How often mobs drop gear | Gear drop change |
| XP levels | Linear XP |

**Enchantments from other mods.** The table only gives them by copying a book from a shelf, and the book loses a level every time. This includes Dungeons and Taverns. Expert librarians can sell them if the other mod allows it.

**Tools and armor from other mods.** They get slots automatically. You can set your own numbers in `config/indexed.json`.

**Biomes from other mods.** Each one is matched to desert, jungle, plains, savanna, snow, swamp or taiga. A datapack can change this with the biome tag `indexed:villager_type/<type>`.

</details>

## Credits

- **finthechap** makes and maintains this version.
- **Astrazoey** made the original mod, [Indexed](https://github.com/Astrazoey/Indexed).
- **carl_classic** made [Enchanted Books: Re-covered](https://modrinth.com/resourcepack/enchanted-books-re-covered). Our book covers are based on it and used with permission.

The code is under the [MIT license](LICENSE). The book covers have [their own license](fabric/src/main/resources/resourcepacks/book_covers/CREDITS.txt).

<details>
<summary><b>Build it from the source code</b></summary>

You need Java 25. Run this in the project folder:

```
./gradlew build
```

The mod file will be in `fabric/build/libs`.

</details>
