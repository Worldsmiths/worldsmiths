package io.github.worldsmiths.samples.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Headless localization sample: load packaged CSV path, key-bound UiKit + HUD from {@code tr},
 * locale toggle refreshes leaves in place and updates HUD; missing-key leaf resolves to the marked
 * sentinel.
 */
class I18nGameTest {

    private static final String PACKAGED_CSV =
            "key,en,es\n"
                    + "ui.go,Go,Ir\n"
                    + "hud.title,Localization demo,Demostración i18n\n"
                    + "hud.banner,Press L — English,Pulse L — español\n";

    @Test
    void createBindsMeasureBeforeLayoutWhenHudFontExists() {
        FakeEngineServices services = seededServices();
        I18nGame game = new I18nGame();
        game.create(services);

        assertBindMeasureBeforeLayout(services.uiKit().commands());
    }

    @Test
    void createLoadsTableAndPaintsEnglishUiKitAndHud() {
        FakeEngineServices services = seededServices();
        I18nGame game = new I18nGame();
        game.create(services);

        FakeLocalization loc = services.localization();
        List<FakeLocalization.Command> locCommands = loc.commands();
        assertTrue(containsLocKind(locCommands, FakeLocalization.Command.Kind.LOAD));
        assertEquals("en", loc.locale());

        FakeUiKit uiKit = services.uiKit();
        assertTrue(containsUiKitCreate(uiKit.commands(), I18nGame.KIT_TOGGLE_ID));
        assertTrue(containsUiKitCreate(uiKit.commands(), I18nGame.KIT_TITLE_ID));
        assertTrue(containsUiKitCreate(uiKit.commands(), I18nGame.KIT_MISSING_ID));
        assertTrue(containsLocKind(locCommands, FakeLocalization.Command.Kind.MISS));

        uiKit.clearCommands();
        services.ui().clear();
        game.renderOverlay();

        assertTrue(containsUiKitKind(uiKit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON));
        assertTrue(containsUiKitKind(uiKit.commands(), FakeUiKit.Command.Kind.DRAW_LABEL));
        FakeUi.Command hud = lastBannerDrawString(services.ui().commands());
        assertTrue(hud.text.contains("English"), hud.text);
    }

    @Test
    void toggleLocaleRefreshesUiKitInPlaceAndSpanishHudBanner() {
        FakeEngineServices services = seededServices();
        I18nGame game = new I18nGame();
        game.create(services);

        FakeLocalization loc = services.localization();
        FakeUiKit uiKit = services.uiKit();

        loc.clearCommands();
        uiKit.clearCommands();
        services.ui().clear();

        services.input().setKeyDown(Key.L, true);
        game.update(0.016f);
        services.input().setKeyDown(Key.L, false);

        List<FakeLocalization.Command> toggleLoc = loc.commands();
        assertTrue(containsLocKind(toggleLoc, FakeLocalization.Command.Kind.SET_LOCALE));
        assertEquals("es", loc.locale());
        assertEquals(
                0,
                countUiKitKind(uiKit.commands(), FakeUiKit.Command.Kind.CREATE),
                "locale toggle should refresh key-bound leaves without CREATE");
        assertEquals(
                0,
                countUiKitKind(uiKit.commands(), FakeUiKit.Command.Kind.DISPOSE),
                "locale toggle should not dispose UiKit leaves");

        game.renderOverlay();
        List<FakeUi.Command> drawn = services.ui().commands();
        FakeUi.Command hud = lastBannerDrawString(drawn);
        assertTrue(hud.text.contains("español"), hud.text);
        assertTrue(
                containsDrawnText(drawn, "Ir"),
                "toggle button should draw Spanish label after locale switch");
        assertTrue(
                containsDrawnText(drawn, "Demostración i18n"),
                "title label should draw Spanish text after locale switch");
        assertTrue(
                containsDrawnText(drawn, "???demo.missing???"),
                "missing-key label should draw sentinel after locale switch");
    }

    @Test
    void missingKeyLabelUsesSentinelText() {
        FakeEngineServices services = seededServices();
        I18nGame game = new I18nGame();
        game.create(services);

        FakeLocalization loc = services.localization();
        assertEquals("???demo.missing???", loc.tr(I18nGame.KEY_DEMO_MISSING));
        assertTrue(
                containsLocMiss(loc.commands(), I18nGame.KEY_DEMO_MISSING),
                "sentinel key should record MISS");

        services.ui().clear();
        game.renderOverlay();
        assertTrue(
                containsDrawnText(services.ui().commands(), "???demo.missing???"),
                "missing-key UiKit label should paint sentinel text");
    }

