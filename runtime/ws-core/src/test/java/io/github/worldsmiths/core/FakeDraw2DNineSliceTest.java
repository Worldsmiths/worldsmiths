package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakeDraw2DNineSliceTest {

    @Test
    void nineSliceRecordsAtMostNineTexturedRegionPatchesForCornersEdgesAndCenter() {
        FakeEngineServices services = new FakeEngineServices();
        services.textures().putTexture("ui/panel.png", 32, 32);
        FakeDraw2D draw2d = services.draw2d();

        draw2d.nineSlice("ui/panel.png", 10f, 20f, 100f, 60f, 8f, 8f, 8f, 8f);

        List<FakeDraw2D.Command> regions = new ArrayList<FakeDraw2D.Command>();
        for (FakeDraw2D.Command command : draw2d.commands()) {
            if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_REGION) {
                regions.add(command);
            }
        }
        assertTrue(regions.size() <= 9);
        assertEquals(9, regions.size());
        for (FakeDraw2D.Command region : regions) {
            assertEquals("ui/panel.png", region.path);
        }
        // Bottom-left corner: dest bottom-left, src bottom-left of texture (srcY from top).
        assertRegion(regions.get(0), 10f, 20f, 8f, 8f, 0f, 24f, 8f, 8f);
        // Bottom edge
        assertRegion(regions.get(1), 18f, 20f, 84f, 8f, 8f, 24f, 16f, 8f);
        // Bottom-right corner
        assertRegion(regions.get(2), 102f, 20f, 8f, 8f, 24f, 24f, 8f, 8f);
        // Middle-left
        assertRegion(regions.get(3), 10f, 28f, 8f, 44f, 0f, 8f, 8f, 16f);
        // Center
        assertRegion(regions.get(4), 18f, 28f, 84f, 44f, 8f, 8f, 16f, 16f);
        // Middle-right
        assertRegion(regions.get(5), 102f, 28f, 8f, 44f, 24f, 8f, 8f, 16f);
        // Top-left corner
        assertRegion(regions.get(6), 10f, 72f, 8f, 8f, 0f, 0f, 8f, 8f);
        // Top edge
        assertRegion(regions.get(7), 18f, 72f, 84f, 8f, 8f, 0f, 16f, 8f);
        // Top-right corner
        assertRegion(regions.get(8), 102f, 72f, 8f, 8f, 24f, 0f, 8f, 8f);
    }

    @Test
    void missingTexturePathThrowsAndDoesNotRecordRegionPatches() {
        FakeEngineServices services = new FakeEngineServices();
        FakeDraw2D draw2d = services.draw2d();

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> draw2d.nineSlice("ui/missing.png", 10f, 20f, 100f, 60f, 8f, 8f, 8f, 8f));

        assertTrue(thrown.getMessage().contains("ui/missing.png"));
        for (FakeDraw2D.Command command : draw2d.commands()) {
            assertTrue(command.kind != FakeDraw2D.Command.Kind.TEXTURED_REGION);
            assertTrue(command.kind != FakeDraw2D.Command.Kind.TEXTURED_RECT);
        }
    }

    @Test
    void invalidBordersThrowAndDoNotRecordRegionPatches() {
        FakeEngineServices services = new FakeEngineServices();
        services.textures().putTexture("ui/panel.png", 32, 32);
        FakeDraw2D draw2d = services.draw2d();

        assertThrows(
                EngineException.class,
                () -> draw2d.nineSlice("ui/panel.png", 10f, 20f, 100f, 60f, -1f, 8f, 8f, 8f));
        assertThrows(
                EngineException.class,
                () -> draw2d.nineSlice("ui/panel.png", 10f, 20f, 100f, 60f, 8f, 8f, Float.NaN, 8f));
        assertThrows(
                EngineException.class,
                () -> draw2d.nineSlice("ui/panel.png", 10f, 20f, 100f, 60f, 20f, 20f, 8f, 8f));

        for (FakeDraw2D.Command command : draw2d.commands()) {
            assertTrue(command.kind != FakeDraw2D.Command.Kind.TEXTURED_REGION);
        }
    }

    private static void assertRegion(
            FakeDraw2D.Command region,
            float x,
            float y,
            float width,
            float height,
            float srcX,
            float srcY,
            float srcWidth,
            float srcHeight) {
        assertEquals(x, region.x1, 0f);
        assertEquals(y, region.y1, 0f);
        assertEquals(width, region.x2, 0f);
        assertEquals(height, region.y2, 0f);
        assertEquals(srcX, region.srcX, 0f);
        assertEquals(srcY, region.srcY, 0f);
        assertEquals(srcWidth, region.srcWidth, 0f);
        assertEquals(srcHeight, region.srcHeight, 0f);
    }
}
