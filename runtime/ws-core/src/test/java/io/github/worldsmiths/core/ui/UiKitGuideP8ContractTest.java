package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P8: uikit guide documents accessible names, mutable text, and no OS AT bridge. */
class UiKitGuideP8ContractTest {

  @Test
  void guideDocumentsAccessibleNamesMutableTextAndHudBand() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(uikit.contains("accessibleName"), "guide must document accessibleName");
    assertTrue(uikit.contains("accessibleNameKey"), "guide must document accessibleNameKey");
    assertTrue(
        uikit.contains("derived default from visible text"),
        "guide must document the derived accessible-name default");
    assertTrue(uikit.contains("Label.text") || uikit.contains("text(String)"), "guide must document Label.text setter");
    assertTrue(uikit.contains("labelKey"), "guide must document labelKey rebind");
    assertTrue(uikit.contains("detaches"), "guide must document literal write detaches the key");
    assertTrue(uikit.contains("dropdown item keys"), "guide must document dropdown item key refresh");
    assertTrue(uikit.contains("Panel.label"), "guide must keep Panel.label");
    assertTrue(uikit.contains("HUD band"), "guide must keep the root HUD band");
    assertTrue(
        uikit.contains("does not ship an OS accessibility bridge")
            || uikit.contains("OS accessibility bridges"),
        "guide must keep OS accessibility bridges out of scope");
    assertFalse(uikit.contains("TalkBack support"), "guide must not claim TalkBack support");
    assertFalse(uikit.contains("ARIA support"), "guide must not claim ARIA support");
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
