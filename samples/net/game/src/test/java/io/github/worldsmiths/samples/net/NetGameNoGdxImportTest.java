package io.github.worldsmiths.samples.net;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Source gate: net sample game main sources must not import LibGDX, ws-net, or raw sockets. */
class NetGameNoGdxImportTest {

    private static final List<String> BANNED_PREFIXES =
            Arrays.asList("com.badlogic.gdx", "io.github.worldsmiths.net", "java.net");

    private static final Pattern IMPORT_LINE =
            Pattern.compile("^\\s*import\\s+(?:static\\s+)?([\\w.]+)\\s*;", Pattern.MULTILINE);

    private static Path resolveGameMainJava() {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path[] candidates =
                new Path[] {cwd.resolve("src/main/java"), cwd.resolve("../game/src/main/java").normalize()};
        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return candidates[0];
    }

    @Test
    void gameMainSourcesDoNotImportBannedPackages() throws IOException {
        Path mainJava = resolveGameMainJava();
        assertTrue(Files.isDirectory(mainJava), "missing " + mainJava.toAbsolutePath());

        List<String> hits = new ArrayList<String>();
        int scanned = 0;
        try (Stream<Path> files = Files.walk(mainJava)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                scanned += 1;
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                if (hasBannedImport(text)) {
                    hits.add(file.toString());
                }
            }
        }
        assertTrue(scanned >= 1, "scanned only " + scanned + " game sources");
        assertTrue(hits.isEmpty(), "banned import in:\n" + String.join("\n", hits));
    }

    static boolean hasBannedImport(String source) {
        Matcher matcher = IMPORT_LINE.matcher(source);
        while (matcher.find()) {
            String imported = matcher.group(1);
            for (String prefix : BANNED_PREFIXES) {
                if (imported.equals(prefix) || imported.startsWith(prefix + ".")) {
                    return true;
                }
            }
        }
        return false;
    }
}