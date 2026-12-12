package io.github.worldsmiths.core;

/**
 * Invoked when cascade replace / no-arg unload finishes exiting every live root. Bag hooks use this
 * for full {@code physics.clear} / {@code animation.clear} / binder {@code release}; selective
 * unload of one leaving root does not fire cascade end.
 */
public interface SceneCascadeEndHook {

    /** Called after the last live root has exited during cascade teardown. */
    void onCascadeEnd();
}
