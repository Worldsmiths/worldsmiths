package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Sample game import gate: every nested sample game main-sources tree
 * (samples/&lt;name&gt;/game/src/main/java) must not import platform backends,
 * ApplicationConfiguration types, or any com.badlogic.gdx (every scanned
 * {@code samples/<name>/game/src/main/java} tree). Test sources under game/src/test are out of scope so desktop regression
 * harnesses may use Lwjgl3.
 *
 * <p>Runs under root {@code ./gradlew build} via {@code :runtime:ws-core:test} (no display).
 */
class SamplesBackendsImportGateTest {

    private static final List<String> BANNED_BACKEND_PREFIXES = Arrays.asList(
            "com.badlogic.gdx.backends",
            "com.github.xpenatan.gdx.teavm.backends");

    private static final String BANNED_TYPE_FRAGMENT = "ApplicationConfiguration";

    private static final String LIBGDX_CORE_PREFIX = "com.badlogic.gdx";

    /** Every flat {@code samples/<name>} project with a {@code game} module (22 as of platformer). */
    private static final List<String> EXPECTED_SAMPLE_GAME_TREES =
            Arrays.asList(
                    "additive",
                    "animation",
                    "asyncload",
                    "custom-shader",
                    "flow",
                    "i18n",
                    "mesh3d",
                    "minimal",
                    "music",
                    "net",
                    "particles",
                    "particles-scene",
                    "physics",
                    "platformer",
                    "postfx",
                    "relay",
                    "rollball",
                    "save",
                    "shell",
                    "snake",
                    "sprites",
                    "uikit-text");

    /** Net sample game must not import ws-net or raw sockets (transport stays in backends). */
    private static final List<String> NET_SAMPLE_BANNED_PREFIXES =
            Arrays.asList("io.github.worldsmiths.net", "java.net");

    private static final Pattern IMPORT_LINE =
            Pattern.compile("^\\s*import\\s+(?:static\\s+)?([\\w.]+)\\s*;", Pattern.MULTILINE);

    @Test
    void flagsDesktopGdxBackendsImport() {
        assertTrue(
                hasBannedBackendImport("import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;"),
                "desktop gdx backends must be banned");
    }

    @Test
    void flagsTeavmWebBackendsImport() {
        assertTrue(
                hasBannedBackendImport(
                        "import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;"),
                "teavm web backends must be banned");
    }

    @Test
    void flagsApplicationConfigurationTypeNameInImport() {
        assertTrue(
                hasBannedBackendImport(
                        "import com.example.other.CustomApplicationConfiguration;"),
                "ApplicationConfiguration type names must be banned");
    }

    @Test
    void backendBanAllowsLibgdxCoreImports() {
        assertFalse(
                hasBannedBackendImport(
                        "import com.badlogic.gdx.Gdx;\nimport com.badlogic.gdx.graphics.glutils.ShapeRenderer;"),
                "LibGDX core imports must remain allowed by the backend ban");
    }

    @Test
    void fullCoreBanFlagsLibgdxCoreImport() {
        assertTrue(
                hasBannedLibgdxCoreImport("import com.badlogic.gdx.Gdx;"),
                "full gate must ban com.badlogic.gdx for all samples");
        assertTrue(
                hasBannedLibgdxCoreImport(
                        "import com.badlogic.gdx.graphics.g3d.ModelBatch;"),
                "full gate must ban nested com.badlogic.gdx packages");
    }

    @Test
    void fullCoreBanDoesNotFlagEngineImports() {
        assertFalse(
                hasBannedLibgdxCoreImport("import io.github.worldsmiths.core.d3.D3;"),
                "engine D3 imports must remain allowed");
    }

