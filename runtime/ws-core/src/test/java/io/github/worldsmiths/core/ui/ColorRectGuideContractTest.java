package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** V-GUIDE-E2: uikit.md documents ColorRect in the same change-set. */
class ColorRectGuideContractTest {

  @Test
  void guideDocumentsColorRectSizeColorShapeAndFakeDraw() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");
    assertTrue(uikit.contains("colorRect"), "uikit.md must document kit.colorRect");
    assertTrue(uikit.contains("DRAW_COLOR_RECT"), "uikit.md must document Fake DRAW_COLOR_RECT");
    assertTrue(uikit.contains("COLOR_RECT"), "uikit.md must document Fake leaf type COLOR_RECT");
    assertTrue(
        uikit.contains("ColorRect.Shape") || uikit.contains("CIRCLE"),
        "uikit.md must document default RECT and opt-in CIRCLE");
    assertTrue(
        uikit.toLowerCase().contains("not focusable")
            || uikit.toLowerCase().contains("does not enter the focus ring"),
        "uikit.md must document that ColorRect is not focusable");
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
