package io.github.worldsmiths.samples.mesh3d;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.LoadHandle;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneMeshBinder;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelInstance;
import io.github.worldsmiths.core.d3.PerspectiveCamera;

/**
 * Scene-authored mesh3d sample: loads {@value #SCENE_PATH} (Transform3D + MeshInstance3D), binds via
 * {@link SceneMeshBinder}, draws with sample-owned camera/env/{@link ModelBatch}, and swaps two
 * packaged albedo maps by mutating MeshInstance3D fields. Game sources stay free of LibGDX /
 * gdx-gltf types and do not call raw D3 mesh factory APIs (binder owns bind).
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
    private SceneMeshBinder binder;
    private LoadHandle meshHandle;
    private boolean meshFailureLogged;
    private boolean showingMapA = true;
    private float mapSwapTimer;
    private MeshInstance3D meshComponent;

    private PerspectiveCamera camera;
    private Environment environment;
    private ModelBatch modelBatch;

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
        // Observe the MESH handle load already requested (diagnostics / black-screen).
        meshHandle = services.assets().request(DEMO_GLTF_PATH, AssetKind.MESH);
        binder = new SceneMeshBinder(services.assets());
        services.log().info(LOG_TAG, "loaded " + SCENE_PATH);

        D3 d3 = services.d3();
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        camera = d3.createPerspectiveCamera(55f, w, h);
        camera.setNear(0.1f);
        camera.setFar(100f);
        camera.setPosition(0f, 0.8f, 2.2f);
        camera.setUp(0f, 1f, 0f);
        camera.lookAt(0f, 0f, 0f);
        camera.update();

        environment = d3.createEnvironment();
        environment.setAmbientLight(0.55f, 0.55f, 0.6f, 1f);
        environment.addDirectionalLight(0.9f, 0.9f, 0.85f, -0.4f, -1f, -0.2f);

        modelBatch = d3.createModelBatch();
    }

    @Override
    public void update(float delta) {
        if (services == null || binder == null) {
            return;
        }
        if (meshHandle != null && meshHandle.state() == LoadState.FAILED) {
            if (!meshFailureLogged) {
                meshFailureLogged = true;
                String detail = meshHandle.failureMessage();
                if (detail == null || detail.isEmpty()) {
                    detail = "FAILED: " + meshHandle.path();
                }
                services.log().warn(LOG_TAG, detail);
            }
            return;
        }
        if (meshComponent != null && isMeshBound()) {
            mapSwapTimer += delta;
            if (mapSwapTimer >= TOGGLE_INTERVAL_SEC) {
                mapSwapTimer = 0f;
                showingMapA = !showingMapA;
                meshComponent.albedoMap = showingMapA ? ALBEDO_MAP_A : ALBEDO_MAP_B;
            }
        }
        binder.sync(services.scenes().current(), services.d3());
    }

    @Override
    public void render() {
        if (modelBatch == null || camera == null || binder == null) {
            return;
        }
        // Ensure sync even if update was skipped (host may still call render).
        binder.sync(services.scenes().current(), services.d3());
        modelBatch.begin(camera);
        for (ModelInstance instance : binder.ready()) {
            modelBatch.render(instance, environment);
        }
        modelBatch.end();
    }

    @Override
    public void dispose() {
        if (modelBatch != null) {
            modelBatch.dispose();
            modelBatch = null;
        }
        if (binder != null) {
            binder.release();
            binder = null;
        }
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

    /** Package-visible for headless / desktop harness tests. */
    LoadHandle meshLoadHandle() {
        return meshHandle;
    }

    /** Package-visible: true after binder sync has at least one ready instance. */
    boolean isMeshBound() {
        if (binder == null) {
            return false;
        }
        return binder.ready().iterator().hasNext();
    }
}
