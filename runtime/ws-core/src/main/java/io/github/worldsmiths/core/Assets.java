package io.github.worldsmiths.core;

/**
 * Async packaged-asset load facade from {@link EngineServices#assets()}. No LibGDX types.
 *
 * <p>{@link #request(String, AssetKind)} never throws for a missing or unloadable path — observe
 * {@link LoadState#FAILED} on the returned {@link LoadHandle}. TEXTURE, MESH, and MUSIC are
 * supported (Fake when seeded; GDX cooperative web / JVM AssetManager). A missing MUSIC path
 * fails the handle after the load is pumped; {@code request} itself does not throw.
 */
public interface Assets {

    /**
     * Enqueues (or shares) a load for a packaged internal path. Idempotent for the same {@code
     * (kind, path)}: shares an in-flight handle or returns a completed one if already cached.
     *
     * @param path internal asset path (forward slashes); null/blank fails deterministically
     * @param kind asset kind (TEXTURE, MESH, and MUSIC on GDX and on Fake when seeded)
     * @return non-null handle; never throws for a miss or unloadable path
     */
    LoadHandle request(String path, AssetKind kind);
}
