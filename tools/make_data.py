"""Builds the datapacks in src/main/resources/datapack from the mod's data. Run: python tools/make_data.py <mod folder> <minecraft client jar>"""
import json, shutil, sys, zipfile
from pathlib import Path

mod, client = Path(sys.argv[1]) / 'common/src/main/resources/data/indexed', zipfile.ZipFile(sys.argv[2])
root = Path(__file__).parent.parent / 'src/main/resources/datapack'
if root.exists():
    shutil.rmtree(root)

def write(pack, path, data):
    file = root / pack / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8', newline='\n')

def vanilla(path):
    return json.loads(client.read('data/minecraft/' + path))

# 121 is Minecraft 26.3, the oldest version the plugin supports
version = json.loads(client.read('version.json'))['pack_version']['data_major']
for pack, text in (('base', 'Loot tables and lists'), ('villagers', 'Books from librarians and fishermen'), ('trail_ruins', 'Books in Trail Ruins'),
                   ('xp_bottles', "Bottles o' Enchanting from sculk"), ('netherite_scrap', 'Netherite ingots to scrap')):
    write(pack, 'pack.mcmeta', {'pack': {'min_format': 121, 'max_format': version, 'description': f'Re-Indexed Enchanting: {text}'}})

# Lists, without enchantments the plugin doesn't have
for folder in ('structure_books', 'trades'):
    for file in (mod / 'tags/enchantment' / folder).glob('*.json'):
        values = [v for v in json.loads(file.read_text())['values'] if (v if isinstance(v, str) else v['id']).lstrip('#').startswith(('minecraft:', 'indexed:structure_books/'))]
        write('base', f'data/indexed/tags/enchantment/{folder}/{file.name}', {'values': values})
for file in (mod / 'tags/item/bait').glob('*.json'):
    write('base', f'data/indexed/tags/item/bait/{file.name}', json.loads(file.read_text()))

# Loot tables. The plugin's code replaces the parts that need the mod: the biome check and the levels of fished books
tables = mod / 'loot_table'
for file in [*tables.glob('gear/*.json'), *tables.glob('gameplay/fishing/biome/*.json'), tables / 'gameplay/fishing/mid_tier.json', tables / 'chests/swamp_hut.json', *tables.glob('indexed_*.json')]:
    if file.name == 'indexed_items.json':
        continue
    data = json.loads(file.read_text())
    for pool in data['pools']:
        for entry in pool['entries']:
            if 'indexed:' in json.dumps(entry.get('modifier', '')):
                del entry['modifier']
    assert '"type": "indexed:' not in json.dumps(data), file
    data['type'] = 'minecraft:chest'  # Paper can only roll tables that need nothing more than a place
    write('base', f'data/indexed/loot_table/{file.relative_to(tables).as_posix()}', data)

for name in ('fish', 'junk', 'treasure'):
    write('base', f'data/indexed/loot_table/gameplay/fishing/vanilla_{name}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': [
          {'type': 'minecraft:loot_table', 'value': f'minecraft:gameplay/fishing/{name}'}]}]})

# Minecraft's own list of villager types, and the lists of biome datapacks such as Terralith
VILLAGERS = {
    'desert': 'badlands desert eroded_badlands wooded_badlands', 'jungle': 'bamboo_jungle jungle sparse_jungle',
    'savanna': 'savanna_plateau savanna windswept_savanna', 'swamp': 'swamp mangrove_swamp', 'plains': '',
    'snow': 'deep_frozen_ocean frozen_ocean frozen_river ice_spikes snowy_beach snowy_taiga snowy_plains grove snowy_slopes frozen_peaks jagged_peaks',
    'taiga': 'old_growth_spruce_taiga old_growth_pine_taiga windswept_gravelly_hills windswept_hills taiga windswept_forest'}
for kind, biomes in VILLAGERS.items():
    write('base', f'data/indexed/tags/worldgen/biome/villager_type/{kind}.json', {'values': [f'minecraft:{b}' for b in biomes.split()]
          + [{'id': '#biome_tag_villagers:villager_' + ('snowy' if kind == 'snow' else kind), 'required': False}]})

# Trades: the plugin fills in the book and the price
def trade(path, kind, xp):
    write('villagers', f'data/indexed/villager_trade/{path}.json', {'wants': {'id': 'minecraft:emerald'}, 'additional_wants': {'id': 'minecraft:book'},
          'gives': {'id': 'minecraft:enchanted_book', 'components': {'minecraft:custom_data': {'PublicBukkitValues': {'indexed:trade': kind}}}},
          'max_uses': 3, 'reputation_discount': 0.2, 'xp': xp})
ours = {2: ('novice', 5), 4: ('random', 15), 5: ('master', 30)}
for level in range(1, 6):
    values = [v for v in vanilla(f'tags/villager_trade/librarian/level_{level}.json')['values'] if not v.endswith('enchanted_book')]
    if level in ours:
        trade(f'librarian/{level}', *ours[level])
        values.append(f'indexed:librarian/{level}')
    write('villagers', f'data/minecraft/tags/villager_trade/librarian/level_{level}.json', {'replace': True, 'values': values})
trade('fisherman/5', 'fisherman', 30)
write('villagers', 'data/minecraft/tags/villager_trade/fisherman/level_5.json', {'values': ['indexed:fisherman/5']})

# Trail Ruins have no chests: a book is as likely as each other rare find, 65% from the list and 35% random
rare = vanilla('loot_table/archaeology/trail_ruins_rare.json')
for entry in rare['pools'][0]['entries']:
    entry['weight'] = 100 * entry.get('weight', 1)
for options, weight in (('#indexed:structure_books/trail_ruins', 65), ('#minecraft:on_random_loot', 35)):
    rare['pools'][0]['entries'].append({'type': 'minecraft:item', 'name': 'minecraft:book', 'weight': weight, 'modifier': {'type': 'minecraft:enchant_randomly', 'options': options}})
write('trail_ruins', 'data/minecraft/loot_table/archaeology/trail_ruins_rare.json', rare)

# Recipes, and the advancements that unlock them. The plugin leaves out a whole datapack instead of using the mod's conditions
for pack, name in (('xp_bottles', 'experience_bottle'), ('xp_bottles', 'experience_bottle_brewing'), ('netherite_scrap', 'netherite_scrap')):
    for path in (f'recipe/{name}.json', f'advancement/recipes/misc/{name}.json'):
        if (mod / path).exists():
            data = json.loads((mod / path).read_text())
            data.pop('fabric:load_conditions', None)
            write(pack, f'data/indexed/{path}', data)
