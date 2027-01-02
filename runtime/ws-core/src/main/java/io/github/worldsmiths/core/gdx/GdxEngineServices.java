package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Assets;
import io.github.worldsmiths.core.Audio;
import io.github.worldsmiths.core.Camera2DResolve;
import io.github.worldsmiths.core.Camera2DView;
import io.github.worldsmiths.core.Clock;
import io.github.worldsmiths.core.DefaultActions;
import io.github.worldsmiths.core.DefaultSave;
import io.github.worldsmiths.core.DefaultScenes;
import io.github.worldsmiths.core.DeviceState;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeAssets;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Files;
import io.github.worldsmiths.core.Graphics;
import io.github.worldsmiths.core.HostPauseState;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.DefaultLocalization;
import io.github.worldsmiths.core.FakeFiles;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Log;
import io.github.worldsmiths.core.DefaultNet;
import io.github.worldsmiths.core.Net;
import io.github.worldsmiths.core.net.NoopPeer;
import io.github.worldsmiths.core.net.Peer;
import io.github.worldsmiths.core.Save;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneCascadeEndHook;
import io.github.worldsmiths.core.SceneMeshBagSupport;
import io.github.worldsmiths.core.SceneParticleBagSupport;
import io.github.worldsmiths.core.ScenePhysicsBagSupport;
import io.github.worldsmiths.core.Scenes;
import io.github.worldsmiths.core.SceneTeardownHook;
import io.github.worldsmiths.core.Textures;
import io.github.worldsmiths.core.Ui;
import io.github.worldsmiths.core.WorldSeats;
import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.animation.DefaultAnimation;
import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.pipeline.Pipeline;
import io.github.worldsmiths.core.ui.DefaultUiKit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.viewport.DefaultViewport;
import io.github.worldsmiths.core.viewport.OrthoSizeHelper;
import io.github.worldsmiths.core.viewport.Viewport;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntSupplier;

/**
 * Factory for a GDX-backed {@link EngineServices} bag with a TeaVM-safe cooperative assets path.
 * Web calls {@link #createCooperative()}. Desktop / Android / iOS use the separate JVM factory in
 * this package so the threaded loader stack stays off the web-reachable call graph. Games should
 * not import this package — use the bag passed to {@link
 * io.github.worldsmiths.core.WorldsmithsGame#create(EngineServices)}.
 */
public final class GdxEngineServices {
    private GdxEngineServices() {}

    /**
     * Assembles non-null Input/Clock/Graphics/Draw2D/Files/D3/Audio/Ui/Textures/Log/Assets/Scenes
     * wrappers around {@code Gdx} statics with cooperative (≤1 open/pump) async assets. Sets
     * Application log level to {@link Application#LOG_DEBUG} so author {@code debug} calls are
     * visible on every backend. Used by the web listener.
     */
    public static EngineServices createCooperative() {
        GdxTextures textures = new GdxTextures();
        GdxMeshes meshes = new GdxMeshes();
        return bag(textures, new GdxAssets(textures, meshes), NoopPeer.INSTANCE);
    }

    /**
     * Shared bag wiring for cooperative and JVM factories. Package-visible so the JVM-only factory
     * can assemble an identical bag with a different assets backend.
     */
    static EngineServices bag(GdxTextures textures, GdxPumpableAssets assets) {
        return bag(textures, assets, NoopPeer.INSTANCE);
    }

