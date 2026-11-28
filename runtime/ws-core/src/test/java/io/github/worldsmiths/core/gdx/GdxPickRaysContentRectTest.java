package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.Ray;
import io.github.worldsmiths.core.viewport.DefaultViewport;
import io.github.worldsmiths.core.viewport.ScaleMode;
import io.github.worldsmiths.core.viewport.Viewport;
import org.junit.jupiter.api.Test;

/**
 * AC11: GdxPickRays uses the viewport present/content rect (same as present). Letterbox gutter →
 * miss; FIT content centre matches the full-window golden after remap into logical space.
 */
class GdxPickRaysContentRectTest {

    private static final float EPS = 1e-4f;

    @Test
    void fitContentCentrePickMatchesOrthoGoldenAfterRemap() {
        Viewport viewport = new DefaultViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);
        // present = (160,0,960,720); centre (640,360) → content (400,300)

        PerspectiveCamera holder = orthoInvProjectionLookingDownNegativeZ();
        Ray ray = GdxPickRays.fromGdxCamera(holder, 640f, 360f, viewport);

        assertEquals(0f, ray.direction.x, EPS);
        assertEquals(0f, ray.direction.y, EPS);
        assertEquals(-1f, ray.direction.z, EPS);
        assertEquals(0f, ray.origin.x, EPS);
        assertEquals(0f, ray.origin.y, EPS);
        assertEquals(9f, ray.origin.z, EPS);
    }

    @Test
    void fitLetterboxGutterPickMisses() {
        Viewport viewport = new DefaultViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);

        PerspectiveCamera holder = orthoInvProjectionLookingDownNegativeZ();
        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> GdxPickRays.fromGdxCamera(holder, 80f, 360f, viewport));
        assertTrue(thrown.getMessage().toLowerCase().contains("present"));
    }

    private static PerspectiveCamera orthoInvProjectionLookingDownNegativeZ() {
        Matrix4 projection = new Matrix4().setToOrtho(-6f, 6f, -6f, 6f, 1f, 100f);
        Matrix4 view =
                new Matrix4()
                        .setToLookAt(
                                new Vector3(0f, 0f, 10f),
                                new Vector3(0f, 0f, 0f),
                                new Vector3(0f, 1f, 0f));
        PerspectiveCamera holder = new PerspectiveCamera();
        holder.invProjectionView.set(projection).mul(view).inv();
        return holder;
    }
}
