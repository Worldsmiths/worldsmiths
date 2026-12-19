package io.github.worldsmiths.core;

/**
 * Imperative immediate-mode 2D drawing for overlays (grid lines, debug shapes). No LibGDX types in
 * the contract. Retained sprites still go through {@link SceneWalk} / backend scene renderers.
 *
 * <p>Typical frame: {@link #setOrtho2D} → {@link #begin} → {@link #setColor} / {@link #line} /
 * {@link #rect} / {@link #texturedRect} → {@link #end}. Public {@link #begin} / {@link #end} stay.
 * Consecutive {@link #texturedRect} / {@link #nineSlice} calls of the same texture may share one
 * GPU submit. That textured batch flushes on texture switch, scissor push/pop, shapes, {@link
 * #setOrtho2D} / {@link #applyCamera2D}, {@link #end}, dispose, and pass end. Authors must not
 * assume one submit per blit.
 *
 * <p><b>Ownership:</b> the bag's {@code Draw2D} is bag-owned. The host frees it after author {@code
 * WorldsmithsGame.dispose()} (GDX-backed bags own a ShapeRenderer). Authors must <strong>not</strong>
 * call {@code services.draw2d().dispose()} for the bag instance; leftover calls remain leaf-safe on
 * GDX but are redundant. Fake/recording impls may record each {@link #dispose()} (not leaf-silent).
 */
public interface Draw2D {

    /**
     * Screen-space ortho for pixel coordinates (origin bottom-left). Equivalent to a 2D orthographic
     * projection covering {@code [x, x+width] × [y, y+height]}.
     */
    void setOrtho2D(float x, float y, float width, float height);

    /**
     * Applies the resolved {@link EngineServices#worldCamera2D()} world projection. Authors who
     * skip this keep {@link #setOrtho2D}. Flushes an open textured batch, same as {@link
     * #setOrtho2D}. No current camera uses identity ortho covering logical size.
     */
    void applyCamera2D();

    /** Current draw color for subsequent {@link #line} / {@link #rect} / {@link #texturedRect} calls. */
    void setColor(float r, float g, float b, float a);

    /** Starts a draw batch in {@code mode}. Must be paired with {@link #end()}. */
    void begin(DrawMode mode);

    void line(float x1, float y1, float x2, float y2);

    void rect(float x, float y, float width, float height);

    /**
     * Draws {@code internalPath} as a textured quad in current ortho space (origin bottom-left),
     * tinted by {@link #setColor}. Resolves the path through the bag {@link Textures} cache.
     * A missing or unloadable path throws {@link EngineException} and does not count as a successful
     * blit.
     */
    void texturedRect(String internalPath, float x, float y, float width, float height);

    /**
     * Draws a sub-rectangle of {@code internalPath} into {@code (x,y,width,height)} in current ortho
     * space (origin bottom-left), tinted by {@link #setColor}. Source coordinates are in texels
     * ({@code srcX}/{@code srcY} origin top-left of the texture, matching LibGDX region draws).
     * Resolves the path through the bag {@link Textures} cache. A missing or unloadable path throws
     * {@link EngineException} and does not count as a successful blit.
     */
    void texturedRect(
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float srcX,
            float srcY,
            float srcWidth,
            float srcHeight);

    /**
     * Draws {@code internalPath} as a nine-slice frame into {@code (x,y,width,height)} in current
     * ortho space (origin bottom-left), tinted by {@link #setColor}. Border insets {@code left},
     * {@code right}, {@code top}, and {@code bottom} are in <strong>texels</strong> on the source
     * texture. Expands to at most nine {@link #texturedRect} region patches (corners, edges, and
     * center). Invalid borders (non-finite, negative, or larger than the texture) or a missing /
     * unloadable path throw {@link EngineException} and do not count as a successful paint.
     */
    void nineSlice(
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float left,
            float right,
            float top,
            float bottom);

    /** Ends the current {@link #begin(DrawMode)} batch. */
    void end();

    /**
     * Pushes a scissor clip in current Draw2D / ortho space (origin bottom-left, same as {@link
     * #line} / {@link #rect}). Nested pushes intersect with the active rect. Pair with {@link
     * #popScissor()}. Primarily used by UiKit around Scroll content; safe for overlay clipping.
     */
    void pushScissor(float x, float y, float width, float height);

    /**
     * Pops the top scissor from {@link #pushScissor}. Restores the previous rect, or clears
     * scissor when the stack is empty.
     */
    void popScissor();

    /**
     * Releases backend resources. The host calls this after author dispose for the bag instance.
     * GDX-backed impls are leaf-idempotent (safe if a leftover author call still runs); Fake may
     * record multiple {@code DISPOSE} commands.
     */
    void dispose();
}
