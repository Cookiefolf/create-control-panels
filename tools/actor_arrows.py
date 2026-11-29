"""Makes the Actor Switch's arrows from Create's.

    python tools/actor_arrows.py path/to/contraption_controls_indicator.png

The argument is the sheet of the arrows on Create's Contraption Controls
(assets/create/textures/block/contraption_controls_indicator.png in Create's
jar): eight frames of two red arrows on a dark plate. This writes
textures/block/actor_arrows.png with the same eight frames in the same places,
but only the arrows: everything that is not red is left clear, so the console's
own plate shows between them, and the red is turned to white of the same
strength, so the game can tint the arrows any colour. Create is MIT licensed;
the arrows' shape and animation are its artists' work.

To change what counts as arrow or how bright the dim frames are, change
MIN_RED or FULL and run it again. Needs Pillow.
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'create_controlling', 'textures', 'block',
                   'actor_arrows.png')

# How much redder than grey a texel must be to belong to an arrow (the plate's greys are within 2)
MIN_RED = 30
# The red that comes out as full white: the brightest on Create's sheet
FULL = 0xD1


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    source = Image.open(sys.argv[1]).convert('RGBA')
    sheet = Image.new('RGBA', source.size, (0, 0, 0, 0))
    arrows = 0
    for y in range(source.height):
        for x in range(source.width):
            r, g, b, a = source.getpixel((x, y))
            if a == 0 or r - max(g, b) < MIN_RED:
                continue
            white = min(255, round(r * 255 / FULL))
            sheet.putpixel((x, y), (white, white, white, 255))
            arrows += 1
    sheet.save(OUT)
    print('wrote %s: %d arrow texels of %d' % (os.path.normpath(OUT), arrows, source.width * source.height))


if __name__ == '__main__':
    main()
