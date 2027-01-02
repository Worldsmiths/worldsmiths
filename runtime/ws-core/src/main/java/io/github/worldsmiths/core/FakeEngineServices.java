package io.github.worldsmiths.core;

import io.github.worldsmiths.core.animation.FakeAnimation;
import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.physics.FakePhysics;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.viewport.FakeViewport;
import io.github.worldsmiths.core.viewport.OrthoSizeHelper;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * Always-non-null services bag for unit tests and headless game harnesses. Exposes typed fakes so
 * tests can set key/pointer/actions/clock/graphics/files/audio/ui/textures/log/assets/scenes
 * /pipeline/particles/physics/viewport/animation/save state and assert Draw2D / D3 / Audio / Ui /
 * Textures / Log / Assets / Scenes / Pipeline / Particles / Physics / Viewport / Animation / Save
 * recordings without a display. Constructs default {@link #worldCamera()} / {@link
 * #worldEnvironment()} (mesh3d-equivalent pose/lights; runtime defaults ≠ Godot editor preview).
 */
public final class FakeEngineServices implements EngineServices {
    /** Shared held/edge port for {@link #input()} keys and {@link #actions()} Control polls. */
    private final DeviceState devices = new DeviceState();
    private final FakeInput input = new FakeInput(devices);
    private final FakeActions actions = new FakeActions(devices);
    private final FakeClock clock = new FakeClock();
    private final FakeGraphics graphics = new FakeGraphics();
    private final FakeDraw2D draw2d = new FakeDraw2D();
    private final FakeFiles files = new FakeFiles();
    /** Shares {@link #files} for {@code putInternal} + {@code load} path reads. */
    private final FakeLocalization localization = new FakeLocalization(files);
    private final FakeTextures textures = new FakeTextures();
    /** Shares {@link #textures} so async TEXTURE COMPLETE merges into the sync cache (AC4). */
    private final FakeAssets assets = new FakeAssets(textures);
    /** Shares {@link #textures} so albedo map bind fail-closes like particles. */
    private final FakeD3 d3 = new FakeD3(assets, textures, files);
    /** Shares {@link #assets} so music bind consults MUSIC COMPLETE. */
    private final FakeAudio audio = new FakeAudio(assets);
    private final FakeUi ui = new FakeUi();
    private final FakeUiKit uiKit = new FakeUiKit();
    private final FakeLog log = new FakeLog();
    /** Shares {@link #files}, {@link #textures}, and {@link #assets} for path load preload/request. */
    private final FakeScenes scenes = new FakeScenes(files, textures, assets);
    /** Engine-owned mesh bind; installed via {@link SceneMeshBagSupport}. */
    private final SceneMeshBinder sceneMeshBinder;
    /** Engine-owned particle bind; installed via {@link SceneParticleBagSupport}. */
    private final SceneParticleBinder sceneParticleBinder;
    /** Engine-owned physics bind; installed via {@link ScenePhysicsBagSupport}. */
    private final ScenePhysicsBinder scenePhysicsBinder;
    private final FakeViewport viewport = new FakeViewport();
    /** Shared so FakePhysics STEP and FakeParticles UPDATE can be ordered in one frame. */
    private final FakeScheduleSeq scheduleSeq = new FakeScheduleSeq();
    /** Shares {@link #textures}; WORLD/OVERLAY ortho from {@link OrthoSizeHelper} + graphics. */
    private final FakeParticles particles = newParticles(textures, viewport, graphics, scheduleSeq);
    private final FakePhysics physics = new FakePhysics(scheduleSeq);
    private final FakeAnimation animation = new FakeAnimation(scheduleSeq);
    /**
     * Before-physics, after-physics, and after-animation hooks capture {@code this} so binder sync
     * sees the bag;
     * install runs in the instance init block after field construction, but the runnables only
     * fire on {@code runFrame}.
     */
    private final FakePipeline pipeline =
            new FakePipeline(
                    physics,
                    animation,
                    particles,
                    new Runnable() {
                        @Override
                        public void run() {
                            ScenePhysicsBagSupport.syncAll(
                                    FakeEngineServices.this, scenes.roots());
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            ScenePhysicsBagSupport.writeback(FakeEngineServices.this);
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            SceneParticleBagSupport.syncAll(
                                    FakeEngineServices.this, scenes.roots());
                        }
                    });
    private final FakeSave save;
    private final FakeNet net;
    private final Extensions extensions = new Extensions();
    /** Host rebinds this to its owned holder in {@code GdxEngineHost#create}. */
    private HostPauseState pauseState = new HostPauseState();
    private Camera worldCamera;
    private Environment worldEnvironment;

    public FakeEngineServices() {
        this(new HashMap<String, Object>(), FakeNet.standalone());
    }

    /**
     * Build a Fake bag whose {@link #save()} shares {@code durableSave} with other bags/sessions.
     * Needed by two-session sample tests that flush in bag A then construct bag B over the same map.
     */
    public FakeEngineServices(Map<String, Object> durableSave) {
        this(durableSave, FakeNet.standalone());
    }

    /**
     * Two-bag net tests: paired host/joiner {@link FakeNet} instances on one shared {@link
     * FakeNet.Bus}.
     */
    public static FakeEngineServices withNetBus(FakeNet.Bus bus, FakeNet.Role role) {
        return new FakeEngineServices(new HashMap<String, Object>(), FakeNet.onBus(bus, role));
    }

    private FakeEngineServices(Map<String, Object> durableSave, FakeNet net) {
        this.save = new FakeSave(durableSave);
        this.net = net;
        draw2d.bindTextures(textures);
        uiKit.bindTextures(textures);
        uiKit.bindFiles(files);
        setWorldCamera(WorldSeats.defaultPerspectiveCamera(d3, graphics));
        setWorldEnvironment(WorldSeats.defaultEnvironment(d3));
    }

    {
        sceneMeshBinder = SceneMeshBagSupport.install(this, assets, scenes);
        sceneParticleBinder = SceneParticleBagSupport.install(this, particles, scenes);
        scenePhysicsBinder = ScenePhysicsBagSupport.install(this, physics, scenes);
        particles.bindCameraServices(this);
        viewport.bindCameraServices(this);
        draw2d.bindCameraServices(this);
        scenes.addTeardownHook(
                new SceneTeardownHook() {
                    @Override
                    public void onTeardown(Scene leaving) {
                        physics.clearOwnedBy(leaving);
                        animation.clearOwnedBy(leaving);
                    }
                });
        scenes.addCascadeEndHook(
                new SceneCascadeEndHook() {
                    @Override
                    public void onCascadeEnd() {
                        physics.clear();
                        animation.clear();
                    }
                });
    }

    /** Same-package resolve of the engine-owned scene mesh binder (tests / host wiring). */
    SceneMeshBinder sceneMeshBinder() {
        return sceneMeshBinder;
    }

    /** Same-package resolve of the engine-owned scene particle binder (tests / host wiring). */
    SceneParticleBinder sceneParticleBinder() {
        return sceneParticleBinder;
    }

    /** Same-package resolve of the engine-owned scene physics binder (tests / host wiring). */
    ScenePhysicsBinder scenePhysicsBinder() {
        return scenePhysicsBinder;
    }

    private static FakeParticles newParticles(
            FakeTextures textures,
            FakeViewport viewport,
            FakeGraphics graphics,
            FakeScheduleSeq scheduleSeq) {
        IntSupplier displayW =
                OrthoSizeHelper.displayWidth(
                        new IntSupplier() {
                            @Override
                            public int getAsInt() {
                                return graphics.getWidth();
                            }
                        });
        IntSupplier displayH =
                OrthoSizeHelper.displayHeight(
                        new IntSupplier() {
                            @Override
                            public int getAsInt() {
                                return graphics.getHeight();
                            }
                        });
        return new FakeParticles(
                textures,
                OrthoSizeHelper.logicalWidth(viewport, displayW),
                OrthoSizeHelper.logicalHeight(viewport, displayH),
                displayW,
                displayH,
                scheduleSeq);
    }

    @Override
    public FakeInput input() {
        return input;
    }

    @Override
    public FakeActions actions() {
        return actions;
    }

    @Override
    public FakeClock clock() {
        return clock;
    }

    @Override
    public FakeGraphics graphics() {
        return graphics;
    }

    @Override
    public FakeDraw2D draw2d() {
        return draw2d;
    }

    @Override
    public FakeFiles files() {
        return files;
    }

    @Override
    public FakeD3 d3() {
        return d3;
    }

    @Override
    public FakeAudio audio() {
        return audio;
    }

    @Override
    public FakeUi ui() {
        return ui;
    }

    @Override
    public FakeTextures textures() {
        return textures;
    }

    @Override
    public FakeUiKit uiKit() {
        return uiKit;
    }

    @Override
    public FakeLog log() {
        return log;
    }

    @Override
    public FakeAssets assets() {
        return assets;
    }

    @Override
    public FakeScenes scenes() {
        return scenes;
    }

    @Override
    public FakePipeline pipeline() {
        return pipeline;
    }

    @Override
    public FakeParticles particles() {
        return particles;
    }

    @Override
    public FakePhysics physics() {
        return physics;
    }

    @Override
    public FakeViewport viewport() {
        return viewport;
    }

    @Override
    public FakeLocalization localization() {
        return localization;
    }

    @Override
    public FakeAnimation animation() {
        return animation;
    }

    @Override
    public FakeSave save() {
        return save;
    }

    @Override
    public FakeNet net() {
        return net;
    }

    @Override
    public Extensions extensions() {
        return extensions;
    }

    @Override
    public boolean isPaused() {
        return pauseState.isPaused();
    }

    @Override
    public Camera worldCamera() {
        return worldCamera;
    }

    @Override
    public Camera2DView worldCamera2D() {
        return Camera2DResolve.resolve(scenes.roots());
    }

    @Override
    public void setWorldCamera(Camera camera) {
        if (camera == null) {
            throw new NullPointerException("camera");
        }
        this.worldCamera = camera;
        particles.setActiveCamera(camera);
    }

    @Override
    public Environment worldEnvironment() {
        return worldEnvironment;
    }

    @Override
    public void setWorldEnvironment(Environment environment) {
        if (environment == null) {
            throw new NullPointerException("environment");
        }
        this.worldEnvironment = environment;
    }

    /**
     * Host-only: replace the bag's pause holder with the host-owned bit so {@link #isPaused()}
     * tracks freeze under {@code host.pause()} / {@code host.resume()}.
     */
    public void bindPauseState(HostPauseState pauseState) {
        if (pauseState == null) {
            throw new NullPointerException("pauseState");
        }
        this.pauseState = pauseState;
    }
}
