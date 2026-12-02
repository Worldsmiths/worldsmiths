package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.worldsmiths.core.Audio;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Music;
import io.github.worldsmiths.core.Sound;

/**
 * GDX-backed {@link Audio}. One-shot sounds load via {@code Gdx.audio} + internal files. Streaming
 * music binds the native stream already stored in the shared {@link GdxMusics} registry — this
 * class does not call {@code Gdx.audio.newMusic}. Not part of the author-facing API — backends
 * assemble this via {@link GdxEngineServices}.
 */
final class GdxAudio implements Audio {
    private final SoundOpener opener;
    private final GdxMusics musics;

    GdxAudio() {
        this(productionSoundOpener(), null);
    }

    /** Package-visible for tests that inject sounds without a live Application / audio device. */
    GdxAudio(SoundOpener opener) {
        this(opener, null);
    }

    /**
     * Binds music from {@code musics}, the same registry pumpable assets expose via {@link
     * GdxPumpableAssets#musicsForAudioBind()}.
     */
    GdxAudio(GdxMusics musics) {
        this(productionSoundOpener(), musics);
    }

    /** Package-visible for tests that inject both sound and the shared music registry. */
    GdxAudio(SoundOpener opener, GdxMusics musics) {
        this.opener = opener;
        this.musics = musics;
    }

    private static SoundOpener productionSoundOpener() {
        return new SoundOpener() {
            @Override
            public com.badlogic.gdx.audio.Sound open(String path) {
                FileHandle handle = Gdx.files.internal(path);
                if (handle == null || !handle.exists()) {
                    return null;
                }
                return Gdx.audio.newSound(handle);
            }
        };
    }

    @Override
    public Sound createSound(String internalPath) {
        com.badlogic.gdx.audio.Sound gdxSound;
        try {
            gdxSound = opener.open(internalPath);
        } catch (RuntimeException e) {
            throw new EngineException("Failed to load sound: " + internalPath, e);
        }
        if (gdxSound == null) {
            throw new EngineException("Missing or unloadable sound: " + internalPath);
        }
        return new GdxSound(gdxSound);
    }

    /**
     * Binds an author handle to the native music already in the shared registry. Does not open a
     * second stream. Author {@link Music#dispose()} drops only the handle; the registry owns the
     * native music.
     */
    @Override
    public Music createMusicFromLoaded(String internalPath) {
        com.badlogic.gdx.audio.Music gdxMusic = loadedMusic(internalPath);
        if (gdxMusic == null) {
            throw new EngineException("Cannot bind music before load COMPLETE: " + internalPath);
        }
        return new GdxMusic(gdxMusic);
    }

    private com.badlogic.gdx.audio.Music loadedMusic(String internalPath) {
        if (musics == null || !musics.isMusicLoadedForBind(internalPath)) {
            return null;
        }
        return musics.gdxMusicForBind(internalPath);
    }

    /**
     * Resolves an internal path to a loaded LibGDX sound. Return {@code null} when the path is
     * missing; throw on unloadable decode failures.
     */
    interface SoundOpener {
        com.badlogic.gdx.audio.Sound open(String path);
    }

    private static final class GdxSound implements Sound {
        private final com.badlogic.gdx.audio.Sound delegate;
        private boolean disposed;

        GdxSound(com.badlogic.gdx.audio.Sound delegate) {
            this.delegate = delegate;
        }

        @Override
        public void play() {
            try {
                delegate.play();
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void stop() {
            try {
                delegate.stop();
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            delegate.dispose();
        }
    }

    /**
     * Author wrapper around one registry-owned native stream. Playback is best-effort. {@link
     * #dispose()} does not dispose the native music.
     */
    private static final class GdxMusic implements Music {
        private final com.badlogic.gdx.audio.Music delegate;
        private boolean disposed;

        GdxMusic(com.badlogic.gdx.audio.Music delegate) {
            this.delegate = delegate;
        }

        @Override
        public void setLooping(boolean looping) {
            try {
                delegate.setLooping(looping);
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void play() {
            try {
                delegate.play();
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void stop() {
            try {
                delegate.stop();
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
        }
    }
}
