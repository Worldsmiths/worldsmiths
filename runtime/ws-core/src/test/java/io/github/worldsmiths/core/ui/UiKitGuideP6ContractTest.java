package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P6: uikit guide documents dropdown overlay nesting and list follow-focus. */
class UiKitGuideP6ContractTest {

  @Test
  void guideDocumentsDropdownListAndNestedCancel() throws IOException {
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(uikit.contains("dropdown(id)"), "guide must document dropdown factory");
    assertTrue(uikit.contains("dropdownKey"), "guide must document dropdownKey");
    assertTrue(uikit.contains("list(id)"), "guide must document list factory");
    assertTrue(uikit.contains("DRAW_DROPDOWN"), "guide must document DRAW_DROPDOWN");
    assertTrue(uikit.contains("DRAW_LIST"), "guide must document DRAW_LIST");
    assertTrue(
        uikit.toLowerCase().contains("empty popup") || uikit.contains("empty dropdown"),
        "guide must document empty dropdown popup");
    assertTrue(
        uikit.contains("first cancel") || uikit.contains("first cancel pops"),
        "guide must document nested cancel");
    assertTrue(uikit.contains("followFocus"), "guide must document list followFocus");
    assertFalse(
        uikit.contains("- Dropdown\n") || uikit.contains("- Dropdown\r\n"),
        "guide must not keep Dropdown in out of scope");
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
