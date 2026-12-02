package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * AC7 gate: viewport + services guides document retained ↔ logical coupling, migrate callout,
 * and no leftover 05g out-of-slice stub.
 */
class RetainedDrawerOrthoGuideContractTest {

    @Test
    void viewportAndServicesGuidesDocumentRetainedLogicalCoupling() throws IOException {
        Path root = repoRoot();
        String viewport =
                new String(
                        Files.readAllBytes(root.resolve("docs/guide/viewport.md")),
                        StandardCharsets.UTF_8);
        String services =
                new String(
                        Files.readAllBytes(root.resolve("docs/guide/services.md")),
                        StandardCharsets.UTF_8);

        assertTrue(
                viewport.contains("logicalWidth") && viewport.contains("logicalHeight"),
                "viewport.md should couple retained ortho to logicalWidth/logicalHeight");
        assertTrue(
                viewport.toLowerCase().contains("retained")
                        && viewport.toLowerCase().contains("logical"),
                "viewport.md should state retained ortho uses logical sizes");
        assertTrue(
                services.toLowerCase().contains("retained")
                        && services.toLowerCase().contains("logical"),
                "services.md should state retained ortho uses logical sizes under scale modes");

        assertTrue(
                viewport.contains("Breaking (05g / migrate)")
                        || viewport.contains("**Breaking (05g / migrate):**"),
                "viewport.md should include Breaking (05g / migrate) callout");

        assertFalse(
                viewport.contains("05g out-of-slice")
                        || viewport.contains("Ticket **05g** (host still uses full-window ortho)"),
                "viewport.md must not keep the old 05g out-of-slice / full-window ortho stub");
        assertFalse(
                services.contains("05g out-of-slice")
                        || services.contains("Ticket **05g** (host still uses full-window ortho)"),
                "services.md must not keep the old 05g out-of-slice / full-window ortho stub");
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
