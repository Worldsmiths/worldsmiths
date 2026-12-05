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

    /**
     * Desktop GDX Preferences reload via Properties → all values are String. Typed getters must
     * coerce parseable strings (Preferences honesty); unparseable → default.
     */
    @Test
    void stringBackedEntriesCoerceOnTypedGetters() {
        Map<String, Object> propertiesStyle = new HashMap<String, Object>();
        propertiesStyle.put("progress", "3");
        propertiesStyle.put("flag", "true");
        propertiesStyle.put("score", "42");
        propertiesStyle.put("volume", "0.5");
        propertiesStyle.put("locale", "es");
        propertiesStyle.put("badInt", "nope");
        propertiesStyle.put("badBool", "maybe");
        propertiesStyle.put("badLong", "1.5");
        propertiesStyle.put("badFloat", "nanish");

        DefaultSave save = new DefaultSave(new FixedEntriesBackend(propertiesStyle));

        assertEquals(3, save.getInt("progress", 0));
        assertEquals(true, save.getBoolean("flag", false));
        assertEquals(42L, save.getLong("score", 0L));
        assertEquals(0.5f, save.getFloat("volume", 1f), 1e-5f);
        assertEquals("es", save.getString("locale", "en"));
        assertEquals(0, save.getInt("badInt", 0));
        assertFalse(save.getBoolean("badBool", false));
        assertEquals(0L, save.getLong("badLong", 0L));
        assertEquals(1f, save.getFloat("badFloat", 1f), 1e-5f);
    }

    @Test
    void putFlushNewSessionRoundTripsThroughStringReloadingBackend() {
        StringReloadingBackend backend = new StringReloadingBackend();
        DefaultSave sessionA = new DefaultSave(backend);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);
        sessionA.putBoolean("muted", true);
        sessionA.putLong("score", 42L);
        sessionA.putFloat("volume", 0.5f);
        sessionA.flush();

        DefaultSave sessionB = new DefaultSave(backend);
        assertEquals("es", sessionB.getString("locale", "en"));
        assertEquals(3, sessionB.getInt("progress", 0));
        assertEquals(true, sessionB.getBoolean("muted", false));
        assertEquals(42L, sessionB.getLong("score", 0L));
        assertEquals(0.5f, sessionB.getFloat("volume", 1f), 1e-5f);
    }

    @Test
    void removeThenGetReturnsDefault() {
        DefaultSave save = new DefaultSave(new MemorySaveBackend());
        save.putInt("progress", 3);
        save.putString("locale", "es");

        save.remove("progress");

        assertEquals(0, save.getInt("progress", 0));
        assertFalse(save.contains("progress"));
        assertEquals("es", save.getString("locale", "en"));
    }

    @Test
    void clearThenFlushDropsPriorKeysForNewSession() {
        MemorySaveBackend backend = new MemorySaveBackend();
        DefaultSave sessionA = new DefaultSave(backend);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);
        sessionA.flush();

        sessionA.clear();
        sessionA.flush();

        DefaultSave sessionB = new DefaultSave(backend);
        assertEquals("en", sessionB.getString("locale", "en"));
        assertEquals(0, sessionB.getInt("progress", 0));
        assertFalse(sessionB.contains("locale"));
        assertFalse(sessionB.contains("progress"));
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

    /** Backend whose {@link #entries()} returns a fixed map (e.g. Properties-style Strings). */
    static final class FixedEntriesBackend implements SaveBackend {
        private final Map<String, Object> entries;

        FixedEntriesBackend(Map<String, Object> entries) {
            this.entries = new HashMap<String, Object>(entries);
        }

        @Override
        public Map<String, Object> entries() {
            return new HashMap<String, Object>(entries);
        }

        @Override
        public void writeAllAndFlush(Map<String, Object> ignored) {
            // unused in cold-restore coercion tests
        }
    }

    /**
     * Mimics desktop Preferences Properties reload: durable values are always stored and reloaded
     * as Strings.
     */
    static final class StringReloadingBackend implements SaveBackend {
        private final Map<String, String> store = new HashMap<String, String>();

        @Override
        public Map<String, Object> entries() {
            return new HashMap<String, Object>(store);
        }

        @Override
        public void writeAllAndFlush(Map<String, Object> entries) {
            if (entries == null) {
                throw new NullPointerException("entries");
            }
            store.clear();
            for (Map.Entry<String, Object> entry : entries.entrySet()) {
                store.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
    }
}
