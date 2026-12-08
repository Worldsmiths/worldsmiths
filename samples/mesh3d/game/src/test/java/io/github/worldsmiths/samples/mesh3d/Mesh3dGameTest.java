package io.github.worldsmiths.samples.mesh3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.d3.FakeD3;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless mesh path: FakeAssets MESH seed + pump → bind → draw + albedo map swap via {@link
 * FakeD3}.
 */
class Mesh3dGameTest {

    @Test
    void createPumpUpdateBindRenderRecordsMeshDrawAndAlbedoMapSwap() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.assets().putMesh(Mesh3dGame.DEMO_GLTF_PATH);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_A);
        services.textures().putTexture(Mesh3dGame.ALBEDO_MAP_B);

        Mesh3dGame game = new Mesh3dGame();
        game.create(services);

        assertNotNull(services.scenes().current());
        assertEquals(LoadState.QUEUED, game.meshLoadHandle().state());

        List<io.github.worldsmiths.core.FakeAssets.Command> assetCommands =
                services.assets().commands();
        assertTrue(
                containsAssetRequest(assetCommands, Mesh3dGame.DEMO_GLTF_PATH, AssetKind.MESH));

        services.assets().pump();
        game.update(0f);

        assertEquals(LoadState.COMPLETE, game.meshLoadHandle().state());
        assertTrue(game.isMeshBound(), "expected bind after COMPLETE pump");

        FakeD3 d3 = services.d3();
        assertTrue(
                containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED),
                "bind should record CREATE_MODEL_FROM_LOADED");
        assertTrue(
                containsAlbedoMapPath(d3.commands(), Mesh3dGame.ALBEDO_MAP_A),
                "bind should record SET_ALBEDO_MAP for map A");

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
                "map swap should record SET_ALBEDO_MAP for map B (not tint-only)");

        game.dispose();
        assertTrue(d3.batchDisposed());
        assertTrue(d3.modelsDisposed());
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
