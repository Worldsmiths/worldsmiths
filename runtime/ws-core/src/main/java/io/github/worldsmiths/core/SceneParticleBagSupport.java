package io.github.worldsmiths.core;

import io.github.worldsmiths.core.particles.Particles;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Bag/host wiring for the engine-owned {@link SceneParticleBinder}. Fake and GDX bags call {@link
 * #install} during construction; the host after-update path calls {@link #sync}. Authors must not
 * construct or sync a binder (05l).
 */
public final class SceneParticleBagSupport {

    private static final Map<EngineServices, SceneParticleBinder> BINDERS =
            Collections.synchronizedMap(new WeakHashMap<EngineServices, SceneParticleBinder>());

    private SceneParticleBagSupport() {}

    /**
     * Bag construction only: create the binder, map {@code services}→binder, and register teardown
     * {@link SceneParticleBinder#release()}.
     */
    public static SceneParticleBinder install(
            EngineServices services, Particles particles, Scenes scenes) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        if (particles == null) {
            throw new NullPointerException("particles");
        }
        if (scenes == null) {
            throw new NullPointerException("scenes");
        }
        final SceneParticleBinder binder = SceneParticleBinder.forBag(particles);
        BINDERS.put(services, binder);
        scenes.addTeardownHook(
                new SceneTeardownHook() {
                    @Override
                    public void onTeardown(Scene leaving) {
                        binder.releaseLeaving(leaving);
                    }
                });
        scenes.addCascadeEndHook(
                new SceneCascadeEndHook() {
                    @Override
                    public void onCascadeEnd() {
                        binder.release();
                    }
                });
        return binder;
    }

    /**
     * Host after-update: sync the bag binder for {@code scene}. Null scene clears prior
     * binder-owned emitters.
     */
    public static void sync(EngineServices services, Scene scene) {
        require(services).sync(scene);
    }

    /**
     * Host after-update: sync every live root without thrash-disposing between roots. Empty or
     * null roots clear prior binder-owned emitters.
     */
    public static void syncAll(EngineServices services, Iterable<Scene> roots) {
        require(services).syncAll(roots);
    }

    /** Same-package resolve for Fake tests and bag helpers. */
    static SceneParticleBinder require(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        SceneParticleBinder binder = BINDERS.get(services);
        if (binder == null) {
            throw new IllegalStateException("EngineServices has no scene particle binder");
        }
        return binder;
    }
}
