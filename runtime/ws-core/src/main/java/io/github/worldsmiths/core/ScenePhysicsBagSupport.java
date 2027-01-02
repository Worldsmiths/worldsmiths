package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Physics;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Bag/host wiring for the engine-owned {@link ScenePhysicsBinder}. Fake and GDX bags call {@link
 * #install} during construction; the host after-update path calls {@link #syncAll} before {@code
 * physics.step} and {@link #writeback} after the step. Authors must not construct or sync a binder.
 */
public final class ScenePhysicsBagSupport {

    private static final Map<EngineServices, ScenePhysicsBinder> BINDERS =
            Collections.synchronizedMap(new WeakHashMap<EngineServices, ScenePhysicsBinder>());

    private ScenePhysicsBagSupport() {}

    /**
     * Bag construction only: create the binder, map {@code services}→binder, and register teardown
     * {@link ScenePhysicsBinder#release()}.
     */
    public static ScenePhysicsBinder install(
            EngineServices services, Physics physics, Scenes scenes) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        if (physics == null) {
            throw new NullPointerException("physics");
        }
        if (scenes == null) {
            throw new NullPointerException("scenes");
        }
        final ScenePhysicsBinder binder = ScenePhysicsBinder.forBag(physics, services.log());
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
     * Host after-update: sync the bag binder for {@code scene} before physics step. Null scene
     * clears prior binder-owned bodies.
     */
    public static void sync(EngineServices services, Scene scene) {
        require(services).sync(scene);
    }

    /**
     * Host after-update: sync every live root without thrash-disposing between roots. Empty or
     * null roots clear prior binder-owned bodies.
     */
    public static void syncAll(EngineServices services, Iterable<Scene> roots) {
        require(services).syncAll(roots);
    }

    /**
     * Host after physics step: write DYNAMIC composed poses back onto local {@link Transform2D}
     * seats. Authors do not call this.
     */
    public static void writeback(EngineServices services) {
        require(services).writeback();
    }

    /** Same-package resolve for Fake tests and bag helpers. */
    static ScenePhysicsBinder require(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        ScenePhysicsBinder binder = BINDERS.get(services);
        if (binder == null) {
            throw new IllegalStateException("EngineServices has no scene physics binder");
        }
        return binder;
    }
}
