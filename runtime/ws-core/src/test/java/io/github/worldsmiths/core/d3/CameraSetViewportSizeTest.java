package io.github.worldsmiths.core.d3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** AC10: authors update camera viewport size from resize without recreating the camera. */
class CameraSetViewportSizeTest {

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
}