    @Test
    void libgdxCoreViolationSurfacesSampleName(@TempDir Path samplesRoot) throws IOException {
        String sampleName = "sprites";
        Path javaFile =
                samplesRoot
                        .resolve(sampleName)
                        .resolve("game")
                        .resolve("src")
                        .resolve("main")
                        .resolve("java")
                        .resolve("com")
                        .resolve("example")
                        .resolve("InjectedGateProbe.java");
        Files.createDirectories(javaFile.getParent());
        Files.write(
                javaFile,
                ("package com.example;\n"
                                + "import com.badlogic.gdx.Gdx;\n"
                                + "public final class InjectedGateProbe {}\n")
                        .getBytes(StandardCharsets.UTF_8));

        List<String> coreHits = collectLibgdxCoreViolations(samplesRoot);
        assertEquals(1, coreHits.size(), coreHits.toString());
        assertTrue(
                coreHits.get(0).startsWith(sampleName + ":"),
                "expected sample name prefix, got " + coreHits.get(0));

        AssertionError failure =
                assertThrows(AssertionError.class, () -> assertNoLibgdxCoreImports(samplesRoot));
        assertTrue(
                failure.getMessage().contains(sampleName),
                "failure must name the offending sample: " + failure.getMessage());
        assertTrue(
                failure.getMessage().contains("com.badlogic.gdx"),
                failure.getMessage());
    }

    @Test
    void everyDiscoveredSampleGameTreeIsUnderLibgdxCoreBan() throws IOException {
        Path samplesRoot = repoRoot().resolve("samples");
        List<Path> gameTrees = listSampleGameTrees(samplesRoot);
        List<String> sampleNames = gameTrees.stream()
                .map(p -> sampleNameForMainSources(samplesRoot, p))
                .sorted()
                .collect(Collectors.toList());
        List<String> missingExpected = EXPECTED_SAMPLE_GAME_TREES.stream()
                .filter(name -> !sampleNames.contains(name))
                .collect(Collectors.toList());
        assertTrue(
                missingExpected.isEmpty(),
                "expected every settled sample game tree under samples/, missing: "
                        + missingExpected
                        + "; discovered: "
                        + sampleNames);
        List<String> unexpected = sampleNames.stream()
                .filter(name -> !EXPECTED_SAMPLE_GAME_TREES.contains(name))
                .collect(Collectors.toList());
        assertTrue(
                unexpected.isEmpty(),
                "unexpected samples/*/game trees (update EXPECTED_SAMPLE_GAME_TREES): "
                        + unexpected);

        for (String name : sampleNames) {
            assertTrue(
                    isSubjectToLibgdxCoreBan(name),
                    name + " must be under the LibGDX core ban");
        }
    }

    @Test
    void allSampleGameJavaSourcesMustNotImportBannedBackends() throws IOException {
        Path samplesRoot = repoRoot().resolve("samples");
        assertTrue(Files.isDirectory(samplesRoot), "missing samples/ at " + samplesRoot);

        List<Path> gameTrees = listSampleGameTrees(samplesRoot);
        assertFalse(gameTrees.isEmpty(), "no samples/*/game trees under " + samplesRoot);

        List<String> sampleNames = gameTrees.stream()
                .map(p -> sampleNameForMainSources(samplesRoot, p))
                .sorted()
                .collect(Collectors.toList());
        List<String> missingExpected = EXPECTED_SAMPLE_GAME_TREES.stream()
                .filter(name -> !sampleNames.contains(name))
                .collect(Collectors.toList());
        assertTrue(
                missingExpected.isEmpty(),
                "expected every settled sample game tree under samples/, missing: "
                        + missingExpected
                        + "; discovered: "
                        + sampleNames);

        List<String> backendHits = new ArrayList<String>();
        List<String> netTransportHits = new ArrayList<String>();
        for (Path gameSources : gameTrees) {
            String sampleName = sampleNameForMainSources(samplesRoot, gameSources);
            List<Path> javaFiles = new ArrayList<Path>();
            try (Stream<Path> walk = Files.walk(gameSources)) {
                walk.filter(p -> p.toString().endsWith(".java")).forEach(javaFiles::add);
            }
            assertFalse(
                    javaFiles.isEmpty(),
                    sampleName + "/game has no .java sources under " + gameSources);

            for (Path file : javaFiles) {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                String relative = samplesRoot.relativize(file).toString();
                if (hasBannedBackendImport(text)) {
                    backendHits.add(relative);
                }
                if ("net".equals(sampleName) && hasBannedNetTransportImport(text)) {
                    netTransportHits.add(relative);
                }
            }
        }
        if (!backendHits.isEmpty()) {
            fail("samples/*/game sources must not import banned backend / ApplicationConfiguration types:\n"
                    + backendHits.stream().collect(Collectors.joining("\n")));
        }
        assertNoLibgdxCoreImports(samplesRoot);
        if (!netTransportHits.isEmpty()) {
            fail("net sample game sources must not import ws-net or java.net:\n"
                    + netTransportHits.stream().collect(Collectors.joining("\n")));
        }
    }

