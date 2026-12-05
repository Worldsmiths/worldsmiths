package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FakeDraw2DScissorTest {

    @Test
    void recordsScissorRectOnPush() {
        FakeDraw2D draw2d = new FakeDraw2D();

        draw2d.pushScissor(10f, 20f, 100f, 50f);

        List<FakeDraw2D.Command> commands = draw2d.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeDraw2D.Command.Kind.PUSH_SCISSOR, commands.get(0).kind);
        assertEquals(10f, commands.get(0).x1, 1e-5f);
        assertEquals(20f, commands.get(0).y1, 1e-5f);
        assertEquals(100f, commands.get(0).x2, 1e-5f);
        assertEquals(50f, commands.get(0).y2, 1e-5f);
        assertEquals(10f, draw2d.currentScissorX(), 1e-5f);
        assertEquals(20f, draw2d.currentScissorY(), 1e-5f);
        assertEquals(100f, draw2d.currentScissorWidth(), 1e-5f);
        assertEquals(50f, draw2d.currentScissorHeight(), 1e-5f);
    }

    @Test
    void nestedPushPopOrderAndClearRestores() {
        FakeDraw2D draw2d = new FakeDraw2D();

        draw2d.pushScissor(0f, 0f, 200f, 200f);
        draw2d.pushScissor(50f, 50f, 100f, 80f);

        List<FakeDraw2D.Command> afterNested = draw2d.commands();
        assertEquals(FakeDraw2D.Command.Kind.PUSH_SCISSOR, afterNested.get(0).kind);
        assertEquals(0f, afterNested.get(0).x1, 1e-5f);
        assertEquals(FakeDraw2D.Command.Kind.PUSH_SCISSOR, afterNested.get(1).kind);
        assertEquals(50f, afterNested.get(1).x1, 1e-5f);
        assertEquals(50f, afterNested.get(1).y1, 1e-5f);
        assertEquals(100f, afterNested.get(1).x2, 1e-5f);
        assertEquals(80f, afterNested.get(1).y2, 1e-5f);
        // Effective current is intersection of outer and inner.
        assertEquals(50f, draw2d.currentScissorX(), 1e-5f);
        assertEquals(50f, draw2d.currentScissorY(), 1e-5f);
        assertEquals(100f, draw2d.currentScissorWidth(), 1e-5f);
        assertEquals(80f, draw2d.currentScissorHeight(), 1e-5f);

        draw2d.popScissor();
        assertEquals(FakeDraw2D.Command.Kind.POP_SCISSOR, draw2d.commands().get(2).kind);
        assertEquals(0f, draw2d.currentScissorX(), 1e-5f);
        assertEquals(0f, draw2d.currentScissorY(), 1e-5f);
        assertEquals(200f, draw2d.currentScissorWidth(), 1e-5f);
        assertEquals(200f, draw2d.currentScissorHeight(), 1e-5f);

        draw2d.popScissor();
        assertEquals(FakeDraw2D.Command.Kind.POP_SCISSOR, draw2d.commands().get(3).kind);
        assertTrue(Float.isNaN(draw2d.currentScissorX()));
        assertTrue(Float.isNaN(draw2d.currentScissorY()));
        assertTrue(Float.isNaN(draw2d.currentScissorWidth()));
        assertTrue(Float.isNaN(draw2d.currentScissorHeight()));
    }
}
