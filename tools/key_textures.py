"""Draws the Cabinet Key's icons and the Key Ring's.

    python tools/key_textures.py [preview.png]

Writes textures/item/key.png (a blank: a smooth blade), key_cut.png (the
same key with teeth) and key_bow.png (the ring at the top in grays, laid
over either and tinted when a key is dyed), key_ring.png, and
textures/slot/key_ring.png (the ring's shape in gray, for its empty Curios slot). To change the look, change the grids or COLORS below
and run it again. With a path it also writes both side by side, enlarged,
to look at. Needs only Python's standard library.
"""
import os
import struct
import sys
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ITEM = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'create_controlling', 'textures', 'item')

# brass, as Create's: outline, shade, body, light
COLORS = {
    '.': (0, 0, 0, 0),
    'o': (0x4A, 0x2F, 0x14, 255),
    's': (0xA8, 0x74, 0x2C, 255),
    'm': (0xDB, 0xA6, 0x45, 255),
    'l': (0xF7, 0xDC, 0x86, 255),
    # the ring itself is iron
    'O': (0x2E, 0x2E, 0x33, 255),
    'd': (0x6C, 0x70, 0x78, 255),
    'g': (0x9A, 0x9E, 0xA6, 255),
    'G': (0xD8, 0xDC, 0xE2, 255),
}

BLANK = [
    '................',
    '.........oooo...',
    '........ollmmo..',
    '.......olmoomso.',
    '.......omo..oso.',
    '.......omo..oso.',
    '.......omsoomso.',
    '......olmmssso..',
    '.....olmooooo...',
    '....olmo........',
    '...olmo.........',
    '..olmo..........',
    '.olmo...........',
    '.omo............',
    '..o.............',
    '................',
]

# the same key with two teeth cut into the blade's lower edge
CUT = BLANK[:9] + [
    '....olmo........',
    '...olmsoo.......',
    '..olmosmo.......',
    '.olmsoooo.......',
    '.omosmo.........',
    '..o.ooo.........',
    '................',
]


# after the author's sketch: an iron ring at the top right, two brass keys threaded on it
# by their bows and hanging down to the left
RING = [
    '........OOOOOO..',
    '.......OGGGGGGO.',
    '......OGgOOOOgdO',
    '......OGO....OdO',
    '...oooOGO....OdO',
    '..olmmogooo.OdO.',
    '..omosoolmmoddO.',
    '..omssoomosoOO..',
    '..olmooomsso....',
    '.olmo.olmoo.....',
    '.olmoolmo.......',
    'olmo.olmo.......',
    'omsmoolmo.......',
    '.oso.omsmo......',
    '..o..oooso......',
    '.......oo.......',
]


def write_png(path, pixels):
    raw = b''.join(b'\x00' + b''.join(bytes(px) for px in row) for row in pixels)

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)

    with open(path, 'wb') as out:
        out.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(pixels[0]), len(pixels), 8, 6, 0, 0, 0))
                  + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


# the bow's brass in grays, for a dye to tint
GRAYS = {'s': (0xB4, 0xB4, 0xB4, 255), 'm': (0xE2, 0xE2, 0xE2, 255), 'l': (0xFF, 0xFF, 0xFF, 255)}


def bow(grid):
    """The ring's metal (not its outline): rows 2 to 7, from column 8 on."""
    return [[GRAYS[c] if 2 <= y <= 7 and x >= 8 and c in GRAYS else COLORS['.'] for x, c in enumerate(row)]
            for y, row in enumerate(grid)]


def tinted(icon, overlay, rgb):
    return [[tuple(o[i] * rgb[i] // 255 for i in range(3)) + (255,) if o[3] else px for px, o in zip(row, orow)]
            for row, orow in zip(icon, overlay)]


def pixels(grid):
    assert len(grid) == 16 and all(len(row) == 16 for row in grid), grid
    return [[COLORS[c] for c in row] for row in grid]


def main():
    blank, cut = pixels(BLANK), pixels(CUT)
    write_png(os.path.join(ITEM, 'key.png'), blank)
    write_png(os.path.join(ITEM, 'key_cut.png'), cut)
    ring = bow(BLANK)
    write_png(os.path.join(ITEM, 'key_bow.png'), ring)
    key_ring = pixels(RING)
    write_png(os.path.join(ITEM, 'key_ring.png'), key_ring)
    slot = os.path.join(ITEM, '..', 'slot')
    os.makedirs(slot, exist_ok=True)
    write_png(os.path.join(slot, 'key_ring.png'), [[(0x5A, 0x5A, 0x5A, 255) if px[3] else px for px in row] for row in key_ring])
    if len(sys.argv) > 1:
        scale, back = 12, (0x8B, 0x8B, 0x8B, 255)
        rows = []
        for y in range(16):
            row = []
            for icon in (key_ring, blank, cut, tinted(cut, ring, (0xB0, 0x2E, 0x26)), tinted(cut, ring, (0x3C, 0x44, 0xAA)),
                         tinted(blank, ring, (0x80, 0xC7, 0x1F)), tinted(cut, ring, (0xF9, 0xFF, 0xFE)),
                         tinted(cut, ring, (0x1D, 0x1D, 0x21))):
                for px in icon[y]:
                    row += [px if px[3] else back] * scale
                row += [back] * scale
            rows += [row] * scale
        write_png(sys.argv[1], rows)
    print('wrote key.png, key_cut.png and key_bow.png')


if __name__ == '__main__':
    main()
