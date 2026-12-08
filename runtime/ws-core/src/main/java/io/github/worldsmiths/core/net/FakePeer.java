package io.github.worldsmiths.core.net;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** In-memory duplex {@link Peer} pair for {@link io.github.worldsmiths.core.DefaultNet} tests. */
public final class FakePeer implements Peer {

    public static final class Pair {
        private final FakePeer host;
        private final FakePeer joiner;

        Pair(FakePeer host, FakePeer joiner) {
            this.host = host;
            this.joiner = joiner;
        }

        public FakePeer host() {
            return host;
        }

        public FakePeer joiner() {
            return joiner;
        }
    }

    public static Pair paired() {
        FakePeer host = new FakePeer();
        FakePeer joiner = new FakePeer();
        host.other = joiner;
        joiner.other = host;
        return new Pair(host, joiner);
    }

    private FakePeer other;
    private boolean listening;
    private boolean connected;
    private boolean connectPending;
    private boolean connectFailPending;
    private boolean nextConnectFails;
    private String nextConnectFailMessage = "connect failed";
    private boolean peerDropped;
    private final Deque<byte[]> inbound = new ArrayDeque<byte[]>();

    private FakePeer() {}

    /** Test injection: next {@link #connect} fails with {@link Peer.Callbacks#onConnectFailed}. */
    public void setNextConnectFails(String message) {
        nextConnectFails = true;
        if (message != null && !message.isEmpty()) {
            nextConnectFailMessage = message;
        }
    }

    /** Test injection: remote goes away; observe {@link Peer.Callbacks#onDisconnected} on pump. */
    public void injectDropPeer() {
        peerDropped = true;
    }

    /** Deliver a raw frame as if from the remote (codec tests / malformed frames). */
    public void deliverInbound(byte[] frame) {
        inbound.add(Arrays.copyOf(frame, frame.length));
    }

    @Override
    public boolean listen(int port) {
        listening = true;
        return true;
    }

    @Override
    public boolean connect(String address, int port) {
        if (nextConnectFails) {
            nextConnectFails = false;
            connectFailPending = true;
            return true;
        }
        connectPending = true;
        return true;
    }

    @Override
    public void close() {
        if (connected && other != null) {
            other.connected = false;
            other.enqueueDisconnected();
        }
        connected = false;
        listening = false;
        connectPending = false;
    }

    @Override
    public void send(byte[] frame) {
        if (!connected || other == null || frame == null) {
            return;
        }
        other.inbound.add(Arrays.copyOf(frame, frame.length));
    }

    @Override
    public void pump(Callbacks callbacks) {
        if (peerDropped && connected) {
            connected = false;
            peerDropped = false;
            if (other != null) {
                other.connected = false;
                other.peerDropped = false;
                other.enqueueDisconnected();
            }
            callbacks.onDisconnected();
            return;
        }
        if (connectFailPending) {
            connectFailPending = false;
            callbacks.onConnectFailed(nextConnectFailMessage);
            return;
        }
        if (connectPending) {
            connectPending = false;
            if (other == null) {
                callbacks.onConnectFailed("no peer");
                return;
            }
            if (listening || other.listening) {
                connected = true;
                other.connected = true;
                callbacks.onConnected();
                other.enqueueConnected();
            } else {
                callbacks.onConnectFailed("no listener");
            }
            return;
        }
        while (!inbound.isEmpty()) {
            callbacks.onInbound(inbound.removeFirst());
        }
        if (pendingDisconnected) {
            pendingDisconnected = false;
            callbacks.onDisconnected();
        }
        if (pendingConnected) {
            pendingConnected = false;
            callbacks.onConnected();
        }
        if (pendingConnectFailed) {
            pendingConnectFailed = false;
            callbacks.onConnectFailed(pendingConnectFailedMessage);
        }
    }

    private boolean pendingConnected;
    private boolean pendingDisconnected;
    private boolean pendingConnectFailed;
    private String pendingConnectFailedMessage = "";

    private void enqueueConnected() {
        pendingConnected = true;
    }

    private void enqueueDisconnected() {
        pendingDisconnected = true;
    }

    void enqueueConnectFailed(String message) {
        pendingConnectFailed = true;
        pendingConnectFailedMessage = message == null ? "" : message;
    }
}