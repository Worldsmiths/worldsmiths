package io.github.worldsmiths.samples.music;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Packaging contract: the sample ships a real short {@code audio/theme.mp3} under assetsDir and
 * declares a desktop target so the engine plugin packages it.
 */
class ThemePackagingContractTest {

    /** A header-only placeholder is not enough for desktop ear checks (M1–M3). */
    private static final long MIN_THEME_BYTES = 4096L;

    @Test
    void themeMp3IsPackagedForDesktop() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path theme = sampleRoot.resolve("assets").resolve(MusicGame.THEME_PATH);

        assertTrue(Files.isRegularFile(theme), "missing packaged asset " + theme);
        long size = Files.size(theme);
        assertTrue(
                size >= MIN_THEME_BYTES,
                "theme.mp3 must be a short playable track (>= " + MIN_THEME_BYTES + " B), was " + size);

        byte[] head = Files.readAllBytes(theme);
        assertTrue(looksLikeMp3(head), "theme.mp3 must be an ID3 or MPEG frame, not a text stub");

        Path settings = sampleRoot.resolve("settings.gradle.kts");
        assertTrue(Files.isRegularFile(settings), "missing " + settings);
        String settingsText = new String(Files.readAllBytes(settings), StandardCharsets.UTF_8);
        assertTrue(settingsText.contains("desktop"), "settings must declare desktop target:\n" + settingsText);
        assertTrue(settingsText.contains("web"), "settings must declare web target:\n" + settingsText);
        assertTrue(settingsText.contains("android"), "settings must declare android target:\n" + settingsText);

        for (String target : new String[] {"desktop", "web", "android"}) {
            Path genScript =
                    sampleRoot.resolve(".worldsmiths").resolve("gen").resolve(target).resolve("build.gradle.kts");
            if (Files.isRegularFile(genScript)) {
                String gen = new String(Files.readAllBytes(genScript), StandardCharsets.UTF_8);
                assertTrue(gen.contains("assetsDir"), target + " generated script must wire assetsDir:\n" + gen);
            }
        }
    }

    private static boolean looksLikeMp3(byte[] bytes) {
        if (bytes.length >= 3 && bytes[0] == 'I' && bytes[1] == 'D' && bytes[2] == '3') {
            return true;
        }
        int limit = Math.min(bytes.length - 1, 4096);
        for (int i = 0; i < limit; i++) {
            int b0 = bytes[i] & 0xFF;
            int b1 = bytes[i + 1] & 0xFF;
            if (b0 == 0xFF && (b1 & 0xE0) == 0xE0) {
                return true;
            }
        }
        return false;
    }
}
