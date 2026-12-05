package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.Save;

/**
 * Placeholder {@link Save} seat on the GDX bag until {@code DefaultSave} ships in T2. Non-null so
 * bags satisfy {@link io.github.worldsmiths.core.EngineServices#save()}; all operations throw {@link
 * UnsupportedOperationException}.
 */
final class UnwiredGdxSave implements Save {

    static final UnwiredGdxSave INSTANCE = new UnwiredGdxSave();

    private UnwiredGdxSave() {}

    @Override
    public Save putBoolean(String key, boolean value) {
        throw unsupported();
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        throw unsupported();
    }

    @Override
    public Save putInt(String key, int value) {
        throw unsupported();
    }

    @Override
    public int getInt(String key, int defaultValue) {
        throw unsupported();
    }

    @Override
    public Save putLong(String key, long value) {
        throw unsupported();
    }

    @Override
    public long getLong(String key, long defaultValue) {
        throw unsupported();
    }

    @Override
    public Save putFloat(String key, float value) {
        throw unsupported();
    }

    @Override
    public float getFloat(String key, float defaultValue) {
        throw unsupported();
    }

    @Override
    public Save putString(String key, String value) {
        throw unsupported();
    }

    @Override
    public String getString(String key, String defaultValue) {
        throw unsupported();
    }

    @Override
    public boolean contains(String key) {
        throw unsupported();
    }

    @Override
    public Save remove(String key) {
        throw unsupported();
    }

    @Override
    public Save clear() {
        throw unsupported();
    }

    @Override
    public void flush() {
        throw unsupported();
    }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException(
                "DefaultSave is wired on the GDX bag in save-load T2");
    }
}
