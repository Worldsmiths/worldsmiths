package io.github.worldsmiths.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Production {@link Save} over a {@link SaveBackend}. Puts stay in a session map until {@link
 * #flush}; missing keys return the provided default. Used on the GDX service bag; headless tests
 * inject an in-memory backend. Typed getters coerce Preferences-style {@link String} values when
 * parseable.
 */
public final class DefaultSave implements Save {
    private final SaveBackend backend;
    private final Map<String, Object> session = new HashMap<String, Object>();

    public DefaultSave(SaveBackend backend) {
        if (backend == null) {
            throw new NullPointerException("backend");
        }
        this.backend = backend;
        this.session.putAll(backend.entries());
    }

    @Override
    public Save putBoolean(String key, boolean value) {
        return put(key, Boolean.valueOf(value));
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        return SaveValues.asBoolean(session.get(SaveValues.requireKey(key)), defaultValue);
    }

    @Override
    public Save putInt(String key, int value) {
        return put(key, Integer.valueOf(value));
    }

    @Override
    public int getInt(String key, int defaultValue) {
        return SaveValues.asInt(session.get(SaveValues.requireKey(key)), defaultValue);
    }

    @Override
    public Save putLong(String key, long value) {
        return put(key, Long.valueOf(value));
    }

    @Override
    public long getLong(String key, long defaultValue) {
        return SaveValues.asLong(session.get(SaveValues.requireKey(key)), defaultValue);
    }

    @Override
    public Save putFloat(String key, float value) {
        return put(key, Float.valueOf(value));
    }

    @Override
    public float getFloat(String key, float defaultValue) {
        return SaveValues.asFloat(session.get(SaveValues.requireKey(key)), defaultValue);
    }

    @Override
    public Save putString(String key, String value) {
        return put(key, value);
    }

    @Override
    public String getString(String key, String defaultValue) {
        return SaveValues.asString(session.get(SaveValues.requireKey(key)), defaultValue);
    }

    @Override
    public boolean contains(String key) {
        return session.containsKey(SaveValues.requireKey(key));
    }

    @Override
    public Save remove(String key) {
        session.remove(SaveValues.requireKey(key));
        return this;
    }

    @Override
    public Save clear() {
        session.clear();
        return this;
    }

    @Override
    public void flush() {
        backend.writeAllAndFlush(new HashMap<String, Object>(session));
    }

    private Save put(String key, Object value) {
        SaveValues.requireKey(key);
        SaveValues.requireValue(value);
        session.put(key, value);
        return this;
    }
}
