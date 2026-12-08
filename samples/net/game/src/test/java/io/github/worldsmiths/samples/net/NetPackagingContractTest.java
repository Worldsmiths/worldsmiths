package io.github.worldsmiths.samples.net;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Packaging contract for the net sample: required assets, desktop/web/android targets, Android
 * INTERNET opt-in, and web play honesty (listen-server backlog 12c).
 */
class NetPackagingContractTest {

    @Test
    void netAssetsAndTargetsDeclaredForDesktopWebAndAndroid() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path assets = sampleRoot.resolve("assets");

        assertTrue(
                Files.isRegularFile(assets.resolve("i18n/strings.csv")),
                "missing packaged i18n CSV");
        assertTrue(
                Files.isRegularFile(assets.resolve("fonts/hud.fnt")),
                "missing packaged hud.fnt");
        assertTrue(
                Files.isRegularFile(assets.resolve("ws-ship-marker.txt")),
                "missing packaged ship marker");

        Path settings = sampleRoot.resolve("settings.gradle.kts");
        assertTrue(Files.isRegularFile(settings), "missing " + settings);
        String settingsText = new String(Files.readAllBytes(settings), StandardCharsets.UTF_8);
        assertTrue(settingsText.contains("desktop"), "settings must declare desktop target:\n" + settingsText);
        assertTrue(settingsText.contains("web"), "settings must declare web target:\n" + settingsText);
        assertTrue(settingsText.contains("android"), "settings must declare android target:\n" + settingsText);
        assertTrue(
                settingsText.contains("internet.set(true)"),
                "Android LAN sample must opt into INTERNET:\n" + settingsText);

        Path readme = sampleRoot.resolve("README.md");
        assertTrue(Files.isRegularFile(readme), "missing " + readme);
        String readmeText = new String(Files.readAllBytes(readme), StandardCharsets.UTF_8);
        assertTrue(
                readmeText.contains("12c"),
                "README must note web join/listen backlog 12c:\n" + readmeText);

        for (String target : new String[] {"desktop", "web", "android"}) {
            Path genScript =
                    sampleRoot.resolve(".worldsmiths").resolve("gen").resolve(target).resolve("build.gradle.kts");
            if (Files.isRegularFile(genScript)) {
                String gen = new String(Files.readAllBytes(genScript), StandardCharsets.UTF_8);
                assertTrue(
                        gen.contains("assetsDir"),
                        target + " generated script must wire assetsDir:\n" + gen);
            }
        }
    }
}