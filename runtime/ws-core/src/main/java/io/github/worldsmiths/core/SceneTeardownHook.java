package io.github.worldsmiths.core;

/**
 * Invoked when a scene exits during replace, {@link Scenes#unload()}, or selective unload. Hooks
 * should release only resources owned by the leaving root/subtree; full wipe belongs on {@link
 * SceneCascadeEndHook}. The teardown-hook list on {@link Scenes} starts empty; ticket 14 owns ECS
 * bake via this seam.
 */
public interface SceneTeardownHook {

    /**
     * Called after exit lifecycle for {@code scene}, before current is cleared or replaced. Scope
     * release to {@code scene}; do not clear the whole physics/animation/binder world here.
     */
    void onTeardown(Scene scene);
}
