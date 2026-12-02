package io.github.worldsmiths.samples.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeAudio;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.LoadState;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless music path: the test pumps Assets, then the game may bind. A sync-only create cannot
 * pass, because update-before-pump must not record CREATE_MUSIC.
 */
class MusicGameTest {

    @Test
    void pumpThenUpdateBindsLoopsAndPlaysButUpdateBeforePumpDoesNot() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic(MusicGame.THEME_PATH);

        MusicGame game = new MusicGame();
        game.create(services);

        assertNotNull(game.themeHandle(), "expected a MUSIC request handle");
        assertEquals(LoadState.QUEUED, game.themeHandle().state());

        game.update(0f);
        assertFalse(
                containsKind(services.audio().commands(), FakeAudio.Command.Kind.CREATE_MUSIC),
                "bind must wait until the test pumps Assets");

        services.assets().pump();
        game.update(0f);

        List<FakeAudio.Command> commands = services.audio().commands();
        int create = indexOf(commands, FakeAudio.Command.Kind.CREATE_MUSIC);
        int looping = indexOf(commands, FakeAudio.Command.Kind.SET_LOOPING);
        int play = indexOf(commands, FakeAudio.Command.Kind.PLAY_MUSIC);
        assertTrue(create >= 0, "expected CREATE_MUSIC after pump, got " + kinds(commands));
        assertTrue(looping > create, "SET_LOOPING must follow CREATE_MUSIC, got " + kinds(commands));
        assertTrue(play > looping, "PLAY_MUSIC must follow SET_LOOPING, got " + kinds(commands));
        assertEquals(MusicGame.THEME_PATH, commands.get(create).path);
        assertTrue(commands.get(looping).looping, "sample BGM must setLooping(true)");
        assertEquals(MusicGame.THEME_PATH, commands.get(play).path);
    }

    @Test
    void stopKeyAfterPlayRecordsStopMusic() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic(MusicGame.THEME_PATH);
        MusicGame game = new MusicGame();
        game.create(services);
        services.assets().pump();
        game.update(0f);

        assertFalse(
                containsKind(services.audio().commands(), FakeAudio.Command.Kind.STOP_MUSIC),
                "music keeps playing until the stop key");

        services.input().setKeyDown(Key.S, true);
        game.update(0f);

        List<FakeAudio.Command> commands = services.audio().commands();
        int play = indexOf(commands, FakeAudio.Command.Kind.PLAY_MUSIC);
        int stop = indexOf(commands, FakeAudio.Command.Kind.STOP_MUSIC);
        assertTrue(play >= 0, "expected PLAY_MUSIC before stop, got " + kinds(commands));
        assertTrue(stop > play, "STOP_MUSIC must follow PLAY_MUSIC, got " + kinds(commands));
        assertEquals(MusicGame.THEME_PATH, commands.get(stop).path);
    }

    @Test
    void disposeAfterPlayStopsThenDisposesMusic() {
        FakeEngineServices services = new FakeEngineServices();
        services.assets().putMusic(MusicGame.THEME_PATH);
        MusicGame game = new MusicGame();
        game.create(services);
        services.assets().pump();
        game.update(0f);

        game.dispose();

        List<FakeAudio.Command> commands = services.audio().commands();
        int play = indexOf(commands, FakeAudio.Command.Kind.PLAY_MUSIC);
        int stop = indexOf(commands, FakeAudio.Command.Kind.STOP_MUSIC);
        int dispose = indexOf(commands, FakeAudio.Command.Kind.DISPOSE_MUSIC);
        assertTrue(play >= 0, "expected PLAY_MUSIC before dispose, got " + kinds(commands));
        assertTrue(
                stop > play, "dispose must stop music before releasing it, got " + kinds(commands));
        assertTrue(
                dispose > stop,
                "DISPOSE_MUSIC must follow STOP_MUSIC on dispose, got " + kinds(commands));
        assertEquals(MusicGame.THEME_PATH, commands.get(stop).path);
        assertEquals(MusicGame.THEME_PATH, commands.get(dispose).path);
    }

    private static boolean containsKind(List<FakeAudio.Command> commands, FakeAudio.Command.Kind kind) {
        return indexOf(commands, kind) >= 0;
    }

    private static int indexOf(List<FakeAudio.Command> commands, FakeAudio.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static String kinds(List<FakeAudio.Command> commands) {
        StringBuilder builder = new StringBuilder();
        for (FakeAudio.Command command : commands) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(command.kind);
        }
        return builder.toString();
    }
}
