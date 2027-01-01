package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Radio wrap, Radio chip, and Label skins. */
class RadioLabelSkinTest {

  @Test
  void horizontalWrapPacksRadiosOntoTheNextRow() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "");
    RadioGroup pills = kit.radioGroup("pills");
    Radio a = kit.radio("pill-a", "");
    Radio b = kit.radio("pill-b", "");
    Radio c = kit.radio("pill-c", "");
    Radio d = kit.radio("pill-d", "");
    pills.add(a);
    pills.add(b);
    pills.add(c);
    pills.add(d);
    pills.selected("pill-a");
    pills.orientation(RadioGroup.Orientation.HORIZONTAL).wrap(true);
    kit.layout();

    UiBounds aB = a.bounds();
    UiBounds bB = b.bounds();
    UiBounds cB = c.bounds();
    UiBounds dB = d.bounds();
    assertNotNull(aB);
    assertNotNull(bB);
    assertNotNull(cB);
    assertNotNull(dB);
    assertEquals(aB.y, bB.y, 0.01f, "first radios share a row");
    assertTrue(bB.x > aB.x, "second radio sits to the right of the first");
    assertTrue(
        cB.y > aB.y || dB.y > aB.y, "a later radio starts on the next row");
    assertEquals("pill-a", pills.selectedId());
  }

  @Test
  void wrappedRadioGroupExclusiveSelectKeepsAtLeastOneRadioSelected() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "");
    RadioGroup pills = kit.radioGroup("pills");
    Radio a = kit.radio("pill-a", "");
    Radio b = kit.radio("pill-b", "");
    Radio c = kit.radio("pill-c", "");
    Radio d = kit.radio("pill-d", "");
    pills.add(a);
    pills.add(b);
    pills.add(c);
    pills.add(d);
    pills.selected("pill-a");
    pills.orientation(RadioGroup.Orientation.HORIZONTAL).wrap(true);
    kit.focusScope().add(a);
    kit.focusScope().add(b);
    kit.focusScope().add(c);
    kit.focusScope().add(d);
    kit.layout();
    kit.focusScope().focus("pill-b");

    UiHit hit = kit.focusScope().activateFocused();

    assertTrue(hit.activated());
    assertEquals("pill-b", pills.selectedId());
    assertFalse(a.selected());
    assertTrue(b.selected());
    assertFalse(c.selected());
    assertFalse(d.selected());
  }

  @Test
  void wrapOnVerticalRadioGroupFailsClosedAtLayout() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice", "Tactician");
    RadioGroup tier = kit.radioGroup("tier");
    Radio novice = kit.radio("novice", "Novice");
    Radio tact = kit.radio("tact", "Tactician");
    tier.add(novice);
    tier.add(tact);
    tier.selected("novice");
    tier.wrap(true);

    EngineException thrown = assertThrows(EngineException.class, kit::layout);
    assertTrue(
        thrown.getMessage().toLowerCase().contains("wrap")
            || thrown.getMessage().toLowerCase().contains("vertical"),
        "wrap on vertical must fail closed: " + thrown.getMessage());
  }

  @Test
  void wrappedRadiosKeepTheFortyEightMinHitFloor() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "");
    RadioGroup pills = kit.radioGroup("pills");
    Radio a = kit.radio("pill-a", "");
    Radio b = kit.radio("pill-b", "");
    Radio c = kit.radio("pill-c", "");
    Radio d = kit.radio("pill-d", "");
    pills.add(a);
    pills.add(b);
    pills.add(c);
    pills.add(d);
    pills.orientation(RadioGroup.Orientation.HORIZONTAL).wrap(true);
    kit.layout();

    assertMinHit(a.bounds());
    assertMinHit(b.bounds());
    assertMinHit(c.bounds());
    assertMinHit(d.bounds());
  }

  @Test
  void wrappedRadioGroupFocusWalksRightThenDown() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "");
    RadioGroup pills = kit.radioGroup("pills");
    Radio a = kit.radio("pill-a", "");
    Radio b = kit.radio("pill-b", "");
    Radio c = kit.radio("pill-c", "");
    Radio d = kit.radio("pill-d", "");
    pills.add(a);
    pills.add(b);
    pills.add(c);
    pills.add(d);
    pills.selected("pill-a");
    pills.orientation(RadioGroup.Orientation.HORIZONTAL).wrap(true);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    focus.add(c);
    focus.add(d);
    kit.layout();

    assertTrue(b.bounds().y == a.bounds().y, "need a wrapped first row");
    assertTrue(c.bounds().y > a.bounds().y || d.bounds().y > a.bounds().y, "need a second row");
    focus.focus("pill-a");
    assertEquals("pill-a", focus.focusedId());

    focus.focusRight();
    assertEquals("pill-b", focus.focusedId(), "right moves along the first row");

    focus.focusDown();
    String afterDown = focus.focusedId();
    assertTrue(
        afterDown.equals("pill-c") || afterDown.equals("pill-d"),
        "down moves onto the second row, got " + afterDown);
    UiBounds downB = afterDown.equals("pill-c") ? c.bounds() : d.bounds();
    assertTrue(downB.y > a.bounds().y, "down lands on a radio below the first row");
  }

  @Test
  void chipRadioPaintsThemeChipFillAndUnsetSiblingKeepsRing() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme =
        Theme.defaults().withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard");
    RadioGroup tier = kit.radioGroup("tier");
    Radio easy = kit.radio("easy", "Easy").variation("chip");
    Radio hard = kit.radio("hard", "Hard");
    tier.add(easy);
    tier.add(hard);
    kit.layout();
    kit.clearCommands();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.72f, 0.28f, 0.18f, 1f),
        "chip Radio must paint the Theme chip fill");
    assertTrue(
        containsFilledColor(
            draw2d,
            theme.checkboxBoxR,
            theme.checkboxBoxG,
            theme.checkboxBoxB,
            theme.checkboxBoxA),
        "unset Radio must still paint the ring chrome");
  }

  @Test
  void chipFillReachesTheLeftAndRightEndsOfTheChip() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults().withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Firestorm");
    RadioGroup chips = kit.radioGroup("chips");
    Radio fire = kit.radio("fire", "Firestorm").variation("chip");
    chips.add(fire);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    UiBounds bounds = fire.bounds();
    assertNotNull(bounds);
    assertTrue(bounds.width > bounds.height + 1f, "chip must be wider than tall so the ends are load-bearing");
    float midY = 600f - bounds.y - bounds.height * 0.5f;
    assertTrue(
        filledCovers(draw2d, bounds.x + 2f, midY, 0.72f, 0.28f, 0.18f, 1f),
        "chip fill must reach the left end of the chip");
    assertTrue(
        filledCovers(draw2d, bounds.x + bounds.width - 2f, midY, 0.72f, 0.28f, 0.18f, 1f),
        "chip fill must reach the right end of the chip");
  }

  @Test
  void chipLabelSitsInsideTheChipFill() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults().withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Firestorm");
    RadioGroup chips = kit.radioGroup("chips");
    Radio fire = kit.radio("fire", "Firestorm").variation("chip");
    chips.add(fire);
    kit.layout();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    UiBounds bounds = fire.bounds();
    assertNotNull(bounds);
    float textX = Float.NaN;
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && "Firestorm".equals(cmd.text)) {
        textX = cmd.x;
      }
    }
    assertTrue(textX == textX, "chip must draw its label");
    float textAdvance = Math.max(UiSession.MIN_HIT, "Firestorm".length() * 8f);
    float cap = bounds.height * 0.5f;
    assertTrue(
        textX + 0.01f >= bounds.x + cap,
        "chip label must sit inside the fill, past the left cap");
    assertTrue(
        textX + textAdvance <= bounds.x + bounds.width - cap + 0.01f,
        "chip label must stay inside the fill, before the right cap");
  }

  @Test
  void constrainedVerticalChipKeepsTheLabelInsideTheFill() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults().withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f));
    kit.setViewport(80, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Firestorm");
    RadioGroup chips = kit.radioGroup("chips");
    Radio fire = kit.radio("fire", "Firestorm").variation("chip");
    chips.add(fire);
    kit.layout();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    UiBounds bounds = fire.bounds();
    assertNotNull(bounds);
    float textX = Float.NaN;
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && "Firestorm".equals(cmd.text)) {
        textX = cmd.x;
      }
    }
    assertTrue(textX == textX, "chip must draw its label");
    float textAdvance = Math.max(UiSession.MIN_HIT, "Firestorm".length() * 8f);
    float cap = bounds.height * 0.5f;
    assertTrue(
        bounds.width + 0.01f >= textAdvance + bounds.height,
        "constrained chip must keep the pill width the label needs");
    assertTrue(
        textX + 0.01f >= bounds.x + cap,
        "constrained chip label must sit inside the fill, past the left cap");
    assertTrue(
        textX + textAdvance <= bounds.x + bounds.width - cap + 0.01f,
        "constrained chip label must stay inside the fill, before the right cap");
  }

  @Test
  void selectedChipPaintsADifferentColorThanUnselectedChips() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme = Theme.defaults().withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Firestorm", "Ice shard");
    RadioGroup chips = kit.radioGroup("chips");
    Radio fire = kit.radio("fire", "Firestorm").variation("chip");
    Radio ice = kit.radio("ice", "Ice shard").variation("chip");
    chips.add(fire);
    chips.add(ice);
    chips.selected("fire");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, theme.selectedR, theme.selectedG, theme.selectedB, theme.selectedA),
        "selected chip must change color to show it is selected");
    assertTrue(
        containsFilledColor(draw2d, 0.72f, 0.28f, 0.18f, 1f),
        "unselected chip must keep the Theme chip fill");
  }

  @Test
  void authoredChipSelectedFillPaintsWhenTheChipIsSelected() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(
        Theme.defaults()
            .withRadioVariation(
                "chip", 0.72f, 0.28f, 0.18f, 1f, 0.18f, 0.62f, 0.92f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Firestorm", "Ice shard");
    RadioGroup chips = kit.radioGroup("chips");
    Radio fire = kit.radio("fire", "Firestorm").variation("chip");
    Radio ice = kit.radio("ice", "Ice shard").variation("chip");
    chips.add(fire);
    chips.add(ice);
    chips.selected("ice");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.18f, 0.62f, 0.92f, 1f),
        "selected chip must paint the authored selected fill");
    assertTrue(
        containsFilledColor(draw2d, 0.72f, 0.28f, 0.18f, 1f),
        "unselected chip must keep the Theme chip fill");
  }

  @Test
  void unknownRadioVariationFailsClosedOnLayoutAndDraw() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy");
    RadioGroup tier = kit.radioGroup("tier");
    Radio easy = kit.radio("easy", "Easy").variation("chip");
    tier.add(easy);
    tier.selected("easy");

    EngineException layout =
        assertThrows(EngineException.class, kit::layout, "unknown Radio variation must fail at layout");
    assertTrue(layout.getMessage().contains("chip"));

    FakeUiKit drawKit = new FakeUiKit();
    drawKit.setTheme(Theme.defaults());
    drawKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(drawKit, "Easy");
    RadioGroup drawTier = drawKit.radioGroup("tier");
    Radio drawEasy = drawKit.radio("easy", "Easy");
    drawTier.add(drawEasy);
    drawTier.selected("easy");
    drawKit.layout();
    drawEasy.variation("chip");

    FakeDraw2D draw2d = new FakeDraw2D();
    EngineException draw =
        assertThrows(
            EngineException.class,
            () -> drawKit.draw(draw2d, hudFont()),
            "unknown Radio variation must fail at draw");
    assertTrue(draw.getMessage().contains("chip"));
  }

  @Test
  void unsetLabelColorStaysWhiteAndRecordsDrawLabel() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Miss", 32f);
    kit.label("miss", "Miss");
    kit.layout();
    kit.clearCommands();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_LABEL, "miss"));
    assertTrue(labelTextIsWhite(ui, "Miss"), "unset Label color must stay white");
  }

  @Test
  void labelFillPaintsBehindTextAndLabelStaysOutOfFocusRing() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Miss", 32f);
    kit.seedMeasureAdvance("Play", 48f);
    Label miss = kit.label("miss", "Miss").fill(0.2f, 0.1f, 0.1f, 1f);
    Button play = kit.button("play", "Play");
    VBox box = kit.vbox("box");
    box.add(miss);
    box.add(play);
    kit.focusScope().add(play);
    kit.layout();
    kit.clearCommands();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.2f, 0.1f, 0.1f, 1f),
        "Label fill must paint behind Miss");
    assertFalse(miss instanceof Focusable);
    UiHit hit = kit.hit(miss.bounds().centerX(), miss.bounds().centerY());
    assertFalse(hit.activated());
    assertEquals("play", kit.focusScope().focusedId());
  }

  @Test
  void labelVariationPaintsCaptionBannerAndPracticeAndTitleKeepsSize() {
    Theme theme =
        Theme.defaults()
            .withLabelVariation(
                "caption", 0.7f, 0.7f, 0.75f, 1f, 0.1f, 0.1f, 0.12f, 1f)
            .withLabelVariation(
                "banner", 1f, 0.92f, 0.4f, 1f, 0.35f, 0.18f, 0.08f, 1f)
            .withLabelVariation(
                "practice", 0.4f, 0.9f, 0.55f, 1f, 0.08f, 0.22f, 0.12f, 1f);
    DefaultUiKit kit = new DefaultUiKit();
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);

    Label caption = kit.label("caption", "Caption").variation("caption");
    Label banner = kit.label("banner", "Banner").variation("banner");
    Label practice = kit.label("practice", "Practice").variation("practice").role(TextStyle.Role.TITLE);
    VBox box = kit.vbox("skins");
    box.add(caption);
    box.add(banner);
    box.add(practice);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    assertTrue(containsFilledColor(draw2d, 0.1f, 0.1f, 0.12f, 1f), "caption fill");
    assertTrue(containsFilledColor(draw2d, 0.35f, 0.18f, 0.08f, 1f), "banner fill");
    assertTrue(containsFilledColor(draw2d, 0.08f, 0.22f, 0.12f, 1f), "practice fill");
    assertTrue(labelTextColor(ui, "Caption", 0.7f, 0.7f, 0.75f, 1f), "caption color");
    assertTrue(labelTextColor(ui, "Banner", 1f, 0.92f, 0.4f, 1f), "banner color");
    assertTrue(labelTextColor(ui, "Practice", 0.4f, 0.9f, 0.55f, 1f), "practice color");
    assertEquals(theme.title.size, drawSize(ui, "Practice"), 0.01f, "TITLE still changes text size");
    assertEquals(theme.body.size, drawSize(ui, "Caption"), 0.01f, "caption stays body size");
  }

  @Test
  void unknownLabelVariationFailsClosedOnLayoutAndDraw() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Miss", 32f);
    kit.label("miss", "Miss").variation("banner");

    EngineException layout =
        assertThrows(
            EngineException.class, kit::layout, "unknown Label variation must fail at layout");
    assertTrue(layout.getMessage().contains("banner"));

    FakeUiKit drawKit = new FakeUiKit();
    drawKit.setTheme(Theme.defaults());
    drawKit.setViewport(400, 600, Insets.ZERO, 1f);
    drawKit.seedMeasureAdvance("Miss", 32f);
    Label miss = drawKit.label("miss", "Miss");
    drawKit.layout();
    miss.variation("banner");
    FakeDraw2D draw2d = new FakeDraw2D();
    EngineException draw =
        assertThrows(
            EngineException.class,
            () -> drawKit.draw(draw2d, hudFont()),
            "unknown Label variation must fail at draw");
    assertTrue(draw.getMessage().contains("banner"));
  }

  @Test
  void restyleCopiersKeepAuthoredRadioAndLabelMapsWithoutReauthoring() {
    Theme authored =
        Theme.defaults()
            .withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f)
            .withLabelVariation(
                "caption", 0.7f, 0.7f, 0.75f, 1f, 0.1f, 0.1f, 0.12f, 1f);
    Theme copied =
        authored
            .withPanelNine("ui/panel.png", 8f, 8f, 8f, 8f)
            .withHoverPressed(0.11f, 0.22f, 0.33f, 0.44f, 0.55f, 0.66f, 0.77f, 0.88f);

    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(copied);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Caption");
    RadioGroup tier = kit.radioGroup("tier");
    Radio easy = kit.radio("easy", "Easy").variation("chip");
    tier.add(easy);
    kit.label("cap", "Caption").variation("caption");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.72f, 0.28f, 0.18f, 1f),
        "chip fill must survive withPanelNine and withHoverPressed");
    assertTrue(
        containsFilledColor(draw2d, 0.1f, 0.1f, 0.12f, 1f),
        "caption fill must survive withPanelNine and withHoverPressed");
  }

  @Test
  void restyleCopiersKeepAuthoredRadioAndLabelVariations() {
    Theme authored =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f)
            .withRadioVariation("chip", 0.72f, 0.28f, 0.18f, 1f)
            .withLabelVariation(
                "caption", 0.7f, 0.7f, 0.75f, 1f, 0.1f, 0.1f, 0.12f, 1f);
    Theme copied =
        authored
            .withPanelNine("ui/panel.png", 8f, 8f, 8f, 8f)
            .withHoverPressed(0.11f, 0.22f, 0.33f, 0.44f, 0.55f, 0.66f, 0.77f, 0.88f)
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);

    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(copied);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Caption");
    RadioGroup tier = kit.radioGroup("tier");
    Radio easy = kit.radio("easy", "Easy").variation("chip");
    tier.add(easy);
    kit.label("cap", "Caption").variation("caption");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.72f, 0.28f, 0.18f, 1f),
        "chip fill must survive withPanelNine, withHoverPressed, and withButtonVariation");
    assertTrue(
        containsFilledColor(draw2d, 0.1f, 0.1f, 0.12f, 1f),
        "caption fill must survive withPanelNine, withHoverPressed, and withButtonVariation");
  }

  @Test
  void horizontalWithoutWrapPacksRadiosOnOneRow() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(200, 600, Insets.ZERO, 1f);
    seedAllText(kit, "");
    RadioGroup pills = kit.radioGroup("pills");
    Radio a = kit.radio("pill-a", "");
    Radio b = kit.radio("pill-b", "");
    Radio c = kit.radio("pill-c", "");
    Radio d = kit.radio("pill-d", "");
    pills.add(a);
    pills.add(b);
    pills.add(c);
    pills.add(d);
    pills.orientation(RadioGroup.Orientation.HORIZONTAL);
    kit.layout();

    assertEquals(a.bounds().y, b.bounds().y, 0.01f);
    assertEquals(a.bounds().y, c.bounds().y, 0.01f);
    assertEquals(a.bounds().y, d.bounds().y, 0.01f);
    assertTrue(b.bounds().x > a.bounds().x);
    assertTrue(c.bounds().x > b.bounds().x);
    assertTrue(d.bounds().x > c.bounds().x);
  }

  @Test
  void defaultRadioGroupStacksRadiosVertically() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice", "Tactician");
    RadioGroup tier = kit.radioGroup("tier");
    Radio novice = kit.radio("novice", "Novice");
    Radio tact = kit.radio("tact", "Tactician");
    tier.add(novice);
    tier.add(tact);
    tier.selected("novice");
    kit.layout();

    assertTrue(tact.bounds().y > novice.bounds().y, "Tactician sits below Novice");
    assertEquals(novice.bounds().x, tact.bounds().x, 0.01f);
  }

  @Test
  void laterButtonAndRadioTextStayWhiteAfterAnExplicitColorLabel() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Miss", 32f);
    kit.seedMeasureAdvance("Play", 48f);
    seedAllText(kit, "Easy");
    Label miss = kit.label("miss", "Miss").color(0.9f, 0.55f, 0.15f, 1f);
    Button play = kit.button("play", "Play");
    RadioGroup tier = kit.radioGroup("tier");
    Radio easy = kit.radio("easy", "Easy");
    tier.add(easy);
    tier.selected("easy");
    VBox box = kit.vbox("box");
    box.add(miss);
    box.add(play);
    box.add(tier);
    kit.layout();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    assertTrue(
        labelTextColor(ui, "Miss", 0.9f, 0.55f, 0.15f, 1f),
        "Label with explicit color must still paint that color");
    assertTrue(
        labelTextIsWhite(ui, "Play"),
        "Button text after a colored Label must stay kit-default white");
    assertTrue(
        labelTextIsWhite(ui, "Easy"),
        "Radio text after a colored Label must stay kit-default white");
  }

  @Test
  void explicitLabelColorPaintsTheAuthoredTextColor() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Miss", 32f);
    kit.label("miss", "Miss").color(0.9f, 0.2f, 0.2f, 1f);
    kit.layout();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    assertTrue(labelTextColor(ui, "Miss", 0.9f, 0.2f, 0.2f, 1f), "Label.color must paint the text");
  }

  static boolean labelTextColor(
      FakeUi ui, String text, float r, float g, float b, float a) {
    float cr = 1f;
    float cg = 1f;
    float cb = 1f;
    float ca = 1f;
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.SET_COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.a;
      } else if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return close(cr, r) && close(cg, g) && close(cb, b) && close(ca, a);
      }
    }
    return false;
  }

  private static float drawSize(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return cmd.sizePx;
      }
    }
    return Float.NaN;
  }

  static boolean labelTextIsWhite(FakeUi ui, String text) {
    float r = 1f;
    float g = 1f;
    float b = 1f;
    float a = 1f;
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.SET_COLOR) {
        r = cmd.r;
        g = cmd.g;
        b = cmd.b;
        a = cmd.a;
      } else if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return close(r, 1f) && close(g, 1f) && close(b, 1f) && close(a, 1f);
      }
    }
    return false;
  }

  private static boolean containsDraw(
      List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static Font hudFont() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    return ui.createFont("fonts/hud.fnt");
  }

  static boolean filledCovers(
      FakeDraw2D draw2d, float px, float py, float r, float g, float b, float a) {
    DrawMode mode = null;
    float cr = Float.NaN;
    float cg = Float.NaN;
    float cb = Float.NaN;
    float ca = Float.NaN;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.alpha;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && cmd.x2 > 0.5f
          && cmd.y2 > 0.5f
          && close(cr, r)
          && close(cg, g)
          && close(cb, b)
          && close(ca, a)
          && px >= cmd.x1
          && px <= cmd.x1 + cmd.x2
          && py >= cmd.y1
          && py <= cmd.y1 + cmd.y2) {
        return true;
      }
    }
    return false;
  }

  static boolean containsFilledColor(
      FakeDraw2D draw2d, float r, float g, float b, float a) {
    DrawMode mode = null;
    float cr = Float.NaN;
    float cg = Float.NaN;
    float cb = Float.NaN;
    float ca = Float.NaN;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.alpha;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && close(cr, r)
          && close(cg, g)
          && close(cb, b)
          && close(ca, a)) {
        return true;
      }
    }
    return false;
  }

  private static boolean close(float a, float b) {
    return Math.abs(a - b) < 0.0001f;
  }

  private static void assertMinHit(UiBounds b) {
    assertNotNull(b);
    assertTrue(b.width >= UiSession.MIN_HIT - 0.01f, "width " + b.width);
    assertTrue(b.height >= UiSession.MIN_HIT - 0.01f, "height " + b.height);
  }

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }
}
