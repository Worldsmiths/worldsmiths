package io.github.worldsmiths.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.GL20;
import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeAssets;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.LoadHandle;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.gdx.SceneShapeRenderer;
import io.github.worldsmiths.core.gdx.ShapeDrawCommand;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class DesktopGameListenerTest {

    @Test
    void createPassesNonNullEngineServicesWithoutCreateScene() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, null, fake);

        listener.create();

        assertEquals(Arrays.asList("create"), game.calls);
        assertSame(fake, game.services);
        assertSame(game.sceneA, fake.scenes().current());
        assertNotNull(game.services.input());
        assertNotNull(game.services.clock());
        assertNotNull(game.services.graphics());
        assertNotNull(game.services.audio());
        assertNotNull(game.services.ui());
    }

    @Test
    void updateAndRenderForwardToTheGameWithoutStartingLwjgl() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, null, fake);
        listener.create();
        game.calls.clear();

        listener.updateAndRender(0.016f);

        assertEquals(Arrays.asList("update:0.016", "render"), game.calls);
    }

    @Test
    void updateAndRenderDrivesPipelineRunFrameWorldThenPostThenOverlayByIndex() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        AtomicBoolean hookRan = new AtomicBoolean(false);
        pipeline.setStockTint(0.2f, 0.4f, 1.0f, 0.35f);
        pipeline.addHook(
                PipelineStage.AFTER_POST,
                ctx -> {
                    hookRan.set(true);
                    assertEquals(0.016f, ctx.delta(), 1e-5f);
                });
        DesktopGameListener listener =
                new DesktopGameListener(game, SceneShapeRenderer.recordingOnly(), fake);
        listener.create();
        pipeline.clear();

        listener.updateAndRender(0.016f);

        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(FakePipeline.Command.Kind.PASS_WORLD, commands.get(0).kind);
        assertEquals(FakePipeline.Command.Kind.POST_TINT, commands.get(1).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_OVERLAY, commands.get(2).kind);
        assertEquals(3, commands.size());
        assertTrue(hookRan.get());
    }

    @Test
    void resizeDelegatesToPipelineOnResize() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        DesktopGameListener listener = new DesktopGameListener(game, null, fake);
        listener.create();
        pipeline.clear();
        fake.viewport().clear();
        game.calls.clear();

        listener.resize(1280, 720);

        assertEquals(1280, fake.graphics().getWidth());
        assertEquals(720, fake.graphics().getHeight());
        assertEquals(1, fake.viewport().commands().size());
        assertEquals(
                io.github.worldsmiths.core.viewport.FakeViewport.Command.Kind.WINDOW_RESIZE,
                fake.viewport().commands().get(0).kind);
        assertEquals(1280, fake.viewport().logicalWidth());
        assertEquals(720, fake.viewport().logicalHeight());
        assertEquals(1280, fake.viewport().renderWidth());
        assertEquals(720, fake.viewport().renderHeight());
        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(1, commands.size());
        assertEquals(FakePipeline.Command.Kind.RESIZE_RECREATE, commands.get(0).kind);
        assertEquals(1280, commands.get(0).width);
        assertEquals(720, commands.get(0).height);
        assertEquals(Arrays.asList("resize:1280x720"), game.calls);
    }

    @Test
    void resizeIgnoresNonPositiveWindowSize() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        DesktopGameListener listener = new DesktopGameListener(game, null, fake);
        listener.create();
        listener.resize(1280, 720);
        pipeline.clear();
        fake.viewport().clear();
        game.calls.clear();

        listener.resize(0, 720);
        listener.resize(1280, 0);

        assertEquals(1280, fake.graphics().getWidth());
        assertEquals(720, fake.graphics().getHeight());
        assertTrue(fake.viewport().commands().isEmpty());
        assertTrue(pipeline.commands().isEmpty());
        assertTrue(game.calls.isEmpty());
    }

    @Test
    void updateAndRenderPumpsAssetsBeforeGameUpdate() {
        final LoadHandle[] observed = new LoadHandle[1];
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {
                        ((FakeAssets) services.assets()).putTexture("textures/heavy.png");
                        observed[0] =
                                services.assets().request("textures/heavy.png", AssetKind.TEXTURE);
                        Scene scene = new Scene("async");
                        services.scenes().switchTo(scene);
                    }

                    @Override
                    public void update(float delta) {
                        assertEquals(LoadState.COMPLETE, observed[0].state());
                    }

                    @Override
                    public void render() {}
                };
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, null, fake);
        listener.create();
        assertEquals(LoadState.QUEUED, observed[0].state());

        listener.updateAndRender(0.016f);

        assertEquals(LoadState.COMPLETE, observed[0].state());
    }

    @Test
    void updateAndRenderDrawsCurrentSceneAfterGameRender() {
        RecordingGame game = new RecordingGame();
        Sprite sprite = new Sprite("head.png");
        sprite.r = 0.1f;
        sprite.g = 0.2f;
        sprite.b = 0.3f;
        sprite.a = 1f;
        game.sceneA.add(new Node("head").add(new Transform2D(1f, 2f)).add(sprite));

        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, recorder, fake);
        listener.create();

        listener.updateAndRender(0.016f);

        assertEquals(Arrays.asList("create", "update:0.016", "render"), game.calls);
        assertSame(fake, game.services);
        List<ShapeDrawCommand> draws = recorder.lastDrawCommands();
        assertEquals(1, draws.size());
        assertEquals("head.png", draws.get(0).textureKey);
        assertEquals(1f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
        assertEquals(0.1f, draws.get(0).r, 0.001f);
    }

    @Test
    void afterSceneHopDrawIncludesOnlyCurrentMarkers() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("a").add(new Transform2D(0f, 0f)).add(new Sprite("marker-a.png")));
        game.sceneB.add(
                new Node("b").add(new Transform2D(1f, 0f)).add(new Sprite("marker-b.png")));

        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, recorder, fake);
        listener.create();

        listener.updateAndRender(0.016f);
        assertEquals(1, recorder.lastDrawCommands().size());
        assertEquals("marker-a.png", recorder.lastDrawCommands().get(0).textureKey);

        game.hopToB();

        listener.updateAndRender(0.016f);

        List<ShapeDrawCommand> draws = recorder.lastDrawCommands();
        assertEquals(1, draws.size());
        assertEquals("marker-b.png", draws.get(0).textureKey);
        assertFalse(
                draws.stream().anyMatch(d -> "marker-a.png".equals(d.textureKey)),
                "draw must not include previous scene markers");
    }

    @Test
    void afterUnloadUpdateAndRenderYieldsNoSpriteCommands() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("a").add(new Transform2D(0f, 0f)).add(new Sprite("marker-a.png")));

        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        FakeEngineServices fake = new FakeEngineServices();
        DesktopGameListener listener = new DesktopGameListener(game, recorder, fake);
        listener.create();

        listener.updateAndRender(0.016f);
        assertEquals(1, recorder.lastDrawCommands().size());
        assertEquals("marker-a.png", recorder.lastDrawCommands().get(0).textureKey);

        game.unload();

        listener.updateAndRender(0.016f);

        assertTrue(recorder.lastDrawCommands().isEmpty(), "unload must clear retained sprite draws");
    }

    @Test
    void disposeInvokesGameDisposeThenDisposesSceneShapeRenderer() {
        RecordingGame game = new RecordingGame();
        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        DesktopGameListener listener = new DesktopGameListener(game, recorder);

        listener.dispose();

        assertEquals(Arrays.asList("dispose"), game.calls);
        assertTrue(recorder.isDisposed());
    }

    @Test
    void frameClearMaskIncludesColorAndDepth() {
        assertEquals(
                GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT,
                DesktopGameListener.FRAME_CLEAR_MASK);
    }

    private static final class RecordingGame implements WorldsmithsGame {
        final List<String> calls = new ArrayList<String>();
        final Scene sceneA = new Scene("scene-a");
        final Scene sceneB = new Scene("scene-b");
        EngineServices services;

        @Override
        public void create(EngineServices services) {
            this.services = services;
            services.scenes().switchTo(sceneA);
            calls.add("create");
        }

        void hopToB() {
            services.scenes().switchTo(sceneB);
        }

        void unload() {
            services.scenes().unload();
        }

        @Override
        public void update(float delta) {
            calls.add("update:" + delta);
        }

        @Override
        public void render() {
            calls.add("render");
        }

        @Override
        public void resize(int width, int height) {
            calls.add("resize:" + width + "x" + height);
        }

        @Override
        public void dispose() {
            calls.add("dispose");
        }
    }
}
