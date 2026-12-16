package io.github.worldsmiths.core;

import io.github.worldsmiths.core.ui.Insets;

/** Mutable {@link Graphics} for headless tests. Records the last {@link #setTitle(String)}. */
public final class FakeGraphics implements Graphics {
    private int width;
    private int height;
    private String lastTitle;
    private Insets safeInsets = Insets.ZERO;
    private float density = 1f;

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setTitle(String title) {
        this.lastTitle = title;
    }

    @Override
    public Insets safeInsets() {
        return safeInsets;
    }

    @Override
    public float density() {
        return density;
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Replaces {@link #safeInsets()}. {@code null} is rejected. */
    public void setSafeInsets(Insets insets) {
        if (insets == null) {
            throw new IllegalArgumentException("safe insets must be non-null");
        }
        this.safeInsets = insets;
    }

    /** Replaces {@link #density()}. */
    public void setDensity(float density) {
        this.density = density;
    }

    /** Most recent title passed to {@link #setTitle(String)}, or {@code null} if never set. */
    public String lastTitle() {
        return lastTitle;
    }
}
