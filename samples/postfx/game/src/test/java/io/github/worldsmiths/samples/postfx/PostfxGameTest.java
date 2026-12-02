package io.github.worldsmiths.samples.postfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless post sample: create enables stock tint; Fake {@code runFrame} records world → post →
 * overlay by command index; Draw2D world and overlay draws are recorded.
 */
class PostfxGameTest {

    @Test
    void createPlacesRetainedMarkerAtKnownLogicalCellsUnderFit() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.particles().putTexture(PostfxGame.SPARK_TEXTURE);

        PostfxGame game = new PostfxGame();
        game.create(services);

        assertEquals("FIT", game.modeLabel(), "create should start in FIT for viewport AT");
        assertEquals(
                io.github.worldsmiths.core.viewport.ScaleMode.FIT,
                services.viewport().scaleMode(),
                "viewport should be FIT");

        Scene scene = services.scenes().current();
        assertNotNull(scene, "create should switchTo a retained scene");
        Node marker = findNode(scene, "retained-marker");
        assertNotNull(marker, "scene should include retained FIT marker");
        Transform2D transform = marker.get(Transform2D.class);
        Sprite sprite = marker.get(Sprite.class);
        assertNotNull(transform);
        assertNotNull(sprite);
        assertEquals(PostfxGame.MARKER_CELL_X, transform.x, 0.001f);
        assertEquals(PostfxGame.MARKER_CELL_Y, transform.y, 0.001f);
        assertEquals(
                PostfxGame.MARKER_CELL_X * SceneWalk.CELL_SIZE,
                transform.x * SceneWalk.CELL_SIZE,
                0.001f,
                "marker logical X should be cell * CELL_SIZE");
        assertEquals(
                PostfxGame.MARKER_CELL_Y * SceneWalk.CELL_SIZE,
                transform.y * SceneWalk.CELL_SIZE,
                0.001f,
                "marker logical Y should be cell * CELL_SIZE");
        assertTrue(sprite.visible, "marker sprite should be visible");
    }

    @Test
    void createEmitsWorldAndOverlayParticleEmitters() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.particles().putTexture(PostfxGame.SPARK_TEXTURE);

        PostfxGame game = new PostfxGame();
        game.create(services);

        assertNotNull(game.worldSparks(), "create should emit WORLD 2D sparks for 05h AT");
        assertNotNull(game.overlaySparks(), "create should emit OVERLAY 2D sparks for 05h AT");
    }

    @Test
    void createEnablesTintAndRunFrameRecordsWorldPostOverlayOrder() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.particles().putTexture(PostfxGame.SPARK_TEXTURE);

        PostfxGame game = new PostfxGame();
        game.create(services);

        FakePipeline pipeline = services.pipeline();
        assertTrue(pipeline.stockTintEnabled(), "create should enable stock tint");
        assertEquals("FIT", game.modeLabel(), "create should start in FIT for viewport AT");
        assertEquals(
                io.github.worldsmiths.core.viewport.ScaleMode.FIT,
                services.viewport().scaleMode(),
                "viewport should be FIT");
        // Policy applies once a window size exists (listener / helper).
        services.viewport().onWindowResize(800, 600);
        assertEquals(PostfxGame.DESIGN_W, services.viewport().logicalWidth());
        assertEquals(PostfxGame.DESIGN_H, services.viewport().logicalHeight());
        List<FakePipeline.Command> afterCreate = pipeline.commands();
        assertEquals(FakePipeline.Command.Kind.SET_STOCK_TINT, afterCreate.get(0).kind);

        pipeline.clear();
        services.draw2d().clear();
        pipeline.runFrame(game, 1f / 60f);

        List<FakePipeline.Command> frame = pipeline.commands();
        int world = indexOf(frame, FakePipeline.Command.Kind.PASS_WORLD);
        int post = indexOf(frame, FakePipeline.Command.Kind.POST_TINT);
        int overlay = indexOf(frame, FakePipeline.Command.Kind.PASS_OVERLAY);
        assertTrue(world >= 0, "expected PASS_WORLD");
        assertTrue(post >= 0, "expected POST_TINT for configured tint");
        assertTrue(overlay >= 0, "expected PASS_OVERLAY");
        assertTrue(world < post, "world before post: world=" + world + " post=" + post);
        assertTrue(post < overlay, "post before overlay: post=" + post + " overlay=" + overlay);

        List<FakeDraw2D.Command> draws = services.draw2d().commands();
        assertTrue(containsRect(draws), "world/overlay should draw via Draw2D rect");
        assertTrue(game.drewWorld(), "render() should draw world content");
        assertTrue(game.drewOverlay(), "renderOverlay() should draw sharp UI");
    }

    @Test
    void underFitWorldOrthoMatchesLogicalAndOverlayMatchesGraphics() {
        FakeEngineServices services = new FakeEngineServices();
        // Window ≠ design so logical and graphics differ under FIT.
        services.graphics().setSize(1920, 1080);
        services.particles().putTexture(PostfxGame.SPARK_TEXTURE);

        PostfxGame game = new PostfxGame();
        game.create(services);
        services.viewport().onWindowResize(1920, 1080);

        int logicalW = services.viewport().logicalWidth();
        int logicalH = services.viewport().logicalHeight();
        assertEquals(PostfxGame.DESIGN_W, logicalW);
        assertEquals(PostfxGame.DESIGN_H, logicalH);
        assertTrue(
                logicalW != 1920 || logicalH != 1080,
                "FIT lock needs logical ≠ window so world/overlay orthos diverge");

        FakeDraw2D draw2d = services.draw2d();
        draw2d.clear();
        game.render();
        assertEquals(0f, draw2d.lastOrthoX(), 1e-5f);
        assertEquals(0f, draw2d.lastOrthoY(), 1e-5f);
        assertEquals(
                (float) logicalW,
                draw2d.lastOrthoWidth(),
                1e-5f,
                "world render ortho should match viewport logical width");
        assertEquals(
                (float) logicalH,
                draw2d.lastOrthoHeight(),
                1e-5f,
                "world render ortho should match viewport logical height");

        draw2d.clear();
        game.renderOverlay();
        assertEquals(0f, draw2d.lastOrthoX(), 1e-5f);
        assertEquals(0f, draw2d.lastOrthoY(), 1e-5f);
        assertEquals(
                1920f,
                draw2d.lastOrthoWidth(),
                1e-5f,
                "overlay ortho should match graphics width");
        assertEquals(
                1080f,
                draw2d.lastOrthoHeight(),
                1e-5f,
                "overlay ortho should match graphics height");
    }

    private static Node findNode(Scene scene, String name) {
        for (Node node : scene.nodes) {
            if (name.equals(node.name)) {
                return node;
            }
        }
        return null;
    }

    private static int indexOf(List<FakePipeline.Command> commands, FakePipeline.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static boolean containsRect(List<FakeDraw2D.Command> commands) {
        for (FakeDraw2D.Command command : commands) {
            if (command.kind == FakeDraw2D.Command.Kind.RECT) {
                return true;
            }
        }
        return false;
    }
}
