package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * AC6 / V7 gate: guides document async Music bind, do not keep MUSIC stub wording, and point engine
 * mute at backlog 07b rather than bare ticket 07.
 */
class MusicGuideHonestyContractTest {

    /** "ticket 07" that is not the backlog id 07b (bold markers allowed around 07). */
    private static final Pattern BARE_TICKET_07 =
            Pattern.compile("ticket\\s+\\*{0,2}07(?!b)", Pattern.CASE_INSENSITIVE);

    @Test
    void guidesDocumentAsyncMusicBindAndPointMuteAtBacklog07b() throws IOException {
        Path root = repoRoot();
        String audio = read(root, "docs/guide/audio.md");
        String lifecycle = read(root, "docs/guide/lifecycle.md");
        String guides = readGuideMarkdown(root).toLowerCase();

        assertTrue(
                audio.contains("request")
                        && audio.contains("MUSIC")
                        && audio.contains("createMusicFromLoaded"),
                "audio.md should document async bind (request / MUSIC / createMusicFromLoaded)");

        assertFalse(
                guides.contains("music out of scope"),
                "guides must not say Music out of scope");
        assertFalse(
                guides.contains("unsupported asset kind"),
                "guides must not describe MUSIC with Unsupported asset kind stub wording");

        assertTrue(
                muteLineNamesBacklog07b(audio),
                "audio.md should point engine mute at backlog 07b");
        assertTrue(
                muteLineNamesBacklog07b(lifecycle),
                "lifecycle.md should point engine mute at backlog 07b");
        assertFalse(
                muteLineNamesBareTicket07(audio),
                "audio.md must not point mute at bare ticket 07");
        assertFalse(
                muteLineNamesBareTicket07(lifecycle),
                "lifecycle.md must not point mute at bare ticket 07");
    }

    /** True when some mute line also names backlog 07b. */
    private static boolean muteLineNamesBacklog07b(String markdown) {
        for (String line : markdown.split("\n")) {
            if (line.toLowerCase().contains("mute") && line.contains("07b")) {
                return true;
            }
        }
        return false;
    }

    /** True when a mute line names ticket 07 without the backlog id 07b. */
    private static boolean muteLineNamesBareTicket07(String markdown) {
        for (String line : markdown.split("\n")) {
            if (!line.toLowerCase().contains("mute")) {
                continue;
            }
            if (BARE_TICKET_07.matcher(line).find()) {
                return true;
            }
        }
        return false;
    }

    private static String readGuideMarkdown(Path root) throws IOException {
        Path guide = root.resolve("docs/guide");
        StringBuilder builder = new StringBuilder();
        try (Stream<Path> walk = Files.walk(guide)) {
            walk.filter(path -> path.toString().endsWith(".md"))
                    .forEach(
                            path -> {
                                try {
                                    builder.append(
                                            new String(
                                                    Files.readAllBytes(path),
                                                    StandardCharsets.UTF_8));
                                    builder.append('\n');
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                            });
        }
        return builder.toString();
    }

    private static String read(Path root, String relative) throws IOException {
        return new String(Files.readAllBytes(root.resolve(relative)), StandardCharsets.UTF_8);
    }

    private static Path repoRoot() {
        Path dir = Paths.get("").toAbsolutePath().normalize();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))
                    && Files.isDirectory(dir.resolve("docs"))
                    && Files.isDirectory(dir.resolve("runtime"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "could not locate worldsmiths repo root from " + Paths.get("").toAbsolutePath());
    }
}
