package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.SaveBackend;
import java.util.Collections;
import java.util.Map;

/**
 * Empty durable seat for {@link GdxEngineServices#bagForAssetsTest} when no Application / Preferences
 * are available. Production bags use {@link GdxPreferencesSaveBackend}.
 */
final class HeadlessSaveBackend implements SaveBackend {
    static final HeadlessSaveBackend INSTANCE = new HeadlessSaveBackend();

    private HeadlessSaveBackend() {}

    @Override
    public Map<String, Object> entries() {
        return Collections.emptyMap();
    }

    @Override
    public void writeAllAndFlush(Map<String, Object> entries) {
        if (entries == null) {
            throw new NullPointerException("entries");
        }
        // No durable store in headless asset-bag tests.
    }
}
