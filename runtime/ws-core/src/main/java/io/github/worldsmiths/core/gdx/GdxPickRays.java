package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector3;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.Ray;
import io.github.worldsmiths.core.d3.Vec3;
import io.github.worldsmiths.core.viewport.PresentRect;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Application-free pick-ray copy from a LibGDX camera. Matches LibGDX {@code Camera.unproject} /
 * {@code getPickRay} Input top-left semantics. When a bag {@link Viewport} has a positive present
 * rect, window pointers are remapped through {@link Viewport#windowToContent} (same present rect as
 * blit); letterbox gutter → {@link EngineException}. Package-private — not author API.
 */
final class GdxPickRays {
    private GdxPickRays() {}

    /**
     * Pick through a live {@link Gdx#graphics} surface using the full window (legacy / unset
     * present). Throws {@link EngineException} when graphics is missing.
     */
    static Ray fromGdxCamera(
            com.badlogic.gdx.graphics.Camera camera, float screenX, float screenY) {
        return fromGdxCamera(camera, screenX, screenY, null);
    }

    /**
     * Pick using {@code viewport}'s present/content rect when it has a positive size; otherwise
     * falls back to full {@link Gdx#graphics} size. Letterbox gutter (outside present) throws
     * {@link EngineException}.
     */
    static Ray fromGdxCamera(
            com.badlogic.gdx.graphics.Camera camera,
            float screenX,
            float screenY,
            Viewport viewport) {
        if (viewport != null) {
            PresentRect present = viewport.presentRect();
            if (present != null && present.width > 0 && present.height > 0) {
                float[] out = new float[2];
                if (!viewport.windowToContent(screenX, screenY, out)) {
                    throw new EngineException(
                            "pick outside present rect (letterbox gutter → miss)");
                }
                return fromCamera(
                        camera, out[0], out[1], viewport.logicalWidth(), viewport.logicalHeight());
            }
        }
        if (Gdx.graphics == null) {
            throw new EngineException("Gdx.graphics required for Camera.getPickRay");
        }
        return fromCamera(
                camera, screenX, screenY, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /**
     * Builds an immutable engine {@link Ray} for the given Input-space screen pixel through {@code
     * camera}'s current {@code invProjectionView}.
     *
     * @param pixelWidth screen / content width in pixels
     * @param pixelHeight screen / content height in pixels
     */
    static Ray fromCamera(
            com.badlogic.gdx.graphics.Camera camera,
            float screenX,
            float screenY,
            float pixelWidth,
            float pixelHeight) {
        Vector3 near = unproject(camera, screenX, screenY, 0f, pixelWidth, pixelHeight);
        Vector3 far = unproject(camera, screenX, screenY, 1f, pixelWidth, pixelHeight);
        float dx = far.x - near.x;
        float dy = far.y - near.y;
        float dz = far.z - near.z;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 0f) {
            dx /= len;
            dy /= len;
            dz /= len;
        }
        return new Ray(new Vec3(near.x, near.y, near.z), new Vec3(dx, dy, dz));
    }

    /**
     * Same Y-flip as LibGDX {@code Camera.unproject(…, viewportX, viewportY, viewportWidth,
     * viewportHeight)} when {@code viewportY == 0} and {@code pixelHeight} stands in for {@code
     * Gdx.graphics.getHeight()}.
     */
    private static Vector3 unproject(
            com.badlogic.gdx.graphics.Camera camera,
            float screenX,
            float screenY,
            float screenZ,
            float pixelWidth,
            float pixelHeight) {
        float x = screenX;
        float y = pixelHeight - screenY;
        Vector3 out = new Vector3();
        out.x = (2f * x) / pixelWidth - 1f;
        out.y = (2f * y) / pixelHeight - 1f;
        out.z = 2f * screenZ - 1f;
        out.prj(camera.invProjectionView);
        return out;
    }
}
