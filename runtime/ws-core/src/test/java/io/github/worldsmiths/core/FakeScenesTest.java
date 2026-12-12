package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class FakeScenesTest {

    private static final String SCENE_A_JSON =
            "{\"schemaVersion\":1,\"name\":\"A\",\"nodes\":[]}";
    private static final String SCENE_B_JSON =
            "{\"schemaVersion\":1,\"name\":\"B\",\"nodes\":[]}";

    @Test
    void loadAThenBRecordsExitAEnterBAndCurrentIsB() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.files().putInternal("scenes/b.json", SCENE_B_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        assertEquals("A", sceneA.name);

        scenes.load("scenes/b.json");

        assertEquals("B", scenes.current().name);
        assertSame(scenes.current(), scenes.current());

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(containsExitFor(commands, sceneA), "expected EXIT for A: " + commands);
        assertTrue(containsEnterNamed(commands, "B"), "expected ENTER for B: " + commands);
    }

    @Test
    void pathLoadPreloadsDistinctSpriteKeysBeforeCurrentIsSet() {
        FakeFiles files = new FakeFiles();
        FakeTextures textures = new FakeTextures();
        FakeAssets assets = new FakeAssets(textures);
        files.putInternal(
                "scenes/textured.json",
                "{\"schemaVersion\":1,\"name\":\"Textured\",\"nodes\":["
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"hero.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"coin\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"coin.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        textures.putTexture("hero.png");
        textures.putTexture("coin.png");

        final AtomicReference<FakeScenes> scenesRef = new AtomicReference<FakeScenes>();
        final AtomicReference<Scene> currentDuringPreload = new AtomicReference<Scene>();
        Textures probing =
                new Textures() {
                    @Override
                    public void preload(String internalPath) {
                        FakeScenes scenes = scenesRef.get();
                        currentDuringPreload.set(scenes == null ? null : scenes.current());
                        textures.preload(internalPath);
                    }

                    @Override
                    public void resolve(String internalPath) {
                        textures.resolve(internalPath);
                    }
                };
        FakeScenes scenes = new FakeScenes(files, probing, assets);
        scenesRef.set(scenes);
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/textured.json");

        assertNull(
                currentDuringPreload.get(),
                "current must still be unset while Sprite keys preload");
        assertEquals("Textured", scenes.current().name);

        Set<String> preloaded = new HashSet<String>();
        Set<String> created = new HashSet<String>();
        for (FakeTextures.Command cmd : textures.commands()) {
            if (cmd.kind == FakeTextures.Command.Kind.PRELOAD) {
                preloaded.add(cmd.path);
            }
            if (cmd.kind == FakeTextures.Command.Kind.CREATE) {
                created.add(cmd.path);
            }
        }
        assertEquals(setOf("hero.png", "coin.png"), preloaded);
        assertEquals(setOf("hero.png", "coin.png"), created);
        assertFalse(preloaded.contains(null));
    }

    @Test
    void pathLoadRequestsDistinctMeshKeysBeforeCurrentIsSet() {
        FakeFiles files = new FakeFiles();
        FakeTextures textures = new FakeTextures();
        FakeAssets assets = new FakeAssets(textures);
        files.putInternal(
                "scenes/mesh.json",
                "{\"schemaVersion\":1,\"name\":\"MeshScene\",\"nodes\":["
                        + "{\"name\":\"a\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":0.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/demo.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"albedoMap\":\"\",\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"b\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":1.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/demo.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"c\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":2.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/other.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"blank\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":3.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"   \",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        assets.putMesh("meshes/demo.gltf");
        assets.putMesh("meshes/other.gltf");

        final AtomicReference<FakeScenes> scenesRef = new AtomicReference<FakeScenes>();
        final AtomicReference<Scene> currentDuringRequest = new AtomicReference<Scene>();
        Assets probing =
                new Assets() {
                    @Override
                    public LoadHandle request(String path, AssetKind kind) {
                        FakeScenes scenes = scenesRef.get();
                        currentDuringRequest.set(scenes == null ? null : scenes.current());
                        return assets.request(path, kind);
                    }
                };
        FakeScenes scenes = new FakeScenes(files, textures, probing);
        scenesRef.set(scenes);
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/mesh.json");

        assertNull(
                currentDuringRequest.get(),
                "current must still be unset while MESH keys request");
        assertEquals("MeshScene", scenes.current().name);

        Set<String> requestedMeshes = new HashSet<String>();
        for (FakeAssets.Command cmd : assets.commands()) {
            if (cmd.kind == FakeAssets.Command.Kind.REQUEST && cmd.assetKind == AssetKind.MESH) {
                requestedMeshes.add(cmd.path);
            }
        }
        assertEquals(setOf("meshes/demo.gltf", "meshes/other.gltf"), requestedMeshes);
    }

    @Test
    void pathLoadPreloadsDistinctEmitterTextureKeys() {
        FakeFiles files = new FakeFiles();
        FakeTextures textures = new FakeTextures();
        FakeAssets assets = new FakeAssets(textures);
        files.putInternal(
                "scenes/emitters.json",
                "{\"schemaVersion\":1,\"name\":\"Emitters\",\"nodes\":["
                        + "{\"name\":\"sparks2d\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Emitter2D\",\"texture\":\"textures/spark.png\",\"pass\":\"WORLD\",\"maxParticles\":256,\"emitting\":true,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"sparks3d\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":0.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"Emitter3D\",\"texture\":\"textures/spark3d.png\",\"maxParticles\":256,\"emitting\":true,\"billboard\":true,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"dup\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Emitter2D\",\"texture\":\"textures/spark.png\",\"pass\":\"WORLD\",\"maxParticles\":256,\"emitting\":true,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"blank\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":2.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Emitter2D\",\"texture\":\"   \",\"pass\":\"WORLD\",\"maxParticles\":256,\"emitting\":true,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":3.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"hero.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        textures.putTexture("textures/spark.png");
        textures.putTexture("textures/spark3d.png");
        textures.putTexture("hero.png");

        FakeScenes scenes = new FakeScenes(files, textures, assets);
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/emitters.json");

        assertEquals("Emitters", scenes.current().name);
        Set<String> preloaded = new HashSet<String>();
        for (FakeTextures.Command cmd : textures.commands()) {
            if (cmd.kind == FakeTextures.Command.Kind.PRELOAD) {
                preloaded.add(cmd.path);
            }
        }
        assertEquals(
                setOf("textures/spark.png", "textures/spark3d.png", "hero.png"), preloaded);
        assertFalse(preloaded.contains("   "));
        assertFalse(preloaded.contains(""));
    }

    @Test
    void pathLoadPreloadsDistinctAlbedoMapKeysWithSprites() {
        FakeFiles files = new FakeFiles();
        FakeTextures textures = new FakeTextures();
        FakeAssets assets = new FakeAssets(textures);
        files.putInternal(
                "scenes/maps.json",
                "{\"schemaVersion\":1,\"name\":\"Maps\",\"nodes\":["
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"hero.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"mesh\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":0.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/demo.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"albedoMap\":\"meshes/demo_checker.png\",\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"dup\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":1.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/other.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"albedoMap\":\"meshes/demo_checker.png\",\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]},"
                        + "{\"name\":\"blankMap\",\"components\":["
                        + "{\"type\":\"Transform3D\",\"x\":2.0,\"y\":0.0,\"z\":0.0,\"rotationX\":0.0,\"rotationY\":0.0,\"rotationZ\":0.0,\"scale\":1.0,\"visible\":true},"
                        + "{\"type\":\"MeshInstance3D\",\"mesh\":\"meshes/blankmap.gltf\",\"albedoR\":1.0,\"albedoG\":1.0,\"albedoB\":1.0,\"albedoA\":1.0,\"albedoMap\":\"  \",\"emissiveR\":0.0,\"emissiveG\":0.0,\"emissiveB\":0.0,\"emissiveA\":1.0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        textures.putTexture("hero.png");
        textures.putTexture("meshes/demo_checker.png");
        assets.putMesh("meshes/demo.gltf");
        assets.putMesh("meshes/other.gltf");
        assets.putMesh("meshes/blankmap.gltf");

        FakeScenes scenes = new FakeScenes(files, textures, assets);
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/maps.json");

        assertEquals("Maps", scenes.current().name);
        Set<String> preloaded = new HashSet<String>();
        for (FakeTextures.Command cmd : textures.commands()) {
            if (cmd.kind == FakeTextures.Command.Kind.PRELOAD) {
                preloaded.add(cmd.path);
            }
        }
        assertEquals(setOf("hero.png", "meshes/demo_checker.png"), preloaded);
    }

    @Test
    void unloadClearsCurrentAndSceneWalkYieldsNoSpriteCommands() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal(
                "scenes/a.json",
                "{\"schemaVersion\":1,\"name\":\"A\",\"nodes\":["
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":null,\"r\":1.0,\"g\":0.0,\"b\":0.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        assertFalse(SceneWalk.collectDrawCommands(scenes.current()).isEmpty());

        scenes.unload();

        assertNull(scenes.current());
        assertTrue(SceneWalk.collectDrawCommands(scenes.current()).isEmpty());
        assertTrue(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.UNLOAD),
                "expected UNLOAD: " + scenes.commands());
        assertTrue(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.EXIT),
                "expected EXIT on unload: " + scenes.commands());
    }

    @Test
    void failedLoadAfterAThrowsKeepsCurrentAAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        assertEquals("A", sceneA.name);
        int commandsBeforeFail = scenes.commands().size();

        String missing = "scenes/missing.json";
        EngineException thrown = assertThrows(EngineException.class, () -> scenes.load(missing));
        assertTrue(thrown.getMessage().contains(missing), thrown.getMessage());
        assertSame(sceneA, scenes.current());

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(
                containsFailKeep(commands, missing),
                "expected FAIL_KEEP_PREVIOUS for " + missing + ": " + commands);
        assertEquals(
                commandsBeforeFail + 2,
                commands.size(),
                "LOAD + FAIL_KEEP only; no EXIT/ENTER on fail: " + commands);
    }

    @Test
    void preloadFailureAfterSuccessfulDecodeKeepsCurrentAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        String texturedPath = "scenes/missing-texture.json";
        services.files().putInternal(
                texturedPath,
                "{\"schemaVersion\":1,\"name\":\"NeedsTex\",\"nodes\":["
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"missing-hero.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        // Intentionally do not seed missing-hero.png on FakeTextures.
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        assertEquals("A", sceneA.name);
        int commandsBeforeFail = scenes.commands().size();

        EngineException thrown =
                assertThrows(EngineException.class, () -> scenes.load(texturedPath));
        assertTrue(thrown.getMessage().contains(texturedPath), thrown.getMessage());
        assertSame(sceneA, scenes.current());

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(
                containsFailKeep(commands, texturedPath),
                "expected FAIL_KEEP_PREVIOUS for " + texturedPath + ": " + commands);
        assertEquals(
                commandsBeforeFail + 2,
                commands.size(),
                "LOAD + FAIL_KEEP only; no EXIT/ENTER on fail: " + commands);
    }

    @Test
    void rootsReflectsSoleLiveRootAfterLoadSwitchAndUnload() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.files().putInternal("scenes/b.json", SCENE_B_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        assertTrue(scenes.roots().isEmpty());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        assertEquals(1, scenes.roots().size());
        assertSame(sceneA, scenes.roots().get(0));
        assertSame(sceneA, scenes.current());

        scenes.load("scenes/b.json");
        Scene sceneB = scenes.current();
        assertEquals(1, scenes.roots().size());
        assertSame(sceneB, scenes.roots().get(0));

        scenes.unload();
        assertNull(scenes.current());
        assertTrue(scenes.roots().isEmpty());
    }

    @Test
    void setCurrentRejectsNonLiveSceneAndLeavesActiveUnchanged() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        Scene stranger = new Scene("stranger");

        EngineException thrown =
                assertThrows(EngineException.class, () -> scenes.setCurrent(stranger));
        assertTrue(
                thrown.getMessage() != null && thrown.getMessage().length() > 0,
                "message should explain non-live setCurrent");
        assertSame(sceneA, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertSame(sceneA, scenes.roots().get(0));
    }

    @Test
    void additiveAddKeepsBaseLiveAndRecordsAddWithoutExitOfBase() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        services.files().putInternal(
                "scenes/chunk.json",
                "{\"schemaVersion\":1,\"name\":\"Chunk\",\"nodes\":[]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        scenes.clear();

        SceneInstance chunk = scenes.add("scenes/chunk.json");

        assertEquals(2, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(chunk.scene(), scenes.roots().get(1));
        assertSame(base, scenes.current());
        assertEquals("Chunk", chunk.scene().name);

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(containsKind(commands, FakeScenes.Command.Kind.ADD), "expected ADD: " + commands);
        assertFalse(containsExitFor(commands, base), "base must not EXIT on add: " + commands);
        assertTrue(containsEnterNamed(commands, "Chunk"), "expected ENTER for chunk: " + commands);
    }

    @Test
    void packThenInstanceTwiceUnderParentRecordsPackAndTwoInstances() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal(
                "scenes/base.json",
                "{\"schemaVersion\":1,\"name\":\"Base\",\"nodes\":["
                        + "{\"name\":\"spawn\",\"components\":[],\"children\":[]}"
                        + "]}");
        services.files().putInternal(
                "scenes/enemy.json",
                "{\"schemaVersion\":1,\"name\":\"Enemy\",\"nodes\":["
                        + "{\"name\":\"body\",\"components\":[],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        Node spawn = base.nodes.get(0);
        scenes.clear();

        PackedScene enemy = scenes.pack("scenes/enemy.json");
        SceneInstance a = scenes.instance(enemy, spawn);
        SceneInstance b = scenes.instance(enemy, spawn);

        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertTrue(a.root() != null && b.root() != null);
        assertTrue(a.root() != b.root(), "distinct grafted roots");
        assertEquals(2, spawn.children.size());
        assertSame(a.root(), spawn.children.get(0));
        assertSame(b.root(), spawn.children.get(1));

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(containsKind(commands, FakeScenes.Command.Kind.PACK), "expected PACK: " + commands);
        assertEquals(2, countKind(commands, FakeScenes.Command.Kind.INSTANCE));
        assertFalse(containsExitFor(commands, base), "base must stay live: " + commands);
    }

    @Test
    void disposeAdditiveChunkLeavesBaseAndRecordsUnloadInstance() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        services.files().putInternal(
                "scenes/chunk.json",
                "{\"schemaVersion\":1,\"name\":\"Chunk\",\"nodes\":[]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        SceneInstance chunk = scenes.add("scenes/chunk.json");
        Scene chunkScene = chunk.scene();
        scenes.clear();

        chunk.dispose();

        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(base, scenes.current());
        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(
                containsKind(commands, FakeScenes.Command.Kind.UNLOAD_INSTANCE),
                "expected UNLOAD_INSTANCE: " + commands);
        assertTrue(containsExitFor(commands, chunkScene), "chunk should EXIT: " + commands);
        assertFalse(containsExitFor(commands, base), "base must not EXIT: " + commands);
    }

    @Test
    void pathReplaceAfterAddCascadesExitOfEveryLiveRoot() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        services.files().putInternal(
                "scenes/chunk.json",
                "{\"schemaVersion\":1,\"name\":\"Chunk\",\"nodes\":[]}");
        services.files().putInternal("scenes/next.json", SCENE_B_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        SceneInstance chunk = scenes.add("scenes/chunk.json");
        Scene chunkScene = chunk.scene();
        scenes.clear();

        scenes.load("scenes/next.json");

        assertEquals(1, scenes.roots().size());
        assertEquals("B", scenes.current().name);
        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(containsExitFor(commands, base), "expected EXIT for base: " + commands);
        assertTrue(containsExitFor(commands, chunkScene), "expected EXIT for chunk: " + commands);
        assertTrue(containsEnterNamed(commands, "B"), "expected ENTER for next: " + commands);
    }

    @Test
    void instanceRejectsParentNotUnderLiveRootsWithoutPartialAttach() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal(
                "scenes/base.json",
                "{\"schemaVersion\":1,\"name\":\"Base\",\"nodes\":["
                        + "{\"name\":\"spawn\",\"components\":[],\"children\":[]}"
                        + "]}");
        services.files().putInternal(
                "scenes/enemy.json",
                "{\"schemaVersion\":1,\"name\":\"Enemy\",\"nodes\":["
                        + "{\"name\":\"body\",\"components\":[],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        Node orphan = new Node("orphan");
        PackedScene enemy = scenes.pack("scenes/enemy.json");
        scenes.clear();

        EngineException thrown =
                assertThrows(EngineException.class, () -> scenes.instance(enemy, orphan));
        assertTrue(
                thrown.getMessage() != null && thrown.getMessage().length() > 0,
                "message should explain non-live graft parent");
        assertEquals(0, orphan.children.size(), "must not partially attach under orphan parent");
        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertTrue(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.INSTANCE),
                "INSTANCE kind still recorded before reject: " + scenes.commands());
        assertFalse(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.ENTER),
                "no ENTER on rejected graft: " + scenes.commands());
    }

    @Test
    void addSceneClonesSoAuthorMutationsAndSecondAddDoNotShareIdentity() {
        FakeEngineServices services = new FakeEngineServices();
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        Scene author = new Scene("shared");
        Node marker = new Node("marker");
        author.nodes.add(marker);

        SceneInstance first = scenes.add(author);
        SceneInstance second = scenes.add(author);

        assertTrue(first.scene() != author, "add(Scene) must register a clone, not author identity");
        assertTrue(second.scene() != author, "second add must also clone");
        assertTrue(first.scene() != second.scene(), "each add must be a distinct live root");
        assertEquals(2, scenes.roots().size());
        assertSame(first.scene(), scenes.roots().get(0));
        assertSame(second.scene(), scenes.roots().get(1));

        author.name = "mutated";
        author.nodes.clear();
        assertEquals("shared", first.scene().name);
        assertEquals(1, first.scene().nodes.size());
        assertEquals("marker", first.scene().nodes.get(0).name);
    }

    @Test
    void cascadeEndHooksSeeEmptyRootsOnUnloadAndReplace() {
        FakeEngineServices services = new FakeEngineServices();
        FakeScenes scenes = services.scenes();
        final AtomicReference<List<Scene>> rootsDuringEnd = new AtomicReference<List<Scene>>();
        scenes.addCascadeEndHook(
                new SceneCascadeEndHook() {
                    @Override
                    public void onCascadeEnd() {
                        rootsDuringEnd.set(scenes.roots());
                    }
                });

        Scene base = new Scene("base");
        Scene chunk = new Scene("chunk");
        scenes.switchTo(base);
        scenes.registerLiveRoot(chunk);

        scenes.switchTo(new Scene("next"));
        assertTrue(
                rootsDuringEnd.get() != null && rootsDuringEnd.get().isEmpty(),
                "replace cascade-end must see empty roots(): " + rootsDuringEnd.get());

        rootsDuringEnd.set(null);
        scenes.registerLiveRoot(new Scene("extra"));
        scenes.unload();
        assertTrue(
                rootsDuringEnd.get() != null && rootsDuringEnd.get().isEmpty(),
                "unload cascade-end must see empty roots(): " + rootsDuringEnd.get());
    }

    @Test
    void disposeAfterCascadeIsNoOpWithoutSecondExit() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        services.files().putInternal(
                "scenes/chunk.json",
                "{\"schemaVersion\":1,\"name\":\"Chunk\",\"nodes\":[]}");
        services.files().putInternal("scenes/next.json", SCENE_B_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        SceneInstance chunk = scenes.add("scenes/chunk.json");
        Scene chunkScene = chunk.scene();
        scenes.clear();

        scenes.load("scenes/next.json");
        int exitsAfterCascade = countExitFor(scenes.commands(), chunkScene);
        assertEquals(1, exitsAfterCascade, "cascade should EXIT chunk once: " + scenes.commands());
        scenes.clear();

        chunk.dispose();

        assertEquals(
                0,
                countExitFor(scenes.commands(), chunkScene),
                "stale dispose must not EXIT again: " + scenes.commands());
        assertFalse(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.UNLOAD_INSTANCE),
                "stale dispose must not record UNLOAD_INSTANCE: " + scenes.commands());
        assertEquals(1, scenes.roots().size());
        assertEquals("B", scenes.current().name);
    }

    @Test
    void failedAddKeepsPriorLiveSetAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        int commandsBeforeFail = scenes.commands().size();
        String missing = "scenes/missing-chunk.json";

        EngineException thrown = assertThrows(EngineException.class, () -> scenes.add(missing));
        assertTrue(thrown.getMessage().contains(missing), thrown.getMessage());
        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(
                containsFailKeep(commands, missing),
                "expected FAIL_KEEP_PREVIOUS for " + missing + ": " + commands);
        assertFalse(containsExitFor(commands, base), "base must not EXIT on fail: " + commands);
        assertEquals(
                commandsBeforeFail + 2,
                commands.size(),
                "ADD + FAIL_KEEP only: " + commands);
    }

    @Test
    void preloadFailureOnAddKeepsPriorLiveSetAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        String texturedPath = "scenes/missing-texture-chunk.json";
        services.files().putInternal(
                texturedPath,
                "{\"schemaVersion\":1,\"name\":\"NeedsTex\",\"nodes\":["
                        + "{\"name\":\"hero\",\"components\":["
                        + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                        + "{\"type\":\"Sprite\",\"texture\":\"missing-hero.png\",\"r\":1.0,\"g\":1.0,\"b\":1.0,\"a\":1.0,\"layer\":0,\"visible\":true}"
                        + "],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();

        EngineException thrown =
                assertThrows(EngineException.class, () -> scenes.add(texturedPath));
        assertTrue(thrown.getMessage().contains(texturedPath), thrown.getMessage());
        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertTrue(containsFailKeep(scenes.commands(), texturedPath));
        assertFalse(containsExitFor(scenes.commands(), base));
    }

    @Test
    void failedPackKeepsPriorLiveSetAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        String missing = "scenes/missing-pack.json";

        EngineException thrown = assertThrows(EngineException.class, () -> scenes.pack(missing));
        assertTrue(thrown.getMessage().contains(missing), thrown.getMessage());
        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertTrue(containsFailKeep(scenes.commands(), missing));
        assertFalse(containsExitFor(scenes.commands(), base));
    }

    @Test
    void failedInstanceKeepsPriorLiveSetAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        String missing = "scenes/missing-instance.json";

        EngineException thrown =
                assertThrows(EngineException.class, () -> scenes.instance(missing, null));
        assertTrue(thrown.getMessage().contains(missing), thrown.getMessage());
        assertSame(base, scenes.current());
        assertEquals(1, scenes.roots().size());
        assertTrue(containsFailKeep(scenes.commands(), missing));
        assertFalse(containsExitFor(scenes.commands(), base));
    }

    @Test
    void setCurrentRecordsSetCurrentKindOnSuccess() {
        FakeEngineServices services = new FakeEngineServices();
        FakeScenes scenes = services.scenes();

        Scene base = new Scene("base");
        Scene chunk = new Scene("chunk");
        scenes.switchTo(base);
        scenes.registerLiveRoot(chunk);
        scenes.clear();

        scenes.setCurrent(chunk);

        assertSame(chunk, scenes.current());
        assertTrue(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.SET_CURRENT),
                "expected SET_CURRENT: " + scenes.commands());
    }

    @Test
    void disposeGraftedInstanceDetachesFromParentIdempotently() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal(
                "scenes/base.json",
                "{\"schemaVersion\":1,\"name\":\"Base\",\"nodes\":["
                        + "{\"name\":\"spawn\",\"components\":[],\"children\":[]}"
                        + "]}");
        services.files().putInternal(
                "scenes/enemy.json",
                "{\"schemaVersion\":1,\"name\":\"Enemy\",\"nodes\":["
                        + "{\"name\":\"body\",\"components\":[],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        Node spawn = base.nodes.get(0);
        PackedScene enemy = scenes.pack("scenes/enemy.json");
        SceneInstance a = scenes.instance(enemy, spawn);
        SceneInstance b = scenes.instance(enemy, spawn);
        scenes.clear();

        a.dispose();
        a.dispose();

        assertEquals(1, spawn.children.size());
        assertSame(b.root(), spawn.children.get(0));
        assertSame(base, scenes.current());
        assertTrue(containsKind(scenes.commands(), FakeScenes.Command.Kind.UNLOAD_INSTANCE));
    }

    @Test
    void instanceWithNullParentRegistersNewLiveRoot() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/base.json", SCENE_A_JSON);
        services.files().putInternal(
                "scenes/prefab.json",
                "{\"schemaVersion\":1,\"name\":\"Prefab\",\"nodes\":[]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/base.json");
        Scene base = scenes.current();
        scenes.clear();

        SceneInstance prefab = scenes.instance("scenes/prefab.json", null);

        assertEquals(2, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(prefab.scene(), scenes.roots().get(1));
        assertSame(base, scenes.current());
        assertTrue(containsKind(scenes.commands(), FakeScenes.Command.Kind.INSTANCE));
        assertFalse(containsExitFor(scenes.commands(), base));
    }

    @Test
    void registerLiveRootAppendsInInsertOrderAndSetCurrentSwitchesActive() {
        FakeEngineServices services = new FakeEngineServices();
        FakeScenes scenes = services.scenes();

        Scene base = new Scene("base");
        Scene chunk = new Scene("chunk");
        scenes.switchTo(base);
        scenes.registerLiveRoot(chunk);

        assertEquals(2, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(chunk, scenes.roots().get(1));
        assertSame(base, scenes.current());

        scenes.setCurrent(chunk);
        assertSame(chunk, scenes.current());
        assertEquals(2, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(chunk, scenes.roots().get(1));
    }

    @Test
    void replaceCascadesExitOfEveryLiveRootThenSoleNextIsActive() {
        FakeEngineServices services = new FakeEngineServices();
        FakeScenes scenes = services.scenes();

        Scene base = new Scene("base");
        Scene chunk = new Scene("chunk");
        Scene next = new Scene("next");
        scenes.switchTo(base);
        scenes.registerLiveRoot(chunk);
        scenes.clear();

        scenes.switchTo(next);

        assertEquals(1, scenes.roots().size());
        assertSame(next, scenes.roots().get(0));
        assertSame(next, scenes.current());
        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(containsExitFor(commands, base), "expected EXIT for base: " + commands);
        assertTrue(containsExitFor(commands, chunk), "expected EXIT for chunk: " + commands);
        assertTrue(containsEnterNamed(commands, "next"), "expected ENTER for next: " + commands);
    }

    @Test
    void undecodableLoadAfterAThrowsKeepsCurrentAAndRecordsFailKeep() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        String badPath = "scenes/bad.json";
        services.files().putInternal(
                badPath,
                "{\"schemaVersion\":1,\"name\":\"Bad\",\"nodes\":["
                        + "{\"name\":\"n\",\"components\":[{\"type\":\"java.lang.Object\"}],\"children\":[]}"
                        + "]}");
        FakeScenes scenes = services.scenes();
        scenes.setRegistry(ComponentRegistries.builtins());

        scenes.load("scenes/a.json");
        Scene sceneA = scenes.current();
        assertEquals("A", sceneA.name);
        int commandsBeforeFail = scenes.commands().size();

        EngineException thrown = assertThrows(EngineException.class, () -> scenes.load(badPath));
        assertTrue(thrown.getMessage().contains(badPath), thrown.getMessage());
        assertSame(sceneA, scenes.current());

        List<FakeScenes.Command> commands = scenes.commands();
        assertTrue(
                containsFailKeep(commands, badPath),
                "expected FAIL_KEEP_PREVIOUS for " + badPath + ": " + commands);
        assertEquals(
                commandsBeforeFail + 2,
                commands.size(),
                "LOAD + FAIL_KEEP only; no EXIT/ENTER on fail: " + commands);
    }

    private static boolean containsExitFor(List<FakeScenes.Command> commands, Scene scene) {
        return countExitFor(commands, scene) > 0;
    }

    private static int countExitFor(List<FakeScenes.Command> commands, Scene scene) {
        int count = 0;
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.EXIT && cmd.scene == scene) {
                count++;
            }
        }
        return count;
    }

    private static boolean containsEnterNamed(List<FakeScenes.Command> commands, String name) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.ENTER
                    && cmd.scene != null
                    && name.equals(cmd.scene.name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsFailKeep(List<FakeScenes.Command> commands, String path) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.FAIL_KEEP_PREVIOUS && path.equals(cmd.path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsKind(List<FakeScenes.Command> commands, FakeScenes.Command.Kind kind) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static int countKind(List<FakeScenes.Command> commands, FakeScenes.Command.Kind kind) {
        int count = 0;
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == kind) {
                count++;
            }
        }
        return count;
    }

    private static Set<String> setOf(String... values) {
        Set<String> set = new HashSet<String>();
        for (String value : values) {
            set.add(value);
        }
        return set;
    }
}
