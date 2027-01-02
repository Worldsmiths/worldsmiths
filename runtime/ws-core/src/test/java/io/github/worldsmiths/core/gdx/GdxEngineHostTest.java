package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.GL20;
import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.CharacterBody2D;
import io.github.worldsmiths.core.CollisionShape2D;
import io.github.worldsmiths.core.CollisionShapeKind;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeAssets;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeScenes;
import io.github.worldsmiths.core.StaticBody2D;
import io.github.worldsmiths.core.LoadHandle;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.MeshInstance3D;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.animation.Ease;
import io.github.worldsmiths.core.animation.FakeAnimation;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import io.github.worldsmiths.core.viewport.PresentRect;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Headless coverage for {@link GdxEngineHost}: create → update → render, retained timing / hop /
 * unload, pump-before-update, dispose order. Ported from backend {@code *GameListenerTest} suites.
 */
class GdxEngineHostTest {

    @Test
    void nullGameThrowsNpeNamedGame() {
        FakeEngineServices fake = new FakeEngineServices();
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class, () -> new GdxEngineHost(null, null, fake));
        assertEquals("game", thrown.getMessage());
    }

    @Test
    void createPassesNonNullEngineServicesWithoutCreateScene() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, null, fake);

        host.create();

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
    void createUsesInjectedBagFactoryWhenNoOverride() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        AtomicInteger factoryCalls = new AtomicInteger();
        GdxEngineHost host =
                new GdxEngineHost(
                        game,
                        new java.util.function.Supplier<EngineServices>() {
                            @Override
                            public EngineServices get() {
                                factoryCalls.incrementAndGet();
                                return fake;
                            }
                        });

        host.create();

        assertEquals(1, factoryCalls.get());
        assertSame(fake, game.services);
    }

    @Test
    void updateAndRenderForwardToTheGameWithoutStartingADisplay() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        game.calls.clear();

        host.updateAndRender(0.016f);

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
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        pipeline.clear();

        host.updateAndRender(0.016f);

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
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        pipeline.clear();
        fake.viewport().clear();
        game.calls.clear();

        host.resize(1280, 720);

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
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        host.resize(1280, 720);
        pipeline.clear();
        fake.viewport().clear();
        game.calls.clear();

        host.resize(0, 720);
        host.resize(1280, 0);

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
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        assertEquals(LoadState.QUEUED, observed[0].state());

        host.updateAndRender(0.016f);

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
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.updateAndRender(0.016f);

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
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.updateAndRender(0.016f);
        assertEquals(1, recorder.lastDrawCommands().size());
        assertEquals("marker-a.png", recorder.lastDrawCommands().get(0).textureKey);

        game.hopToB();

        host.updateAndRender(0.016f);

        List<ShapeDrawCommand> draws = recorder.lastDrawCommands();
        assertEquals(1, draws.size());
        assertEquals("marker-b.png", draws.get(0).textureKey);
        assertFalse(
                draws.stream().anyMatch(d -> "marker-a.png".equals(d.textureKey)),
                "draw must not include previous scene markers");
    }

    @Test
    void multiRootUpdateAndRenderDrawsSpritesInInsertOrder() {
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {
                        Scene base =
                                new Scene("base")
                                        .add(
                                                new Node("a")
                                                        .add(new Transform2D(0f, 0f))
                                                        .add(new Sprite("marker-a.png")));
                        Scene chunk =
                                new Scene("chunk")
                                        .add(
                                                new Node("b")
                                                        .add(new Transform2D(1f, 0f))
                                                        .add(new Sprite("marker-b.png")));
                        FakeScenes scenes = (FakeScenes) services.scenes();
                        scenes.switchTo(base);
                        scenes.registerLiveRoot(chunk);
                    }

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {}

                    @Override
                    public void renderOverlay() {}
                };
        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.updateAndRender(0.016f);

        List<ShapeDrawCommand> draws = recorder.lastDrawCommands();
        assertEquals(2, draws.size());
        assertEquals("marker-a.png", draws.get(0).textureKey);
        assertEquals("marker-b.png", draws.get(1).textureKey);
    }

    @Test
    void afterUnloadUpdateAndRenderYieldsNoSpriteCommands() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("a").add(new Transform2D(0f, 0f)).add(new Sprite("marker-a.png")));

        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.updateAndRender(0.016f);
        assertEquals(1, recorder.lastDrawCommands().size());
        assertEquals("marker-a.png", recorder.lastDrawCommands().get(0).textureKey);

        game.unload();

        host.updateAndRender(0.016f);

        assertTrue(recorder.lastDrawCommands().isEmpty(), "unload must clear retained sprite draws");
    }

    @Test
    void disposeInvokesGameDisposeThenDisposesSceneShapeRenderer() {
        final SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        final List<String> order = new ArrayList<String>();
        FakeEngineServices fake = new FakeEngineServices();
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {}

                    @Override
                    public void dispose() {
                        assertFalse(recorder.isDisposed(), "drawer must not dispose before game");
                        assertFalse(fake.draw2d().disposed(), "draw2d must not dispose before game");
                        order.add("game");
                    }
                };
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        List<String> probe = new ArrayList<String>();
        host.disposeOrderProbe = probe;
        host.create();

        host.dispose();

        assertEquals(Arrays.asList("game"), order);
        assertTrue(recorder.isDisposed());
        assertTrue(fake.draw2d().disposed());
        assertEquals(
                Arrays.asList("game", "drawer", "draw2d", "disposeTextures"), probe);
    }

    @Test
    void frameClearMaskIncludesColorAndDepth() {
        assertEquals(
                GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT, GdxEngineHost.FRAME_CLEAR_MASK);
    }

    @Test
    void pauseThenUpdateAndRenderLeavesGameAndPipelineIdle() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        game.calls.clear();
        pipeline.clear();

        host.pause();
        host.updateAndRender(0.016f);

        assertTrue(host.isPaused());
        assertEquals(Arrays.asList("pause"), game.calls);
        assertTrue(pipeline.commands().isEmpty());
    }

    @Test
    void pauseThenUpdateAndRenderFreezesAFallingCharacter() {
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        CollisionShape2D floorShape = new CollisionShape2D();
        floorShape.kind = CollisionShapeKind.BOX;
        floorShape.width = 20f;
        floorShape.height = 1f;
        CollisionShape2D playerShape = new CollisionShape2D();
        playerShape.kind = CollisionShapeKind.BOX;
        playerShape.width = 1f;
        playerShape.height = 1f;
        Transform2D characterPose = new Transform2D(0f, 5f);
        RecordingGame game = new RecordingGame();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        fake.scenes()
                .switchTo(
                        new Scene("fall")
                                .add(
                                        new Node("floor")
                                                .add(new Transform2D(0f, 0f))
                                                .add(new StaticBody2D())
                                                .add(floorShape))
                                .add(
                                        new Node("player")
                                                .add(characterPose)
                                                .add(new CharacterBody2D())
                                                .add(playerShape)));

        host.updateAndRender(1f / 60f);
        host.updateAndRender(1f / 60f);
        assertTrue(characterPose.y < 5f, "precondition: character is falling");
        float frozenX = characterPose.x;
        float frozenY = characterPose.y;

        game.calls.clear();
        pipeline.clear();
        host.pause();
        host.updateAndRender(1f / 60f);

        assertTrue(host.isPaused());
        assertEquals(frozenX, characterPose.x, 1e-5f);
        assertEquals(frozenY, characterPose.y, 1e-5f);
        assertEquals(Arrays.asList("pause"), game.calls);
        assertTrue(pipeline.commands().isEmpty());
    }

    @Test
    void pauseMidTweenFreezesTransformAndDoesNotAdvancePipeline() {
        FakeEngineServices fake = new FakeEngineServices();
        FakeAnimation animation = fake.animation();
        FakePipeline pipeline = fake.pipeline();
        final Transform2D pose = new Transform2D(0f, 0f);
        RecordingGame game = new RecordingGame();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();

        animation.tweenTransform2D(pose, 10f, 0f, 1f, Ease.LINEAR);
        for (int i = 0; i < 15; i++) {
            host.updateAndRender(1f / 60f);
        }
        float midX = pose.x;
        assertTrue(midX > 0f && midX < 10f, "precondition: mid-tween value");

        game.calls.clear();
        pipeline.clear();
        host.pause();
        host.updateAndRender(1f / 60f);

        assertTrue(host.isPaused());
        assertEquals(midX, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
        assertEquals(Arrays.asList("pause"), game.calls);
        assertTrue(pipeline.commands().isEmpty());
    }

    @Test
    void resumeThenUpdateAndRenderRestoresUpdateBeforeRender() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        host.pause();
        game.calls.clear();

        host.resume();
        host.updateAndRender(0.016f);

        assertFalse(host.isPaused());
        assertEquals(Arrays.asList("resume", "update:0.016", "render"), game.calls);
    }

    @Test
    void doublePauseAndDoubleResumeFireAuthorCallbacksOnceEach() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        game.calls.clear();

        host.pause();
        host.pause();
        host.resume();
        host.resume();

        assertEquals(Arrays.asList("pause", "resume"), game.calls);
        assertFalse(host.isPaused());
    }

    @Test
    void pauseThenDisposeThenDisposeFiresOnePauseAndOneDispose() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();
        game.calls.clear();

        host.pause();
        host.dispose();
        host.dispose();

        assertEquals(Arrays.asList("pause", "dispose"), game.calls);
    }

    @Test
    void secondDisposeIsNoOpForAuthorAndProbe() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        List<String> probe = new ArrayList<String>();
        host.disposeOrderProbe = probe;
        host.create();
        game.calls.clear();

        host.dispose();
        assertEquals(Arrays.asList("dispose"), game.calls);
        assertEquals(
                Arrays.asList("game", "drawer", "draw2d", "disposeTextures"),
                new ArrayList<String>(probe));
        int stagesAfterFirst = probe.size();

        host.dispose();

        assertEquals(Arrays.asList("dispose"), game.calls);
        assertEquals(stagesAfterFirst, probe.size());
    }

    @Test
    void firstDisposeRecordsGameThenDrawerThenDraw2dThenDisposeTextures() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        List<String> probe = new ArrayList<String>();
        host.disposeOrderProbe = probe;
        host.create();

        host.dispose();

        assertEquals(
                Arrays.asList("game", "drawer", "draw2d", "disposeTextures"), probe);
    }

    @Test
    void hostDisposesBagDraw2dEvenWhenGameNeverCallsIt() {
        FakeEngineServices fake = new FakeEngineServices();
        FakeDraw2D draw2d = fake.draw2d();
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {}

                    @Override
                    public void dispose() {
                        // Intentionally never calls services.draw2d().dispose()
                    }
                };
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        assertFalse(draw2d.disposed());

        host.dispose();

        assertTrue(draw2d.disposed());
    }

    @Test
    void throwingGameDisposeStillRunsEngineTeardownAndSecondDisposeIsSilent() {
        FakeEngineServices fake = new FakeEngineServices();
        SceneShapeRenderer recorder = SceneShapeRenderer.recordingOnly();
        RuntimeException boom = new RuntimeException("author dispose failed");
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {}

                    @Override
                    public void dispose() {
                        throw boom;
                    }
                };
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        List<String> probe = new ArrayList<String>();
        host.disposeOrderProbe = probe;
        host.create();

        RuntimeException thrown = assertThrows(RuntimeException.class, host::dispose);
        assertSame(boom, thrown);
        assertTrue(recorder.isDisposed());
        assertTrue(fake.draw2d().disposed());
        assertEquals(Arrays.asList("drawer", "draw2d", "disposeTextures"), probe);
        int stagesAfterFirst = probe.size();

        host.dispose();

        assertEquals(stagesAfterFirst, probe.size());
    }

    @Test
    void postDisposeUpdateAndRenderPauseResumeAreTerminal() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        FakePipeline pipeline = fake.pipeline();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), fake);
        host.create();
        host.dispose();
        game.calls.clear();
        pipeline.clear();

        host.updateAndRender(0.016f);
        host.pause();
        host.resume();

        assertTrue(game.calls.isEmpty());
        assertTrue(pipeline.commands().isEmpty());
    }

    @Test
    void pauseAndResumeKeepBagIsPausedInSyncWithHost() {
        RecordingGame game = new RecordingGame();
        FakeEngineServices fake = new FakeEngineServices();
        GdxEngineHost host = new GdxEngineHost(game, null, fake);
        host.create();

        host.pause();

        assertTrue(host.isPaused());
        assertTrue(fake.isPaused());
        assertTrue(game.services.isPaused());

        host.resume();

        assertFalse(host.isPaused());
        assertFalse(fake.isPaused());
        assertFalse(game.services.isPaused());
    }

    @Test
    void fitRetainedOrthoMatchesLogicalAndPresentStaysLetterbox() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("marker").add(new Transform2D(1f, 1f)).add(new Sprite("marker.png")));
        FakeEngineServices fake = new FakeEngineServices();
        fake.viewport().setScaleMode(ScaleMode.FIT);
        fake.viewport().setLogicalResolution(800, 600);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.resize(1280, 720);
        host.updateAndRender(0.016f);

        assertEquals(800f, recorder.lastProjectionWidth(), 0.001f);
        assertEquals(600f, recorder.lastProjectionHeight(), 0.001f);
        assertEquals(new PresentRect(160, 0, 960, 720), fake.viewport().presentRect());
        assertEquals(800, fake.viewport().renderWidth());
        assertEquals(600, fake.viewport().renderHeight());
    }

    @Test
    void rawOneToOneRetainedOrthoMatchesWindow() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("marker").add(new Transform2D(1f, 1f)).add(new Sprite("marker.png")));
        FakeEngineServices fake = new FakeEngineServices();
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.resize(1280, 720);
        host.updateAndRender(0.016f);

        assertEquals(1280, fake.viewport().logicalWidth());
        assertEquals(720, fake.viewport().logicalHeight());
        assertEquals(1280, fake.viewport().renderWidth());
        assertEquals(720, fake.viewport().renderHeight());
        assertEquals(1280f, recorder.lastProjectionWidth(), 0.001f);
        assertEquals(720f, recorder.lastProjectionHeight(), 0.001f);
    }

    @Test
    void fixedRenderUnderFitKeepsRenderFixedAndOrthoLogical() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("marker").add(new Transform2D(1f, 1f)).add(new Sprite("marker.png")));
        FakeEngineServices fake = new FakeEngineServices();
        fake.viewport().setScaleMode(ScaleMode.FIT);
        fake.viewport().setLogicalResolution(800, 600);
        fake.viewport().setRenderResolution(960, 540);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        host.resize(1280, 720);
        host.updateAndRender(0.016f);

        assertEquals(960, fake.viewport().renderWidth());
        assertEquals(540, fake.viewport().renderHeight());
        assertEquals(800f, recorder.lastProjectionWidth(), 0.001f);
        assertEquals(600f, recorder.lastProjectionHeight(), 0.001f);
        assertEquals(new PresentRect(160, 0, 960, 720), fake.viewport().presentRect());
    }

    @Test
    void preResizeLogicalNonPositiveFallsBackToGraphicsSizedProjection() {
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("marker").add(new Transform2D(1f, 1f)).add(new Sprite("marker.png")));
        FakeEngineServices fake = new FakeEngineServices();
        fake.graphics().setSize(1280, 720);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();

        assertEquals(0, fake.viewport().logicalWidth());
        assertEquals(0, fake.viewport().logicalHeight());

        host.updateAndRender(0.016f);

        assertEquals(1280f, recorder.lastProjectionWidth(), 0.001f);
        assertEquals(720f, recorder.lastProjectionHeight(), 0.001f);
    }

    @Test
    void emptyAuthorRenderStillDrawsSceneMeshesViaRetained3d() {
        final String meshPath = "meshes/demo.gltf";
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {
                        FakeAssets assets = (FakeAssets) services.assets();
                        assets.putMesh(meshPath);
                        assets.request(meshPath, AssetKind.MESH);
                        Scene scene =
                                new Scene("mesh3d")
                                        .add(
                                                new Node("demo")
                                                        .add(new Transform3D(0f, 0f, 0f))
                                                        .add(new MeshInstance3D(meshPath)));
                        services.scenes().switchTo(scene);
                    }

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {
                        // Intentionally empty — retained host path must draw meshes.
                    }
                };
        FakeEngineServices fake = new FakeEngineServices();
        SceneMeshRenderer meshRecorder = SceneMeshRenderer.recordingOnly();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), meshRecorder, fake);
        host.create();
        fake.d3().clear();

        host.updateAndRender(0.016f);

        List<FakeD3.Command> commands = fake.d3().commands();
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_END));
        assertSame(
                fake.worldCamera(),
                findKind(commands, FakeD3.Command.Kind.BATCH_BEGIN).camera,
                "BATCH_BEGIN must use bag worldCamera by default");
        assertTrue(
                indexOfKind(commands, FakeD3.Command.Kind.BATCH_BEGIN)
                        < indexOfKind(commands, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(
                indexOfKind(commands, FakeD3.Command.Kind.BATCH_RENDER)
                        < indexOfKind(commands, FakeD3.Command.Kind.BATCH_END));
    }

    @Test
    void retainedBatchBeginUsesSetWorldCameraOverride() {
        final String meshPath = "meshes/demo.gltf";
        WorldsmithsGame game =
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {
                        FakeAssets assets = (FakeAssets) services.assets();
                        assets.putMesh(meshPath);
                        assets.request(meshPath, AssetKind.MESH);
                        Scene scene =
                                new Scene("mesh3d")
                                        .add(
                                                new Node("demo")
                                                        .add(new Transform3D(0f, 0f, 0f))
                                                        .add(new MeshInstance3D(meshPath)));
                        services.scenes().switchTo(scene);
                    }

                    @Override
                    public void update(float delta) {}

                    @Override
                    public void render() {}
                };
        FakeEngineServices fake = new FakeEngineServices();
        io.github.worldsmiths.core.d3.PerspectiveCamera custom =
                fake.d3().createPerspectiveCamera(40f, 640f, 480f);
        fake.setWorldCamera(custom);
        SceneMeshRenderer meshRecorder = SceneMeshRenderer.recordingOnly();
        GdxEngineHost host =
                new GdxEngineHost(game, SceneShapeRenderer.recordingOnly(), meshRecorder, fake);
        host.create();
        fake.d3().clear();

        host.updateAndRender(0.016f);

        assertSame(
                custom,
                findKind(fake.d3().commands(), FakeD3.Command.Kind.BATCH_BEGIN).camera,
                "BATCH_BEGIN must use setWorldCamera override");
    }

    @Test
    void mixedSpriteAndMeshDraws3dBatchBefore2dCommands() {
        final String meshPath = "meshes/demo.gltf";
        RecordingGame game = new RecordingGame();
        game.sceneA.add(
                new Node("sprite")
                        .add(new Transform2D(1f, 2f))
                        .add(new Sprite("head.png")));
        game.sceneA.add(
                new Node("mesh")
                        .add(new Transform3D(0f, 0f, 0f))
                        .add(new MeshInstance3D(meshPath)));

        FakeEngineServices fake = new FakeEngineServices();
        fake.assets().putMesh(meshPath);
        fake.assets().request(meshPath, AssetKind.MESH);
        SceneShapeRenderer shapeRecorder = SceneShapeRenderer.recordingOnly();
        SceneMeshRenderer meshRecorder = SceneMeshRenderer.recordingOnly();
        List<String> passOrder = new ArrayList<String>();
        GdxEngineHost host = new GdxEngineHost(game, shapeRecorder, meshRecorder, fake);
        host.retainedPassOrderProbe = passOrder;
        host.create();
        fake.assets().pump();
        fake.d3().clear();

        host.updateAndRender(0.016f);

        List<FakeD3.Command> commands = fake.d3().commands();
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(commands, FakeD3.Command.Kind.BATCH_END));
        List<ShapeDrawCommand> draws = shapeRecorder.lastDrawCommands();
        assertEquals(1, draws.size());
        assertEquals("head.png", draws.get(0).textureKey);
        assertEquals(1f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
        assertEquals(Arrays.asList("3d", "2d"), passOrder);
    }

    private static boolean containsKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        return indexOfKind(commands, kind) >= 0;
    }

    private static int indexOfKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static FakeD3.Command findKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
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

        @Override
        public void pause() {
            assertTrue(services.isPaused(), "isPaused must be true inside pause()");
            calls.add("pause");
        }

        @Override
        public void resume() {
            calls.add("resume");
        }
    }
}
