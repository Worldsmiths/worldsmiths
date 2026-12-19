package io.github.worldsmiths.core.viewport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Camera2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.d3.OrthographicCamera;
import io.github.worldsmiths.core.d3.Ray;
import io.github.worldsmiths.core.d3.Vec3;
import org.junit.jupiter.api.Test;

class WindowToWorld2DTest {

    @Test
    void contentCenterTapMapsToCameraCenteredCellAfterYFlip() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        services.viewport().onWindowResize(1280, 720);

        Camera2D camera = new Camera2D();
        camera.current = true;
        camera.zoom = 1f;
        Scene scene =
                new Scene("cam")
                        .add(new Node("cam").add(new Transform2D(12f, 8f)).add(camera));
        services.scenes().switchTo(scene);

        PresentRect present = services.viewport().presentRect();
        float windowX = present.x + present.width * 0.5f;
        float windowY = present.y + present.height * 0.5f;
        float[] out = new float[2];
        assertTrue(services.viewport().windowToWorld2D(windowX, windowY, out));
        assertEquals(12f, out[0] / SceneWalk.CELL_SIZE, 0.001f);
        assertEquals(8f, out[1] / SceneWalk.CELL_SIZE, 0.001f);
    }

    @Test
    void offCenterTapYFlipsContentIntoWorldYUp() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        services.viewport().onWindowResize(1280, 720);

        Camera2D camera = new Camera2D();
        camera.current = true;
        camera.zoom = 1f;
        Scene scene =
                new Scene("cam")
                        .add(new Node("cam").add(new Transform2D(12f, 8f)).add(camera));
        services.scenes().switchTo(scene);

        PresentRect present = services.viewport().presentRect();
        float contentX = 200f;
        float contentYDown = 150f;
        float windowX = present.x + contentX / 800f * present.width;
        float windowY = present.y + contentYDown / 600f * present.height;
        float[] out = new float[2];
        assertTrue(services.viewport().windowToWorld2D(windowX, windowY, out));

        // window → content → Y-flip → camera; world Y-up. Content center is (400, 300).
        float contentYUp = 600f - contentYDown;
        float originX = 12f * SceneWalk.CELL_SIZE - 800f * 0.5f;
        float originY = 8f * SceneWalk.CELL_SIZE - 600f * 0.5f;
        assertEquals(originX + contentX, out[0], 0.001f);
        assertEquals(originY + contentYUp, out[1], 0.001f);
        assertTrue(
                Math.abs(out[1] - (originY + contentYDown)) > 1f,
                "missing Y-flip would keep content Y-down");
    }

    @Test
    void letterboxGutterMissReturnsFalse() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        services.viewport().onWindowResize(1280, 720);

        float[] out = new float[] {-1f, -1f};
        assertFalse(services.viewport().windowToWorld2D(10f, 10f, out));
    }

    @Test
    void d3PickKeepsInputYUnflipped() {
        FakeEngineServices services = new FakeEngineServices();
        FakeD3 d3 = services.d3();
        OrthographicCamera camera = d3.createOrthographicCamera(12f, 12f);
        Ray expected = new Ray(new Vec3(1f, 2f, 3f), new Vec3(0f, -1f, 0f));
        d3.seedPickRay(expected);

        Ray actual = camera.getPickRay(400f, 300f);

        assertEquals(300f, d3.commands().get(d3.commands().size() - 1).y, 1e-5f);
        assertEquals(expected.origin.y, actual.origin.y, 1e-5f);
    }
}
