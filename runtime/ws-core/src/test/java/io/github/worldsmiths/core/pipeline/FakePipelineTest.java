package io.github.worldsmiths.core.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class FakePipelineTest {

    @Test
    void pipelineReturnsNonNullStableIdentity() {
        FakeEngineServices services = new FakeEngineServices();

        Pipeline first = services.pipeline();
        Pipeline second = services.pipeline();

        assertNotNull(first);
        assertSame(first, second);
        assertTrue(first instanceof FakePipeline);
    }

    @Test
    void runFrameWithTintAndHookRecordsWorldThenPostThenOverlayByIndex() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        RecordingGame game = new RecordingGame();
        AtomicBoolean hookRan = new AtomicBoolean(false);

        pipeline.setStockTint(0.2f, 0.4f, 1.0f, 0.35f);
        pipeline.addHook(
                PipelineStage.AFTER_POST,
                ctx -> {
                    hookRan.set(true);
                    assertEquals(1f / 60f, ctx.delta(), 1e-5f);
                });

        pipeline.runFrame(game, 1f / 60f);

        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(FakePipeline.Command.Kind.SET_STOCK_TINT, commands.get(0).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_WORLD, commands.get(1).kind);
        assertEquals(FakePipeline.Command.Kind.POST_TINT, commands.get(2).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_OVERLAY, commands.get(3).kind);
        assertEquals(4, commands.size());
        assertEquals(Arrays.asList("update", "render", "renderOverlay"), game.calls);
        assertTrue(hookRan.get());
    }

    @Test
    void runFrameWorldPassExtraRunsAfterRenderBeforeOverlayWithoutStickySetter() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        final List<String> timeline = new ArrayList<String>();

        pipeline.runFrame(
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {
                        timeline.add("update");
                    }

                    @Override
                    public void render() {
                        timeline.add("render");
                    }

                    @Override
                    public void renderOverlay() {
                        timeline.add("renderOverlay");
                    }
                },
                1f / 60f,
                new Runnable() {
                    @Override
                    public void run() {
                        timeline.add("worldExtra");
                    }
                });

        assertEquals(
                Arrays.asList("update", "render", "worldExtra", "renderOverlay"), timeline);

        pipeline.runFrame(
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {
                        timeline.add("update2");
                    }

                    @Override
                    public void render() {
                        timeline.add("render2");
                    }

                    @Override
                    public void renderOverlay() {
                        timeline.add("overlay2");
                    }
                },
                0.016f,
                null);

        assertEquals(
                Arrays.asList(
                        "update",
                        "render",
                        "worldExtra",
                        "renderOverlay",
                        "update2",
                        "render2",
                        "overlay2"),
                timeline);
    }

    @Test
    void forceFailConfigureThrowsEngineExceptionAndDoesNotStickPostOnLaterRunFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        RecordingGame game = new RecordingGame();

        pipeline.forceStockTintConfigureFailure(true);

        assertThrows(
                EngineException.class, () -> pipeline.setStockTint(0.2f, 0.4f, 1.0f, 0.35f));
        assertFalse(pipeline.stockTintEnabled());
        assertTrue(pipeline.commands().isEmpty());

        pipeline.runFrame(game, 1f / 60f);

        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(FakePipeline.Command.Kind.PASS_WORLD, commands.get(0).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_OVERLAY, commands.get(1).kind);
        assertEquals(2, commands.size());
        for (FakePipeline.Command command : commands) {
            assertFalse(
                    command.kind == FakePipeline.Command.Kind.POST_TINT,
                    "failed configure must not leave sticky POST");
        }
    }

    @Test
    void onResizeThenRunFrameRecordsRecreateBeforePassKinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        RecordingGame game = new RecordingGame();

        pipeline.setStockTint(0.1f, 0.2f, 0.3f, 0.4f);
        pipeline.onResize(1280, 720);
        pipeline.runFrame(game, 0.016f);

        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(FakePipeline.Command.Kind.SET_STOCK_TINT, commands.get(0).kind);
        assertEquals(FakePipeline.Command.Kind.RESIZE_RECREATE, commands.get(1).kind);
        assertEquals(1280, commands.get(1).width);
        assertEquals(720, commands.get(1).height);
        assertEquals(FakePipeline.Command.Kind.PASS_WORLD, commands.get(2).kind);
        assertEquals(FakePipeline.Command.Kind.POST_TINT, commands.get(3).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_OVERLAY, commands.get(4).kind);
        assertEquals(5, commands.size());
    }

    private static final class RecordingGame implements WorldsmithsGame {
        final List<String> calls = new ArrayList<String>();

        @Override
        public void create(EngineServices services) {}

        @Override
        public void update(float delta) {
            calls.add("update");
        }

        @Override
        public void render() {
            calls.add("render");
        }

        @Override
        public void renderOverlay() {
            calls.add("renderOverlay");
        }
    }
}
