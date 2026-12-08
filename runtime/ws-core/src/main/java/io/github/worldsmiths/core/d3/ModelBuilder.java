package io.github.worldsmiths.core.d3;

/**
 * Builds primitive meshes in code. Albedo color is RGBA (binds the DefaultShader Diffuse slot);
 * position+normal attributes are always included so directional lights shade correctly. No dispose —
 * dispose the {@link Model}s you create. Create signatures are unchanged (positional RGBA).
 */
public interface ModelBuilder {

    /** Sphere with baked albedo RGBA. */
    Model createSphere(
            float width,
            float height,
            float depth,
            int divisionsU,
            int divisionsV,
            float r,
            float g,
            float b,
            float a);

    /** Box with baked albedo RGBA. */
    Model createBox(float width, float height, float depth, float r, float g, float b, float a);

    /**
     * Sphere with baked albedo and emissive RGBA. Geometry and albedo args match {@link
     * #createSphere}; emissive follows as {@code er, eg, eb, ea}.
     */
    Model createSphereEmissive(
            float width,
            float height,
            float depth,
            int divisionsU,
            int divisionsV,
            float r,
            float g,
            float b,
            float a,
            float er,
            float eg,
            float eb,
            float ea);

    /**
     * Box with baked albedo and emissive RGBA. Geometry and albedo args match {@link #createBox};
     * emissive follows as {@code er, eg, eb, ea}.
     */
    Model createBoxEmissive(
            float width,
            float height,
            float depth,
            float r,
            float g,
            float b,
            float a,
            float er,
            float eg,
            float eb,
            float ea);
}
