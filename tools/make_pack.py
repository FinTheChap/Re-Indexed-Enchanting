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

# Menu artwork, in the colors of Minecraft's own menus
LIGHT, FACE, SHADE, DARK, BLACK = (255, 255, 255), (198, 198, 198), (85, 85, 85), (55, 55, 55), (0, 0, 0)
menu = Image.new('RGBA', (176, 168))
d = ImageDraw.Draw(menu)
d.rounded_rectangle((0, 0, 175, 167), 3, FACE, BLACK)
d.line((3, 1, 172, 1), LIGHT); d.line((3, 2, 171, 2), LIGHT); d.line((1, 3, 1, 164), LIGHT); d.line((2, 3, 2, 163), LIGHT)
d.line((3, 166, 172, 166), SHADE); d.line((4, 165, 172, 165), SHADE); d.line((174, 3, 174, 164), SHADE); d.line((173, 4, 173, 164), SHADE)
def slot(x, y):
    d.rectangle((x, y, x + 17, y + 17), (139, 139, 139))
    d.line((x, y, x + 16, y), DARK); d.line((x, y, x, y + 16), DARK)
    d.line((x + 1, y + 17, x + 17, y + 17), LIGHT); d.line((x + 17, y + 1, x + 17, y + 17), LIGHT)
for row in range(4):
    for column in range(9):
        slot(7 + column * 18, 142 if row == 3 else 84 + row * 18)
slot(7, 35); slot(25, 35)
lapis = Image.open(io.BytesIO(client.read('assets/minecraft/textures/item/lapis_lazuli.png'))).convert('RGBA')
ghost = Image.new('RGBA', (16, 16), (139, 139, 139, 255)); ghost.alpha_composite(lapis)
menu.paste(Image.blend(Image.new('RGBA', (16, 16), (139, 139, 139, 255)), ghost, 0.3), (26, 36))
book = Image.open(source / 'textures/item/gold_bound_book.png').convert('RGBA').crop((0, 0, 16, 16))
menu.alpha_composite(book, (17, 17))
textures = own / 'textures/font'
textures.mkdir(parents=True)
menu.save(textures / 'menu.png')
for name, fill, light, dark in (('bar_on', (222, 200, 160), (246, 230, 199), (150, 122, 80)), ('bar_off', (170, 160, 145), (188, 180, 167), (118, 108, 94))):
    bar = Image.new('RGBA', (108, 18), fill + (255,))
    b = ImageDraw.Draw(bar)
    b.rectangle((0, 0, 107, 17), outline=(70, 52, 32))
    b.line((1, 1, 105, 1), light); b.line((1, 1, 1, 15), light); b.line((2, 16, 106, 16), dark); b.line((106, 2, 106, 16), dark)
    b.line((18, 2, 18, 15), dark)
    bar.save(textures / f'{name}.png')

# The title's baseline is 13 pixels below the menu's top, so ascent = 13 - top
def image(name, char, height, top):
    return {'type': 'bitmap', 'file': f'indexed:font/{name}.png', 'height': height, 'ascent': 13 - top, 'chars': [char]}
providers = [{'type': 'space', 'advances': {chr(base + bit): sign * 2 ** bit for base, sign in ((0xE100, 1), (0xE110, -1)) for bit in range(9)}}, image('menu', '\ue000', 168, 0)]
for row in range(3):
    providers += [image('bar_on', chr(0xE010 + row), 18, 17 + 18 * row), image('bar_off', chr(0xE020 + row), 18, 17 + 18 * row)]
write(own / 'font/menu.json', {'providers': providers})
letters = [''.join(chr(c) if 32 < c < 127 else '\0' for c in range(row * 16, row * 16 + 16)) for row in range(16)]
for line in range(6):
    top = 18 + 18 * (line // 2) + (0 if line % 2 == 0 else 8)
    write(own / f'font/line{line}.json', {'providers': [{'type': 'space', 'advances': {' ': 4}}, {'type': 'bitmap', 'file': 'minecraft:font/ascii.png', 'height': 8, 'ascent': 13 - top, 'chars': letters}]})
ascii_font = Image.open(io.BytesIO(client.read('assets/minecraft/textures/font/ascii.png'))).convert('RGBA').getchannel('A')
def width(c):
    box = ascii_font.crop((c % 16 * 8, c // 16 * 8, c % 16 * 8 + 8, c // 16 * 8 + 8)).getbbox()
    return 4 if c == 32 else (box[2] if box else 0) + 1
print(''.join(str(width(c)) for c in range(32, 127)))
