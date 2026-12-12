package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.g3d.Renderable;
import com.badlogic.gdx.graphics.g3d.Shader;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.utils.BaseShaderProvider;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.worldsmiths.core.EngineException;

/** Selects {@link WsAuthorMeshShader} when author material is bound; otherwise {@link DefaultShader}. */
final class WsShaderProvider extends BaseShaderProvider {

    @Override
    public Shader getShader(Renderable renderable) {
        try {
            return super.getShader(renderable);
        } catch (GdxRuntimeException e) {
            throw new EngineException("Unable to provide shader for renderable", e);
        }
    }

    @Override
    protected Shader createShader(Renderable renderable) {
        GdxShaderMaterial author = AuthorShaderMaterialAttribute.from(renderable.material);
        if (author != null) {
            return new WsAuthorMeshShader(author, renderable);
        }
        try {
            return new DefaultShader(renderable);
        } catch (GdxRuntimeException e) {
            throw new EngineException("Default shader create failed", e);
        }
    }
}