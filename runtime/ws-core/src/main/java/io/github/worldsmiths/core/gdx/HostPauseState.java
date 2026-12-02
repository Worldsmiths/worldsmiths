package io.github.worldsmiths.core.gdx;

/**
 * Package-visible shared pause bit owned by {@link GdxEngineHost}. Bags read this in a later task;
 * only the host writes it.
 */
final class HostPauseState {

    private boolean paused;

    boolean isPaused() {
        return paused;
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }
}