    static EngineServices bag(GdxTextures textures, GdxPumpableAssets assets, Peer peer) {
        GdxMeshes meshes = meshesFrom(assets);
        GdxFiles files = new GdxFiles();
        DeviceState devices = new DeviceState();
        GdxActionDevices actionDevices = new GdxActionDevices(devices, defaultGamepadSource());
        DefaultViewport viewport = new DefaultViewport();
        GdxGraphics graphics = new GdxGraphics();
        IntSupplier displayW = GdxEngineHost.graphicsWidthSupplier(graphics);
        IntSupplier displayH = GdxEngineHost.graphicsHeightSupplier(graphics);
        GdxParticles particles =
                new GdxParticles(
                        textures,
                        OrthoSizeHelper.logicalWidth(viewport, displayW),
                        OrthoSizeHelper.logicalHeight(viewport, displayH),
                        OrthoSizeHelper.displayWidth(displayW),
                        OrthoSizeHelper.displayHeight(displayH));
        final GdxPhysics physics = new GdxPhysics();
        final Animation animation = new DefaultAnimation();
        DefaultScenes scenes = new DefaultScenes(files, textures, assets);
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
        PointerEdgeAccumulator pointerEdges = new PointerEdgeAccumulator();
        TextEdgeAccumulator textEdges = new TextEdgeAccumulator();
        boolean textSinkPresent = installInputEdgeMultiplexer(pointerEdges, textEdges);
        D3 d3 = new GdxD3(meshes, viewport, textures, files);
        // Pipeline is built before Bag exists; sync hook reads the bag via this holder.
        final AtomicReference<EngineServices> servicesRef = new AtomicReference<EngineServices>();
        final DefaultScenes scenesForSync = scenes;
        GdxPipeline pipeline =
                new GdxPipeline(
                        physics,
                        animation,
                        particles,
                        viewport,
                        new Runnable() {
                            @Override
                            public void run() {
                                EngineServices services = servicesRef.get();
                                if (services != null) {
                                    ScenePhysicsBagSupport.syncAll(
                                            services, scenesForSync.roots());
                                }
                            }
                        },
                        new Runnable() {
                            @Override
                            public void run() {
                                EngineServices services = servicesRef.get();
                                if (services != null) {
                                    ScenePhysicsBagSupport.writeback(services);
                                }
                            }
                        },
                        new Runnable() {
                            @Override
                            public void run() {
                                EngineServices services = servicesRef.get();
                                if (services != null) {
                                    SceneParticleBagSupport.syncAll(
                                            services, scenesForSync.roots());
                                }
                            }
                        });
        final GdxDraw2D draw2d = new GdxDraw2D(textures);
        final GdxUi ui = new GdxUi();
        draw2d.bindFlushFonts(
                new Runnable() {
                    @Override
                    public void run() {
                        ui.flushOpenFontBatches();
                    }
                });
        ui.bindFlushDraw2d(
                new Runnable() {
                    @Override
                    public void run() {
                        draw2d.flushSprites();
                    }
                });
        pipeline.setImmediate2dFlush(
                new Runnable() {
                    @Override
                    public void run() {
                        draw2d.flushSprites();
                        ui.flushOpenFontBatches();
                    }
                });
        Bag bag =
                new Bag(
                        new GdxInput(devices, pointerEdges, textEdges, textSinkPresent),
                        new DefaultActions(devices),
                        actionDevices,
                        new GdxClock(),
                        graphics,
                        draw2d,
                        files,
                        d3,
                        audioBoundTo(assets),
                        ui,
                        textures,
                        assets,
                        createLog(gdxAppLogging()),
                        new DefaultUiKit(textures, files),
                        scenes,
                        pipeline,
                        particles,
                        physics,
                        viewport,
                        new DefaultLocalization(files),
                        animation,
                        new DefaultSave(new GdxPreferencesSaveBackend()),
                        new DefaultNet(peer),
                        new EngineServices.Extensions());
        servicesRef.set(bag);
        particles.bindCameraServices(bag);
        viewport.bindCameraServices(bag);
        draw2d.bindCameraServices(bag);
        SceneMeshBagSupport.install(bag, assets, scenes);
        SceneParticleBagSupport.install(bag, particles, scenes);
        ScenePhysicsBagSupport.install(bag, physics, scenes);
        bag.setWorldCamera(WorldSeats.defaultPerspectiveCamera(d3, graphics));
        bag.setWorldEnvironment(WorldSeats.defaultEnvironment(d3));
        return bag;
    }

    /**
     * iOS stays soft-absent via {@link EmptyGamepadSource}: no {@code gdx-controllers-ios}, no
     * {@code IosControllerManager} forceLink, and no hardware pad AC in ticket 04. Desktop / web /
     * Android poll via {@link ControllersGamepadSource}.
     */
    static GamepadSource defaultGamepadSource() {
        if (Gdx.app != null && Gdx.app.getType() == ApplicationType.iOS) {
            return EmptyGamepadSource.INSTANCE;
        }
        return new ControllersGamepadSource();
    }

