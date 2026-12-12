package io.github.worldsmiths.core;

/**
 * Author-held packed scene prototype from {@link Scenes#pack(String)}. Not a live root — clone via
 * {@link Scenes#add(PackedScene)} or {@link Scenes#instance(PackedScene, Node)}. No process-global
 * path cache; packing the same path twice yields two independent handles.
 */
public final class PackedScene {
    private final Scene prototype;
    private final String path;

    PackedScene(Scene prototype, String path) {
        if (prototype == null) {
            throw new NullPointerException("prototype");
        }
        this.prototype = prototype;
        this.path = path;
    }

    /** Prototype scene held by this pack (not live). Package-visible for {@link DefaultScenes}. */
    Scene prototype() {
        return prototype;
    }

    /** Packaged path this pack was decoded from, or null when not path-backed. */
    public String path() {
        return path;
    }
}
