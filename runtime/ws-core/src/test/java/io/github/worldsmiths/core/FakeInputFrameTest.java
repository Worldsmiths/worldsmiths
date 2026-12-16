package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FakeInputFrameTest {

    @Test
    void downHeldUpYieldsJustReleasedOneFrameThenFalseAfterBeginFrame() {
        FakeInput input = new FakeInput();

        input.tap(10, 20);
        assertTrue(input.isTouched());
        assertTrue(input.justTouched());
        assertFalse(input.justReleased());

        input.beginFrame();
        assertTrue(input.isTouched());
        assertFalse(input.justTouched());
        assertFalse(input.justReleased());

        input.release();
        assertFalse(input.isTouched());
        assertTrue(input.justReleased());

        input.beginFrame();
        assertFalse(input.isTouched());
        assertFalse(input.justReleased());
    }

    @Test
    void keyDownTransitionIsJustPressedOneFrameThenFalseAfterBeginFrameWhileHeld() {
        FakeInput input = new FakeInput();

        input.setKeyDown(Key.BACKSPACE, true);
        assertTrue(input.isKeyDown(Key.BACKSPACE));
        assertTrue(input.isKeyJustPressed(Key.BACKSPACE));

        input.beginFrame();
        assertTrue(input.isKeyDown(Key.BACKSPACE));
        assertFalse(input.isKeyJustPressed(Key.BACKSPACE));
    }

    @Test
    void seededScrollReadableThenZeroAfterBeginFrame() {
        FakeInput input = new FakeInput();

        input.beginFrame();
        input.scroll(0.5f, -1.0f);
        assertEquals(0.5f, input.getScrollX());
        assertEquals(-1.0f, input.getScrollY());

        input.beginFrame();
        assertEquals(0f, input.getScrollX());
        assertEquals(0f, input.getScrollY());
    }

    @Test
    void seededDeltaReadableThenZeroAfterBeginFrame() {
        FakeInput input = new FakeInput();

        input.beginFrame();
        input.moveBy(3, -2);
        assertEquals(3, input.getDeltaX());
        assertEquals(-2, input.getDeltaY());
        assertEquals(3, input.getX());
        assertEquals(-2, input.getY());

        input.beginFrame();
        assertEquals(0, input.getDeltaX());
        assertEquals(0, input.getDeltaY());
        assertEquals(3, input.getX());
        assertEquals(-2, input.getY());
    }

    @Test
    void emptyScrollPollsZeroWithNoThrow() {
        FakeInput input = new FakeInput();

        assertEquals(0f, input.getScrollX());
        assertEquals(0f, input.getScrollY());
        assertEquals(0, input.getDeltaX());
        assertEquals(0, input.getDeltaY());
    }

    @Test
    void typedCharsReadableWholeFrameThenEmptyAfterBeginFrame() {
        FakeInput input = new FakeInput();

        input.beginFrame();
        input.type("café");
        assertEquals("café", input.chars().toString());
        assertEquals("café", input.chars().toString());

        input.beginFrame();
        assertEquals("", input.chars().toString());
    }

    @Test
    void typeCharAppendsIntoSameFrameChars() {
        FakeInput input = new FakeInput();

        input.beginFrame();
        input.typeChar('a');
        input.typeChar('b');
        assertEquals("ab", input.chars().toString());
    }

    @Test
    void typeSkipsControlCharEightThatWouldDualDeleteWithBackspace() {
        FakeInput input = new FakeInput();

        input.beginFrame();
        input.type("a");
        input.typeChar((char) 8);
        input.type("b");
        assertEquals("ab", input.chars().toString());
    }

    @Test
    void requestAndReleaseTextFocusAreRecorded() {
        FakeInput input = new FakeInput();

        assertFalse(input.isTextFocusRequested());
        input.requestTextFocus();
        assertTrue(input.isTextFocusRequested());
        input.releaseTextFocus();
        assertFalse(input.isTextFocusRequested());
    }

    @Test
    void tapAndReleaseDualSeedActionsPrimaryWithEscapeHatch() {
        DeviceState devices = new DeviceState();
        FakeInput input = new FakeInput(devices);

        input.tap(1, 2);
        assertTrue(devices.isPointerButtonDown(PointerButton.PRIMARY));

        input.release();
        assertFalse(devices.isPointerButtonDown(PointerButton.PRIMARY));

        input.tap(3, 4, false);
        assertTrue(input.isTouched());
        assertFalse(devices.isPointerButtonDown(PointerButton.PRIMARY));

        devices.setPointerButtonDown(PointerButton.PRIMARY, true);
        input.release(false);
        assertFalse(input.isTouched());
        assertTrue(devices.isPointerButtonDown(PointerButton.PRIMARY));
    }
}
