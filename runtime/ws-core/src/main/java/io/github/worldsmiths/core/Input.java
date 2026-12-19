package io.github.worldsmiths.core;

/**
 * Portable input facade: keyboard poll plus a primary pointer. No backend types appear in this
 * contract; games never import LibGDX for input.
 */
public interface Input {

    /** Whether {@code key} is currently held down. */
    boolean isKeyDown(Key key);

    /**
     * Whether {@code key} went down this frame (edge, not level). Readable for the whole author
     * frame; clears on the next bag/{@code FakeInput} {@code beginFrame}, mirroring {@link
     * #justTouched()}. {@link Key#BACKSPACE} is reported on web even when the host omits the
     * LibGDX just-pressed bit. {@link Key#DELETE} follows the same web sink path.
     */
    boolean isKeyJustPressed(Key key);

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

    /**
     * Committed characters typed this author frame. Stable for the whole frame; empty after the
     * next bag/{@code FakeInput} {@code beginFrame}. Does not include ISO control characters that
     * would dual-fire with {@link Key} (notably backspace char 8). BMP {@code char} stream only —
     * no supplementary-plane / emoji over-claim.
     */
    CharSequence chars();

    /**
     * Author-frame stamp. Increments when the bag or {@code FakeInput} starts a new frame.
     * UiKit uses this so committed characters apply once when {@code update} and {@code
     * UiText.poll} would otherwise both run.
     */
    default long frameSequence() {
        return 0L;
    }

    /**
     * Request host text focus (soft keyboard on Android when wired). Fail-closed with {@link
     * EngineException} when the text sink is missing on a supported host.
     */
    void requestTextFocus();

    /** Release host text focus (hides soft keyboard on Android when wired). */
    void releaseTextFocus();
}
