package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.Material;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ShaderMaterial;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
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
        Model gdxModel = new Model();
        com.badlogic.gdx.graphics.g3d.ModelInstance delegate =
                new com.badlogic.gdx.graphics.g3d.ModelInstance(gdxModel);
        delegate.materials.add(new Material());
        GdxModelInstance instance = new GdxModelInstance(delegate, null);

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
        delegate.materials.add(new Material());
        GdxModelInstance instance = new GdxModelInstance(delegate, null);
        instance.setMaterial(mat);

        assertThrows(EngineException.class, () -> instance.setAlbedo(1f, 0f, 0f, 1f));
        assertThrows(EngineException.class, () -> instance.setEmissive(1f, 0f, 0f, 1f));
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
        return GdxShaderMaterial.bindTestMaterial(ShaderUniformCatalog.parse(vert, frag));
    }
}