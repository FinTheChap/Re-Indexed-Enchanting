"""Builds the datapacks in src/main/resources/datapack from the mod's data. Run: python tools/make_data.py <mod folder> <minecraft client jar>"""
import json, re, shutil, sys, zipfile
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
                   ('xp_bottles', "Bottles o' Enchanting from sculk"), ('netherite_scrap', 'Netherite ingots to scrap'), ('advancements', 'Advancements'),
                   ('forgery', 'Where Forgery is found'), ('balance', 'Balanced enchantments'), ('higher_levels', 'Stronger high levels'),
                   ('dungeons_and_taverns', 'Dungeons and Taverns')):
    write(pack, 'pack.mcmeta', {'pack': {'min_format': 121, 'max_format': version, 'description': f'Re-Indexed Enchanting: {text}'}})

# Lists, without enchantments the plugin doesn't have
for folder in ('structure_books', 'trades'):
    for file in (mod / 'tags/enchantment' / folder).glob('*.json'):
        values = [v for v in json.loads(file.read_text())['values'] if (v if isinstance(v, str) else v['id']).lstrip('#').startswith(('minecraft:', 'indexed:structure_books/'))]
        write('base', f'data/indexed/tags/enchantment/{folder}/{file.name}', {'values': values})
for file in (mod / 'tags/item/bait').glob('*.json'):
    write('base', f'data/indexed/tags/item/bait/{file.name}', json.loads(file.read_text()))

# Dungeons and Taverns: lists that skip its enchantments when it isn't installed, and the tiers of its chests
for file in (mod / 'tags/enchantment/structure_books/dnt').glob('*.json'):
    write('dungeons_and_taverns', f'data/indexed/tags/enchantment/structure_books/dnt/{file.name}', json.loads(file.read_text()))
write('base', 'data/indexed/tags/enchantment/chest_gear_with_dnt.json', json.loads((mod / 'tags/enchantment/chest_gear_with_dnt.json').read_text()))
write('dungeons_and_taverns', 'data/minecraft/tags/enchantment/curse.json', {'values': [{'id': 'nova_structures:wax_wings', 'required': False}]})
source = (Path(sys.argv[1]) / 'common/src/main/java/com/astrazoey/indexed/loot/ChestLootTiers.java').read_text(encoding='utf-8')
tiers = {}
for tier, prefix, names in re.findall(r'put\(map, (\d), "([^"]+)",([^;]*)\);', source[source.index('Dungeons and Taverns (minecraft namespace'):]):
    tiers.setdefault(tier, []).extend(prefix + name for name in re.findall(r'"([^"]+)"', names))
(root.parent / 'dungeons_and_taverns.yml').write_text(''.join(f"'{tier}':\n" + ''.join(f"- '{table}'\n" for table in tiers[tier]) for tier in sorted(tiers)), encoding='utf-8', newline='\n')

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
# The key trades of Dungeons and Taverns. Our lists replace Minecraft's, and would remove these too if that datapack is loaded first
DNT_TRADES = """
    desert_outreach donjon_soul_speed end_aerials_bane end_gravity end_wax_wings illager_illagers_bane jungle_photosynthesis keep_hydro_veil
    keep_swift_soar keep_wither_coated pale_spiteful port_swift_soar sealing_aerials_bane sealing_ghasted sealing_hydro_veil sealing_swift_soar
    sealing_wither_coated snowy_aerials_bane snowy_might snowy_wind_burst swamp_antidote swamp_blowthrough swamp_tri-shot traveler_traveler
    witch_conductivity_curse""".split()
ours = {2: ('novice', 5), 4: ('random', 15), 5: ('master', 30)}
for level in range(1, 6):
    values = [v for v in vanilla(f'tags/villager_trade/librarian/level_{level}.json')['values'] if not v.endswith('enchanted_book')]
    if level in ours:
        trade(f'librarian/{level}', *ours[level])
        values.append(f'indexed:librarian/{level}')
    if level == 1:
        values += [{'id': f'nova_structures:librarian/1/secret_{name}', 'required': False} for name in DNT_TRADES]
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

# Advancements. The plugin gives those that need the mod's own triggers
lang = json.loads((mod.parent.parent / 'assets/indexed/lang/en_us.json').read_text(encoding='utf-8'))
def is_ours(name):
    return {'items': 'minecraft:echo_shard', 'predicates': {'minecraft:custom_data': '{PublicBukkitValues:{"indexed:id":"%s"}}' % name}}
