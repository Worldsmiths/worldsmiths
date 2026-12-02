package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * AC7 / V7 gate: lifecycle (+ draw2d / quick-start) document dispose-once, dispose-after-pause,
 * throw+finally, pagehide/bfcache, flush-on-pause; Breaking (05j / migrate); guides and samples no
 * longer teach author bag {@code draw2d().dispose()}.
 */
class HostDisposeGuideContractTest {

    @Test
    void lifecycleAndDraw2dGuidesDocumentHostDisposeOwnershipAndBreakingMigrate()
            throws IOException {
        Path root = repoRoot();
        String lifecycle = read(root, "docs/guide/lifecycle.md");
        String draw2d = read(root, "docs/guide/draw2d.md");
        String quickStart = read(root, "docs/guide/quick-start.md");

        String lifeLower = lifecycle.toLowerCase();
        assertTrue(
                lifeLower.contains("at most once")
                        || lifeLower.contains("dispose once")
                        || lifeLower.contains("dispose-once")
                        || (lifeLower.contains("second") && lifeLower.contains("no-op")),
                "lifecycle.md should document dispose-once / second dispose no-op");
        assertTrue(
                lifeLower.contains("dispose-after-pause")
                        || lifeLower.contains("pause then dispose")
                        || (lifeLower.contains("pause")
                                && lifeLower.contains("dispose")
                                && lifeLower.contains("does not re-fire")),
                "lifecycle.md should document dispose-after-pause");
        assertTrue(
                lifeLower.contains("throw") && lifeLower.contains("finally"),
                "lifecycle.md should document throw + finally teardown");
        assertTrue(
                lifeLower.contains("pagehide") && lifeLower.contains("bfcache"),
                "lifecycle.md should document pagehide / bfcache asymmetry");
        assertTrue(
                lifeLower.contains("flush") && lifeLower.contains("pause"),
                "lifecycle.md should keep flush seated on pause");

        assertTrue(
                lifecycle.contains("Breaking (05j / migrate)")
                        || lifecycle.contains("**Breaking (05j / migrate):**")
                        || draw2d.contains("Breaking (05j / migrate)")
                        || draw2d.contains("**Breaking (05j / migrate):**"),
                "guides should include Breaking (05j / migrate) callout");

        assertTrue(
                draw2d.toLowerCase().contains("host")
                        && (draw2d.toLowerCase().contains("bag")
                                || draw2d.toLowerCase().contains("bag-owned"))
                        && draw2d.toLowerCase().contains("dispose"),
                "draw2d.md should teach host/bag Draw2D ownership");
        assertTrue(
                quickStart.toLowerCase().contains("host frees")
                        || quickStart.toLowerCase().contains("author-owned"),
                "quick-start.md should teach author-owned dispose / host frees bag Draw2D");

        // API / prose must not claim unqualified leaf-idempotent for bag Draw2D dispose.
        assertFalse(
                draw2d.contains("leaf-idempotent)"),
                "draw2d.md must not claim unqualified leaf-idempotent for bag Draw2D dispose");
        assertTrue(
                draw2d.toLowerCase().contains("gdx")
                        && (draw2d.toLowerCase().contains("leaf-safe")
                                || draw2d.toLowerCase().contains("leaf-idempotent")),
                "draw2d.md should scope leftover author dispose safety to GDX");
        assertTrue(
                draw2d.toLowerCase().contains("fake")
                        && (draw2d.contains("DISPOSE")
                                || draw2d.toLowerCase().contains("multiple")),
                "draw2d.md should note Fake may record multiple DISPOSE");

        assertFalse(
                teachesAuthorBagDraw2dDispose(lifecycle)
                        || teachesAuthorBagDraw2dDispose(draw2d)
                        || teachesAuthorBagDraw2dDispose(quickStart),
                "guides must not teach authors to call bag draw2d().dispose()");

        assertFalse(
                sampleJavaTeachesBagDraw2dDispose(root),
                "samples must not call services.draw2d().dispose() / bag draw2d().dispose()");
    }

    /** True when markdown still instructs authors to dispose the bag Draw2D themselves. */
    private static boolean teachesAuthorBagDraw2dDispose(String markdown) {
        String lower = markdown.toLowerCase();
        // Ownership teaching that says "do not call" is allowed.
        if (lower.contains("do **not** call")
                || lower.contains("do not call")
                || lower.contains("stop calling")
                || lower.contains("authors stop calling")
                || lower.contains("must not")
                || lower.contains("do not dispose the bag")) {
            return false;
        }
        return lower.contains("draw2d().dispose()")
                || lower.contains("services.draw2d().dispose()");
    }

    private static boolean sampleJavaTeachesBagDraw2dDispose(Path root) throws IOException {
        Path samples = root.resolve("samples");
        if (!Files.isDirectory(samples)) {
            return false;
        }
        try (Stream<Path> walk = Files.walk(samples)) {
            return walk.filter(p -> p.toString().endsWith(".java"))
                    .anyMatch(
                            p -> {
                                try {
                                    String src = new String(
                                            Files.readAllBytes(p), StandardCharsets.UTF_8);
                                    return src.contains("draw2d().dispose()")
                                            || src.contains("services.draw2d().dispose()");
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                            });
        }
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
