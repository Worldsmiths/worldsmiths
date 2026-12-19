package io.github.worldsmiths.samples.save;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Headless save sample: empty-store defaults, two-session restore via shared Fake map, and
 * unflushed isolation.
 */
class SaveGameTest {

    private static final String PACKAGED_CSV =
            "key,en,es\n"
                    + "hud.title,Save demo,Demostración save\n"
                    + "hud.banner,Press L locale · P progress · S save,Pulse L idioma · P progreso · S guardar\n"
                    + "hud.progress,Progress,Progreso\n"
                    + "ui.save,Save,Guardar\n";

    @Test
    void createBindsMeasureBeforeLayoutWhenHudFontExists() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeEngineServices services = seededServices(durable);
        SaveGame game = new SaveGame();
        game.create(services);

        assertBindMeasureBeforeLayout(services.uiKit().commands());
    }

    @Test
    void emptyStoreCreateUsesDefaultLocaleAndProgressZero() {
        Map<String, Object> durable = new HashMap<String, Object>();
        FakeEngineServices services = seededServices(durable);

        SaveGame game = new SaveGame();
        assertDoesNotThrow(() -> game.create(services));

        assertEquals("en", services.localization().locale());
        assertEquals(0, game.progress());
    }

    @Test
    void flushedSessionRestoresLocaleAndProgressOnNewBag() {
        Map<String, Object> durable = new HashMap<String, Object>();

        FakeEngineServices bagA = seededServices(durable);
        SaveGame sessionA = new SaveGame();
        sessionA.create(bagA);
        sessionA.toggleLocale();
        sessionA.bumpProgress();
        sessionA.bumpProgress();
        sessionA.bumpProgress();
        sessionA.persistNow();

        assertEquals("es", bagA.localization().locale());
        assertEquals(3, sessionA.progress());

        FakeEngineServices bagB = seededServices(durable);
        SaveGame sessionB = new SaveGame();
        sessionB.create(bagB);

        assertEquals("es", bagB.localization().locale());
        assertEquals(3, sessionB.progress());
    }

    @Test
    void unflushedPutsAreNotRestoredOnNewBag() {
        Map<String, Object> durable = new HashMap<String, Object>();

        FakeEngineServices bagA = seededServices(durable);
        SaveGame sessionA = new SaveGame();
        sessionA.create(bagA);
        sessionA.toggleLocale();
        sessionA.bumpProgress();
        sessionA.bumpProgress();
        sessionA.bumpProgress();
        // Intentionally no persistNow() / pause() flush.

        FakeEngineServices bagB = seededServices(durable);
        SaveGame sessionB = new SaveGame();
        sessionB.create(bagB);

        assertEquals("en", bagB.localization().locale());
        assertEquals(0, sessionB.progress());
    }

    @Test
    void pauseFlushesPutsForNextSession() {
        Map<String, Object> durable = new HashMap<String, Object>();

        FakeEngineServices bagA = seededServices(durable);
        SaveGame sessionA = new SaveGame();
        sessionA.create(bagA);
        sessionA.toggleLocale();
        sessionA.bumpProgress();
        sessionA.pause();

        FakeEngineServices bagB = seededServices(durable);
        SaveGame sessionB = new SaveGame();
        sessionB.create(bagB);

        assertEquals("es", bagB.localization().locale());
        assertEquals(1, sessionB.progress());
    }

    @Test
    void overlayViewportUsesGraphicsSafeInsets() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        SaveGame game = new SaveGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command titleAtZero = lastLayout(kit.commands(), SaveGame.KIT_TITLE_ID);
        assertNotNull(titleAtZero);

        services.graphics().setSafeInsets(new Insets(40, 24, 12, 8));
        game.renderOverlay();
        FakeUiKit.Command title = lastLayout(kit.commands(), SaveGame.KIT_TITLE_ID);
        assertNotNull(title);
        assertEquals(
                titleAtZero.y + 40f, title.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(
                titleAtZero.x + 24f, title.x, 0.01f, "left inset comes from Graphics.safeInsets");
    }

    @Test
    void overlayViewportUsesGraphicsDensityAsUiScale() {
        FakeEngineServices atOne = seededServices(new HashMap<String, Object>());
        atOne.graphics().setDensity(1f);
        SaveGame gameOne = new SaveGame();
        gameOne.create(atOne);
        gameOne.renderOverlay();

        FakeEngineServices atTwo = seededServices(new HashMap<String, Object>());
        atTwo.graphics().setDensity(2f);
        SaveGame gameTwo = new SaveGame();
        gameTwo.create(atTwo);
        gameTwo.renderOverlay();

        FakeUiKit.Command saveOne = lastLayout(atOne.uiKit().commands(), SaveGame.KIT_SAVE_ID);
        FakeUiKit.Command saveTwo = lastLayout(atTwo.uiKit().commands(), SaveGame.KIT_SAVE_ID);
        assertNotNull(saveOne);
        assertNotNull(saveTwo);
        assertEquals(
                saveOne.height * 2f,
                saveTwo.height,
                0.5f,
                "Save button height must follow graphics.density() as uiScale");
    }

    private static FakeEngineServices seededServices(Map<String, Object> durable) {
        FakeEngineServices services = new FakeEngineServices(durable);
        services.graphics().setSize(800, 600);
        services.files().putInternal(SaveGame.STRINGS_PATH, PACKAGED_CSV);
        services.ui().putFont(SaveGame.HUD_FONT);

        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("hud.title", "Save demo");
        en.put("hud.banner", "Press L locale · P progress · S save");
        en.put("hud.progress", "Progress");
        en.put("ui.save", "Save");
        Map<String, String> es = new HashMap<String, String>();
        es.put("hud.title", "Demostración save");
        es.put("hud.banner", "Pulse L idioma · P progreso · S guardar");
        es.put("hud.progress", "Progreso");
        es.put("ui.save", "Guardar");
        loc.putTable("en", en);
        loc.putTable("es", es);

        FakeUiKit uiKit = services.uiKit();
        uiKit.seedMeasureAdvance("Save demo", 120f);
        uiKit.seedMeasureAdvance("Demostración save", 160f);
        uiKit.seedMeasureAdvance("Save", 48f);
        uiKit.seedMeasureAdvance("Guardar", 72f);
        return services;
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

    private static FakeUiKit.Command lastLayout(List<FakeUiKit.Command> commands, String id) {
        FakeUiKit.Command last = null;
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(command.id)) {
                last = command;
            }
        }
        return last;
    }
}
