package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.Model;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelBuilder;
import io.github.worldsmiths.core.d3.ModelInstance;
import io.github.worldsmiths.core.d3.OrthographicCamera;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.ShaderMaterial;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * GDX-backed {@link D3} factory. Not part of the author-facing API — backends assemble this via
 * {@link GdxEngineServices}. Authors own dispose of {@link Model} / {@link ModelBatch} they create;
 * this factory itself needs no dispose. Cameras share the bag {@link Viewport} for content-rect
 * pick.
 */
final class GdxD3 implements D3 {
    private final GdxMeshes meshes;
    private final Viewport viewport;
    private final GdxTextures textures;
    private final GdxFiles files;
    private final AuthorShaderCompile shaderCompile;

    GdxD3() {
        this(new GdxMeshes(), null, null, null);
    }

    GdxD3(GdxMeshes meshes) {
        this(meshes, null, null, null);
    }

    GdxD3(GdxMeshes meshes, Viewport viewport) {
        this(meshes, viewport, null, null);
    }

    GdxD3(GdxMeshes meshes, Viewport viewport, GdxTextures textures) {
        this(meshes, viewport, textures, null);
    }

    GdxD3(GdxMeshes meshes, Viewport viewport, GdxTextures textures, GdxFiles files) {
        this(
                meshes,
                viewport,
                textures,
                files,
                files != null ? new AuthorShaderCompile(files) : null);
    }

    GdxD3(
            GdxMeshes meshes,
            Viewport viewport,
            GdxTextures textures,
            GdxFiles files,
            AuthorShaderCompile shaderCompile) {
        this.meshes = meshes;
        this.viewport = viewport;
        this.textures = textures;
        this.files = files;
        this.shaderCompile = shaderCompile;
    }

    @Override
    public PerspectiveCamera createPerspectiveCamera(
            float fieldOfViewY, float viewportWidth, float viewportHeight) {
        return new GdxPerspectiveCamera(
                new com.badlogic.gdx.graphics.PerspectiveCamera(
                        fieldOfViewY, viewportWidth, viewportHeight),
                viewport);
    }

    @Override
    public OrthographicCamera createOrthographicCamera(float viewportWidth, float viewportHeight) {
        return new GdxOrthographicCamera(
                new com.badlogic.gdx.graphics.OrthographicCamera(viewportWidth, viewportHeight),
                viewport);
    }

    @Override
    public Environment createEnvironment() {
        return new GdxEnvironment(new com.badlogic.gdx.graphics.g3d.Environment());
    }

    @Override
    public ModelBuilder createModelBuilder() {
        return new GdxModelBuilder(new com.badlogic.gdx.graphics.g3d.utils.ModelBuilder());
    }

    @Override
    public ModelBatch createModelBatch() {
        return new GdxModelBatch(
                new com.badlogic.gdx.graphics.g3d.ModelBatch(newShaderProvider()));
    }

    static WsShaderProvider newShaderProvider() {
        return new WsShaderProvider();
    }

    @Override
    public ModelInstance createInstance(Model model) {
        if (!(model instanceof GdxModel)) {
            throw new IllegalArgumentException("model must come from this D3 factory");
        }
        return new GdxModelInstance(
                new com.badlogic.gdx.graphics.g3d.ModelInstance(((GdxModel) model).delegate),
                textures);
    }

    @Override
    public Model createModelFromLoaded(String path) {
        if (path == null || path.trim().isEmpty()) {
            throw new EngineException("Cannot bind mesh: path is null or blank");
        }
        if (!meshes.isMeshLoadedForBind(path)) {
            throw new EngineException("Cannot bind mesh before load COMPLETE: " + path);
        }
        com.badlogic.gdx.graphics.g3d.Model gdx = meshes.gdxModelForBind(path);
        if (gdx == null) {
            throw new EngineException("Cannot bind mesh before load COMPLETE: " + path);
        }
        return new GdxModel(gdx, false);
    }

    @Override
    public ShaderMaterial createShaderMaterial(String vertexPath, String fragmentPath) {
        if (shaderCompile == null) {
            throw new EngineException("Cannot create shader material: files not wired");
        }
        AuthorShaderCompile.Compiled compiled = shaderCompile.compileFromPaths(vertexPath, fragmentPath);
        return new GdxShaderMaterial(
                compiled.program, compiled.catalog, compiled.vertexAttributes, textures);
    }
}