package io.github.worldsmiths.samples.shell;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Packaging contract for the shell sample: required assets exist and settings declare desktop /
 * web / android so the engine plugin packages {@code assetsDir} on each. Deterministic — does not
 * run TeaVM or APK builds.
 */
class ShellPackagingContractTest {

    @Test
    void shellAssetsAndTargetsDeclaredForDesktopWebAndAndroid() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path assets = sampleRoot.resolve("assets");

        assertTrue(
                Files.isRegularFile(assets.resolve("i18n/strings.csv")),
                "missing packaged i18n CSV");
        assertTrue(
                Files.isRegularFile(assets.resolve("scenes/menu.json")),
                "missing packaged menu scene");
        assertTrue(
                Files.isRegularFile(assets.resolve("scenes/gameplay.json")),
                "missing packaged gameplay scene");
        assertTrue(
                Files.isRegularFile(assets.resolve("fonts/hud.fnt")),
                "missing packaged hud.fnt");
        assertTrue(
                Files.isRegularFile(assets.resolve("ui/menu.json")),
                "missing packaged UI menu document");
        assertTrue(
                Files.isRegularFile(assets.resolve("ui/settings.json")),
                "missing packaged UI Settings document");
        assertTrue(
                Files.isRegularFile(assets.resolve("ui/theme.json")),
                "missing packaged Theme asset");
        assertTrue(
                Files.isRegularFile(assets.resolve("ws-ship-marker.txt")),
                "missing packaged ship marker");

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
                assertTrue(
                        gen.contains("assetsDir"),
                        target + " generated script must wire assetsDir:\n" + gen);
            }
        }
    }

    @Test
    void packagedMenuSceneStaysAWorldSpriteBackdropWithNoWidgets() throws IOException {
        Path sampleRoot = Paths.get("..").toAbsolutePath().normalize();
        Path menuScene = sampleRoot.resolve("assets").resolve("scenes/menu.json");
        assertTrue(Files.isRegularFile(menuScene), "missing packaged menu scene");
        String json = new String(Files.readAllBytes(menuScene), StandardCharsets.UTF_8);

        assertTrue(json.contains("\"type\": \"Transform2D\""), "menu scene must keep Transform2D:\n" + json);
        assertTrue(json.contains("\"type\": \"Sprite\""), "menu scene must keep Sprite:\n" + json);
        assertFalse(json.contains("\"roots\""), "menu scene must not be a UI document (roots):\n" + json);

        String[] widgetTypes =
                new String[] {
                    "Button",
                    "Toggle",
                    "Label",
                    "Slider",
                    "CheckBox",
                    "Dropdown",
                    "Panel",
                    "VBox",
                    "HBox",
                    "Grid",
                    "ModalOverlay",
                    "Image",
                    "ColorRect",
                    "Progress",
                    "ProgressBar",
                    "TextField",
                    "RadioGroup",
                    "Radio",
                    "Scroll",
                    "List",
                    "Tabs",
                    "Spacer"
                };
        for (String widgetType : widgetTypes) {
            assertFalse(
                    json.contains("\"" + widgetType + "\""),
                    "menu scene must not name widget type " + widgetType + ":\n" + json);
        }
    }
}
