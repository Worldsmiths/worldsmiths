package io.github.worldsmiths.core.net;

/** Observed session lifecycle for {@link io.github.worldsmiths.core.Net}. */
public enum NetSessionState {
    IDLE,
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    FAILED
}