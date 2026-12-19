package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P4: uikit guide documents fail-closed authoring and nestable Panel. */
class UiKitGuideP4ContractTest {

  @Test
  void guideDocumentsFailClosedAuthoringAndNestablePanel() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(uikit.contains("Fail-closed authoring"), uikit);
    assertTrue(
        uikit.toLowerCase().contains("duplicate") || uikit.contains("Reusing a session id"),
        "guide must document duplicate session ids");
    assertTrue(
        uikit.contains("does not belong to this kit session") || uikit.contains("foreign"),
        "guide must document foreign add");
    assertTrue(
        uikit.contains("second root") && uikit.contains("Panel"),
        "guide must document second root Panel");
    assertTrue(
        uikit.contains("second Modal") || uikit.contains("A second Modal"),
        "guide must document second Modal");
    assertTrue(
        uikit.contains("same edge") && uikit.contains("throws"),
        "guide must document same-edge dock throw");
    assertFalse(
        uikit.toLowerCase().contains("last-wins") || uikit.toLowerCase().contains("last wins"),
        "guide must not keep last-wins dock wording");
    assertTrue(uikit.contains("panel.add") || uikit.contains("`add(UiNode)`"), uikit);
    assertTrue(
        uikit.contains("nested Panel") || uikit.contains("nestable"),
        "guide must document nestable Panel");
    assertTrue(
        uikit.contains("HUD band"),
        "guide must keep the root undocked HUD band this slice");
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
