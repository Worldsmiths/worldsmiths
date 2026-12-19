package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P10 / V13: TextField polish docs stay honest, and leftover viewport snippets match the guide. */
class UiKitGuideP10ContractTest {

  @Test
  void guidesKeepTextFieldLimitsAndViewportSnippetsHonest() throws IOException {
    Path root = repoRoot();
    String uikit = read(root, "docs/guide/uikit.md");
    String input = read(root, "docs/guide/input.md");
    String graphics = read(root, "docs/guide/graphics.md");
    String viewport = read(root, "docs/guide/viewport.md");
    String localization = read(root, "docs/guide/localization.md");
    String pipeline = read(root, "docs/guide/pipeline.md");
    String combined = uikit + "\n" + input + "\n" + graphics;

    assertTrue(uikit.contains("selectionAnchor"), "uikit.md must document selectionAnchor");
    assertTrue(uikit.contains("Home") && uikit.contains("End") && uikit.contains("Delete"), uikit);
    assertTrue(
        uikit.contains("400 ms") && uikit.contains("50 ms"),
        "uikit.md must document Backspace/Delete hold-repeat timings");
    assertTrue(
        combined.toLowerCase().contains("clipboard"),
        "guides must keep clipboard explicit as out of scope");
    assertTrue(
        combined.contains("IME") || combined.toLowerCase().contains("composition preview"),
        "guides must keep IME preview explicit as out of scope");
    assertTrue(combined.contains("CJK"), "guides must keep CJK explicit as out of scope");
    assertTrue(
        combined.toLowerCase().contains("mobile-web")
            || combined.toLowerCase().contains("mobile web"),
        "guides must keep mobile-web typing explicit as out of scope");
    assertTrue(combined.contains("TalkBack"), "guides must keep TalkBack explicit as out of scope");
    assertTrue(
        combined.contains("OSK")
            && (combined.contains("Home/End/Delete") || combined.contains("Home, End, or Delete")),
        "guides must keep Android OSK Home/End/Delete explicit as out of scope");
    assertFalse(combined.contains("clipboard support"), "guides must not claim clipboard support");
    assertFalse(combined.contains("TalkBack support"), "guides must not claim TalkBack support");
    assertFalse(combined.contains("CJK support"), "guides must not claim CJK support");
    assertTrue(
        graphics.toLowerCase().contains("itch") && graphics.toLowerCase().contains("iframe"),
        "graphics.md must keep itch iframe zero insets documented as expected");
    assertFalse(
        viewport.contains("Insets.ZERO, 1f"),
        "viewport.md sample overlay snippet must not use Insets.ZERO / 1f");
    assertTrue(
        viewport.contains("safeInsets()") && viewport.contains("density()"),
        "viewport.md overlay snippet must pass safeInsets and density");
    assertFalse(
        localization.contains("Insets.ZERO, 1f"),
        "localization.md sample overlay snippet must not use Insets.ZERO / 1f");
    assertTrue(
        localization.contains("safeInsets()") && localization.contains("density()"),
        "localization.md overlay snippet must pass safeInsets and density");
    assertTrue(
        pipeline.contains("safeInsets()") && pipeline.contains("density()"),
        "pipeline.md overlay layout must pass safeInsets and density");
  }

  private static String read(Path root, String relative) throws IOException {
    return new String(Files.readAllBytes(root.resolve(relative)), StandardCharsets.UTF_8);
  }

  private static Path repoRoot() {
    Path dir = Paths.get("").toAbsolutePath().normalize();
    while (dir != null) {
      if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))
          && Files.isDirectory(dir.resolve("docs"))
          && Files.isDirectory(dir.resolve("runtime"))) {
        return dir;
      }
      dir = dir.getParent();
    }
    throw new IllegalStateException(
        "could not locate worldsmiths repo root from " + Paths.get("").toAbsolutePath());
  }
}
