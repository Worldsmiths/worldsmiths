package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Headless accumulator: scroll sum/clear and primary-up latch (no GDX types).
 */
class PointerEdgeAccumulatorTest {

    @Test
    void twoAddScrollSumOnceThenSecondConsumeIsZero() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();

        acc.addScroll(0.1f, 0.2f);
        acc.addScroll(0.3f, -0.5f);

        assertEquals(0.4f, acc.consumeScrollX(), 1e-6f);
        assertEquals(-0.3f, acc.consumeScrollY(), 1e-6f);

        assertEquals(0f, acc.consumeScrollX(), 1e-6f);
        assertEquals(0f, acc.consumeScrollY(), 1e-6f);
    }

    @Test
    void emptyConsumeIsSoftZeroWithoutThrow() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();

        assertEquals(0f, acc.consumeScrollX(), 1e-6f);
        assertEquals(0f, acc.consumeScrollY(), 1e-6f);
        assertFalse(acc.consumePrimaryUp());
    }

    @Test
    void leftUpLatchTrueWhileSecondaryHeldNotFromIsTouchedFall() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();

        // RIGHT still down → raw isTouched() would stay true; Acc never samples it.
        boolean anyButtonTouchedWouldStayTrue = true;
        acc.latchPrimaryUp();

        assertTrue(anyButtonTouchedWouldStayTrue);
        assertTrue(acc.consumePrimaryUp());
        assertFalse(acc.consumePrimaryUp());
    }

    @Test
    void sameFrameTouchUpAndPollFallOrIntoSingleTrueBit() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();

        acc.latchPrimaryUp();
        acc.orPrimaryUp(true);

        assertTrue(acc.consumePrimaryUp());
        assertFalse(acc.consumePrimaryUp());
    }
}
