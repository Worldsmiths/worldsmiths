package io.github.worldsmiths.core;

/** Measured glyph advance and line height for a string at a requested size. */
public final class TextMetrics {
    public final float width;
    public final float lineHeight;

    public TextMetrics(float width, float lineHeight) {
        this.width = width;
        this.lineHeight = lineHeight;
    }
}
