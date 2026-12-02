package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Audio;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Music;
import io.github.worldsmiths.core.Sound;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Headless GdxAudio coverage. Sounds use an injected {@link GdxAudio.SoundOpener}. Music uses an
 * injected {@link GdxMusics.MusicOpener} on the shared registry — no Application / display / audio
 * device, and bind does not open a second stream.
 */
class GdxAudioTest {

    @Test
    void createsPlaysStopsAndDisposesViaInjectedOpener() {
        RecordingGdxSound gdxSound = new RecordingGdxSound();
        Map<String, com.badlogic.gdx.audio.Sound> catalog =
                new HashMap<String, com.badlogic.gdx.audio.Sound>();
        catalog.put("audio/cue.wav", gdxSound);

        GdxAudio audio =
                new GdxAudio(
                        new GdxAudio.SoundOpener() {
                            @Override
                            public com.badlogic.gdx.audio.Sound open(String path) {
                                return catalog.get(path);
                            }
                        });

        Sound sound = audio.createSound("audio/cue.wav");
        sound.play();
        sound.stop();
        sound.dispose();

        assertEquals(
                java.util.Arrays.asList("play", "stop", "dispose"), gdxSound.calls);
    }

    @Test
    void missingInternalPathThrowsEngineException() {
        GdxAudio audio =
                new GdxAudio(
                        new GdxAudio.SoundOpener() {
                            @Override
                            public com.badlogic.gdx.audio.Sound open(String path) {
                                return null;
                            }
                        });

        EngineException thrown =
                assertThrows(EngineException.class, () -> audio.createSound("gone.wav"));
        assertTrue(thrown.getMessage().contains("gone.wav"));
    }

    @Test
    void unloadableOpenThrowsEngineException() {
        GdxAudio audio =
                new GdxAudio(
                        new GdxAudio.SoundOpener() {
                            @Override
                            public com.badlogic.gdx.audio.Sound open(String path) {
                                throw new IllegalStateException("decode failed");
                            }
                        });

        EngineException thrown =
                assertThrows(EngineException.class, () -> audio.createSound("bad.wav"));
        assertTrue(thrown.getMessage().contains("bad.wav"));
        assertTrue(thrown.getCause() instanceof IllegalStateException);
    }

    @Test
    void playAndStopSwallowDelegateFailures() {
        FailingGdxSound gdxSound = new FailingGdxSound();
        GdxAudio audio =
                new GdxAudio(
                        new GdxAudio.SoundOpener() {
                            @Override
                            public com.badlogic.gdx.audio.Sound open(String path) {
                                return gdxSound;
                            }
                        });

        Sound sound = audio.createSound("audio/cue.wav");
        sound.play();
        sound.stop();
        assertEquals(2, gdxSound.attempts);
    }

    @Test
    void disposeIsIdempotentAndCallsDelegateOnce() {
        RecordingGdxSound gdxSound = new RecordingGdxSound();
        GdxAudio audio =
                new GdxAudio(
                        new GdxAudio.SoundOpener() {
                            @Override
                            public com.badlogic.gdx.audio.Sound open(String path) {
                                return gdxSound;
                            }
                        });

        Sound sound = audio.createSound("audio/cue.wav");
        sound.dispose();
        sound.dispose();

        assertEquals(java.util.Arrays.asList("dispose"), gdxSound.calls);
    }

    @Test
    void bindsLoopingPlayAndStopFromSharedRegistryWithoutReopening() {
        RecordingGdxMusic nativeMusic = new RecordingGdxMusic();
        final AtomicInteger opens = new AtomicInteger();
        GdxMusics musics =
                new GdxMusics(
                        new GdxMusics.MusicOpener() {
                            @Override
                            public GdxMusics.LoadedMusic open(String path) {
                                opens.incrementAndGet();
                                if ("audio/theme.mp3".equals(path)) {
                                    return GdxMusics.fromGdxMusic(nativeMusic);
                                }
                                return null;
                            }
                        });
        musics.putFromAsync("audio/theme.mp3", musics.openForAsync("audio/theme.mp3"));

        GdxAudio audio = new GdxAudio(musics);
        Music music = audio.createMusicFromLoaded("audio/theme.mp3");
        music.setLooping(true);
        music.play();
        music.stop();
        music.dispose();
        music.dispose();

        assertEquals(1, opens.get());
        assertEquals(
                java.util.Arrays.asList("setLooping:true", "play", "stop"), nativeMusic.calls);
        assertEquals(0, nativeMusic.disposeCount);
        assertTrue(musics.isMusicLoadedForBind("audio/theme.mp3"));
    }

