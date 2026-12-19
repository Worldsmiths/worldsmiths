package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Camera2DResolveTest {

    @Test
    void twoCurrentCamerasFirstInWalkOrderWins() {
        FakeEngineServices services = new FakeEngineServices();
        Camera2D first = new Camera2D();
        first.current = true;
        Camera2D second = new Camera2D();
        second.current = true;
        Scene scene =
                new Scene("two")
                        .add(new Node("camA").add(new Transform2D(3f, 4f)).add(first))
                        .add(new Node("camB").add(new Transform2D(9f, 1f)).add(second));
        services.scenes().switchTo(scene);

        Camera2DView view = services.worldCamera2D();
        assertTrue(view.active);
        assertEquals(3f, view.x, 0.001f);
        assertEquals(4f, view.y, 0.001f);
    }

    @Test
    void hiddenCameraOrHiddenSiblingTransformDoesNotWin() {
        FakeEngineServices services = new FakeEngineServices();
        Camera2D hiddenCam = new Camera2D();
        hiddenCam.current = true;
        hiddenCam.visible = false;
        Camera2D hiddenPoseCam = new Camera2D();
        hiddenPoseCam.current = true;
        Transform2D hiddenPose = new Transform2D(2f, 2f);
        hiddenPose.visible = false;
        Camera2D winner = new Camera2D();
        winner.current = true;
        Scene scene =
                new Scene("hide")
                        .add(new Node("hiddenCam").add(new Transform2D(1f, 1f)).add(hiddenCam))
                        .add(new Node("hiddenPose").add(hiddenPose).add(hiddenPoseCam))
                        .add(new Node("winner").add(new Transform2D(6f, 7f)).add(winner));
        services.scenes().switchTo(scene);

        Camera2DView view = services.worldCamera2D();
        assertTrue(view.active);
        assertEquals(6f, view.x, 0.001f);
        assertEquals(7f, view.y, 0.001f);
    }

    @Test
    void omittedCurrentKeepsCameraInactive() {
        Camera2D camera = new Camera2D();
        assertFalse(camera.current);
        assertTrue(camera.visible);
        assertEquals(1f, camera.zoom, 0.001f);
    }

    @Test
    void nestedCameraUsesComposedParentPose() {
        FakeEngineServices services = new FakeEngineServices();
        Camera2D camera = new Camera2D();
        camera.current = true;
        Node parent = new Node("parent").add(new Transform2D(1f, 0f));
        parent.children.add(new Node("cam").add(new Transform2D(2f, 3f)).add(camera));
        services.scenes().switchTo(new Scene("nest").add(parent));

        Camera2DView view = services.worldCamera2D();
        assertTrue(view.active);
        assertEquals(3f, view.x, 0.001f);
        assertEquals(3f, view.y, 0.001f);
    }

    @Test
    void hiddenAncestorTransformDoesNotWin() {
        FakeEngineServices services = new FakeEngineServices();
        Camera2D hidden = new Camera2D();
        hidden.current = true;
        Transform2D parentPose = new Transform2D(0f, 0f);
        parentPose.visible = false;
        Node parent = new Node("parent").add(parentPose);
        parent.children.add(new Node("cam").add(new Transform2D(4f, 4f)).add(hidden));
        Camera2D winner = new Camera2D();
        winner.current = true;
        Scene scene =
                new Scene("anc")
                        .add(parent)
                        .add(new Node("winner").add(new Transform2D(8f, 1f)).add(winner));
        services.scenes().switchTo(scene);

        Camera2DView view = services.worldCamera2D();
        assertTrue(view.active);
        assertEquals(8f, view.x, 0.001f);
        assertEquals(1f, view.y, 0.001f);
    }
}
