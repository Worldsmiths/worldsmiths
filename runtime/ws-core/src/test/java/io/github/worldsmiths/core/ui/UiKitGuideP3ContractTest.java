package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/** P3: input and uikit guides document pad A/B seeds and the mixed update/UiText.poll throw. */
class UiKitGuideP3ContractTest {

  @Test
  void guidesDocumentPadAcceptCancelAndMixedUpdatePollThrow() throws IOException {
    String input = read(repoRoot(), "docs/guide/input.md");
    String uikit = read(repoRoot(), "docs/guide/uikit.md");

    assertTrue(input.contains("PadButton.A") || input.contains("pad A"), input);
    assertTrue(input.contains("PadButton.B") || input.contains("pad B"), input);
    assertTrue(
        input.contains("ui_accept") && (input.contains("PadButton.A") || input.contains("pad A")),
        "input.md must seed ui_accept from pad A");
    assertTrue(
        input.contains("ui_cancel") && (input.contains("PadButton.B") || input.contains("pad B")),
        "input.md must seed ui_cancel from pad B");
    assertTrue(
        input.toLowerCase().contains("kit.update")
            || input.contains("update(Input")
            || uikit.contains("kit.update"),
        "guides must mention optional kit.update");
    assertTrue(
        (input.contains("UiText.poll") || uikit.contains("UiText.poll"))
            && (input.contains("EngineException") || uikit.contains("EngineException")),
        "guides must document the mixed-call throw");
    assertTrue(
        uikit.contains("PadButton.A") || uikit.contains("pad A"),
        "uikit.md must list pad A on ui_accept");
    assertTrue(
        uikit.contains("PadButton.B") || uikit.contains("pad B"),
        "uikit.md must list pad B on ui_cancel");
    assertTrue(
        uikit.contains("kit.update") || uikit.contains("update(Input"),
        "uikit.md must document optional update");
    assertTrue(
        uikit.contains("UiText.poll")
            && (uikit.toLowerCase().contains("same frame")
                || uikit.toLowerCase().contains("same-frame")),
        "uikit.md must document same-frame update/UiText.poll");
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
