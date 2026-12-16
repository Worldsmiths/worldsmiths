package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * AC5 / AC6 / V5 / V6: platform text matrix documents Android OSK show/hide and web/desktop OSK
 * N/A (canvas-focus chars, no soft-keyboard claim).
 */
class InputTextGuideContractTest {

    @Test
    void inputGuideDocumentsAndroidOskAndWebOskNa() throws IOException {
        String input = read(repoRoot(), "docs/guide/input.md");

        assertTrue(
                input.contains("OSK N/A"),
                "input.md platform text matrix must document OSK N/A for web/desktop");
        assertTrue(
                input.toLowerCase().contains("canvas") && input.toLowerCase().contains("focus"),
                "input.md must state web chars require canvas keyboard focus");
        assertTrue(
                input.contains("requestTextFocus") && input.contains("releaseTextFocus"),
                "input.md must document Android OSK show/hide on text focus");
        assertTrue(
                input.contains("SOFT_INPUT_STATE_ALWAYS_HIDDEN")
                        || input.contains("ALWAYS_HIDDEN"),
                "input.md should note launcher no longer forces ALWAYS_HIDDEN");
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
