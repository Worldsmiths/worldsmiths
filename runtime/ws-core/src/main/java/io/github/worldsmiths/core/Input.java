package io.github.worldsmiths.core;

/**
 * Portable input facade: keyboard poll plus a primary pointer. No backend types appear in this
 * contract; games never import LibGDX for input.
 */
public interface Input {

    /** Whether {@code key} is currently held down. */
    boolean isKeyDown(Key key);

    /** Whether the primary pointer is currently down. */
    boolean isTouched();

    /** Whether the primary pointer went down this frame. */
    boolean justTouched();

    /** Whether the primary pointer (left/finger) went up this frame. */
    boolean justReleased();

    /** Primary pointer X in screen pixels (origin top-left, matching common touch APIs). */
    int getX();

    /** Primary pointer Y in screen pixels (origin top-left). */
    int getY();

    /**
     * Horizontal wheel/scroll delta for this frame in backend units. Soft-absent platforms and
     * frames with no scroll read {@code 0} (not an error).
     */
    float getScrollX();

    /**
     * Vertical wheel/scroll delta for this frame in backend units. Soft-absent platforms and frames
     * with no scroll read {@code 0} (not an error).
     */
    float getScrollY();

    /** Primary pointer X motion since the previous frame, in screen pixels. */
    int getDeltaX();

    /** Primary pointer Y motion since the previous frame, in screen pixels. */
    int getDeltaY();
}
