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
import java.util.List;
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
    private SceneMeshRenderer meshRenderer;
    private boolean disposed;
    /**
     * Package-visible dispose-order probe for Fake tests; null/unused in production. Stages:
     * {@code game}, {@code drawer}, {@code draw2d}, {@code disposeTextures}.
     */
    List<String> disposeOrderProbe;
    /**
     * Package-visible retained-pass order probe for Fake tests; null/unused in production. Records
     * {@code "3d"} then {@code "2d"} when each half of the retained world pass runs.
     */
    List<String> retainedPassOrderProbe;

    public GdxEngineHost(WorldsmithsGame game, Supplier<EngineServices> servicesFactory) {
        this(game, servicesFactory, null, null, null);
    }

    /**
     * Headless Fake host with recording 2D + 3D drawers injected (D11). Sample / cross-module tests
     * use this so {@link #updateAndRender(float)} drives retained BATCH_* without a display and
     * without relying on production {@link #ensureSceneMeshRenderer()} lazy create.
     */
    public static GdxEngineHost forFakeRecording(
            WorldsmithsGame game, EngineServices engineServices) {
        return new GdxEngineHost(
                game,
                SceneShapeRenderer.recordingOnly(),
                SceneMeshRenderer.recordingOnly(),
                engineServices);
    }

    /**
     * Package-visible test seam: inject a recording {@link SceneShapeRenderer} and/or Fake {@link
     * EngineServices} so headless tests can call {@link #create()} / {@link #updateAndRender(float)}
     * without a display.
     */
    GdxEngineHost(
            WorldsmithsGame game, SceneShapeRenderer sceneRenderer, EngineServices engineServices) {
        this(game, null, sceneRenderer, null, engineServices);
    }

    /**
     * Package-visible test seam: inject recording 2D + 3D drawers and/or Fake {@link
     * EngineServices} for retained mesh host frames without a display.
     */
    GdxEngineHost(
            WorldsmithsGame game,
            SceneShapeRenderer sceneRenderer,
            SceneMeshRenderer meshRenderer,
            EngineServices engineServices) {
        this(game, null, sceneRenderer, meshRenderer, engineServices);
    }

    private GdxEngineHost(
            WorldsmithsGame game,
            Supplier<EngineServices> servicesFactory,
            SceneShapeRenderer sceneRenderer,
            SceneMeshRenderer meshRenderer,
            EngineServices engineServices) {
        if (game == null) {
            throw new NullPointerException("game");
        }
        this.game = game;
        this.servicesFactory = servicesFactory;
        this.sceneRenderer = sceneRenderer;
        this.meshRenderer = meshRenderer;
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
        if (disposed || pauseState.isPaused()) {
            return;
        }
        clearScreen();
        ensureSceneRenderer();
        ensureSceneMeshRenderer();
        updateAndRender(Gdx.graphics.getDeltaTime());
    }

    /**
     * How many mesh instances the retained 3D drawer submitted on the most recent pass (0 if no
     * drawer or skipped). Sample black-screen / COMPLETE→draw harnesses poll this after {@link
     * #render()} / {@link #updateAndRender(float)}.
     */
    public int lastRetainedMeshDrawCount() {
        return meshRenderer == null ? 0 : meshRenderer.lastDrawnCount();
    }

    /**
     * Pumps assets then delegates one frame via {@link GdxPipelineFrames#runFrame}. Public so
     * sample / Fake tests (and in-package host tests) can exercise the lifecycle without starting a
     * platform Application. Null current scene yields an empty retained draw (no NPE). When paused
     * or disposed, returns without pump or frame work. Retained world pass draws <strong>3D then
     * 2D</strong> (R1: GL state reset before ortho 2D).
     */
    public void updateAndRender(float delta) {
        if (disposed || pauseState.isPaused()) {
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
                    public void draw(List<Scene> roots) {
                        // Sibling roots: registry insert order. One 3D sync+batch across all
                        // roots, then 2D each root in the same order.
                        if (meshRenderer != null) {
                            meshRenderer.renderAll(roots, services);
                            recordRetainedPass("3d");
                        }
                        // Skip when Fake/override bag: no display, and Gdx.gl may be a stale
                        // static from a prior Lwjgl3 test in the same JVM.
                        if (engineServicesOverride == null) {
                            resetGlStateForOrtho2d();
                        }
                        if (sceneRenderer != null) {
                            sceneRenderer.renderAll(roots);
                            recordRetainedPass("2d");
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
                            retainedOrthoHeight(services),
                            services);
        }
    }

    private void ensureSceneMeshRenderer() {
        if (meshRenderer == null) {
            meshRenderer = new SceneMeshRenderer(null);
        }
    }

    /**
     * After retained 3D ModelBatch, restore GL defaults so ortho 2D ShapeRenderer / SpriteBatch work
     * (R1). No-op when headless ({@link Gdx#gl} unset).
     */
    static void resetGlStateForOrtho2d() {
        if (Gdx.gl == null) {
            return;
        }
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void recordRetainedPass(String stage) {
        if (retainedPassOrderProbe != null) {
            retainedPassOrderProbe.add(stage);
        }
    }

    /**
     * Recording drawer wired like production retained ortho (logical sizes; graphics fallback when
     * logical ≤ 0). Package-visible for headless host / FakeViewport cross-asserts.
     */
    static SceneShapeRenderer recordingRetainedOrtho(EngineServices services) {
        return new SceneShapeRenderer(
                null, retainedOrthoWidth(services), retainedOrthoHeight(services), services);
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
        if (disposed || pauseState.isPaused()) {
            return;
        }
        pauseState.setPaused(true);
        GdxEngineServices.releaseBackspaceHold(services);
        game.pause();
    }

    @Override
    public void resume() {
        if (disposed || !pauseState.isPaused()) {
            return;
        }
        GdxEngineServices.releaseBackspaceHold(services);
        game.resume();
        pauseState.setPaused(false);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        try {
            game.dispose();
            recordDisposeStage("game");
        } finally {
            if (meshRenderer != null) {
                meshRenderer.dispose();
            }
            if (sceneRenderer != null) {
                sceneRenderer.dispose();
                recordDisposeStage("drawer");
            }
            if (services != null) {
                services.draw2d().dispose();
                recordDisposeStage("draw2d");
            }
            GdxEngineServices.disposeTextures(services);
            recordDisposeStage("disposeTextures");
        }
    }

    private void recordDisposeStage(String stage) {
        if (disposeOrderProbe != null) {
            disposeOrderProbe.add(stage);
        }
    }

    private static void clearScreen() {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(FRAME_CLEAR_MASK);
    }
}
