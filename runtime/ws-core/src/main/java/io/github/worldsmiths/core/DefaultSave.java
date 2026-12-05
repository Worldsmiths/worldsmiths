package io.github.worldsmiths.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Production {@link Save} over a {@link SaveBackend}. Puts stay in a session map until {@link
 * #flush}; missing keys return the provided default. Used on the GDX service bag; headless tests
 * inject an in-memory backend.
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
        Object value = session.get(requireKey(key));
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        return defaultValue;
    }

    @Override
    public Save putInt(String key, int value) {
        return put(key, Integer.valueOf(value));
    }

    @Override
    public int getInt(String key, int defaultValue) {
        Object value = session.get(requireKey(key));
        if (value instanceof Integer) {
            return ((Integer) value).intValue();
        }
        return defaultValue;
    }

    @Override
    public Save putLong(String key, long value) {
        return put(key, Long.valueOf(value));
    }

    @Override
    public long getLong(String key, long defaultValue) {
        Object value = session.get(requireKey(key));
        if (value instanceof Long) {
            return ((Long) value).longValue();
        }
        return defaultValue;
    }

    @Override
    public Save putFloat(String key, float value) {
        return put(key, Float.valueOf(value));
    }

    @Override
    public float getFloat(String key, float defaultValue) {
        Object value = session.get(requireKey(key));
        if (value instanceof Float) {
            return ((Float) value).floatValue();
        }
        return defaultValue;
    }

    @Override
    public Save putString(String key, String value) {
        return put(key, value);
    }

    @Override
    public String getString(String key, String defaultValue) {
        Object value = session.get(requireKey(key));
        if (value instanceof String) {
            return (String) value;
        }
        return defaultValue;
    }

    @Override
    public boolean contains(String key) {
        return session.containsKey(requireKey(key));
    }

    @Override
    public Save remove(String key) {
        session.remove(requireKey(key));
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
        requireKey(key);
        if (value == null) {
            throw new NullPointerException("value");
        }
        session.put(key, value);
        return this;
    }

    private static String requireKey(String key) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        return key;
    }
}
