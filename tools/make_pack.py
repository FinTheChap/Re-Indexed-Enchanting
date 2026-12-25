"""Builds the resource pack in pack/ from the mod's textures. Run: python tools/make_pack.py <mod folder> <minecraft client jar>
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

write(pack / 'pack.mcmeta', {'pack': {'min_format': version, 'max_format': version, 'description': 'Re-Indexed Enchanting for Paper. Book covers based on Enchanted Books: Re-covered by carl_classic'}})
for stage in range(9):
    write(own / f'items/crystal_globe_{stage}.json', {'model': {'type': 'minecraft:model', 'model': f'indexed:block/crystal_globe_{stage}'}})
write(own / 'items/blank.json', {'model': {'type': 'minecraft:empty'}})

# The menu shows Minecraft's own enchanting table artwork, which the font takes from the player's game (or resource pack).
# Only what has to change for a chest menu is drawn here.
textures = own / 'textures/font'
textures.mkdir(parents=True)
sprites = 'textures/gui/sprites/container/enchanting_table'
for orb in ('small', 'small_disabled', 'large', 'large_disabled'):
    shutil.copy(source / sprites / f'{orb}.png', textures)
LIGHT, FACE, SHADE, DARK, BLACK = (255, 255, 255), (198, 198, 198), (85, 85, 85), (55, 55, 55), (0, 0, 0)

# A chest menu is 2 pixels taller than an enchanting table, so its top and bottom edges are redrawn
frame = Image.new('RGBA', (176, 168))
d = ImageDraw.Draw(frame)
d.rounded_rectangle((0, 0, 175, 167), 3, FACE, BLACK)
d.line((3, 1, 172, 1), LIGHT); d.line((3, 2, 171, 2), LIGHT); d.line((1, 3, 1, 164), LIGHT); d.line((2, 3, 2, 163), LIGHT)
d.line((3, 166, 172, 166), SHADE); d.line((4, 165, 172, 165), SHADE); d.line((174, 3, 174, 164), SHADE); d.line((173, 4, 173, 164), SHADE)
top = Image.new('RGBA', (176, 13))  # an image can't start higher above the baseline than its own height
top.paste(frame.crop((0, 0, 176, 6)))
top.save(textures / 'top.png')
frame.crop((0, 162, 176, 168)).save(textures / 'bottom.png')

# The item and lapis slots move to where a chest has slots, below an open book
slots = Image.new('RGBA', (52, 66), FACE + (255,))
d = ImageDraw.Draw(slots)
for x in (0, 18):
    y = 47
    d.rectangle((x, y, x + 17, y + 17), (139, 139, 139))
    d.line((x, y, x + 16, y), DARK); d.line((x, y, x, y + 16), DARK)
    d.line((x + 1, y + 17, x + 17, y + 17), LIGHT); d.line((x + 17, y + 1, x + 17, y + 17), LIGHT)
def curve(x):  # both pages bend down towards the middle
    t = abs(x - 17.5) / 17.5
    return round(4 * (1 - t) ** 2 + 2 * t ** 6)
for x in range(36):
    top, edge, middle = 11 + curve(x), x in (0, 35), x in (17, 18)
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
slots.save(textures / 'slots.png')

# The title's baseline is 13 pixels below the menu's top, so ascent = 13 - top
def image(file, char, height, top):
    return {'type': 'bitmap', 'file': file, 'height': height, 'ascent': 13 - top, 'chars': [char]}
providers = [{'type': 'space', 'advances': {chr(base + bit): sign * 2 ** bit for base, sign in ((0xE100, 1), (0xE110, -1)) for bit in range(9)}},
             image('minecraft:gui/container/enchanting_table.png', '\ue000', 256, 1), image('indexed:font/top.png', '\ue001', 13, 0),
             image('indexed:font/bottom.png', '\ue002', 6, 162), image('indexed:font/slots.png', '\ue003', 66, 6),
             image('minecraft:gui/sprites/container/slot/lapis_lazuli.png', '\ue004', 16, 54)]
for row in range(3):
    top = 15 + 19 * row
    for base, name in ((0xE010, 'enchantment_slot'), (0xE020, 'enchantment_slot_disabled')):
        providers.append(image(f'minecraft:gui/sprites/container/enchanting_table/{name}.png', chr(base + row), 19, top))
    for base, name in ((0xE030, 'small'), (0xE040, 'small_disabled'), (0xE050, 'large'), (0xE060, 'large_disabled')):
        providers.append(image(f'indexed:font/{name}.png', chr(base + row), 16, top + 1))
    letters = [''.join(chr(c) if chr(c).isascii() and chr(c).isalpha() else '\0' for c in range(line * 16, line * 16 + 16)) for line in range(16)]
    numbers = [''.join(chr(c) if 48 <= c < 58 else '\0' for c in range(line * 16, line * 16 + 16)) for line in range(16)]
    space = {'type': 'space', 'advances': {' ': 4}}
    for line in range(2):
        write(own / f'font/runes{row}_{line}.json', {'providers': [space, {'type': 'bitmap', 'file': 'minecraft:font/ascii_sga.png', 'height': 8, 'ascent': 13 - top - 2 - 9 * line, 'chars': letters}]})
    write(own / f'font/level{row}.json', {'providers': [{'type': 'bitmap', 'file': 'minecraft:font/ascii.png', 'height': 8, 'ascent': 13 - top - 9, 'chars': numbers}]})
write(own / 'font/menu.json', {'providers': providers})

runes = Image.open(io.BytesIO(client.read('assets/minecraft/textures/font/ascii_sga.png'))).convert('RGBA').getchannel('A')
print(''.join(str(runes.crop((c % 16 * 8, c // 16 * 8, c % 16 * 8 + 8, c // 16 * 8 + 8)).getbbox()[2] + 1) for c in range(97, 123)))
