package io.github.worldsmiths.core;

/**
 * Author-owned streaming music handle. Playback methods are best-effort and must not throw to fail
 * the game. Call {@link #dispose()} when finished.
 */
public interface Music {

    /** Sets whether playback loops. Best-effort — must not throw to fail the game. */
    void setLooping(boolean looping);

    /** Starts playback. Best-effort — must not throw to fail the game. */
    void play();

    /** Stops playback. Best-effort — must not throw to fail the game. */
    void stop();

    /** Releases the handle. Safe to call more than once. */
    void dispose();
}
