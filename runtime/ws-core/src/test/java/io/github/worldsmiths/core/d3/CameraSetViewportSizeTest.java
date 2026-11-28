package io.github.worldsmiths.core.d3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * AC10: authors update camera viewport size from resize without recreating the camera. Beyond Fake
 * command recording: after {@code setViewportSize} + {@code update}, headless pick reflects the new
 * frustum (no GDX graphics / natives).
 */
class CameraSetViewportSizeTest {

    private static final float EPS = 1e-4f;

    @Test
    void setViewportSizeRecordsWidthHeightThenUpdate() {
        FakeD3 d3 = new FakeD3();
        OrthographicCamera camera = d3.createOrthographicCamera(800f, 600f);

        camera.setViewportSize(1280f, 720f);
        camera.update();

        List<FakeD3.Command> commands = d3.commands();
        FakeD3.Command setSize = commands.get(commands.size() - 2);
        assertEquals(FakeD3.Command.Kind.CAMERA_SET_VIEWPORT_SIZE, setSize.kind);
        assertEquals(1280f, setSize.x, 1e-5f);
        assertEquals(720f, setSize.y, 1e-5f);
        assertEquals(FakeD3.Command.Kind.CAMERA_UPDATE, commands.get(commands.size() - 1).kind);
    }

    @Test
    void setViewportSizeThenUpdateMakesPickReflectNewFrustum() {
        FakeD3 d3 = new FakeD3();
        OrthographicCamera camera = d3.createOrthographicCamera(800f, 600f);

        camera.setViewportSize(12f, 12f);
        camera.update();

        // Content pixels match applied world viewport (Fake 1:1); centre → origin on look axis.
        Ray centre = camera.getPickRay(6f, 6f);
        assertEquals(0f, centre.origin.x, EPS);
        assertEquals(0f, centre.origin.y, EPS);
        assertEquals(0f, centre.direction.x, EPS);
        assertEquals(0f, centre.direction.y, EPS);
        assertEquals(-1f, centre.direction.z, EPS);

        Ray right = camera.getPickRay(12f, 6f);
        assertEquals(6f, right.origin.x, 0.05f);
        assertEquals(0f, right.origin.y, EPS);
    }
}