    /**
     * LibGDX core imports are banned in every {@code samples/<name>/game/src/main/java} tree
     * discovered under {@code samples/}.
     */
    static boolean isSubjectToLibgdxCoreBan(String sampleName) {
        return sampleName != null && !sampleName.isEmpty();
    }

    static List<String> collectLibgdxCoreViolations(Path samplesRoot) throws IOException {
        List<String> coreHits = new ArrayList<String>();
        for (Path gameSources : listSampleGameTrees(samplesRoot)) {
            String sampleName = sampleNameForMainSources(samplesRoot, gameSources);
            List<Path> javaFiles = new ArrayList<Path>();
            try (Stream<Path> walk = Files.walk(gameSources)) {
                walk.filter(p -> p.toString().endsWith(".java")).forEach(javaFiles::add);
            }
            for (Path file : javaFiles) {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                    if (isSubjectToLibgdxCoreBan(sampleName) && hasBannedLibgdxCoreImport(text)) {
                        String relative = samplesRoot.relativize(file).toString();
                        coreHits.add(sampleName + ": " + relative);
                    }
            }
        }
        return coreHits;
    }

    static void assertNoLibgdxCoreImports(Path samplesRoot) throws IOException {
        List<String> coreHits = collectLibgdxCoreViolations(samplesRoot);
        if (!coreHits.isEmpty()) {
            fail(
                    "samples/*/game/src/main/java must not import com.badlogic.gdx (sample name on each line):\n"
                            + coreHits.stream().collect(Collectors.joining("\n")));
        }
    }

    /** Package-visible for focused ban assertions above. */
    static boolean hasBannedImport(String source) {
        return hasBannedBackendImport(source);
    }

    static boolean hasBannedBackendImport(String source) {
        Matcher matcher = IMPORT_LINE.matcher(source);
        while (matcher.find()) {
            String imported = matcher.group(1);
            for (String prefix : BANNED_BACKEND_PREFIXES) {
                if (imported.equals(prefix) || imported.startsWith(prefix + ".")) {
                    return true;
                }
            }
            String simpleName = imported.substring(imported.lastIndexOf('.') + 1);
            if (simpleName.contains(BANNED_TYPE_FRAGMENT)) {
                return true;
            }
        }
        return false;
    }

    static boolean hasBannedLibgdxCoreImport(String source) {
        Matcher matcher = IMPORT_LINE.matcher(source);
        while (matcher.find()) {
            String imported = matcher.group(1);
            if (imported.equals(LIBGDX_CORE_PREFIX) || imported.startsWith(LIBGDX_CORE_PREFIX + ".")) {
                return true;
            }
        }
        return false;
    }

    static boolean hasBannedNetTransportImport(String source) {
        Matcher matcher = IMPORT_LINE.matcher(source);
        while (matcher.find()) {
            String imported = matcher.group(1);
            for (String prefix : NET_SAMPLE_BANNED_PREFIXES) {
                if (imported.equals(prefix) || imported.startsWith(prefix + ".")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Path> listSampleGameTrees(Path samplesRoot) throws IOException {
        List<Path> gameTrees = new ArrayList<Path>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(samplesRoot)) {
            for (Path sampleDir : stream) {
                if (!Files.isDirectory(sampleDir)) {
                    continue;
                }
                // Main sources only — desktop regression tests under game/src/test may use
                // Lwjgl3Application / ApplicationConfiguration without failing the author gate.
                Path gameMain = sampleDir.resolve("game").resolve("src").resolve("main").resolve("java");
                if (Files.isDirectory(gameMain)) {
                    gameTrees.add(gameMain);
                }
            }
        }
        return gameTrees;
    }

    /** {@code samples/<name>/game/src/main/java} → {@code <name>}. */
    private static String sampleNameForMainSources(Path samplesRoot, Path gameMainSources) {
        Path relative = samplesRoot.relativize(gameMainSources);
        return relative.getName(0).toString();
    }

    private static Path repoRoot() {
        Path dir = Paths.get("").toAbsolutePath().normalize();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))
                    && Files.isDirectory(dir.resolve("samples"))
                    && Files.isDirectory(dir.resolve("runtime"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("could not locate worldsmiths repo root from "
                + Paths.get("").toAbsolutePath());
    }
}
