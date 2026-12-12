package io.github.worldsmiths.core;

/**
 * Invoked when cascade replace / no-arg unload finishes exiting every live root. Ordering is the
 * same for both paths: exit every live root → clear {@link Scenes#roots()} / {@link
 * Scenes#current()} → fire cascade-end (so hooks always observe an empty live set) → replace then
 * registers and enters the next sole root. Bag hooks use this for full {@code physics.clear} /
 * {@code animation.clear} / binder {@code release}; selective unload of one leaving root does not
 * fire cascade end.
 */
public interface SceneCascadeEndHook {

    /**
     * Called after cascade exit and registry clear; {@link Scenes#roots()} is empty when this runs
     * (replace registers the next root only after cascade-end returns).
     */
    void onCascadeEnd();
}
