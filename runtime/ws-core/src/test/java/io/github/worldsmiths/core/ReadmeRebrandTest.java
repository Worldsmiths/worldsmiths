package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class ReadmeRebrandTest {

    @Test
    void firstSentenceDescribesA2DAnd3DEngine() throws IOException {
        Path readme = repoRoot().resolve("README.md");
        String text = new String(Files.readAllBytes(readme), StandardCharsets.UTF_8);
        String first = firstProseSentence(text);
        String lower = first.toLowerCase();
        assertTrue(lower.contains("2d"), "README first sentence must name 2D: " + first);
        assertTrue(lower.contains("3d"), "README first sentence must name 3D: " + first);
    }

    private static String firstProseSentence(String text) {
        String[] lines = text.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int period = line.indexOf(". ");
            if (period < 0) {
                period = line.endsWith(".") ? line.length() - 1 : -1;
            }
            return period < 0 ? line : line.substring(0, period + 1);
        }
        throw new AssertionError("README has no prose sentence");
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
}
