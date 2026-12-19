package io.github.worldsmiths.core.gdx;

/**
 * Pure per-frame committed-character store for {@code keyTyped}. No LibGDX types — headless
 * unit-testable. Cleared on consume. Filters ISO control characters (notably char 8) so they do
 * not dual-fire with {@link io.github.worldsmiths.core.Key#BACKSPACE}.
 */
final class TextEdgeAccumulator {
    private final StringBuilder pending = new StringBuilder();
    private boolean backspaceHeld;
    private boolean backspaceJustPressedPending;
    private boolean deleteHeld;
    private boolean deleteJustPressedPending;

    void appendTyped(char c) {
        if (Character.isISOControl(c)) {
            return;
        }
        pending.append(c);
    }

    /**
     * Records a BACKSPACE press from the host {@code InputProcessor}. TeaVM fires {@code keyDown}
     * for Backspace without setting LibGDX {@code isKeyJustPressed}; desktop/Android still set that
     * poll, so GdxInput ORs both. Repeat {@code keyDown} while held does not re-arm the edge.
     */
    void noteBackspaceDown() {
        if (!backspaceHeld) {
            backspaceHeld = true;
            backspaceJustPressedPending = true;
        }
    }

    void noteBackspaceUp() {
        backspaceHeld = false;
    }

    void noteDeleteDown() {
        if (!deleteHeld) {
            deleteHeld = true;
            deleteJustPressedPending = true;
        }
    }

    void noteDeleteUp() {
        deleteHeld = false;
    }

    /**
     * Drops a stuck hold when the host never delivered {@code keyUp} (TeaVM DEL click-away / blur).
     * Does not clear a just-pressed edge already latched for this frame.
     */
    void clearBackspaceHold() {
        backspaceHeld = false;
        deleteHeld = false;
    }

    boolean backspaceHeld() {
        return backspaceHeld;
    }

    boolean deleteHeld() {
        return deleteHeld;
    }

    /** Snapshot and clear pending typed characters for one author frame. */
    CharSequence consume() {
        if (pending.length() == 0) {
            return "";
        }
        String value = pending.toString();
        pending.setLength(0);
        return value;
    }

    /** Snapshot and clear the BACKSPACE just-pressed edge for one author frame. */
    boolean consumeBackspaceJustPressed() {
        boolean pressed = backspaceJustPressedPending;
        backspaceJustPressedPending = false;
        return pressed;
    }

    boolean consumeDeleteJustPressed() {
        boolean pressed = deleteJustPressedPending;
        deleteJustPressedPending = false;
        return pressed;
    }
}
