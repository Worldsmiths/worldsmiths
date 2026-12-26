package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** V-GUIDE-E3: uikit.md documents Button.icon and Image.tint in the same change-set. */
class ButtonIconTintGuideContractTest {

  @Test
  void guideDocumentsButtonIconBlankClearFailClosedTintAndImageTint() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");
    assertTrue(uikit.contains("Button.icon") || uikit.contains("`icon(path)`"), "uikit.md must document Button.icon");
    assertTrue(
        uikit.toLowerCase().contains("blank") && uikit.toLowerCase().contains("clear"),
        "uikit.md must document blank icon clear");
    assertTrue(
        uikit.contains("iconTint"),
        "uikit.md must document optional Button.iconTint");
    assertTrue(uikit.contains("Image.tint") || uikit.contains("`tint(r, g, b, a)`"), "uikit.md must document Image.tint");
    assertTrue(
        uikit.contains("1, 1, 1, 1") || uikit.contains("opaque white"),
        "uikit.md must document default Image tint opaque white");
    assertTrue(
        uikit.toLowerCase().contains("not focusable")
            || uikit.toLowerCase().contains("does not enter the focus ring"),
        "uikit.md must document that Image stays non-focusable");
    assertTrue(
        uikit.toLowerCase().contains("fail") && uikit.toLowerCase().contains("icon"),
        "uikit.md must document fail-closed missing icon path");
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
