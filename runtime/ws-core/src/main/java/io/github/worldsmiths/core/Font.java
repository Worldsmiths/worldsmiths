package io.github.worldsmiths.core;

/**
 * Author-owned bitmap font handle. Draw methods are best-effort and must not throw to fail the game.
 * {@link #measure(String, float)} is fail-closed — disposed or unusable fonts throw {@link
 * EngineException}. Call {@link #dispose()} when finished.
 */
public interface Font {

    /**
     * Sets the color for subsequent {@link #drawString} calls. Best-effort — must not throw to fail
     * the game. Default is white. Overlay Font stays display-ortho.
     */
    void setColor(float r, float g, float b, float a);

    /**
     * Draws {@code text} at ({@code x}, {@code y}) at the font's default face scale. Best-effort —
     * must not throw to fail the game. Coordinate system / ortho are backend-defined.
     */
    void drawString(String text, float x, float y);

    /**
     * Draws {@code text} at ({@code x}, {@code y}) at absolute logical size {@code sizePx}.
     * Best-effort — must not throw to fail the game. Backends map {@code sizePx / faceSize} onto
     * glyph scale with save/restore.
     */
    void drawString(String text, float x, float y, float sizePx);

    /**
     * Draws {@code text} at ({@code x}, {@code y}) at absolute logical size {@code sizePx},
     * truncating with an ellipsis when the advance exceeds {@code maxWidth}. Best-effort — must not
     * throw to fail the game. Prefers {@code …} (U+2026) when the face has that glyph; otherwise
     * falls back to ASCII {@code "..."}.
     */
    void drawString(String text, float x, float y, float sizePx, float maxWidth);

    /**
     * Measures {@code text} at absolute logical size {@code sizePx}. Fail-closed: throws {@link
     * EngineException} when the font is disposed or otherwise unusable. Unlike draw, measure
     * failures are not swallowed.
     */
    TextMetrics measure(String text, float sizePx);

    /** Releases native resources. Safe to call more than once. */
    void dispose();
}
