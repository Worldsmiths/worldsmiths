package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.net.NetSessionState;
import org.junit.jupiter.api.Test;

class FakeNetTest {

    @Test
    void twoPairedPeersSeeSameHostWriteAfterPump() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeNet host = FakeNet.onBus(bus, FakeNet.Role.HOST);
        FakeNet joiner = FakeNet.onBus(bus, FakeNet.Role.JOINER);

        host.host(7777);
        joiner.join("127.0.0.1", 7777);
        assertEquals(NetSessionState.CONNECTED, host.state());
        assertEquals(NetSessionState.CONNECTED, joiner.state());

        host.setInt("score", 3);
        host.pump();
        joiner.pump();

        assertEquals(3, host.getInt("score", 0));
        assertEquals(3, joiner.getInt("score", 0));
    }

    @Test
    void injectDropLeavesJoinerTerminal() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeNet host = FakeNet.onBus(bus, FakeNet.Role.HOST);
        FakeNet joiner = FakeNet.onBus(bus, FakeNet.Role.JOINER);
        host.host(7777);
        joiner.join("127.0.0.1", 7777);

        bus.injectDropPeer();
        host.pump();
        joiner.pump();

        NetSessionState joinerState = joiner.state();
        assertTrue(
                joinerState == NetSessionState.DISCONNECTED
                        || joinerState == NetSessionState.FAILED);
    }

    @Test
    void setNextConnectFailsYieldsFailedWithMessage() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeNet joiner = FakeNet.onBus(bus, FakeNet.Role.JOINER);
        bus.setNextConnectFails("refused");

        joiner.join("127.0.0.1", 7777);

        assertEquals(NetSessionState.FAILED, joiner.state());
        String message = joiner.failureMessage();
        assertNotNull(message);
        assertFalse(message.isEmpty());
    }

    @Test
    void nonHostSetIntThrowsAndHostChannelUnchanged() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeNet host = FakeNet.onBus(bus, FakeNet.Role.HOST);
        FakeNet joiner = FakeNet.onBus(bus, FakeNet.Role.JOINER);
        host.host(7777);
        joiner.join("127.0.0.1", 7777);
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
    void missingChannelKeyReturnsDefault() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeNet host = FakeNet.onBus(bus, FakeNet.Role.HOST);
        host.host(7777);

        assertEquals(0, host.getInt("score", 0));
    }

    @Test
    void illegalReHostThrows() {
        FakeNet net = FakeNet.standalone();
        net.host(7777);

        assertThrows(EngineException.class, () -> net.host(7778));
    }

    @Test
    void joinWithNullOrEmptyAddressThrows() {
        FakeNet net = FakeNet.standalone();

        assertThrows(EngineException.class, () -> net.join(null, 7777));
        assertThrows(EngineException.class, () -> net.join("", 7777));
        assertThrows(EngineException.class, () -> net.join("   ", 7777));
    }

    @Test
    void twoFakeBagsOnSharedBusReplicateScore() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeEngineServices hostBag = FakeEngineServices.withNetBus(bus, FakeNet.Role.HOST);
        FakeEngineServices joinBag = FakeEngineServices.withNetBus(bus, FakeNet.Role.JOINER);

        hostBag.net().host(7777);
        joinBag.net().join("127.0.0.1", 7777);
        hostBag.net().setInt("score", 3);
        hostBag.net().pump();
        joinBag.net().pump();

        assertEquals(3, hostBag.net().getInt("score", 0));
        assertEquals(3, joinBag.net().getInt("score", 0));
    }
}