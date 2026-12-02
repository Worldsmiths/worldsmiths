package io.github.worldsmiths.core;

/**
 * In-process string tables and locale switch ({@link #load}, {@link #setLocale}, {@link #tr}).
 * Sync load via packaged {@link Files#readString}; missing keys return a marked sentinel and never
 * throw from {@link #tr}.
 */
public interface Localization {

    /**
     * Load tables from a packaged internal CSV path. A second call replaces all locale maps from
     * the prior load. Missing paths fail closed with {@link EngineException} including the path.
     */
    void load(String internalPath);

    /** Switch the active locale id used by {@link #tr}. No notify API — authors rebuild UI after. */
    void setLocale(String locale);

    /** Active locale id; default {@code "en"} before the first meaningful load. */
    String locale();

    /**
     * Resolve a translation key for the active locale. Missing keys return {@code "???"+key+"???"}
     * and never throw.
     */
    String tr(String key);
}