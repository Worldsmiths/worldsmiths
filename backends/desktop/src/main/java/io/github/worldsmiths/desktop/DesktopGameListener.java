package io.github.worldsmiths.desktop;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.gdx.GdxEngineServices;
import io.github.worldsmiths.core.gdx.GdxJvmEngineServices;
import io.github.worldsmiths.core.gdx.GdxPipelineFrames;
import io.github.worldsmiths.core.gdx.GdxRetainedSceneDraw;
import io.github.worldsmiths.core.gdx.GdxViewportResize;
import io.github.worldsmiths.core.gdx.SceneShapeRenderer;

/**
 * LibGDX {@link ApplicationListener} that drives a {@link WorldsmithsGame}, clears the framebuffer
 * each frame, and delegates the frame to {@link GdxPipelineFrames#runFrame} (world + retained scene →
 * post → overlay).
 */
public final class DesktopGameListener implements ApplicationListener {

    /**
     * Color + depth clear each frame. Package-visible so unit tests can assert the depth bit without
     * a real GL context (same spirit as {@link SceneShapeRenderer#recordingOnly()}).
     */
    static final int FRAME_CLEAR_MASK = GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT;

    private final WorldsmithsGame game;
    /** Non-null only when tests inject a headless bag; production leaves this null. */
    private final EngineServices engineServicesOverride;
    private EngineServices services;
    private SceneShapeRenderer sceneRenderer;

    public DesktopGameListener(WorldsmithsGame game) {
        this(game, null, null);
    }

    /**
     * Package-visible constructor so unit tests can inject a recording {@link SceneShapeRenderer}
     * without constructing a real libGDX drawer (no LWJGL / display).
     */
    DesktopGameListener(WorldsmithsGame game, SceneShapeRenderer sceneRenderer) {
        this(game, sceneRenderer, null);
    }

    /**
     * Package-visible test seam: inject {@link EngineServices} so headless tests can call
     * {@link #create()} without assembling a GDX-backed bag (no LWJGL / display).
     */
    DesktopGameListener(
            WorldsmithsGame game, SceneShapeRenderer sceneRenderer, EngineServices engineServices) {
        if (game == null) {
            throw new NullPointerException("game");
        }
        this.game = game;
        this.sceneRenderer = sceneRenderer;
        this.engineServicesOverride = engineServices;
    }

    @Override
    public void create() {
        // Backends assemble the portable bag after Application start (GDX live).
        services =
                engineServicesOverride != null
                        ? engineServicesOverride
                        : GdxJvmEngineServices.create();
        game.create(services);
    }

    @Override
    public void resize(int width, int height) {
        if (services != null) {
            GdxViewportResize.resize(services, game, width, height);
        }
    }

    @Override
    public void render() {
        clearScreen();
        ensureSceneRenderer();
        updateAndRender(Gdx.graphics.getDeltaTime());
    }

    /**
     * Pumps assets then delegates one frame via {@link GdxPipelineFrames#runFrame}. Package-visible
     * so unit tests can exercise the lifecycle without starting LWJGL or requiring a display. Null
     * current scene yields an empty retained draw (no NPE).
     */
    void updateAndRender(float delta) {
        GdxEngineServices.pumpAssets(services);
        GdxPipelineFrames.runFrame(
                services.pipeline(),
                game,
                delta,
                services,
                new GdxPipelineFrames.RetainedScenePass() {
                    @Override
                    public void draw(Scene current) {
                        if (sceneRenderer != null) {
                            sceneRenderer.render(current);
                        }
                    }
                });
    }

    private void ensureSceneRenderer() {
        if (sceneRenderer == null) {
            sceneRenderer =
                    new SceneShapeRenderer(GdxRetainedSceneDraw.fromEngineServices(services));
        }
    }

    @Override
    public void pause() {
        // No-op for D1.
    }

    @Override
    public void resume() {
        // No-op for D1.
    }

    @Override
    public void dispose() {
        game.dispose();
        if (sceneRenderer != null) {
            sceneRenderer.dispose();
        }
        GdxEngineServices.disposeTextures(services);
    }

    private static void clearScreen() {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(FRAME_CLEAR_MASK);
    }
}
