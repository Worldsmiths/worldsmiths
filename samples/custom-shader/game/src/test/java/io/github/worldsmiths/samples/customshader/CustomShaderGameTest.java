package io.github.worldsmiths.samples.customshader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeFiles;
import io.github.worldsmiths.core.d3.FakeD3;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Fake UAT: custom ShaderMaterial bind + pulse uniform, distinct from stock albedo-only path. */
class CustomShaderGameTest {

    @Test
    void createRenderAndUpdateRecordShaderBindAndPulseWithoutGl() throws IOException {
        FakeEngineServices services = seededServices();
        CustomShaderGame game = new CustomShaderGame();
        game.create(services);

        FakeD3 d3 = services.d3();
        List<FakeD3.Command> setup = d3.commands();
        assertTrue(containsKind(setup, FakeD3.Command.Kind.CREATE_SHADER_MATERIAL));
        assertTrue(containsKind(setup, FakeD3.Command.Kind.SET_MATERIAL));
        assertTrue(containsKind(setup, FakeD3.Command.Kind.SET_UNIFORM_VEC3));
        assertTrue(containsKind(setup, FakeD3.Command.Kind.CREATE_BATCH));
        assertTrue(containsKind(setup, FakeD3.Command.Kind.CREATE_SPHERE));
        assertFalse(
                setup.stream().anyMatch(c -> c.kind == FakeD3.Command.Kind.SET_ALBEDO),
                "stock albedo setters must stay on the non-shader sphere only");

        FakeD3.Command createShader =
                firstOfKind(setup, FakeD3.Command.Kind.CREATE_SHADER_MATERIAL);
        assertEquals(CustomShaderGame.SHADER_VERT_PATH, createShader.path);
        assertEquals(CustomShaderGame.SHADER_FRAG_PATH, createShader.fragPath);

        d3.clear();
        game.update(0.5f);
        assertTrue(
                containsUniformFloat(d3.commands(), CustomShaderGame.UNIFORM_PULSE),
                "pulse uniform updates each frame");

        d3.clear();
        game.render();
        List<FakeD3.Command> frame = d3.commands();
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_END));

        d3.clear();
        game.dispose();
        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.SHADER_MATERIAL_DISPOSE));
        assertTrue(d3.batchDisposed());
        assertTrue(d3.modelsDisposed());
    }

    private static FakeEngineServices seededServices() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        seedShaderAssets(services.files());
        return services;
    }

    private static void seedShaderAssets(FakeFiles files) throws IOException {
        Path assets = Paths.get(".").toAbsolutePath().normalize();
        String vert =
                new String(
                        Files.readAllBytes(assets.resolve(CustomShaderGame.SHADER_VERT_PATH)),
                        StandardCharsets.UTF_8);
        String frag =
                new String(
                        Files.readAllBytes(assets.resolve(CustomShaderGame.SHADER_FRAG_PATH)),
                        StandardCharsets.UTF_8);
        files.putInternal(CustomShaderGame.SHADER_VERT_PATH, vert);
        files.putInternal(CustomShaderGame.SHADER_FRAG_PATH, frag);
    }

    private static boolean containsKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static FakeD3.Command firstOfKind(
            List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing " + kind);
    }

    private static boolean containsUniformFloat(List<FakeD3.Command> commands, String name) {
        for (FakeD3.Command command : commands) {
            if (command.kind == FakeD3.Command.Kind.SET_UNIFORM_FLOAT
                    && name.equals(command.uniformName)) {
                return true;
            }
        }
        return false;
    }
}