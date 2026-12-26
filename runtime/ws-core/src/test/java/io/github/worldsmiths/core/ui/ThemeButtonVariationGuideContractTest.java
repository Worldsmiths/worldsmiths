package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** V-GUIDE-E1: uikit.md documents Theme Button variations, selected chrome, and fail-closed names. */
class ThemeButtonVariationGuideContractTest {

  @Test
  void guideDocumentsThemeVariationsButtonVariationSelectedAndFailClosedNames() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");
    assertTrue(
        uikit.contains("withButtonVariation") || uikit.contains("Button variations"),
        "uikit.md must document Theme Button variations");
    assertTrue(
        uikit.contains("Button.variation") || uikit.contains("`variation(String)`"),
        "uikit.md must document Button.variation");
    assertTrue(
        uikit.contains("Button.selected") || uikit.contains("`selected(boolean)`"),
        "uikit.md must document Button.selected");
    assertTrue(
        uikit.toLowerCase().contains("unknown") && uikit.toLowerCase().contains("fail"),
        "uikit.md must document fail-closed unknown variation names");
    assertFalse(
        uikit.contains("Button and leaf Theme skins beyond Panel")
            || uikit.toLowerCase().contains("leaf theme skins beyond panel"),
        "uikit.md must no longer list Button/leaf Theme skins beyond Panel as out of scope");
    assertTrue(
        uikit.contains("`TraySlot` / `Swatch` — removed from the stock API"),
        "uikit.md must keep TraySlot / Swatch listed as removed");
    assertFalse(uikit.contains("kit.traySlot"), "uikit.md must not document TraySlot as a factory");
    assertFalse(uikit.contains("kit.swatch"), "uikit.md must not document Swatch as a factory");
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
    throw new IllegalStateException("repo root not found from " + Paths.get("").toAbsolutePath());
  }
}
