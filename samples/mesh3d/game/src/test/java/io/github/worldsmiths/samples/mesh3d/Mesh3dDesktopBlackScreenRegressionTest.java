package io.github.worldsmiths.samples.mesh3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.gdx.GdxEngineHost;
import io.github.worldsmiths.core.gdx.GdxJvmEngineServices;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * Desktop/JVM seam: scene load → async MESH COMPLETE → {@code SceneMeshBinder} bind → draw. Without
 * that path the shared host clears to black and the sample shows no visible mesh.
 */
class Mesh3dDesktopBlackScreenRegressionTest {

    @Test
    void jvmDesktopSceneLoadPathBindsMeshForVisibleDraw() throws Exception {
        Mesh3dGame game = new Mesh3dGame();
        GdxEngineHost host = new GdxEngineHost(game, GdxJvmEngineServices::create);
        CountDownLatch finished = new CountDownLatch(1);
        AtomicInteger frames = new AtomicInteger();
        AtomicReference<String> blackScreenDetail = new AtomicReference<>();
        final AtomicInteger finishSignals = new AtomicInteger();

        ApplicationListener harness =
                new ApplicationListener() {
                    @Override
                    public void create() {
                        host.create();
                    }

                    @Override
                    public void render() {
                        host.render();
                        int n = frames.incrementAndGet();
                        LoadState state = game.meshLoadHandle().state();
                        if (game.isMeshBound()) {
                            signalFinished(blackScreenDetail, finishSignals, finished, null);
                            return;
                        }
                        if (state == LoadState.FAILED) {
                            signalFinished(
                                    blackScreenDetail,
                                    finishSignals,
                                    finished,
                                    "black screen / mesh not drawn: scene-load MESH FAILED — "
                                            + game.meshLoadHandle().failureMessage());
                            return;
                        }
                        if (n >= 180) {
                            signalFinished(
                                    blackScreenDetail,
                                    finishSignals,
                                    finished,
                                    "black screen / mesh not drawn: no binder-ready mesh after "
                                            + n
                                            + " frames; load state="
                                            + state
                                            + ", meshBound=false (scene load→COMPLETE→binder sync never ready)");
                        }
                    }

                    @Override
                    public void resize(int width, int height) {
                        host.resize(width, height);
                    }

                    @Override
                    public void pause() {
                        host.pause();
                    }

                    @Override
                    public void resume() {
                        host.resume();
                    }

                    @Override
                    public void dispose() {
                        host.dispose();
                    }
                };

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(64, 64);
        config.setTitle("mesh3d-black-screen-regression");

        Thread gl =
                new Thread(
                        () -> new Lwjgl3Application(harness, config),
                        "mesh3d-lwjgl3-harness");
        gl.setDaemon(true);
        gl.start();

        assertTrue(finished.await(45, TimeUnit.SECONDS), "timed out waiting for desktop lifecycle");

        String detail = blackScreenDetail.get();
        if (detail != null) {
            fail(detail);
        }
        assertTrue(
                game.isMeshBound(),
                "black screen / mesh not drawn: expected binder-ready after scene load→COMPLETE");
        assertEquals(LoadState.COMPLETE, game.meshLoadHandle().state());

        gl.join(15_000L);
    }

    private static void signalFinished(
            AtomicReference<String> blackScreenDetail,
            AtomicInteger finishSignals,
            CountDownLatch finished,
            String failureDetail) {
        if (finishSignals.getAndIncrement() != 0) {
            return;
        }
        if (failureDetail != null) {
            blackScreenDetail.set(failureDetail);
        }
        finished.countDown();
        Gdx.app.exit();
    }
}
