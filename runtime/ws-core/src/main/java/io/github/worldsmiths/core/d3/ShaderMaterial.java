package io.github.worldsmiths.core.d3;

/**
 * Shareable custom shader material (U2 uniform surface). Created via {@link
 * D3#createShaderMaterial(String, String)}; bound with {@link ModelInstance#setMaterial(Material)}.
 * Uniform values are shared across every instance bound to the same material.
 */
public interface ShaderMaterial extends Material {

    void setFloat(String name, float value);

    void setVec2(String name, float x, float y);

    void setVec3(String name, float x, float y, float z);

    void setVec4(String name, float x, float y, float z, float w);

    void setInt(String name, int value);

    /**
     * Binds a texture uniform from a packaged internal path via the engine texture cache
     * (fail-closed like {@link ModelInstance#setAlbedoMap}).
     */
    void setTexture(String uniformName, String texturePath);
}