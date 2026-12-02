package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Graphics;
import io.github.worldsmiths.core.HostPauseState;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.viewport.OrthoSizeHelper;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Shared LibGDX {@link ApplicationListener} that drives a {@link WorldsmithsGame}: clears the
 * framebuffer each frame, pumps assets, and delegates to {@link GdxPipelineFrames#runFrame}. Bag
 * creation is injected so web stays on cooperative factories without naming JVM asset tokens here.
 */
public final class GdxEngineHost implements ApplicationListener {

    /**
     * Color + depth clear each frame. Package-visible so unit tests can assert the depth bit without
     * a real GL context.
     */
    static final int FRAME_CLEAR_MASK = GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT;

    private final WorldsmithsGame game;
    private final Supplier<EngineServices> servicesFactory;
    /** Non-null only when tests inject a headless bag; production leaves this null. */
    private final EngineServices engineServicesOverride;
    private final HostPauseState pauseState = new HostPauseState();
    private EngineServices services;
    private SceneShapeRenderer sceneRenderer;

    public GdxEngineHost(WorldsmithsGame game, Supplier<EngineServices> servicesFactory) {
        this(game, servicesFactory, null, null);
    }

    /**
     * Package-visible test seam: inject a recording {@link SceneShapeRenderer} and/or Fake {@link
     * EngineServices} so headless tests can call {@link #create()} / {@link #updateAndRender(float)}
     * without a display.
     */
    GdxEngineHost(
            WorldsmithsGame game, SceneShapeRenderer sceneRenderer, EngineServices engineServices) {
        this(game, null, sceneRenderer, engineServices);
    }

    private GdxEngineHost(
            WorldsmithsGame game,
            Supplier<EngineServices> servicesFactory,
            SceneShapeRenderer sceneRenderer,
            EngineServices engineServices) {
        if (game == null) {
            throw new NullPointerException("game");
        }
        this.game = game;
        this.servicesFactory = servicesFactory;
        this.sceneRenderer = sceneRenderer;
        this.engineServicesOverride = engineServices;
    }

    @Override
    public void create() {
        if (engineServicesOverride != null) {
            services = engineServicesOverride;
        } else {
            services = servicesFactory.get();
        }
        bindPauseState(services);
        game.create(services);
    }

    private void bindPauseState(EngineServices services) {
        if (services instanceof FakeEngineServices) {
            ((FakeEngineServices) services).bindPauseState(pauseState);
        } else {
            GdxEngineServices.bindPauseState(services, pauseState);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (services != null) {
            GdxViewportResize.resize(services, game, width, height);
        }
    }

    @Override
    public void render() {
        if (pauseState.isPaused()) {
            return;
        }
        clearScreen();
        ensureSceneRenderer();
        updateAndRender(Gdx.graphics.getDeltaTime());
    }

    /**
     * Pumps assets then delegates one frame via {@link GdxPipelineFrames#runFrame}. Package-visible
     * so unit tests can exercise the lifecycle without starting a platform Application. Null current
     * scene yields an empty retained draw (no NPE). When paused, returns without pump or frame work.
     */
    void updateAndRender(float delta) {
        if (pauseState.isPaused()) {
            return;
        }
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

    /** Package-visible so tests and later bag wiring can observe the host-owned pause bit. */
    boolean isPaused() {
        return pauseState.isPaused();
    }

    private void ensureSceneRenderer() {
        if (sceneRenderer == null) {
            sceneRenderer =
                    new SceneShapeRenderer(
                            GdxRetainedSceneDraw.fromEngineServices(services),
                            retainedOrthoWidth(services),
                            retainedOrthoHeight(services));
        }
    }

    /**
     * Recording drawer wired like production retained ortho (logical sizes; graphics fallback when
     * logical ≤ 0). Package-visible for headless host / FakeViewport cross-asserts.
     */
    static SceneShapeRenderer recordingRetainedOrtho(EngineServices services) {
        return new SceneShapeRenderer(
                null, retainedOrthoWidth(services), retainedOrthoHeight(services));
    }

    /**
     * Retained ortho width: {@link io.github.worldsmiths.core.viewport.Viewport#logicalWidth()} when
     * positive, else {@link Gdx#graphics} width (bag graphics when Gdx is unset for headless).
     */
    static IntSupplier retainedOrthoWidth(final EngineServices services) {
        return OrthoSizeHelper.logicalWidth(services.viewport(), graphicsWidthSupplier(services));
    }

    /**
     * Retained ortho height: {@link io.github.worldsmiths.core.viewport.Viewport#logicalHeight()}
     * when positive, else graphics height.
     */
    static IntSupplier retainedOrthoHeight(final EngineServices services) {
        return OrthoSizeHelper.logicalHeight(services.viewport(), graphicsHeightSupplier(services));
    }

    /** Display / window width (Gdx when set, else bag graphics). Package-visible for particle bag. */
    static IntSupplier graphicsWidthSupplier(EngineServices services) {
        return graphicsWidthSupplier(services.graphics());
    }

    /** Display / window height (Gdx when set, else bag graphics). Package-visible for particle bag. */
    static IntSupplier graphicsHeightSupplier(EngineServices services) {
        return graphicsHeightSupplier(services.graphics());
    }

    /** Display width from {@link Gdx#graphics} when set, else {@code graphics}. Bag construction seam. */
    static IntSupplier graphicsWidthSupplier(final Graphics graphics) {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                if (Gdx.graphics != null) {
                    return Gdx.graphics.getWidth();
                }
                return graphics.getWidth();
            }
        };
    }

    /** Display height from {@link Gdx#graphics} when set, else {@code graphics}. Bag construction seam. */
    static IntSupplier graphicsHeightSupplier(final Graphics graphics) {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                if (Gdx.graphics != null) {
                    return Gdx.graphics.getHeight();
                }
                return graphics.getHeight();
            }
        };
    }

    @Override
    public void pause() {
        if (pauseState.isPaused()) {
            return;
        }
        pauseState.setPaused(true);
        game.pause();
    }

    @Override
    public void resume() {
        if (!pauseState.isPaused()) {
            return;
        }
        game.resume();
        pauseState.setPaused(false);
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
