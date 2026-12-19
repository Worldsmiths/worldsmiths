package io.github.worldsmiths.core;

import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.pipeline.Pipeline;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Services bag passed to {@link WorldsmithsGame#create(EngineServices)}. Fixed getters cover the D9
 * floor systems plus jam audio/ui, async {@link #assets()}, and replace-only {@link #scenes()};
 * {@link #extensions()} is an unused stub reserved for plugins/ECS later.
 *
 * <p>Every getter returns a non-null instance once {@code create} runs. Tests supply
 * {@link FakeEngineServices}; backends assemble GDX-backed impls.
 */
public interface EngineServices {

    Input input();

    /**
     * Named digital action map ({@link Actions#bind} / {@link Actions#isDown} / {@link
     * Actions#justPressed}). Fake bags wire {@link FakeActions}; the GDX bag wires a {@link
     * DefaultActions} over a shared {@link DeviceState}. Each frame the GDX bag syncs devices into
     * that port and ticks {@link Actions} edges (via {@code GdxEngineServices.pumpAssets}).
     */
    Actions actions();

    Clock clock();

    Graphics graphics();

    /** Immediate-mode 2D overlay drawing (lines/rects). */
    Draw2D draw2d();

    /** Sync read of packaged internal text/bytes. */
    Files files();

    /** Thin 3D: camera, lights, primitive meshes, batch begin/render/end. */
    D3 d3();

    /** One-shot sound load/play from packaged internal paths. */
    Audio audio();

    /** Bitmap font load/draw from packaged internal paths. */
    Ui ui();

    /** Sync texture load/cache from packaged internal paths. */
    Textures textures();

    /** Session widget toolkit (layout, hit, focus, draw). */
    UiKit uiKit();

    /**
     * Logging facade ({@code debug}/{@code info}/{@code warn}/{@code error}). Fake bags always wire
     * a recording {@link FakeLog}; the GDX bag wires a platform-backed impl when assembled.
     */
    Log log();

    /**
     * Async packaged-asset load facade ({@link Assets#request}). Fake bags wire a recording {@link
     * FakeAssets}; the GDX bag wires a platform-backed impl when assembled.
     */
    Assets assets();

    /**
     * Replace-only scene flow ({@link Scenes#load} / {@link Scenes#switchTo} / {@link
     * Scenes#unload} / {@link Scenes#current}). Fake bags wire a recording {@link FakeScenes}; the
     * GDX bag wires a platform-backed impl when assembled.
     */
    Scenes scenes();

    /**
     * Ordered frame pipeline (world → optional stock post → overlays/hooks). Fake bags wire a
     * recording {@link io.github.worldsmiths.core.pipeline.FakePipeline}; the GDX bag wires {@code
     * GdxPipeline} (opaque FBO / stock tint) when assembled.
     */
    Pipeline pipeline();

    /**
     * Particle / emitter facade ({@link Particles#createEmitter2D} / {@link
     * Particles#createEmitter3D}); bag-level {@link
     * io.github.worldsmiths.core.particles.Particles#setActiveCamera} for thin 3D draw. Fake bags wire a recording {@link
     * io.github.worldsmiths.core.particles.FakeParticles}; the GDX bag wires CPU 2D + thin 3D
     * billboard adapters when assembled.
     */
    Particles particles();

    /**
     * 2D physics facade ({@link Physics#createBody2D}). Fake bags wire a recording {@link
     * io.github.worldsmiths.core.physics.FakePhysics}; the GDX bag wires classic Box2D via the
     * internal GDX adapter when assembled.
     */
    Physics physics();

    /**
     * Viewport / scale-mode facade ({@link Viewport#setScaleMode} / {@link
     * Viewport#onWindowResize} / present rect). Fake bags wire a recording {@link
     * io.github.worldsmiths.core.viewport.FakeViewport}; the GDX bag wires {@link
     * io.github.worldsmiths.core.viewport.DefaultViewport} when assembled.
     */
    Viewport viewport();

    /**
     * String tables and locale switch ({@link Localization#load}, {@link Localization#setLocale},
     * {@link Localization#tr}). Fake bags wire a recording {@link FakeLocalization}; the GDX bag
     * wires {@code DefaultLocalization} when assembled.
     */
    Localization localization();

    /**
     * Tween / keyed-play facade ({@link Animation#tweenTransform2D} / {@link
     * Animation#playTransform2D}). Fake bags wire a recording {@link
     * io.github.worldsmiths.core.animation.FakeAnimation} with field writeback; the GDX bag wires
     * {@link io.github.worldsmiths.core.animation.DefaultAnimation} when assembled.
     */
    Animation animation();

    /**
     * Preferences-shaped writable KV ({@link Save#putString} / {@link Save#getString} / {@link
     * Save#flush}). Fake bags wire a recording {@link FakeSave} with a shareable durable map; the
     * GDX bag wires {@code DefaultSave} when assembled.
     */
    Save save();

    /**
     * Session networking ({@link Net#host} / {@link Net#join}, host-authoritative channels). Fake
     * bags wire a recording {@link FakeNet}; the GDX bag wires a platform-backed impl when
     * assembled.
     */
    Net net();

    /**
     * Whether the host currently holds the OS-paused freeze. Reflects the same host-owned bit as
     * {@code GdxEngineHost#isPaused()} after the host binds its {@link HostPauseState} into the bag.
     */
    boolean isPaused();

    /**
     * Active world camera for retained 3D draw and particles. Bags construct a default perspective
     * camera (mesh3d-equivalent pose; runtime defaults ≠ Godot editor preview). A current scene
     * {@link Camera3D} feeds this seat. {@link #setWorldCamera} also forwards into {@link
     * Particles#setActiveCamera}.
     */
    Camera worldCamera();

    /**
     * Resolved scene {@link Camera2D} snapshot (composed pose in cells, zoom, active). No current
     * camera → identity / inactive. This is a read of the live scene, not an author setter.
     */
    Camera2DView worldCamera2D();

    /**
     * Replaces the bag world camera and forwards the same instance to {@link
     * Particles#setActiveCamera}.
     */
    void setWorldCamera(Camera camera);

    /**
     * Active world lighting environment for retained 3D draw. Bags construct default ambient +
     * directional lights matching the prior mesh3d sample (runtime defaults ≠ Godot editor preview).
     * A visible scene {@link SceneEnvironment} replaces this instance each resolve.
     */
    Environment worldEnvironment();

    /** Replaces the bag world lighting environment used by retained 3D draw. */
    void setWorldEnvironment(Environment environment);

    /** Unused in D9 — empty stub for a future plugin/ECS escape hatch. */
    Extensions extensions();

    /** Nested empty stub; no methods yet. */
    final class Extensions {
        public Extensions() {}
    }
}
