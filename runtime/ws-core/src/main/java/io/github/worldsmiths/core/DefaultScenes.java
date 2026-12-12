package io.github.worldsmiths.core;

import com.badlogic.gdx.utils.SerializationException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Production {@link Scenes} implementation: Files → SceneCodec → texture preload + MESH request →
 * exit/enter. Holds a live-root registry (insert order = host draw order) plus an active {@link
 * #current()} pointer. Used by GDX service bags; headless tests use {@link FakeScenes}.
 */
public final class DefaultScenes implements Scenes {
    private final Files files;
    private final Textures textures;
    private final Assets assets;
    private final LifecycleListener lifecycle;
    private final List<SceneTeardownHook> teardownHooks = new ArrayList<SceneTeardownHook>();
    private final List<SceneCascadeEndHook> cascadeEndHooks = new ArrayList<SceneCascadeEndHook>();
    /** Sibling live roots in insert order (host draw order). */
    private final List<Scene> roots = new ArrayList<Scene>();
    /** Outstanding {@link SceneInstance} handles; invalidated on cascade / no-arg unload. */
    private final List<SceneInstance> liveInstances = new ArrayList<SceneInstance>();
    private ComponentRegistry registry = ComponentRegistries.builtins();
    private Scene current;

    public DefaultScenes(Files files, Textures textures, Assets assets) {
        this(files, textures, assets, LifecycleListener.NOOP);
    }

    DefaultScenes(Files files, Textures textures, Assets assets, LifecycleListener lifecycle) {
        if (files == null) {
            throw new NullPointerException("files");
        }
        if (textures == null) {
            throw new NullPointerException("textures");
        }
        if (assets == null) {
            throw new NullPointerException("assets");
        }
        if (lifecycle == null) {
            throw new NullPointerException("lifecycle");
        }
        this.files = files;
        this.textures = textures;
        this.assets = assets;
        this.lifecycle = lifecycle;
    }

    @Override
    public void setRegistry(ComponentRegistry registry) {
        if (registry == null) {
            throw new NullPointerException("registry");
        }
        this.registry = registry;
    }

    @Override
    public void load(String path) {
        replaceCurrent(decodeAndWarm(path));
    }

    @Override
    public void switchTo(Scene scene) {
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        replaceCurrent(scene);
    }

    @Override
    public void unload() {
        boolean exited = exitAllRoots();
        current = null;
        roots.clear();
        if (exited) {
            fireCascadeEnd();
        }
    }

    @Override
    public Scene current() {
        return current;
    }

    @Override
    public List<Scene> roots() {
        return Collections.unmodifiableList(new ArrayList<Scene>(roots));
    }

    @Override
    public void setCurrent(Scene scene) {
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        if (!containsRoot(scene)) {
            throw new EngineException("Scene is not a live root");
        }
        current = scene;
    }

    @Override
    public PackedScene pack(String path) {
        Scene decoded = decodeAndWarm(path);
        return new PackedScene(decoded, path);
    }

    @Override
    public SceneInstance add(String path) {
        Scene decoded = decodeAndWarm(path);
        return attachSiblingRoot(decoded);
    }

    @Override
    public SceneInstance add(PackedScene packed) {
        if (packed == null) {
            throw new NullPointerException("packed");
        }
        return attachSiblingRoot(cloneScene(packed.prototype()));
    }

    @Override
    public SceneInstance add(Scene scene) {
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        return attachSiblingRoot(cloneScene(scene));
    }

    @Override
    public SceneInstance instance(String path, Node parent) {
        Scene decoded = decodeAndWarm(path);
        return attachInstance(decoded, parent);
    }

    @Override
    public SceneInstance instance(PackedScene packed, Node parent) {
        if (packed == null) {
            throw new NullPointerException("packed");
        }
        return attachInstance(cloneScene(packed.prototype()), parent);
    }

    @Override
    public SceneInstance instance(Scene scene, Node parent) {
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        return attachInstance(cloneScene(scene), parent);
    }

    @Override
    public void addTeardownHook(SceneTeardownHook hook) {
        if (hook == null) {
            throw new NullPointerException("hook");
        }
        teardownHooks.add(hook);
    }

    /**
     * Registers a cascade-end hook invoked after replace / no-arg unload finishes exiting live
     * roots and clearing {@link #roots()} (hooks see an empty live set). Selective unload ({@link
     * #teardownSelective(Scene)}) does not fire these hooks.
     */
    @Override
    public void addCascadeEndHook(SceneCascadeEndHook hook) {
        if (hook == null) {
            throw new NullPointerException("hook");
        }
        cascadeEndHooks.add(hook);
    }

    /**
     * Scoped teardown for one leaving root/subtree without cascade end. Used by additive selective
     * unload (and same-package tests via {@link FakeScenes}) so base-owned binder/physics/animation
     * resources survive. Idempotent for null or unknown leaving identity — hooks must not throw.
     * When {@code leaving} is a live root, removes it from the registry; if it was active, active
     * becomes the first remaining root (or null). Package-private so authors cannot bypass {@link
     * SceneInstance#dispose()}.
     */
    void teardownSelective(Scene leaving) {
        fireTeardown(leaving);
        if (leaving == null) {
            return;
        }
        boolean removed = roots.remove(leaving);
        if (removed && current == leaving) {
            current = roots.isEmpty() ? null : roots.get(0);
        }
    }

    /**
     * Registers a sibling live root without exiting others (additive seam / same-package tests via
     * {@link FakeScenes}). Appends in insert/draw order, enters {@code scene}, and leaves {@link
     * #current()} unchanged when an active root already exists. Package-private so authors cannot
     * enter a root without a {@link SceneInstance} handle.
     */
    void registerLiveRoot(Scene scene) {
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        if (containsRoot(scene)) {
            throw new EngineException("Scene is already a live root");
        }
        roots.add(scene);
        if (current == null) {
            current = scene;
        }
        lifecycle.onEnter(scene);
    }

    private SceneInstance attachSiblingRoot(Scene scene) {
        registerLiveRoot(scene);
        SceneInstance handle =
                new SceneInstance(
                        new SceneInstance.Disposer() {
                            @Override
                            public void dispose(SceneInstance instance) {
                                disposeInstance(instance);
                            }
                        },
                        scene,
                        null,
                        null);
        liveInstances.add(handle);
        return handle;
    }

    private SceneInstance attachInstance(Scene cloned, Node parent) {
        if (parent == null) {
            return attachSiblingRoot(cloned);
        }
        if (!isReachableFromLiveRoots(parent)) {
            throw new EngineException("Graft parent is not under a live root");
        }
        Node graftRoot = graftRootFor(cloned);
        parent.addChild(graftRoot);
        SceneInstance handle =
                new SceneInstance(
                        new SceneInstance.Disposer() {
                            @Override
                            public void dispose(SceneInstance instance) {
                                disposeInstance(instance);
                            }
                        },
                        null,
                        graftRoot,
                        parent);
        liveInstances.add(handle);
        return handle;
    }

    private boolean isReachableFromLiveRoots(Node target) {
        for (int i = 0; i < roots.size(); i++) {
            if (containsNode(roots.get(i).nodes, target)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsNode(Iterable<Node> nodes, Node target) {
        for (Node node : nodes) {
            if (node == target) {
                return true;
            }
            if (containsNode(node.children, target)) {
                return true;
            }
        }
        return false;
    }

    private void disposeInstance(SceneInstance instance) {
        liveInstances.remove(instance);
        if (instance.scene() != null) {
            lifecycle.onExit(instance.scene());
            teardownSelective(instance.scene());
            return;
        }
        Node graftRoot = instance.root();
        Node parent = instance.parent();
        if (parent != null && graftRoot != null) {
            parent.children.remove(graftRoot);
        }
        if (graftRoot != null) {
            Scene leaving = new Scene();
            leaving.nodes.add(graftRoot);
            fireTeardown(leaving);
        }
    }

    /** Marks every outstanding handle disposed so later {@link SceneInstance#dispose()} is a no-op. */
    private void invalidateLiveInstances() {
        for (int i = 0; i < liveInstances.size(); i++) {
            liveInstances.get(i).markDisposed();
        }
        liveInstances.clear();
    }

    private static Node graftRootFor(Scene cloned) {
        if (cloned.nodes.size() == 1) {
            return cloned.nodes.get(0);
        }
        Node wrapper = new Node(cloned.name);
        for (int i = 0; i < cloned.nodes.size(); i++) {
            wrapper.addChild(cloned.nodes.get(i));
        }
        return wrapper;
    }

    private Scene decodeAndWarm(String path) {
        Scene decoded = decodePath(path);
        try {
            preloadDistinctTextureKeys(decoded);
            requestDistinctMeshKeys(decoded);
        } catch (EngineException e) {
            throw wrapLoadFailure(path, e);
        } catch (RuntimeException e) {
            throw wrapLoadFailure(path, e);
        }
        return decoded;
    }

    private Scene cloneScene(Scene source) {
        SceneCodec codec = SceneCodec.create(registry);
        return codec.fromJson(codec.toJson(source));
    }

    private Scene decodePath(String path) {
        try {
            String json = files.readString(path);
            return SceneCodec.create(registry).fromJson(json);
        } catch (EngineException e) {
            throw wrapLoadFailure(path, e);
        } catch (SerializationException e) {
            throw wrapLoadFailure(path, e);
        } catch (RuntimeException e) {
            throw wrapLoadFailure(path, e);
        }
    }

    private static EngineException wrapLoadFailure(String path, RuntimeException cause) {
        if (cause instanceof EngineException
                && cause.getMessage() != null
                && cause.getMessage().contains(String.valueOf(path))) {
            return (EngineException) cause;
        }
        return new EngineException("Failed to load scene: " + path, cause);
    }

    private void replaceCurrent(Scene next) {
        boolean exited = exitAllRoots();
        current = null;
        roots.clear();
        if (exited) {
            fireCascadeEnd();
        }
        roots.add(next);
        current = next;
        lifecycle.onEnter(next);
    }

    /** @return true when at least one live root was exited and scoped teardown ran */
    private boolean exitAllRoots() {
        if (roots.isEmpty()) {
            invalidateLiveInstances();
            return false;
        }
        // Snapshot so cascade is stable if a hook mutates the registry.
        List<Scene> leavingRoots = new ArrayList<Scene>(roots);
        for (int i = 0; i < leavingRoots.size(); i++) {
            Scene leaving = leavingRoots.get(i);
            lifecycle.onExit(leaving);
            fireTeardown(leaving);
        }
        invalidateLiveInstances();
        return true;
    }

    private boolean containsRoot(Scene scene) {
        for (int i = 0; i < roots.size(); i++) {
            if (roots.get(i) == scene) {
                return true;
            }
        }
        return false;
    }

    private void fireTeardown(Scene leaving) {
        for (int i = 0; i < teardownHooks.size(); i++) {
            teardownHooks.get(i).onTeardown(leaving);
        }
    }

    private void fireCascadeEnd() {
        for (int i = 0; i < cascadeEndHooks.size(); i++) {
            cascadeEndHooks.get(i).onCascadeEnd();
        }
    }

    private void preloadDistinctTextureKeys(Scene scene) {
        Set<String> keys = new HashSet<String>();
        collectTextureKeys(scene.nodes, keys);
        for (String key : keys) {
            textures.preload(key);
        }
    }

    private void requestDistinctMeshKeys(Scene scene) {
        Set<String> keys = new HashSet<String>();
        collectMeshKeys(scene.nodes, keys);
        for (String key : keys) {
            assets.request(key, AssetKind.MESH);
        }
    }

    private static void collectTextureKeys(Iterable<Node> nodes, Set<String> keys) {
        for (Node node : nodes) {
            Sprite sprite = node.get(Sprite.class);
            if (sprite != null && sprite.texture != null && !sprite.texture.trim().isEmpty()) {
                keys.add(sprite.texture);
            }
            MeshInstance3D mesh = node.get(MeshInstance3D.class);
            if (mesh != null && mesh.albedoMap != null && !mesh.albedoMap.trim().isEmpty()) {
                keys.add(mesh.albedoMap);
            }
            Emitter2D emitter2d = node.get(Emitter2D.class);
            if (emitter2d != null
                    && emitter2d.texture != null
                    && !emitter2d.texture.trim().isEmpty()) {
                keys.add(emitter2d.texture);
            }
            Emitter3D emitter3d = node.get(Emitter3D.class);
            if (emitter3d != null
                    && emitter3d.texture != null
                    && !emitter3d.texture.trim().isEmpty()) {
                keys.add(emitter3d.texture);
            }
            collectTextureKeys(node.children, keys);
        }
    }

    private static void collectMeshKeys(Iterable<Node> nodes, Set<String> keys) {
        for (Node node : nodes) {
            MeshInstance3D mesh = node.get(MeshInstance3D.class);
            if (mesh != null && mesh.mesh != null && !mesh.mesh.trim().isEmpty()) {
                keys.add(mesh.mesh);
            }
            collectMeshKeys(node.children, keys);
        }
    }

    /** Package-visible recording hook used by {@link FakeScenes}. */
    interface LifecycleListener {
        LifecycleListener NOOP =
                new LifecycleListener() {
                    @Override
                    public void onExit(Scene scene) {}

                    @Override
                    public void onEnter(Scene scene) {}
                };

        void onExit(Scene scene);

        void onEnter(Scene scene);
    }
}
