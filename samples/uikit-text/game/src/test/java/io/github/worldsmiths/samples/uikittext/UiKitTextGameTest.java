package io.github.worldsmiths.samples.uikittext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.TextField;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Gallery Fake E2E (AC8 / V8 / M7): focus name TextField → Fake type → value / Kind.TEXT /
 * DRAW_TEXTFIELD, with existing widgets present beside the field.
 */
class UiKitTextGameTest {

    private static final String PACKAGED_CSV =
            "key,en\n"
                    + "uikit_text.title,UiKit Text\n"
                    + "uikit_text.name,Name\n"
                    + "uikit_text.music,Music\n"
                    + "uikit_text.volume,Volume\n"
                    + "uikit_text.hints,Hints\n"
                    + "uikit_text.diff_easy,Easy\n"
                    + "uikit_text.diff_hard,Hard\n"
                    + "uikit_text.progress,Load\n";

    @Test
    void focusNameFieldFakeTypeAssertsTextValueDrawAndSiblingWidgets() {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);

        FakeUiKit kit = services.uiKit();
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_PLAYER_NAME),
                "gallery must CREATE TextField player_name");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_HUD_PANEL),
                "gallery must CREATE Panel");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_WIDGET_GRID),
                "gallery must CREATE Grid");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_MUSIC_TOGGLE),
                "gallery must CREATE Toggle beside TextField");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_VOLUME_SLIDER),
                "gallery must CREATE Slider beside TextField");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_HINTS_CHECKBOX),
                "gallery must CREATE CheckBox beside TextField");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_DIFF_EASY),
                "gallery must CREATE Radio beside TextField");
        FakeUiKit.Command easy = layoutOf(kit, UiKitTextGame.ID_DIFF_EASY);
        FakeUiKit.Command hard = layoutOf(kit, UiKitTextGame.ID_DIFF_HARD);
        assertNotNull(easy);
        assertNotNull(hard);
        assertTrue(easy.y < hard.y, "Easy and Hard radios stay stacked vertically");
        assertTrue(
                containsCreate(kit.commands(), UiKitTextGame.ID_LOAD_PROGRESS),
                "gallery must CREATE Progress beside TextField");

        assertEquals(
                UiKitTextGame.ID_PLAYER_NAME,
                kit.focusScope().focusedId(),
                "name TextField should start focused");
        assertNotNull(game.nameField());
        assertTrue(
                services.input().isTextFocusRequested(),
                "focused TextField must request text focus on bound Input");

        kit.clearCommands();
        services.input().type("café");
        game.update(0.016f);

        assertEquals("café", game.nameField().text());
        assertTrue(
                containsText(kit.commands(), UiKitTextGame.ID_PLAYER_NAME, "café"),
                "Fake must record Kind.TEXT after UiText.poll drains chars");

        kit.clearCommands();
        game.renderOverlay();
        assertTrue(
                containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_TEXTFIELD),
                "overlay draw must record DRAW_TEXTFIELD");
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_TOGGLE));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_SLIDER));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_CHECKBOX));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_RADIO));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PROGRESS));
    }

    @Test
    void selectionHomeEndDeleteFieldScrollAndHoldRepeat() {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        FakeUiKit kit = services.uiKit();
        kit.bindClock(services.clock());
        game.renderOverlay();

        TextField name = game.nameField();
        name.text("café").caret(4);
        services.clock().setTotal(0f);

        services.input().setKeyDown(Key.SHIFT_LEFT, true);
        services.actions().setKeyDown(Key.SHIFT_LEFT, true);
        services.actions().setKeyDown(Key.LEFT, true);
        services.actions().tick();
        game.update(0.016f);
        assertEquals(3, name.caret(), "Shift+Left extends selection");
        assertEquals(4, name.selectionAnchor());

        services.input().beginFrame();
        services.actions().tick();
        services.input().setKeyDown(Key.SHIFT_LEFT, false);
        services.actions().setKeyDown(Key.SHIFT_LEFT, false);
        services.actions().setKeyDown(Key.LEFT, false);
        services.input().setKeyDown(Key.HOME, true);
        game.update(0.016f);
        assertEquals(0, name.caret(), "Home moves the caret to the start");

        services.input().beginFrame();
        services.input().setKeyDown(Key.HOME, false);
        services.input().setKeyDown(Key.END, true);
        game.update(0.016f);
        assertEquals(4, name.caret(), "End moves the caret to the end");

        services.input().beginFrame();
        services.input().setKeyDown(Key.END, false);
        name.caret(2);
        services.input().setKeyDown(Key.DELETE, true);
        game.update(0.016f);
        assertEquals("caé", name.text(), "Delete removes the character after the caret");

        services.input().beginFrame();
        services.input().setKeyDown(Key.DELETE, false);
        String longValue = "abcdefghijklmnopqrstuvwxyz0123456789ABCD";
        name.text(longValue).caret(longValue.length());
        kit.clearCommands();
        game.renderOverlay();
        assertEquals(longValue, name.text());
        assertEquals(longValue.length(), name.caret());
        assertTrue(
                containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_TEXTFIELD),
                "long focused value still draws the field");

        services.input().beginFrame();
        name.text("abcd").caret(4);
        services.clock().setTotal(0f);
        services.input().setKeyDown(Key.BACKSPACE, true);
        game.update(0.016f);
        assertEquals("abc", name.text());
        services.input().beginFrame();
        services.clock().setTotal(0.40f);
        game.update(0.016f);
        assertEquals("ab", name.text(), "held Backspace repeats at 400 ms");
    }

    @Test
    void densityTwoScalesGalleryLeavesAndKeepsPanelOnGraphicsSize() {
        FakeEngineServices atOne = seededServices();
        atOne.graphics().setDensity(1f);
        UiKitTextGame gameOne = new UiKitTextGame();
        gameOne.create(atOne);
        gameOne.renderOverlay();
        FakeUiKit kitOne = atOne.uiKit();

        FakeEngineServices atTwo = seededServices();
        atTwo.graphics().setDensity(2f);
        UiKitTextGame gameTwo = new UiKitTextGame();
        gameTwo.create(atTwo);
        gameTwo.renderOverlay();
        FakeUiKit kitTwo = atTwo.uiKit();

        assertEquals(
                800f,
                layoutOf(kitTwo, UiKitTextGame.ID_HUD_PANEL).width,
                0.5f,
                "panel canvas stays graphics width at density 2");
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_PLAYER_NAME);
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_MUSIC_TOGGLE);
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_VOLUME_SLIDER);
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_HINTS_CHECKBOX);
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_DIFF_EASY);
        assertHeightScaledTwice(kitOne, kitTwo, UiKitTextGame.ID_LOAD_PROGRESS);
    }

    @Test
    void overlayViewportUsesGraphicsSafeInsets() {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command panelAtZero = layoutOf(kit, UiKitTextGame.ID_HUD_PANEL);
        assertEquals(0f, panelAtZero.y, 0.01f, "zero host insets do not pad the HUD panel");
        assertEquals(0f, panelAtZero.x, 0.01f, "zero host insets do not pad the HUD panel");

        services.graphics().setSafeInsets(new Insets(40, 24, 12, 8));
        game.renderOverlay();
        FakeUiKit.Command panel = layoutOf(kit, UiKitTextGame.ID_HUD_PANEL);
        assertEquals(40f, panel.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(24f, panel.x, 0.01f, "left inset comes from Graphics.safeInsets");
    }

    private static void assertHeightScaledTwice(FakeUiKit kitOne, FakeUiKit kitTwo, String id) {
        FakeUiKit.Command one = layoutOf(kitOne, id);
        FakeUiKit.Command two = layoutOf(kitTwo, id);
        assertEquals(one.height * 2f, two.height, 0.5f, id + " height must follow density");
    }

    private static FakeUiKit.Command layoutOf(FakeUiKit kit, String id) {
        FakeUiKit.Command found = null;
        for (FakeUiKit.Command command : kit.commands()) {
            if (command.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(command.id)) {
                found = command;
            }
        }
        assertNotNull(found, "missing LAYOUT for " + id);
        return found;
    }

    private static FakeEngineServices seededServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.files().putInternal(UiKitTextGame.STRINGS_PATH, PACKAGED_CSV);
        services.ui().putFont(UiKitTextGame.HUD_FONT);
        services.textures().putTexture(UiKitTextGame.PANEL_SKIN, 32, 32);

        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("uikit_text.title", "UiKit Text");
        en.put("uikit_text.name", "Name");
        en.put("uikit_text.music", "Music");
        en.put("uikit_text.volume", "Volume");
        en.put("uikit_text.hints", "Hints");
        en.put("uikit_text.diff_easy", "Easy");
        en.put("uikit_text.diff_hard", "Hard");
        en.put("uikit_text.progress", "Load");
        loc.putTable("en", en);

        FakeUiKit uiKit = services.uiKit();
        seedMeasure(
                uiKit,
                "UiKit Text",
                "Name",
                "Music",
                "Volume",
                "Hints",
                "Easy",
                "Hard",
                "Load",
                "café",
                "");
        return services;
    }

    private static void seedMeasure(FakeUiKit uiKit, String... texts) {
        for (String text : texts) {
            uiKit.seedMeasureAdvance(text, Math.max(48f, Math.max(1, text.length()) * 8f));
        }
    }

    private static boolean containsCreate(List<FakeUiKit.Command> commands, String id) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.CREATE && id.equals(command.id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsText(
            List<FakeUiKit.Command> commands, String id, String text) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.TEXT
                    && id.equals(command.id)
                    && text.equals(command.text)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsKind(
            List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }
}
