package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.Shader;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
import io.github.worldsmiths.core.d3.ShaderVertexAttributeCatalog;
import org.junit.jupiter.api.Test;

/** Asserts {@link WsShaderProvider} selects author mesh shaders (no silent Default fallback). */
class WsShaderProviderTest {

    private static final String MIN_VERT =
            "attribute vec3 a_position;\n"
                    + "uniform mat4 u_projViewTrans;\n"
                    + "uniform mat4 u_worldTrans;\n"
                    + "void main() { gl_Position = u_projViewTrans * u_worldTrans * vec4(a_position, 1.0); }\n";
    private static final String MIN_FRAG = "void main() { gl_FragColor = vec4(1.0); }\n";

    @Test
    void getShaderFailsClosedForAuthorMaterialWithoutGpuProgram() {
        GdxShaderMaterial author =
                GdxShaderMaterial.bindTestMaterial(
                        ShaderUniformCatalog.parse(MIN_VERT, MIN_FRAG),
                        ShaderVertexAttributeCatalog.parse(MIN_VERT));
        Material material = new Material();
        material.set(new AuthorShaderMaterialAttribute(author));

        Renderable renderable = new Renderable();
        renderable.material = material;

        WsShaderProvider provider = new WsShaderProvider();
        EngineException failure =
                assertThrows(EngineException.class, () -> provider.getShader(renderable));
        assertTrue(
                failure.getMessage().contains("Shader program"),
                "author path must fail closed instead of falling back to DefaultShader");
    }

    @Test
    void createShaderSelectsAuthorMeshShaderTypeWhenAttributePresent() {
        GdxShaderMaterial author =
                GdxShaderMaterial.bindTestMaterial(
                        ShaderUniformCatalog.parse(MIN_VERT, MIN_FRAG),
                        ShaderVertexAttributeCatalog.parse(MIN_VERT));
        Material material = new Material();
        material.set(new AuthorShaderMaterialAttribute(author));
        Renderable renderable = new Renderable();
        renderable.material = material;

        ExposingProvider provider = new ExposingProvider();
        Shader shader = provider.exposeCreateShader(renderable);

        assertNotNull(shader);
        assertInstanceOf(WsAuthorMeshShader.class, shader);
        assertTrue(!(shader instanceof DefaultShader));
    }

    private static final class ExposingProvider extends WsShaderProvider {
        Shader exposeCreateShader(Renderable renderable) {
            return createShader(renderable);
        }
    }
}