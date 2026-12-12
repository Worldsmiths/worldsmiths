package io.github.worldsmiths.core.d3;

/**
 * Drawable placement of a {@link Model}. Transform is overwritten each call (not incremental). No
 * dispose.
 */
public interface ModelInstance {

    void setTranslation(float x, float y, float z);

    void setTranslationAndScaling(float x, float y, float z, float scaleX, float scaleY, float scaleZ);

    /**
     * Full overwrite of translation, euler rotation (degrees, X then Y then Z), and scale.
     */
    void setTranslationRotationScaling(
            float tx,
            float ty,
            float tz,
            float eulerX,
            float eulerY,
            float eulerZ,
            float sx,
            float sy,
            float sz);

    /** Instance-local albedo tint applied to all mesh parts (RGBA, 0–1). */
    void setAlbedo(float r, float g, float b, float a);

    /**
     * Rebinds the albedo (diffuse-slot) texture from a packaged internal path via the engine texture
     * cache. Fail-closed on blank, missing, unloadable, or async in-flight paths.
     */
    void setAlbedoMap(String path);

    /** Instance-local emissive tint applied to all mesh parts (RGBA, 0–1). */
    void setEmissive(float r, float g, float b, float a);

    /**
     * Binds a shareable {@link Material} on this instance. While a {@link ShaderMaterial} is bound,
     * stock {@link #setAlbedo}, {@link #setAlbedoMap}, and {@link #setEmissive} fail closed.
     */
    void setMaterial(Material material);
}
