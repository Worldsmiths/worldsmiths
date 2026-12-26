package io.github.worldsmiths.samples.uikittext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.TextMetrics;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.TextField;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
                    + "uikit_text.chip_fire,Firestorm\n"
                    + "uikit_text.chip_ice,Ice shard\n"
                    + "uikit_text.chip_volt,Volt surge\n"
                    + "uikit_text.chip_wind,Wind gust\n"
                    + "uikit_text.chip_earth,Earth wall\n"
                    + "uikit_text.chip_light,Light beam\n"
                    + "uikit_text.chip_dark,Dark veil\n"
                    + "uikit_text.chip_aqua,Aqua tide\n"
                    + "uikit_text.chip_metal,Metal edge\n"
                    + "uikit_text.chip_wood,Wood root\n"
                    + "uikit_text.chip_sand,Sand dune\n"
                    + "uikit_text.chip_mist,Mist cloud\n"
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
    void galleryCreatesSkinSectionsAndPreviouslyMissingWidgets() throws IOException {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        FakeUiKit kit = services.uiKit();
        kit.bindMeasure(HudBmFont.load());
        kit.setViewport(800, 600, Insets.ZERO, 1f);
        kit.layout();

        assertGallerySkinAndWidgetCreates(kit);
        assertEquals(
                UiKitTextGame.ID_PLAYER_NAME,
                kit.focusScope().focusedId(),
                "name TextField should start focused");

        FakeUiKit.Command easy = layoutOf(kit, UiKitTextGame.ID_DIFF_EASY);
        FakeUiKit.Command hard = layoutOf(kit, UiKitTextGame.ID_DIFF_HARD);
        assertTrue(easy.y < hard.y, "Easy and Hard radios stay stacked vertically");

        assertWrapChipsUseMoreThanOneRow(kit);

        FakeUiKit.Command dock = layoutOf(kit, UiKitTextGame.ID_DOCK_STRIP);
        FakeUiKit.Command scroll = layoutOf(kit, UiKitTextGame.ID_SCROLL);
        assertTrue(
                dock.y >= scroll.y + scroll.height - 0.5f,
                "docked strip is a root band under the gallery Scroll");

        kit.clearCommands();
        services.input().type("café");
        game.update(0.016f);
        assertEquals("café", game.nameField().text());

        FakeUiKit.Command modal = layoutOfOrNull(kit, UiKitTextGame.ID_MODAL);
        assertTrue(modal == null, "gallery modal starts hidden");
    }

    @Test
    void wrapChipsPackOntoMoreThanOneRowWithSampleHudFont() throws IOException {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        FakeUiKit kit = services.uiKit();
        kit.bindMeasure(HudBmFont.load());
        kit.setViewport(800, 600, Insets.ZERO, 1f);
        kit.layout();

        assertWrapChipsUseMoreThanOneRow(kit);
        assertTrue(
                layoutOf(kit, UiKitTextGame.ID_DIFF_EASY).y
                        < layoutOf(kit, UiKitTextGame.ID_DIFF_HARD).y,
                "Easy and Hard radios stay stacked vertically");
        assertEquals(
                UiKitTextGame.ID_PLAYER_NAME,
                kit.focusScope().focusedId(),
                "name TextField should start focused");
    }

    @Test
    void hboxLabelsAndSpacerSitAboveGalleryDropdown() {
        FakeEngineServices services = seededServices();
        UiKitTextGame game = new UiKitTextGame();
        game.create(services);
        game.renderOverlay();
        FakeUiKit kit = services.uiKit();

        FakeUiKit.Command row = layoutOf(kit, UiKitTextGame.ID_HBOX_SPACER);
        FakeUiKit.Command left = layoutOf(kit, "hbox-left-label");
        FakeUiKit.Command spacer = layoutOf(kit, UiKitTextGame.ID_SPACER);
        FakeUiKit.Command right = layoutOf(kit, "hbox-right-label");
        FakeUiKit.Command dropdown = layoutOf(kit, UiKitTextGame.ID_DROPDOWN);

        assertTrue(row.height > 0f, "hbox-spacer row must have positive height, got " + row.height);
        assertTrue(left.height > 0f, "hbox-left-label must have positive height, got " + left.height);
        assertTrue(
                spacer.width >= UiKitTextGame.SPACER_SIZE - 0.01f,
                "gallery-spacer must keep the authored 48 gap, got width " + spacer.width);
        assertTrue(
                right.height > 0f, "hbox-right-label must have positive height, got " + right.height);
        assertTrue(
                left.y + left.height <= dropdown.y + 0.01f,
                "hbox-left-label must sit above gallery-dropdown; left y="
                        + left.y
                        + " h="
                        + left.height
                        + " dropdown y="
                        + dropdown.y);
        assertTrue(
                row.y + row.height <= dropdown.y + 0.01f,
                "hbox-spacer must sit above gallery-dropdown; row y="
                        + row.y
                        + " h="
                        + row.height
                        + " dropdown y="
                        + dropdown.y);
        assertTrue(
                spacer.y + 0.01f >= row.y && spacer.y <= dropdown.y + 0.01f,
                "gallery-spacer must sit in the HBox row above gallery-dropdown");
        assertTrue(
                right.y + right.height <= dropdown.y + 0.01f,
                "hbox-right-label must sit above gallery-dropdown; right y="
                        + right.y
                        + " h="
                        + right.height
                        + " dropdown y="
                        + dropdown.y);
        assertTrue(spacer.x >= left.x + left.width - 0.01f, "spacer sits after the left HBox label");
        assertTrue(right.x >= spacer.x + spacer.width - 0.01f, "right HBox label sits after the spacer");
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

    private static void assertWrapChipsUseMoreThanOneRow(FakeUiKit kit) {
        FakeUiKit.Command firstChip = layoutOf(kit, UiKitTextGame.ID_CHIP_FIRE);
        FakeUiKit.Command lastChip = layoutOf(kit, UiKitTextGame.ID_CHIP_MIST);
        assertTrue(
                firstChip.height >= 48f - 0.01f && firstChip.width >= 48f - 0.01f,
                "wrap chips keep the 48 min-hit floor");
        assertTrue(
                lastChip.height >= 48f - 0.01f && lastChip.width >= 48f - 0.01f,
                "wrap chips keep the 48 min-hit floor");
        assertTrue(
                lastChip.y > firstChip.y,
                "wrap chip RadioGroup must pack onto more than one row at gallery width");
    }

    private static FakeUiKit.Command layoutOf(FakeUiKit kit, String id) {
        FakeUiKit.Command found = layoutOfOrNull(kit, id);
        assertNotNull(found, "missing LAYOUT for " + id);
        return found;
    }

    private static FakeUiKit.Command layoutOfOrNull(FakeUiKit kit, String id) {
        FakeUiKit.Command found = null;
        for (FakeUiKit.Command command : kit.commands()) {
            if (command.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(command.id)) {
                found = command;
            }
        }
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
        en.put("uikit_text.chip_fire", "Firestorm");
        en.put("uikit_text.chip_ice", "Ice shard");
        en.put("uikit_text.chip_volt", "Volt surge");
        en.put("uikit_text.chip_wind", "Wind gust");
        en.put("uikit_text.chip_earth", "Earth wall");
        en.put("uikit_text.chip_light", "Light beam");
        en.put("uikit_text.chip_dark", "Dark veil");
        en.put("uikit_text.chip_aqua", "Aqua tide");
        en.put("uikit_text.chip_metal", "Metal edge");
        en.put("uikit_text.chip_wood", "Wood root");
        en.put("uikit_text.chip_sand", "Sand dune");
        en.put("uikit_text.chip_mist", "Mist cloud");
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

    /**
     * Sample {@code fonts/hud.fnt} measure for gallery wrap. Fake {@code length*8} is wider than the
     * HUD face, so wrap proofs bind this parser instead of those seeds.
     */
    private static final class HudBmFont implements Font {
        private final int faceSize;
        private final int lineHeight;
        private final Map<Integer, Integer> advances;
        private final Map<Long, Integer> kerning;
        private boolean disposed;

        private HudBmFont(
                int faceSize,
                int lineHeight,
                Map<Integer, Integer> advances,
                Map<Long, Integer> kerning) {
            this.faceSize = faceSize;
            this.lineHeight = lineHeight;
            this.advances = advances;
            this.kerning = kerning;
        }

        static HudBmFont load() throws IOException {
            Path fnt = resolveHudFnt();
            List<String> lines = Files.readAllLines(fnt, StandardCharsets.UTF_8);
            int faceSize = 15;
            int lineHeight = 18;
            Map<Integer, Integer> advances = new HashMap<Integer, Integer>();
            Map<Long, Integer> kerning = new HashMap<Long, Integer>();
            for (String line : lines) {
                if (line.startsWith("info ")) {
                    faceSize = intAttr(line, "size", faceSize);
                } else if (line.startsWith("common ")) {
                    lineHeight = intAttr(line, "lineHeight", lineHeight);
                } else if (line.startsWith("char ")) {
                    advances.put(intAttr(line, "id", 0), intAttr(line, "xadvance", 0));
                } else if (line.startsWith("kerning ")) {
                    int first = intAttr(line, "first", 0);
                    int second = intAttr(line, "second", 0);
                    kerning.put(kernKey(first, second), intAttr(line, "amount", 0));
                }
            }
            return new HudBmFont(faceSize, lineHeight, advances, kerning);
        }

        @Override
        public void setColor(float r, float g, float b, float a) {}

        @Override
        public void drawString(String text, float x, float y) {}

        @Override
        public void drawString(String text, float x, float y, float sizePx) {}

        @Override
        public void drawString(String text, float x, float y, float sizePx, float maxWidth) {}

        @Override
        public TextMetrics measure(String text, float sizePx) {
            if (disposed) {
                throw new EngineException("Font is disposed");
            }
            if (!(sizePx > 0f) || !(faceSize > 0)) {
                throw new EngineException("Unusable font measure size");
            }
            float scale = sizePx / (float) faceSize;
            String value = text == null ? "" : text;
            int nativeWidth = 0;
            Integer prev = null;
            for (int i = 0; i < value.length(); i++) {
                int cp = value.charAt(i);
                Integer advance = advances.get(cp);
                nativeWidth += advance == null ? 0 : advance.intValue();
                if (prev != null) {
                    Integer kern = kerning.get(kernKey(prev.intValue(), cp));
                    if (kern != null) {
                        nativeWidth += kern.intValue();
                    }
                }
                prev = Integer.valueOf(cp);
            }
            return new TextMetrics(nativeWidth * scale, lineHeight * scale);
        }

        @Override
        public void dispose() {
            disposed = true;
        }

        private static Path resolveHudFnt() {
            Path cwd = Paths.get("").toAbsolutePath().normalize();
            Path[] candidates =
                    new Path[] {
                        cwd.resolve("../assets/fonts/hud.fnt").normalize(),
                        cwd.resolve("assets/fonts/hud.fnt").normalize(),
                        cwd.resolve("samples/uikit-text/assets/fonts/hud.fnt").normalize()
                    };
            for (Path candidate : candidates) {
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
            throw new EngineException("missing sample fonts/hud.fnt from " + cwd);
        }

        private static int intAttr(String line, String name, int fallback) {
            String token = name + "=";
            int start = line.indexOf(token);
            if (start < 0) {
                return fallback;
            }
            start += token.length();
            int end = start;
            while (end < line.length() && line.charAt(end) != ' ') {
                end++;
            }
            return Integer.parseInt(line.substring(start, end));
        }

        private static long kernKey(int first, int second) {
            return (((long) first) << 32) | (second & 0xffffffffL);
        }
    }
}