OUR_ITEMS = {'indexed:gold_bound_book': 'minecraft:book', 'indexed:vitalis': 'minecraft:echo_shard', 'indexed:crystal_globe': 'minecraft:echo_shard'}
for file in (mod / 'advancement/story').glob('*.json'):
    data = json.loads(file.read_text(encoding='utf-8'))
    display = data['display']
    for part in ('title', 'description'):
        display[part] = lang[display[part]['translate']]
    icon = display['icon']['id']
    if icon in OUR_ITEMS:
        display['icon'] = {'id': OUR_ITEMS[icon], 'components': {'minecraft:item_model': icon}}
    if file.stem == 'full_bait_power': # Luck doesn't count here
        display['description'] = 'Catch something at bait power 4: the best bait and a full moon.'
    for name, criterion in data['criteria'].items():
        if file.stem == 'get_crystal':
            criterion['conditions'] = {'items': [is_ours('crystal_globe')]}
        elif criterion['trigger'] != 'minecraft:inventory_changed':
            data['criteria'][name] = {'trigger': 'minecraft:impossible'}
    write('advancements', f'data/indexed/advancement/story/{file.name}', data)

# The colors of the letters, from the book covers
colors = (Path(sys.argv[1]) / 'fabric/src/client/java/com/astrazoey/indexed/fabric/client/EnchantmentColors.java').read_text(encoding='utf-8')
(root.parent / 'colors.yml').write_text(''.join(f"'{name}': 0x{color}\n" for name, color in re.findall(r'Map\.entry\("([^"]+)", 0x(\w+)\)', colors)), encoding='utf-8', newline='\n')

# Forgery itself is always there, so items keep it when it is switched off. The plugin's code does what it does
forgery = json.loads((mod / 'enchantment/forgery.json').read_text())
forgery['effects'] = {}
forgery['description']['fallback'] = 'Forgery'
write('base', 'data/indexed/enchantment/forgery.json', forgery)
for path in ('indexed/tags/enchantment/trades/random', 'minecraft/tags/enchantment/tradeable', 'minecraft/tags/enchantment/treasure'):
    write('forgery', f'data/{path}.json', {'values': ['indexed:forgery']})

# Enchantments: Minecraft's own, with these parts changed. The highest levels are set in Bootstrap
def levels(base, per_level):
    return {'type': 'minecraft:linear', 'base': base, 'per_level_above_first': per_level}
def change(pack, name, edit):
    data = vanilla(f'enchantment/{name}.json')
    edit(data, data['effects'])
    write(pack, f'data/minecraft/enchantment/{name}.json', data)
def value(component, base, per_level):
    def edit(data, effects):
        effects[f'minecraft:{component}'][0]['effect']['value'] = levels(base, per_level)
    return edit
def weight(number):
    return lambda data, effects: data.update(weight=number)

change('balance', 'sharpness', value('damage', 1.0, 0.4))
change('balance', 'protection', value('damage_protection', 0.5, 0.5))
change('balance', 'knockback', value('knockback', 0.7, 0.7))
change('balance', 'punch', value('knockback', 0.75, 0.75))
change('balance', 'flame', lambda data, effects: effects['minecraft:projectile_spawned'][0]['effect'].update(duration=levels(160.0, 40.0)))
change('balance', 'swift_sneak', lambda data, effects: effects['minecraft:attributes'][0].update(amount=levels(0.1, 0.1)))
change('balance', 'quick_charge', lambda data, effects: (data.update(weight=2), effects['minecraft:crossbow_charge_time'].update(value=levels(-0.2, -0.2))))
change('balance', 'blast_protection', lambda data, effects: effects.pop('minecraft:attributes'))
for name, number in (('impaling', 5), ('loyalty', 2), ('multishot', 1), ('piercing', 5), ('silk_touch', 2)):
    change('balance', name, weight(number))

change('higher_levels', 'mending', lambda data, effects: effects['minecraft:repair_with_xp'][0].update(effect={'type': 'minecraft:add', 'value': levels(2.0, 2.0)}))
change('higher_levels', 'infinity', lambda data, effects: effects['minecraft:ammo_use'][0].update(
    requirements={'type': 'minecraft:random_chance', 'chance': {'type': 'minecraft:enchantment_level', 'amount': levels(0.6, 0.1)}}))
def lunge(data, effects):
    parts = effects['minecraft:post_piercing_attack'][0]['effect']['effects']
    parts[:] = [p for p in parts if p['type'] != 'minecraft:apply_exhaustion']
change('higher_levels', 'lunge', lunge)

# Blocks with Fortune, and everything they drop
ores, others, items = set(), set(), set()
for path in client.namelist():
    block = re.fullmatch(r'data/minecraft/loot_table/blocks/(\w+)\.json', path)
    text = client.read(path).decode() if block else ''
    if 'minecraft:fortune' in text:
        (ores if 'minecraft:ore_drops' in text else others).add('minecraft:' + block[1])
        items.update(re.findall(r'"name": "(minecraft:\w+)"', text))
write('balance', 'data/indexed/tags/block/ore_drops.json', {'values': sorted(ores)})
write('balance', 'data/indexed/tags/block/fortune_drops.json', {'values': sorted(others)})
write('balance', 'data/indexed/tags/item/fortune_drops.json', {'values': sorted(items)})
