package io.github.worldsmiths.samples.particlesscene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Emitter2D;
import io.github.worldsmiths.core.Emitter3D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless scene-load → bag binder → Fake frame: packaged WORLD Emitter2D + Emitter3D without author
 * {@code createEmitter*}; SET_POSITION before UPDATE; DRAW_WORLD + DRAW_3D; unload disposes
 * scene-owned emitters.
 */
class ParticlesSceneGameTest {

    @Test
    void loadRunFrameCreatesBothPassesDrawsThenUnloadDisposesSceneOwned() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.files().putInternal(ParticlesSceneGame.SCENE_PATH, packagedSceneJson());
        services.textures().putTexture(ParticlesSceneGame.SPARK_TEXTURE);

        ParticlesSceneGame game = new ParticlesSceneGame();
        game.create(services);

        Scene current = services.scenes().current();
        assertNotNull(current);
        assertEquals("particles-scene", current.name);
        assertNotNull(findComponent(current, Emitter2D.class), "scene must carry Emitter2D");
        assertNotNull(findComponent(current, Emitter3D.class), "scene must carry Emitter3D");

        FakeParticles particles = services.particles();
        particles.clear();
        FakePipeline pipeline = services.pipeline();
        pipeline.clear();
        pipeline.runFrame(game, 1f / 60f);

        List<FakeParticles.Command> frame = particles.commands();
        assertTrue(
                containsKind(frame, FakeParticles.Command.Kind.CREATE_EMITTER_2D),
                "binder should CREATE_EMITTER_2D: " + frame);
        assertTrue(
                containsKind(frame, FakeParticles.Command.Kind.CREATE_EMITTER_3D),
                "binder should CREATE_EMITTER_3D: " + frame);
        assertTrue(
                countKind(frame, FakeParticles.Command.Kind.EMIT) >= 2,
                "both emitters should EMIT: " + frame);

        FakeParticles.Command create2d =
                findKind(frame, FakeParticles.Command.Kind.CREATE_EMITTER_2D);
        assertEquals(ParticlePass.WORLD, create2d.pass);
        FakeParticles.Command create3d =
                findKind(frame, FakeParticles.Command.Kind.CREATE_EMITTER_3D);
        assertEquals(ParticlePass.WORLD, create3d.pass);

        int setPosIndex = indexOf(frame, FakeParticles.Command.Kind.SET_POSITION, 0);
        int updateIndex = indexOf(frame, FakeParticles.Command.Kind.UPDATE, 0);
        assertTrue(setPosIndex >= 0, "expected SET_POSITION from binder sync: " + frame);
        assertTrue(updateIndex >= 0, "expected UPDATE from particles tick: " + frame);
        assertTrue(
                setPosIndex < updateIndex,
                "SET_POSITION index " + setPosIndex + " must precede UPDATE " + updateIndex
                        + ": " + frame);

        int drawWorld = indexOf(frame, FakeParticles.Command.Kind.DRAW_WORLD, 0);
        int draw3d = indexOf(frame, FakeParticles.Command.Kind.DRAW_3D, 0);
        assertTrue(drawWorld >= 0, "expected DRAW_WORLD for WORLD Emitter2D: " + frame);
        assertTrue(draw3d >= 0, "expected DRAW_3D for WORLD Emitter3D: " + frame);
        assertEquals(ParticlePass.WORLD, frame.get(drawWorld).pass);
        assertEquals(ParticlePass.WORLD, frame.get(draw3d).pass);

        particles.clear();
        services.scenes().unload();
        List<FakeParticles.Command> afterUnload = particles.commands();
        assertTrue(
                containsKind(afterUnload, FakeParticles.Command.Kind.DIE),
                "unload should DIE scene-owned emitters: " + afterUnload);
        assertTrue(
                containsKind(afterUnload, FakeParticles.Command.Kind.DISPOSE),
                "unload should DISPOSE scene-owned emitters: " + afterUnload);
        assertTrue(
                countKind(afterUnload, FakeParticles.Command.Kind.DISPOSE) >= 2,
                "both scene-owned emitters should DISPOSE: " + afterUnload);
    }

    @Test
    void sceneReplaceDisposesPreviousSceneOwnedEmitters() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        String json = packagedSceneJson();
        services.files().putInternal(ParticlesSceneGame.SCENE_PATH, json);
        services.textures().putTexture(ParticlesSceneGame.SPARK_TEXTURE);

        ParticlesSceneGame game = new ParticlesSceneGame();
        game.create(services);
        services.pipeline().runFrame(game, 1f / 60f);

        FakeParticles particles = services.particles();
        particles.clear();
        services.scenes().load(ParticlesSceneGame.SCENE_PATH);

        List<FakeParticles.Command> afterReplace = particles.commands();
        assertTrue(
                containsKind(afterReplace, FakeParticles.Command.Kind.DIE)
                        || containsKind(afterReplace, FakeParticles.Command.Kind.DISPOSE),
                "replace should dispose prior scene-owned emitters: " + afterReplace);
        assertTrue(
                countKind(afterReplace, FakeParticles.Command.Kind.DISPOSE) >= 2,
                "both prior scene-owned emitters should DISPOSE on replace: " + afterReplace);
    }

    private static String packagedSceneJson() throws IOException {
        Path scene =
                Paths.get("..", "assets", "scenes", "particles-scene.json")
                        .toAbsolutePath()
                        .normalize();
        assertTrue(Files.isRegularFile(scene), "missing packaged scene " + scene);
        return new String(Files.readAllBytes(scene), StandardCharsets.UTF_8);
    }

    private static <T> T findComponent(Scene scene, Class<T> type) {
        for (Node node : scene.nodes) {
            T component = node.get(type);
            if (component != null) {
                return component;
            }
        }
        return null;
    }

    private static boolean containsKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        return indexOf(commands, kind, 0) >= 0;
    }

    private static int indexOf(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind, int from) {
        for (int i = Math.max(0, from); i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static FakeParticles.Command findKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        int index = indexOf(commands, kind, 0);
        if (index < 0) {
            throw new AssertionError("missing command kind " + kind);
        }
        return commands.get(index);
    }

    private static int countKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        int count = 0;
        for (FakeParticles.Command command : commands) {
            if (command.kind == kind) {
                count++;
            }
        }
        return count;
    }
}
