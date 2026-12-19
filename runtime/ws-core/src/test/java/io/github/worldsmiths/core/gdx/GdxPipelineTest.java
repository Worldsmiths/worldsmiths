package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeScheduleSeq;
import io.github.worldsmiths.core.FakeTextures;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.animation.Ease;
import io.github.worldsmiths.core.animation.FakeAnimation;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.FakePhysics;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import io.github.worldsmiths.core.viewport.FakeViewport;
import io.github.worldsmiths.core.viewport.PresentRect;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntSupplier;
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
        assertFalse(gpu.events.contains("present"));
    }

    @Test
    void runFrameFlushesImmediate2dAfterWorldRenderAndAfterOverlay() {
        RecordingGpu gpu = new RecordingGpu();
        GdxPipeline pipeline = new GdxPipeline(gpu);
        final List<String> timeline = new ArrayList<String>();
        pipeline.setImmediate2dFlush(
                new Runnable() {
                    @Override
                    public void run() {
                        timeline.add("flush");
                    }
                });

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
                0.016f,
                new Runnable() {
                    @Override
                    public void run() {
                        timeline.add("retained");
                    }
                });

        assertEquals(
                Arrays.asList(
                        "update", "render", "flush", "retained", "renderOverlay", "flush"),
                timeline);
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
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("present"));
        assertEquals(Arrays.asList(0, 0, 1280, 720), gpu.presentDests.get(0));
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
                1f / 60f,
                new Runnable() {
                    @Override
                    public void run() {
                        timeline.add("worldExtra");
                    }
                });

        assertEquals(
                Arrays.asList("update", "render", "worldExtra", "renderOverlay", "hook"), timeline);
        assertTrue(gpu.events.indexOf("beginWorld") < gpu.events.indexOf("endWorld"));
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("present"));
        assertEquals(Arrays.asList(0, 0, 800, 600), gpu.presentDests.get(0));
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
        assertFalse(gpu.events.contains("present"));
        assertFalse(gpu.events.contains("ensureSize"));
    }

    @Test
    void fixedRenderResolutionEnsureSizeAndPresentDestWithTint() {
        RecordingGpu gpu = new RecordingGpu();
        FakeViewport viewport = new FakeViewport();
        viewport.setRenderResolution(960, 540);
        viewport.onWindowResize(1280, 720);
        GdxPipeline pipeline = new GdxPipeline(gpu, null, viewport);
        RecordingGame game = new RecordingGame();

        pipeline.setStockTint(0.1f, 0.2f, 0.3f, 0.4f);
        pipeline.onResize(viewport.renderWidth(), viewport.renderHeight());
        pipeline.runFrame(game, 0.016f);

        assertEquals(Arrays.asList(960, 540), gpu.ensureSizes.get(0));
        assertTrue(gpu.events.indexOf("ensureSize") < gpu.events.indexOf("beginWorld"));
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("present"));
        PresentRect expected = viewport.presentRect();
        assertEquals(
                Arrays.asList(expected.x, expected.y, expected.width, expected.height),
                gpu.presentDests.get(0));
        assertEquals(0.1f, gpu.lastTintR, 1e-5f);
        assertEquals(0.4f, gpu.lastTintA, 1e-5f);
    }

    @Test
    void tintOffWithFitStillEnsuresSizeAndPresentsDestRect() {
        RecordingGpu gpu = new RecordingGpu();
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(640, 480);
        viewport.onWindowResize(1280, 720);
        GdxPipeline pipeline = new GdxPipeline(gpu, null, viewport);
        RecordingGame game = new RecordingGame();

        assertFalse(pipeline.stockTintEnabled());
        pipeline.onResize(viewport.renderWidth(), viewport.renderHeight());
        pipeline.runFrame(game, 0.016f);

        assertEquals(
                Arrays.asList(viewport.renderWidth(), viewport.renderHeight()),
                gpu.ensureSizes.get(0));
        assertTrue(gpu.events.contains("beginWorld"));
        assertTrue(gpu.events.indexOf("endWorld") < gpu.events.indexOf("present"));
        PresentRect expected = viewport.presentRect();
        assertEquals(
                Arrays.asList(expected.x, expected.y, expected.width, expected.height),
                gpu.presentDests.get(0));
        assertEquals(0f, gpu.lastTintA, 1e-5f);
        assertEquals(Arrays.asList("update", "render", "renderOverlay"), game.calls);
        assertTrue(expected.width < 1280 || expected.height < 720, "FIT should letterbox");
    }

    @Test
    void tintOffWithFixedRenderStillEnsuresSizeAndPresents() {
        RecordingGpu gpu = new RecordingGpu();
        FakeViewport viewport = new FakeViewport();
        viewport.setRenderResolution(960, 540);
        viewport.onWindowResize(1280, 720);
        GdxPipeline pipeline = new GdxPipeline(gpu, null, viewport);
        RecordingGame game = new RecordingGame();

        pipeline.onResize(viewport.renderWidth(), viewport.renderHeight());
        pipeline.runFrame(game, 0.016f);

        assertEquals(Arrays.asList(960, 540), gpu.ensureSizes.get(0));
        assertTrue(gpu.events.contains("present"));
        PresentRect expected = viewport.presentRect();
        assertEquals(
                Arrays.asList(expected.x, expected.y, expected.width, expected.height),
                gpu.presentDests.get(0));
        assertEquals(0f, gpu.lastTintA, 1e-5f);
    }

    @Test
    void displayMatchedRenderConvertsThroughHdpiScaleForFboSize() {
        RecordingGpu gpu = new RecordingGpu();
        FakeViewport viewport = new FakeViewport();
        viewport.onWindowResize(1280, 720);
        GdxPipeline.HdpiScale scale2x =
                new GdxPipeline.HdpiScale() {
                    @Override
                    public int toBackBufferX(int logicalX) {
                        return logicalX * 2;
                    }

                    @Override
                    public int toBackBufferY(int logicalY) {
                        return logicalY * 2;
                    }
                };
        GdxPipeline pipeline = new GdxPipeline(gpu, null, viewport, scale2x);

        pipeline.setStockTint(1f, 1f, 1f, 0.5f);
        pipeline.onResize(viewport.renderWidth(), viewport.renderHeight());

        assertEquals(Arrays.asList(2560, 1440), gpu.ensureSizes.get(0));
    }

    @Test
    void fixedRenderResolutionSkipsHdpiConversionForFboSize() {
        RecordingGpu gpu = new RecordingGpu();
        FakeViewport viewport = new FakeViewport();
        viewport.setRenderResolution(960, 540);
        viewport.onWindowResize(1280, 720);
        GdxPipeline.HdpiScale scale2x =
                new GdxPipeline.HdpiScale() {
                    @Override
                    public int toBackBufferX(int logicalX) {
                        return logicalX * 2;
                    }

                    @Override
                    public int toBackBufferY(int logicalY) {
                        return logicalY * 2;
                    }
                };
        GdxPipeline pipeline = new GdxPipeline(gpu, null, viewport, scale2x);

        pipeline.setStockTint(1f, 1f, 1f, 0.5f);
        pipeline.onResize(viewport.renderWidth(), viewport.renderHeight());

        assertEquals(Arrays.asList(960, 540), gpu.ensureSizes.get(0));
    }

    @Test
    void runFrameRecordsPhysicsStepBeforeAnimationTickBeforeParticleUpdate() {
        FakeScheduleSeq scheduleSeq = new FakeScheduleSeq();
        FakePhysics physics = new FakePhysics(scheduleSeq);
        FakeAnimation animation = new FakeAnimation(scheduleSeq);
        FakeTextures textures = new FakeTextures();
        IntSupplier zero =
                new IntSupplier() {
                    @Override
                    public int getAsInt() {
                        return 0;
                    }
                };
        FakeParticles particles =
                new FakeParticles(textures, zero, zero, zero, zero, scheduleSeq);
        particles.putTexture("textures/spark.png");

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(10f, 1f).density(1f),
                new Transform2D(0f, 0f));
        animation.tweenTransform2D(new Transform2D(0f, 0f), 1f, 0f, 1f, Ease.LINEAR);
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();

        physics.clearCommands();
        animation.clearCommands();
        particles.clear();

        GdxPipeline pipeline =
                new GdxPipeline(
                        new RecordingGpu(),
                        physics,
                        animation,
                        particles,
                        null,
                        GdxPipeline.IdentityHdpiScale.INSTANCE);
        pipeline.runFrame(new RecordingGame(), 1f / 60f);

        FakePhysics.Command step = null;
        for (FakePhysics.Command c : physics.commands()) {
            if (c.kind == FakePhysics.Command.Kind.STEP) {
                step = c;
                break;
            }
        }
        FakeAnimation.Command tick = null;
        for (FakeAnimation.Command c : animation.commands()) {
            if (c.kind == FakeAnimation.Command.Kind.TICK) {
                tick = c;
                break;
            }
        }
        FakeParticles.Command update = null;
        for (FakeParticles.Command c : particles.commands()) {
            if (c.kind == FakeParticles.Command.Kind.UPDATE) {
                update = c;
                break;
            }
        }
        assertTrue(step != null, "expected physics STEP from GdxPipeline after-update");
        assertTrue(tick != null, "expected animation TICK from GdxPipeline after-update");
        assertTrue(update != null, "expected particle UPDATE from GdxPipeline after-update");
        assertTrue(
                step.scheduleIndex < tick.scheduleIndex,
                "physics STEP scheduleIndex "
                        + step.scheduleIndex
                        + " must precede animation TICK "
                        + tick.scheduleIndex);
        assertTrue(
                tick.scheduleIndex < update.scheduleIndex,
                "animation TICK scheduleIndex "
                        + tick.scheduleIndex
                        + " must precede particle UPDATE "
                        + update.scheduleIndex);
    }

    private static final class RecordingGpu implements GdxPipeline.Gpu {
        boolean failConfigure;
        boolean configured;
        final List<String> events = new ArrayList<String>();
        final List<List<Integer>> ensureSizes = new ArrayList<List<Integer>>();
        final List<List<Integer>> presentDests = new ArrayList<List<Integer>>();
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
        public void present(int destX, int destY, int destW, int destH, float r, float g, float b, float a) {
            events.add("present");
            presentDests.add(Arrays.asList(destX, destY, destW, destH));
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
