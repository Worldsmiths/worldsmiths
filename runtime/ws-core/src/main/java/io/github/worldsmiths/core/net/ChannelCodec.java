package io.github.worldsmiths.core.net;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Binary channel frames for {@link io.github.worldsmiths.core.DefaultNet} (ticket 12). */
public final class ChannelCodec {

    public static final int PROTOCOL_VERSION = 1;
    public static final int HEADER_BYTES = 6;
    public static final int MAX_FRAME_BYTES = 4096;
    public static final int MAX_KEY_BYTES = 128;

    public static final byte MAGIC_0 = (byte) 'W';
    public static final byte MAGIC_1 = (byte) 'N';
    public static final byte TYPE_CHANNEL_INT = 1;
    public static final byte TYPE_SNAPSHOT = 2;

    private static final Charset UTF_8 = StandardCharsets.UTF_8;

    private ChannelCodec() {}

    public static byte[] encodeChannelInt(String key, int value) {
        byte[] keyBytes = utf8Key(key);
        int payloadLen = 2 + keyBytes.length + 4;
        byte[] frame = new byte[HEADER_BYTES + payloadLen];
        writeHeader(frame, TYPE_CHANNEL_INT, payloadLen);
        int offset = HEADER_BYTES;
        writeUnsignedShort(frame, offset, keyBytes.length);
        offset += 2;
        System.arraycopy(keyBytes, 0, frame, offset, keyBytes.length);
        offset += keyBytes.length;
        writeInt32(frame, offset, value);
        return frame;
    }

    public static byte[] encodeSnapshot(Map<String, Integer> channels) {
        Map<String, Integer> source = channels == null ? Collections.<String, Integer>emptyMap() : channels;
        int payloadLen = 2;
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            byte[] keyBytes = utf8Key(entry.getKey());
            payloadLen += 2 + keyBytes.length + 4;
        }
        byte[] frame = new byte[HEADER_BYTES + payloadLen];
        writeHeader(frame, TYPE_SNAPSHOT, payloadLen);
        int offset = HEADER_BYTES;
        writeUnsignedShort(frame, offset, source.size());
        offset += 2;
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            byte[] keyBytes = utf8Key(entry.getKey());
            writeUnsignedShort(frame, offset, keyBytes.length);
            offset += 2;
            System.arraycopy(keyBytes, 0, frame, offset, keyBytes.length);
            offset += keyBytes.length;
            writeInt32(frame, offset, entry.getValue().intValue());
            offset += 4;
        }
        return frame;
    }

    public enum FrameKind {
        CHANNEL_INT,
        SNAPSHOT
    }

    public static final class DecodedFrame {
        public final FrameKind kind;
        public final String key;
        public final int value;
        public final Map<String, Integer> snapshot;

        private DecodedFrame(FrameKind kind, String key, int value, Map<String, Integer> snapshot) {
            this.kind = kind;
            this.key = key;
            this.value = value;
            this.snapshot = snapshot;
        }
    }

  /** Thrown when a frame cannot be decoded; session must fail closed without partial apply. */
    public static final class DecodeException extends Exception {
        DecodeException(String message) {
            super(message);
        }
    }

    public static DecodedFrame decode(byte[] frame) throws DecodeException {
        if (frame == null) {
            throw new DecodeException("null frame");
        }
        if (frame.length < HEADER_BYTES) {
            throw new DecodeException("truncated header");
        }
        if (frame.length > MAX_FRAME_BYTES) {
            throw new DecodeException("frame too large");
        }
        if (frame[0] != MAGIC_0 || frame[1] != MAGIC_1) {
            throw new DecodeException("bad magic");
        }
        int version = frame[2] & 0xFF;
        if (version != PROTOCOL_VERSION) {
            throw new DecodeException("unsupported protocol version");
        }
        int type = frame[3] & 0xFF;
        int payloadLen = readUnsignedShort(frame, 4);
        if (HEADER_BYTES + payloadLen != frame.length) {
            throw new DecodeException("length mismatch");
        }
        int offset = HEADER_BYTES;
        int end = frame.length;
        if (type == TYPE_CHANNEL_INT) {
            return decodeChannelInt(frame, offset, end);
        }
        if (type == TYPE_SNAPSHOT) {
            return decodeSnapshot(frame, offset, end);
        }
        throw new DecodeException("unknown frame type");
    }

    private static DecodedFrame decodeChannelInt(byte[] frame, int offset, int end)
            throws DecodeException {
        int keyLen = readUnsignedShort(frame, offset);
        offset += 2;
        if (keyLen > MAX_KEY_BYTES || offset + keyLen + 4 > end) {
            throw new DecodeException("invalid channel int payload");
        }
        String key = new String(frame, offset, keyLen, UTF_8);
        offset += keyLen;
        int value = readInt32(frame, offset);
        return new DecodedFrame(FrameKind.CHANNEL_INT, key, value, null);
    }

    private static DecodedFrame decodeSnapshot(byte[] frame, int offset, int end)
            throws DecodeException {
        int count = readUnsignedShort(frame, offset);
        offset += 2;
        Map<String, Integer> snapshot = new HashMap<String, Integer>();
        for (int i = 0; i < count; i++) {
            if (offset + 2 > end) {
                throw new DecodeException("truncated snapshot");
            }
            int keyLen = readUnsignedShort(frame, offset);
            offset += 2;
            if (keyLen > MAX_KEY_BYTES || offset + keyLen + 4 > end) {
                throw new DecodeException("invalid snapshot entry");
            }
            String key = new String(frame, offset, keyLen, UTF_8);
            offset += keyLen;
            int value = readInt32(frame, offset);
            offset += 4;
            snapshot.put(key, Integer.valueOf(value));
        }
        if (offset != end) {
            throw new DecodeException("snapshot trailing bytes");
        }
        return new DecodedFrame(FrameKind.SNAPSHOT, null, 0, Collections.unmodifiableMap(snapshot));
    }

    private static void writeHeader(byte[] frame, int type, int payloadLen) {
        frame[0] = MAGIC_0;
        frame[1] = MAGIC_1;
        frame[2] = (byte) PROTOCOL_VERSION;
        frame[3] = (byte) type;
        writeUnsignedShort(frame, 4, payloadLen);
    }

    private static byte[] utf8Key(String key) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        byte[] bytes = key.getBytes(UTF_8);
        if (bytes.length == 0 || bytes.length > MAX_KEY_BYTES) {
            throw new IllegalArgumentException("key length out of range");
        }
        return bytes;
    }

    private static void writeUnsignedShort(byte[] buf, int offset, int value) {
        if (value < 0 || value > 0xFFFF) {
            throw new IllegalArgumentException("unsigned short out of range");
        }
        buf[offset] = (byte) ((value >>> 8) & 0xFF);
        buf[offset + 1] = (byte) (value & 0xFF);
    }

    private static int readUnsignedShort(byte[] buf, int offset) {
        return ((buf[offset] & 0xFF) << 8) | (buf[offset + 1] & 0xFF);
    }

    private static void writeInt32(byte[] buf, int offset, int value) {
        buf[offset] = (byte) ((value >>> 24) & 0xFF);
        buf[offset + 1] = (byte) ((value >>> 16) & 0xFF);
        buf[offset + 2] = (byte) ((value >>> 8) & 0xFF);
        buf[offset + 3] = (byte) (value & 0xFF);
    }

    private static int readInt32(byte[] buf, int offset) {
        return ((buf[offset] & 0xFF) << 24)
                | ((buf[offset + 1] & 0xFF) << 16)
                | ((buf[offset + 2] & 0xFF) << 8)
                | (buf[offset + 3] & 0xFF);
    }
}