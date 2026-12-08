package io.github.worldsmiths.net;

import io.github.worldsmiths.core.net.ChannelCodec;
import io.github.worldsmiths.core.net.Peer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.java_websocket.WebSocket;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

/**
 * JVM {@link Peer} over binary WebSockets. Library I/O threads enqueue work; {@link #pump} delivers
 * callbacks on the game thread.
 */
final class WsPeer implements Peer {

    static final String WS_PATH = "/worldsmiths";
    private static final int MAX_INBOUND_QUEUE_DEPTH = 64;

    private enum PumpEventKind {
        CONNECTED,
        CONNECT_FAILED,
        DISCONNECTED,
        INBOUND
    }

    private static final class PumpEvent {
        final PumpEventKind kind;
        final String message;
        final byte[] payload;

        PumpEvent(PumpEventKind kind, String message, byte[] payload) {
            this.kind = kind;
            this.message = message;
            this.payload = payload;
        }
    }

    private final Queue<PumpEvent> events = new ConcurrentLinkedQueue<PumpEvent>();

    private HostServer server;
    private JoinClient client;
    private WebSocket remote;

    @Override
    public boolean listen(int port) {
        if (server != null || client != null) {
            return false;
        }
        try {
            server = new HostServer(new InetSocketAddress(port), this);
            server.setReuseAddr(true);
            server.start();
            return true;
        } catch (Exception e) {
            server = null;
            return false;
        }
    }

    @Override
    public boolean connect(String address, int port) {
        if (server != null || client != null) {
            return false;
        }
        String host = address == null ? "" : address.trim();
        if (host.isEmpty()) {
            return false;
        }
        try {
            URI uri = URI.create("ws://" + host + ":" + port + WS_PATH);
            client = new JoinClient(uri, this);
            client.connect();
            return true;
        } catch (Exception e) {
            client = null;
            return false;
        }
    }

    @Override
    public void close() {
        WebSocket active = remote;
        remote = null;
        if (active != null && active.isOpen()) {
            active.close();
        }
        if (client != null) {
            try {
                client.closeBlocking();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException ignored) {
                // Best-effort teardown.
            }
            client = null;
        }
        if (server != null) {
            try {
                server.stop(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException ignored) {
                // Best-effort teardown.
            }
            server = null;
        }
    }

    @Override
    public void send(byte[] frame) {
        WebSocket socket = remote;
        if (socket == null || !socket.isOpen() || frame == null) {
            return;
        }
        socket.send(frame);
    }

    @Override
    public void pump(Callbacks callbacks) {
        Deque<PumpEvent> batch = new ArrayDeque<PumpEvent>();
        PumpEvent next;
        while ((next = events.poll()) != null) {
            batch.add(next);
        }
        while (!batch.isEmpty()) {
            PumpEvent event = batch.removeFirst();
            switch (event.kind) {
                case CONNECTED:
                    callbacks.onConnected();
                    break;
                case CONNECT_FAILED:
                    callbacks.onConnectFailed(event.message);
                    break;
                case DISCONNECTED:
                    callbacks.onDisconnected();
                    break;
                case INBOUND:
                    callbacks.onInbound(event.payload);
                    break;
                default:
                    break;
            }
        }
    }

    void onRemoteOpen(WebSocket socket) {
        if (remote != null && remote.isOpen() && remote != socket) {
            socket.close();
            return;
        }
        remote = socket;
        events.add(new PumpEvent(PumpEventKind.CONNECTED, null, null));
    }

    void onRemoteClosed() {
        remote = null;
        events.add(new PumpEvent(PumpEventKind.DISCONNECTED, null, null));
    }

    void onConnectFailed(String message) {
        events.add(
                new PumpEvent(
                        PumpEventKind.CONNECT_FAILED,
                        message == null || message.isEmpty() ? "connect failed" : message,
                        null));
    }

    void acceptInbound(ByteBuffer bytes) {
        if (bytes == null) {
            return;
        }
        int remaining = bytes.remaining();
        if (remaining > ChannelCodec.MAX_FRAME_BYTES) {
            failIngress("frame too large");
            return;
        }
        if (events.size() >= MAX_INBOUND_QUEUE_DEPTH) {
            failIngress("inbound queue overflow");
            return;
        }
        byte[] copy = new byte[remaining];
        bytes.get(copy);
        events.add(new PumpEvent(PumpEventKind.INBOUND, null, copy));
    }

    private void failIngress(String message) {
        WebSocket socket = remote;
        remote = null;
        if (socket != null && socket.isOpen()) {
            socket.close();
        }
        events.add(
                new PumpEvent(
                        PumpEventKind.CONNECT_FAILED,
                        message == null || message.isEmpty() ? "ingress rejected" : message,
                        null));
    }

    private static final class HostServer extends WebSocketServer {

        private final WsPeer owner;

        HostServer(InetSocketAddress address, WsPeer owner) {
            super(address);
            this.owner = owner;
        }

        @Override
        public void onOpen(WebSocket conn, ClientHandshake handshake) {
            owner.onRemoteOpen(conn);
        }

        @Override
        public void onClose(WebSocket conn, int code, String reason, boolean remote) {
            if (owner.remote == conn) {
                owner.onRemoteClosed();
            }
        }

        @Override
        public void onMessage(WebSocket conn, String message) {
            owner.onConnectFailed("text frames not supported");
        }

        @Override
        public void onMessage(WebSocket conn, ByteBuffer bytes) {
            owner.acceptInbound(bytes);
        }

        @Override
        public void onError(WebSocket conn, Exception ex) {
            if (conn == null) {
                return;
            }
            owner.onConnectFailed(ex == null ? "server error" : ex.getMessage());
        }

        @Override
        public void onStart() {
            // No-op.
        }
    }

    private static final class JoinClient extends WebSocketClient {

        private final WsPeer owner;

        JoinClient(URI serverUri, WsPeer owner) {
            super(serverUri);
            this.owner = owner;
        }

        @Override
        public void onOpen(org.java_websocket.handshake.ServerHandshake handshake) {
            owner.onRemoteOpen(this);
        }

        @Override
        public void onClose(int code, String reason, boolean remote) {
            owner.onRemoteClosed();
        }

        @Override
        public void onMessage(String message) {
            owner.onConnectFailed("text frames not supported");
        }

        @Override
        public void onMessage(ByteBuffer bytes) {
            owner.acceptInbound(bytes);
        }

        @Override
        public void onError(Exception ex) {
            owner.onConnectFailed(ex == null ? "connect failed" : ex.getMessage());
        }
    }
}