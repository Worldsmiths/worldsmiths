package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxPipeline} coverage via injectable {@link GdxPipeline.Gpu} — no Application /
 * display / GL.
 */
class GdxPipelineTest {

    @Test
    void forceFailConfigureThrowsEngineExceptionAndDoesNotStickPost() {
        RecordingGpu gpu = new RecordingGpu();
        gpu.failConfigure = true;
        GdxPipeline pipeline = new GdxPipeline(gpu);
        RecordingGame game = new RecordingGame();

        assertThrows(
                EngineException.class, () -> pipeline.setStockTint(0.2f, 0.4f, 1.0f, 0.35f));
        assertFalse(pipeline.stockTintEnabled());
        assertFalse(gpu.configured);

        pipeline.runFrame(game, 1f / 60f);

        assertEquals(Arrays.asList("update", "render", "renderOverlay"), game.calls);
        assertFalse(gpu.events.contains("beginWorld"));
        assertFalse(gpu.events.contains("blitTinted"));
    }

    @Test
    void onResizeRecreatesTargetsThenRunFrameAppliesTint() {
        RecordingGpu gpu = new RecordingGpu();
        GdxPipeline pipeline = new GdxPipeline(gpu);
        RecordingGame game = new RecordingGame();

        pipeline.setStockTint(0.1f, 0.2f, 0.3f, 0.4f);
        pipeline.onResize(1280, 720);
        pipeline.runFrame(game, 0.016f);

        assertTrue(gpu.configured);
        assertEquals(Arrays.asList(1280, 720), gpu.ensureSizes.get(0));
        assertTrue(gpu.events.indexOf("ensureSize") < gpu.events.indexOf("beginWorld"));
        assertTrue(gpu.events.indexOf("beginWorld") < gpu.events.indexOf("endWorld"));
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("blitTinted"));
        assertEquals(0.1f, gpu.lastTintR, 1e-5f);
        assertEquals(0.2f, gpu.lastTintG, 1e-5f);
        assertEquals(0.3f, gpu.lastTintB, 1e-5f);
        assertEquals(0.4f, gpu.lastTintA, 1e-5f);
        assertEquals(Arrays.asList("update", "render", "renderOverlay"), game.calls);
    }

    @Test
    void runFrameWithTintCapturesWorldAppliesPostThenOverlayAndHooks() {
        RecordingGpu gpu = new RecordingGpu();
        GdxPipeline pipeline = new GdxPipeline(gpu);
        AtomicBoolean hookRan = new AtomicBoolean(false);
        final List<String> timeline = new ArrayList<String>();

        pipeline.setStockTint(1f, 0f, 0f, 0.5f);
        pipeline.setWorldPassExtra(
                new Runnable() {
                    @Override
                    public void run() {
                        timeline.add("worldExtra");
                    }
                });
        pipeline.addHook(
                PipelineStage.AFTER_POST,
                ctx -> {
                    hookRan.set(true);
                    timeline.add("hook");
                    assertEquals(1f / 60f, ctx.delta(), 1e-5f);
                });

        pipeline.onResize(800, 600);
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
                1f / 60f);

        assertEquals(
                Arrays.asList("update", "render", "worldExtra", "renderOverlay", "hook"), timeline);
        assertTrue(gpu.events.indexOf("beginWorld") < gpu.events.indexOf("endWorld"));
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("blitTinted"));
        assertTrue(hookRan.get());
    }

    @Test
    void postDisabledSkipsTintStillRunsWorldAndOverlay() {
        RecordingGpu gpu = new RecordingGpu();
        GdxPipeline pipeline = new GdxPipeline(gpu);
        RecordingGame game = new RecordingGame();

        pipeline.onResize(640, 480);
        pipeline.runFrame(game, 0.016f);

        assertEquals(Arrays.asList("update", "render", "renderOverlay"), game.calls);
        assertFalse(gpu.events.contains("beginWorld"));
        assertFalse(gpu.events.contains("blitTinted"));
        assertFalse(gpu.events.contains("ensureSize"));
    }

    private static final class RecordingGpu implements GdxPipeline.Gpu {
        boolean failConfigure;
        boolean configured;
        final List<String> events = new ArrayList<String>();
        final List<List<Integer>> ensureSizes = new ArrayList<List<Integer>>();
        float lastTintR;
        float lastTintG;
        float lastTintB;
        float lastTintA;

        @Override
        public void configureTint() {
            if (failConfigure) {
                throw new EngineException("forced tint configure failure");
            }
            configured = true;
            events.add("configure");
        }

        @Override
        public void ensureSize(int width, int height) {
            events.add("ensureSize");
            ensureSizes.add(Arrays.asList(width, height));
        }

        @Override
        public void beginWorldCapture() {
            events.add("beginWorld");
        }

        @Override
        public void endWorldCapture() {
            events.add("endWorld");
        }

        @Override
        public void blitTinted(float r, float g, float b, float a) {
            events.add("blitTinted");
            lastTintR = r;
            lastTintG = g;
            lastTintB = b;
            lastTintA = a;
        }

        @Override
        public void dispose() {
            events.add("dispose");
        }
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