    @Test
    void missingMusicThrowsEngineExceptionWithPath() {
        GdxMusics musics =
                new GdxMusics(
                        new GdxMusics.MusicOpener() {
                            @Override
                            public GdxMusics.LoadedMusic open(String path) {
                                return null;
                            }
                        });
        GdxAudio audio = new GdxAudio(musics);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> audio.createMusicFromLoaded("audio/missing.mp3"));
        assertTrue(thrown.getMessage().contains("audio/missing.mp3"));
    }

    @Test
    void playStopAndSetLoopingSwallowDelegateFailures() {
        FailingGdxMusic nativeMusic = new FailingGdxMusic();
        GdxMusics musics =
                new GdxMusics(
                        new GdxMusics.MusicOpener() {
                            @Override
                            public GdxMusics.LoadedMusic open(String path) {
                                return GdxMusics.fromGdxMusic(nativeMusic);
                            }
                        });
        musics.putFromAsync("audio/theme.mp3", musics.openForAsync("audio/theme.mp3"));
        GdxAudio audio = new GdxAudio(musics);

        Music music = audio.createMusicFromLoaded("audio/theme.mp3");
        music.setLooping(true);
        music.play();
        music.stop();

        assertEquals(3, nativeMusic.attempts);
    }

    @Test
    void bagWiresAudioToTheAssetsMusicRegistry() throws Exception {
        RecordingGdxMusic nativeMusic = new RecordingGdxMusic();
        GdxMusics musics =
                new GdxMusics(
                        new GdxMusics.MusicOpener() {
                            @Override
                            public GdxMusics.LoadedMusic open(String path) {
                                return GdxMusics.fromGdxMusic(nativeMusic);
                            }
                        });
        musics.putFromAsync("audio/theme.mp3", musics.openForAsync("audio/theme.mp3"));
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxAssets assets = new GdxAssets(textures, new GdxMeshes(path -> null), musics);

        Audio audio = GdxEngineServices.audioBoundTo(assets);
        Music music = audio.createMusicFromLoaded("audio/theme.mp3");
        music.play();

        assertEquals(java.util.Arrays.asList("play"), nativeMusic.calls);

        String bagSource =
                new String(
                        Files.readAllBytes(
                                repoRoot()
                                        .resolve(
                                                "runtime/ws-core/src/main/java/io/github/worldsmiths/core/gdx/GdxEngineServices.java")),
                        StandardCharsets.UTF_8);
        assertTrue(
                bagSource.contains("audioBoundTo(assets)"),
                "bag must bind audio to the assets music registry");
        assertFalse(
                bagSource.contains("new GdxAudio()"),
                "bag must not construct audio without the shared registry");
        assertFalse(
                bagSource.contains("new GdxMusics"),
                "bag must not open a second music registry");
    }

    private static Path repoRoot() {
        Path dir = Paths.get("").toAbsolutePath().normalize();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))
                    && Files.isDirectory(dir.resolve("runtime"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "could not locate worldsmiths repo root from " + Paths.get("").toAbsolutePath());
    }

    private static final class RecordingGdxSound implements com.badlogic.gdx.audio.Sound {
        final List<String> calls = new ArrayList<String>();

        @Override
        public long play() {
            calls.add("play");
            return 1L;
        }

        @Override
        public long play(float volume) {
            return play();
        }

        @Override
        public long play(float volume, float pitch, float pan) {
            return play();
        }

        @Override
        public long loop() {
            return 0L;
        }

        @Override
        public long loop(float volume) {
            return 0L;
        }

        @Override
        public long loop(float volume, float pitch, float pan) {
            return 0L;
        }

        @Override
        public void stop() {
            calls.add("stop");
        }

        @Override
        public void stop(long soundId) {
            stop();
        }

        @Override
        public void pause() {}

        @Override
        public void pause(long soundId) {}

        @Override
        public void resume() {}

        @Override
        public void resume(long soundId) {}

        @Override
        public void setLooping(long soundId, boolean looping) {}

        @Override
        public void setPitch(long soundId, float pitch) {}

        @Override
        public void setVolume(long soundId, float volume) {}

        @Override
        public void setPan(long soundId, float pan, float volume) {}

        @Override
        public void dispose() {
            calls.add("dispose");
        }
    }

    private static final class FailingGdxSound implements com.badlogic.gdx.audio.Sound {
        int attempts;

        @Override
        public long play() {
            attempts++;
            throw new IllegalStateException("device busy");
        }

        @Override
        public long play(float volume) {
            return play();
        }

        @Override
        public long play(float volume, float pitch, float pan) {
            return play();
        }

        @Override
        public long loop() {
            return 0L;
        }

        @Override
        public long loop(float volume) {
            return 0L;
        }

        @Override
        public long loop(float volume, float pitch, float pan) {
            return 0L;
        }

        @Override
        public void stop() {
            attempts++;
            throw new IllegalStateException("device busy");
        }

        @Override
        public void stop(long soundId) {
            stop();
        }

        @Override
        public void pause() {}

        @Override
        public void pause(long soundId) {}

        @Override
        public void resume() {}

        @Override
        public void resume(long soundId) {}

        @Override
        public void setLooping(long soundId, boolean looping) {}

        @Override
        public void setPitch(long soundId, float pitch) {}

        @Override
        public void setVolume(long soundId, float volume) {}

        @Override
        public void setPan(long soundId, float pan, float volume) {}

        @Override
        public void dispose() {}
    }

    private static final class RecordingGdxMusic implements com.badlogic.gdx.audio.Music {
        final List<String> calls = new ArrayList<String>();
        int disposeCount;

        @Override
        public void play() {
            calls.add("play");
        }

        @Override
        public void pause() {}

        @Override
        public void stop() {
            calls.add("stop");
        }

        @Override
        public boolean isPlaying() {
            return false;
        }

        @Override
        public void setLooping(boolean isLooping) {
            calls.add("setLooping:" + isLooping);
        }

        @Override
        public boolean isLooping() {
            return false;
        }

        @Override
        public void setVolume(float volume) {}

        @Override
        public float getVolume() {
            return 0f;
        }

        @Override
        public void setPan(float pan, float volume) {}

        @Override
        public void setPosition(float position) {}

        @Override
        public float getPosition() {
            return 0f;
        }

        @Override
        public void dispose() {
            disposeCount++;
        }

        @Override
        public void setOnCompletionListener(OnCompletionListener listener) {}
    }

    private static final class FailingGdxMusic implements com.badlogic.gdx.audio.Music {
        int attempts;

        @Override
        public void play() {
            attempts++;
            throw new IllegalStateException("device busy");
        }

        @Override
        public void pause() {}

        @Override
        public void stop() {
            attempts++;
            throw new IllegalStateException("device busy");
        }

        @Override
        public boolean isPlaying() {
            return false;
        }

        @Override
        public void setLooping(boolean isLooping) {
            attempts++;
            throw new IllegalStateException("device busy");
        }

        @Override
        public boolean isLooping() {
            return false;
        }

        @Override
        public void setVolume(float volume) {}

        @Override
        public float getVolume() {
            return 0f;
        }

        @Override
        public void setPan(float pan, float volume) {}

        @Override
        public void setPosition(float position) {}

        @Override
        public float getPosition() {
            return 0f;
        }

        @Override
        public void dispose() {}

        @Override
        public void setOnCompletionListener(OnCompletionListener listener) {}
    }
}
