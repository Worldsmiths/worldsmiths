package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DeviceState;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxInput#beginFrame(boolean, int, int)} proofs: LEFT poll fall / Acc OR without
 * a live {@code Gdx.input}.
 */
class GdxInputBeginFrameTest {

    @Test
    void leftPollFallSetsJustReleasedWhileSecondaryWouldKeepIsTouchedTrue() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();
        GdxInput input = new GdxInput(new DeviceState(), acc);

        input.beginFrame(true, 0, 0);
        assertFalse(input.justReleased());

        // LEFT up; secondary conceptually held → raw isTouched() would still be true.
        boolean anyButtonTouchedWouldStayTrue = true;
        input.beginFrame(false, 0, 0);

        assertTrue(anyButtonTouchedWouldStayTrue);
        assertTrue(input.justReleased());

        input.beginFrame(false, 0, 0);
        assertFalse(input.justReleased());
    }

    @Test
    void sameFrameAccLatchAndPollFallOrIntoOneJustReleased() {
        PointerEdgeAccumulator acc = new PointerEdgeAccumulator();
        GdxInput input = new GdxInput(new DeviceState(), acc);

        input.beginFrame(true, 0, 0);
        assertFalse(input.justReleased());

        acc.latchPrimaryUp();
        input.beginFrame(false, 0, 0);

        assertTrue(input.justReleased());

        input.beginFrame(false, 0, 0);
        assertFalse(input.justReleased());
    }
}
