package io.github.worldsmiths.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.net.ChannelCodec;
import io.github.worldsmiths.core.net.Peer;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class WsPeerIngressTest {

    @Test
    void oversizeBinaryFrameFailsSessionWithoutInboundDelivery() {
        WsPeer peer = new WsPeer();
        AtomicBoolean inbound = new AtomicBoolean();
        AtomicReference<String> failure = new AtomicReference<String>();

        ByteBuffer oversize = ByteBuffer.allocate(ChannelCodec.MAX_FRAME_BYTES + 1);
        peer.acceptInbound(oversize);

        peer.pump(
                new Peer.Callbacks() {
                    @Override
                    public void onConnected() {}

                    @Override
                    public void onConnectFailed(String message) {
                        failure.set(message);
                    }

                    @Override
                    public void onDisconnected() {}

                    @Override
                    public void onInbound(byte[] frame) {
                        inbound.set(true);
                    }
                });

        assertFalse(inbound.get());
        assertTrue(failure.get() != null && !failure.get().isEmpty());
    }

    @Test
    void validSizedFrameIsDeliveredOnPump() {
        WsPeer peer = new WsPeer();
        AtomicReference<byte[]> received = new AtomicReference<byte[]>();

        byte[] frame = ChannelCodec.encodeChannelInt("k", 1);
        peer.acceptInbound(ByteBuffer.wrap(frame));

        peer.pump(
                new Peer.Callbacks() {
                    @Override
                    public void onConnected() {}

                    @Override
                    public void onConnectFailed(String message) {}

                    @Override
                    public void onDisconnected() {}

                    @Override
                    public void onInbound(byte[] payload) {
                        received.set(payload);
                    }
                });

        assertEquals(frame.length, received.get().length);
    }
}