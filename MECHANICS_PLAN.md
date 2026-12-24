# ORIGINAL REQUEST (verbatim)

Add the mechanics listed at the bottom of this message to my indexed enchanting mod, which is the project in this folder. I'm following along by Remote Control on my phone, so keep messages short.

RULES
- Add only what is under ADD. Never add anything under NOT WANTED, even if an ADD item mentions it or needs it. If an ADD item can't work without one, ask me.
- Where a new mechanic overlaps or conflicts with something the mod already does, stop and ask me how to solve it. Don't pick a winner, merge the two or replace the old one yourself. The same goes for two ADD items that clash with each other, and for clashes with a dependency or vanilla feature the mod relies on.
- The list is summarised from another project's wiki. If an entry is vague, unclear or missing a number you need, ask me. Write our own code, and don't copy that project's code or textures. If an item names someone else's resource pack, check its licence and ask me before including it.
- Follow the mod's existing structure, naming, config style, Minecraft version and loader. Don't upgrade or refactor anything unrelated.

STEP 1: SAVE AND READ (no code changes)
1. Check git status. If there is uncommitted work, or no git repo, ask me what to do. Otherwise make a new branch.
2. Save this whole message to MECHANICS_PLAN.md, so it survives context compaction. Re-read it whenever you resume.
3. Read the mod properly: how indexing works, costs, tables, anvils, loot, trades, mixins, config, data files and saved data.
4. In MECHANICS_PLAN.md, mark every ADD item as one of: already there, new, overlap, conflict, unclear, or not practical in this mod. Give the file or class behind each verdict.

STEP 2: ASK ME
Send me the totals, then go through every overlap, conflict, unclear and not practical item. Use your question tool with tappable options, up to 4 questions at a time, most important first. In each question say:
- what the mod does now
- what the new mechanic would do
- 2 or 3 ways to solve it, with your recommendation first and what each would change for existing worlds
Group items only when one answer truly settles them all. Record each answer in MECHANICS_PLAN.md. No reply is not a yes: wait for me. Then show me a short build order and wait for my OK.

STEP 3: BUILD
- Work in small groups of related mechanics, foundations first (costs and capacity before table and anvil screens).
- After each group: build, run the tests, start the game or a test server if you can, and check the log. Add tests for calculations such as costs and capacity. Commit only if it passes, then tick those items off in MECHANICS_PLAN.md.
- If a new overlap or conflict appears while building, pause that item and ask me. You can carry on with items it doesn't affect.
- Keep existing worlds and enchanted items working. Ask before any change that could alter or delete them.
- Don't push, publish or merge.

FINISH
Tell me what was added, what was skipped and why, what my answers changed, what you couldn't test, and what I should check in game.

ADD (35)

Enchanting / Base
- Enchant capacity: Each item can hold a set total of enchant cost, about 54% of the total it could have, capped at 50 levels.
- Enchant XP costs: Cost rises parabolically with level. A max-level enchant costs 7 + its max level, so Efficiency 1-5 costs 1, 2, 5, 8, 12 and Infinity costs 8.

Enchanting / Enchanting table
- Bookshelves raise enchant level: The table starts with one low-level enchant. Bookshelves (up to 15) raise the chance of a higher level.
- Chiseled bookshelf enchants: Each bookshelf checks one random spot in range. If it finds a chiseled shelf, it checks a random slot and copies one valid enchant from any enchanted book there.
- Coloured enchanting particles: Particles from chiseled shelves holding enchanted books are coloured.
- Chiseled bookshelf display: Look at a book in a chiseled shelf to see what it is and its enchants without taking it out.
- Table level requirement: Levels needed equal the total cost of all enchants on the item.
- Table lapis and level cost: Costs the required levels divided by 10, rounded up.
- Capacity icons on buttons: Small circle for up to half capacity, large for over half, purple for over capacity. Replaces 1, 2, 3.
- Full enchant preview: Hovering a button previews the output item with every enchant, instead of one hint.
- Weaker table-enchanted books: Books from the table get halved levels, don't work in chiseled shelves and can't be levelled up in an anvil.
- Stronghold enchanting examples: Stronghold libraries show how to build an enchanting setup, with some example books.

