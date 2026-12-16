package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * TextField-capable apps need the soft keyboard when {@code requestTextFocus} fires. The generated
 * launcher must not unconditionally force {@code SOFT_INPUT_STATE_ALWAYS_HIDDEN}.
 */
class GenerateAndroidLauncherSoftInputTest {

    @Test
    void generatedLauncherDoesNotForceSoftInputAlwaysHidden() throws IOException {
        String source =
                Files.readString(
                        engineRoot()
                                .resolve(
                                        "gradle-plugin/src/main/java/io/github/worldsmiths/gradle/GenerateAndroidLauncherActivity.java"),
                        StandardCharsets.UTF_8);

        assertFalse(
                source.contains("SOFT_INPUT_STATE_ALWAYS_HIDDEN"),
                "Launcher must not unconditionally hide the soft keyboard for TextField apps\n"
                        + source);
    }

    private static Path engineRoot() {
        String configured = System.getProperty("ws.engineRoot");
        if (configured != null && !configured.isEmpty()) {
            return Path.of(configured);
        }
        return Path.of("..").toAbsolutePath().normalize();
    }
}
