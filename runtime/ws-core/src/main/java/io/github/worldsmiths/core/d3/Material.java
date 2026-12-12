package io.github.worldsmiths.core.d3;

/**
 * Author-owned 3D material handle (stock or custom shader). Custom {@link ShaderMaterial} instances
 * must {@link #dispose()} at shutdown to release GPU program resources on backends that allocate
 * them.
 */
public interface Material {

    /** Releases backend resources for custom shader materials. No-op for stock-only handles. */
    void dispose();
}