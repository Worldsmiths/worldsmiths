package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.gdx.GdxEngineHost;
import java.util.List;
import org.junit.jupiter.api.Test;

class EngineServicesTest {

    @Test
    void fakeBagConstructRecordsDefaultWorldCameraAndEnvironment() {
        FakeEngineServices services = new FakeEngineServices();

        List<FakeD3.Command> commands = services.d3().commands();
        FakeD3.Command createCamera = findKind(commands, FakeD3.Command.Kind.CREATE_CAMERA);
        assertEquals(55f, createCamera.x, 1e-5f);
        assertEquals(800f, createCamera.y, 1e-5f);
        assertEquals(600f, createCamera.z, 1e-5f);
        assertNotNull(findKind(commands, FakeD3.Command.Kind.CREATE_ENVIRONMENT));
        FakeD3.Command ambient = findKind(commands, FakeD3.Command.Kind.AMBIENT_LIGHT);
        assertEquals(0.55f, ambient.r, 1e-5f);
        assertEquals(0.55f, ambient.g, 1e-5f);
        assertEquals(0.6f, ambient.b, 1e-5f);
        assertEquals(1f, ambient.alpha, 1e-5f);
        FakeD3.Command directional = findKind(commands, FakeD3.Command.Kind.DIRECTIONAL_LIGHT);
        assertEquals(0.9f, directional.r, 1e-5f);
        assertEquals(0.9f, directional.g, 1e-5f);
        assertEquals(0.85f, directional.b, 1e-5f);
        assertEquals(-0.4f, directional.x, 1e-5f);
        assertEquals(-1f, directional.y, 1e-5f);
        assertEquals(-0.2f, directional.z, 1e-5f);
        assertNotNull(findKind(commands, FakeD3.Command.Kind.CAMERA_POSITION));
        assertNotNull(services.worldCamera());
        assertNotNull(services.worldEnvironment());
        assertSame(services.worldCamera(), services.particles().activeCamera());
    }

    @Test
    void setWorldCameraForwardsSameInstanceToParticles() {
        FakeEngineServices services = new FakeEngineServices();
        PerspectiveCamera custom = services.d3().createPerspectiveCamera(40f, 640f, 480f);

        services.setWorldCamera(custom);

        assertSame(custom, services.worldCamera());
        assertSame(custom, services.particles().activeCamera());
    }

    @Test
    void hostRetainedBatchBeginUsesBagWorldCameraByDefault() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMesh("meshes/demo.gltf");
        services.assets().request("meshes/demo.gltf", AssetKind.MESH);
        services.assets().pump();
        EmptyRenderGame game = new EmptyRenderGame();
        game.scene =
                new Scene("mesh")
                        .add(
                                new Node("demo")
                                        .add(new Transform3D(0f, 0f, 0f))
                                        .add(new MeshInstance3D("meshes/demo.gltf")));
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();
        services.d3().clear();

        host.updateAndRender(0.016f);

