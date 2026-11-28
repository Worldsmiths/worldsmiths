package io.github.worldsmiths.core.d3;

/**
 * Shared D3 camera: pose, {@link #update}, and Input-space pick-ray. Screen coords for {@link
 * #getPickRay} match {@link io.github.worldsmiths.core.Input} (origin top-left, Y down). Call {@link
 * #update} after pose changes before picking or {@link ModelBatch#begin}. No dispose.
 *
 * <p>GDX-backed pick needs a live graphics surface (or a bag {@code viewport()} with a positive
 * present rect). Missing graphics throws {@link io.github.worldsmiths.core.EngineException}. Under
 * FIT letterboxing, a pointer in the gutter is a miss (same rule as {@code
 * Viewport.windowToContent}). {@link FakeD3} instead returns seeded rays (or throws {@code
 * EngineException} when the seed queue is empty).
 */
public interface Camera {

    void setNear(float near);

    void setFar(float far);

    void setPosition(float x, float y, float z);

    void setUp(float x, float y, float z);

    void lookAt(float x, float y, float z);

    /**
     * Updates the camera's world viewport width/height (projection frustum). Call from {@link
     * io.github.worldsmiths.core.WorldsmithsGame#resize}, then {@link #update}. Does not recreate
     * the camera.
     *
     * <p>{@code WorldsmithsGame.resize} receives <strong>window</strong> width/height. Under {@code
     * ScaleMode.EXTEND}, world size may grow beyond the window — pass {@code
     * services.viewport().logicalWidth()} / {@code logicalHeight()} (not the resize callback ints)
     * so the frustum matches the EXTEND-grown logical size. See the Viewport guide.
     */
    void setViewportSize(float viewportWidth, float viewportHeight);

    /** Recomputes the view/projection matrices after pose or viewport-size changes. */
    void update();

    /**
     * Pick ray through the given screen pixel in Input space (top-left origin, Y down). On GDX,
     * remaps through the bag viewport present/content rect when sized (same rect as present blit);
     * letterbox gutter → miss. Returns a fresh immutable {@link Ray}; never a reused buffer.
     *
     * @throws io.github.worldsmiths.core.EngineException when the GDX backend has no live graphics
     *     surface and no sized present rect, when the pointer is outside the present rect, or when
     *     {@link FakeD3} has no seeded pick ray
     */
    Ray getPickRay(float screenX, float screenY);
}
