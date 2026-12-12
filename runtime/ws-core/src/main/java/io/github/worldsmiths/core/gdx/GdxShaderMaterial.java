package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ShaderMaterial;
import io.github.worldsmiths.core.d3.ShaderUniformCatalog;
import io.github.worldsmiths.core.d3.ShaderVertexAttributeCatalog;
import java.util.HashMap;
import java.util.Map;

/** GDX-backed {@link ShaderMaterial}. Owns the compiled {@link ShaderProgram}. */
final class GdxShaderMaterial implements ShaderMaterial {
    private final ShaderProgram program;
    private final ShaderUniformCatalog catalog;
    private final ShaderVertexAttributeCatalog vertexAttributes;
    private final GdxTextures textures;
    private final Map<String, Float> floats = new HashMap<String, Float>();
    private final Map<String, float[]> vectors = new HashMap<String, float[]>();
    private final Map<String, Integer> ints = new HashMap<String, Integer>();
    private final Map<String, String> texturePaths = new HashMap<String, String>();
    private boolean disposed;

    GdxShaderMaterial(
            ShaderProgram program,
            ShaderUniformCatalog catalog,
            ShaderVertexAttributeCatalog vertexAttributes,
            GdxTextures textures) {
        this.program = program;
        this.catalog = catalog;
        this.vertexAttributes = vertexAttributes;
        this.textures = textures;
    }

    /**
     * Headless bind/coexistence tests only — no GPU program. Production must use {@link
     * GdxD3#createShaderMaterial}.
     */
    static GdxShaderMaterial bindTestMaterial(
            ShaderUniformCatalog catalog, ShaderVertexAttributeCatalog vertexAttributes) {
        return new GdxShaderMaterial(null, catalog, vertexAttributes, null);
    }

    ShaderVertexAttributeCatalog vertexAttributes() {
        return vertexAttributes;
    }

    ShaderProgram program() {
        ensureActive();
        if (program == null) {
            throw new EngineException("Shader program is not available");
        }
        return program;
    }

    /** May be null for headless bind tests; {@link #program()} is required at draw time. */
    ShaderProgram boundProgram() {
        ensureActive();
        return program;
    }

    ShaderUniformCatalog catalog() {
        return catalog;
    }

    @Override
    public void setFloat(String name, float value) {
        ensureActive();
        catalog.require(name, ShaderUniformCatalog.Type.FLOAT);
        floats.put(name, value);
    }

    @Override
    public void setVec2(String name, float x, float y) {
        ensureActive();
        catalog.require(name, ShaderUniformCatalog.Type.VEC2);
        vectors.put(name, new float[] {x, y});
    }

    @Override
    public void setVec3(String name, float x, float y, float z) {
        ensureActive();
        catalog.require(name, ShaderUniformCatalog.Type.VEC3);
        vectors.put(name, new float[] {x, y, z});
    }

    @Override
    public void setVec4(String name, float x, float y, float z, float w) {
        ensureActive();
        catalog.require(name, ShaderUniformCatalog.Type.VEC4);
        vectors.put(name, new float[] {x, y, z, w});
    }

    @Override
    public void setInt(String name, int value) {
        ensureActive();
        catalog.require(name, ShaderUniformCatalog.Type.INT);
        ints.put(name, value);
    }

    @Override
    public void setTexture(String uniformName, String texturePath) {
        ensureActive();
        catalog.require(uniformName, ShaderUniformCatalog.Type.SAMPLER2D);
        if (texturePath == null || texturePath.trim().isEmpty()) {
            throw new EngineException("Cannot set texture uniform: path is null or blank");
        }
        if (textures == null) {
            throw new EngineException("Cannot set texture uniform: textures not wired");
        }
        textures.require(texturePath);
        texturePaths.put(uniformName, texturePath);
    }

    void uploadUniform(WsAuthorMeshShader shader, int uniformId, String name, ShaderUniformCatalog.Type type) {
        if (!shader.has(uniformId)) {
            return;
        }
        switch (type) {
            case FLOAT:
                if (floats.containsKey(name)) {
                    shader.set(uniformId, floats.get(name).floatValue());
                }
                break;
            case INT:
                if (ints.containsKey(name)) {
                    shader.set(uniformId, ints.get(name).intValue());
                }
                break;
            case VEC2:
                applyVector(shader, uniformId, name, 2);
                break;
            case VEC3:
                applyVector(shader, uniformId, name, 3);
                break;
            case VEC4:
                applyVector(shader, uniformId, name, 4);
                break;
            case SAMPLER2D:
                applyTexture(shader, uniformId, name);
                break;
            default:
                break;
        }
    }

    private void applyVector(WsAuthorMeshShader shader, int uniformId, String name, int components) {
        float[] v = vectors.get(name);
        if (v == null) {
            return;
        }
        if (components == 2) {
            shader.set(uniformId, v[0], v[1]);
        } else if (components == 3) {
            shader.set(uniformId, v[0], v[1], v[2]);
        } else if (components == 4) {
            shader.set(uniformId, v[0], v[1], v[2], v[3]);
        }
    }

    private void applyTexture(WsAuthorMeshShader shader, int uniformId, String name) {
        String path = texturePaths.get(name);
        if (path == null || textures == null) {
            return;
        }
        Texture texture = textures.require(path);
        shader.set(uniformId, texture);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (program != null) {
            program.dispose();
        }
    }

    private void ensureActive() {
        if (disposed) {
            throw new EngineException("ShaderMaterial has been disposed");
        }
    }
}