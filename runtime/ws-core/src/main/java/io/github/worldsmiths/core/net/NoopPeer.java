package io.github.worldsmiths.core.net;

/** Fail-closed transport placeholder until {@code ws-net} provides a real {@link Peer}. */
public final class NoopPeer implements Peer {

    public static final NoopPeer INSTANCE = new NoopPeer();

    private NoopPeer() {}

    @Override
    public boolean listen(int port) {
        return false;
    }

    @Override
    public boolean connect(String address, int port) {
        return false;
    }

    @Override
    public void close() {}

    @Override
    public void send(byte[] frame) {}

    @Override
    public void pump(Callbacks callbacks) {}
}