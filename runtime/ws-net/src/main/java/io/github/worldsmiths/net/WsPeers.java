package io.github.worldsmiths.net;

import io.github.worldsmiths.core.net.Peer;

/** Factory for JVM WebSocket {@link Peer} adapters used by desktop / Android backends. */
public final class WsPeers {

    private WsPeers() {}

    public static Peer create() {
        return new WsPeer();
    }
}