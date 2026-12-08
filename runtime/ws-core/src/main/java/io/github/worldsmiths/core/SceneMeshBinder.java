package io.github.worldsmiths.core;

import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Model;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Engine-owned binder: walks {@link Transform3D} + {@link MeshInstance3D} nodes, binds once when
 * MESH is {@link LoadState#COMPLETE}, and refreshes pose/materials each {@link #sync}. The Fake/GDX
 * bag owns a single instance and releases Models on {@link Scenes} teardown. Binder owns the Models
 * it creates; release on scene identity change or {@link #release()}.
 *
 * <p>Not an author construction surface — package-private constructor; {@link #forBag(Assets)} is
 * bag wiring only (GDX package). Authors must not construct or sync a binder; the host retained 3D
 * pass owns bind+draw (05o).
 */
public final class SceneMeshBinder {

    private final Assets assets;
    private Scene boundScene;
    private final Map<String, Model> modelsByPath = new LinkedHashMap<String, Model>();
    private final Map<Node, ModelInstance> instancesByNode = new IdentityHashMap<Node, ModelInstance>();
    private final List<ModelInstance> ready = new ArrayList<ModelInstance>();

    SceneMeshBinder(Assets assets) {
        if (assets == null) {
            throw new NullPointerException("assets");
        }
        this.assets = assets;
    }

    /** Engine bag wiring (Fake / GDX). Not an author construction API. */
    public static SceneMeshBinder forBag(Assets assets) {
        return new SceneMeshBinder(assets);
    }

    /**
     * Walks {@code scene}, binds completed meshes, refreshes pose/materials, and returns ready
     * instances. Null or replaced scene identity clears prior binder-owned Models.
     */
    public Iterable<ModelInstance> sync(Scene scene, D3 d3) {
        if (d3 == null) {
            throw new NullPointerException("d3");
        }
        if (scene != boundScene) {
            disposeOwnedModels();
            instancesByNode.clear();
            ready.clear();
            boundScene = scene;
        }
        ready.clear();
        if (scene == null) {
            return ready();
        }
        for (Node node : scene.nodes) {
            walk(node, d3);
        }
        return ready();
    }

    /** Instances ready after the last {@link #sync}. */
    public Iterable<ModelInstance> ready() {
        return Collections.unmodifiableList(ready);
    }

    /** Disposes binder-owned Models and clears ready instances. */
    public void release() {
        disposeOwnedModels();
        instancesByNode.clear();
        ready.clear();
        boundScene = null;
    }

    private void walk(Node node, D3 d3) {
        Transform3D transform = node.get(Transform3D.class);
        MeshInstance3D mesh = node.get(MeshInstance3D.class);
        if (transform != null
                && mesh != null
                && transform.visible
                && mesh.visible
                && mesh.mesh != null
                && !mesh.mesh.trim().isEmpty()) {
            bindOrRefresh(node, transform, mesh, d3);
        }
        for (Node child : node.children) {
            walk(child, d3);
        }
    }

    private void bindOrRefresh(Node node, Transform3D transform, MeshInstance3D mesh, D3 d3) {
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
        }
        applyPoseAndMaterials(instance, transform, mesh);
        ready.add(instance);
    }

    private static void applyPoseAndMaterials(
            ModelInstance instance, Transform3D transform, MeshInstance3D mesh) {
        float scale = transform.scale;
        instance.setTranslationRotationScaling(
                transform.x,
                transform.y,
                transform.z,
                transform.rotationX,
                transform.rotationY,
                transform.rotationZ,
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