        FakeD3.Command begin = findKind(services.d3().commands(), FakeD3.Command.Kind.BATCH_BEGIN);
        assertSame(services.worldCamera(), begin.camera);
    }

    @Test
    void hostRetainedBatchBeginUsesSetWorldCameraOverride() {
        FakeEngineServices services = new FakeEngineServices();
        PerspectiveCamera custom = services.d3().createPerspectiveCamera(40f, 640f, 480f);
        services.setWorldCamera(custom);
        services.assets().putMesh("meshes/demo.gltf");
        services.assets().request("meshes/demo.gltf", AssetKind.MESH);
        services.assets().pump();
        EmptyRenderGame game = new EmptyRenderGame();
        game.scene =
                new Scene("mesh")
                        .add(
                                new Node("demo")
                                        .add(new Transform3D(0f, 0f, 0f))
                                        .add(new MeshInstance3D("meshes/demo.gltf")));
        GdxEngineHost host = GdxEngineHost.forFakeRecording(game, services);
        host.create();
        services.d3().clear();

        host.updateAndRender(0.016f);

        FakeD3.Command begin = findKind(services.d3().commands(), FakeD3.Command.Kind.BATCH_BEGIN);
        assertSame(custom, begin.camera);
        assertSame(services.worldCamera(), begin.camera);
    }

    @Test
    void setWorldEnvironmentReplacesBagEnvironment() {
        FakeEngineServices services = new FakeEngineServices();
        Environment custom = services.d3().createEnvironment();

        services.setWorldEnvironment(custom);

        assertSame(custom, services.worldEnvironment());
    }

    @Test
    void fakeBagExposesNonNullFloorServicesAndExtensions() {
        FakeEngineServices services = new FakeEngineServices();

        assertNotNull(services.input());
        assertNotNull(services.actions());
        assertNotNull(services.clock());
        assertNotNull(services.graphics());
        assertNotNull(services.draw2d());
        assertNotNull(services.files());
        assertNotNull(services.d3());
        assertNotNull(services.audio());
        assertNotNull(services.ui());
        assertNotNull(services.textures());
        assertNotNull(services.uiKit());
        assertNotNull(services.log());
        assertNotNull(services.assets());
        assertNotNull(services.scenes());
        assertNotNull(services.pipeline());
        assertNotNull(services.particles());
        assertNotNull(services.physics());
        assertNotNull(services.viewport());
        assertNotNull(services.localization());
        assertNotNull(services.animation());
        assertNotNull(services.save());
        assertNotNull(services.net());
        assertNotNull(services.extensions());
        assertSame(services.input(), services.input());
        assertSame(services.actions(), services.actions());
        assertSame(services.clock(), services.clock());
        assertSame(services.graphics(), services.graphics());
        assertSame(services.draw2d(), services.draw2d());
        assertSame(services.files(), services.files());
        assertSame(services.d3(), services.d3());
        assertSame(services.audio(), services.audio());
        assertSame(services.ui(), services.ui());
        assertSame(services.textures(), services.textures());
        assertSame(services.uiKit(), services.uiKit());
        assertSame(services.log(), services.log());
        assertSame(services.assets(), services.assets());
        assertSame(services.scenes(), services.scenes());
        assertSame(services.pipeline(), services.pipeline());
        assertSame(services.particles(), services.particles());
        assertSame(services.physics(), services.physics());
        assertSame(services.viewport(), services.viewport());
        assertSame(services.localization(), services.localization());
        assertSame(services.animation(), services.animation());
        assertSame(services.save(), services.save());
        assertSame(services.net(), services.net());
        assertTrue(services.actions() instanceof FakeActions);
        assertTrue(services.assets() instanceof FakeAssets);
        assertTrue(services.scenes() instanceof FakeScenes);
        assertTrue(services.pipeline() instanceof io.github.worldsmiths.core.pipeline.FakePipeline);
        assertTrue(services.particles() instanceof io.github.worldsmiths.core.particles.FakeParticles);
        assertTrue(services.physics() instanceof io.github.worldsmiths.core.physics.FakePhysics);
        assertTrue(services.viewport() instanceof io.github.worldsmiths.core.viewport.FakeViewport);
        assertTrue(services.localization() instanceof FakeLocalization);
        assertTrue(services.animation() instanceof io.github.worldsmiths.core.animation.FakeAnimation);
        assertTrue(services.save() instanceof FakeSave);
        assertTrue(services.net() instanceof FakeNet);
    }

    @Test
    void fakeNetIsNonNullStableAndFakeInstance() {
        FakeEngineServices services = new FakeEngineServices();
        FakeNet net = services.net();

        assertNotNull(net);
        assertSame(net, services.net());
        assertTrue(net instanceof FakeNet);
    }

    @Test
    void fakeInputReportsKeyAndPointerStateAuthorsSet() {
        FakeEngineServices services = new FakeEngineServices();
        FakeInput input = services.input();

        assertFalse(input.isKeyDown(Key.LEFT));
        input.setKeyDown(Key.LEFT, true);
        assertTrue(input.isKeyDown(Key.LEFT));

        assertFalse(input.isTouched());
        assertFalse(input.justTouched());
        input.setTouched(true);
        input.setJustTouched(true);
        input.setPointer(12, 34);
        assertTrue(input.isTouched());
        assertTrue(input.justTouched());
        assertEquals(12, input.getX());
        assertEquals(34, input.getY());
    }

    @Test
    void fakeClockReportsDeltaAndTotalAuthorsSet() {
        FakeEngineServices services = new FakeEngineServices();
        FakeClock clock = services.clock();

        assertEquals(0f, clock.delta());
        assertEquals(0f, clock.total());
        clock.setDelta(1f / 60f);
        clock.setTotal(1.5f);
        assertEquals(1f / 60f, clock.delta());
        assertEquals(1.5f, clock.total());
    }

    @Test
    void fakeGraphicsReportsSizeAndRecordsTitle() {
        FakeEngineServices services = new FakeEngineServices();
        FakeGraphics graphics = services.graphics();

        graphics.setSize(800, 600);
        assertEquals(800, graphics.getWidth());
        assertEquals(600, graphics.getHeight());
        graphics.setTitle("Snake — score: 3");
        assertEquals("Snake — score: 3", graphics.lastTitle());
    }

    @Test
    void fakeDraw2DRecordsOrthoColorLineRectAndDispose() {
        FakeEngineServices services = new FakeEngineServices();
        FakeDraw2D draw2d = services.draw2d();

        draw2d.setOrtho2D(0f, 0f, 640f, 480f);
        draw2d.begin(DrawMode.LINE);
        draw2d.setColor(0.25f, 0.25f, 0.28f, 1f);
        draw2d.line(0f, 0f, 32f, 0f);
        draw2d.rect(1f, 2f, 3f, 4f);
        draw2d.end();
        draw2d.dispose();

        assertEquals(0f, draw2d.lastOrthoX(), 1e-5f);
        assertEquals(0f, draw2d.lastOrthoY(), 1e-5f);
        assertEquals(640f, draw2d.lastOrthoWidth(), 1e-5f);
        assertEquals(480f, draw2d.lastOrthoHeight(), 1e-5f);
        assertTrue(draw2d.disposed());

        java.util.List<FakeDraw2D.Command> commands = draw2d.commands();
        assertEquals(FakeDraw2D.Command.Kind.ORTHO, commands.get(0).kind);
        assertEquals(FakeDraw2D.Command.Kind.BEGIN, commands.get(1).kind);
        assertEquals(DrawMode.LINE, commands.get(1).mode);
        assertEquals(FakeDraw2D.Command.Kind.COLOR, commands.get(2).kind);
        assertEquals(FakeDraw2D.Command.Kind.LINE, commands.get(3).kind);
        assertEquals(0f, commands.get(3).x1, 1e-5f);
        assertEquals(32f, commands.get(3).x2, 1e-5f);
        assertEquals(FakeDraw2D.Command.Kind.RECT, commands.get(4).kind);
        assertEquals(3f, commands.get(4).x2, 1e-5f);
        assertEquals(FakeDraw2D.Command.Kind.END, commands.get(5).kind);
        assertEquals(FakeDraw2D.Command.Kind.DISPOSE, commands.get(6).kind);
    }

    @Test
    void fakeAudioFailClosedMissingCreateSound() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAudio audio = services.audio();

        EngineException thrown =
                assertThrows(EngineException.class, () -> audio.createSound("missing.wav"));
        assertTrue(thrown.getMessage().contains("missing.wav"));
        assertTrue(audio.commands().isEmpty());
    }

    @Test
    void fakeAudioRecordsCreatePlayStopDisposeKinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAudio audio = services.audio();
        audio.putSound("audio/cue.wav");

        Sound sound = audio.createSound("audio/cue.wav");
        sound.play();
        sound.stop();
        sound.dispose();
        sound.dispose();

        java.util.List<FakeAudio.Command> commands = audio.commands();
        assertEquals(4, commands.size());
        assertEquals(FakeAudio.Command.Kind.CREATE_SOUND, commands.get(0).kind);
        assertEquals("audio/cue.wav", commands.get(0).path);
        assertEquals(FakeAudio.Command.Kind.PLAY, commands.get(1).kind);
        assertEquals(FakeAudio.Command.Kind.STOP, commands.get(2).kind);
        assertEquals(FakeAudio.Command.Kind.DISPOSE, commands.get(3).kind);
    }

    @Test
    void fakeUiFailClosedMissingCreateFont() {
        FakeEngineServices services = new FakeEngineServices();
        FakeUi ui = services.ui();

        EngineException thrown =
                assertThrows(EngineException.class, () -> ui.createFont("missing.fnt"));
        assertTrue(thrown.getMessage().contains("missing.fnt"));
        assertTrue(ui.commands().isEmpty());
    }

    @Test
    void fakeUiRecordsCreateDrawDisposeKinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakeUi ui = services.ui();
        ui.putFont("fonts/hud.fnt");

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("1:23", 8f, 24f);
        font.dispose();
        font.dispose();

        java.util.List<FakeUi.Command> commands = ui.commands();
        assertEquals(3, commands.size());
        assertEquals(FakeUi.Command.Kind.CREATE_FONT, commands.get(0).kind);
        assertEquals("fonts/hud.fnt", commands.get(0).path);
        assertEquals(FakeUi.Command.Kind.DRAW_STRING, commands.get(1).kind);
        assertEquals("1:23", commands.get(1).text);
        assertEquals(8f, commands.get(1).x, 1e-5f);
        assertEquals(24f, commands.get(1).y, 1e-5f);
        assertEquals(FakeUi.Command.Kind.DISPOSE, commands.get(2).kind);
    }

    @Test
    void fakeFontMeasureAfterDisposeThrowsEngineException() {
        FakeEngineServices services = new FakeEngineServices();
        FakeUi ui = services.ui();
        ui.putFont("fonts/hud.fnt");

        Font font = ui.createFont("fonts/hud.fnt");
        font.dispose();

        assertThrows(EngineException.class, () -> font.measure("Play", 14f));
    }

    @Test
    void createMusicFromLoadedAfterPutMusicAndPumpRecordsCreateMusic() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        LoadHandle handle = services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        assertEquals(LoadState.COMPLETE, handle.state());
        assertTrue(services.assets().isMusicLoaded("audio/theme.mp3"));

        Music music = services.audio().createMusicFromLoaded("audio/theme.mp3");

        assertNotNull(music);
        java.util.List<FakeAudio.Command> commands = services.audio().commands();
        assertEquals(1, commands.size());
        assertEquals(FakeAudio.Command.Kind.CREATE_MUSIC, commands.get(0).kind);
        assertEquals("audio/theme.mp3", commands.get(0).path);
    }

    @Test
    void setLoopingTrueRecordsSetLooping() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        Music music = services.audio().createMusicFromLoaded("audio/theme.mp3");
        music.setLooping(true);

        java.util.List<FakeAudio.Command> commands = services.audio().commands();
        assertEquals(2, commands.size());
        assertEquals(FakeAudio.Command.Kind.SET_LOOPING, commands.get(1).kind);
        assertEquals("audio/theme.mp3", commands.get(1).path);
        assertTrue(commands.get(1).looping);
    }

    @Test
    void playRecordsPlayMusic() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        Music music = services.audio().createMusicFromLoaded("audio/theme.mp3");
        music.play();

        java.util.List<FakeAudio.Command> commands = services.audio().commands();
        assertEquals(2, commands.size());
        assertEquals(FakeAudio.Command.Kind.PLAY_MUSIC, commands.get(1).kind);
        assertEquals("audio/theme.mp3", commands.get(1).path);
    }

    @Test
    void stopRecordsStopMusic() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        Music music = services.audio().createMusicFromLoaded("audio/theme.mp3");
        music.stop();

        java.util.List<FakeAudio.Command> commands = services.audio().commands();
        assertEquals(2, commands.size());
        assertEquals(FakeAudio.Command.Kind.STOP_MUSIC, commands.get(1).kind);
        assertEquals("audio/theme.mp3", commands.get(1).path);
    }

    @Test
    void disposeRecordsDisposeMusicOnce() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        Music music = services.audio().createMusicFromLoaded("audio/theme.mp3");
        music.dispose();
        music.dispose();

        java.util.List<FakeAudio.Command> commands = services.audio().commands();
        assertEquals(2, commands.size());
        assertEquals(FakeAudio.Command.Kind.DISPOSE_MUSIC, commands.get(1).kind);
        assertEquals("audio/theme.mp3", commands.get(1).path);
    }

    @Test
    void createMusicFromLoadedBeforeCompleteThrowsWithPath() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        LoadHandle handle = services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        assertEquals(LoadState.QUEUED, handle.state());

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> services.audio().createMusicFromLoaded("audio/theme.mp3"));

        assertTrue(thrown.getMessage().contains("audio/theme.mp3"));
        assertTrue(services.audio().commands().isEmpty());
        assertFalse(services.assets().isMusicLoaded("audio/theme.mp3"));
    }

    @Test
    void createMusicFromLoadedWhileLoadingThrowsWithPath() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic("audio/theme.mp3");
        services.assets().script("audio/theme.mp3", 0.25f);
        LoadHandle handle = services.assets().request("audio/theme.mp3", AssetKind.MUSIC);
        services.assets().pump();

        assertEquals(LoadState.LOADING, handle.state());

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> services.audio().createMusicFromLoaded("audio/theme.mp3"));

        assertTrue(thrown.getMessage().contains("audio/theme.mp3"));
        assertTrue(services.audio().commands().isEmpty());
        assertFalse(services.assets().isMusicLoaded("audio/theme.mp3"));
    }

    private static FakeD3.Command findKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }

    private static final class EmptyRenderGame implements WorldsmithsGame {
        Scene scene;

        @Override
        public void create(EngineServices services) {
            services.scenes().switchTo(scene);
        }

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}
    }
}
