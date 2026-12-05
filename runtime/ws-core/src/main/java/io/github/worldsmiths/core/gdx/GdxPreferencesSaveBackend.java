package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.SaveBackend;
import java.util.HashMap;
import java.util.Map;

/**
 * Package-private LibGDX {@link Preferences} adapter for {@link io.github.worldsmiths.core.DefaultSave}.
 * Store name is engine-forced (not author-chosen) so desktop {@code .prefs} files do not collide.
 */
final class GdxPreferencesSaveBackend implements SaveBackend {

    /** Collision-resistant Preferences name (reverse-DNS). Not configurable by games. */
    static final String ENGINE_PREFERENCES_NAME = "io.github.worldsmiths.core.save";

    private final String name;
    private Preferences preferences;

    GdxPreferencesSaveBackend() {
        this(ENGINE_PREFERENCES_NAME);
    }

    GdxPreferencesSaveBackend(String name) {
        if (name == null) {
            throw new NullPointerException("name");
        }
        this.name = name;
    }

    @Override
    public Map<String, Object> entries() {
        Map<String, ?> raw = prefs().get();
        return new HashMap<String, Object>(raw);
    }

    @Override
    public void writeAllAndFlush(Map<String, Object> entries) {
        if (entries == null) {
            throw new NullPointerException("entries");
        }
        Preferences prefs = prefs();
        prefs.clear();
        for (Map.Entry<String, Object> entry : entries.entrySet()) {
            putTyped(prefs, entry.getKey(), entry.getValue());
        }
        try {
            prefs.flush();
        } catch (RuntimeException e) {
            throw new EngineException("Save flush failed for preferences \"" + name + "\"", e);
        }
    }

    private Preferences prefs() {
        if (preferences == null) {
            preferences = Gdx.app.getPreferences(name);
        }
        return preferences;
    }

    private static void putTyped(Preferences prefs, String key, Object value) {
        if (value instanceof Boolean) {
            prefs.putBoolean(key, ((Boolean) value).booleanValue());
        } else if (value instanceof Integer) {
            prefs.putInteger(key, ((Integer) value).intValue());
        } else if (value instanceof Long) {
            prefs.putLong(key, ((Long) value).longValue());
        } else if (value instanceof Float) {
            prefs.putFloat(key, ((Float) value).floatValue());
        } else if (value instanceof String) {
            prefs.putString(key, (String) value);
        } else if (value == null) {
            throw new NullPointerException("value for key " + key);
        } else {
            throw new IllegalArgumentException(
                    "Unsupported save value type: " + value.getClass().getName());
        }
    }
}