    /**
     * Package-visible headless seam: cooperative assets instance (no Application / GL).
     */
    static Assets newCooperativeAssetsForTest(GdxTextures textures) {
        return new GdxAssets(textures);
    }

    private static GdxMeshes meshesFrom(GdxPumpableAssets assets) {
        return assets.meshesForD3Bind();
    }

    /**
     * Audio for this bag. Music bind uses {@link GdxPumpableAssets#musicsForAudioBind()} — the same
     * registry the assets backend filled. Do not construct another {@link GdxMusics}.
     */
    static Audio audioBoundTo(GdxPumpableAssets assets) {
        return new GdxAudio(assets.musicsForAudioBind());
    }

    /**
     * Advances in-flight async loads for a bag from {@link #createCooperative()} or the JVM
     * factory, or a {@link FakeAssets} when tests inject {@link FakeEngineServices}. Also syncs
     * GDX devices into {@link DeviceState} and ticks {@link Actions} edges when the bag was
     * assembled by a GDX factory. No-op for unknown bags. Call once per frame before {@code
     * game.update}.
     */
    public static void pumpAssets(EngineServices services) {
        if (services instanceof Bag) {
            Bag bag = (Bag) services;
            if (bag.input instanceof GdxInput) {
                ((GdxInput) bag.input).beginFrame();
            }
            if (bag.net instanceof DefaultNet) {
                ((DefaultNet) bag.net).pump();
            }
            bag.gdxAssets.pump();
            if (bag.actionDevices != null && bag.actions != null) {
                bag.actionDevices.sync();
                bag.actions.tick();
            }
            return;
        }
        if (services instanceof FakeEngineServices) {
            ((FakeEngineServices) services).assets().pump();
        } else if (services != null) {
            Assets assets = services.assets();
            if (assets instanceof FakeAssets) {
                ((FakeAssets) assets).pump();
            }
        }
    }

    /**
     * Host pause/resume: drop a stuck BACKSPACE hold. TeaVM hide/blur does not deliver DEL {@code
     * keyUp}. No-op for Fake or missing bags.
     */
    static void releaseBackspaceHold(EngineServices services) {
        if (services instanceof Bag) {
            Bag bag = (Bag) services;
            if (bag.input instanceof GdxInput) {
                ((GdxInput) bag.input).releaseBackspaceHold();
            }
        }
    }

    /**
     * Sets {@link Application#LOG_DEBUG} on {@code appLogging} and returns a {@link GdxLog} over
     * its sink. Package-visible headless seam: factories call this before bag assembly; unit tests
     * inject a recording {@link AppLogging} without a live Application / GL (full bag create still
     * needs GL for Draw2D).
     */
    static GdxLog createLog(AppLogging appLogging) {
        appLogging.setLogLevel(Application.LOG_DEBUG);
        return new GdxLog(appLogging.sink());
    }

    private static AppLogging gdxAppLogging() {
        return new AppLogging() {
            @Override
            public void setLogLevel(int logLevel) {
                Gdx.app.setLogLevel(logLevel);
            }

            @Override
            public GdxLog.Sink sink() {
                return new GdxLog.Sink() {
                    @Override
                    public void debug(String tag, String message) {
                        Gdx.app.debug(tag, message);
                    }

                    @Override
                    public void log(String tag, String message) {
                        Gdx.app.log(tag, message);
                    }

                    @Override
                    public void error(String tag, String message) {
                        Gdx.app.error(tag, message);
                    }

                    @Override
                    public void error(String tag, String message, Throwable exception) {
                        Gdx.app.error(tag, message, exception);
                    }
                };
            }
        };
    }

    /**
     * Narrow Application logging seam: {@link #setLogLevel(int)} plus a {@link GdxLog.Sink}.
     * Production factories wrap {@code Gdx.app}; unit tests inject a recording stub via {@link
     * #createLog(AppLogging)}.
     */
    interface AppLogging {
        void setLogLevel(int logLevel);

