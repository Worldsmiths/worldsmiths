package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * After Da-coords: happy-path consumers use bare {@code includeBuild} (no
 * {@code dependencySubstitution}). Plugin Maven module ids stay locked, and
 * root settings keep flat {@code :backends-*} paths with {@code projectDir}
 * under {@code backends/<platform>}.
 */
class ModuleCoordinateContractTest {

    private static final Set<String> SETTLED_GOLDEN_SAMPLES =
            Set.of(
                    "minimal",
                    "snake",
                    "rollball",
                    "relay",
                    "additive",
                    "physics",
                    "shell",
                    "particles",
                    "uikit-text");

    private static final List<String> PROOF_SAMPLES =
            List.of(
                    "animation",
                    "asyncload",
                    "custom-shader",
                    "flow",
                    "i18n",
                    "mesh3d",
                    "music",
                    "net",
                    "particles-scene",
                    "postfx",
                    "save",
                    "sprites");

    @Test
    void pluginMavenIdsMatchEngineModuleCoordinates() {
        assertEquals(
                EngineModuleCoordinates.BACKENDS_DESKTOP_NOTATION, DesktopPlugin.BACKENDS_DESKTOP);
        assertEquals(EngineModuleCoordinates.BACKENDS_WEB_NOTATION, WebPlugin.BACKENDS_WEB);
        assertEquals(
                EngineModuleCoordinates.BACKENDS_ANDROID_NOTATION, AndroidPlugin.BACKENDS_ANDROID);
        assertEquals(EngineModuleCoordinates.BACKENDS_IOS_NOTATION, IosPlugin.BACKENDS_IOS);
        assertEquals(EngineModuleCoordinates.GROUP + ":backends-desktop",
                EngineModuleCoordinates.BACKENDS_DESKTOP);
        assertEquals(EngineModuleCoordinates.GROUP + ":backends-web",
                EngineModuleCoordinates.BACKENDS_WEB);
        assertEquals(EngineModuleCoordinates.GROUP + ":backends-android",
                EngineModuleCoordinates.BACKENDS_ANDROID);
        assertEquals(EngineModuleCoordinates.GROUP + ":backends-ios",
                EngineModuleCoordinates.BACKENDS_IOS);
        assertEquals(EngineModuleCoordinates.GROUP + ":ws-core", EngineModuleCoordinates.WS_CORE);
        assertEquals(EngineModuleCoordinates.GROUP + ":ws-net", EngineModuleCoordinates.WS_NET);
    }

    @Test
    void rootSettingsIncludesWsNetModule() throws IOException {
        String settings = readEngine("settings.gradle.kts");
        assertTrue(settings.contains("include(\"runtime:ws-net\")"), settings);
    }

    @Test
    void rootSettingsUseFlatBackendProjectPaths() throws IOException {
        String settings = readEngine("settings.gradle.kts");
        assertFlatBackendInclude(settings, "desktop");
        assertFlatBackendInclude(settings, "web");
        assertFlatBackendInclude(settings, "android");
        assertFlatBackendInclude(settings, "ios");
        assertFalse(
                settings.contains("include(\"backends:"),
                "expected flat backends-* includes, not nested backends:<platform>:\n" + settings);
        assertFalse(
                settings.contains("project(\":backends:"),
                "expected flat :backends-* project paths, not nested :backends:<platform>:\n"
                        + settings);
    }

    @Test
    void happyPathSamplesUseBareIncludeBuild() throws IOException {
        assertBareIncludeBuild(readEngine("samples/snake/settings.gradle.kts"));
        assertBareIncludeBuild(readEngine("samples/rollball/settings.gradle.kts"));
        assertBareIncludeBuild(readEngine("samples/minimal/settings.gradle.kts"));
        assertBareIncludeBuild(readEngine("samples/relay/settings.gradle.kts"));
        assertBareIncludeBuild(readEngine("samples/postfx/settings.gradle.kts"));
        assertBareIncludeBuild(readEngine("samples/physics/settings.gradle.kts"));
    }

