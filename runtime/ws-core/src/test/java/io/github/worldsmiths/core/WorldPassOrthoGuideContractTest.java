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
 * AC6 / V6 gate: particles + viewport + draw2d (+ services) document WORLD=logical /
 * OVERLAY=display coupling, Breaking migrate, no engine Draw2D auto-ortho over-claim, no leftover
 * 05h / world-pass follow-up stub; checklist lists M1–M3 (+ emitters).
 */
class WorldPassOrthoGuideContractTest {

    @Test
    void guidesDocumentWorldPassOrthoCouplingAndBreakingMigrate() throws IOException {
        Path root = repoRoot();
        String viewport = read(root, "docs/guide/viewport.md");
        String particles = read(root, "docs/guide/particles.md");
        String draw2d = read(root, "docs/guide/draw2d.md");
        String services = read(root, "docs/guide/services.md");
        String checklist = read(root, "docs/guide/viewport-human-at-checklist.md");

        assertTrue(
                particles.toLowerCase().contains("world")
                        && particles.toLowerCase().contains("logical")
                        && particles.toLowerCase().contains("overlay")
                        && (particles.toLowerCase().contains("display")
                                || particles.toLowerCase().contains("window")),
                "particles.md should couple WORLD=logical / OVERLAY=display (or window)");
        assertTrue(
                viewport.toLowerCase().contains("world")
                        && viewport.toLowerCase().contains("logical")
                        && viewport.toLowerCase().contains("overlay")
                        && (viewport.toLowerCase().contains("display")
                                || viewport.toLowerCase().contains("window")),
                "viewport.md should couple WORLD particles = logical / OVERLAY = display");
        assertTrue(
                draw2d.toLowerCase().contains("logical")
                        && draw2d.toLowerCase().contains("overlay")
                        && (draw2d.toLowerCase().contains("graphics")
                                || draw2d.toLowerCase().contains("display")
                                || draw2d.toLowerCase().contains("window")),
                "draw2d.md should teach world logical / overlay display ortho");

        assertTrue(
                particles.contains("Breaking (05h / migrate)")
                        || particles.contains("**Breaking (05h / migrate):**")
                        || viewport.contains("Breaking (05h / migrate)")
                        || viewport.contains("**Breaking (05h / migrate):**")
                        || draw2d.contains("Breaking (05h / migrate)")
                        || draw2d.contains("**Breaking (05h / migrate):**"),
                "guides should include Breaking (05h / migrate) callout");

        assertTrue(
                draw2d.contains("does **not** auto-set ortho")
                        || draw2d.toLowerCase().contains("does not auto-set ortho"),
                "draw2d.md must state Draw2D does not auto-set ortho");
        assertFalse(
                claimsEngineDraw2DAutoOrtho(services),
                "services.md must not claim engine Draw2D auto-ortho");
        assertFalse(
                claimsEngineDraw2DAutoOrtho(particles),
                "particles.md must not claim engine Draw2D auto-ortho");

        assertFalse(
                viewport.contains("Follow-up (not 05g)")
                        || viewport.contains("World particles / author Draw2D auto-ortho under scale modes"),
                "viewport.md must not keep the 05g world-pass / Draw2D auto-ortho follow-up stub");

        assertTrue(
                checklist.contains("M1") && checklist.toUpperCase().contains("WORLD"),
                "checklist should include M1 WORLD sparks under FIT");
        assertTrue(
                checklist.contains("M2") && checklist.toUpperCase().contains("OVERLAY"),
                "checklist should include M2 OVERLAY sparks under FIT");
        assertTrue(
                checklist.contains("M3")
                        && (checklist.toLowerCase().contains("fixed-res")
                                || checklist.toLowerCase().contains("fixed res")
                                || checklist.contains("FIT+fixed")),
                "checklist should include M3 FIT+fixed-res");
        assertTrue(
                checklist.toLowerCase().contains("emitter")
                        || checklist.toLowerCase().contains("emitters")
                        || checklist.toLowerCase().contains("sparks"),
                "checklist should list WORLD/OVERLAY emitters (or sparks) for human AT");
    }

    /** True only for positive over-claims (denials like "does not auto-ortho" are allowed). */
    private static boolean claimsEngineDraw2DAutoOrtho(String markdown) {
        String lower = markdown.toLowerCase();
        if (lower.contains("draw2d auto-ortho") || lower.contains("auto-ortho for draw2d")) {
            return true;
        }
        if (!lower.contains("engine auto-ortho")) {
            return false;
        }
        // Allow explicit denials that mention the phrase while saying the engine does not.
        return !(lower.contains("does not")
                || lower.contains("does **not**")
                || lower.contains("not engine auto-ortho")
                || lower.contains("no engine"));
    }

    private static String read(Path root, String relative) throws IOException {
        return new String(
                Files.readAllBytes(root.resolve(relative)), StandardCharsets.UTF_8);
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
