package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import org.junit.jupiter.api.Test;

/** AC10: GDX wrappers update LibGDX viewportWidth/Height without recreating the camera. */
class GdxCameraSetViewportSizeTest {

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
}
