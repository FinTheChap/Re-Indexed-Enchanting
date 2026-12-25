# Re-Indexed Enchanting for Paper (test version)

A small test of [Re-Indexed Enchanting](https://github.com/outpostlord46-lab/Re-Indexed-Enchanting) as a Paper plugin for Minecraft 26.4.1. Players don't need to install a mod. The server sends them the textures.

**In this test**

- The enchanting table menu, with the finished item on every button.
- Copying books from chiseled bookshelves, and books that wear out.
- Floating text for the book you look at.
- Gilded Books, Vitalis and the Crystal Globe. Vitalis and the globe are only for show.

**Not included:** enchantment slots, the new anvil and grindstone, fishing, loot, villagers, mobs and Forgery.

## Try it

1. Run `server/start.bat`. The first time, it stops and asks you to accept Minecraft's EULA: open `server/eula.txt`, read the link and change `false` to `true` if you agree. Then start it again.
2. Type `op YourName` in the server window.
3. Join `localhost` with a normal Minecraft 26.4.1 and accept the textures.
4. Type `/reindexed items` and `/reindexed room`.

The test server only accepts players on this computer.

## Build

`./gradlew build` needs Java 25. The plugin is in `build/libs`. `tools/make_pack.py` rebuilds the textures in `pack` from the mod.

## Credits

- **finthechap** makes this version. **Astrazoey** made the original mod, [Indexed](https://github.com/Astrazoey/Indexed).
- The book covers are based on [Enchanted Books: Re-covered](https://modrinth.com/resourcepack/enchanted-books-re-covered) by **carl_classic** and have their own license, see `pack/CREDITS.txt`.

## Resource packs

The enchanting menu is built from the player's own enchanting table picture, so it follows their resource pack. Tested with Recolourful Containers 3.1.4, light and dark. Version 3.1.4 doesn't load on Minecraft 26.4.1 by itself, so the test used private copies with that repaired. Nothing from those packs is included here.
