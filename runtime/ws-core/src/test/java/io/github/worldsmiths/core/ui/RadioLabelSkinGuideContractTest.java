package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** V-GUIDE-E4: uikit.md documents Radio wrap, chip Radio, and Label skins. */
class RadioLabelSkinGuideContractTest {

  @Test
  void guideDocumentsRadioWrapChipAndLabelSkins() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");
    assertTrue(
        uikit.contains("orientation") && uikit.contains("HORIZONTAL"),
        "uikit.md must document RadioGroup orientation");
    assertTrue(uikit.contains("wrap"), "uikit.md must document RadioGroup wrap");
    assertTrue(
        uikit.toLowerCase().contains("vertical") && uikit.toLowerCase().contains("fail"),
        "uikit.md must document wrap-on-vertical fail-closed");
    assertTrue(
        uikit.contains("variation(\"chip\")") || uikit.contains("`chip`"),
        "uikit.md must document chip Radio variation");
    assertTrue(
        uikit.contains("ring") && uikit.contains("label"),
        "uikit.md must document default Radio paint stays ring plus label");
    assertTrue(
        uikit.contains("Label.variation") || uikit.contains("`variation`"),
        "uikit.md must document Label.variation");
    assertTrue(
        uikit.contains("Label.color") || uikit.contains("`color(r, g, b, a)`"),
        "uikit.md must document Label.color");
    assertTrue(
        uikit.contains("Label.fill") || uikit.contains("`fill(r, g, b, a)`"),
        "uikit.md must document Label.fill");
    assertTrue(
        uikit.contains("unset") && uikit.toLowerCase().contains("white"),
        "uikit.md must document unset Label color stays white");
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
