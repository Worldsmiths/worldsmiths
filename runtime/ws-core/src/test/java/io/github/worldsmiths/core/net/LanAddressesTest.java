package io.github.worldsmiths.core.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class LanAddressesTest {

    @Test
    void withLastOctetRewritesTail() {
        assertEquals("192.168.1.220", LanAddresses.withLastOctet("192.168.1.50", 220));
        assertEquals("10.0.0.0", LanAddresses.withLastOctet("10.0.0.9", -3));
        assertEquals("10.0.0.255", LanAddresses.withLastOctet("10.0.0.9", 999));
    }

    @Test
    void ipv4DoesNotThrow() {
        assertNotNull(LanAddresses.ipv4());
    }
}
