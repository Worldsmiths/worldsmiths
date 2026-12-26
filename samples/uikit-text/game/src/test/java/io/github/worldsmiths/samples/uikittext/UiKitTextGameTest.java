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
                    + "uikit_text.progress,Load\n"
                    + "uikit_text.section_buttons,Buttons\n"
                    + "uikit_text.btn_default,Default\n"
                    + "uikit_text.btn_ghost,Ghost\n"
                    + "uikit_text.btn_selected,Selected\n"
                    + "uikit_text.btn_disabled,Disabled\n"
                    + "uikit_text.btn_icon,Icon\n"
                    + "uikit_text.btn_icon_tint,Icon tint\n"
                    + "uikit_text.section_images,Images\n"
                    + "uikit_text.image_default,Default white tint\n"
                    + "uikit_text.image_tinted,Explicit tint\n"
                    + "uikit_text.section_color_rects,ColorRects\n"
                    + "uikit_text.color_rect,Rectangle\n"
                    + "uikit_text.color_circle,Circle\n"
                    + "uikit_text.section_radios,Wrap chips\n"
                    + "uikit_text.chip_fire,Fire\n"
                    + "uikit_text.chip_ice,Ice\n"
                    + "uikit_text.chip_volt,Volt\n"
                    + "uikit_text.chip_wind,Wind\n"
                    + "uikit_text.chip_earth,Earth\n"
                    + "uikit_text.chip_light,Light\n"
                    + "uikit_text.chip_dark,Dark\n"
                    + "uikit_text.chip_aqua,Aqua\n"
                    + "uikit_text.chip_metal,Metal\n"
                    + "uikit_text.chip_wood,Wood\n"
                    + "uikit_text.chip_sand,Sand\n"
                    + "uikit_text.chip_mist,Mist\n"
                    + "uikit_text.section_labels,Labels\n"
                    + "uikit_text.label_unset,Unset white label\n"
                    + "uikit_text.label_caption,Caption\n"
                    + "uikit_text.label_banner,Banner\n"
                    + "uikit_text.label_practice,Practice\n"
                    + "uikit_text.label_explicit,Explicit color and fill\n"
                    + "uikit_text.section_widgets,Kit widgets\n"
                    + "uikit_text.hbox_left,HBox left\n"
                    + "uikit_text.hbox_right,HBox right\n"
                    + "uikit_text.drop_easy,Easy\n"
                    + "uikit_text.drop_hard,Hard\n"
                    + "uikit_text.list_alpha,Alpha\n"
                    + "uikit_text.list_beta,Beta\n"
                    + "uikit_text.list_gamma,Gamma\n"
                    + "uikit_text.tab_one,One\n"
                    + "uikit_text.tab_two,Two\n"
                    + "uikit_text.tab_one_body,Tab one page\n"
                    + "uikit_text.tab_two_body,Tab two page\n"
                    + "uikit_text.modal_open,Open modal\n"
                    + "uikit_text.modal_body,Modal overlay body\n"
                    + "uikit_text.modal_dismiss,Close\n"
                    + "uikit_text.dock_label,Docked strip\n";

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
        assertGallerySkinAndWidgetCreates(kit);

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
    void galleryCreatesSkinSectionsAndPreviouslyMissingWidgets() {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        FakeUiKit kit = services.uiKit();

        assertGallerySkinAndWidgetCreates(kit);
        assertEquals(
                UiKitTextGame.ID_PLAYER_NAME,
                kit.focusScope().focusedId(),
                "name TextField should start focused");

        FakeUiKit.Command easy = layoutOf(kit, UiKitTextGame.ID_DIFF_EASY);
        FakeUiKit.Command hard = layoutOf(kit, UiKitTextGame.ID_DIFF_HARD);
        assertTrue(easy.y < hard.y, "Easy and Hard radios stay stacked vertically");

        FakeUiKit.Command firstChip = layoutOf(kit, UiKitTextGame.ID_CHIP_FIRE);
        FakeUiKit.Command lastChip = layoutOf(kit, UiKitTextGame.ID_CHIP_MIST);
        assertTrue(
                lastChip.y > firstChip.y,
                "wrap chip RadioGroup must pack onto more than one row at gallery width");

        FakeUiKit.Command dock = layoutOf(kit, UiKitTextGame.ID_DOCK_STRIP);
        FakeUiKit.Command scroll = layoutOf(kit, UiKitTextGame.ID_SCROLL);
        assertTrue(
                dock.y >= scroll.y + scroll.height - 0.5f,
                "docked strip is a root band under the gallery Scroll");

        kit.clearCommands();
        services.input().type("café");
        game.update(0.016f);
        assertEquals("café", game.nameField().text());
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

    private static void assertGallerySkinAndWidgetCreates(FakeUiKit kit) {
        String[] ids =
                new String[] {
                    UiKitTextGame.ID_SECTION_BUTTONS,
                    UiKitTextGame.ID_BTN_DEFAULT,
                    UiKitTextGame.ID_BTN_GHOST,
                    UiKitTextGame.ID_BTN_SELECTED,
                    UiKitTextGame.ID_BTN_DISABLED,
                    UiKitTextGame.ID_BTN_ICON,
                    UiKitTextGame.ID_BTN_ICON_TINT,
                    UiKitTextGame.ID_SECTION_IMAGES,
                    UiKitTextGame.ID_IMAGE_DEFAULT,
                    UiKitTextGame.ID_IMAGE_TINTED,
                    UiKitTextGame.ID_SECTION_COLOR_RECTS,
                    UiKitTextGame.ID_COLOR_RECT,
                    UiKitTextGame.ID_COLOR_CIRCLE,
                    UiKitTextGame.ID_SECTION_RADIOS,
                    UiKitTextGame.ID_CHIP_GROUP,
                    UiKitTextGame.ID_CHIP_FIRE,
                    UiKitTextGame.ID_CHIP_ICE,
                    UiKitTextGame.ID_CHIP_VOLT,
                    UiKitTextGame.ID_CHIP_WIND,
                    UiKitTextGame.ID_CHIP_EARTH,
                    UiKitTextGame.ID_CHIP_LIGHT,
                    UiKitTextGame.ID_CHIP_DARK,
                    UiKitTextGame.ID_CHIP_AQUA,
                    UiKitTextGame.ID_CHIP_METAL,
                    UiKitTextGame.ID_CHIP_WOOD,
                    UiKitTextGame.ID_CHIP_SAND,
                    UiKitTextGame.ID_CHIP_MIST,
                    UiKitTextGame.ID_SECTION_LABELS,
                    UiKitTextGame.ID_LABEL_UNSET,
                    UiKitTextGame.ID_LABEL_CAPTION,
                    UiKitTextGame.ID_LABEL_BANNER,
                    UiKitTextGame.ID_LABEL_PRACTICE,
                    UiKitTextGame.ID_LABEL_EXPLICIT,
                    UiKitTextGame.ID_SECTION_WIDGETS,
                    UiKitTextGame.ID_HBOX_SPACER,
                    UiKitTextGame.ID_SPACER,
                    UiKitTextGame.ID_DROPDOWN,
                    UiKitTextGame.ID_LIST,
                    UiKitTextGame.ID_TABS,
                    UiKitTextGame.ID_MODAL_OPEN,
                    UiKitTextGame.ID_MODAL,
                    UiKitTextGame.ID_DOCK_STRIP,
                    UiKitTextGame.ID_DOCK_FILL
                };
        for (String id : ids) {
            assertTrue(containsCreate(kit.commands(), id), "gallery must CREATE " + id);
        }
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
        services.textures().putTexture(UiKitTextGame.GALLERY_ICON);

        FakeLocalization loc = services.localization();
        Map<String, String> en = galleryEnglish();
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
                "Buttons",
                "Default",
                "Ghost",
                "Selected",
                "Disabled",
                "Icon",
                "Icon tint",
                "Images",
                "Default white tint",
                "Explicit tint",
                "ColorRects",
                "Rectangle",
                "Circle",
                "Wrap chips",
                "Fire",
                "Ice",
                "Volt",
                "Wind",
                "Earth",
                "Light",
                "Dark",
                "Aqua",
                "Metal",
                "Wood",
                "Sand",
                "Mist",
                "Labels",
                "Unset white label",
                "Caption",
                "Banner",
                "Practice",
                "Explicit color and fill",
                "Kit widgets",
                "HBox left",
                "HBox right",
                "Alpha",
                "Beta",
                "Gamma",
                "One",
                "Two",
                "Tab one page",
                "Tab two page",
                "Open modal",
                "Modal overlay body",
                "Close",
                "Docked strip",
                "café",
                "");
        return services;
    }

    private static Map<String, String> galleryEnglish() {
        Map<String, String> en = new HashMap<String, String>();
        en.put("uikit_text.title", "UiKit Text");
        en.put("uikit_text.name", "Name");
        en.put("uikit_text.music", "Music");
        en.put("uikit_text.volume", "Volume");
        en.put("uikit_text.hints", "Hints");
        en.put("uikit_text.diff_easy", "Easy");
        en.put("uikit_text.diff_hard", "Hard");
        en.put("uikit_text.progress", "Load");
        en.put("uikit_text.section_buttons", "Buttons");
        en.put("uikit_text.btn_default", "Default");
        en.put("uikit_text.btn_ghost", "Ghost");
        en.put("uikit_text.btn_selected", "Selected");
        en.put("uikit_text.btn_disabled", "Disabled");
        en.put("uikit_text.btn_icon", "Icon");
        en.put("uikit_text.btn_icon_tint", "Icon tint");
        en.put("uikit_text.section_images", "Images");
        en.put("uikit_text.image_default", "Default white tint");
        en.put("uikit_text.image_tinted", "Explicit tint");
        en.put("uikit_text.section_color_rects", "ColorRects");
        en.put("uikit_text.color_rect", "Rectangle");
        en.put("uikit_text.color_circle", "Circle");
        en.put("uikit_text.section_radios", "Wrap chips");
        en.put("uikit_text.chip_fire", "Fire");
        en.put("uikit_text.chip_ice", "Ice");
        en.put("uikit_text.chip_volt", "Volt");
        en.put("uikit_text.chip_wind", "Wind");
        en.put("uikit_text.chip_earth", "Earth");
        en.put("uikit_text.chip_light", "Light");
        en.put("uikit_text.chip_dark", "Dark");
        en.put("uikit_text.chip_aqua", "Aqua");
        en.put("uikit_text.chip_metal", "Metal");
        en.put("uikit_text.chip_wood", "Wood");
        en.put("uikit_text.chip_sand", "Sand");
        en.put("uikit_text.chip_mist", "Mist");
        en.put("uikit_text.section_labels", "Labels");
        en.put("uikit_text.label_unset", "Unset white label");
        en.put("uikit_text.label_caption", "Caption");
        en.put("uikit_text.label_banner", "Banner");
        en.put("uikit_text.label_practice", "Practice");
        en.put("uikit_text.label_explicit", "Explicit color and fill");
        en.put("uikit_text.section_widgets", "Kit widgets");
        en.put("uikit_text.hbox_left", "HBox left");
        en.put("uikit_text.hbox_right", "HBox right");
        en.put("uikit_text.drop_easy", "Easy");
        en.put("uikit_text.drop_hard", "Hard");
        en.put("uikit_text.list_alpha", "Alpha");
        en.put("uikit_text.list_beta", "Beta");
        en.put("uikit_text.list_gamma", "Gamma");
        en.put("uikit_text.tab_one", "One");
        en.put("uikit_text.tab_two", "Two");
        en.put("uikit_text.tab_one_body", "Tab one page");
        en.put("uikit_text.tab_two_body", "Tab two page");
        en.put("uikit_text.modal_open", "Open modal");
        en.put("uikit_text.modal_body", "Modal overlay body");
        en.put("uikit_text.modal_dismiss", "Close");
        en.put("uikit_text.dock_label", "Docked strip");
        return en;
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
