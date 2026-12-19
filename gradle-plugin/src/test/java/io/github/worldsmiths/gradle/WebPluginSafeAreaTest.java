package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Plugin HTML patch and the Graphics CSS read ship together. */
class WebPluginSafeAreaTest {

    @Test
    void webPluginPatchesGeneratedIndexHtmlAfterTeaVmBuild() throws IOException {
        String source =
                Files.readString(
                        engineRoot()
                                .resolve(
                                        "gradle-plugin/src/main/java/io/github/worldsmiths/gradle/WebPlugin.java"),
                        StandardCharsets.UTF_8);

        assertTrue(source.contains("wsPatchWebIndexHtml"), source);
        assertTrue(source.contains("viewport-fit=cover") || source.contains("PatchWebIndexHtml"), source);
        assertTrue(source.contains("TEA_VM_JS_BUILD"), source);
        assertTrue(
                source.contains("task.dependsOn(patchJsHtml)"),
                "itch zip must wait for the HTML safe-area patch");
        assertTrue(
                source.contains("finalizedBy"),
                "documented gdx_teavm_web_js_build / wasm_build must finalize the HTML patch");
        assertTrue(
                source.contains("gdx_teavm_web_js_run") && source.contains("gdx_teavm_web_wasm_run"),
                "js_run and wasm_run must depend on the HTML patch so the served page is patched");
    }

    private static Path engineRoot() {
        String configured = System.getProperty("ws.engineRoot");
        if (configured != null && !configured.isEmpty()) {
            return Path.of(configured);
        }
        return Path.of("..").toAbsolutePath().normalize();
    }
}
