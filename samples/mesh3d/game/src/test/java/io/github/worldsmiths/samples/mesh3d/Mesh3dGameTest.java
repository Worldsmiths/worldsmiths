package io.github.worldsmiths.samples.mesh3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeTextures;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.gdx.GdxEngineHost;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Headless scene-load → host retained 3D: packaged scene JSON + FakeAssets MESH pump → empty author
 * {@code render()} → host {@code updateAndRender} BATCH_* + albedo map swap via {@link
 * MeshInstance3D} fields (D11 inject recording drawers).
 */
class Mesh3dGameTest {

    @Test
    void emptyRenderHostFrameRecordsBatchAndAlbedoMapSwap() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.files().putInternal(Mesh3dGame.SCENE_PATH, packagedSceneJson());
        services.assets().putMesh(Mesh3dGame.DEMO_GLTF_PATH);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_A);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_B);

        Mesh3dGame game = new Mesh3dGame();
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();

        Scene current = services.scenes().current();
        assertNotNull(current);
        assertEquals("mesh3d", current.name);
        assertNotNull(findMeshComponent(current), "scene must carry MeshInstance3D");

        List<io.github.worldsmiths.core.FakeAssets.Command> assetCommands =
                services.assets().commands();
        assertTrue(
                containsAssetRequest(assetCommands, Mesh3dGame.DEMO_GLTF_PATH, AssetKind.MESH),
                "Scenes.load should request MESH for the scene mesh key");

        Set<String> preloaded = new HashSet<String>();
        for (FakeTextures.Command cmd : services.textures().commands()) {
            if (cmd.kind == FakeTextures.Command.Kind.PRELOAD) {
                preloaded.add(cmd.path);
            }
        }
        assertTrue(
                preloaded.contains(Mesh3dGame.ALBEDO_MAP_A),
                "Scenes.load should preload scene albedoMap A");

        assertEquals(
                LoadState.QUEUED,
                services.assets().request(Mesh3dGame.DEMO_GLTF_PATH, AssetKind.MESH).state(),
                "MESH must not be COMPLETE before pump");

        services.assets().pump();
        assertEquals(
                LoadState.COMPLETE,
                services.assets().request(Mesh3dGame.DEMO_GLTF_PATH, AssetKind.MESH).state(),
                "expected MESH COMPLETE after pump");

        FakeD3 d3 = services.d3();
        d3.clear();
        game.render();
        assertFalse(
                containsKind(d3.commands(), FakeD3.Command.Kind.BATCH_BEGIN),
                "author render() must stay empty of ModelBatch");
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.BATCH_RENDER));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.BATCH_END));

        d3.clear();
        host.updateAndRender(0.016f);

        List<FakeD3.Command> frame = d3.commands();
        assertTrue(
                containsKind(frame, FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED),
                "host retained sync should record CREATE_MODEL_FROM_LOADED");
        assertTrue(
                containsKind(frame, FakeD3.Command.Kind.CREATE_INSTANCE),
                "host retained sync should record CREATE_INSTANCE");
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_END));
        assertSame(
                services.worldCamera(),
                findKind(frame, FakeD3.Command.Kind.BATCH_BEGIN).camera,
                "BATCH_BEGIN must use bag worldCamera");
        FakeD3.Command sceneCam = lastKind(frame, FakeD3.Command.Kind.CAMERA_POSITION);
        assertEquals(0f, sceneCam.x, 1e-5f);
        assertEquals(0.8f, sceneCam.y, 1e-5f);
        assertEquals(2.2f, sceneCam.z, 1e-5f);
        FakeD3.Command sceneAmbient = lastKind(frame, FakeD3.Command.Kind.AMBIENT_LIGHT);
        assertEquals(0.55f, sceneAmbient.r, 1e-5f);
        assertEquals(0.55f, sceneAmbient.g, 1e-5f);
        assertEquals(0.6f, sceneAmbient.b, 1e-5f);
        assertTrue(
                containsAlbedoMapPath(frame, Mesh3dGame.ALBEDO_MAP_A),
                "host sync should record SET_ALBEDO_MAP for map A");
        assertTrue(host.lastRetainedMeshDrawCount() >= 1, "host should submit at least one mesh");
        assertTrue(
                host.lastRetainedMeshDrawCount() >= 2,
                "nested child mesh should draw at the composed parent pose");

        d3.clear();
        io.github.worldsmiths.core.d3.PerspectiveCamera override =
                d3.createPerspectiveCamera(40f, 640f, 480f);
        services.setWorldCamera(override);
        host.updateAndRender(2.1f);
        List<FakeD3.Command> swapFrame = d3.commands();
        assertTrue(containsKind(swapFrame, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(swapFrame, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(swapFrame, FakeD3.Command.Kind.BATCH_END));
        assertSame(
                services.worldCamera(),
                findKind(swapFrame, FakeD3.Command.Kind.BATCH_BEGIN).camera,
                "BATCH_BEGIN must use bag worldCamera after the scene camera reclaims the seat");
        assertTrue(
                containsAlbedoMapPath(swapFrame, Mesh3dGame.ALBEDO_MAP_B),
                "map swap via MeshInstance3D fields should record SET_ALBEDO_MAP for map B");

        services.scenes().unload();
        assertTrue(
                d3.modelsDisposed(),
                "scene unload should release bag binder Models (sample must not call release)");
        host.dispose();
        assertTrue(d3.batchDisposed(), "host SceneMeshRenderer should dispose engine ModelBatch");
    }

    private static String packagedSceneJson() throws IOException {
        Path scene = Paths.get("..", "assets", "scenes", "mesh3d.json").toAbsolutePath().normalize();
        assertTrue(Files.isRegularFile(scene), "missing packaged scene " + scene);
        return new String(Files.readAllBytes(scene), StandardCharsets.UTF_8);
    }

    private static MeshInstance3D findMeshComponent(Scene scene) {
        for (Node node : scene.nodes) {
            MeshInstance3D mesh = node.get(MeshInstance3D.class);
            if (mesh != null) {
                return mesh;
            }
        }
        return null;
    }

    private static boolean containsKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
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

    private static FakeD3.Command findKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }

    private static boolean containsAlbedoMapPath(List<FakeD3.Command> commands, String path) {
        for (FakeD3.Command command : commands) {
            if (command.kind == FakeD3.Command.Kind.SET_ALBEDO_MAP && path.equals(command.path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsAssetRequest(
            List<io.github.worldsmiths.core.FakeAssets.Command> commands,
            String path,
            AssetKind kind) {
        for (io.github.worldsmiths.core.FakeAssets.Command cmd : commands) {
            if (cmd.kind == io.github.worldsmiths.core.FakeAssets.Command.Kind.REQUEST
                    && path.equals(cmd.path)
                    && kind == cmd.assetKind) {
                return true;
            }
        }
        return false;
    }
}
