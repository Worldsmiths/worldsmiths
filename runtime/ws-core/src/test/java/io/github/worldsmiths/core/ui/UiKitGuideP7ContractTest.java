package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P7: uikit guide documents tabs, tooltip hover/focus, and Android often-no-hover. */
class UiKitGuideP7ContractTest {

  @Test
  void guideDocumentsTabsTooltipAndAndroidFocusedHint() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(uikit.contains("tabs(id)"), "guide must document tabs factory");
    assertTrue(uikit.contains("DRAW_TABS"), "guide must document DRAW_TABS");
    assertTrue(uikit.contains("DRAW_TOOLTIP"), "guide must document DRAW_TOOLTIP");
    assertTrue(uikit.contains("tooltip(text)") || uikit.contains("tooltip("), "guide must document tooltip");
    assertTrue(uikit.contains("tooltipKey"), "guide must document tooltipKey");
    assertTrue(uikit.contains("400 ms"), "guide must document 400 ms hover delay");
    assertTrue(
        uikit.contains("Android often has no pointer hover")
            || uikit.toLowerCase().contains("often has no pointer hover"),
        "guide must document Android often-no-hover");
    assertTrue(
        uikit.contains("focused tooltip is the hint path"),
        "guide must document focused tooltip as the Android hint path");
    assertTrue(
        uikit.contains("visible(false)"),
        "guide must document inactive tab pages as hidden");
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
