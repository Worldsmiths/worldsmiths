package io.github.worldsmiths.core;

/**
 * Author-owned bitmap font handle. {@link #drawString(String, float, float)} is best-effort and must
 * not throw to fail the game. {@link #measure(String, float)} is fail-closed — disposed or unusable
 * fonts throw {@link EngineException}. Call {@link #dispose()} when finished.
 */
public interface Font {

    /**
     * Draws {@code text} at ({@code x}, {@code y}). Best-effort — must not throw to fail the game.
     * Coordinate system / ortho are backend-defined.
     */
    void drawString(String text, float x, float y);

    /**
     * Measures {@code text} at absolute logical size {@code sizePx}. Fail-closed: throws {@link
     * EngineException} when the font is disposed or otherwise unusable. Unlike {@link #drawString},
     * measure failures are not swallowed.
     */
    TextMetrics measure(String text, float sizePx);

    /** Releases native resources. Safe to call more than once. */
    void dispose();
}
