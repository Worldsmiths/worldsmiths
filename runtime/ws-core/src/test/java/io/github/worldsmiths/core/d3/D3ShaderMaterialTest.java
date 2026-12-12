package io.github.worldsmiths.core.d3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeFiles;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Fake-only ShaderMaterial seam (custom author shaders T1). */
final class D3ShaderMaterialTest {

    private static final String VERT =
            "attribute vec3 a_position;\nuniform float u_pulse;\nvoid main() { gl_Position = vec4(a_position, 1.0); }\n";
    private static final String FRAG =
            "#ifdef GL_ES\nprecision mediump float;\n#endif\nuniform vec4 u_tint;\nvoid main() { gl_FragColor = u_tint; }\n";

    private static FakeD3 wiredD3(FakeFiles files) {
        return new FakeD3(null, null, files);
    }

    private static void seedShaderPair(FakeFiles files) {
        files.putInternal("shaders/demo.vert", VERT);
        files.putInternal("shaders/demo.frag", FRAG);
    }

    @Test
    void createShaderMaterialRecordsPathsAndMaterialId() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);

        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");

        assertTrue(mat instanceof FakeD3.FakeShaderMaterial);
        List<FakeD3.Command> commands = d3.commands();
        assertEquals(1, commands.size());
        FakeD3.Command cmd = commands.get(0);
        assertEquals(FakeD3.Command.Kind.CREATE_SHADER_MATERIAL, cmd.kind);
        assertEquals("shaders/demo.vert", cmd.path);
        assertEquals("shaders/demo.frag", cmd.fragPath);
        assertEquals(0, cmd.i0);
    }

    @Test
    void createShaderMaterialWithoutFilesWiredThrowsEngineException() {
        FakeD3 d3 = new FakeD3();
        assertThrows(
                EngineException.class,
                () -> d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag"));
        assertTrue(d3.commands().isEmpty());
    }

    @Test
    void createShaderMaterialMissingFragmentPathThrowsAndRecordsNothing() {
        FakeFiles files = new FakeFiles();
        files.putInternal("shaders/demo.vert", VERT);
        FakeD3 d3 = wiredD3(files);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> d3.createShaderMaterial("shaders/demo.vert", "shaders/missing.frag"));
        assertTrue(thrown.getMessage().contains("shaders/missing.frag"));
        assertTrue(d3.commands().isEmpty());
    }

    @Test
    void setMaterialNullOrWrongFactoryThrowsEngineException() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        Model model = d3.createModelBuilder().createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f);
        ModelInstance instance = d3.createInstance(model);
        int commandsBefore = d3.commands().size();

        assertThrows(EngineException.class, () -> instance.setMaterial(null));
        assertThrows(EngineException.class, () -> instance.setMaterial(new ForeignShaderMaterial()));
        assertEquals(commandsBefore, d3.commands().size());
    }

    @Test
    void setUniformWithWrongTypeThrowsEngineException() {
        FakeFiles files = new FakeFiles();
        files.putInternal("shaders/demo.vert", VERT);
        files.putInternal(
                "shaders/demo.frag",
                "#ifdef GL_ES\nprecision mediump float;\n#endif\nuniform vec4 u_tint;\nvoid main() { gl_FragColor = u_tint; }\n");
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");

        assertThrows(EngineException.class, () -> mat.setFloat("u_tint", 1f));
    }

    @Test
    void setMaterialThrowsWhenMeshMissingShaderVertexAttribute() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        Model model = d3.createTestModel(Collections.<String>emptySet());
        ModelInstance instance = d3.createInstance(model);
        int commandsBefore = d3.commands().size();

        EngineException thrown =
                assertThrows(EngineException.class, () -> instance.setMaterial(mat));
        assertTrue(thrown.getMessage().contains("a_position"));
        assertEquals(commandsBefore, d3.commands().size());
    }

    @Test
    void createShaderMaterialMissingVertexPathThrowsAndRecordsNothing() {
        FakeFiles files = new FakeFiles();
        files.putInternal("shaders/demo.frag", FRAG);
        FakeD3 d3 = wiredD3(files);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> d3.createShaderMaterial("shaders/missing.vert", "shaders/demo.frag"));
        assertTrue(thrown.getMessage().contains("shaders/missing.vert"));
        assertTrue(d3.commands().isEmpty());
    }

    @Test
    void forceShaderCompileFailureThrowsAndRecordsNothing() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        d3.forceShaderCompileFailure(true);

        assertThrows(
                EngineException.class,
                () -> d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag"));
        assertTrue(d3.commands().isEmpty());
    }

    @Test
    void setUniformFloatRecordsCommand() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        d3.clear();
        mat.setFloat("u_pulse", 0.5f);

        assertEquals(1, d3.commands().size());
        FakeD3.Command cmd = d3.commands().get(0);
        assertEquals(FakeD3.Command.Kind.SET_UNIFORM_FLOAT, cmd.kind);
        assertEquals("u_pulse", cmd.uniformName);
        assertEquals(0.5f, cmd.x, 1e-6f);
    }

    @Test
    void setUniformOnUnknownNameThrowsEngineException() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");

        assertThrows(EngineException.class, () -> mat.setFloat("u_missing", 1f));
        assertEquals(1, d3.commands().size());
    }

    @Test
    void setMaterialRecordsBindDistinctFromAlbedo() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        Model model = d3.createModelBuilder().createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f);
        ModelInstance instance = d3.createInstance(model);
        mat.setFloat("u_pulse", 1f);
        instance.setMaterial(mat);

        List<FakeD3.Command> commands = d3.commands();
        assertTrue(
                commands.stream().anyMatch(c -> c.kind == FakeD3.Command.Kind.SET_UNIFORM_FLOAT));
        assertTrue(commands.stream().anyMatch(c -> c.kind == FakeD3.Command.Kind.SET_MATERIAL));
        assertTrue(commands.stream().noneMatch(c -> c.kind == FakeD3.Command.Kind.SET_ALBEDO));
    }

    @Test
    void setAlbedoThrowsWhenShaderMaterialBound() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        Model model = d3.createModelBuilder().createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f);
        ModelInstance instance = d3.createInstance(model);
        instance.setMaterial(mat);
        int commandsBefore = d3.commands().size();

        assertThrows(EngineException.class, () -> instance.setAlbedo(1f, 0f, 0f, 1f));
        assertEquals(commandsBefore, d3.commands().size());
    }

    @Test
    void setAlbedoMapAndEmissiveThrowWhenShaderMaterialBound() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        Model model = d3.createModelBuilder().createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f);
        ModelInstance instance = d3.createInstance(model);
        instance.setMaterial(mat);

        assertThrows(EngineException.class, () -> instance.setAlbedoMap("any.png"));
        assertThrows(EngineException.class, () -> instance.setEmissive(1f, 1f, 1f, 1f));
    }

    @Test
    void setAlbedoStillWorksWhenNoShaderMaterialBound() {
        FakeD3 d3 = new FakeD3();
        Model model = d3.createModelBuilder().createBox(1f, 1f, 1f, 1f, 1f, 1f, 1f);
        ModelInstance instance = d3.createInstance(model);
        instance.setAlbedo(0.2f, 0.3f, 0.4f, 1f);

        assertEquals(
                FakeD3.Command.Kind.SET_ALBEDO, d3.commands().get(d3.commands().size() - 1).kind);
    }

    @Test
    void disposeRecordsShaderMaterialDispose() {
        FakeFiles files = new FakeFiles();
        seedShaderPair(files);
        FakeD3 d3 = wiredD3(files);
        ShaderMaterial mat = d3.createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        d3.clear();
        mat.dispose();

        assertEquals(1, d3.commands().size());
        assertEquals(FakeD3.Command.Kind.SHADER_MATERIAL_DISPOSE, d3.commands().get(0).kind);
    }

    @Test
    void fakeEngineServicesWiresFilesForCreate() {
        FakeEngineServices services = new FakeEngineServices();
        seedShaderPair(services.files());
        ShaderMaterial mat =
                services.d3().createShaderMaterial("shaders/demo.vert", "shaders/demo.frag");
        assertTrue(mat != null);
        assertTrue(
                services.d3().commands().stream()
                        .anyMatch(c -> c.kind == FakeD3.Command.Kind.CREATE_SHADER_MATERIAL));
    }

    private static final class ForeignShaderMaterial implements ShaderMaterial {
        @Override
        public void setFloat(String name, float value) {}

        @Override
        public void setVec2(String name, float x, float y) {}

        @Override
        public void setVec3(String name, float x, float y, float z) {}

        @Override
        public void setVec4(String name, float x, float y, float z, float w) {}

        @Override
        public void setInt(String name, int value) {}

        @Override
        public void setTexture(String uniformName, String texturePath) {}

        @Override
        public void dispose() {}
    }
}