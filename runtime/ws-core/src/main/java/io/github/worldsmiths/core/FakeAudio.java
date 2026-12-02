package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recording {@link Audio} for headless tests. Seed one-shot paths with {@link #putSound}. Streaming
 * music binds only after {@link FakeAssets#putMusic}, a MUSIC {@code request}, and a pump to
 * COMPLETE. Assert command kinds
 * ({@code CREATE_SOUND}, {@code PLAY}, {@code STOP}, {@code DISPOSE}, {@code CREATE_MUSIC},
 * {@code SET_LOOPING}, {@code PLAY_MUSIC}, {@code STOP_MUSIC}, {@code DISPOSE_MUSIC}) without a
 * display or audio device.
 */
public final class FakeAudio implements Audio {
    private final FakeAssets assets;
    private final Set<String> available = new HashSet<String>();
    private final List<Command> commands = new ArrayList<Command>();

    /** Standalone fake. Music bind fails closed until wired to {@link FakeAssets}. */
    public FakeAudio() {
        this(null);
    }

    /** When wired to {@link FakeAssets}, bind consults the music registry after MUSIC COMPLETE. */
    public FakeAudio(FakeAssets assets) {
        this.assets = assets;
    }

    /** Marks an internal path as loadable for later {@link #createSound} calls. */
    public void putSound(String internalPath) {
        available.add(internalPath);
    }

    @Override
    public Sound createSound(String internalPath) {
        if (!available.contains(internalPath)) {
            throw new EngineException("Missing or unloadable sound: " + internalPath);
        }
        commands.add(Command.createSound(internalPath));
        return new FakeSound(internalPath);
    }

    @Override
    public Music createMusicFromLoaded(String internalPath) {
        if (assets == null || !assets.isMusicLoaded(internalPath)) {
            throw new EngineException("Cannot bind music before load COMPLETE: " + internalPath);
        }
        commands.add(Command.createMusic(internalPath));
        return new FakeMusic(internalPath);
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    private final class FakeSound implements Sound {
        private final String path;
        private boolean disposed;

        FakeSound(String path) {
            this.path = path;
        }

        @Override
        public void play() {
            commands.add(Command.play(path));
        }

        @Override
        public void stop() {
            commands.add(Command.stop(path));
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            commands.add(Command.dispose(path));
        }
    }

    private final class FakeMusic implements Music {
        private final String path;
        private boolean disposed;

        FakeMusic(String path) {
            this.path = path;
        }

        @Override
        public void setLooping(boolean looping) {
            commands.add(Command.setLooping(path, looping));
        }

        @Override
        public void play() {
            commands.add(Command.playMusic(path));
        }

        @Override
        public void stop() {
            commands.add(Command.stopMusic(path));
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            commands.add(Command.disposeMusic(path));
        }
    }

    /** One recorded Audio / Sound / Music call. */
    public static final class Command {
        public enum Kind {
            CREATE_SOUND,
            PLAY,
            STOP,
            DISPOSE,
            CREATE_MUSIC,
            SET_LOOPING,
            PLAY_MUSIC,
            STOP_MUSIC,
            DISPOSE_MUSIC
        }

        public final Kind kind;
        /** Internal path for create / play / stop / dispose / setLooping. */
        public final String path;
        /** Loop flag for {@link Kind#SET_LOOPING}; {@code false} on other kinds. */
        public final boolean looping;

        private Command(Kind kind, String path) {
            this(kind, path, false);
        }

        private Command(Kind kind, String path, boolean looping) {
            this.kind = kind;
            this.path = path;
            this.looping = looping;
        }

        static Command createSound(String path) {
            return new Command(Kind.CREATE_SOUND, path);
        }

        static Command createMusic(String path) {
            return new Command(Kind.CREATE_MUSIC, path);
        }

        static Command setLooping(String path, boolean looping) {
            return new Command(Kind.SET_LOOPING, path, looping);
        }

        static Command playMusic(String path) {
            return new Command(Kind.PLAY_MUSIC, path);
        }

        static Command stopMusic(String path) {
            return new Command(Kind.STOP_MUSIC, path);
        }

        static Command disposeMusic(String path) {
            return new Command(Kind.DISPOSE_MUSIC, path);
        }

        static Command play(String path) {
            return new Command(Kind.PLAY, path);
        }

        static Command stop(String path) {
            return new Command(Kind.STOP, path);
        }

        static Command dispose(String path) {
            return new Command(Kind.DISPOSE, path);
        }
    }
}
