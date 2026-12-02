package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Private path→music registry for async MUSIC loads and later {@code createMusicFromLoaded} bind.
 * Cooperative {@link GdxAssets} and JVM {@link GdxAssetManagerAssets} merge completes here. Not
 * part of the author-facing API.
 */
final class GdxMusics {
    private final Map<String, LoadedMusic> cache = new HashMap<String, LoadedMusic>();
    private final Set<String> asyncInFlight = new HashSet<String>();
    private final Set<String> externallyOwned = new HashSet<String>();
    private final MusicOpener opener;

    GdxMusics() {
        this(new ProductionMusicOpener());
    }

    /** Package-visible for headless tests that inject music without an audio device. */
    GdxMusics(MusicOpener opener) {
        this.opener = opener;
    }

    LoadedMusic getIfPresent(String internalPath) {
        return cache.get(internalPath);
    }

    /** Whether async MUSIC for {@code internalPath} has merged into the registry and can bind. */
    boolean isMusicLoadedForBind(String internalPath) {
        return cache.containsKey(internalPath);
    }

    Music gdxMusicForBind(String internalPath) {
        LoadedMusic loaded = cache.get(internalPath);
        if (loaded == null) {
            return null;
        }
        return loaded.gdxMusic();
    }

    boolean isAsyncInFlight(String internalPath) {
        return asyncInFlight.contains(internalPath);
    }

    void beginAsyncLoad(String internalPath) {
        asyncInFlight.add(internalPath);
    }

    void endAsyncLoad(String internalPath) {
        asyncInFlight.remove(internalPath);
    }

    LoadedMusic openForAsync(String internalPath) {
        return opener.open(internalPath);
    }

    void putFromAsync(String internalPath, LoadedMusic loaded) {
        if (loaded == null) {
            return;
        }
        if (!cache.containsKey(internalPath)) {
            cache.put(internalPath, loaded);
        }
        asyncInFlight.remove(internalPath);
    }

    void putFromAsyncManagedExternally(String internalPath, LoadedMusic loaded) {
        if (loaded == null) {
            return;
        }
        if (!cache.containsKey(internalPath)) {
            cache.put(internalPath, loaded);
            externallyOwned.add(internalPath);
        }
        asyncInFlight.remove(internalPath);
    }

    void evictWithoutDispose(String internalPath) {
        cache.remove(internalPath);
        externallyOwned.remove(internalPath);
        asyncInFlight.remove(internalPath);
    }

    void dispose() {
        for (Map.Entry<String, LoadedMusic> entry : cache.entrySet()) {
            if (!externallyOwned.contains(entry.getKey())) {
                entry.getValue().dispose();
            }
        }
        cache.clear();
        externallyOwned.clear();
        asyncInFlight.clear();
    }

    int cacheSizeForTest() {
        return cache.size();
    }

    static LoadedMusic fromGdxMusic(final Music music) {
        return new LoadedMusic() {
            @Override
            public Music gdxMusic() {
                return music;
            }

            @Override
            public void dispose() {
                music.dispose();
            }
        };
    }

    /**
     * Resolves an internal audio path to loaded music. Return {@code null} when missing; throw on
     * unloadable decode failures.
     */
    interface MusicOpener {
        LoadedMusic open(String path);
    }

    /** Native music lifetime seam for tests and registry merge. */
    interface LoadedMusic {
        Music gdxMusic();

        void dispose();
    }

    private static final class ProductionMusicOpener implements MusicOpener {
        @Override
        public LoadedMusic open(String path) {
            FileHandle file = Gdx.files.internal(path);
            if (file == null || !file.exists()) {
                return null;
            }
            Music music = Gdx.audio.newMusic(file);
            if (music == null) {
                return null;
            }
            return fromGdxMusic(music);
        }
    }
}
