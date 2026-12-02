package io.github.worldsmiths.core;

/**
 * Sound and streaming-music factory from packaged <strong>internal</strong> paths. No LibGDX types
 * in the contract. One-shot cues use {@link #createSound}. Streaming music binds only after a MUSIC
 * load reaches COMPLETE — see {@link #createMusicFromLoaded}.
 *
 * <p>Missing or unloadable sound paths, and music binds before COMPLETE, throw {@link
 * EngineException} (unchecked). Playback is best-effort — see {@link Sound} and {@link Music}.
 */
public interface Audio {

    /**
     * Loads a one-shot sound from a packaged internal asset path.
     *
     * @param internalPath internal asset path (forward slashes, no leading slash required)
     * @return author-owned {@link Sound} handle
     * @throws EngineException if the path is missing or cannot be loaded
     */
    Sound createSound(String internalPath);

    /**
     * Binds streaming music for a path whose MUSIC load has already reached COMPLETE.
     *
     * @param internalPath internal asset path (forward slashes, no leading slash required)
     * @return author-owned {@link Music} handle
     * @throws EngineException if the path is not loaded to COMPLETE
     */
    Music createMusicFromLoaded(String internalPath);
}