    @Test
    void requiredCiDoesNotRunDeferredIosPackaging() throws IOException {
        String ci = readEngine(".github/workflows/ci.yml");
        assertFalse(ci.contains("  ios-phase0:"), ci);
        assertFalse(ci.contains("  snake-ios:"), ci);
        assertFalse(ci.contains("  rollball-ios:"), ci);
        assertFalse(ci.contains("fixtures/ios-phase0"), ci);
    }

    @Test
    void requiredCiSampleStepsOnlyReferenceSettledGoldens() throws IOException {
        String ci = readEngine(".github/workflows/ci.yml");
        Matcher matcher = Pattern.compile("-p samples/([a-z0-9-]+)").matcher(ci);
        Set<String> seen = new HashSet<>();
        while (matcher.find()) {
            seen.add(matcher.group(1));
        }
        assertFalse(seen.isEmpty(), "expected -p samples/<golden> gates in ci.yml");
        assertTrue(
                SETTLED_GOLDEN_SAMPLES.containsAll(seen),
                "CI referenced non-golden samples: " + seen);
        assertTrue(
                seen.containsAll(SETTLED_GOLDEN_SAMPLES),
                "CI missing golden sample gates: " + SETTLED_GOLDEN_SAMPLES + " vs " + seen);
        for (String proof : PROOF_SAMPLES) {
            assertFalse(
                    ci.contains("samples/" + proof),
                    "proof sample must not appear in required CI: " + proof);
        }
    }

    @Test
    void shipJobsDogfoodShipCompositesAndPublishReusableWorkflows() throws IOException {
        String ci = readEngine(".github/workflows/ci.yml");
        assertTrue(
                Files.isRegularFile(engineRoot().resolve(".github/workflows/ship-desktop-web.yml")),
                "consumers still pin ship-desktop-web.yml");
        assertTrue(
                Files.isRegularFile(engineRoot().resolve(".github/workflows/ship-android-debug.yml")),
                "consumers still pin ship-android-debug.yml");
        assertTrue(ci.contains("golden-ship-desktop-web:"), ci);
        assertTrue(ci.contains("golden-ship-android:"), ci);
        assertTrue(ci.contains("./.github/actions/ws-assert-desktop-web-ship"), ci);
        assertTrue(ci.contains("./.github/actions/ws-assert-android-apk"), ci);
        assertFalse(
                ci.contains("uses: ./.github/workflows/ship-desktop-web.yml"),
                "CI consolidates ship dogfood into composite jobs for runner budget");
        assertFalse(
                ci.contains("uses: ./.github/workflows/ship-android-debug.yml"), ci);
    }

    @Test
    void goldenSummaryAggregatorNeedsRequiredJobs() throws IOException {
        String ci = readEngine(".github/workflows/ci.yml");
        assertTrue(ci.contains("  golden-summary:"), ci);
        List<String> requiredNeeds =
                List.of(
                        "build",
                        "golden-headless",
                        "snake-web",
                        "golden-ship-desktop-web",
                        "golden-ship-android");
        int needsIdx = ci.indexOf("  golden-summary:");
        assertTrue(needsIdx >= 0, "missing golden-summary job");
        String summaryBlock = ci.substring(needsIdx, Math.min(ci.length(), needsIdx + 800));
        for (String job : requiredNeeds) {
            assertTrue(
                    summaryBlock.contains(job),
                    "missing needs entry for " + job + " under golden-summary in ci.yml");
        }
        assertTrue(ci.contains("Fail if any required golden gate failed"), ci);
    }

