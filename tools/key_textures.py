"""Draws the Cabinet Key's two icons.

    python tools/key_textures.py [preview.png]

Writes textures/item/key.png (a blank: a smooth blade) and key_cut.png (the
same key with teeth). To change the look, change the grids or COLORS below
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


def write_png(path, pixels):
    raw = b''.join(b'\x00' + b''.join(bytes(px) for px in row) for row in pixels)

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)

    with open(path, 'wb') as out:
        out.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', len(pixels[0]), len(pixels), 8, 6, 0, 0, 0))
                  + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def pixels(grid):
    assert len(grid) == 16 and all(len(row) == 16 for row in grid), grid
    return [[COLORS[c] for c in row] for row in grid]


def main():
    blank, cut = pixels(BLANK), pixels(CUT)
    write_png(os.path.join(ITEM, 'key.png'), blank)
    write_png(os.path.join(ITEM, 'key_cut.png'), cut)
    if len(sys.argv) > 1:
        scale, back = 12, (0x8B, 0x8B, 0x8B, 255)
        rows = []
        for y in range(16):
            row = []
            for icon in (blank, cut):
                for px in icon[y]:
                    row += [px if px[3] else back] * scale
                row += [back] * scale
            rows += [row] * scale
        write_png(sys.argv[1], rows)
    print('wrote key.png and key_cut.png')


if __name__ == '__main__':
    main()
