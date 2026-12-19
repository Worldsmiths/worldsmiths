package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import io.github.worldsmiths.core.d3.FakeD3;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Scene Camera3D / SceneEnvironment feed the bag seats used by retained 3D. BATCH_BEGIN stays
 * Same(worldCamera()) after the scene camera is written into that seat.
 */
class Camera3DHostFeedTest {

    private static final String MESH_PATH = "meshes/demo.gltf";

    @Test
    void sceneCameraAndEnvironmentFeedBagSeatsUsedByRetainedDraw() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.assets().putMesh(MESH_PATH);
        services.assets().request(MESH_PATH, AssetKind.MESH);
        services.assets().pump();

        Camera3D camera = new Camera3D();
        camera.current = true;
        camera.fov = 40f;
        camera.near = 0.2f;
        camera.far = 80f;
        Transform3D cameraPose = new Transform3D(1f, 2f, 3f);
        SceneEnvironment env = new SceneEnvironment();
        env.ambientR = 0.1f;
        env.ambientG = 0.2f;
        env.ambientB = 0.3f;
        env.ambientA = 1f;
        env.dirR = 0.4f;
        env.dirG = 0.5f;
        env.dirB = 0.6f;
        env.dirX = 0f;
        env.dirY = -1f;
        env.dirZ = 0f;

        Scene scene =
                new Scene("mesh")
                        .add(
                                new Node("demo")
                                        .add(new Transform3D(0f, 0f, 0f))
                                        .add(new MeshInstance3D(MESH_PATH)))
                        .add(new Node("cam").add(cameraPose).add(camera))
                        .add(new Node("lights").add(env));

        EmptyRenderGame game = new EmptyRenderGame(scene);
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();
        services.d3().clear();

        host.updateAndRender(0.016f);

        List<FakeD3.Command> frame = services.d3().commands();
        FakeD3.Command begin = findKind(frame, FakeD3.Command.Kind.BATCH_BEGIN);
        assertSame(
                services.worldCamera(),
                begin.camera,
                "BATCH_BEGIN must use bag worldCamera after scene camera feed");
        FakeD3.Command position = lastKind(frame, FakeD3.Command.Kind.CAMERA_POSITION);
        assertNotNull(position, "scene camera pose must write into the bag camera");
        assertEquals(1f, position.x, 1e-5f);
        assertEquals(2f, position.y, 1e-5f);
        assertEquals(3f, position.z, 1e-5f);
        FakeD3.Command near = lastKind(frame, FakeD3.Command.Kind.CAMERA_NEAR);
        assertNotNull(near);
        assertEquals(0.2f, near.x, 1e-5f);
        FakeD3.Command far = lastKind(frame, FakeD3.Command.Kind.CAMERA_FAR);
        assertNotNull(far);
        assertEquals(80f, far.x, 1e-5f);
        FakeD3.Command ambient = lastKind(frame, FakeD3.Command.Kind.AMBIENT_LIGHT);
        assertNotNull(ambient, "scene environment must feed bag worldEnvironment");
        assertEquals(0.1f, ambient.r, 1e-5f);
        assertEquals(0.2f, ambient.g, 1e-5f);
        assertEquals(0.3f, ambient.b, 1e-5f);
        assertEquals(1f, ambient.alpha, 1e-5f);
        FakeD3.Command directional = lastKind(frame, FakeD3.Command.Kind.DIRECTIONAL_LIGHT);
        assertNotNull(directional);
        assertEquals(0.4f, directional.r, 1e-5f);
        assertEquals(0.5f, directional.g, 1e-5f);
        assertEquals(0.6f, directional.b, 1e-5f);
        assertEquals(0f, directional.x, 1e-5f);
        assertEquals(-1f, directional.y, 1e-5f);
        assertEquals(0f, directional.z, 1e-5f);
        assertTrue(host.lastRetainedMeshDrawCount() >= 1, "empty render still draws the mesh");
    }

    @Test
    void noSceneCameraKeepsDefaultLitSeatAndStillDraws() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.assets().putMesh(MESH_PATH);
        services.assets().request(MESH_PATH, AssetKind.MESH);
        services.assets().pump();

        Scene scene =
                new Scene("mesh")
                        .add(
                                new Node("demo")
                                        .add(new Transform3D(0f, 0f, 0f))
                                        .add(new MeshInstance3D(MESH_PATH)));
        EmptyRenderGame game = new EmptyRenderGame(scene);
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();
        io.github.worldsmiths.core.d3.Camera constructCamera = services.worldCamera();
        io.github.worldsmiths.core.d3.Environment constructEnv = services.worldEnvironment();
        services.d3().clear();

        host.updateAndRender(0.016f);

        assertSame(constructCamera, services.worldCamera(), "no scene camera keeps the default bag camera");
        assertSame(
                constructEnv,
                services.worldEnvironment(),
                "no scene environment keeps the default bag lights");
        FakeD3.Command begin = findKind(services.d3().commands(), FakeD3.Command.Kind.BATCH_BEGIN);
        assertSame(services.worldCamera(), begin.camera);
        assertTrue(host.lastRetainedMeshDrawCount() >= 1, "mesh still draws with the default lit seat");
    }

    private static FakeD3.Command findKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }

    private static FakeD3.Command lastKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        FakeD3.Command found = null;
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                found = command;
            }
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
