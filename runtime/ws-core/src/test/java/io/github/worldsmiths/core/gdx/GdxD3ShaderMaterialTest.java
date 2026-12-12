package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.Material;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.AuthorShaderMeshAttributes;
import io.github.worldsmiths.core.d3.ShaderMaterial;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
import io.github.worldsmiths.core.d3.ShaderVertexAttributeCatalog;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Headless GDX ShaderMaterial bind / stock coexistence (no Application / GL). */
class GdxD3ShaderMaterialTest {

    @TempDir File tempDir;

    private static final String MIN_VERT =
            "attribute vec3 a_position;\n"
                    + "uniform mat4 u_projViewTrans;\n"
                    + "uniform mat4 u_worldTrans;\n"
                    + "void main() { gl_Position = u_projViewTrans * u_worldTrans * vec4(a_position, 1.0); }\n";
    private static final String MIN_FRAG =
            "void main() { gl_FragColor = vec4(1.0); }\n";

    @Test
    void setMaterialStampsAuthorAttributeOnDelegateMaterials() throws Exception {
        ShaderMaterial mat = bindTestShaderMaterial();
        assertNotNull(mat);
        com.badlogic.gdx.graphics.g3d.ModelInstance delegate =
                new com.badlogic.gdx.graphics.g3d.ModelInstance(new Model());
        delegate.materials.add(new Material());
        GdxModelInstance instance =
                new GdxModelInstance(delegate, null, AuthorShaderMeshAttributes.STOCK_PRIMITIVE_MESH);

        instance.setMaterial(mat);

        AuthorShaderMaterialAttribute attribute =
                (AuthorShaderMaterialAttribute)
                        delegate.materials.get(0).get(AuthorShaderMaterialAttribute.Type);
        assertNotNull(attribute);
        assertSame(mat, attribute.material);
    }

    @Test
    void stockAlbedoThrowsWhileShaderMaterialBound() throws Exception {
        ShaderMaterial mat = bindTestShaderMaterial();
        com.badlogic.gdx.graphics.g3d.ModelInstance delegate =
                new com.badlogic.gdx.graphics.g3d.ModelInstance(new Model());
        GdxModelInstance instance =
                new GdxModelInstance(delegate, null, AuthorShaderMeshAttributes.STOCK_PRIMITIVE_MESH);
        instance.setMaterial(mat);

        assertThrows(EngineException.class, () -> instance.setAlbedo(1f, 0f, 0f, 1f));
        assertThrows(EngineException.class, () -> instance.setEmissive(1f, 0f, 0f, 1f));
    }

    @Test
    void setMaterialNullOrWrongFactoryThrowsEngineException() throws Exception {
        GdxModelInstance instance =
                new GdxModelInstance(
                        new com.badlogic.gdx.graphics.g3d.ModelInstance(new Model()),
                        null,
                        AuthorShaderMeshAttributes.STOCK_PRIMITIVE_MESH);
        assertThrows(EngineException.class, () -> instance.setMaterial(null));

        ShaderMaterial foreign =
                new FakeD3ForeignShaderMaterial(
                        GdxShaderMaterial.bindTestMaterial(
                                ShaderUniformCatalog.parse(MIN_VERT, MIN_FRAG),
                                ShaderVertexAttributeCatalog.parse(MIN_VERT)));
        assertThrows(EngineException.class, () -> instance.setMaterial(foreign));
    }

    @Test
    void setMaterialThrowsWhenMeshLacksShaderVertexAttribute() throws Exception {
        ShaderMaterial mat = bindTestShaderMaterial();
        com.badlogic.gdx.graphics.g3d.ModelInstance delegate =
                new com.badlogic.gdx.graphics.g3d.ModelInstance(new Model());
        GdxModelInstance instance = new GdxModelInstance(delegate, null);

        assertThrows(EngineException.class, () -> instance.setMaterial(mat));
    }

    @Test
    void createShaderMaterialMissingFragmentPathThrows() throws Exception {
        File shaderDir = new File(tempDir, "shaders");
        assertTrue(shaderDir.mkdirs());
        Files.write(
                new File(shaderDir, "only.vert").toPath(),
                MIN_VERT.getBytes(StandardCharsets.UTF_8));
        GdxFiles files =
                new GdxFiles(
                        path -> new com.badlogic.gdx.files.FileHandle(new File(tempDir, path)));
        GdxD3 d3 = new GdxD3(null, null, null, files);
        assertThrows(
                EngineException.class,
                () -> d3.createShaderMaterial("shaders/only.vert", "shaders/missing.frag"));
    }

    @Test
    void modelBatchFactoryWiresWsShaderProvider() {
        assertNotNull(GdxD3.newShaderProvider());
        assertSame(WsShaderProvider.class, GdxD3.newShaderProvider().getClass());
    }

    private GdxShaderMaterial bindTestShaderMaterial() throws Exception {
        File shaderDir = new File(tempDir, "shaders");
        assertTrue(shaderDir.mkdirs());
        Files.write(
                new File(shaderDir, "test.vert").toPath(),
                MIN_VERT.getBytes(StandardCharsets.UTF_8));
        Files.write(
                new File(shaderDir, "test.frag").toPath(),
                MIN_FRAG.getBytes(StandardCharsets.UTF_8));
        GdxFiles files =
                new GdxFiles(
                        path -> new FileHandle(new File(tempDir, path)));
        String vert = files.readString("shaders/test.vert");
        String frag = files.readString("shaders/test.frag");
        return GdxShaderMaterial.bindTestMaterial(
                ShaderUniformCatalog.parse(vert, frag), ShaderVertexAttributeCatalog.parse(vert));
    }

  /** Foreign {@link ShaderMaterial} impl for wrong-factory bind tests. */
    private static final class FakeD3ForeignShaderMaterial implements ShaderMaterial {
        private final GdxShaderMaterial inner;

        FakeD3ForeignShaderMaterial(GdxShaderMaterial inner) {
            this.inner = inner;
        }

        @Override
        public void setFloat(String name, float value) {
            inner.setFloat(name, value);
        }

        @Override
        public void setVec2(String name, float x, float y) {
            inner.setVec2(name, x, y);
        }

        @Override
        public void setVec3(String name, float x, float y, float z) {
            inner.setVec3(name, x, y, z);
        }

        @Override
        public void setVec4(String name, float x, float y, float z, float w) {
            inner.setVec4(name, x, y, z, w);
        }

        @Override
        public void setInt(String name, int value) {
            inner.setInt(name, value);
        }

        @Override
        public void setTexture(String uniformName, String texturePath) {
            inner.setTexture(uniformName, texturePath);
        }

        @Override
        public void dispose() {
            inner.dispose();
        }
    }
}