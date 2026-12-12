package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Mirrors {@code .github/scripts/validate-actions-contract.sh} so root Gradle test runs the
 * public Actions contract on every OS (no bash on PATH required).
 */
class GithubActionsContractTest {

    private static final List<String> SHIP_WORKFLOWS =
            List.of(
                    ".github/workflows/ship-desktop-web.yml",
                    ".github/workflows/ship-android-debug.yml",
                    ".github/workflows/ship-ios-unsigned.yml");

    private static final List<Pattern> FORBIDDEN_SHIP_STEP_PATTERNS =
            List.of(
                    Pattern.compile("(?i)butler\\s+push"),
                    Pattern.compile("(?i)uses:.*butler"),
                    Pattern.compile("(?i)maven.*publish"),
                    Pattern.compile("(?i)publishToMaven"),
                    Pattern.compile("(?i)ossrh"));

    @Test
    void shipWorkflowsExistAndAreWorkflowCallOnly() throws IOException {
        for (String relative : SHIP_WORKFLOWS) {
            String yaml = readEngine(relative);
            assertTrue(yaml.contains("workflow_call:"), relative);
            assertTrue(yaml.contains("project-dir:"), relative);
        }
    }

    @Test
    void shipWorkflowsDoNotButlerPushOrMavenPublish() throws IOException {
        for (String relative : SHIP_WORKFLOWS) {
            assertNoForbiddenShipSteps(relative, readEngine(relative));
        }
    }

    private static void assertNoForbiddenShipSteps(String relative, String yaml) {
        for (String line : yaml.split("\n", -1)) {
            String stripped = line.replaceFirst("#.*", "").trim();
            if (stripped.isEmpty()) {
                continue;
            }
            for (Pattern forbidden : FORBIDDEN_SHIP_STEP_PATTERNS) {
                assertFalse(
                        forbidden.matcher(stripped).find(),
                        relative + " must not Butler-push or Maven-publish, line: " + stripped);
            }
        }
    }

    @Test
    void compositeActionsExistAndUseCompositeRunner() throws IOException {
        Path actionsRoot = engineRoot().resolve(".github/actions");
        assertTrue(Files.isDirectory(actionsRoot), actionsRoot.toString());
        try (Stream<Path> stream = Files.walk(actionsRoot)) {
            List<Path> actionYmls =
                    stream.filter(p -> p.getFileName().toString().equals("action.yml")).toList();
            assertFalse(actionYmls.isEmpty(), "expected composite actions under .github/actions");
            for (Path actionYml : actionYmls) {
                String text = Files.readString(actionYml, StandardCharsets.UTF_8);
                assertTrue(text.contains("using: composite"), actionYml.toString());
                assertTrue(text.contains("runs:"), actionYml.toString());
            }
        }
    }

    @Test
    void assertScriptsReferencedByCompositeActionsExist() throws IOException {
        assertScriptHook(
                ".github/actions/ws-assert-desktop-web-ship/action.yml",
                "ws-assert-desktop-web-archives.sh");
        assertScriptHook(
                ".github/actions/ws-assert-android-apk/action.yml", "ws-assert-android-apk.sh");
        assertScriptHook(
                ".github/actions/ws-assert-ios-robovm/action.yml", "ws-assert-ios-robovm.sh");
    }

    private static void assertScriptHook(String actionRelative, String scriptName) throws IOException {
        String action = readEngine(actionRelative);
        assertTrue(action.contains(scriptName), actionRelative + " must invoke " + scriptName);
        Path script = engineRoot().resolve(".github/scripts").resolve(scriptName);
        assertTrue(Files.isRegularFile(script), "missing " + script);
    }

    private static String readEngine(String relativePath) throws IOException {
        Path file = engineRoot().resolve(relativePath);
        assertTrue(Files.isRegularFile(file), "missing " + file);
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static Path engineRoot() {
        String configured = System.getProperty("ws.engineRoot");
        if (configured != null && !configured.isEmpty()) {
            return Path.of(configured);
        }
        return Path.of("..").toAbsolutePath().normalize();
    }
}