    @Test
    void requiredCiUsesSingleGoldenHeadlessJobWithinRunnerBudget() throws IOException {
        String ci = readEngine(".github/workflows/ci.yml");
        assertFalse(ci.contains("  golden-additive:"), ci);
        assertFalse(ci.contains("  golden-physics:"), ci);
        assertFalse(ci.contains("  golden-shell:"), ci);
        assertFalse(ci.contains("  golden-particles:"), ci);
        assertTrue(ci.contains("  golden-headless:"), ci);
        int jobsMarker = ci.indexOf("jobs:");
        assertTrue(jobsMarker >= 0, "missing jobs: section in ci.yml");
        String jobsSection = ci.substring(jobsMarker);
        Matcher jobMatcher = Pattern.compile("^  ([a-z0-9-]+):\\s*$", Pattern.MULTILINE).matcher(jobsSection);
        List<String> jobs = new ArrayList<>();
        while (jobMatcher.find()) {
            jobs.add(jobMatcher.group(1));
        }
        assertEquals(
                6,
                jobs.size(),
                "expected six top-level PR jobs (build + 4 gates + summary), got: " + jobs);
        assertEquals(
                8,
                3 + (jobs.size() - 1),
                "peak runners = build matrix×3 + non-matrix jobs (excl. build) = 8");
    }

    @Test
    void snakeOptsInAndroidTargetWithGoogleMaven() throws IOException {
        String snake = readEngine("samples/snake/settings.gradle.kts");
        assertTrue(snake.contains("google()"), snake);
        assertTrue(snake.contains("android {"), snake);
    }

    @Test
    void rollballOptsInAndroidTargetWithGoogleMaven() throws IOException {
        String rollball = readEngine("samples/rollball/settings.gradle.kts");
        assertTrue(rollball.contains("google()"), rollball);
        assertTrue(rollball.contains("android {"), rollball);
    }

    @Test
    void relayOptsInAndroidTargetWithGoogleMaven() throws IOException {
        String relay = readEngine("samples/relay/settings.gradle.kts");
        assertTrue(relay.contains("google()"), relay);
        assertTrue(relay.contains("android {"), relay);
    }

    @Test
    void snakeOptsInIosTarget() throws IOException {
        String snake = readEngine("samples/snake/settings.gradle.kts");
        assertTrue(snake.contains("ios {"), snake);
    }

    @Test
    void rollballOptsInIosTarget() throws IOException {
        String rollball = readEngine("samples/rollball/settings.gradle.kts");
        assertTrue(rollball.contains("ios {"), rollball);
    }

    @Test
    void relayOptsInIosTarget() throws IOException {
        String relay = readEngine("samples/relay/settings.gradle.kts");
        assertTrue(relay.contains("ios {"), relay);
    }

    @Test
    void documentedSnippetUsesBareIncludeBuild() throws IOException {
        String doc = readEngine("docs/includebuild-substitutions.md");
        assertTrue(doc.contains("includeBuild(engineRoot)"), doc);
        assertFalse(
                doc.contains("substitute(module("),
                "happy-path docs must not require substitute(module(...)):\n" + doc);
        assertTrue(doc.contains("backends-desktop"), doc);
        assertTrue(doc.contains("ws-core"), doc);
        assertTrue(doc.contains("ws-net"), doc);
    }

    private static void assertFlatBackendInclude(String settings, String platform) {
        String include = "include(\"backends-" + platform + "\")";
        String projectDir =
                "project(\":backends-"
                        + platform
                        + "\").projectDir = file(\"backends/"
                        + platform
                        + "\")";
        assertTrue(settings.contains(include), "missing " + include + ":\n" + settings);
        assertTrue(settings.contains(projectDir), "missing " + projectDir + ":\n" + settings);
    }

    private static void assertBareIncludeBuild(String settings) {
        assertTrue(settings.contains("includeBuild("), settings);
        assertFalse(
                settings.contains("dependencySubstitution {"),
                "expected bare includeBuild (no dependencySubstitution block):\n" + settings);
        assertFalse(
                settings.contains("substitute(module("),
                "expected no substitute(module(...)) lines:\n" + settings);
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
