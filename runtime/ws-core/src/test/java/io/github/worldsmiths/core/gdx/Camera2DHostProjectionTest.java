package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.Camera2D;
import io.github.worldsmiths.core.Camera2DView;
import io.github.worldsmiths.core.Emitter2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.RectDraw;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.particles.FakeParticles;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Host retained 2D and WORLD particles share the resolved Camera2D projection. Overlay stays
 * display-sized. No current camera keeps identity ortho.
 */
class Camera2DHostProjectionTest {

    @Test
    void panOneCellMovesRetainedSpritesAndWorldParticlesTogether() {
        FakeEngineServices fake = new FakeEngineServices();
        fake.textures().putTexture("spark.png");
        Camera2D camera = new Camera2D();
        camera.current = true;
        Transform2D cameraPose = new Transform2D(10f, 7.5f);
        Scene scene =
                new Scene("pan")
                        .add(
                                new Node("sprite")
                                        .add(new Transform2D(2f, 3f))
                                        .add(new Sprite("hero.png")))
                        .add(
                                new Node("sparks")
                                        .add(new Transform2D(2f, 3f))
                                        .add(new Emitter2D("spark.png")))
                        .add(new Node("cam").add(cameraPose).add(camera));
        CurrentSceneGame game = new CurrentSceneGame(scene);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();
        host.resize(640, 480);

        host.updateAndRender(0.016f);

        Matrix4 identity = new Matrix4().setToOrtho2D(0f, 0f, 640f, 480f);
        assertArrayEquals(identity.val, recorder.lastProjectionMatrix().val, 1e-4f);
        FakeParticles.Command worldBefore = lastDrawWorld(fake.particles().commands());
        assertEquals(0, worldBefore.orthoX);
        assertEquals(0, worldBefore.orthoY);
        assertEquals(640, worldBefore.orthoWidth);
        assertEquals(480, worldBefore.orthoHeight);
        List<RectDraw> drawsBefore = SceneWalk.collectDrawCommands(scene);
        assertEquals(2f * SceneWalk.CELL_SIZE, drawsBefore.get(0).x, 0.001f);

        cameraPose.x += 1f;
        fake.particles().clear();
        host.updateAndRender(0.016f);

        Matrix4 panned = new Matrix4().setToOrtho2D(32f, 0f, 640f, 480f);
        assertArrayEquals(panned.val, recorder.lastProjectionMatrix().val, 1e-4f);
        FakeParticles.Command worldAfter = lastDrawWorld(fake.particles().commands());
        assertEquals(32, worldAfter.orthoX);
        assertEquals(0, worldAfter.orthoY);
        assertEquals(640, worldAfter.orthoWidth);
        assertEquals(480, worldAfter.orthoHeight);
        List<RectDraw> drawsAfter = SceneWalk.collectDrawCommands(scene);
        assertEquals(drawsBefore.get(0).x, drawsAfter.get(0).x, 0.001f);
        Camera2DView view = fake.worldCamera2D();
        assertTrue(view.active);
        assertEquals(11f, view.x, 0.001f);
        assertEquals(7.5f, view.y, 0.001f);
    }

    @Test
    void panDoesNotMoveOverlayParticleProjection() {
        FakeEngineServices fake = new FakeEngineServices();
        fake.textures().putTexture("spark.png");
        Camera2D camera = new Camera2D();
        camera.current = true;
        Transform2D cameraPose = new Transform2D(10f, 7.5f);
        Emitter2D overlay = new Emitter2D("spark.png");
        overlay.pass = "OVERLAY";
        Scene scene =
                new Scene("hud")
                        .add(new Node("sprite").add(new Transform2D(2f, 3f)).add(new Sprite("hero.png")))
                        .add(new Node("hudSparks").add(new Transform2D(1f, 1f)).add(overlay))
                        .add(new Node("cam").add(cameraPose).add(camera));
        CurrentSceneGame game = new CurrentSceneGame(scene);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();
        host.resize(640, 480);

        host.updateAndRender(0.016f);
        cameraPose.x += 1f;
        fake.particles().clear();
        host.updateAndRender(0.016f);

        FakeParticles.Command overlayDraw = lastDrawOverlay(fake.particles().commands());
        assertEquals(0, overlayDraw.orthoX);
        assertEquals(0, overlayDraw.orthoY);
        assertEquals(640, overlayDraw.orthoWidth);
        assertEquals(480, overlayDraw.orthoHeight);
        assertFalse(overlayDraw.orthoWidth == 640 && overlayDraw.orthoX == 32);
        Matrix4 panned = new Matrix4().setToOrtho2D(32f, 0f, 640f, 480f);
        assertArrayEquals(panned.val, recorder.lastProjectionMatrix().val, 1e-4f);
    }

    @Test
    void noCurrentCameraKeepsIdentityOrtho() {
        FakeEngineServices fake = new FakeEngineServices();
        Scene scene =
                new Scene("identity")
                        .add(new Node("sprite").add(new Transform2D(2f, 3f)).add(new Sprite("hero.png")));
        CurrentSceneGame game = new CurrentSceneGame(scene);
        SceneShapeRenderer recorder = GdxEngineHost.recordingRetainedOrtho(fake);
        GdxEngineHost host = new GdxEngineHost(game, recorder, fake);
        host.create();
        host.resize(640, 480);

        host.updateAndRender(0.016f);

        Matrix4 identity = new Matrix4().setToOrtho2D(0f, 0f, 640f, 480f);
        assertArrayEquals(identity.val, recorder.lastProjectionMatrix().val, 1e-4f);
        Camera2DView view = fake.worldCamera2D();
        assertFalse(view.active);
        assertEquals(1f, view.zoom, 0.001f);
        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);
        assertEquals(2f * SceneWalk.CELL_SIZE, draws.get(0).x, 0.001f);
        assertEquals(3f * SceneWalk.CELL_SIZE, draws.get(0).y, 0.001f);
    }

    private static FakeParticles.Command lastDrawWorld(List<FakeParticles.Command> commands) {
        FakeParticles.Command found = null;
        for (FakeParticles.Command command : commands) {
            if (command.kind == FakeParticles.Command.Kind.DRAW_WORLD) {
                found = command;
            }
        }
        if (found == null) {
            throw new AssertionError("expected DRAW_WORLD, got " + commands);
        }
        return found;
    }

    private static FakeParticles.Command lastDrawOverlay(List<FakeParticles.Command> commands) {
        FakeParticles.Command found = null;
        for (FakeParticles.Command command : commands) {
            if (command.kind == FakeParticles.Command.Kind.DRAW_OVERLAY) {
                found = command;
            }
        }
        if (found == null) {
            throw new AssertionError("expected DRAW_OVERLAY, got " + commands);
        }
        return found;
    }

    private static final class CurrentSceneGame implements WorldsmithsGame {
        private final Scene scene;

        CurrentSceneGame(Scene scene) {
            this.scene = scene;
        }

        @Override
        public void create(io.github.worldsmiths.core.EngineServices services) {
            services.scenes().switchTo(scene);
        }

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}
    }
}
