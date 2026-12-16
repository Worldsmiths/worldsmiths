package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FakeDraw2DTexturedRectTest {

    @Test
    void texturedRectRecordsPathSizeAndCurrentColor() {
        FakeEngineServices services = new FakeEngineServices();
        services.textures().putTexture("ui/heart.png");
        FakeDraw2D draw2d = services.draw2d();

        draw2d.setColor(0.2f, 0.4f, 0.6f, 0.8f);
        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 48f);

        FakeDraw2D.Command blit = null;
        for (FakeDraw2D.Command command : draw2d.commands()) {
            if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_RECT) {
                blit = command;
            }
        }
        assertNotNull(blit);
        assertEquals("ui/heart.png", blit.path);
        assertEquals(10f, blit.x1, 0f);
        assertEquals(20f, blit.y1, 0f);
        assertEquals(32f, blit.x2, 0f);
        assertEquals(48f, blit.y2, 0f);
        assertEquals(0.2f, blit.r, 0f);
        assertEquals(0.4f, blit.g, 0f);
        assertEquals(0.6f, blit.b, 0f);
        assertEquals(0.8f, blit.alpha, 0f);

        boolean resolved = false;
        for (FakeTextures.Command command : services.textures().commands()) {
            if (command.kind == FakeTextures.Command.Kind.RESOLVE
                    && "ui/heart.png".equals(command.path)) {
                resolved = true;
            }
        }
        assertTrue(resolved);
    }

    @Test
    void missingTexturePathThrowsAndDoesNotRecordABlit() {
        FakeEngineServices services = new FakeEngineServices();
        FakeDraw2D draw2d = services.draw2d();

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> draw2d.texturedRect("ui/missing.png", 1f, 2f, 3f, 4f));

        assertTrue(thrown.getMessage().contains("ui/missing.png"));
        for (FakeDraw2D.Command command : draw2d.commands()) {
            assertTrue(command.kind != FakeDraw2D.Command.Kind.TEXTURED_RECT);
        }
    }

    @Test
    void regionTexturedRectRecordsPathDestAndSourceAsTexturedRegion() {
        FakeEngineServices services = new FakeEngineServices();
        services.textures().putTexture("ui/panel.png");
        FakeDraw2D draw2d = services.draw2d();

        draw2d.texturedRect("ui/panel.png", 10f, 20f, 100f, 40f, 2f, 4f, 16f, 8f);

        FakeDraw2D.Command blit = null;
        for (FakeDraw2D.Command command : draw2d.commands()) {
            if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_REGION) {
                blit = command;
            }
        }
        assertNotNull(blit);
        assertEquals("ui/panel.png", blit.path);
        assertEquals(10f, blit.x1, 0f);
        assertEquals(20f, blit.y1, 0f);
        assertEquals(100f, blit.x2, 0f);
        assertEquals(40f, blit.y2, 0f);
        assertEquals(2f, blit.srcX, 0f);
        assertEquals(4f, blit.srcY, 0f);
        assertEquals(16f, blit.srcWidth, 0f);
        assertEquals(8f, blit.srcHeight, 0f);
    }
}
