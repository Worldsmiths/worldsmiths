package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * P3: production bag auto-binds Input and Clock. bindMeasure stays author-owned. Fake bags are out
 * of this test — unbound Fake TextField focus still throws.
 */
class GdxEngineServicesUiKitBindTest {

    @Test
    void productionBagAutoBindsInputAndClockAndLeavesMeasureAuthorOwned() throws IOException {
        String source =
                read(
                        repoRoot(),
                        "runtime/ws-core/src/main/java/io/github/worldsmiths/core/gdx/GdxEngineServices.java");

        assertTrue(
                source.contains("uiKit.bindInput(input)")
                        || source.contains("kit.bindInput(input)"),
                "production bag must auto-bind Input onto the UiKit");
        assertTrue(
                source.contains("bindClock(clock)"),
                "production bag must auto-bind Clock onto the UiKit");
        assertFalse(
                source.contains("bindMeasure("),
                "production bag must leave bindMeasure author-owned");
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
