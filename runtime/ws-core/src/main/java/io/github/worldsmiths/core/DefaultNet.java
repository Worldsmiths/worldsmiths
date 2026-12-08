package io.github.worldsmiths.core;

import io.github.worldsmiths.core.net.ChannelCodec;
import io.github.worldsmiths.core.net.NetSessionState;
import io.github.worldsmiths.core.net.Peer;
import java.util.HashMap;
import java.util.Map;

/** Platform-free {@link Net} over {@link Peer}; inbound work is driven by {@link #pump()}. */
public final class DefaultNet implements Net {

    private enum Role {
        HOST,
        JOINER
    }

    private final Peer peer;
    private Role role;
    private NetSessionState state = NetSessionState.IDLE;
    private String failureMessage = "";
    private final Map<String, Integer> channels = new HashMap<String, Integer>();

    public DefaultNet(Peer peer) {
        if (peer == null) {
            throw new NullPointerException("peer");
        }
        this.peer = peer;
    }

    /** Drain transport and apply inbound channel frames on the game thread. */
    public void pump() {
        if (state == NetSessionState.FAILED || state == NetSessionState.DISCONNECTED) {
            return;
        }
        peer.pump(transportCallbacks);
    }

    private final Peer.Callbacks transportCallbacks =
            new Peer.Callbacks() {
                @Override
                public void onConnected() {
                    if (state == NetSessionState.FAILED || state == NetSessionState.DISCONNECTED) {
                        return;
                    }
                    state = NetSessionState.CONNECTED;
                    if (role == Role.HOST) {
                        peer.send(ChannelCodec.encodeSnapshot(channels));
                    }
                }

                @Override
                public void onConnectFailed(String message) {
                    enterTerminal(NetSessionState.FAILED, message == null ? "connect failed" : message);
                }

                @Override
                public void onDisconnected() {
                    if (state == NetSessionState.IDLE) {
                        return;
                    }
                    enterTerminal(NetSessionState.DISCONNECTED, "");
                }

                @Override
                public void onInbound(byte[] frame) {
                    applyInbound(frame);
                }
            };

    @Override
    public void host(int port) {
        requireIdleOrThrow("host");
        if (!peer.listen(port)) {
            enterTerminal(NetSessionState.FAILED, "network transport unavailable");
            return;
        }
        role = Role.HOST;
        state = NetSessionState.CONNECTED;
    }

    @Override
    public void join(String address, int port) {
        requireIdleOrThrow("join");
        if (address == null || address.trim().isEmpty()) {
            throw new EngineException("join address must be non-empty");
        }
        if (role == Role.HOST) {
            throw new EngineException("already hosting");
        }
        if (!peer.connect(address, port)) {
            enterTerminal(NetSessionState.FAILED, "network transport unavailable");
            return;
        }
        role = Role.JOINER;
        state = NetSessionState.CONNECTING;
    }

    @Override
    public void disconnect() {
        if (state == NetSessionState.IDLE) {
            return;
        }
        peer.close();
        enterTerminal(NetSessionState.DISCONNECTED, "");
    }

    @Override
    public boolean isHost() {
        return role == Role.HOST && state == NetSessionState.CONNECTED;
    }

    @Override
    public NetSessionState state() {
        return state;
    }

    @Override
    public String failureMessage() {
        return failureMessage;
    }

    @Override
    public void setInt(String key, int value) {
        if (!isHost()) {
            throw new EngineException("only host may set channels");
        }
        if (key == null) {
            throw new NullPointerException("key");
        }
        channels.put(key, Integer.valueOf(value));
        peer.send(ChannelCodec.encodeChannelInt(key, value));
    }

    @Override
    public int getInt(String key, int defaultValue) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        Integer current = channels.get(key);
        return current != null ? current.intValue() : defaultValue;
    }

    private void applyInbound(byte[] frame) {
        if (state == NetSessionState.FAILED || state == NetSessionState.DISCONNECTED) {
            return;
        }
        try {
            ChannelCodec.DecodedFrame decoded = ChannelCodec.decode(frame);
            if (role == Role.HOST
                    && (decoded.kind == ChannelCodec.FrameKind.CHANNEL_INT
                            || decoded.kind == ChannelCodec.FrameKind.SNAPSHOT)) {
                enterTerminal(NetSessionState.FAILED, "peer channel write");
                return;
            }
            if (decoded.kind == ChannelCodec.FrameKind.CHANNEL_INT) {
                channels.put(decoded.key, Integer.valueOf(decoded.value));
            } else if (decoded.kind == ChannelCodec.FrameKind.SNAPSHOT) {
                channels.clear();
                channels.putAll(decoded.snapshot);
            }
        } catch (ChannelCodec.DecodeException e) {
            enterTerminal(NetSessionState.FAILED, "malformed frame");
        }
    }

    private void requireIdleOrThrow(String operation) {
        if (state == NetSessionState.CONNECTED || state == NetSessionState.CONNECTING) {
            throw new EngineException("illegal " + operation + " while session active");
        }
        if (role == Role.HOST) {
            throw new EngineException("illegal " + operation + " while session active");
        }
        if (state == NetSessionState.FAILED || state == NetSessionState.DISCONNECTED) {
            throw new EngineException("illegal " + operation + " in terminal state");
        }
    }

    private void enterTerminal(NetSessionState terminal, String message) {
        state = terminal;
        if (message != null && !message.isEmpty()) {
            failureMessage = message;
        }
        role = null;
        peer.close();
    }
}