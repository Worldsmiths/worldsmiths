package io.github.worldsmiths.core;

import java.util.List;

/**
 * Scene flow facade from {@link EngineServices#scenes()}. Path load and {@link #switchTo(Scene)}
 * cascade-exit every live root (if any), set the sole next root as {@link #current()}, then enter
 * it. Failed path loads throw {@link EngineException} and keep the previous live set. Sibling live
 * roots are drawn in registry insert order ({@link #roots()}); {@link #current()} is the settable
 * active pointer among them.
 */
public interface Scenes {

    /**
     * Sets the component registry used by path {@link #load(String)} for {@link SceneCodec}. Call
     * before the first path load when not relying on the default builtins registry.
     */
    void setRegistry(ComponentRegistry registry);

    /**
     * Loads a packaged SceneCodec JSON path: read → decode → preload distinct Sprite / {@link
     * MeshInstance3D#albedoMap} texture keys → request distinct {@link MeshInstance3D#mesh} keys as
     * {@link AssetKind#MESH} → exit previous → set current → enter new. MESH stays async —
     * callers/binders skip until {@link LoadState#COMPLETE}; load does not hitch on mesh decode.
     *
     * @param path internal packaged path (forward slashes)
     * @throws EngineException if the file is missing, undecodable, or texture preload fails (message
     *     includes {@code path}); previous current is unchanged
     */
    void load(String path);

    /**
     * Replaces current with an already-built {@link Scene}: exit previous → set current → enter new.
     * Skips Files/Codec; does not sync-preload texture keys or request MESH (path {@link #load} owns
     * that warm-up).
     */
    void switchTo(Scene scene);

    /**
     * Exits every live root (if any) and clears {@link #roots()} / {@link #current()} to empty /
     * null.
     */
    void unload();

    /**
     * Active scene among {@link #roots()}, or null after {@link #unload()} / before the first
     * successful load/switch.
     */
    Scene current();

    /**
     * Live sibling roots in registry insert order (host draw order). Empty after {@link #unload()}
     * / before the first successful load/switch. Returned list is an unmodifiable snapshot.
     */
    List<Scene> roots();

    /**
     * Sets the active {@link #current()} among live {@link #roots()}.
     *
     * @throws EngineException if {@code scene} is not a live root; previous active is unchanged
     * @throws NullPointerException if {@code scene} is null
     */
    void setCurrent(Scene scene);

    /**
     * Registers a teardown hook invoked when a scene exits (replace or unload). The list starts
     * empty; ticket 14 will own bake via this seam. Hooks should scope release to the leaving
     * root/subtree; full wipe belongs on {@link #addCascadeEndHook(SceneCascadeEndHook)}.
     */
    void addTeardownHook(SceneTeardownHook hook);

    /**
     * Registers a hook invoked after cascade replace / no-arg unload finishes exiting live roots.
     * Selective unload of one leaving root does not fire cascade end.
     */
    void addCascadeEndHook(SceneCascadeEndHook hook);
}
