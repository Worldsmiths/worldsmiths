package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PatchWebIndexHtmlTest {

    @TempDir
    Path temp;

    @Test
    void gdxTeavmTemplateWithoutViewportGetsViewportFitCover() {
        String html =
                "<!DOCTYPE html>\n"
                        + "<html>\n"
                        + "    <head>\n"
                        + "        <title>Game</title>\n"
                        + "        <meta http-equiv=\"Content-Type\" content=\"text/html;charset=utf-8\">\n"
                        + "    </head>\n"
                        + "    <body><canvas id=\"canvas\"></canvas></body>\n"
                        + "</html>\n";

        String patched = PatchWebIndexHtml.withViewportFitCover(html);

        assertTrue(patched.contains("viewport-fit=cover"), patched);
        assertTrue(patched.contains("name=\"viewport\""), patched);
    }

    @Test
    void existingViewportMetaGainsCoverWithoutASecondTag() {
        String html =
                "<html><head>"
                        + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                        + "</head></html>";

        String patched = PatchWebIndexHtml.withViewportFitCover(html);

        assertTrue(patched.contains("viewport-fit=cover"), patched);
        assertEquals(1, count(patched, "name=\"viewport\""));
    }

    @Test
    void alreadyCoveredHtmlStaysUnchanged() {
        String html =
                "<html><head>"
                        + "<meta name=\"viewport\" content=\"width=device-width, viewport-fit=cover\">"
                        + "</head></html>";

        assertEquals(html, PatchWebIndexHtml.withViewportFitCover(html));
    }

    @Test
    void patchFileWritesViewportFitCover(@TempDir Path dir) throws IOException {
        Path index = dir.resolve("index.html");
        Files.write(
                index,
                "<html><head><title>x</title></head><body></body></html>"
                        .getBytes(StandardCharsets.UTF_8));

        PatchWebIndexHtml.patchFile(index);

        String patched = new String(Files.readAllBytes(index), StandardCharsets.UTF_8);
        assertTrue(patched.contains("viewport-fit=cover"), patched);
        assertFalse(patched.contains("keyboard"), patched);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        int from = 0;
        while (true) {
            int at = haystack.indexOf(needle, from);
            if (at < 0) {
                return n;
            }
            n++;
            from = at + needle.length();
        }
    }
}
