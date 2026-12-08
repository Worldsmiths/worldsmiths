package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.net.ChannelCodec;
import io.github.worldsmiths.core.net.FakePeer;
import io.github.worldsmiths.core.net.NetSessionState;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class DefaultNetTest {

    private static void connectPair(DefaultNet host, DefaultNet joiner) {
        host.host(7777);
        joiner.join("127.0.0.1", 7777);
        host.pump();
        joiner.pump();
        host.pump();
        joiner.pump();
    }

    @Test
    void hostSetPumpJoinerSeesSameValue() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());

        connectPair(host, joiner);
        assertEquals(NetSessionState.CONNECTED, host.state());
        assertEquals(NetSessionState.CONNECTED, joiner.state());

        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        assertEquals(3, host.getInt("score", 0));
        assertEquals(3, joiner.getInt("score", 0));
    }

    @Test
    void nonHostSetIntThrowsAndHostChannelUnchanged() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        assertThrows(EngineException.class, () -> joiner.setInt("score", 9));
        assertEquals(3, host.getInt("score", 0));
        host.pump();
        joiner.pump();
        assertEquals(3, joiner.getInt("score", 0));
    }

    @Test
    void hostInboundChannelIntFromPeerFailsWithoutMutatingChannels() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        peers.host().deliverInbound(ChannelCodec.encodeChannelInt("score", 9));
        host.pump();

        assertEquals(NetSessionState.FAILED, host.state());
        assertFalse(host.failureMessage().isEmpty());
        assertEquals(3, host.getInt("score", 0));
    }

    @Test
    void hostInboundSnapshotFromPeerFailsWithoutMutatingChannels() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        peers.host()
                .deliverInbound(
                        ChannelCodec.encodeSnapshot(Collections.singletonMap("score", Integer.valueOf(9))));
        host.pump();

        assertEquals(NetSessionState.FAILED, host.state());
        assertEquals(3, host.getInt("score", 0));
    }

    @Test
    void malformedFrameFailsSessionWithoutChangingChannels() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        peers.joiner().deliverInbound(new byte[] {1, 2, 3});
        joiner.pump();

        assertEquals(NetSessionState.FAILED, joiner.state());
        assertFalse(joiner.failureMessage().isEmpty());
        assertEquals(3, joiner.getInt("score", 0));
    }

    @Test
    void illegalReHostThrows() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        connectPair(host, new DefaultNet(peers.joiner()));
        assertThrows(EngineException.class, () -> host.host(8888));
    }

    @Test
    void illegalJoinNullAddressThrows() {
        DefaultNet joiner = new DefaultNet(FakePeer.paired().joiner());
        assertThrows(EngineException.class, () -> joiner.join(null, 7777));
        assertThrows(EngineException.class, () -> joiner.join("  ", 7777));
    }

    @Test
    void missingKeyReturnsDefault() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        assertEquals(0, joiner.getInt("missing", 0));
        assertEquals(5, joiner.getInt("missing", 5));
    }

    @Test
    void connectFailureYieldsFailedWithMessage() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet joiner = new DefaultNet(peers.joiner());
        peers.joiner().setNextConnectFails("refused");
        joiner.join("127.0.0.1", 7777);
        joiner.pump();
        assertEquals(NetSessionState.FAILED, joiner.state());
        assertNotNull(joiner.failureMessage());
        assertFalse(joiner.failureMessage().isEmpty());
    }

    @Test
    void injectDropLeavesJoinerTerminal() {
        FakePeer.Pair peers = FakePeer.paired();
        DefaultNet host = new DefaultNet(peers.host());
        DefaultNet joiner = new DefaultNet(peers.joiner());
        connectPair(host, joiner);
        peers.host().injectDropPeer();
        host.pump();
        joiner.pump();
        NetSessionState joinerState = joiner.state();
        assertTrue(
                joinerState == NetSessionState.DISCONNECTED
                        || joinerState == NetSessionState.FAILED);
    }

    @Test
    void noopPeerHostFailsClosedWithoutThrow() {
        DefaultNet net = new DefaultNet(io.github.worldsmiths.core.net.NoopPeer.INSTANCE);
        net.host(7777);
        assertEquals(NetSessionState.FAILED, net.state());
        assertFalse(net.failureMessage().isEmpty());
    }
}