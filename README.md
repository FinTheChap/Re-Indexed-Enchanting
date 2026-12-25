# Re-Indexed Enchanting for Paper (beta)

A plugin version of [Re-Indexed Enchanting](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting) for Paper servers on Minecraft 26.3 and 26.4.1. Players don't need to install anything. The server sends them the textures when they join.

> **This is a beta.** It has almost everything from the mod, but some parts work a little differently. Try it on a copy of your world first.

<img src="docs/menu.png" width="560" alt="The enchanting menu. A button shows a sword with Sharpness V and Unbreaking III, for 2 lapis and 2 levels.">

## What it does

- **Enchanting table:** every button shows the finished item before you pay.
- **Bookshelves:** put enchanted books in chiseled bookshelves near the table, and it can copy them onto your gear. A copied book can wear out.
- **Highest level:** V for most enchantments.
- **Book text:** look at a book in a chiseled bookshelf to see its enchantments.
- **Gilded Book:** a book that gets full-level enchantments. Craft it with 4 gold ingots around a book.
- **Slots:** every enchantment level uses one of the item's slots, shown as "8/12" in its description. Items with too many are **Overcharged**: they still work, but can't be repaired, and Mending does nothing on them.
- **Anvil:** prices depend on the enchantments of the finished item, up to 30 levels. Levels of the same enchantment add up. One matching material, such as a diamond, repairs an item fully, and new names are free.
- **Forgery:** a new enchantment. Each level makes the anvil 5 levels cheaper, and Vitalis repairs need fewer items. Librarians sell it, and the table can copy level I from a book in a shelf.
- **Balance:** Sharpness, Protection, Knockback, Punch, Quick Charge, Swift Sneak and Fortune are weaker per level, because they go up to V.
- **High levels that matter:** every level of Infinity, Mending, Flame and Channeling does more. Infinity I keeps 60% of your arrows, and V keeps all of them. Riptide tridents can be thrown when it's dry.
- **Vitalis:** repairs any gear in an anvil without levels. Craft 4 with an amethyst shard, a copper ingot and lapis lazuli.
- **Broken anvils:** use an iron block on a chipped or damaged anvil to fix it by one stage. A dispenser can do it too.
- **Grindstone:** gives more XP for better enchantments, but takes a quarter of the item's durability. It never breaks the item.
- **Crystal Globe:** turns enchantments you don't need into a bonus for the enchanting table. Craft it with 4 amethyst shards, 3 glass, a diamond and an iron ingot.
  1. Use enchanted items or books on it. Every enchantment loses one level, and the globe may fill up a little.
  2. When it is full, use it with an empty hand. You get XP and the **Enchanted** effect for 5 minutes.
  3. While you have the effect, the enchanting table gives an extra level for free, up to IV.
  - Enchanted is Minecraft's Luck effect with a new name and icon, but without better loot. Luck from commands or other plugins looks and works like Enchanted too.
  - Lapis lazuli, ender pearls, Vitalis and a few other items give a little XP when you use them on the globe.

- **Fishing:** hold bait in your off hand for better catches and better enchanted books. One bait is used per catch.
  - Seeds and rotten flesh are weak bait. Spider eyes, sweet berries and glow berries are better. Slimeballs and glow ink sacs are the best.
  - A full moon at night helps too. Rain and Conduit Power each count as 2 more levels of Luck of the Sea.
  - Books and some treasure depend on the biome. The best catches need open water.
- **Librarians:** sell enchanted books at villager levels 2, 4 and 5. The first and last depend on the biome. Master librarians near each other try to sell different books. Master fishermen can sell Lure or Luck of the Sea.
- **Chests:** more gear, more of it enchanted, and sometimes Gilded Books and Vitalis.
- **Books in structures:** about half of them match the place, such as Frost Walker in igloos. Trail Ruins can have books too.
- **New structures:** swamp huts get a chest, and stronghold libraries show an example enchanting setup.

- **Mobs:** zombies and skeletons wear mixed armor, sometimes with trims, and use more kinds of weapons. They wear armor as often as before. Mobs drop their gear more often.
- **XP:** every level needs 30 XP, so high levels are easier to reach. Monsters that spawned outside at night give twice as much. Copper, iron and gold ore give XP too, and so does natural sculk, even with Silk Touch. When you die, you drop XP for all your levels.
- **Bottles o' Enchanting:** craft one with 8 sculk and a glass bottle, or brew sculk with Splash Awkward Potions.
- **Netherite scrap:** a netherite ingot gives 4 scrap, which can repair netherite gear.

