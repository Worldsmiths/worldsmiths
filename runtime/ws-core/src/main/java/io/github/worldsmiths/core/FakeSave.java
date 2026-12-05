package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recording {@link Save} for headless tests. Holds a durable in-memory map shareable across Fake
 * bags / sessions; {@link #flush} copies the session map into that durable store. Assert {@link
 * Command.Kind#PUT}, {@code GET}, and {@code FLUSH} without a display. Typed getters share
 * Preferences-style String coercion with {@link DefaultSave}.
 */
public final class FakeSave implements Save {
    private final Map<String, Object> durable;
    private final Map<String, Object> session = new HashMap<String, Object>();
    private final List<Command> commands = new ArrayList<Command>();
    private boolean flushFails;

    public FakeSave() {
        this(new HashMap<String, Object>());
    }

    /**
     * Share a durable backing map across sessions. Session state is seeded from a snapshot of
     * {@code durable} at construction; unflushed puts stay local until {@link #flush}.
     */
    public FakeSave(Map<String, Object> durable) {
        if (durable == null) {
            throw new NullPointerException("durable");
        }
        this.durable = durable;
        this.session.putAll(durable);
    }

    /** When true, {@link #flush} throws {@link EngineException} without writing durable state. */
    public void setFlushFails(boolean flushFails) {
        this.flushFails = flushFails;
    }

    @Override
    public Save putBoolean(String key, boolean value) {
        return put(key, Boolean.valueOf(value));
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        return SaveValues.asBoolean(get(key), defaultValue);
    }

    @Override
    public Save putInt(String key, int value) {
        return put(key, Integer.valueOf(value));
    }

    @Override
    public int getInt(String key, int defaultValue) {
        return SaveValues.asInt(get(key), defaultValue);
    }

    @Override
    public Save putLong(String key, long value) {
        return put(key, Long.valueOf(value));
    }

    @Override
    public long getLong(String key, long defaultValue) {
        return SaveValues.asLong(get(key), defaultValue);
    }

    @Override
    public Save putFloat(String key, float value) {
        return put(key, Float.valueOf(value));
    }

    @Override
    public float getFloat(String key, float defaultValue) {
        return SaveValues.asFloat(get(key), defaultValue);
    }

    @Override
    public Save putString(String key, String value) {
        return put(key, value);
    }

    @Override
    public String getString(String key, String defaultValue) {
        return SaveValues.asString(get(key), defaultValue);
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
        commands.add(Command.flush());
        if (flushFails) {
            throw new EngineException("FakeSave flush failed");
        }
        durable.clear();
        durable.putAll(session);
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clearCommands() {
        commands.clear();
    }

    private Save put(String key, Object value) {
        SaveValues.requireKey(key);
        SaveValues.requireValue(value);
        commands.add(Command.put(key));
        session.put(key, value);
        return this;
    }

    private Object get(String key) {
        commands.add(Command.get(SaveValues.requireKey(key)));
        return session.get(key);
    }

    /** One recorded save call. */
    public static final class Command {
        public enum Kind {
            PUT,
            GET,
            FLUSH
        }

        public final Kind kind;
        public final String key;

        private Command(Kind kind, String key) {
            this.kind = kind;
            this.key = key;
        }

        static Command put(String key) {
            return new Command(Kind.PUT, key);
        }

        static Command get(String key) {
            return new Command(Kind.GET, key);
        }

        static Command flush() {
            return new Command(Kind.FLUSH, null);
        }
    }
}
