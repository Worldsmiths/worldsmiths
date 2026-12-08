package io.github.worldsmiths.core;

import io.github.worldsmiths.core.net.NetSessionState;

/**
 * Listen-server networking facade from {@link EngineServices#net()}. Host-authoritative int
 * channels; session state is observable and fail-closed on illegal misuse.
 */
public interface Net {

    /** Begin hosting on {@code port}. Illegal re-host or active session throws {@link EngineException}. */
    void host(int port);

    /**
     * Join {@code address}:{@code port}. Null/blank address or illegal re-use throws {@link
     * EngineException}.
     */
    void join(String address, int port);

    /** Tear down the local session to {@link NetSessionState#DISCONNECTED}. */
    void disconnect();

    /** Whether this peer is the session host (authoritative for channel writes). */
    boolean isHost();

    NetSessionState state();

    /**
     * Terminal failure detail when {@link #state()} is {@link NetSessionState#FAILED} (or related
     * terminal). Empty when no failure message was recorded.
     */
    String failureMessage();

    /**
     * Host-only channel write. Non-host or non-connected sessions throw {@link EngineException}.
     */
    void setInt(String key, int value);

    /**
     * Read a channel; missing keys return {@code defaultValue} without throwing.
     */
    int getInt(String key, int defaultValue);
}