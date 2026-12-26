package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/** Button icon beside the label, icon tint, and Image.tint. */
class ButtonIconTintTest {

  @Test
  void buttonPaintsIconBesideLabelAndIconTapActivatesTheSameButton() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/play-icon.png");
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    Button play = kit.button("play", "Play").icon("ui/play-icon.png");
    kit.focusScope().add(play);
    kit.layout();
    kit.clearCommands();
    services.draw2d().clear();

    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    assertTrue(containsDraw(kit, FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    FakeDraw2D.Command icon = texturedRect(services.draw2d(), "ui/play-icon.png");
    assertNotNull(icon, "Button must blit its icon texture");
    UiBounds bounds = play.bounds();
    assertTrue(icon.x1 >= bounds.x - 0.01f, "icon stays inside the Button");
    assertTrue(icon.x1 + icon.x2 <= bounds.x + bounds.width + 0.01f, "icon stays inside the Button");
    assertTrue(
        icon.y1 >= 600f - bounds.y - bounds.height - 0.01f, "icon stays inside the Button");
    assertTrue(
        icon.y1 + icon.y2 <= 600f - bounds.y + 0.01f, "icon stays inside the Button");
    FakeUi.Command label = drawString(services.ui(), "Play");
    assertNotNull(label, "Button label Play must stay visible");
    assertTrue(label.x >= icon.x1 + icon.x2 - 0.01f, "icon sits left of the label");

    float iconCenterX = icon.x1 + icon.x2 * 0.5f;
    float iconCenterY = bounds.y + bounds.height * 0.5f;
    UiHit hit = kit.hit(iconCenterX, iconCenterY);
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void blankIconPathClearsTheIconAndButtonStillActivates() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/play-icon.png");
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    Button play = kit.button("play", "Play").icon("ui/play-icon.png");
    kit.focusScope().add(play);
    kit.layout();
    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);
    assertNotNull(texturedRect(services.draw2d(), "ui/play-icon.png"));

    play.icon("");
    kit.layout();
    kit.clearCommands();
    services.draw2d().clear();
    kit.draw(services.draw2d(), font);

    assertTrue(
        texturedRect(services.draw2d(), "ui/play-icon.png") == null,
        "blank icon path must clear the icon blit");
    assertNotNull(drawString(services.ui(), "Play"), "label stays after the icon is cleared");
    UiHit hit = kit.hit(play.bounds().centerX(), play.bounds().centerY());
    assertEquals("play", hit.id());
    assertTrue(hit.activated());

    play.icon(null);
    kit.layout();
    services.draw2d().clear();
    kit.draw(services.draw2d(), font);
    assertTrue(
        texturedRect(services.draw2d(), "ui/play-icon.png") == null,
        "null icon path must clear the icon blit");
  }

  @Test
  void missingButtonIconPathFailsClosedWithNoSubstitutePaint() {
    FakeEngineServices services = new FakeEngineServices();
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.button("play", "Play").icon("ui/missing-icon.png");

    EngineException laidOut = assertThrows(EngineException.class, kit::layout);
    assertTrue(laidOut.getMessage().contains("ui/missing-icon.png"));
    assertFalse(containsDraw(kit, FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    assertTrue(texturedRect(services.draw2d(), "ui/missing-icon.png") == null);

    Font font = services.ui().createFont("fonts/hud.fnt");
    EngineException drawn =
        assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertTrue(drawn.getMessage().contains("ui/missing-icon.png"));
    assertFalse(containsDraw(kit, FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    assertTrue(texturedRect(services.draw2d(), "ui/missing-icon.png") == null);
  }

  @Test
  void imageTintRecolorsTheTextureAndImageStaysNonFocusable() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/heart.png");
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    Image icon = kit.image("hud-hp-icon", "ui/heart.png").size(32f, 32f).tint(0.9f, 0.2f, 0.2f, 1f);
    Button play = kit.button("play", "Play");
    kit.focusScope().add(play);
    kit.layout();

    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    FakeDraw2D.Command blit = texturedRect(services.draw2d(), "ui/heart.png");
    assertNotNull(blit, "tinted Image must still blit");
    assertEquals(0.9f, blit.r, 0.01f);
    assertEquals(0.2f, blit.g, 0.01f);
    assertEquals(0.2f, blit.b, 0.01f);
    assertEquals(1f, blit.alpha, 0.01f);
    assertFalse(icon instanceof Focusable);
    assertEquals("play", kit.focusScope().focusedId());
    UiHit hit = kit.hit(icon.bounds().centerX(), icon.bounds().centerY());
    assertEquals("hud-hp-icon", hit.id());
    assertFalse(hit.activated());
    assertEquals("play", kit.focusScope().focusedId());
  }

  @Test
  void buttonIconTintRecolorsTheIconAndLabelStaysVisible() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/play-icon.png");
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.button("play", "Play")
        .icon("ui/play-icon.png")
        .iconTint(0.2f, 0.8f, 0.3f, 1f);
    kit.layout();

    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    FakeDraw2D.Command icon = texturedRect(services.draw2d(), "ui/play-icon.png");
    assertNotNull(icon, "icon Button must blit the icon");
    assertEquals(0.2f, icon.r, 0.01f);
    assertEquals(0.8f, icon.g, 0.01f);
    assertEquals(0.3f, icon.b, 0.01f);
    assertEquals(1f, icon.alpha, 0.01f);
    assertNotNull(drawString(services.ui(), "Play"), "Button label must stay visible");
    assertTrue(containsDraw(kit, FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
  }

  @Test
  void iconOnlyButtonWithEmptyLabelPaintsTheIconAndActivates() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/play-icon.png");
    services.ui().putFont("fonts/hud.fnt");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("", 0f);
    Button play = kit.button("play", "").icon("ui/play-icon.png");
    kit.focusScope().add(play);
    kit.layout();

    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.clearCommands();
    kit.draw(services.draw2d(), font);

    FakeDraw2D.Command icon = texturedRect(services.draw2d(), "ui/play-icon.png");
    assertNotNull(icon, "icon-only Button must blit the icon");
    assertTrue(containsDraw(kit, FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    UiHit hit = kit.hit(play.bounds().centerX(), play.bounds().centerY());
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertTrue(play.bounds().width >= UiSession.MIN_HIT - 0.01f);
    assertTrue(play.bounds().height >= UiSession.MIN_HIT - 0.01f);
  }

  private static boolean containsDraw(
      FakeUiKit kit, FakeUiKit.Command.Kind kind, String id) {
    for (FakeUiKit.Command cmd : kit.commands()) {
      if (cmd.kind == kind && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static FakeDraw2D.Command texturedRect(FakeDraw2D draw2d, String path) {
    for (FakeDraw2D.Command command : draw2d.commands()) {
      if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_RECT && path.equals(command.path)) {
        return command;
      }
    }
    return null;
  }

  private static FakeUi.Command drawString(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return cmd;
      }
    }
    return null;
  }
}