        GdxLog.Sink sink();
    }

    /**
     * Host-only: bind the host-owned pause bit into a GDX factory bag so {@link
     * EngineServices#isPaused()} tracks freeze. No-op for unknown bags.
     */
    static void bindPauseState(EngineServices services, HostPauseState pauseState) {
        if (services instanceof Bag) {
            ((Bag) services).bindPauseState(pauseState);
        }
    }

    /**
     * Installs an {@link InputMultiplexer} with {@link PointerEdgeSink} then {@link TextEdgeSink}
     * so wheel, primary touchUp, and {@code keyTyped} reach their accumulators before any later
     * processor. No-op when {@code Gdx.input} is absent (headless) — pointer Acc stays empty
     * (soft-zero scroll / event-path release); text sink is reported absent so {@link
     * GdxInput#requestTextFocus()} fails closed.
     *
     * @return {@code true} when both sinks were installed on a live {@code Gdx.input}
     */
    static boolean installInputEdgeMultiplexer(
            PointerEdgeAccumulator pointerEdges, TextEdgeAccumulator textEdges) {
        if (Gdx.input == null) {
            return false;
        }
        InputMultiplexer mux = new InputMultiplexer();
        mux.addProcessor(new PointerEdgeSink(pointerEdges));
        mux.addProcessor(new TextEdgeSink(textEdges));
        Gdx.input.setInputProcessor(mux);
        return true;
    }

    /**
     * Package-visible unwrap of the GDX texture cache from a bag created by a GDX factory. Used by
     * retained-scene draw so backends share the same preload/resolve cache as games.
     */
    static GdxTextures requireGdxTextures(EngineServices services) {
        if (!(services instanceof Bag)) {
            throw new IllegalArgumentException(
                    "EngineServices must be created by a GdxEngineServices factory");
        }
        return ((Bag) services).gdxTextures;
    }

    /**
     * Package-visible headless bag for {@link GdxAssets} / pump / dispose tests without a live
     * Application / GL context. Only {@link EngineServices#textures()}, {@link
     * EngineServices#assets()}, and dispose/pump helpers are valid.
     */
    static EngineServices bagForAssetsTest(GdxTextures textures, GdxPumpableAssets assets) {
        return bagForAssetsTest(textures, assets, null, null);
    }

    /**
     * Headless bag like {@link #bagForAssetsTest(GdxTextures, GdxPumpableAssets)} with an optional
     * {@link Particles} seat (for dispose-order tests).
     */
    static EngineServices bagForAssetsTest(
            GdxTextures textures, GdxPumpableAssets assets, Particles particles) {
        return bagForAssetsTest(textures, assets, particles, null);
    }

    /**
     * Headless bag with optional {@link Particles} and {@link Physics} seats (dispose-order tests).
     */
    static EngineServices bagForAssetsTest(
            GdxTextures textures, GdxPumpableAssets assets, Particles particles, Physics physics) {
        return new Bag(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                textures,
                assets,
                null,
                null,
                null,
                null,
                particles,
                physics,
                null,
                new DefaultLocalization(new FakeFiles()),
                new DefaultAnimation(),
                new DefaultSave(HeadlessSaveBackend.INSTANCE),
                new DefaultNet(NoopPeer.INSTANCE),
                new EngineServices.Extensions());
    }

    /**
     * Disposes in-flight async loads, physics/particle/pipeline adapters, then the engine-owned
     * texture cache when {@code services} was assembled by a GDX factory. Adapters release shared
     * texture refs before the cache disposes GPU objects. No-op for Fake / injected bags. Call from
     * backend listener teardown after the scene renderer shuts down.
     */
    public static void disposeTextures(EngineServices services) {
        if (services instanceof Bag) {
            Bag bag = (Bag) services;
            bag.gdxAssets.dispose();
            if (bag.pipeline instanceof GdxPipeline) {
                ((GdxPipeline) bag.pipeline).dispose();
            }
            if (bag.physics instanceof GdxPhysics) {
                ((GdxPhysics) bag.physics).dispose();
            }
            if (bag.particles instanceof GdxParticles) {
                ((GdxParticles) bag.particles).dispose();
            }
            bag.gdxTextures.dispose();
        }
    }

