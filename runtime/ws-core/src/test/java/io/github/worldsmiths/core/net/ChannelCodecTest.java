package io.github.worldsmiths.core.net;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ChannelCodecTest {

    @Test
    void roundTripsChannelIntFrame() throws Exception {
        byte[] frame = ChannelCodec.encodeChannelInt("score", 3);
        ChannelCodec.DecodedFrame decoded = ChannelCodec.decode(frame);
        assertEquals(ChannelCodec.FrameKind.CHANNEL_INT, decoded.kind);
        assertEquals("score", decoded.key);
        assertEquals(3, decoded.value);
    }

    @Test
    void roundTripsSnapshotFrame() throws Exception {
        Map<String, Integer> channels = new HashMap<String, Integer>();
        channels.put("score", 3);
        channels.put("lives", 1);
        byte[] frame = ChannelCodec.encodeSnapshot(channels);
        ChannelCodec.DecodedFrame decoded = ChannelCodec.decode(frame);
        assertEquals(ChannelCodec.FrameKind.SNAPSHOT, decoded.kind);
        assertEquals(3, decoded.snapshot.get("score").intValue());
        assertEquals(1, decoded.snapshot.get("lives").intValue());
    }

    @Test
    void rejectsUnknownFrameType() {
        byte[] frame = ChannelCodec.encodeChannelInt("score", 1);
        frame[3] = 99;
        assertThrows(ChannelCodec.DecodeException.class, () -> ChannelCodec.decode(frame));
    }

    @Test
    void rejectsOversizedFrame() {
        byte[] frame = new byte[ChannelCodec.MAX_FRAME_BYTES + 1];
        frame[0] = ChannelCodec.MAGIC_0;
        frame[1] = ChannelCodec.MAGIC_1;
        assertThrows(ChannelCodec.DecodeException.class, () -> ChannelCodec.decode(frame));
    }

    @Test
    void rejectsTruncatedPayload() {
        byte[] frame = ChannelCodec.encodeChannelInt("a", 1);
        byte[] truncated = new byte[frame.length - 1];
        System.arraycopy(frame, 0, truncated, 0, truncated.length);
        assertThrows(ChannelCodec.DecodeException.class, () -> ChannelCodec.decode(truncated));
    }

    @Test
    void emptySnapshotEncodesAndDecodes() throws Exception {
        byte[] frame = ChannelCodec.encodeSnapshot(Collections.<String, Integer>emptyMap());
        ChannelCodec.DecodedFrame decoded = ChannelCodec.decode(frame);
        assertEquals(ChannelCodec.FrameKind.SNAPSHOT, decoded.kind);
        assertEquals(0, decoded.snapshot.size());
    }

    @Test
    void encodeChannelIntIsStable() {
        byte[] first = ChannelCodec.encodeChannelInt("score", 3);
        byte[] second = ChannelCodec.encodeChannelInt("score", 3);
        assertArrayEquals(first, second);
    }
}