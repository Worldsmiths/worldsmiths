package io.github.worldsmiths.core;

import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Model;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Engine-owned binder: walks {@link Transform3D} + {@link MeshInstance3D} nodes, binds once when
 * MESH is {@link LoadState#COMPLETE}, and refreshes pose/materials each {@link #sync}. Installed via
 * {@link SceneMeshBagSupport}; Models release on {@link Scenes} teardown. Binder owns the Models it
 * creates; release on scene identity change or {@link #release()}.
 *
 * <p>Not an author construction surface — package-private ctor / {@code forBag} / {@code sync} /
 * {@code release} / {@code ready}. Authors must not construct or sync a binder; the host retained 3D
 * pass owns bind+draw (05o).
 */
public final class SceneMeshBinder {

    private final Assets assets;
    private Scene boundScene;
    private final Map<String, Model> modelsByPath = new LinkedHashMap<String, Model>();
    private final Map<Node, ModelInstance> instancesByNode = new IdentityHashMap<Node, ModelInstance>();
    private final Map<Node, String> meshPathByNode = new IdentityHashMap<Node, String>();
    private final List<ModelInstance> ready = new ArrayList<ModelInstance>();

    SceneMeshBinder(Assets assets) {
        if (assets == null) {
            throw new NullPointerException("assets");
        }
        this.assets = assets;
    }

    /** Same-package bag wiring via {@link SceneMeshBagSupport}. Not an author API. */
    static SceneMeshBinder forBag(Assets assets) {
        return new SceneMeshBinder(assets);
    }

    /**
     * Walks {@code scene}, binds completed meshes, refreshes pose/materials, and returns ready
     * instances. Null or replaced scene identity clears prior binder-owned Models.
     */
    Iterable<ModelInstance> sync(Scene scene, D3 d3) {
        if (d3 == null) {
            throw new NullPointerException("d3");
        }
        if (scene != boundScene) {
            disposeOwnedModels();
            instancesByNode.clear();
            meshPathByNode.clear();
            ready.clear();
            boundScene = scene;
        }
        ready.clear();
        if (scene == null) {
            return ready();
        }
        for (Node node : scene.nodes) {
            walk(node, d3, ScenePose3D.IDENTITY);
        }
        return ready();
    }

    /**
     * Additive seam: bind {@code scene} without disposing prior binder-owned Models. Used to keep a
     * base live while a second root is also bound.
     */
    Iterable<ModelInstance> syncRetained(Scene scene, D3 d3) {
        if (d3 == null) {
            throw new NullPointerException("d3");
        }
        if (scene == null) {
            return ready();
        }
        if (boundScene == null) {
            boundScene = scene;
        }
        ready.clear();
        for (Node node : scene.nodes) {
            walk(node, d3, ScenePose3D.IDENTITY);
        }
        return ready();
    }

    /**
     * Multi-root host sync: walks every live root in insert order into one ready list without
     * thrash-disposing binder-owned Models between roots. Empty or null roots release all owned
     * Models (same as {@link #sync(Scene, D3)} with a null scene).
     */
    Iterable<ModelInstance> syncAll(Iterable<Scene> liveRoots, D3 d3) {
        if (d3 == null) {
            throw new NullPointerException("d3");
        }
        if (liveRoots == null) {
            return sync(null, d3);
        }
        List<Scene> roots = new ArrayList<Scene>();
        for (Scene root : liveRoots) {
            if (root != null) {
                roots.add(root);
            }
        }
        if (roots.isEmpty()) {
            return sync(null, d3);
        }
        ready.clear();
        if (boundScene == null) {
            boundScene = roots.get(0);
        }
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            for (Node node : scene.nodes) {
                walk(node, d3, ScenePose3D.IDENTITY);
            }
        }
        return ready();
    }

    /** Instances ready after the last {@link #sync}. */
    Iterable<ModelInstance> ready() {
        return Collections.unmodifiableList(ready);
    }

    /** Disposes binder-owned Models and clears ready instances. */
    void release() {
        disposeOwnedModels();
        instancesByNode.clear();
        meshPathByNode.clear();
        ready.clear();
        boundScene = null;
    }

    /**
     * Partial release: dispose instances for nodes under {@code leaving} and Models that no longer
     * have any bound instance. Idempotent for null / unknown leaving. Does not clear unrelated
     * binder-owned resources.
     */
    void releaseLeaving(Scene leaving) {
        if (leaving == null) {
            return;
        }
        Set<Node> leavingNodes =
                Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
        collectNodes(leaving.nodes, leavingNodes);
        for (Node node : leavingNodes) {
            instancesByNode.remove(node);
            meshPathByNode.remove(node);
        }
        Set<String> stillNeeded = new HashSet<String>(meshPathByNode.values());
        Iterator<Map.Entry<String, Model>> it = modelsByPath.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Model> entry = it.next();
            if (!stillNeeded.contains(entry.getKey())) {
                entry.getValue().dispose();
                it.remove();
            }
        }
        ready.clear();
        if (boundScene == leaving) {
            boundScene = null;
        }
    }

    private static void collectNodes(Iterable<Node> nodes, Set<Node> out) {
        for (Node node : nodes) {
            out.add(node);
            collectNodes(node.children, out);
        }
    }

    private void walk(Node node, D3 d3, ScenePose3D parent) {
        Transform3D transform = node.get(Transform3D.class);
        if (transform != null && !transform.visible) {
            return;
        }
        ScenePose3D world = ScenePose3D.compose(parent, transform);
        MeshInstance3D mesh = node.get(MeshInstance3D.class);
        if (transform != null
                && mesh != null
                && transform.visible
                && mesh.visible
                && mesh.mesh != null
                && !mesh.mesh.trim().isEmpty()) {
            bindOrRefresh(node, world, mesh, d3);
        }
        for (Node child : node.children) {
            walk(child, d3, world);
        }
    }

    private void bindOrRefresh(Node node, ScenePose3D pose, MeshInstance3D mesh, D3 d3) {
        String path = mesh.mesh;
        LoadHandle handle = assets.request(path, AssetKind.MESH);
        if (handle.state() != LoadState.COMPLETE) {
            return;
        }
        ModelInstance instance = instancesByNode.get(node);
        if (instance == null) {
            Model model = modelsByPath.get(path);
            if (model == null) {
                model = d3.createModelFromLoaded(path);
                modelsByPath.put(path, model);
            }
            instance = d3.createInstance(model);
            instancesByNode.put(node, instance);
            meshPathByNode.put(node, path);
        }
        applyPoseAndMaterials(instance, pose, mesh);
        ready.add(instance);
    }

    private static void applyPoseAndMaterials(
            ModelInstance instance, ScenePose3D pose, MeshInstance3D mesh) {
        float scale = pose.scale;
        instance.setTranslationRotationScaling(
                pose.x,
                pose.y,
                pose.z,
                pose.rotationX,
                pose.rotationY,
                pose.rotationZ,
                scale,
                scale,
                scale);
        instance.setAlbedo(mesh.albedoR, mesh.albedoG, mesh.albedoB, mesh.albedoA);
        instance.setEmissive(mesh.emissiveR, mesh.emissiveG, mesh.emissiveB, mesh.emissiveA);
        if (mesh.albedoMap != null && !mesh.albedoMap.trim().isEmpty()) {
            instance.setAlbedoMap(mesh.albedoMap);
        }
    }

    private void disposeOwnedModels() {
        for (Model model : modelsByPath.values()) {
            model.dispose();
        }
        modelsByPath.clear();
    }
}
