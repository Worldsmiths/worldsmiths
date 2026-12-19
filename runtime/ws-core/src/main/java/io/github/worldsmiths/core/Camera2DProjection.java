package io.github.worldsmiths.core;

/**
 * World 2D ortho derived from a {@link Camera2DView} and logical size. Inactive camera keeps
 * bottom-left identity covering {@code logicalWidth × logicalHeight}. Active pose is the view
 * center; zoom is magnification.
 */
public final class Camera2DProjection {

    public final float x;
    public final float y;
    public final float width;
    public final float height;

    public Camera2DProjection(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static Camera2DProjection of(Camera2DView view, float logicalWidth, float logicalHeight) {
        if (view == null || !view.active) {
            return new Camera2DProjection(0f, 0f, logicalWidth, logicalHeight);
        }
        float zoom = view.zoom <= 0f ? 1f : view.zoom;
        float width = logicalWidth / zoom;
        float height = logicalHeight / zoom;
        return new Camera2DProjection(
                view.x * SceneWalk.CELL_SIZE - width * 0.5f,
                view.y * SceneWalk.CELL_SIZE - height * 0.5f,
                width,
                height);
    }
}
