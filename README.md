# Re-Indexed Enchanting for Paper (beta)

A plugin version of [Re-Indexed Enchanting](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting) for Paper servers on Minecraft 26.3 and 26.4.1. Players don't need to install anything. The server sends them the textures when they join.

> **This is a beta with only part of the mod.** Try it on a copy of your world first.

<img src="docs/menu.png" width="560" alt="The enchanting menu. A button shows a sword with Sharpness V and Unbreaking III, for 2 lapis and 2 levels.">

## What it does

- **Enchanting table:** every button shows the finished item before you pay.
- **Bookshelves:** put enchanted books in chiseled bookshelves near the table, and it can copy them onto your gear. A copied book can wear out.
- **Highest level:** V for most enchantments.
- **Book text:** look at a book in a chiseled bookshelf to see its enchantments.
- **Gilded Book:** a book that gets full-level enchantments. Craft it with 4 gold ingots around a book.
- **Vitalis and the Crystal Globe:** you can craft them, but for now they are only for show.

**Not included yet:** enchantment slots, the new anvil and grindstone, fishing, loot, librarians, mobs, XP changes and Forgery. The [Fabric mod](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting) has all of these.

## How to install

1. Use a [Paper](https://papermc.io/downloads/paper) server for Minecraft 26.3 or 26.4.1. Spigot doesn't work.
2. Put the plugin in the server's `plugins` folder and restart the server.
3. Open port **8163** (TCP), so players can download the textures. You can change the port in `plugins/Re-Indexed/config.yml`.
4. Players should accept the textures when they join. Without them, the enchanting menu doesn't look right.

If your host doesn't let you open another port, take `pack.zip` out of the plugin file (it opens like a zip), upload it somewhere and set `pack-url` to its address.

Operators can use `/reindexed items` for test items and `/reindexed room` to build a test room. The room needs open, flat ground north of you.

## Good to know

- Don't use this plugin in a world made with the Fabric mod. The mod's own items and blocks don't carry over.
- On a slow connection, a click right after the menu changes may not count. Click again.
- The menu follows the player's resource pack. It was tested with Recolourful Containers 3.1.4, light and dark. That version doesn't load on Minecraft 26.4.1 yet, so there it was tested with repaired copies.
- Not tested: Bedrock players, large servers and other plugins.

## Build

`./gradlew build` needs Java 25. The plugin is in `build/libs`. `tools/make_pack.py` rebuilds the textures in `pack` from the mod.

## Credits

- **finthechap** makes this version. **Astrazoey** made the original mod, [Indexed](https://github.com/Astrazoey/Indexed).
- The book covers are an edited version of [Enchanted Books: Re-covered](https://modrinth.com/resourcepack/enchanted-books-re-covered) by **carl_classic**, used with permission. They have their own license, see `pack/CREDITS.txt`.
- The code uses the [MIT license](LICENSE).
