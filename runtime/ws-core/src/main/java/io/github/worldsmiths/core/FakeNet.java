package io.github.worldsmiths.core;

import io.github.worldsmiths.core.net.NetSessionState;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory {@link Net} for tests: paired peers share a {@link Bus} and advance replication via
 * {@link #pump()} (no sleeping). Supports disconnect and connect-failure injection on the bus.
 */
public final class FakeNet implements Net {

    public enum Role {
        HOST,
        JOINER
    }

    /** Shared pairing and authoritative channel state for two Fake peers. */
    public static final class Bus {
        private final Map<String, Integer> channels = new HashMap<String, Integer>();
        private FakeNet registeredHost;
        private FakeNet registeredJoiner;
        private boolean nextConnectFails;
        private String nextConnectFailMessage = "connect failed";
        private boolean peerDropped;

        /** Simulates the remote peer going away; joiner observes terminal state on next pump. */
        public void injectDropPeer() {
            peerDropped = true;
        }

        /** Next {@link FakeNet#join} on this bus fails with {@link NetSessionState#FAILED}. */
        public void setNextConnectFails(String message) {
            nextConnectFails = true;
            if (message != null && !message.isEmpty()) {
                nextConnectFailMessage = message;
            }
        }

        private void register(FakeNet net, Role role) {
            if (role == Role.HOST) {
                registeredHost = net;
            } else {
                registeredJoiner = net;
            }
        }

        private void clearRegister(FakeNet net) {
            if (registeredHost == net) {
                registeredHost = null;
            }
            if (registeredJoiner == net) {
                registeredJoiner = null;
            }
        }
    }

    public static Bus sharedBus() {
        return new Bus();
    }

    public static FakeNet standalone() {
        return new FakeNet(new Bus(), null);
    }

    public static FakeNet onBus(Bus bus, Role role) {
        if (bus == null) {
            throw new NullPointerException("bus");
        }
        if (role == null) {
            throw new NullPointerException("role");
        }
        FakeNet net = new FakeNet(bus, role);
        bus.register(net, role);
        return net;
    }

    private final Bus bus;
    private final Role boundRole;
    private Role activeRole;
    private NetSessionState state = NetSessionState.IDLE;
    private String failureMessage = "";
    private final Map<String, Integer> localChannels = new HashMap<String, Integer>();
    private Map<String, Integer> pendingJoinerSnapshot;

    private FakeNet(Bus bus, Role boundRole) {
        this.bus = bus;
        this.boundRole = boundRole;
    }

    /** Apply inbound replication and session events for this peer. */
    public void pump() {
        if (state == NetSessionState.FAILED || state == NetSessionState.DISCONNECTED) {
            return;
        }
        if (boundRole == Role.JOINER && bus.peerDropped) {
            enterTerminal(NetSessionState.DISCONNECTED, "");
            return;
        }
        if (pendingJoinerSnapshot != null) {
            localChannels.clear();
            localChannels.putAll(pendingJoinerSnapshot);
            pendingJoinerSnapshot = null;
        }
        if (boundRole == Role.JOINER
                && state == NetSessionState.CONNECTING
                && bus.registeredHost != null
                && bus.registeredHost.state == NetSessionState.CONNECTED) {
            state = NetSessionState.CONNECTED;
        }
    }

    @Override
    public void host(int port) {
        requireIdleOrThrow("host");
        if (boundRole == Role.JOINER) {
            throw new EngineException("joiner cannot host");
        }
        activeRole = Role.HOST;
        state = NetSessionState.CONNECTED;
    }

    @Override
    public void join(String address, int port) {
        requireIdleOrThrow("join");
        if (address == null || address.trim().isEmpty()) {
            throw new EngineException("join address must be non-empty");
        }
        if (activeRole == Role.HOST || state == NetSessionState.CONNECTED && isHost()) {
            throw new EngineException("already hosting");
        }
        if (bus.nextConnectFails) {
            bus.nextConnectFails = false;
            enterTerminal(NetSessionState.FAILED, bus.nextConnectFailMessage);
            return;
        }
        activeRole = Role.JOINER;
        if (boundRole == Role.HOST) {
            throw new EngineException("host peer cannot join");
        }
        if (bus.registeredHost != null && bus.registeredHost.state == NetSessionState.CONNECTED) {
            state = NetSessionState.CONNECTED;
        } else {
            state = NetSessionState.CONNECTING;
        }
    }

    @Override
    public void disconnect() {
        if (state == NetSessionState.IDLE) {
            return;
        }
        bus.clearRegister(this);
        enterTerminal(NetSessionState.DISCONNECTED, "");
    }

    @Override
    public boolean isHost() {
        return activeRole == Role.HOST && state == NetSessionState.CONNECTED;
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
        bus.channels.put(key, Integer.valueOf(value));
        localChannels.put(key, Integer.valueOf(value));
        scheduleJoinerSnapshot();
    }

    @Override
    public int getInt(String key, int defaultValue) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        if (localChannels.containsKey(key)) {
            return localChannels.get(key).intValue();
        }
        return defaultValue;
    }

    private void scheduleJoinerSnapshot() {
        if (bus.registeredJoiner != null) {
            bus.registeredJoiner.pendingJoinerSnapshot = new HashMap<String, Integer>(bus.channels);
        }
    }

    private void requireIdleOrThrow(String operation) {
        if (state == NetSessionState.CONNECTED
                || state == NetSessionState.CONNECTING
                || activeRole == Role.HOST) {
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
        activeRole = null;
        bus.clearRegister(this);
    }
}