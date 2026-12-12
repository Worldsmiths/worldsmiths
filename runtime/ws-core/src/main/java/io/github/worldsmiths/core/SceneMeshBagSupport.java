package io.github.worldsmiths.core;

import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Bag/host wiring for the engine-owned {@link SceneMeshBinder}. Fake and GDX bags call {@link
 * #install} during construction; the host retained-3D drawer calls {@link #sync}. Authors must not
 * construct or sync a binder (05o AC10).
 */
public final class SceneMeshBagSupport {

    private static final Map<EngineServices, SceneMeshBinder> BINDERS =
            Collections.synchronizedMap(new WeakHashMap<EngineServices, SceneMeshBinder>());

    private SceneMeshBagSupport() {}

    /**
     * Bag construction only: create the binder, map {@code services}→binder, and register teardown
     * {@link SceneMeshBinder#release()}.
     */
    public static SceneMeshBinder install(EngineServices services, Assets assets, Scenes scenes) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        if (assets == null) {
            throw new NullPointerException("assets");
        }
        if (scenes == null) {
            throw new NullPointerException("scenes");
        }
        final SceneMeshBinder binder = SceneMeshBinder.forBag(assets);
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
     * Host drawer: sync the bag binder for {@code scene} and return ready instances. Null scene
     * clears prior binder-owned Models.
     */
    public static Iterable<ModelInstance> sync(EngineServices services, Scene scene, D3 d3) {
        return require(services).sync(scene, d3);
    }

    /**
     * Host drawer: sync every live root in insert order without thrash-disposing between roots.
     * Empty or null roots clear prior binder-owned Models.
     */
    public static Iterable<ModelInstance> syncAll(
            EngineServices services, Iterable<Scene> roots, D3 d3) {
        return require(services).syncAll(roots, d3);
    }

    /** Same-package resolve for Fake tests and bag helpers. */
    static SceneMeshBinder require(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        SceneMeshBinder binder = BINDERS.get(services);
        if (binder == null) {
            throw new IllegalStateException("EngineServices has no scene mesh binder");
        }
        return binder;
    }
}
