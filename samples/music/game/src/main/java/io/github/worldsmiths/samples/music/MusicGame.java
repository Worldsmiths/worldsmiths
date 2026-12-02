package io.github.worldsmiths.samples.music;

import io.github.worldsmiths.core.AssetKind;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.LoadHandle;
import io.github.worldsmiths.core.LoadState;
import io.github.worldsmiths.core.Music;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Single-BGM sample: requests {@value #THEME_PATH} as {@link AssetKind#MUSIC}, then after the host
 * (or a test) pumps to {@link LoadState#COMPLETE} binds with {@code createMusicFromLoaded}, enables
 * a soft loop, and plays. Looping is the LibGDX soft loop — a gap at the seam is expected.
 * {@link Key#S} or {@link Key#SPACE} stops playback (silence). One BGM handle only.
 * Game sources stay free of LibGDX types.
 */
public final class MusicGame implements WorldsmithsGame {

    public static final String THEME_PATH = "audio/theme.mp3";
    /** Primary human stop control (also {@link Key#SPACE}). */
    public static final Key STOP_KEY = Key.S;
    static final String LOG_TAG = "music";

    private EngineServices services;
    private LoadHandle themeHandle;
    private Music theme;
    private boolean failureLogged;
    private boolean stopped;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.scenes().switchTo(new Scene("music"));
        services.graphics().setTitle("Music — loading");
        themeHandle = services.assets().request(THEME_PATH, AssetKind.MUSIC);
        services.log().info(LOG_TAG, "loading " + THEME_PATH);
    }

    @Override
    public void update(float delta) {
        if (services == null || themeHandle == null) {
            return;
        }
        if (theme == null) {
            bindWhenComplete();
        }
        if (theme != null && !stopped && stopPressed()) {
            theme.stop();
            stopped = true;
            services.log().info(LOG_TAG, "stopped " + THEME_PATH);
            services.graphics().setTitle("Music — stopped");
        }
    }

    private void bindWhenComplete() {
        LoadState state = themeHandle.state();
        if (state == LoadState.FAILED) {
            if (!failureLogged) {
                failureLogged = true;
                String detail = themeHandle.failureMessage();
                if (detail == null || detail.isEmpty()) {
                    detail = "FAILED: " + themeHandle.path();
                }
                services.log().warn(LOG_TAG, detail);
                services.graphics().setTitle("Music — failed");
            }
            return;
        }
        if (state != LoadState.COMPLETE) {
            return;
        }
        theme = services.audio().createMusicFromLoaded(THEME_PATH);
        theme.setLooping(true);
        theme.play();
        services.log().info(LOG_TAG, "playing " + THEME_PATH);
        services.graphics().setTitle("Music — playing (S or Space stops)");
    }

    private boolean stopPressed() {
        return services.input().isKeyDown(STOP_KEY) || services.input().isKeyDown(Key.SPACE);
    }

    @Override
    public void render() {
        // No game-owned draw; audible BGM is the sample focus.
    }

    @Override
    public void dispose() {
        if (theme != null) {
            theme.stop();
            theme.dispose();
            theme = null;
        }
    }

    /** Package-visible for headless tests that assert load state. */
    LoadHandle themeHandle() {
        return themeHandle;
    }
}
