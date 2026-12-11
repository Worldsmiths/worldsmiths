package io.github.worldsmiths.samples.particlesscene;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Packaging contract: ships scene JSON + spark texture and declares desktop / web / android targets
 * for assetsDir wiring.
 */
class ParticlesScenePackagingContractTest {

    private static final String SCENE_RELATIVE = "scenes/particles-scene.json";
    private static final String TEXTURE_RELATIVE = "textures/spark.png";

    @Test
    void sceneJsonAndSparkTextureArePackagedForTargets() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path scene = sampleRoot.resolve("assets").resolve(SCENE_RELATIVE);
        Path texture = sampleRoot.resolve("assets").resolve(TEXTURE_RELATIVE);

        assertTrue(Files.isRegularFile(scene), "missing packaged scene " + scene);
        String sceneText = new String(Files.readAllBytes(scene), StandardCharsets.UTF_8);
        assertTrue(sceneText.contains("\"schemaVersion\""), "scene must declare schemaVersion");
        assertTrue(sceneText.contains("\"Emitter2D\""), "scene must declare Emitter2D");
        assertTrue(sceneText.contains("\"Emitter3D\""), "scene must declare Emitter3D");
        assertTrue(sceneText.contains("\"Transform2D\""), "scene must declare Transform2D");
        assertTrue(sceneText.contains("\"Transform3D\""), "scene must declare Transform3D");
        assertTrue(sceneText.contains(TEXTURE_RELATIVE), "scene must reference spark texture");

        assertTrue(Files.isRegularFile(texture), "missing packaged texture " + texture);

        Path settings = sampleRoot.resolve("settings.gradle.kts");
        assertTrue(Files.isRegularFile(settings), "missing " + settings);
        String settingsText = new String(Files.readAllBytes(settings), StandardCharsets.UTF_8);
        assertTrue(
                settingsText.contains("desktop"),
                "settings must declare desktop target:\n" + settingsText);
        assertTrue(
                settingsText.contains("web"), "settings must declare web target:\n" + settingsText);
        assertTrue(
                settingsText.contains("android"),
                "settings must declare android target:\n" + settingsText);

        for (String target : new String[] {"desktop", "web", "android"}) {
            Path genScript =
                    sampleRoot
                            .resolve(".worldsmiths")
                            .resolve("gen")
                            .resolve(target)
                            .resolve("build.gradle.kts");
            if (Files.isRegularFile(genScript)) {
                String gen = new String(Files.readAllBytes(genScript), StandardCharsets.UTF_8);
                assertTrue(
                        gen.contains("assetsDir"),
                        target + " generated script must wire assetsDir:\n" + gen);
            }
        }
    }
}
