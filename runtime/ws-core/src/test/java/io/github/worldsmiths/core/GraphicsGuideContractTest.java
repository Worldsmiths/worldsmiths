package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** V9 / V13: graphics guide documents web CSS safe-area, honest zeros, and keyboard exclusion. */
class GraphicsGuideContractTest {

    @Test
    void graphicsGuideDocumentsWebCssSafeAreaAndHonestZeros() throws IOException {
        String graphics = read(repoRoot(), "docs/guide/graphics.md");
        String uikit = read(repoRoot(), "docs/guide/uikit.md");

        assertTrue(graphics.contains("viewport-fit=cover"), graphics);
        assertTrue(graphics.contains("env(safe-area-inset-"), graphics);
        assertTrue(
                graphics.toLowerCase().contains("itch") && graphics.toLowerCase().contains("iframe"),
                "graphics.md must document itch iframe zero insets as expected");
        assertTrue(
                graphics.contains("Insets.ZERO") || graphics.contains("`Insets.ZERO`"),
                "graphics.md must keep desktop zeros explicit");
        assertFalse(
                graphics.contains("CSS `safe-area` is not read"),
                "graphics.md must not claim web CSS safe-area is unread");
        assertTrue(
                graphics.toLowerCase().contains("keyboard"),
                "graphics.md must say keyboard occlusion stays off safeInsets");
        assertFalse(
                uikit.contains("Web CSS `safe-area` (web reports zero insets)"),
                "uikit.md must not list web CSS safe-area as out of scope after P2");
        assertFalse(
                uikit.contains("CSS `safe-area` is not read"),
                "uikit.md must not claim web CSS safe-area is unread");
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
