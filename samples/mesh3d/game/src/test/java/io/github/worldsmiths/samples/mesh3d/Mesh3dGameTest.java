package io.github.worldsmiths.samples.mesh3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeTextures;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.d3.FakeD3;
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
 * Headless scene-load → binder path: packaged scene JSON + FakeAssets MESH pump → binder CREATE_* →
 * ModelBatch draw + albedo map swap via {@link MeshInstance3D} fields.
 */
class Mesh3dGameTest {

    @Test
    void createLoadPumpSyncRenderRecordsBinderBindDrawAndAlbedoMapSwap() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.files().putInternal(Mesh3dGame.SCENE_PATH, packagedSceneJson());
        services.assets().putMesh(Mesh3dGame.DEMO_GLTF_PATH);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_A);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_B);

        Mesh3dGame game = new Mesh3dGame();
        game.create(services);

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

        assertFalse(game.isMeshBound(), "binder must not bind before MESH COMPLETE");

        services.assets().pump();
        game.update(0f);

        assertTrue(game.isMeshBound(), "expected binder bind after COMPLETE pump + sync");

        FakeD3 d3 = services.d3();
        assertTrue(
                containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED),
                "binder sync should record CREATE_MODEL_FROM_LOADED");
        assertTrue(
                containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE),
                "binder sync should record CREATE_INSTANCE");
        assertTrue(
                containsAlbedoMapPath(d3.commands(), Mesh3dGame.ALBEDO_MAP_A),
                "binder should record SET_ALBEDO_MAP for map A");

        d3.clear();
        game.render();
        game.update(2.1f);
        game.render();

        List<FakeD3.Command> frame = d3.commands();
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_END));
        assertTrue(
                containsAlbedoMapPath(frame, Mesh3dGame.ALBEDO_MAP_B),
                "map swap via MeshInstance3D fields should record SET_ALBEDO_MAP for map B");

        game.dispose();
        assertTrue(d3.batchDisposed());
        assertTrue(d3.modelsDisposed(), "binder.release should dispose binder-owned Models");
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
