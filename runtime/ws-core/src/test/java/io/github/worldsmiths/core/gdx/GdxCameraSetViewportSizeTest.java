package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.worldsmiths.core.d3.Ray;
import org.junit.jupiter.api.Test;

/**
 * AC10: GDX wrappers update LibGDX viewportWidth/Height without recreating the camera. Projection /
 * pick after {@code update} is covered headlessly on Fake ({@code CameraSetViewportSizeTest}) —
 * GDX {@code Camera.update} touches frustum natives.
 */
class GdxCameraSetViewportSizeTest {

    private static final float EPS = 1e-4f;

    @Test
    void setViewportSizeUpdatesDelegateFrustumSize() {
        // Bare ctor skips frustum update / natives (see GdxPickRaysTest).
        PerspectiveCamera gdx = new PerspectiveCamera();
        gdx.viewportWidth = 800f;
        gdx.viewportHeight = 600f;
        GdxPerspectiveCamera camera = new GdxPerspectiveCamera(gdx);

        camera.setViewportSize(1280f, 720f);

        assertEquals(1280f, gdx.viewportWidth, 1e-5f);
        assertEquals(720f, gdx.viewportHeight, 1e-5f);
    }

    @Test
    void setViewportSizeDimsFeedPortableProjectionAndCentrePick() {
        // Prove wrapper-written viewport dims are what projection/pick consume (no GDX update /
        // frustum natives — same Matrix4 path as GdxPickRaysTest).
        PerspectiveCamera gdx = new PerspectiveCamera();
        gdx.near = 1f;
        gdx.far = 100f;
        GdxPerspectiveCamera camera = new GdxPerspectiveCamera(gdx);

        camera.setViewportSize(12f, 12f);

        float halfW = gdx.viewportWidth * 0.5f;
        float halfH = gdx.viewportHeight * 0.5f;
        Matrix4 projection = new Matrix4().setToOrtho(-halfW, halfW, -halfH, halfH, 1f, 100f);
        Matrix4 view =
                new Matrix4()
                        .setToLookAt(
                                new Vector3(0f, 0f, 10f),
                                new Vector3(0f, 0f, 0f),
                                new Vector3(0f, 1f, 0f));
        gdx.invProjectionView.set(projection).mul(view).inv();

        Ray centre = GdxPickRays.fromCamera(gdx, 400f, 300f, 800f, 600f);
        assertEquals(0f, centre.origin.x, EPS);
        assertEquals(0f, centre.origin.y, EPS);
        assertEquals(9f, centre.origin.z, EPS);
        assertEquals(0f, centre.direction.x, EPS);
        assertEquals(0f, centre.direction.y, EPS);
        assertEquals(-1f, centre.direction.z, EPS);

        Ray rightEdge = GdxPickRays.fromCamera(gdx, 800f, 300f, 800f, 600f);
        assertEquals(halfW, rightEdge.origin.x, 0.05f);
    }
}