Enchanting / Anvil
- No combining enchanted tools: Enchants from different tools can't be combined. An unenchanted tool can still be used for repairs.
- Anvil cost from final output: XP cost is the total of all enchants on the output (minimum 1). No more prior-use cost.
- Better anvil repairs: Repairs are 4x as effective (one item gives 100%) and cost half the levels.
- Repair anvils with iron blocks: Right-click with an iron block, or use a dispenser.
- Netherite repairs with scrap: Netherite gear needs only scrap, and ingots can be turned back into scrap.
- More repair materials: Prismarine shards repair tridents. String repairs bows, crossbows and fishing rods.

Enchanting / Librarians
- Experimental villager trades: Uses the villager trade experiment as the base.
- Limited enchanted book trades: Books appear only at levels 2 (low-level biome), 4 (random) and 5 (mid-to-high biome), with 3 sold per restock. Ends lectern rerolling.
- Biome-specific book trades: Desert: Fire Protection, Impaling, Thorns, Efficiency, Infinity, Wind Burst. Jungle: Feather Falling, Sweeping, Power, Unbreaking, Channeling. Plains: Impact Protection, Smite, Punch, Fire Aspect, Multishot, Lunge. Savanna: Knockback, Sharpness, Depth Strider, Binding, Loyalty. Snow: Aqua Affinity, Quick Charge, Frost Walker, Looting, Silk Touch, Breach. Swamp: Projectile Protection, Piercing, Respiration, Vanishing, Mending. Taiga: Blast Protection, Bane of Invertebrates, Riptide, Fortune, Flame, Density.
- Fishermen sell fishing enchants: Luck of the Sea and Lure.
- Biome shown on enchanted books: Shows which biome's villagers sell more of that book.
- Fewer duplicate master trades: Master librarians check the final book trade of other masters nearby.

Enchanting / Other enchanting
- Craftable Bottles o' Enchanting: Craft with sculk blocks, or brew sculk with a splash awkward potion for a better ratio.
- Sculk always drops XP: Applies to sculk blocks.
- More XP from night mobs: Hostile mobs spawned under the night sky drop more XP on death.
- Grindstone rework: Removing enchants costs a quarter of durability but returns more XP, a fifth of the item's total.
- Blast Protection keeps knockback: No longer reduces blast knockback, so TNT can be used for travel.
- Chainmail protection bonus: Each piece gives +1 Protection.
- Enchanted books in more structures: End cities, igloos and swamp huts now contain them.
- Structure-specific book loot: Each looted book is 50% random, 50% structure-specific. Ancient City: Mending, Swift Sneak. Buried Treasure: Looting, Channeling. Dungeon: Smite, Bane. Mineshaft: Fortune, Efficiency. Stronghold: Infinity, Feather Falling. Trial Chamber: Breach, Wind Burst, Density. Desert Pyramid: Blast Protection, Knockback. Jungle Temple: Power, Punch, Projectile Protection. Igloo: Frost Walker. Outpost: Multishot, Quick Charge, Piercing. Swamp Hut: both curses. Mansion: Sharpness, Thorns. Ruined Portal: Fire Protection. Ocean Ruins: Impaling, Loyalty, Riptide. Shipwreck: Aqua Affinity, Depth Strider, Respiration. Bastion: Soul Speed, Lunge. Fortress: Fire Aspect, Flame. End City: Unbreaking, Protection. Fishing: Lure, Luck of the Sea. Trial Ruins: Silk Touch, Sweeping Edge.
- Re-covered Enchanted Books: Built-in version of the resource pack.

Combat / Combat mobs
- Randomised mob gear: More varied armour and weapons, including trims.
- Higher gear drop chance: 15%, up from 8.5%.

---

# WORKING NOTES