- **Combat:** each worn piece of chainmail gives 1 more armor point. Every arrow of a volley hurts, because a projectile no longer protects its target from the next hit.
- **Colored letters:** letters fly from chiseled bookshelves to the enchanting table, in the colors of the enchantments stored there.
- **Advancements:** 18 new ones, on their own page.

### With Dungeons and Taverns

If your server uses the [Dungeons and Taverns](https://modrinth.com/datapack/dungeons-and-taverns) datapack, the plugin supports it automatically. Tested with version 6.2.0.

- **Enchantments:** most of its enchantments go up to level V and conflict with fewer others. Some are weaker per level. That also changes items players already have.
- **Enchanting table:** it never picks these enchantments by itself. It can copy them from a book in a chiseled bookshelf onto gear, but the book loses a level every time.
- **Books:** some structures can have them, such as Outreach in desert pyramids.
- **Chests:** its chests get better gear, and gear in the best chests can have its enchantments.

Librarians keep the special trades for its keys. Photosynthesis still repairs Overcharged items, which it doesn't do in the mod. To switch the support off, set `enabled: false` under `dungeons-and-taverns`.

## How to install

1. Use a [Paper](https://papermc.io/downloads/paper) server for Minecraft 26.3 or 26.4.1. Spigot doesn't work.
2. Put the plugin in the server's `plugins` folder and restart the server.
3. Open port **8163** (TCP), so players can download the textures. You can change the port in `plugins/Re-Indexed/config.yml`.
4. Players should accept the textures when they join. Without them, the enchanting menu doesn't look right.

If your host doesn't let you open another port, take `pack.zip` out of the plugin file (it opens like a zip), upload it somewhere and set `pack-url` to its address.

Operators can use `/reindexed items` for test items and `/reindexed room` to build a test room. The room needs open, flat ground north of you.

## Settings

You can change the slots, enchantments, prices, repairs, the Crystal Globe, fishing, librarians, chests, structures, mobs, combat, XP, recipes, letters, advancements and Dungeons and Taverns support, or switch them off, in `plugins/Re-Indexed/config.yml`. Restart the server afterwards.

## Updating from 0.1.0

- Items keep all their enchantments. Items over their slot limit become Overcharged, so they can't be repaired anymore. Set `enabled: false` under `slots` if you don't want this.
- Some enchantments get weaker, also on items players already have. Set `balance: false` under `enchantments` if you don't want this. Infinity I to IV no longer keep every arrow, and Mending repairs less from large XP orbs, unless you set `higher-levels: false`.
- The new settings are added to your `config.yml`.
- Players keep their levels. From then on, every level needs 30 XP. Set `same-for-every-level: false` under `xp` if you don't want this.
- Villagers keep the trades they already have, and chests that were already opened don't change. New chests in swamp huts and the example in libraries only appear in newly generated parts of the world.

## Good to know

- The "8/12" line is saved on the item. Before you remove the plugin, set `show-on-items: false`. The line then goes away from items in a player's inventory, but stays on items in chests until a player takes them.
- If you remove the plugin, Forgery disappears from items. The items and their other enchantments stay.
- Minecraft 26.3 may crash while it loads a server's textures. This happened on our test computer with every texture pack, even an empty one. Minecraft 26.4.1 was more stable in our tests.
- Don't use this plugin in a world made with the Fabric mod. The mod's own items and blocks don't carry over.
- On a slow connection, a click right after the menu changes may not count. Click again.
- The menu follows the player's resource pack. It was tested with Recolourful Containers 3.1.4, light and dark. That version doesn't load on Minecraft 26.4.1 yet, so there it was tested with repaired copies.
- Not tested: Bedrock players, large servers and other plugins.

## Build

`./gradlew build` needs Java 25. The plugin is in `build/libs`. `tools/make_pack.py` rebuilds the textures in `pack` from the mod, and `tools/make_data.py` the loot tables and lists in `src/main/resources/datapack`.

## Credits

- **finthechap** makes this version. **Astrazoey** made the original mod, [Indexed](https://github.com/Astrazoey/Indexed).
- The book covers are an edited version of [Enchanted Books: Re-covered](https://modrinth.com/resourcepack/enchanted-books-re-covered) by **carl_classic**, used with permission. They have their own license, see `pack/CREDITS.txt`.
- The code uses the [MIT license](LICENSE).
