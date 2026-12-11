package io.github.worldsmiths.samples.mesh3d;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Scene-authored mesh3d sample (05o): loads {@value #SCENE_PATH} (Transform3D + MeshInstance3D).
 * Bag default world camera/env + host retained 3D draw the mesh; author {@link #render()} stays
 * empty. Swaps two packaged albedo maps by mutating MeshInstance3D fields. Game sources stay free
 * of LibGDX / gdx-gltf and raw D3 mesh factory / author batch APIs. Async mesh load is owned by
 * {@code Scenes.load} — game main does not request it locally.
 */
public final class Mesh3dGame implements WorldsmithsGame {

    static final String SCENE_PATH = "scenes/mesh3d.json";
    static final String DEMO_GLTF_PATH = "meshes/demo.gltf";
    /** Packaged albedo map A (glTF external base color; scene JSON default). */
    static final String ALBEDO_MAP_A = "meshes/demo_basecolor.png";
    /** Packaged albedo map B (distinct checker pattern for UAT swap). */
    static final String ALBEDO_MAP_B = "meshes/demo_checker.png";
    private static final String LOG_TAG = "mesh3d";
    private static final float TOGGLE_INTERVAL_SEC = 2f;

    private EngineServices services;
    private boolean showingMapA = true;
    private float mapSwapTimer;
    private MeshInstance3D meshComponent;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.graphics().setTitle("Mesh3d");
        // Warm map B for the swap path; Scenes.load preloads the scene albedoMap (A).
        services.textures().preload(ALBEDO_MAP_B);
        services.scenes().load(SCENE_PATH);
        meshComponent = findMeshComponent(services.scenes().current());
        services.log().info(LOG_TAG, "loaded " + SCENE_PATH);
    }

    @Override
    public void update(float delta) {
        if (services == null || meshComponent == null) {
            return;
        }
        mapSwapTimer += delta;
        if (mapSwapTimer >= TOGGLE_INTERVAL_SEC) {
            mapSwapTimer = 0f;
            showingMapA = !showingMapA;
            meshComponent.albedoMap = showingMapA ? ALBEDO_MAP_A : ALBEDO_MAP_B;
        }
    }

    @Override
    public void render() {
        // Scene meshes are drawn by the host retained 3D pass (bag world camera/env).
    }

    @Override
    public void dispose() {
        // Engine owns retained 3D GPU resources; sample has none to free.
    }

    private static MeshInstance3D findMeshComponent(Scene scene) {
        if (scene == null) {
            return null;
        }
        return findMeshComponent(scene.nodes);
    }

    private static MeshInstance3D findMeshComponent(Iterable<Node> nodes) {
        for (Node node : nodes) {
            MeshInstance3D mesh = node.get(MeshInstance3D.class);
            if (mesh != null) {
                return mesh;
            }
            MeshInstance3D nested = findMeshComponent(node.children);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