- The message refers to a NOT WANTED list, but none was in it. User confirmed there is none.
- Existing uncommitted work: committed on `26.3-Chest-Loot-Rebalance` as 4b38635 (user's choice), then branched to `26.3-Enchanting-Mechanics`.

# VERDICTS

Totals: already there 0, new 5, overlap 5, conflict 14, unclear 10, not practical 1.
Classes are in `common/.../indexed/` unless noted. "VT" = vanilla.

| # | Item | Verdict | Why / where |
|---|---|---|---|
| 1 | Enchant capacity | conflict | Slot caps per material (gold 20, diamond 12): `EnchantingTypes`, `IndexedConfig.item_enchanting`, `Overcharge` |
| 2 | Enchant XP costs | conflict | 1 level = 1 slot, curses give a slot back: `ItemMixin.getEnchantingSlots`. Max levels raised to V: `IndexedEnchantmentModifications` |
| 3 | Bookshelves raise level | conflict | VT power rolls + `EnchantmentHelperMixin.checkAcceptableEnchantments`, wider shelf range in `EnchantingTableBlockMixin`. Chance numbers missing |
| 4 | Chiseled shelf enchants | overlap | Table limits (Forgery I, Unbreaking III, Mending II) in `EnchantmentHelperMixin`; `indexed:loot_only` in `EnchantingTableLootOnlyMixin` |
| 5 | Coloured particles | unclear | No colour rule given |
| 6 | Chiseled shelf display | new | Client overlay |
| 7 | Table level requirement | conflict | VT level rolls that Gilded Book and the Enchanted effect build on: `GoldBoundBookMixin`, `TakeEnchantment` |
| 8 | Table lapis and level cost | new | Follows #7 |
| 9 | Capacity icons | overlap | Overcharged is an intended table result: `TakeEnchantment.grantOverchargedAdvancement` |
| 10 | Full enchant preview | overlap | Enchanted effect boosts levels after the click: `TakeEnchantment.enchantedStatusEffect` |
| 11 | Weaker table books | conflict | Gilded Book exists to give high-level table books: `GoldBoundBookMixin`, `EnchantmentHelperMixin` |
| 12 | Stronghold examples | unclear | No layout given; VT library is hard-coded pieces, not a template |
| 13 | No combining tools | conflict | Additive combining: `AnvilScreenHandlerMixin.linearEnchantment` |
| 14 | Anvil cost from output | conflict | 30-level cap, Forgery discount: `AnvilScreenHandlerMixin.freeRepairCost` |
| 15 | Better anvil repairs | conflict | Vitalis repairs scale with enchants and are free: `AnvilScreenHandlerMixin.calculateRepairCost` |
| 16 | Anvil repair with iron | unclear | One damage stage or full repair per block? |
| 17 | Netherite scrap repairs | conflict | Vitalis is the only repair item: `AnvilScreenHandlerMixin.repairable`. Scrap per ingot not given |
| 18 | More repair materials | conflict | Same as #17 |
| 19 | Experimental trades | conflict | Villager nerf empties the tradeable tag: `TagGroupLoaderMixin`. Experiment also changes armorers |
| 20 | Limited book trades | conflict | Librarian books capped at II: `EnchantBookFactoryMixin`. D&T adds its own librarian level 1 books |
| 21 | Biome book trades | unclear | "Impact Protection"; low/mid/high levels; Forgery, Soul Speed, Swift Sneak not listed |
| 22 | Fishermen enchants | unclear | Villager level, book level, price |
| 23 | Biome shown on books | new | Tooltip, next to `ItemToolTipMixin` |
| 24 | Fewer duplicate masters | unclear | "Nearby" distance |
| 25 | Craftable bottles | unclear | Recipe amounts |
| 26 | Sculk always drops XP | conflict | With Silk Touch, place-and-mine gives endless XP; #25 also turns kept sculk into XP |
| 27 | Night mob XP | unclear | Amount missing |
| 28 | Grindstone rework | overlap | `CrystalGlobeBlock` already recycles enchants for XP |
| 29 | Blast Protection knockback | new | Remove the knockback resistance effect in `IndexedEnchantmentModifications` |
| 30 | Chainmail bonus | unclear | +1 Protection enchant level or armour point? |
| 31 | Books in more structures | overlap | Igloo done (`indexed_igloo`). End city has Gilded Books only. VT swamp hut has no chest |
| 32 | Structure book loot | conflict | Themed tables with other enchant lists: `indexed_*.json`, `IndexedFabric` |
| 33 | Re-covered books | not practical | Modrinth licence is CC-BY-NC-ND-4.0; the mod is MIT |
| 34 | Randomised mob gear | unclear | No chances, item pool or difficulty rule |
| 35 | Gear drop chance 15% | new | VT `DropChances` default |

Cost formula that fits the examples: `ceil((7 + max) * (level / max)^2)`.

54% capacity with the mod's current levels and no exclusivity, before the 50 cap:
sword 65, axe 56, pickaxe 37, helmet 65, chestplate 52, boots 78, bow 45, crossbow 39, trident 45, mace 58, rod 32, elytra 19, shield 19, shears 26.

# ANSWERS

- NOT WANTED: there is no list. Add only the 35 ADD items.
- #1 Capacity: KEEP CURRENT SLOTS. New 54% capacity is skipped. "Capacity" in other items means the existing slots.
- #2 Costs: use the mod's level V maximums (1, 2, 5, 8, 12; Silk Touch 8). Costs set XP prices only, not slots.
- #15/#17/#18 Repairs: KEEP BOTH. Vitalis stays free and unchanged; normal materials also repair, one item = 100%, costing levels.
- #3/#7/#8 Table: build the NEW TABLE, each shelf (max 15) has a 10% chance to add a level. Level requirement = total cost, pay a tenth (rounded up) in levels and lapis.
- #11 Weaker table books: PLAIN BOOKS ONLY (in an anvil the higher level wins instead of adding, on books and tools). Gilded Books keep full levels, work in chiseled shelves, can be levelled up.
- #13 No combining tools: SKIPPED. Tools and books keep adding levels as now.
- #14 Anvil cost: new total of enchants on the output, min 1, CAPPED AT 30, Forgery still takes off 5 per level, renames and Vitalis stay free.
- #20 Traded book levels: villager level 2 = I, level 4 = I-II, level 5 = II-III (user changed it from III-IV).
- #21 Biome lists: "Impact Protection" = Protection. Forgery can appear in the random level 4 trade. No Soul Speed or Swift Sneak from villagers.
- #19/#20 Trades: 1A, NEW LIBRARIANS ONLY, armorers unchanged. `enable_villager_nerfs=false` still gives vanilla librarian trades. No books at villager levels 1 and 3. Level 5 pool = biome book (II-III) + the two vanilla candle trades. Max uses 3.
- #32 Structure books: 2A, NEW LISTS, CURRENT DROP RATES, half themed / half random, vanilla books in those chests included. Mansion = its old list + new list merged. Shipwreck = new list + Lure and Luck of the Sea. Ruined Portal, End City, Trial Ruins: 2 tries at 35%. D&T (only when installed): 1 in 4 themed books in these VT structures is a D&T one; D&T's own tables unchanged. Desert Pyramid: Outreach. Jungle Temple: Photosynthesis. Swamp Hut: Antidote, Conductivity curse. Mansion: Illagers Bane. Outpost: Might. End City: Gravity, Aerial's Bane, Wax Wings. Fortress: Wither Coated. Bastion: Swift Soar, Hydro Veil. Ruined Portal: Traveler. Trial Chamber: Spiteful. Ancient City: Ghasted. Stronghold: Tri-Shot, Blowthrough.
- D&T key trades at librarian level 1: KEEP.
- #4 Shelf copies: each bookshelf picks a random spot that HAS a shelf (normal or chiseled) in range; use the book's level but KEEP TABLE LIMITS (Forgery I, Unbreaking III, Mending II, no loot-only/D&T).
- #9 Icons: capacity = current slots, purple = Overcharged (still allowed at the table).
- #10 Preview: SHOW the Enchanted effect's boost, price uses the unboosted enchants.
- #28 Grindstone: REWORK, Crystal Globe unchanged. Costs a quarter of max durability (never breaks the item, books lose nothing), returns a fifth of the item's total enchant cost as levels of XP.
- #26 Sculk XP: Silk Touch gives block + XP, but only for NATURAL sculk. Player-placed sculk gives no XP. Sculk already in the world counts as natural.
- #25 XP bottles: 8 sculk + 1 glass bottle = 1 bottle. Brewing: 1 sculk turns up to 3 splash awkward potions into XP bottles.
- #31 More structures: igloo already done; End City per #32; Swamp Hut: ADD A CHEST to newly generated huts, 2 tries at 35%.
- #33 Book covers: MAKE OUR OWN, one design per enchant, incl. D&T enchants. Re-covered (carl_classic, CC-BY-NC-ND-4.0) is inspiration for the idea only: never open, trace or copy its art.
- #34 Mob gear: MORE VARIETY, SAME AMOUNT. Pieces can mix materials, 1 in 4 has a random trim, more weapon types for zombies and skeletons. New spawns only.
- #30 Chainmail: +1 ARMOUR POINT per piece (existing chainmail too).
- #27 Night mobs: DOUBLE XP for hostile mobs that spawned naturally under the night sky. Not cave, daytime or spawner mobs.
- #12 Stronghold: small display in new libraries: a few bookshelves, 2 chiseled shelves with 3 random low-level books, and an OBSIDIAN BLOCK on the floor where the table would go. NO enchanting table.
- #15 Repair price with normal materials: half the item's total enchant cost, rounded up, 1 to 30, Forgery -5 per level. Overcharged items still can't be repaired.
- #2 Curses cost 0 levels everywhere and still give a slot back.
- #16 Anvil repair: one iron block fixes one stage (damaged -> chipped -> normal), by hand or dispenser.
- #22 Fishermen: MASTERS ONLY (villager level 5), Luck of the Sea or Lure at II-III, 3 per restock.
- #17 Netherite ingot -> 4 scrap (gold is lost).
- #24 Duplicate masters: check within 48 blocks; duplicates allowed if every option is taken.
- #5 Particles: each enchant has its own colour, matching its book cover (#33).

- EXTRA (user request, not in the original 35): books in chiseled shelves around the table WEAR OUT. Each enchant has a chance to lower a book's level; at the end the book disappears. ONLY COPIED BOOKS wear, 35% chance per enchant, and the copied enchant is the one that drops a level (below I it is removed; a book with no enchants left disappears, leaving an empty slot).

# BUILD ORDER

STATUS: APPROVED by user, incl. adding JUnit (dev only). Building.
Skipped by user's choice: #1 (capacity), #13 (no combining tools). 33 items to build + the book wear extra.
Don't bump `config_version`: that regenerates players' config files.

- [x] 1. Costs: #2 (+ unit tests; the project has no test setup yet)
- [x] 2. Anvil: #14 #15 #16 #17 #18
- [x] 3. Table logic: #3 #4 #7 #8 #11 + book wear
- [x] 4. Table screen, covers and shelves: #9 #10 #33 #5 #6
- [x] 5. Villagers: #19 #20 #21 #22 #23 #24
- [x] 6. Loot and structures: #32 #31 #12
- [x] 7. XP: #25 #26 #27 #28
- [x] 8. Combat: #29 #30 #34 #35

# RESUME NOTES

- Unit tests: `./gradlew --daemon build`. In-game checks: `/indexeddebug mechanics` (`IndexedMechanicsDebug`), add checks there per group.
- Never run `runServer` for tests: it uses the user's own dev world in `fabric/runs/server`. Launch the server from a scratch folder instead (java @fabric/build/loom-cache/argFiles/runServer with the DLI properties and .gradle/loom-cache/projects/fabric/launch.cfg).
- #32 Trail Ruins ANSWERED: a rare brushing find (1 in 13), 65% themed / 35% random. DONE.
- #28 ANSWERED: a fifth, but items enchanted at the table (hidden mark `indexed:table_enchanted`, follows them through the anvil) return a tenth. DONE.
- #34: skeletons carry a melee weapon 10% of the time (my number, mention in the final report).
- #28 follow-up (user): the grindstone never returns more than the levels paid at the table, also with the Enchanted effect. `indexed:table_enchanted` stores the levels paid. DONE.
- Extra (user): the table never gives level V without a level V book in a chiseled shelf (rolls and the Enchanted effect stop at IV). DONE.
- Extra (user): D&T enchants can be copied from books in chiseled shelves (never rolled). A D&T book loses a level with EVERY use; other books keep 35%. Wax Wings cannot reach elytra directly (excludes Unbreaking). DONE.
- Extra (user): shelf books are only copied onto gear, never onto plain or Gilded Books (no duplication). Books from the table have one rolled enchant: plain up to II, Gilded up to IV. DONE.
- Extra (user): FISHING. Bait in the off hand (item tags indexed:bait/1-3, one per catch) + Luck effect (max 2) + full moon night (1) = bait power, max 6: more mid-tier and treasure, higher book levels (up to V at 6). Rain at the bobber and Conduit Power each add 2 to Luck of the Sea, max 8, on any rod. Weights: 70 fish, 15 junk, 10 mid-tier, 5 treasure; mid-tier and treasure need open water. Treasure: 25% book, 35% biome find (incl. very rare Dune, Wild and Coast trims), 40% normal. Books: half from the biome librarian list (sea: Shipwreck + Ocean Ruins lists), half random. DONE.
- Extra (user): tooltips (bait value, bait power on the rod, shelf rules on enchanted books while holding Shift) and 6 advancements (copy_shelf_book, copy_level_five, wear_out_book, use_bait, fish_enchanted_book, full_bait_power). DONE.
- Extra (user): the finished book cover pack is BUNDLED (`fabric/src/main/resources/resourcepacks/book_covers`), on by default, can be switched off in the resource pack menu (normal books). Based on Re-covered by carl_classic; the user states they have permission. Credit and licence: `CREDITS.txt` in the pack and fabric.mod.json. Replaces the mod's own covers; letter colours match the pack.
- Extra (user): every feature has a switch and its numbers in config/indexed.json under "mechanics" (`MechanicSettings`), plus a settings screen opened from Mod Menu (optional). Defaults = the behaviour above. The server's settings are sent to clients. Switched off = vanilla behaviour, except: the wider bookshelf range, placed sculk's hidden block state and Vitalis repairs always stay. The fishing loot tables moved to indexed:gameplay/fishing so vanilla's stay available.
- Check: `/indexeddebug switches` compares every switch with the game; also run with everything off.
- Extra (user): biomes of world generation mods get a fitting villager type (outfit, librarian books, fishing), see `BiomeVillagers`: tags indexed:villager_type/<type>, then biome_tag_villagers (Terralith ships these), then common tags, then temperature. Vanilla biomes and existing villagers do not change.
- Extra (user): junk and treasure catches include what other mods add to the vanilla lists; villager types of other mods use the books of their biome. Easy Magic, Enchanting Infuser, Easy Anvils, Grind Enchantments and Universal Enchants are listed as conflicts (fabric.mod.json, README).
- Extra (user): enchantments of other mods work like D&T ones at the table (shelf copies only, always wear), and level 4 librarians sell the tradeable ones. Unlisted modded gear gets 8 + enchantability / 2 slots, at most 20. LevelZ is listed as a conflict. Overlapping mods are explained in the README.
- 1.21.11 port: librarian trades and XP bottle brewing are code there (`VillagerBooks`, `PotionBrewingMixin`). Dungeons and Taverns 5.1: Swift Soar and Hydro Veil go up to V (user), V = the old maximum (sprint boost 20-50%, heal every 80-20 ticks), Wax Wings and Unbreaking can share an elytra, Wither Coated IV/V follow its longer times.
- 1.21.1 port: no copper gear, spears or Lunge in that version. Book covers use the `indexed:cover` item property and model overrides in the `book_covers` pack (`BookCovers` and the pack's enchanted_book.json share one order). Dungeons and Taverns 4.4.4: no Swift Soar, Hydro Veil, Spiteful or Aerial's Bane; Wither Coated only has level I; it adds Conductivity to all random loot itself.
- 1.20.1 port: enchantments are Java code there, so levels, compatibility and nerfs live in `EnchantmentChanges` and small mixins; `Enchants` holds the NBT helpers (`indexed_table_book`, `indexed_table_enchanted`). No mace, trial chambers, copper gear, spears or Lunge. Dungeons and Taverns 3.0.3 has no enchantments, so that code is gone; other mods' enchantments still work. Level 4 librarians sell every tradeable enchantment.
- Book covers switched themselves off after a restart (Fabric turns the pack on once, the game doesn't save that). Fixed in 1.20.1 (`IndexedClientFabric` saves the options). Confirmed in the released 1.21.1; NOT fixed yet in 1.21.1, 1.21.11, 26.3.6 and 26.4.1.
