package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Net;
import io.github.worldsmiths.core.net.NetSessionState;

/** Placeholder {@link Net} for GDX bags until DefaultNet lands (ticket 12 T2). */
final class StubNet implements Net {

    static final StubNet INSTANCE = new StubNet();

    private StubNet() {}

    @Override
    public void host(int port) {
        throw new EngineException("Net hosting not available until DefaultNet (T2)");
    }

    @Override
    public void join(String address, int port) {
        throw new EngineException("Net join not available until DefaultNet (T2)");
    }

    @Override
    public void disconnect() {}

    @Override
    public boolean isHost() {
        return false;
    }

    @Override
    public NetSessionState state() {
        return NetSessionState.IDLE;
    }

    @Override
    public String failureMessage() {
        return "";
    }

    @Override
    public void setInt(String key, int value) {
        throw new EngineException("Net channels not available until DefaultNet (T2)");
    }

    @Override
    public int getInt(String key, int defaultValue) {
        return defaultValue;
    }
}