    @Test
    void overlayViewportUsesGraphicsSafeInsets() {
        FakeEngineServices services = seededServices();
        I18nGame game = new I18nGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command titleAtZero = lastLayout(kit.commands(), I18nGame.KIT_TITLE_ID);
        assertNotNull(titleAtZero);

        services.graphics().setSafeInsets(new Insets(40, 24, 12, 8));
        game.renderOverlay();
        FakeUiKit.Command title = lastLayout(kit.commands(), I18nGame.KIT_TITLE_ID);
        assertNotNull(title);
        assertEquals(
                titleAtZero.y + 40f, title.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(
                titleAtZero.x + 24f, title.x, 0.01f, "left inset comes from Graphics.safeInsets");
    }

    @Test
    void overlayViewportUsesGraphicsDensityAsUiScale() {
        FakeEngineServices atOne = seededServices();
        atOne.graphics().setDensity(1f);
        I18nGame gameOne = new I18nGame();
        gameOne.create(atOne);
        gameOne.renderOverlay();

        FakeEngineServices atTwo = seededServices();
        atTwo.graphics().setDensity(2f);
        I18nGame gameTwo = new I18nGame();
        gameTwo.create(atTwo);
        gameTwo.renderOverlay();

        FakeUiKit.Command toggleOne = lastLayout(atOne.uiKit().commands(), I18nGame.KIT_TOGGLE_ID);
        FakeUiKit.Command toggleTwo = lastLayout(atTwo.uiKit().commands(), I18nGame.KIT_TOGGLE_ID);
        assertNotNull(toggleOne);
        assertNotNull(toggleTwo);
        assertEquals(
                toggleOne.height * 2f,
                toggleTwo.height,
                0.5f,
                "toggle height must follow graphics.density() as uiScale");
    }

    private static FakeEngineServices seededServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.files().putInternal(I18nGame.STRINGS_PATH, PACKAGED_CSV);
        services.ui().putFont(I18nGame.HUD_FONT);

        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("ui.go", "Go");
        en.put("hud.title", "Localization demo");
        en.put("hud.banner", "Press L — English");
        Map<String, String> es = new HashMap<String, String>();
        es.put("ui.go", "Ir");
        es.put("hud.title", "Demostración i18n");
        es.put("hud.banner", "Pulse L — español");
        loc.putTable("en", en);
        loc.putTable("es", es);

        FakeUiKit uiKit = services.uiKit();
        uiKit.seedMeasureAdvance("Go", 48f);
        uiKit.seedMeasureAdvance("Ir", 48f);
        uiKit.seedMeasureAdvance("Localization demo", 160f);
        uiKit.seedMeasureAdvance("Demostración i18n", 160f);
        uiKit.seedMeasureAdvance("???demo.missing???", 140f);
        return services;
    }

    private static boolean containsLocKind(
            List<FakeLocalization.Command> commands, FakeLocalization.Command.Kind kind) {
        for (FakeLocalization.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsLocMiss(List<FakeLocalization.Command> commands, String key) {
        for (FakeLocalization.Command command : commands) {
            if (command.kind == FakeLocalization.Command.Kind.MISS && key.equals(command.key)) {
                return true;
            }
        }
        return false;
    }

    /** Production DefaultUiKit requires bindMeasure before layout; Fake records the ritual. */
    private static void assertBindMeasureBeforeLayout(List<FakeUiKit.Command> commands) {
        int bind = -1;
        int layout = -1;
        for (int i = 0; i < commands.size(); i++) {
            FakeUiKit.Command.Kind kind = commands.get(i).kind;
            if (kind == FakeUiKit.Command.Kind.BIND_MEASURE && bind < 0) {
                bind = i;
            }
            if (kind == FakeUiKit.Command.Kind.LAYOUT && layout < 0) {
                layout = i;
            }
        }
        assertTrue(bind >= 0, "create must call bindMeasure when HUD Font exists");
        assertTrue(layout >= 0, "create must layout UiKit");
        assertTrue(bind < layout, "bindMeasure must precede layout");
    }

    private static boolean containsUiKitKind(
            List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static int countUiKitKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
        int n = 0;
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind) {
                n++;
            }
        }
        return n;
    }

    private static boolean containsUiKitCreate(List<FakeUiKit.Command> commands, String id) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.CREATE && id.equals(command.id)) {
                return true;
            }
        }
        return false;
    }

    private static FakeUiKit.Command lastLayout(List<FakeUiKit.Command> commands, String id) {
        FakeUiKit.Command last = null;
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(command.id)) {
                last = command;
            }
        }
        return last;
    }

    private static boolean containsDrawnText(List<FakeUi.Command> commands, String text) {
        for (FakeUi.Command command : commands) {
            if (command.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(command.text)) {
                return true;
            }
        }
        return false;
    }

    /** HUD banner draw from {@link I18nGame#KEY_HUD_BANNER} (excludes UiKit leaf strings). */
    private static FakeUi.Command lastBannerDrawString(List<FakeUi.Command> commands) {
        FakeUi.Command last = null;
        for (FakeUi.Command command : commands) {
            if (command.kind != FakeUi.Command.Kind.DRAW_STRING || command.text == null) {
                continue;
            }
            if (command.text.startsWith("???")) {
                continue;
            }
            if (command.text.contains("Press L") || command.text.contains("Pulse L")) {
                last = command;
            }
        }
        if (last == null) {
            throw new AssertionError("missing Font HUD DRAW_STRING for hud.banner");
        }
        return last;
    }
}