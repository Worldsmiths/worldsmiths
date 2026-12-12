package io.github.worldsmiths.core;

/**
 * Opaque handle from {@link Scenes#add} / {@link Scenes#instance}. Holds the live root {@link
 * Scene} (sibling / null-parent instance) and/or grafted {@link #root()} node plus the parent edge
 * (no {@code Node.parent} field). {@link #dispose()} selectively unloads this instance only.
 */
public final class SceneInstance {
    private final Disposer disposer;
    private final Scene scene;
    private final Node root;
    private final Node parent;
    private boolean disposed;

    interface Disposer {
        void dispose(SceneInstance instance);
    }

    SceneInstance(Disposer disposer, Scene scene, Node root, Node parent) {
        if (disposer == null) {
            throw new NullPointerException("disposer");
        }
        this.disposer = disposer;
        this.scene = scene;
        this.root = root;
        this.parent = parent;
    }

    /**
     * Live root scene when this instance is a sibling / new-root attach; null for grafts under a
     * parent node.
     */
    public Scene scene() {
        return scene;
    }

    /**
     * Grafted top node when parent was non-null at spawn; null for sibling live-root instances.
     */
    public Node root() {
        return root;
    }

    /** Parent node edge for grafts; null for sibling live-root instances. */
    Node parent() {
        return parent;
    }

    boolean isDisposed() {
        return disposed;
    }

    /**
     * Marks this handle disposed without running the disposer. Used when cascade / no-arg unload
     * already exited the live set so a later {@link #dispose()} is a no-op.
     */
    void markDisposed() {
        disposed = true;
    }

    /**
     * Selectively unloads this instance: sibling roots exit + scoped teardown; grafts detach from
     * parent and release the subtree. Idempotent — including after cascade / no-arg unload
     * invalidated the handle.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        disposer.dispose(this);
    }
}
