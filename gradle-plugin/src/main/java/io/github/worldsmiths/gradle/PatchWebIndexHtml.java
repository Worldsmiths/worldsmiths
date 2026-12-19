package io.github.worldsmiths.gradle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Ensures generated TeaVM {@code index.html} opts into the display cutout so CSS {@code
 * env(safe-area-inset-*)} can be non-zero. gdx-teavm writes the page; this task only patches the
 * viewport meta.
 */
@DisableCachingByDefault(because = "Patches the generated index.html in place")
public abstract class PatchWebIndexHtml extends DefaultTask {

    static final String VIEWPORT_META =
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">";

    private static final Pattern VIEWPORT_META_TAG =
            Pattern.compile(
                    "<meta\\s+name\\s*=\\s*['\"]viewport['\"]\\s+content\\s*=\\s*['\"]([^'\"]*)['\"]\\s*/?>",
                    Pattern.CASE_INSENSITIVE);

    private static final Pattern HEAD_OPEN =
            Pattern.compile("<head(\\s[^>]*)?>", Pattern.CASE_INSENSITIVE);

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getIndexHtml();

    @TaskAction
    public void patch() throws IOException {
        Path file = getIndexHtml().get().getAsFile().toPath();
        patchFile(file);
    }

    static void patchFile(Path file) throws IOException {
        String html = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String patched = withViewportFitCover(html);
        if (!patched.equals(html)) {
            Files.write(file, patched.getBytes(StandardCharsets.UTF_8));
        }
    }

    static String withViewportFitCover(String html) {
        if (html == null) {
            throw new NullPointerException("html");
        }
        if (html.toLowerCase(Locale.ROOT).contains("viewport-fit=cover")) {
            return html;
        }
        Matcher viewport = VIEWPORT_META_TAG.matcher(html);
        if (viewport.find()) {
            String content = viewport.group(1).trim();
            String next = content.isEmpty() ? "viewport-fit=cover" : content + ", viewport-fit=cover";
            String replacement =
                    "<meta name=\"viewport\" content=\"" + next + "\">";
            return html.substring(0, viewport.start()) + replacement + html.substring(viewport.end());
        }
        Matcher head = HEAD_OPEN.matcher(html);
        if (head.find()) {
            int insertAt = head.end();
            return html.substring(0, insertAt) + "\n        " + VIEWPORT_META + html.substring(insertAt);
        }
        return VIEWPORT_META + "\n" + html;
    }
}
