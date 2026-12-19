package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class Draw2DApplyCamera2DTest {

    @Test
    void applyCamera2DSetsWorldProjectionFromResolvedCamera() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().onWindowResize(640, 480);
        Camera2D camera = new Camera2D();
        camera.current = true;
        services.scenes()
                .switchTo(
                        new Scene("cam")
                                .add(new Node("cam").add(new Transform2D(11f, 7.5f)).add(camera)));

        services.draw2d().applyCamera2D();

        assertEquals(32f, services.draw2d().lastOrthoX(), 1e-4f);
        assertEquals(0f, services.draw2d().lastOrthoY(), 1e-4f);
        assertEquals(640f, services.draw2d().lastOrthoWidth(), 1e-4f);
        assertEquals(480f, services.draw2d().lastOrthoHeight(), 1e-4f);
    }

    @Test
    void skipApplyCamera2DKeepsAuthorSetOrtho2D() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().onWindowResize(640, 480);
        Camera2D camera = new Camera2D();
        camera.current = true;
        services.scenes()
                .switchTo(
                        new Scene("cam")
                                .add(new Node("cam").add(new Transform2D(11f, 7.5f)).add(camera)));

        services.draw2d().setOrtho2D(0f, 0f, 640f, 480f);

        assertEquals(0f, services.draw2d().lastOrthoX(), 1e-4f);
        assertEquals(0f, services.draw2d().lastOrthoY(), 1e-4f);
        assertEquals(640f, services.draw2d().lastOrthoWidth(), 1e-4f);
        assertEquals(480f, services.draw2d().lastOrthoHeight(), 1e-4f);
    }

    @Test
    void zoomTwoHalvesWorldViewAndDoublesCellPixels() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().onWindowResize(640, 480);
        Camera2D camera = new Camera2D();
        camera.current = true;
        camera.zoom = 2f;
        services.scenes()
                .switchTo(
                        new Scene("cam")
                                .add(new Node("cam").add(new Transform2D(10f, 7.5f)).add(camera)));

        services.draw2d().applyCamera2D();

        assertEquals(160f, services.draw2d().lastOrthoX(), 1e-4f);
        assertEquals(120f, services.draw2d().lastOrthoY(), 1e-4f);
        assertEquals(320f, services.draw2d().lastOrthoWidth(), 1e-4f);
        assertEquals(240f, services.draw2d().lastOrthoHeight(), 1e-4f);
        assertEquals(2f, services.worldCamera2D().zoom, 0.001f);
    }

    @Test
    void zoomZeroOrNegativeIsTreatedAsOne() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().onWindowResize(640, 480);
        Camera2D camera = new Camera2D();
        camera.current = true;
        camera.zoom = 0f;
        services.scenes()
                .switchTo(
                        new Scene("cam")
                                .add(new Node("cam").add(new Transform2D(10f, 7.5f)).add(camera)));

        assertEquals(1f, services.worldCamera2D().zoom, 0.001f);
        services.draw2d().applyCamera2D();
        assertEquals(640f, services.draw2d().lastOrthoWidth(), 1e-4f);
        assertEquals(480f, services.draw2d().lastOrthoHeight(), 1e-4f);
    }
}
