package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P5: uikit guide documents the modal content host, visibility, and cancel-dismiss. */
class UiKitGuideP5ContractTest {

  @Test
  void guideDocumentsModalBodyScrimTrapAndVisible() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(uikit.contains("add(UiNode)") && uikit.contains("settings-modal"), uikit);
    assertTrue(uikit.toLowerCase().contains("scrim"), "guide must document the full-viewport scrim");
    assertTrue(
        uikit.contains("dismissOnCancel"), "guide must document dismissOnCancel default and opt-out");
    assertTrue(
        uikit.contains("visible(false)") || uikit.contains("`visible(false)`"),
        "guide must document hiding a node");
    assertTrue(uikit.contains("remove("), "guide must document container remove");
    assertTrue(
        uikit.contains("auto-collect") || uikit.contains("collects the focus ring"),
        "guide must document layout focus collect");
    assertFalse(
        uikit.contains("ui_cancel does not close the modal"),
        "guide must not keep the old author-only cancel wording");
    assertFalse(
        uikit.contains("dismissKey locale dismiss") || uikit.contains("locale-as-dismiss"),
        "guide must not keep sibling-root locale-as-dismiss Settings");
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
