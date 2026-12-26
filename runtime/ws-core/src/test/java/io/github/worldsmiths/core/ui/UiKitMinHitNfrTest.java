package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import org.junit.jupiter.api.Test;

/** HLD §08 min-hit floor on dropdown closed field and list item. */
class UiKitMinHitNfrTest {

  @Test
  void dropdownClosedFieldAndListItemMeetMinHitAtUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    kit.seedMeasureAdvance("Easy", 8f);
    kit.seedMeasureAdvance("One", 8f);
    VBox body = kit.vbox("body");
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").selected("easy");
    io.github.worldsmiths.core.ui.List choices = kit.list("choices");
    choices.item("one", "One");
    body.add(difficulty);
    body.add(choices);
    kit.layout();

    float floor = UiSession.MIN_HIT * 2f;
    assertNotNull(difficulty.bounds());
    assertTrue(difficulty.bounds().width >= floor - 0.01f, "dropdown closed field width");
    assertTrue(difficulty.bounds().height >= floor - 0.01f, "dropdown closed field height");

    UiBounds item = itemBounds(kit, "one");
    assertTrue(item.width >= floor - 0.01f, "list item width");
    assertTrue(item.height >= floor - 0.01f, "list item height");
  }

  @Test
  void iconButtonWithShortLabelMeetsMinHitAtUiScaleOne() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/play-icon.png");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Go", 8f);
    Button play = kit.button("play", "Go").icon("ui/play-icon.png");
    kit.layout();

    assertNotNull(play.bounds());
    assertTrue(play.bounds().width >= UiSession.MIN_HIT - 0.01f, "icon Button width");
    assertTrue(play.bounds().height >= UiSession.MIN_HIT - 0.01f, "icon Button height");
  }

  private static UiBounds itemBounds(FakeUiKit kit, String id) {
    for (int i = kit.commands().size() - 1; i >= 0; i--) {
      FakeUiKit.Command cmd = kit.commands().get(i);
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return new UiBounds(cmd.x, cmd.y, cmd.width, cmd.height);
      }
    }
    throw new AssertionError("missing layout for item " + id);
  }
}
