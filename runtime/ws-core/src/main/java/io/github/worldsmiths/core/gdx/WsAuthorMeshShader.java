package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.Shader;
import com.badlogic.gdx.graphics.g3d.shaders.BaseShader;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
import java.util.HashMap;
import java.util.Map;

/** Per-program g3d shader with stock matrix setters and author uniform upload. */
final class WsAuthorMeshShader extends BaseShader {
    private final GdxShaderMaterial authorMaterial;
    private final Map<String, Integer> authorUniformIds = new HashMap<String, Integer>();
    private Renderable initRenderable;

    WsAuthorMeshShader(GdxShaderMaterial authorMaterial, Renderable renderable) {
        this.authorMaterial = authorMaterial;
        this.initRenderable = renderable;
        program = authorMaterial.boundProgram();

        register(DefaultShader.Inputs.projViewTrans, DefaultShader.Setters.projViewTrans);
        register(DefaultShader.Inputs.viewTrans, DefaultShader.Setters.viewTrans);
        register(DefaultShader.Inputs.projTrans, DefaultShader.Setters.projTrans);
        register(DefaultShader.Inputs.cameraPosition, DefaultShader.Setters.cameraPosition);
        register(DefaultShader.Inputs.worldTrans, DefaultShader.Setters.worldTrans);
        register(DefaultShader.Inputs.normalMatrix, DefaultShader.Setters.normalMatrix);
        register(DefaultShader.Inputs.viewWorldTrans, DefaultShader.Setters.viewWorldTrans);
        register(DefaultShader.Inputs.projViewWorldTrans, DefaultShader.Setters.projViewWorldTrans);

        ShaderUniformCatalog catalog = authorMaterial.catalog();
        for (String name : catalog.uniformNames()) {
            ShaderUniformCatalog.Type type = catalog.typeOf(name);
            final int uniformId = register(name, new LocalSetter() {
                @Override
                public void set(
                        BaseShader shader,
                        int inputID,
                        Renderable renderable,
                        com.badlogic.gdx.graphics.g3d.Attributes combinedAttributes) {
                    authorMaterial.uploadUniform(
                            (WsAuthorMeshShader) shader, inputID, name, type);
                }
            });
            authorUniformIds.put(name, uniformId);
        }
    }

    @Override
    public void init() {
        try {
            Renderable renderable = initRenderable;
            initRenderable = null;
            ShaderProgram toInit = program;
            if (toInit == null && authorMaterial != null) {
                toInit = authorMaterial.program();
            }
            program = null;
            if (toInit == null) {
                throw new EngineException("Shader program is not available");
            }
            init(toInit, renderable);
        } catch (EngineException e) {
            throw e;
        } catch (GdxRuntimeException e) {
            throw new EngineException("Shader init failed", e);
        }
    }

    @Override
    public int compareTo(Shader other) {
        if (other instanceof WsAuthorMeshShader) {
            return authorMaterial == ((WsAuthorMeshShader) other).authorMaterial ? 0 : 1;
        }
        return 0;
    }

    @Override
    public boolean canRender(Renderable instance) {
        GdxShaderMaterial bound = AuthorShaderMaterialAttribute.from(instance.material);
        return bound != null && bound == authorMaterial;
    }

    @Override
    public void dispose() {
        super.dispose();
        authorUniformIds.clear();
    }
}