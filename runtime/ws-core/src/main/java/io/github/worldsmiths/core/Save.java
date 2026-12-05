package io.github.worldsmiths.core;

/**
 * Preferences-shaped writable KV store ({@link #putString}/{@link #getString}, typed numbers/bool,
 * {@link #flush}). Missing keys return the provided default and never throw from getters. Flush I/O
 * failure fails closed with {@link EngineException}.
 */
public interface Save {

    Save putBoolean(String key, boolean value);

    boolean getBoolean(String key, boolean defaultValue);

    Save putInt(String key, int value);

    int getInt(String key, int defaultValue);

    Save putLong(String key, long value);

    long getLong(String key, long defaultValue);

    Save putFloat(String key, float value);

    float getFloat(String key, float defaultValue);

    Save putString(String key, String value);

    String getString(String key, String defaultValue);

    boolean contains(String key);

    Save remove(String key);

    Save clear();

    /** Persist pending puts. Failures throw {@link EngineException}. */
    void flush();
}
