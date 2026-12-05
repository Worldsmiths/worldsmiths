package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input.Buttons;
import org.junit.jupiter.api.Test;

/** Headless sink → Acc wiring (Buttons constants only; no live Gdx.input). */
class PointerEdgeSinkTest {

    @Test
    void scrolledSumsIntoAccumulatorAndReturnsFalse() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();
        PointerEdgeSink sink = new PointerEdgeSink(acc);

        assertFalse(sink.scrolled(0.1f, 0.2f));
        assertFalse(sink.scrolled(0.3f, -0.5f));

        assertEquals(0.4f, acc.consumeScrollX(), 1e-6f);
        assertEquals(-0.3f, acc.consumeScrollY(), 1e-6f);
    }

    @Test
    void touchUpLeftPointer0LatchesPrimaryUp() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();
        PointerEdgeSink sink = new PointerEdgeSink(acc);

        assertFalse(sink.touchUp(10, 20, 0, Buttons.LEFT));
        assertTrue(acc.consumePrimaryUp());
    }

    @Test
    void touchUpIgnoresNonPrimaryPointerOrButton() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();
        PointerEdgeSink sink = new PointerEdgeSink(acc);

        assertFalse(sink.touchUp(0, 0, 1, Buttons.LEFT));
        assertFalse(sink.touchUp(0, 0, 0, Buttons.RIGHT));
        assertFalse(acc.consumePrimaryUp());
    }
}
