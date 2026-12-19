package io.github.worldsmiths.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.gdx.GdxEngineHost;
import io.github.worldsmiths.core.gdx.GdxEngineServices;
import io.github.worldsmiths.core.gdx.GdxWebCssSafeArea;

/**
 * Entry point for the TeaVM / gdx-teavm web application.
 *
 * <p>{@link WebConfig} carries canvas width/height and {@code storagePrefix}. Page title comes from
 * gdx-teavm {@code htmlTitle} (plugin DSL {@code targets.web { title }}) and optionally {@code
 * Gdx.graphics.setTitle} in game code — not from {@link WebConfig}.
 *
 * <p>Text input honesty: committed characters arrive via LibGDX {@code keyTyped} only while the
 * game canvas has keyboard focus. Soft keyboard (OSK) is <strong>N/A</strong> on web — gdx-teavm
 * stubs {@code setOnscreenKeyboardVisible}; {@link io.github.worldsmiths.core.Input#requestTextFocus()}
 * does not claim a soft keyboard here. See {@code docs/guide/input.md} platform text matrix.
 */
public final class WebBackend {

    private WebBackend() {}

    /**
     * Starts a web application that drives {@code game} with the given window config. Does not
     * return while the page hosts the canvas.
     */
    public static void start(WorldsmithsGame game, WebConfig config) {
        if (game == null) {
            throw new NullPointerException("game");
        }
        if (config == null) {
            throw new NullPointerException("config");
        }

        GdxWebCssSafeArea.install(WebCssSafeArea::safeInsets);
        new WebApplication(
                new GdxEngineHost(game, GdxEngineServices::createCooperative), toWebConfig(config));
    }

    /** Maps {@link WebConfig} onto a TeaVM web configuration (package-visible for tests). */
    static WebApplicationConfiguration toWebConfig(WebConfig config) {
        WebApplicationConfiguration webConfig = new WebApplicationConfiguration();
        webConfig.width = config.getWidth();
        webConfig.height = config.getHeight();
        webConfig.storagePrefix = config.getStoragePrefix();
        return webConfig;
    }
}
