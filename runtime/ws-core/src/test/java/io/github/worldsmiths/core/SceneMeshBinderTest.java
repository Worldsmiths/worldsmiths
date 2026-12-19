package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SceneMeshBinderTest {

    private static final String MESH_PATH = "meshes/demo.gltf";

    @Test
    void syncSkipsInFlightMeshWithoutCreateCommands() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.script(MESH_PATH, 0.5f);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump(); // LOADING, not COMPLETE

        Scene scene = sceneWithMesh(MESH_PATH, 1f, 2f, 3f);
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void syncBindsAfterMeshComplete() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump(); // COMPLETE

        Scene scene = sceneWithMesh(MESH_PATH, 1f, 2f, 3f);
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        assertEquals(1, toList(binder.ready()).size());
    }

    @Test
    void subsequentSyncRefreshesPoseAndMaterialsWithoutRebind() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Transform3D transform = new Transform3D(1f, 2f, 3f);
        MeshInstance3D mesh = new MeshInstance3D(MESH_PATH);
        mesh.albedoR = 0.1f;
        mesh.albedoG = 0.2f;
        mesh.albedoB = 0.3f;
        mesh.albedoA = 0.4f;
        mesh.emissiveR = 0.5f;
        mesh.emissiveG = 0.6f;
        mesh.emissiveB = 0.7f;
        mesh.emissiveA = 0.8f;
        Scene scene = new Scene("mesh").add(new Node("demo").add(transform).add(mesh));
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(scene, d3);
        d3.clear();

        transform.x = 9f;
        transform.y = 8f;
        transform.z = 7f;
        transform.rotationX = 10f;
        transform.rotationY = 20f;
        transform.rotationZ = 30f;
        transform.scale = 2f;
        mesh.albedoR = 0.9f;
        mesh.albedoG = 0.8f;
        mesh.albedoB = 0.7f;
        mesh.albedoA = 0.6f;
        mesh.emissiveR = 0.05f;
        mesh.emissiveG = 0.15f;
        mesh.emissiveB = 0.25f;
        mesh.emissiveA = 0.35f;

        binder.sync(scene, d3);

        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        FakeD3.Command trs = findKind(d3.commands(), FakeD3.Command.Kind.INSTANCE_TRS);
        assertEquals(9f, trs.x, 1e-5f);
        assertEquals(8f, trs.y, 1e-5f);
        assertEquals(7f, trs.z, 1e-5f);
        assertEquals(10f, trs.eulerX, 1e-5f);
        assertEquals(20f, trs.eulerY, 1e-5f);
        assertEquals(30f, trs.eulerZ, 1e-5f);
        assertEquals(2f, trs.scaleX, 1e-5f);
        FakeD3.Command albedo = findKind(d3.commands(), FakeD3.Command.Kind.SET_ALBEDO);
        assertEquals(0.9f, albedo.r, 1e-5f);
        assertEquals(0.8f, albedo.g, 1e-5f);
        assertEquals(0.7f, albedo.b, 1e-5f);
        assertEquals(0.6f, albedo.alpha, 1e-5f);
        FakeD3.Command emissive = findKind(d3.commands(), FakeD3.Command.Kind.SET_EMISSIVE);
        assertEquals(0.05f, emissive.r, 1e-5f);
        assertEquals(0.15f, emissive.g, 1e-5f);
        assertEquals(0.25f, emissive.b, 1e-5f);
        assertEquals(0.35f, emissive.alpha, 1e-5f);
        assertEquals(1, toList(binder.ready()).size());
    }

    @Test
    void sceneIdentityChangeDisposesModelsAndClearsReady() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Scene first = sceneWithMesh(MESH_PATH, 0f, 0f, 0f);
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(first, d3);
        assertEquals(1, toList(binder.ready()).size());
        d3.clear();

        Scene second = sceneWithMesh(MESH_PATH, 4f, 5f, 6f);
        binder.sync(second, d3);

        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE));
        assertTrue(d3.modelsDisposed());
        // Prior ready gone; new scene rebinds after dispose.
        assertEquals(1, toList(binder.ready()).size());
        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
    }

    @Test
    void nestedChildUsesComposedParentPose() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Transform3D parentTx = new Transform3D(1f, 0f, 0f);
        Transform3D childTx = new Transform3D(2f, 0f, 0f);
        MeshInstance3D childMesh = new MeshInstance3D(MESH_PATH);
        Node parent = new Node("parent").add(parentTx);
        parent.children.add(new Node("child").add(childTx).add(childMesh));
        Scene scene = new Scene("mesh").add(parent);
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        FakeD3.Command trs = findKind(d3.commands(), FakeD3.Command.Kind.INSTANCE_TRS);
        assertEquals(3f, trs.x, 1e-5f, "child local (2,0,0) under parent (1,0,0) composes to x=3");
        assertEquals(0f, trs.y, 1e-5f);
        assertEquals(0f, trs.z, 1e-5f);
        assertEquals(1, toList(binder.ready()).size());
    }

    @Test
    void hiddenParentTransformSkipsChildMesh() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Transform3D parentTx = new Transform3D(1f, 0f, 0f);
        parentTx.visible = false;
        Node parent = new Node("parent").add(parentTx);
        parent.children.add(
                new Node("child").add(new Transform3D(2f, 0f, 0f)).add(new MeshInstance3D(MESH_PATH)));
        Scene scene = new Scene("mesh").add(parent);
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void syncSkipsInvisibleTransformWithoutCreateCommands() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Transform3D transform = new Transform3D(1f, 2f, 3f);
        transform.visible = false;
        MeshInstance3D mesh = new MeshInstance3D(MESH_PATH);
        Scene scene = new Scene("mesh").add(new Node("demo").add(transform).add(mesh));
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void syncSkipsInvisibleMeshInstanceWithoutCreateCommands() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Transform3D transform = new Transform3D(1f, 2f, 3f);
        MeshInstance3D mesh = new MeshInstance3D(MESH_PATH);
        mesh.visible = false;
        Scene scene = new Scene("mesh").add(new Node("demo").add(transform).add(mesh));
        SceneMeshBinder binder = services.sceneMeshBinder();

        binder.sync(scene, d3);

        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_INSTANCE));
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void syncNullSceneReleasesPriorModelsAndReadyIsEmpty() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Scene first = sceneWithMesh(MESH_PATH, 0f, 0f, 0f);
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(first, d3);
        d3.clear();

        binder.sync(null, d3);

        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE));
        assertTrue(d3.modelsDisposed());
        assertFalse(binder.ready().iterator().hasNext());
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
    }

    @Test
    void authorReachableBinderSurfaceIsSealed() throws Exception {
        java.lang.reflect.Constructor<?>[] ctors = SceneMeshBinder.class.getDeclaredConstructors();
        assertEquals(1, ctors.length);
        assertFalse(
                java.lang.reflect.Modifier.isPublic(ctors[0].getModifiers()),
                "SceneMeshBinder ctor must not be public author surface");
        for (java.lang.reflect.Method method : SceneMeshBinder.class.getDeclaredMethods()) {
            String name = method.getName();
            assertFalse(
                    "createForMigration".equals(name),
                    "createForMigration author bridge must be removed (05o AC10)");
            if ("forBag".equals(name)
                    || "sync".equals(name)
                    || "syncRetained".equals(name)
                    || "syncAll".equals(name)
                    || "release".equals(name)
                    || "releaseLeaving".equals(name)
                    || "ready".equals(name)) {
                assertFalse(
                        java.lang.reflect.Modifier.isPublic(method.getModifiers()),
                        name + " must not be public author surface");
            }
        }
        java.lang.reflect.Method fakeBinder =
                FakeEngineServices.class.getDeclaredMethod("sceneMeshBinder");
        assertFalse(
                java.lang.reflect.Modifier.isPublic(fakeBinder.getModifiers()),
                "FakeEngineServices.sceneMeshBinder must not be public author surface");
    }

    @Test
    void sceneReplaceReleasesBagBinderModelsById() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        Scene sceneA = sceneWithMesh(MESH_PATH, 0f, 0f, 0f);
        services.scenes().switchTo(sceneA);
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(services.scenes().current(), d3);

        FakeD3.Command create = findKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED);
        int priorModelId = create.i0;
        assertEquals(1, toList(binder.ready()).size());

        services.scenes().switchTo(sceneWithMesh(MESH_PATH, 4f, 5f, 6f));

        FakeD3.Command dispose = findKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE);
        assertEquals(priorModelId, dispose.i0);
        assertTrue(d3.modelsDisposed());
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void sceneUnloadReleasesBagBinderModelsById() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        assets.putMesh(MESH_PATH);
        assets.request(MESH_PATH, AssetKind.MESH);
        assets.pump();

        services.scenes().switchTo(sceneWithMesh(MESH_PATH, 0f, 0f, 0f));
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(services.scenes().current(), d3);
        int priorModelId = findKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED).i0;

        services.scenes().unload();

        FakeD3.Command dispose = findKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE);
        assertEquals(priorModelId, dispose.i0);
        assertTrue(d3.modelsDisposed());
        assertFalse(binder.ready().iterator().hasNext());
    }

    @Test
    void multiRootSyncDoesNotDisposeBaseWhenSecondRootBinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        String baseMesh = "meshes/base.gltf";
        String chunkMesh = "meshes/chunk.gltf";
        assets.putMesh(baseMesh);
        assets.putMesh(chunkMesh);
        assets.request(baseMesh, AssetKind.MESH);
        assets.request(chunkMesh, AssetKind.MESH);
        assets.pump();

        Scene base = sceneWithMesh(baseMesh, 0f, 0f, 0f);
        Scene chunk = sceneWithMesh(chunkMesh, 1f, 0f, 0f);
        FakeScenes scenes = services.scenes();
        scenes.switchTo(base);
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.syncAll(scenes.roots(), d3);
        int baseModelId = findKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED).i0;
        d3.clear();

        scenes.registerLiveRoot(chunk);
        binder.syncAll(scenes.roots(), d3);

        assertFalse(
                containsDisposeOf(d3.commands(), baseModelId),
                "multi-root sync must not thrash-dispose base Models");
        assertEquals(2, toList(binder.ready()).size());
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE));
    }

    @Test
    void additiveUnloadOfSecondRootLeavesBaseMeshModels() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAssets assets = services.assets();
        FakeD3 d3 = services.d3();
        String baseMesh = "meshes/base.gltf";
        String chunkMesh = "meshes/chunk.gltf";
        assets.putMesh(baseMesh);
        assets.putMesh(chunkMesh);
        assets.request(baseMesh, AssetKind.MESH);
        assets.request(chunkMesh, AssetKind.MESH);
        assets.pump();

        Scene base = sceneWithMesh(baseMesh, 0f, 0f, 0f);
        Scene chunk = sceneWithMesh(chunkMesh, 1f, 0f, 0f);
        SceneMeshBinder binder = services.sceneMeshBinder();
        binder.sync(base, d3);
        binder.syncRetained(chunk, d3);
        int baseModelId = findKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED).i0;
        d3.clear();

        services.scenes().teardownSelective(chunk);

        assertFalse(
                containsDisposeOf(d3.commands(), baseModelId),
                "base MODEL_DISPOSE must not run on selective unload");
        assertTrue(containsKind(d3.commands(), FakeD3.Command.Kind.MODEL_DISPOSE));
        d3.clear();
        binder.sync(base, d3);
        assertFalse(containsKind(d3.commands(), FakeD3.Command.Kind.CREATE_MODEL_FROM_LOADED));
        assertEquals(1, toList(binder.ready()).size());
    }

    private static Scene sceneWithMesh(String meshPath, float x, float y, float z) {
        Transform3D transform = new Transform3D(x, y, z);
        MeshInstance3D mesh = new MeshInstance3D(meshPath);
        return new Scene("mesh").add(new Node("demo").add(transform).add(mesh));
    }

    private static boolean containsKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsDisposeOf(List<FakeD3.Command> commands, int modelId) {
        for (FakeD3.Command command : commands) {
            if (command.kind == FakeD3.Command.Kind.MODEL_DISPOSE && command.i0 == modelId) {
                return true;
            }
        }
        return false;
    }

    private static FakeD3.Command findKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }

    private static List<ModelInstance> toList(Iterable<ModelInstance> ready) {
        List<ModelInstance> list = new ArrayList<ModelInstance>();
        for (ModelInstance instance : ready) {
            list.add(instance);
        }
        return list;
    }
}
