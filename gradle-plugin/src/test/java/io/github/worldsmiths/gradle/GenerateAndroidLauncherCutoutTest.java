package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Generated Activity must copy {@code AndroidConfig} cutout mode onto libGDX. When the flag is
 * off, the host reports zero cutout insets; the launcher must not hardcode the field on.
 */
class GenerateAndroidLauncherCutoutTest {

    @Test
    void generatedLauncherMapsRenderUnderCutoutFromConfig() throws IOException {
        String source =
                Files.readString(
                        engineRoot()
                                .resolve(
                                        "gradle-plugin/src/main/java/io/github/worldsmiths/gradle/GenerateAndroidLauncherActivity.java"),
                        StandardCharsets.UTF_8);

        assertTrue(
                source.contains("gdxConfig.renderUnderCutout = config.isRenderUnderCutout();"),
                source);
        assertFalse(
                source.contains("gdxConfig.renderUnderCutout = true"),
                "cutout off must stay off so the host reports zero insets");
    }

    private static Path engineRoot() {
        String configured = System.getProperty("ws.engineRoot");
        if (configured != null && !configured.isEmpty()) {
            return Path.of(configured);
        }
        return Path.of("..").toAbsolutePath().normalize();
    }
}
