package io.github.worldsmiths.samples.additive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeScenes;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.RectDraw;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless additive hop matrix: FakeFiles seed + FakeInput drives replace (create load) → chunk →
 * pack+instance ×2 → overlay → selective unload → cascade replace; base survives until cascade.
 */
class AdditiveGameTest {

    static final String BASE_JSON =
            "{\"schemaVersion\":1,\"name\":\"Base\",\"nodes\":["
                    + "{\"name\":\"ground\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.15,\"g\":0.25,\"b\":0.55,\"a\":1.0,\"layer\":0,\"visible\":true}"
                    + "],\"children\":[]},"
                    + "{\"name\":\"spawn\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":0.5,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0}"
                    + "],\"children\":[]}"
                    + "]}";

    static final String CHUNK_JSON =
            "{\"schemaVersion\":1,\"name\":\"Chunk\",\"nodes\":["
                    + "{\"name\":\"tile\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":-1.5,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.1,\"g\":0.7,\"b\":0.65,\"a\":1.0,\"layer\":0,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    static final String PREFAB_JSON =
            "{\"schemaVersion\":1,\"name\":\"Prefab\",\"nodes\":["
                    + "{\"name\":\"body\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":0.5,\"scaleY\":0.5},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.9,\"g\":0.2,\"b\":0.55,\"a\":1.0,\"layer\":1,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    static final String OVERLAY_JSON =
            "{\"schemaVersion\":1,\"name\":\"Overlay\",\"nodes\":["
                    + "{\"name\":\"banner\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":1.5,\"rotation\":0.0,\"scaleX\":2.0,\"scaleY\":0.4},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.95,\"g\":0.9,\"b\":0.2,\"a\":0.85,\"layer\":10,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    static final String NEXT_JSON =
            "{\"schemaVersion\":1,\"name\":\"Next\",\"nodes\":["
                    + "{\"name\":\"finish\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.85,\"g\":0.45,\"b\":0.1,\"a\":1.0,\"layer\":0,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    @Test
    void fakeInputDrivesReplaceChunkPackInstanceOverlayUnloadAndCascade() {
        FakeEngineServices services = seededServices();
        AdditiveGame game = new AdditiveGame();
        game.create(services);

        FakeScenes scenes = services.scenes();
        Scene base = scenes.current();
        assertNotNull(base, "create must load the base (replace from empty)");
        assertEquals("Base", base.name);
        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertTrue(
                containsLoad(scenes.commands(), AdditiveGame.BASE_PATH),
                "expected LOAD " + AdditiveGame.BASE_PATH + ": " + scenes.commands());

        scenes.clear();

        // Hop 1: additive chunk — base stays live
        pressAdvance(services, game);
        assertEquals(2, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(base, scenes.current());
        assertEquals("Chunk", scenes.roots().get(1).name);
        assertTrue(containsKind(scenes.commands(), FakeScenes.Command.Kind.ADD));
        assertFalse(containsExitFor(scenes.commands(), base), "base must not EXIT on add");
        scenes.clear();

        // Hop 2: pack once + instance ×2 under spawn — base stays live
        Node spawn = findNamed(base, "spawn");
        assertNotNull(spawn);
        int childrenBefore = spawn.children.size();
        pressAdvance(services, game);
        assertSame(base, scenes.current());
        assertTrue(scenes.roots().contains(base));
        assertTrue(containsKind(scenes.commands(), FakeScenes.Command.Kind.PACK));
        assertEquals(2, countKind(scenes.commands(), FakeScenes.Command.Kind.INSTANCE));
        assertEquals(childrenBefore + 2, spawn.children.size());
        assertFalse(containsExitFor(scenes.commands(), base), "base must not EXIT on instance");
        assertPrefabDestFollowsScale(base);
        scenes.clear();

        // Hop 3: thin additive overlay — base stays live
        pressAdvance(services, game);
        assertTrue(scenes.roots().size() >= 3, "base + chunk + overlay");
        assertSame(base, scenes.roots().get(0));
        assertTrue(hasRootNamed(scenes.roots(), "Overlay"));
        assertTrue(containsKind(scenes.commands(), FakeScenes.Command.Kind.ADD));
        assertFalse(containsExitFor(scenes.commands(), base), "base must not EXIT on overlay");
        assertBannerDestFollowsScale(scenes.roots());
        scenes.clear();

        // Hop 4: selective unload — chunk/instances/overlay gone; base same identity
        pressAdvance(services, game);
        assertEquals(1, scenes.roots().size());
        assertSame(base, scenes.roots().get(0));
        assertSame(base, scenes.current());
        assertEquals(0, spawn.children.size(), "grafted instances disposed");
        assertTrue(
                containsKind(scenes.commands(), FakeScenes.Command.Kind.UNLOAD_INSTANCE),
                "expected UNLOAD_INSTANCE: " + scenes.commands());
        assertFalse(containsExitFor(scenes.commands(), base), "base must not EXIT on selective unload");
        scenes.clear();

        // Hop 5: cascade replace → next
        pressAdvance(services, game);
        assertEquals(1, scenes.roots().size());
        assertEquals("Next", scenes.current().name);
        assertTrue(containsExitFor(scenes.commands(), base), "cascade must EXIT base");
        assertTrue(containsLoad(scenes.commands(), AdditiveGame.NEXT_PATH));
        assertTrue(containsEnterNamed(scenes.commands(), "Next"));
    }

    private static void assertPrefabDestFollowsScale(Scene base) {
        List<RectDraw> draws = SceneWalk.collectDrawCommands(base);
        int scaled = 0;
        for (RectDraw draw : draws) {
            if (near(draw.r, 0.9f) && near(draw.g, 0.2f) && near(draw.b, 0.55f)) {
                assertEquals(1.0f * SceneWalk.CELL_SIZE, draw.x, 0.001f);
                assertEquals(0.5f * SceneWalk.CELL_SIZE, draw.y, 0.001f);
                assertEquals(0.5f * SceneWalk.CELL_SIZE, draw.width, 0.001f);
                assertEquals(0.5f * SceneWalk.CELL_SIZE, draw.height, 0.001f);
                scaled++;
            }
        }
        assertEquals(2, scaled, "two grafted prefab bodies should follow scale 0.5");
    }

    private static void assertBannerDestFollowsScale(List<Scene> roots) {
        boolean found = false;
        for (Scene root : roots) {
            List<RectDraw> draws = SceneWalk.collectDrawCommands(root);
            for (RectDraw draw : draws) {
                if (near(draw.r, 0.95f) && near(draw.g, 0.9f) && near(draw.b, 0.2f)) {
                    assertEquals(2.0f * SceneWalk.CELL_SIZE, draw.width, 0.001f);
                    assertEquals(0.4f * SceneWalk.CELL_SIZE, draw.height, 0.001f);
                    found = true;
                }
            }
        }
        assertTrue(found, "overlay banner dest should follow scale 2.0 x 0.4");
    }

    private static boolean near(float actual, float expected) {
        return Math.abs(actual - expected) < 0.001f;
    }

    private static void pressAdvance(FakeEngineServices services, AdditiveGame game) {
        services.input().setKeyDown(Key.SPACE, true);
        game.update(0f);
        services.input().setKeyDown(Key.SPACE, false);
        game.update(0f);
    }

    private static FakeEngineServices seededServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal(AdditiveGame.BASE_PATH, BASE_JSON);
        services.files().putInternal(AdditiveGame.CHUNK_PATH, CHUNK_JSON);
        services.files().putInternal(AdditiveGame.PREFAB_PATH, PREFAB_JSON);
        services.files().putInternal(AdditiveGame.OVERLAY_PATH, OVERLAY_JSON);
        services.files().putInternal(AdditiveGame.NEXT_PATH, NEXT_JSON);
        return services;
    }

    private static Node findNamed(Scene scene, String name) {
        for (Node node : scene.nodes) {
            if (name.equals(node.name)) {
                return node;
            }
        }
        return null;
    }

    private static boolean hasRootNamed(List<Scene> roots, String name) {
        for (Scene root : roots) {
            if (name.equals(root.name)) {
                return true;
            }
        }
        return false;
    }

    private static int countKind(List<FakeScenes.Command> commands, FakeScenes.Command.Kind kind) {
        int count = 0;
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == kind) {
                count += 1;
            }
        }
        return count;
    }

    private static boolean containsKind(List<FakeScenes.Command> commands, FakeScenes.Command.Kind kind) {
        return countKind(commands, kind) > 0;
    }

    private static boolean containsLoad(List<FakeScenes.Command> commands, String path) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.LOAD && path.equals(cmd.path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsExitFor(List<FakeScenes.Command> commands, Scene scene) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.EXIT && cmd.scene == scene) {
                return true;
            }
        }
        return false;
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
}
