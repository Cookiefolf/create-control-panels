"""Makes the Actor Switch's texture from Create's arrows.

    python tools/actor_switch.py path/to/contraption_controls_indicator.png

The argument is the sheet of the arrows on Create's Contraption Controls
(assets/create/textures/block/contraption_controls_indicator.png in Create's
jar): eight frames of two red arrows on a dark plate. This writes
textures/block/actor_switch.png, 16 x 16, drawn on the console at one texel
to the pixel like every block texture:

- rows 0-7: the eight frames, four to a row, each 4 x 4: the left arrow's
  2 x 4 texels, then the right arrow's. They are Create's own texels, only
  the arrows: everything that is not red is left clear, so the console's
  plate shows around them, and the red is turned to white of the same
  strength, so the game can tint the arrows any colour.
- rows 8-15: the dark face of the button, a 2 x 2 tile repeated (the
  renderer shows one tile; the rest keeps the texture's smaller copies,
  which the game makes for distant blocks, the same colour).

Create is MIT licensed; the arrows' shape and animation are its artists' work.

To change what counts as arrow or how bright the dim frames are, change
MIN_RED or FULL and run it again. Needs Pillow.
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'create_controlling', 'textures', 'block',
                   'actor_switch.png')

# How much redder than grey a texel must be to belong to an arrow (the plate's greys are within 2)
MIN_RED = 30
# The red that comes out as full white: the brightest on Create's sheet
FULL = 0xD1
# On Create's sheet a frame is 16 x 8; the arrows' 2 x 4 texels start here in it
LEFT_ARROW, RIGHT_ARROW, ARROW_TOP = 2, 12, 2
# The button's face, lit from the top left like Create's: the greys of the button on Create's block
FACE = (((0x5A, 0x5D, 0x5A), (0x50, 0x53, 0x51)),
        ((0x50, 0x53, 0x51), (0x48, 0x4B, 0x49)))


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    source = Image.open(sys.argv[1]).convert('RGBA')
    sheet = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    arrows = 0
    for frame in range(8):
        # Create's frames run down two columns of four
        frame_x, frame_y = (0 if frame < 4 else 16), (frame % 4) * 8
        out_x, out_y = (frame % 4) * 4, (frame // 4) * 4
        for y in range(4):
            for x in range(4):
                source_x = (LEFT_ARROW if x < 2 else RIGHT_ARROW - 2) + x
                r, g, b, a = source.getpixel((frame_x + source_x, frame_y + ARROW_TOP + y))
                if a == 0 or r - max(g, b) < MIN_RED:
                    continue
                white = min(255, round(r * 255 / FULL))
                sheet.putpixel((out_x + x, out_y + y), (white, white, white, 255))
                arrows += 1
    for y in range(8, 16):
        for x in range(16):
            sheet.putpixel((x, y), FACE[y % 2][x % 2] + (255,))
    sheet.save(OUT)
    print('wrote %s: %d arrow texels' % (os.path.normpath(OUT), arrows))


if __name__ == '__main__':
    main()
