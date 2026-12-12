package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Sample game import gate: every nested sample game main-sources tree
 * (samples/&lt;name&gt;/game/src/main/java) must not import platform backends,
 * ApplicationConfiguration types, or any com.badlogic.gdx (full D9b ban: snake + rollball +
 * minimal + relay + postfx + particles + physics + i18n + animation + save + shell + net +
 * particles-scene). Test sources under game/src/test are out of scope so desktop regression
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

    /** All samples must not import any {@code com.badlogic.gdx.*} (D9b full gate). */
    private static final Set<String> LIBGDX_CORE_BANNED_SAMPLES =
            new HashSet<String>(
                    Arrays.asList(
                            "snake",
                            "rollball",
                            "minimal",
                            "relay",
                            "postfx",
                            "particles",
                            "physics",
                            "i18n",
                            "animation",
                            "save",
                            "shell",
                            "net",
                            "particles-scene",
                            "custom-shader"));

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
    void allSampleGameJavaSourcesMustNotImportBannedBackends() throws IOException {
        Path samplesRoot = repoRoot().resolve("samples");
        assertTrue(Files.isDirectory(samplesRoot), "missing samples/ at " + samplesRoot);

        List<Path> gameTrees = listSampleGameTrees(samplesRoot);
        assertFalse(gameTrees.isEmpty(), "no samples/*/game trees under " + samplesRoot);

        List<String> sampleNames = gameTrees.stream()
                .map(p -> sampleNameForMainSources(samplesRoot, p))
                .sorted()
                .collect(Collectors.toList());
        assertTrue(
                sampleNames.contains("snake"),
                "expected samples/snake/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("rollball"),
                "expected samples/rollball/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("minimal"),
                "expected samples/minimal/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("relay"),
                "expected samples/relay/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("postfx"),
                "expected samples/postfx/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("particles"),
                "expected samples/particles/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("physics"),
                "expected samples/physics/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("i18n"),
                "expected samples/i18n/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("animation"),
                "expected samples/animation/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("save"),
                "expected samples/save/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("shell"),
                "expected samples/shell/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("net"),
                "expected samples/net/game among scanned trees, got " + sampleNames);
        assertTrue(
                sampleNames.contains("particles-scene"),
                "expected samples/particles-scene/game among scanned trees, got " + sampleNames);

        List<String> backendHits = new ArrayList<String>();
        List<String> coreHits = new ArrayList<String>();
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
                if (LIBGDX_CORE_BANNED_SAMPLES.contains(sampleName) && hasBannedLibgdxCoreImport(text)) {
                    coreHits.add(relative);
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
        if (!coreHits.isEmpty()) {
            fail("D9b: snake/rollball/minimal/relay/postfx/particles/physics/i18n/animation/save/shell/net/particles-scene game sources must not import com.badlogic.gdx:\n"
                    + coreHits.stream().collect(Collectors.joining("\n")));
        }
        if (!netTransportHits.isEmpty()) {
            fail("net sample game sources must not import ws-net or java.net:\n"
                    + netTransportHits.stream().collect(Collectors.joining("\n")));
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
