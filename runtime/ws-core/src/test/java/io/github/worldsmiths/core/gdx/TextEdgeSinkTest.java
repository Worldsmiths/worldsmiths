package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** Headless sink → Acc wiring for keyTyped (no live Gdx.input). */
class TextEdgeSinkTest {

    @Test
    void keyTypedAppendsIntoAccumulatorAndReturnsFalse() {
        TextEdgeAccumulator acc = new TextEdgeAccumulator();
        TextEdgeSink sink = new TextEdgeSink(acc);

        assertFalse(sink.keyTyped('x'));
        assertFalse(sink.keyTyped('y'));

        assertEquals("xy", acc.consume().toString());
    }

    @Test
    void keyTypedFiltersControlCharEight() {
        TextEdgeAccumulator acc = new TextEdgeAccumulator();
        TextEdgeSink sink = new TextEdgeSink(acc);

        assertFalse(sink.keyTyped('a'));
        assertFalse(sink.keyTyped((char) 8));
        assertFalse(sink.keyTyped('b'));

        assertEquals("ab", acc.consume().toString());
    }
}
