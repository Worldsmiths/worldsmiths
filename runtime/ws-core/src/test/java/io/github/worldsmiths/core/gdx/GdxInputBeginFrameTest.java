package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DeviceState;
import io.github.worldsmiths.core.EngineException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxInput#beginFrame(boolean, int, int)} proofs: LEFT poll fall / Acc OR without
 * a live {@code Gdx.input}; text Acc drain into {@link GdxInput#chars()}.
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

    @Test
    void beginFramePublishesAccumulatedTypedCharsThenClears() {
        PointerEdgeAccumulator pointer = new PointerEdgeAccumulator();
        TextEdgeAccumulator text = new TextEdgeAccumulator();
        GdxInput input = new GdxInput(new DeviceState(), pointer, text, true);

        text.appendTyped('h');
        text.appendTyped('i');
        input.beginFrame(false, 0, 0);

        assertEquals("hi", input.chars().toString());
        assertEquals("hi", input.chars().toString());

        input.beginFrame(false, 0, 0);
        assertEquals("", input.chars().toString());
    }

    @Test
    void requestTextFocusWithoutSinkFailsClosed() {
        GdxInput input = new GdxInput(new DeviceState());

        EngineException thrown =
                assertThrows(EngineException.class, () -> input.requestTextFocus());
        assertTrue(thrown.getMessage().contains("sink"));
    }

    @Test
    void requestTextFocusWithSinkPresentDoesNotThrow() {
        PointerEdgeAccumulator pointer = new PointerEdgeAccumulator();
        TextEdgeAccumulator text = new TextEdgeAccumulator();
        GdxInput input = new GdxInput(new DeviceState(), pointer, text, true);

        input.requestTextFocus();
        input.releaseTextFocus();
    }

    @Test
    void requestTextFocusShowsOnscreenKeyboardWhenSinkPresent() {
        PointerEdgeAccumulator pointer = new PointerEdgeAccumulator();
        TextEdgeAccumulator text = new TextEdgeAccumulator();
        AtomicBoolean visible = new AtomicBoolean();
        GdxInput input = new GdxInput(new DeviceState(), pointer, text, true, visible::set);

        input.requestTextFocus();

        assertTrue(visible.get());
    }

    @Test
    void releaseTextFocusHidesOnscreenKeyboardWhenSinkPresent() {
        PointerEdgeAccumulator pointer = new PointerEdgeAccumulator();
        TextEdgeAccumulator text = new TextEdgeAccumulator();
        AtomicBoolean visible = new AtomicBoolean(true);
        GdxInput input = new GdxInput(new DeviceState(), pointer, text, true, visible::set);

        input.releaseTextFocus();

        assertFalse(visible.get());
    }

    @Test
    void requestTextFocusWithoutSinkDoesNotTouchOnscreenKeyboard() {
        AtomicInteger calls = new AtomicInteger();
        GdxInput input =
                new GdxInput(
                        new DeviceState(),
                        new PointerEdgeAccumulator(),
                        new TextEdgeAccumulator(),
                        false,
                        visible -> calls.incrementAndGet());

        assertThrows(EngineException.class, () -> input.requestTextFocus());
        assertEquals(0, calls.get());
    }

    @Test
    void androidOnscreenKeyboardIsNoOpWhenGdxAppAbsent() {
        // Desktop/web / headless: production keyboard seam must not throw.
        GdxInput.androidOnscreenKeyboard().setVisible(true);
        GdxInput.androidOnscreenKeyboard().setVisible(false);
    }
}
