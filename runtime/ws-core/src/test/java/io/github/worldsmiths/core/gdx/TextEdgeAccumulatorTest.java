package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Headless accumulator: typed char sum/clear and control-char filter (no GDX types). */
class TextEdgeAccumulatorTest {

    @Test
    void appendTypedSumsOnceThenSecondConsumeIsEmpty() {
        TextEdgeAccumulator acc = new TextEdgeAccumulator();

        acc.appendTyped('c');
        acc.appendTyped('a');
        acc.appendTyped('f');
        acc.appendTyped('é');

        assertEquals("café", acc.consume().toString());
        assertEquals("", acc.consume().toString());
    }

    @Test
    void emptyConsumeIsEmptyWithoutThrow() {
        TextEdgeAccumulator acc = new TextEdgeAccumulator();

        assertEquals("", acc.consume().toString());
    }

    @Test
    void controlCharEightIsFilteredToAvoidDualDeleteWithBackspace() {
        TextEdgeAccumulator acc = new TextEdgeAccumulator();

        acc.appendTyped('a');
        acc.appendTyped((char) 8);
        acc.appendTyped('b');

        assertEquals("ab", acc.consume().toString());
    }
}
