package io.github.worldsmiths.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import org.junit.jupiter.api.Test;

/** Package-visible path constant shared by host and joiner (no live sockets in CI). */
class WsPeerUriTest {

    @Test
    void joinUriUsesWorldsmithsPath() {
        URI uri = URI.create("ws://127.0.0.1:4242" + WsPeer.WS_PATH);
        assertEquals("/worldsmiths", uri.getPath());
    }
}