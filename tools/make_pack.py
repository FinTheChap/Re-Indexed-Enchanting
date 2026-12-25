"""Builds the resource pack in pack/ from the mod's textures. Run: python tools/make_pack.py <mod folder> <minecraft client jar> <minecraft assets index json>
Prints the letter widths MenuText needs."""
import io, json, shutil, sys, zipfile
from pathlib import Path
from PIL import Image, ImageDraw

mod, client = Path(sys.argv[1]), zipfile.ZipFile(sys.argv[2])
pack = Path(__file__).parent.parent / 'pack'
own = pack / 'assets/indexed'
if pack.exists():
    shutil.rmtree(pack)
shutil.copytree(mod / 'fabric/src/main/resources/resourcepacks/book_covers', pack)
source = mod / 'common/src/main/resources/assets/indexed'
for folder in ('items', 'models', 'sounds', 'textures/block', 'textures/item'):
    shutil.copytree(source / folder, own / folder, dirs_exist_ok=True)
shutil.copy(source / 'sounds.json', own)
version = json.loads(client.read('version.json'))['pack_version']['resource_major']

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2), encoding='utf-8')

# 97 is Minecraft 26.3, the oldest version the plugin supports
write(pack / 'pack.mcmeta', {'pack': {'min_format': 97, 'max_format': version, 'description': 'Re-Indexed Enchanting for Paper. Book covers based on Enchanted Books: Re-covered by carl_classic'}})
for stage in range(9):
    write(own / f'items/crystal_globe_{stage}.json', {'model': {'type': 'minecraft:model', 'model': f'indexed:block/crystal_globe_{stage}'}})
# The plugin uses the Luck effect as Enchanted. Every language has its own word for Luck, so each needs the new name
effects = pack / 'assets/minecraft/textures/mob_effect'
effects.mkdir(parents=True)
for end in ('png', 'png.mcmeta'):
    shutil.copy(source / f'textures/mob_effect/enchanted.{end}', effects / f'luck.{end}')
languages = [Path(n).stem for n in json.loads(Path(sys.argv[3]).read_text())['objects'] if n.startswith('minecraft/lang/')]
for language in {'en_us', *languages}:
    path = pack / f'assets/minecraft/lang/{language}.json'
    write(path, (json.loads(path.read_text(encoding='utf-8')) if path.exists() else {}) | {'effect.minecraft.luck': 'Enchanted'})
write(own / 'items/blank.json', {'model': {'type': 'minecraft:empty'}})

# The menu shows Minecraft's own enchanting table artwork, which the font takes from the player's game (or resource pack).
# Only what has to change for a chest menu is drawn here.
textures = own / 'textures/font'
textures.mkdir(parents=True)
sprites = 'textures/gui/sprites/container/enchanting_table'
for orb in ('small', 'small_disabled', 'large', 'large_disabled', 'overcharged', 'overcharged_disabled'):
    shutil.copy(source / sprites / f'{orb}.png', textures)
# An open book, above the item and lapis slots
book = Image.new('RGBA', (36, 32))
d = ImageDraw.Draw(book)
def curve(x):  # both pages bend down towards the middle
    t = abs(x - 17.5) / 17.5
    return round(4 * (1 - t) ** 2 + 2 * t ** 6)
for x in range(36):
    top, edge, middle = curve(x), x in (0, 35), x in (17, 18)
    d.line((x, top + 1, x, top + 26), (112, 70, 28))
    d.line((x, top + 2, x, top + 25), (196, 126, 50) if not edge else (150, 94, 38))
    if x < 4 or x > 31 or 15 <= x <= 20:
        d.line((x, top + 22, x, top + 25), (244, 184, 40))
        d.line((x, top + 2, x, top + 4), (244, 184, 40))
    if 2 <= x <= 33:
        d.line((x, top, x, top + 21), (150, 136, 100) if middle else (240, 230, 190))
        d.point((x, top + 21), (190, 176, 134)); d.point((x, top + 22), (214, 202, 160))
        if not middle:
            d.point((x, top), (252, 246, 220))
        if 4 <= x <= 14 or 21 <= x <= 31:
            for line in range(4, 19, 3):
                if (x * 7 + line * 5) % 11 > 1:
                    d.point((x, top + line), (204, 190, 146))
book.save(textures / 'book.png')

# The title's baseline is 13 pixels below the menu's top, so ascent = 13 - top
def image(file, char, height, top):
    return {'type': 'bitmap', 'file': file, 'height': height, 'ascent': 13 - top, 'chars': [char]}
