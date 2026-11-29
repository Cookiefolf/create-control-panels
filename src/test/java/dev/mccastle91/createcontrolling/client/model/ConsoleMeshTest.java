package dev.mccastle91.createcontrolling.client.model;

import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Quad corners must run in vanilla's order, or smooth lighting shades each as
 * its neighbour; and the face's textures lie at one texel to the px on any slope.
 */
class ConsoleMeshTest {

    /** A quad's corners counter-clockwise from outside, starting anywhere: the start found is always vanilla's. */
    private static void assertFindsVanillaCorner(Direction side, Vec3... counterClockwise) {
        FaceInfo face = FaceInfo.fromFacing(side);
        for (int offset = 0; offset < 4; offset++) {
            Vec3[] pos = new Vec3[4];
            for (int i = 0; i < 4; i++)
                pos[i] = counterClockwise[(i + offset) % 4];
            int start = ConsoleMesh.vanillaStart(pos, side);
            double minX = 1, maxX = 0, minY = 1, maxY = 0, minZ = 1, maxZ = 0;
            for (Vec3 p : pos) {
                minX = Math.min(minX, p.x); maxX = Math.max(maxX, p.x);
                minY = Math.min(minY, p.y); maxY = Math.max(maxY, p.y);
                minZ = Math.min(minZ, p.z); maxZ = Math.max(maxZ, p.z);
            }
            double[] bounds = { minY, maxY, minZ, maxZ, minX, maxX };
            for (int i = 0; i < 4; i++) {
                FaceInfo.VertexInfo corner = face.getVertexInfo(i);
                Vec3 p = pos[(i + start) % 4];
                String where = side + " corner " + i + " from offset " + offset;
                // the two axes across the face must match exactly; the third only tilts with a slope
                if (side.getAxis() != Direction.Axis.X)
                    assertEquals(bounds[corner.xFace], p.x, 1e-9, where);
                if (side.getAxis() != Direction.Axis.Y)
                    assertEquals(bounds[corner.yFace], p.y, 1e-9, where);
                if (side.getAxis() != Direction.Axis.Z)
                    assertEquals(bounds[corner.zFace], p.z, 1e-9, where);
            }
        }
    }

    @Test
    void cornersStartWhereVanillaStartsThem() {
        // the 1 px strip between two joined floor consoles, sloping up to the north
        assertFindsVanillaCorner(Direction.UP,
                new Vec3(0, 0.5, 0), new Vec3(0, 0.2, 1), new Vec3(0.0625, 0.2, 1), new Vec3(0.0625, 0.5, 0));
        // a whole sloped plate
        assertFindsVanillaCorner(Direction.UP,
                new Vec3(0.0625, 0.5, 0), new Vec3(0.0625, 0.2, 1), new Vec3(0.9375, 0.2, 1), new Vec3(0.9375, 0.5, 0));
        // a ceiling console's face, looking down
        assertFindsVanillaCorner(Direction.DOWN,
                new Vec3(0, 0.8, 1), new Vec3(0, 0.8, 0), new Vec3(1, 0.8, 0), new Vec3(1, 0.8, 1));
        // wall consoles' faces
        assertFindsVanillaCorner(Direction.NORTH,
                new Vec3(1, 1, 0.7), new Vec3(1, 0, 0.7), new Vec3(0, 0, 0.7), new Vec3(0, 1, 0.7));
        assertFindsVanillaCorner(Direction.SOUTH,
                new Vec3(0, 1, 0.3), new Vec3(0, 0, 0.3), new Vec3(1, 0, 0.3), new Vec3(1, 1, 0.3));
        assertFindsVanillaCorner(Direction.WEST,
                new Vec3(0.7, 1, 0), new Vec3(0.7, 0, 0), new Vec3(0.7, 0, 1), new Vec3(0.7, 1, 1));
        assertFindsVanillaCorner(Direction.EAST,
                new Vec3(0.3, 1, 1), new Vec3(0.3, 0, 1), new Vec3(0.3, 0, 0), new Vec3(0.3, 1, 0));
    }

    @Test
    void aFlatFaceShowsItsTexturesAsTheyAre() {
        List<float[]> plate = ConsoleMesh.plateTiles(0, 16);
        assertEquals(1, plate.size());
        assertArrayEquals(new float[] { 0, 16, 0 }, plate.get(0), 1e-4f);
        // a side frame strip running the whole face (joined at both ends): texture row = px down the face
        List<float[]> frame = ConsoleMesh.frameTiles(0, 16, 16);
        for (float[] tile : frame)
            assertEquals(tile[0], tile[2], 1e-4f);
        assertEquals(0, frame.get(0)[0], 1e-4f);
        assertEquals(16, frame.get(frame.size() - 1)[1], 1e-4f);
    }

    @Test
    void aSlopedFaceRepeatsItsTexturesInsteadOfStretchingThem() {
        float length = (float) (16 / Math.cos(Math.toRadians(45))), margin = (length - 16) / 2;
        // every piece shows as many texture rows as it is px long, so one texel is one px
        List<float[]> plate = ConsoleMesh.plateTiles(-margin, 16 + margin);
        assertEquals(3, plate.size(), "margin, design area, margin");
        float at = -margin;
        for (float[] tile : plate) {
            assertEquals(at, tile[0], 1e-4f, "no gap");
            assertTrue(tile[2] >= 0 && tile[2] + tile[1] - tile[0] <= 16 + 1e-3f, "inside the texture");
            at = tile[1];
        }
        assertEquals(16 + margin, at, 1e-4f);
        assertArrayEquals(new float[] { 0, 16, 0 }, plate.get(1), 1e-4f, "the design area takes the texture as it is");
        assertEquals(16 - margin, plate.get(0)[2], 1e-3f, "the upper margin ends on the texture's last row");

        // a side frame strip between the two end strips never shows the casing's own border rows
        List<float[]> frame = ConsoleMesh.frameTiles(1, length - 1, length);
        at = 1;
        for (float[] tile : frame) {
            assertEquals(at, tile[0], 1e-4f, "no gap");
            assertTrue(tile[2] >= 1 - 1e-3f && tile[2] + tile[1] - tile[0] <= 15 + 1e-3f, "rows 1-14 only");
            at = tile[1];
        }
        assertEquals(length - 1, at, 1e-4f);
        // run to the face's ends (joined consoles), it starts on the first row and ends on the last
        frame = ConsoleMesh.frameTiles(0, length, length);
        assertEquals(0, frame.get(0)[2], 1e-4f);
        float[] end = frame.get(frame.size() - 1);
        assertEquals(16, end[2] + end[1] - end[0], 1e-3f);
    }
}
