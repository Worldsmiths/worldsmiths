package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.math.Vector3;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.Set;

/** GDX-backed {@link ModelInstance}. Not part of the author-facing API. */
final class GdxModelInstance implements ModelInstance {
    final com.badlogic.gdx.graphics.g3d.ModelInstance delegate;
    private final GdxTextures textures;
    private GdxShaderMaterial boundShaderMaterial;
    /** Headless tests only; when set, skips GL mesh introspection. */
    private final Set<String> testMeshAttributeNames;

    GdxModelInstance(com.badlogic.gdx.graphics.g3d.ModelInstance delegate) {
        this(delegate, null);
    }

    GdxModelInstance(com.badlogic.gdx.graphics.g3d.ModelInstance delegate, GdxTextures textures) {
        this(delegate, textures, null);
    }

    GdxModelInstance(
            com.badlogic.gdx.graphics.g3d.ModelInstance delegate,
            GdxTextures textures,
            Set<String> testMeshAttributeNames) {
        this.delegate = delegate;
        this.textures = textures;
        this.testMeshAttributeNames = testMeshAttributeNames;
    }

    @Override
    public void setTranslation(float x, float y, float z) {
        delegate.transform.setToTranslation(x, y, z);
    }

    @Override
    public void setTranslationAndScaling(
            float x, float y, float z, float scaleX, float scaleY, float scaleZ) {
        delegate.transform.setToTranslationAndScaling(x, y, z, scaleX, scaleY, scaleZ);
    }

    @Override
    public void setTranslationRotationScaling(
            float tx,
            float ty,
            float tz,
            float eulerX,
            float eulerY,
            float eulerZ,
            float sx,
            float sy,
            float sz) {
        delegate.transform.idt();
        delegate.transform.translate(tx, ty, tz);
        delegate.transform.rotate(Vector3.X, eulerX);
        delegate.transform.rotate(Vector3.Y, eulerY);
        delegate.transform.rotate(Vector3.Z, eulerZ);
        delegate.transform.scale(sx, sy, sz);
    }

    @Override
    public void setAlbedo(float r, float g, float b, float a) {
        rejectStockMaterialWhenShaderBound();
        applyColorAttribute(ColorAttribute.Diffuse, r, g, b, a);
    }

    @Override
    public void setAlbedoMap(String path) {
        rejectStockMaterialWhenShaderBound();
        if (path == null || path.trim().isEmpty()) {
            throw new EngineException("Cannot set albedo map: path is null or blank");
        }
        if (textures == null) {
            throw new EngineException("Cannot set albedo map: textures not wired");
        }
        // Fail-closed: require throws on missing / unloadable / in-flight. Never dispose Texture.
        Texture texture = textures.require(path);
        for (Material material : delegate.materials) {
            if (material == null) {
                continue;
            }
            material.set(TextureAttribute.createDiffuse(texture));
        }
    }

    @Override
    public void setEmissive(float r, float g, float b, float a) {
        rejectStockMaterialWhenShaderBound();
        applyColorAttribute(ColorAttribute.Emissive, r, g, b, a);
    }

    @Override
    public void setMaterial(io.github.worldsmiths.core.d3.Material material) {
        if (material == null) {
            throw new EngineException("material must be non-null");
        }
        if (!(material instanceof GdxShaderMaterial)) {
            throw new EngineException("material must come from this D3 factory");
        }
        GdxShaderMaterial shaderMaterial = (GdxShaderMaterial) material;
        if (testMeshAttributeNames != null) {
            io.github.worldsmiths.core.d3.AuthorShaderMeshAttributes.requireMeshProvides(
                    shaderMaterial.vertexAttributes(), testMeshAttributeNames);
        } else {
            GdxAuthorShaderMeshAttributes.requireMeshProvides(
                    delegate, shaderMaterial.vertexAttributes());
        }
        boundShaderMaterial = shaderMaterial;
        AuthorShaderMaterialAttribute attribute =
                new AuthorShaderMaterialAttribute(shaderMaterial);
        for (Material gdxMaterial : delegate.materials) {
            if (gdxMaterial == null) {
                continue;
            }
            gdxMaterial.set(attribute);
        }
    }

    private void rejectStockMaterialWhenShaderBound() {
        if (boundShaderMaterial != null) {
            throw new EngineException(
                    "Cannot use stock material setters while a ShaderMaterial is bound");
        }
    }

    private void applyColorAttribute(long attribute, float r, float g, float b, float a) {
        Color color = new Color(r, g, b, a);
        for (Material material : delegate.materials) {
            if (material == null) {
                continue;
            }
            if (attribute == ColorAttribute.Diffuse) {
                material.set(ColorAttribute.createDiffuse(color));
            } else if (attribute == ColorAttribute.Emissive) {
                material.set(ColorAttribute.createEmissive(color));
            }
        }
    }
}