def piece(char, width, height, column, row, top):
    """One cell of the player's own enchanting table picture, so the menu follows their resource pack."""
    rows, columns = 256 // height, 256 // width
    assert (256 // rows, 256 // columns) == (height, width), (width, height)  # the game rounds down too
    cells = [''.join(char if (c, r) == (column, row) else '\0' for c in range(columns)) for r in range(rows)]
    return {'type': 'bitmap', 'file': 'minecraft:gui/container/enchanting_table.png', 'height': height, 'ascent': 13 - top, 'chars': cells}
providers = [{'type': 'space', 'advances': {chr(base + bit): sign * 2 ** bit for base, sign in ((0xE100, 1), (0xE110, -1)) for bit in range(9)}},
             image('indexed:font/book.png', '\ue003', 32, 17), 
             # In strips without the left and right edge: Recolourful Containers hides marker pixels in the corners
             {'type': 'bitmap', 'file': 'minecraft:gui/sprites/container/slot/lapis_lazuli.png', 'height': 16, 'ascent': 13 - 54, 'chars': ['\0\ue300\ue301\ue302\ue303\ue304\ue305\0']},
             # The menu is 1 pixel taller than an enchanting table: everything moves down 1, except the top edge
             piece('\ue200', 256, 128, 0, 0, 1), piece('\ue201', 256, 32, 0, 4, 129), *(piece(chr(0xE202 + i), 256, 2, 0, 80 + i, 161 + 2 * i) for i in range(3)),
             piece('\ue205', 256, 13, 0, 0, 0)]
# The slots sit further left and lower in a chest: cover the old ones with the empty background above them, then draw them again
for i in range(2):
    providers += [piece(chr(0xE210 + i), 51, 16, 0, 1, 33 + 16 * i), piece(chr(0xE212 + i), 4, 16, 12, 1, 33 + 16 * i)]
for i in range(4):
    providers += [piece(chr(0xE220 + i), 13, 5, 1, 9 + i, 52 + 5 * i), piece(chr(0xE224 + i), 13, 5, 2, 9 + i, 52 + 5 * i),
                  piece(chr(0xE228 + i), 17, 5, 2, 9 + i, 52 + 5 * i), piece(chr(0xE22C + i), 3, 5, 17, 9 + i, 52 + 5 * i)]
for row in range(3):
    top = 15 + 19 * row
    for base, name in ((0xE010, 'enchantment_slot'), (0xE020, 'enchantment_slot_disabled')):
        providers.append(image(f'minecraft:gui/sprites/container/enchanting_table/{name}.png', chr(base + row), 19, top))
    for base, name in ((0xE030, 'small'), (0xE040, 'small_disabled'), (0xE050, 'large'), (0xE060, 'large_disabled'),
                       (0xE070, 'overcharged'), (0xE080, 'overcharged_disabled')):
        providers.append(image(f'indexed:font/{name}.png', chr(base + row), 16, top + 1))
    letters = [''.join(chr(c) if chr(c).isascii() and chr(c).isalpha() else '\0' for c in range(line * 16, line * 16 + 16)) for line in range(16)]
    numbers = [''.join(chr(c) if 48 <= c < 58 else '\0' for c in range(line * 16, line * 16 + 16)) for line in range(16)]
    space = {'type': 'space', 'advances': {' ': 4}}
    for line in range(2):
        write(own / f'font/runes{row}_{line}.json', {'providers': [space, {'type': 'bitmap', 'file': 'minecraft:font/ascii_sga.png', 'height': 8, 'ascent': 13 - top - 2 - 9 * line, 'chars': letters}]})
    write(own / f'font/level{row}.json', {'providers': [{'type': 'bitmap', 'file': 'minecraft:font/ascii.png', 'height': 8, 'ascent': 13 - top - 9, 'chars': numbers}]})
write(own / 'font/menu.json', {'providers': providers})
# Recolourful Containers turns the word "Enchant" into an animation for the normal table's slot position: leave that out
write(own / 'font/title.json', {'providers': [{'type': 'space', 'advances': {'\uec01': 0}}, {'type': 'reference', 'id': 'minecraft:default'}]})

runes = Image.open(io.BytesIO(client.read('assets/minecraft/textures/font/ascii_sga.png'))).convert('RGBA').getchannel('A')
print(''.join(str(runes.crop((c % 16 * 8, c // 16 * 8, c % 16 * 8 + 8, c // 16 * 8 + 8)).getbbox()[2] + 1) for c in range(97, 123)))
