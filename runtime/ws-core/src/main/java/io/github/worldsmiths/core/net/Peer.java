package io.github.worldsmiths.core.net;

/**
 * Internal transport port for {@link io.github.worldsmiths.core.DefaultNet}. JVM WebSocket adapters
 * land in {@code ws-net} (T3); until then bags may wire a noop implementation.
 */
public interface Peer {

    interface Callbacks {
        void onConnected();

        void onConnectFailed(String message);

        void onDisconnected();

        void onInbound(byte[] frame);
    }

    /** Start hosting on {@code port}. Returns {@code false} when transport cannot listen. */
    boolean listen(int port);

    /** Begin outbound connect. Returns {@code false} when transport cannot start a connect. */
    boolean connect(String address, int port);

    void close();

    /** Send a fully encoded frame to the remote peer(s). No-op when not connected. */
    void send(byte[] frame);

    /** Drain transport on the game thread (before {@code game.update}). */
    void pump(Callbacks callbacks);
}