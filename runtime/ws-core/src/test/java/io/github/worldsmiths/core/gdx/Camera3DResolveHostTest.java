package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.Camera3D;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneEnvironment;
import io.github.worldsmiths.core.Transform3D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.FakeD3;
import java.util.List;
import org.junit.jupiter.api.Test;

class Camera3DResolveHostTest {

    private static final String MESH_PATH = "meshes/demo.gltf";

    @Test
    void twoCurrentCamerasFirstInWalkOrderWins() {
        FakeEngineServices services = readyServices();
        Camera3D first = new Camera3D();
        first.current = true;
        Camera3D second = new Camera3D();
        second.current = true;
        Scene scene =
                meshScene()
                        .add(new Node("camA").add(new Transform3D(3f, 4f, 5f)).add(first))
                        .add(new Node("camB").add(new Transform3D(9f, 1f, 2f)).add(second));
        runFrame(services, scene);

        FakeD3.Command position = lastKind(services.d3().commands(), FakeD3.Command.Kind.CAMERA_POSITION);
        assertEquals(3f, position.x, 1e-5f);
        assertEquals(4f, position.y, 1e-5f);
        assertEquals(5f, position.z, 1e-5f);
    }

    @Test
    void hiddenCameraOrHiddenSiblingTransformDoesNotWin() {
        FakeEngineServices services = readyServices();
        Camera3D hiddenCam = new Camera3D();
        hiddenCam.current = true;
        hiddenCam.visible = false;
        Camera3D hiddenPoseCam = new Camera3D();
        hiddenPoseCam.current = true;
        Transform3D hiddenPose = new Transform3D(2f, 2f, 2f);
        hiddenPose.visible = false;
        Camera3D winner = new Camera3D();
        winner.current = true;
        Scene scene =
                meshScene()
                        .add(new Node("hiddenCam").add(new Transform3D(1f, 1f, 1f)).add(hiddenCam))
                        .add(new Node("hiddenPose").add(hiddenPose).add(hiddenPoseCam))
                        .add(new Node("winner").add(new Transform3D(6f, 7f, 8f)).add(winner));
        runFrame(services, scene);

        FakeD3.Command position = lastKind(services.d3().commands(), FakeD3.Command.Kind.CAMERA_POSITION);
        assertEquals(6f, position.x, 1e-5f);
        assertEquals(7f, position.y, 1e-5f);
        assertEquals(8f, position.z, 1e-5f);
    }

    @Test
    void sceneEnvironmentReplaceDoesNotStackLightsAcrossFrames() {
        FakeEngineServices services = readyServices();
        SceneEnvironment env = new SceneEnvironment();
        env.ambientR = 0.2f;
        Scene scene = meshScene().add(new Node("lights").add(env));
        EmptyRenderGame game = new EmptyRenderGame(scene);
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();

        host.updateAndRender(0.016f);
        Environment first = services.worldEnvironment();
        host.updateAndRender(0.016f);
        Environment second = services.worldEnvironment();

        assertNotSame(first, second, "host replaces the bag Environment instance each resolve");
    }

    private static FakeEngineServices readyServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.assets().putMesh(MESH_PATH);
        services.assets().request(MESH_PATH, AssetKind.MESH);
        services.assets().pump();
        return services;
    }

    private static Scene meshScene() {
        return new Scene("mesh")
                .add(
                        new Node("demo")
                                .add(new Transform3D(0f, 0f, 0f))
                                .add(new MeshInstance3D(MESH_PATH)));
    }

    private static void runFrame(FakeEngineServices services, Scene scene) {
        EmptyRenderGame game = new EmptyRenderGame(scene);
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();
        services.d3().clear();
        host.updateAndRender(0.016f);
    }

    private static FakeD3.Command lastKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        FakeD3.Command found = null;
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                found = command;
            }
        }
        if (found == null) {
            throw new AssertionError("missing command kind " + kind);
        }
        return found;
    }

    private static final class EmptyRenderGame implements WorldsmithsGame {
        private final Scene scene;

        EmptyRenderGame(Scene scene) {
            this.scene = scene;
        }

        @Override
        public void create(EngineServices services) {
            services.scenes().switchTo(scene);
        }

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}
    }
}
