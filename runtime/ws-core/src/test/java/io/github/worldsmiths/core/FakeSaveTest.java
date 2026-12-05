package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FakeSaveTest {

    @Test
    void missingKeysReturnDefaultsWithoutThrowing() {
        FakeSave save = new FakeSave();

        assertEquals("en", save.getString("locale", "en"));
        assertEquals(0, save.getInt("progress", 0));
        assertFalse(save.getBoolean("muted", false));
        assertEquals(0L, save.getLong("score", 0L));
        assertEquals(1f, save.getFloat("volume", 1f), 1e-5f);
    }

    @Test
    void typedPutGetRoundTripsInSession() {
        FakeSave save = new FakeSave();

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
    }

    @Test
    void flushPersistsIntoSharedDurableMapForNewSession() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeSave sessionA = new FakeSave(durable);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);
        sessionA.flush();

        FakeSave sessionB = new FakeSave(durable);
        assertEquals("es", sessionB.getString("locale", "en"));
        assertEquals(3, sessionB.getInt("progress", 0));
    }

    @Test
    void unflushedPutsAreNotVisibleToNewSession() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeSave sessionA = new FakeSave(durable);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);

        FakeSave sessionB = new FakeSave(durable);
        assertEquals("en", sessionB.getString("locale", "en"));
        assertEquals(0, sessionB.getInt("progress", 0));
    }

    @Test
    void recordsPutGetAndFlushCommands() {
        FakeSave save = new FakeSave();
        save.putString("locale", "es");
        save.getString("locale", "en");
        save.flush();

        List<FakeSave.Command> commands = save.commands();
        assertEquals(3, commands.size());
        assertEquals(FakeSave.Command.Kind.PUT, commands.get(0).kind);
        assertEquals("locale", commands.get(0).key);
        assertEquals(FakeSave.Command.Kind.GET, commands.get(1).kind);
        assertEquals("locale", commands.get(1).key);
        assertEquals(FakeSave.Command.Kind.FLUSH, commands.get(2).kind);
    }

    @Test
    void flushFailModeThrowsEngineException() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeSave save = new FakeSave(durable);
        save.putString("locale", "es");
        save.setFlushFails(true);

        assertThrows(EngineException.class, () -> save.flush());
        assertTrue(durable.isEmpty());
        assertEquals("en", new FakeSave(durable).getString("locale", "en"));
    }

    @Test
    void twoFakeBagsCanShareOneDurableSaveMap() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeEngineServices bagA = new FakeEngineServices(durable);
        bagA.save().putString("locale", "es");
        bagA.save().putInt("progress", 3);
        bagA.save().flush();

        FakeEngineServices bagB = new FakeEngineServices(durable);
        assertEquals("es", bagB.save().getString("locale", "en"));
        assertEquals(3, bagB.save().getInt("progress", 0));
    }

    @Test
    void removeThenGetReturnsDefault() {
        FakeSave save = new FakeSave();
        save.putInt("progress", 3);
        save.putString("locale", "es");

        save.remove("progress");

        assertEquals(0, save.getInt("progress", 0));
        assertFalse(save.contains("progress"));
        assertEquals("es", save.getString("locale", "en"));
    }

    @Test
    void clearThenFlushDropsPriorKeysForNewSession() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeSave sessionA = new FakeSave(durable);
        sessionA.putString("locale", "es");
        sessionA.putInt("progress", 3);
        sessionA.flush();

        sessionA.clear();
        sessionA.flush();

        FakeSave sessionB = new FakeSave(durable);
        assertEquals("en", sessionB.getString("locale", "en"));
        assertEquals(0, sessionB.getInt("progress", 0));
        assertFalse(sessionB.contains("locale"));
        assertFalse(sessionB.contains("progress"));
    }
}