    private static final class Bag implements EngineServices {
        private final Input input;
        private final Actions actions;
        private final GdxActionDevices actionDevices;
        private final Clock clock;
        private final Graphics graphics;
        private final Draw2D draw2d;
        private final Files files;
        private final D3 d3;
        private final Audio audio;
        private final Ui ui;
        private final GdxTextures gdxTextures;
        private final GdxPumpableAssets gdxAssets;
        private final Log log;
        private final UiKit uiKit;
        private final Scenes scenes;
        private final Pipeline pipeline;
        private final Particles particles;
        private final Physics physics;
        private final Viewport viewport;
        private final Localization localization;
        private final Animation animation;
        private final Save save;
        private final Net net;
        private final Extensions extensions;
        private HostPauseState pauseState;
        private Camera worldCamera;
        private Environment worldEnvironment;

        Bag(
                Input input,
                Actions actions,
                GdxActionDevices actionDevices,
                Clock clock,
                Graphics graphics,
                Draw2D draw2d,
                Files files,
                D3 d3,
                Audio audio,
                Ui ui,
                GdxTextures gdxTextures,
                GdxPumpableAssets gdxAssets,
                Log log,
                UiKit uiKit,
                Scenes scenes,
                Pipeline pipeline,
                Particles particles,
                Physics physics,
                Viewport viewport,
                Localization localization,
                Animation animation,
                Save save,
                Net net,
                Extensions extensions) {
            this.input = input;
            this.actions = actions;
            this.actionDevices = actionDevices;
            this.clock = clock;
            this.graphics = graphics;
            this.draw2d = draw2d;
            this.files = files;
            this.d3 = d3;
            this.audio = audio;
            this.ui = ui;
            this.gdxTextures = gdxTextures;
            this.gdxAssets = gdxAssets;
            this.log = log;
            this.uiKit = uiKit;
            if (uiKit != null) {
                if (input != null) {
                    uiKit.bindInput(input);
                }
                if (clock != null && uiKit instanceof DefaultUiKit) {
                    ((DefaultUiKit) uiKit).bindClock(clock);
                }
            }
            this.scenes = scenes;
            this.pipeline = pipeline;
            this.particles = particles;
            this.physics = physics;
            this.viewport = viewport;
            this.localization = localization;
            this.animation = animation;
            this.save = save;
            this.net = net;
            this.extensions = extensions;
        }

        @Override
        public Input input() {
            return input;
        }

        @Override
        public Actions actions() {
            return actions;
        }

        @Override
        public Clock clock() {
            return clock;
        }

        @Override
        public Graphics graphics() {
            return graphics;
        }

        @Override
        public Draw2D draw2d() {
            return draw2d;
        }

        @Override
        public Files files() {
            return files;
        }

        @Override
        public D3 d3() {
            return d3;
        }

        @Override
        public Audio audio() {
            return audio;
        }

        @Override
        public Ui ui() {
            return ui;
        }

        @Override
        public Textures textures() {
            return gdxTextures;
        }

        @Override
        public UiKit uiKit() {
            return uiKit;
        }

        @Override
        public Log log() {
            return log;
        }

        @Override
        public Assets assets() {
            return gdxAssets;
        }

        @Override
        public Scenes scenes() {
            return scenes;
        }

        @Override
        public Pipeline pipeline() {
            return pipeline;
        }

        @Override
        public Particles particles() {
            return particles;
        }

        @Override
        public Physics physics() {
            return physics;
        }

        @Override
        public Viewport viewport() {
            return viewport;
        }

        @Override
        public Localization localization() {
            return localization;
        }

        @Override
        public Animation animation() {
            return animation;
        }

        @Override
        public Save save() {
            return save;
        }

        @Override
        public Net net() {
            return net;
        }

        @Override
        public Extensions extensions() {
            return extensions;
        }

        @Override
        public boolean isPaused() {
            return pauseState != null && pauseState.isPaused();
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

        void bindPauseState(HostPauseState pauseState) {
            this.pauseState = pauseState;
        }
    }

}
