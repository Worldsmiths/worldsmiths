package io.github.worldsmiths.samples.postfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless post sample: create enables stock tint; Fake {@code runFrame} records world → post →
 * overlay by command index; Draw2D world and overlay draws are recorded.
 */
class PostfxGameTest {

    @Test
    void createEnablesTintAndRunFrameRecordsWorldPostOverlayOrder() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);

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
