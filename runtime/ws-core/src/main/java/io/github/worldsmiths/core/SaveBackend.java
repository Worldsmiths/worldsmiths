package io.github.worldsmiths.core;

import java.util.Map;

/**
 * Platform-free durable store behind {@link DefaultSave}. Production uses a GDX Preferences
 * adapter; tests inject an in-memory backend. No LibGDX types on this contract.
 */
public interface SaveBackend {

    /** Snapshot of durable entries (typed wrappers: Boolean, Integer, Long, Float, String). */
    Map<String, Object> entries();

    /**
     * Replace the durable store with {@code entries} and persist. Failures throw {@link
     * EngineException}; backends should avoid committing when the persist step fails if the
     * platform allows.
     */
    void writeAllAndFlush(Map<String, Object> entries);
}
