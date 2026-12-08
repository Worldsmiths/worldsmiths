package io.github.worldsmiths.samples.mesh3d;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Packaging contract: ships {@code meshes/demo.gltf} with external albedo images (not GLB-required)
 * and declares desktop / web / android targets for assetsDir wiring.
 */
class DemoGltfPackagingContractTest {

    private static final String SCENE_RELATIVE = "scenes/mesh3d.json";
    private static final String GLTF_RELATIVE = "meshes/demo.gltf";
    private static final String BASECOLOR_RELATIVE = "meshes/demo_basecolor.png";
    private static final String CHECKER_RELATIVE = "meshes/demo_checker.png";

    @Test
    void demoGltfAndExternalImageArePackagedForTargets() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path scene = sampleRoot.resolve("assets").resolve(SCENE_RELATIVE);
        Path gltf = sampleRoot.resolve("assets").resolve(GLTF_RELATIVE);
        Path basecolor = sampleRoot.resolve("assets").resolve(BASECOLOR_RELATIVE);
        Path checker = sampleRoot.resolve("assets").resolve(CHECKER_RELATIVE);

        assertTrue(Files.isRegularFile(scene), "missing packaged scene " + scene);
        String sceneText = new String(Files.readAllBytes(scene), StandardCharsets.UTF_8);
        assertTrue(sceneText.contains("\"MeshInstance3D\""), "scene must declare MeshInstance3D");
        assertTrue(sceneText.contains(GLTF_RELATIVE), "scene must reference demo glTF");

        assertTrue(Files.isRegularFile(gltf), "missing packaged asset " + gltf);
        assertTrue(Files.isRegularFile(basecolor), "missing external albedo map " + basecolor);
        assertTrue(Files.isRegularFile(checker), "missing second albedo map " + checker);

        String gltfText = new String(Files.readAllBytes(gltf), StandardCharsets.UTF_8);
        assertTrue(gltfText.contains("demo_basecolor.png"), "gltf must reference external image");
        assertFalse(gltfText.contains("\"bufferView\"") && gltfText.contains("data:application"),
                "sample should not require embedded GLB; prefer external images");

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
}