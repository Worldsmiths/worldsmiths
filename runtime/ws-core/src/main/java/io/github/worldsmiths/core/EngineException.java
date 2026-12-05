package io.github.worldsmiths.core;

/**
 * Unchecked engine failure. Used when a packaged internal file is missing or cannot be read via
 * {@link Files}, when a sound cannot be loaded via {@link Audio}, when {@link
 * Audio#createMusicFromLoaded} runs before that path is COMPLETE, when a texture cannot be loaded
 * via {@link Textures}, when a GDX-backed {@link
 * io.github.worldsmiths.core.d3.Camera#getPickRay} runs without a live graphics surface, or when
 * {@link io.github.worldsmiths.core.d3.FakeD3} {@code getPickRay} is called with an empty
 * seed queue, or when a localization string table cannot be read or parsed via {@link
 * Localization#load}, or when {@link Save#flush} cannot persist; may grow to other fail-closed
 * engine errors later. Missing translation keys do not throw — {@link Localization#tr} returns a
 * marked sentinel instead. Missing save keys return defaults and do not throw.
 */
public class EngineException extends RuntimeException {

    public EngineException(String message) {
        super(message);
    }

    public EngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
