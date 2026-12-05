package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DefaultSaveTest {

    @Test
    void missingKeysReturnDefaultsWithoutThrowing() {
        DefaultSave save = new DefaultSave(new MemorySaveBackend());

        assertEquals("en", save.getString("locale", "en"));
        assertEquals(0, save.getInt("progress", 0));
        assertFalse(save.getBoolean("muted", false));
        assertEquals(0L, save.getLong("score", 0L));
        assertEquals(1f, save.getFloat("volume", 1f), 1e-5f);
    }

    @Test
    void typedPutGetRoundTripsInSession() {
        DefaultSave save = new DefaultSave(new MemorySaveBackend());

        save.putString("locale", "es");
        save.putInt("progress", 3);
        save.putBoolean("muted", true);
        save.putLong("score", 42L);
        save.putFloat("volume", 0.5f);

        assertEquals("es", save.getString("locale", "en"));
        assertEquals(3, save.getInt("progress", 0));
        assertEquals(true, save.getBoolean("muted", false));
        assertEquals(42L, save.getLong("score", 0L));
        assertEquals(0.5f, save.getFloat("volume", 1f), 1e-5f);
        assertTrue(save.contains("locale"));
    }

    @Test
    void flushPersistsIntoSharedBackendForNewSession() {
        MemorySaveBackend backend = new MemorySaveBackend();
        DefaultSave sessionA = new DefaultSave(backend);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);
        sessionA.flush();

        DefaultSave sessionB = new DefaultSave(backend);
        assertEquals("es", sessionB.getString("locale", "en"));
        assertEquals(3, sessionB.getInt("progress", 0));
    }

    @Test
    void unflushedPutsAreNotVisibleToNewSession() {
        MemorySaveBackend backend = new MemorySaveBackend();
        DefaultSave sessionA = new DefaultSave(backend);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);

        DefaultSave sessionB = new DefaultSave(backend);
        assertEquals("en", sessionB.getString("locale", "en"));
        assertEquals(0, sessionB.getInt("progress", 0));
        assertFalse(sessionB.contains("locale"));
    }

    @Test
    void flushFailThrowsEngineExceptionWithoutUpdatingDurable() {
        MemorySaveBackend backend = new MemorySaveBackend();
        DefaultSave save = new DefaultSave(backend);
        save.putString("locale", "es");
        backend.flushFails = true;

        assertThrows(EngineException.class, () -> save.flush());
        assertTrue(backend.entries().isEmpty());
        assertEquals("en", new DefaultSave(backend).getString("locale", "en"));
    }

    /** In-memory durable store for {@link DefaultSave} without a display / Application. */
    static final class MemorySaveBackend implements SaveBackend {
        private final Map<String, Object> store = new HashMap<String, Object>();
        boolean flushFails;

        @Override
        public Map<String, Object> entries() {
            return new HashMap<String, Object>(store);
        }

        @Override
        public void writeAllAndFlush(Map<String, Object> entries) {
            if (entries == null) {
                throw new NullPointerException("entries");
            }
            if (flushFails) {
                throw new EngineException("MemorySaveBackend flush failed");
            }
            store.clear();
            store.putAll(entries);
        }
    }
}
