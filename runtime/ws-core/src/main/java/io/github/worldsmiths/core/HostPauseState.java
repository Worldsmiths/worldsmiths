package io.github.worldsmiths.core;

/**
 * Shared OS-pause bit owned by {@code GdxEngineHost}. Bags poll via {@link EngineServices#isPaused()};
 * only the host writes it.
 */
public final class HostPauseState {

    private boolean paused;

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }
}
