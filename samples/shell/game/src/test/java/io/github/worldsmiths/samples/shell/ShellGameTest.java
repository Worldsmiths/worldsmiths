package io.github.worldsmiths.samples.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeScenes;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Headless Fake composition E2E for the shell sample: menu focus/accept → gameplay, pointer Play,
 * locale+save restore, gameplay does not poll menu UiActions, clear on hop, overlay uses graphics
 * size (not FIT logical).
 */
class ShellGameTest {

    private static final String PACKAGED_CSV =
            "key,en,es\n"
                    + "shell.title,Shell,Caparazón\n"
                    + "shell.play,Play,Jugar\n"
                    + "shell.settings,Settings,Ajustes\n"
                    + "shell.locale_toggle,Español,English\n"
                    + "shell.music,Music,Música\n"
                    + "shell.volume,Volume,Volumen\n"
                    + "shell.hints,Hints,Pistas\n"
                    + "shell.diff_easy,Easy,Fácil\n"
                    + "shell.diff_hard,Hard,Difícil\n"
                    + "shell.chrome_label,Load,Carga\n";

    private static final String MENU_JSON =
            "{\"schemaVersion\":1,\"name\":\"Menu\",\"nodes\":["
                    + "{\"name\":\"title\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":0.0,\"y\":0.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.2,\"g\":0.2,\"b\":0.5,\"a\":1.0,\"layer\":0,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    private static final String GAMEPLAY_JSON =
            "{\"schemaVersion\":1,\"name\":\"Gameplay\",\"nodes\":["
                    + "{\"name\":\"player\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":1.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Sprite\",\"texture\":null,\"r\":0.2,\"g\":0.8,\"b\":0.2,\"a\":1.0,\"layer\":0,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    private static final String UI_THEME_JSON =
            "{"
                    + "\"schemaVersion\":1,"
                    + "\"panelNine\":{\"path\":\"ui/panel.png\",\"left\":8,\"right\":8,\"top\":8,\"bottom\":8},"
                    + "\"buttonVariations\":{"
                    + "\"ghost\":{"
                    + "\"fill\":[0.10,0.12,0.16,0.45],"
                    + "\"selected\":[0.22,0.55,0.40,1.0]"
                    + "}"
                    + "}"
                    + "}";

    private static final String UI_MENU_JSON =
            "{"
                    + "\"schemaVersion\":1,"
                    + "\"theme\":\"ui/theme.json\","
                    + "\"roots\":["
                    + "{\"type\":\"Panel\",\"id\":\"hud-panel\",\"pad\":8,\"children\":["
                    + "{\"type\":\"Label\",\"id\":\"shell-title\",\"textKey\":\"shell.title\",\"role\":\"TITLE\"}"
                    + "]},"
                    + "{\"type\":\"VBox\",\"id\":\"shell-menu\",\"children\":["
                    + "{\"type\":\"Button\",\"id\":\"play\",\"labelKey\":\"shell.play\",\"icon\":\"ui/hud-icon.png\"},"
                    + "{\"type\":\"Button\",\"id\":\"settings\",\"labelKey\":\"shell.settings\",\"variation\":\"ghost\"}"
                    + "]},"
                    + "{\"type\":\"HBox\",\"id\":\"bottom-chrome\",\"dock\":\"BOTTOM\",\"expand\":[\"load-progress\"],\"children\":["
                    + "{\"type\":\"Image\",\"id\":\"hud-icon\",\"path\":\"ui/hud-icon.png\",\"size\":[32,32]},"
                    + "{\"type\":\"ColorRect\",\"id\":\"hud-fill\",\"size\":[16,16],\"color\":[0.90,0.28,0.24,1]},"
                    + "{\"type\":\"Label\",\"id\":\"chrome-label\",\"textKey\":\"shell.chrome_label\"},"
                    + "{\"type\":\"ProgressBar\",\"id\":\"load-progress\",\"min\":0,\"max\":1,\"value\":0.4}"
                    + "]}"
                    + "]}";

    private static final String UI_SETTINGS_JSON =
            "{"
                    + "\"schemaVersion\":1,"
                    + "\"roots\":["
                    + "{\"type\":\"ModalOverlay\",\"id\":\"settings-modal\",\"visible\":false,\"children\":["
                    + "{\"type\":\"VBox\",\"id\":\"settings-rows\",\"children\":["
                    + "{\"type\":\"Grid\",\"id\":\"settings-grid\",\"columns\":2,\"gap\":8,\"pad\":4,\"children\":["
                    + "{\"type\":\"Label\",\"id\":\"music-label\",\"textKey\":\"shell.music\"},"
                    + "{\"type\":\"Toggle\",\"id\":\"music-toggle\",\"labelledBy\":\"music-label\"},"
                    + "{\"type\":\"Label\",\"id\":\"volume-label\",\"textKey\":\"shell.volume\"},"
                    + "{\"type\":\"Slider\",\"id\":\"volume-slider\",\"min\":0,\"max\":1,\"step\":0.1,\"labelledBy\":\"volume-label\"}"
                    + "]},"
                    + "{\"type\":\"CheckBox\",\"id\":\"hints-checkbox\",\"labelKey\":\"shell.hints\"},"
                    + "{\"type\":\"Dropdown\",\"id\":\"difficulty\",\"items\":["
                    + "{\"id\":\"easy\",\"labelKey\":\"shell.diff_easy\"},"
                    + "{\"id\":\"hard\",\"labelKey\":\"shell.diff_hard\"}"
                    + "]},"
                    + "{\"type\":\"Button\",\"id\":\"locale-toggle\",\"labelKey\":\"shell.locale_toggle\",\"selected\":true}"
                    + "]}"
                    + "]}"
                    + "]}";

    @Test
    void afterCreateFindPlayHitsAndPanelPaintsNineSlice() throws Exception {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        assertNotNull(
                services.uiKit().find("play"),
                "after create, find(\"play\") must hit the Play Button");
        assertNotNull(services.uiKit().findButton("play"));
        assertNotNull(
                services.uiKit().find("music-toggle"),
                "after create, find(\"music-toggle\") must hit the music Toggle");
        assertNotNull(services.uiKit().findToggle("music-toggle"));

        Path menuUi =
                Paths.get("..")
                        .toAbsolutePath()
                        .normalize()
                        .resolve("assets")
                        .resolve("ui/menu.json");
        String menuJson = new String(Files.readAllBytes(menuUi), StandardCharsets.UTF_8);
        assertFalse(
                menuJson.contains("settings-modal"),
                "packaged ui/menu.json must not name settings-modal");

        FakeUiKit kit = services.uiKit();
        kit.clearCommands();
        services.draw2d().clear();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));
        int regions = 0;
        for (FakeDraw2D.Command cmd : services.draw2d().commands()) {
            if (cmd.kind == FakeDraw2D.Command.Kind.TEXTURED_REGION
                    && ShellGame.PANEL_SKIN.equals(cmd.path)) {
                regions++;
            }
        }
        assertTrue(regions >= 1 && regions <= 9, "Theme Panel paints nine-slice from ui/panel.png");
    }

    @Test
    void focusAcceptLoadsGameplayViaScenes() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);

        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
        assertEquals(ShellGame.ID_PLAY, services.uiKit().focusScope().focusedId());

        pressAccept(services, game);

        assertEquals("Gameplay", services.scenes().current().name);
        assertFalse(game.menuMode());
        assertNull(
                services.uiKit().find("play"),
                "after hop, find(\"play\") must return nothing");
        assertNull(
                services.uiKit().find("music-toggle"),
                "after hop, find(\"music-toggle\") must return nothing");
        assertTrue(
                containsLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "expected LOAD " + ShellGame.GAMEPLAY_PATH);
        assertTrue(
                countKind(services.scenes().commands(), FakeScenes.Command.Kind.EXIT) >= 1,
                "menu should EXIT on hop");
        assertTrue(
                countKind(services.scenes().commands(), FakeScenes.Command.Kind.ENTER) >= 2,
                "gameplay ENTER after menu ENTER");
    }

    @Test
    void pointerPlayLoadsGameplay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit.Command playLayout = lastLayout(services.uiKit().commands(), ShellGame.ID_PLAY);
        assertNotNull(playLayout);
        float cx = playLayout.x + playLayout.width * 0.5f;
        float cy = playLayout.y + playLayout.height * 0.5f;

        // Two-frame same-target click: tap → update → release → update (V7).
        services.input().tap((int) cx, (int) cy);
        game.update(0.016f);
        assertEquals("Menu", services.scenes().current().name, "press alone must not load");

        services.input().beginFrame();
        services.input().release();
        game.update(0.016f);

        assertEquals("Gameplay", services.scenes().current().name);
        assertFalse(game.menuMode());
    }

    @Test
    void pointerPlayHeldWithoutReleaseDoesNotLoadGameplay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit.Command playLayout = lastLayout(services.uiKit().commands(), ShellGame.ID_PLAY);
        assertNotNull(playLayout);
        float cx = playLayout.x + playLayout.width * 0.5f;
        float cy = playLayout.y + playLayout.height * 0.5f;

        services.input().tap((int) cx, (int) cy);
        game.update(0.016f);
        services.input().beginFrame();
        for (int frame = 0; frame < 5; frame++) {
            game.update(0.016f);
        }

        assertEquals(
                0,
                countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "held press without release must not load gameplay");
        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
    }

    @Test
    void pointerPlayDragOffDoesNotLoadGameplay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit.Command playLayout = lastLayout(services.uiKit().commands(), ShellGame.ID_PLAY);
        assertNotNull(playLayout);
        float cx = playLayout.x + playLayout.width * 0.5f;
        float cy = playLayout.y + playLayout.height * 0.5f;

        services.input().tap((int) cx, (int) cy);
        game.update(0.016f);

        services.input().beginFrame();
        // Release well outside Play (and typical menu chrome).
        services.input().setPointer(1, 1);
        services.input().release();
        game.update(0.016f);

        assertEquals(
                0,
                countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "drag-off release must not load gameplay");
        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
    }

    @Test
    void disabledFocusedPlayDoesNotLoadGameplay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);

        assertEquals(ShellGame.ID_PLAY, services.uiKit().focusScope().focusedId());
        assertNotNull(game.playButton());
        game.playButton().enabled(false);
        assertFalse(game.playButton().enabled());

        UiHit focused = services.uiKit().focusScope().activateFocused();
        assertEquals(ShellGame.ID_PLAY, focused.id());
        assertFalse(focused.activated());

        pressAccept(services, game);

        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
        assertFalse(
                containsLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "disabled focused Play must not scenes().load gameplay");
        assertFalse(
                containsEnterNamed(services.scenes().commands(), "Gameplay"),
                "FakeScenes must not ENTER gameplay for disabled Play");
    }

    @Test
    void hoverHeldOnPlayDoesNotLoadGameplay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit.Command playLayout = lastLayout(services.uiKit().commands(), ShellGame.ID_PLAY);
        assertNotNull(playLayout);
        float cx = playLayout.x + playLayout.width * 0.5f;
        float cy = playLayout.y + playLayout.height * 0.5f;

        assertEquals(0, countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH));

        // Pointer rests on Play across frames with no touch edge (AC9).
        services.input().setPointer((int) cx, (int) cy);
        services.input().setJustTouched(false);
        for (int frame = 0; frame < 5; frame++) {
            game.update(0.016f);
            UiHit hover = services.uiKit().hit(cx, cy);
            assertEquals(ShellGame.ID_PLAY, hover.id());
            assertTrue(hover.activated(), "hover hit still reports Play as activatable");
        }

        assertEquals(
                0,
                countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "hover without press/release must not thrash scenes().load");
        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
        assertFalse(
                containsEnterNamed(services.scenes().commands(), "Gameplay"),
                "FakeScenes must not ENTER gameplay on hover");
    }

    @Test
    void localeTogglePersistsAndRestoresOnNewBag() {
        Map<String, Object> durable = new HashMap<String, Object>();

        FakeEngineServices bagA = seededServices(durable);
        ShellGame sessionA = new ShellGame();
        sessionA.create(bagA);
        assertEquals("en", bagA.localization().locale());

        openSettingsAndToggleLocale(bagA, sessionA);
        assertEquals("es", bagA.localization().locale());

        FakeEngineServices bagB = seededServices(durable);
        ShellGame sessionB = new ShellGame();
        sessionB.create(bagB);

        assertEquals("es", bagB.localization().locale());
        bagB.ui().clear();
        sessionB.renderOverlay();
        assertTrue(
                containsDrawnText(bagB.ui().commands(), "Jugar"),
                "restored Spanish should paint Play as Jugar");
        assertTrue(
                containsDrawnText(bagB.ui().commands(), "Ajustes"),
                "restored Spanish should paint Settings as Ajustes");
    }

    @Test
    void gameplayDoesNotPollMenuAccept() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        pressAccept(services, game);
        assertEquals("Gameplay", services.scenes().current().name);

        int loadsAfterPlay =
                countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH);
        String focusedBefore = services.uiKit().focusScope().focusedId();

        // SPACE / ui_accept edges must not thrash menu handling in gameplay.
        services.actions().setKeyDown(Key.SPACE, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.SPACE, false);
        services.actions().tick();
        game.update(0.016f);

        services.actions().setKeyDown(Key.TAB, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.TAB, false);
        services.actions().tick();

        assertEquals("Gameplay", services.scenes().current().name);
        assertEquals(
                loadsAfterPlay,
                countLoad(services.scenes().commands(), ShellGame.GAMEPLAY_PATH),
                "gameplay must not re-load from menu ui_accept");
        assertEquals(
                focusedBefore,
                services.uiKit().focusScope().focusedId(),
                "gameplay must not poll UiActions focus moves");
    }

    @Test
    void sceneHopClearsUiKit() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        FakeUiKit kit = services.uiKit();
        assertTrue(containsUiKitCreate(kit.commands(), ShellGame.ID_PLAY));

        kit.clearCommands();
        pressAccept(services, game);

        assertTrue(
                countUiKitKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE) >= 1,
                "Play hop must clear UiKit (DISPOSE)");
        assertEquals("Gameplay", services.scenes().current().name);
        assertNull(kit.find("play"), "after hop clear, find(\"play\") must return nothing");
        assertNull(
                kit.find("music-toggle"),
                "after hop clear, find(\"music-toggle\") must return nothing");
    }

    @Test
    void menuAndSettingsShowDefaultGhostAndSelectedButtons() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        assertTrue(containsUiKitCreate(kit.commands(), ShellGame.ID_PLAY));
        assertTrue(containsUiKitCreate(kit.commands(), ShellGame.ID_SETTINGS));
        assertTrue(containsUiKitCreate(kit.commands(), ShellGame.ID_LOCALE_TOGGLE));

        kit.clearCommands();
        services.draw2d().clear();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));

        Theme defaults = Theme.defaults();
        assertTrue(
                containsFilledColor(
                        services.draw2d(),
                        defaults.buttonR,
                        defaults.buttonG,
                        defaults.buttonB,
                        defaults.buttonA),
                "Play stays the default Button fill");
        assertTrue(
                containsFilledColor(
                        services.draw2d(),
                        ShellGame.GHOST_FILL_R,
                        ShellGame.GHOST_FILL_G,
                        ShellGame.GHOST_FILL_B,
                        ShellGame.GHOST_FILL_A),
                "Settings uses the ghost Button fill");
        assertTrue(
                containsFilledColor(
                        services.draw2d(),
                        defaults.selectedR,
                        defaults.selectedG,
                        defaults.selectedB,
                        defaults.selectedA),
                "locale control paints selected chrome");
    }

    @Test
    void menuShowsHudImageStripBesideProgress() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        services.textures().putTexture("ui/hud-icon.png");
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_HUD_ICON),
                "menu HUD strip must CREATE an Image icon");
        FakeUiKit.Command icon = lastLayout(kit.commands(), ShellGame.ID_HUD_ICON);
        assertNotNull(icon);
        assertEquals(32f, icon.width, 0.01f, "HUD icon uses its logical size");
        assertEquals(32f, icon.height, 0.01f, "HUD icon uses its logical size");
        FakeUiKit.Command progress = lastLayout(kit.commands(), ShellGame.ID_LOAD_PROGRESS);
        assertNotNull(progress, "HUD strip keeps a progress bar beside the icon");
        assertTrue(icon.x < progress.x, "icon sits to the left of progress");

        kit.clearCommands();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PROGRESS));
    }

    @Test
    void menuHudStripDocksAColorRectBesideTheHudImage() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        services.textures().putTexture("ui/hud-icon.png");
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_HUD_FILL),
                "menu HUD strip must CREATE a ColorRect");
        FakeUiKit.Command fill = lastLayout(kit.commands(), ShellGame.ID_HUD_FILL);
        assertNotNull(fill, "HUD ColorRect must lay out in the bottom strip");
        assertEquals(ShellGame.HUD_FILL_WIDTH, fill.width, 0.01f);
        assertEquals(ShellGame.HUD_FILL_HEIGHT, fill.height, 0.01f);

        FakeUiKit.Command icon = lastLayout(kit.commands(), ShellGame.ID_HUD_ICON);
        assertNotNull(icon, "existing HUD Image still lays out");
        assertEquals(32f, icon.width, 0.01f);
        assertEquals(32f, icon.height, 0.01f);

        kit.clearCommands();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    }

    @Test
    void menuShowsOneIconButtonAndHudImageKeepsDefaultWhiteTint() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        services.textures().putTexture("ui/hud-icon.png");
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command play = lastLayout(kit.commands(), ShellGame.ID_PLAY);
        assertNotNull(play, "Play Button must lay out");
        FakeUiKit.Command hud = lastLayout(kit.commands(), ShellGame.ID_HUD_ICON);
        assertNotNull(hud, "existing HUD Image still lays out");

        kit.clearCommands();
        services.draw2d().clear();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));

        FakeDraw2D.Command playIcon = playIconBlit(services.draw2d(), play);
        assertNotNull(playIcon, "menu must show one Button with an icon");
        FakeDraw2D.Command hudBlit = hudImageBlit(services.draw2d(), hud);
        assertNotNull(hudBlit, "HUD Image must still blit");
        assertEquals(1f, hudBlit.r, 0.01f, "HUD Image default tint stays white");
        assertEquals(1f, hudBlit.g, 0.01f);
        assertEquals(1f, hudBlit.b, 0.01f);
        assertEquals(1f, hudBlit.alpha, 0.01f);
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON));
    }

    @Test
    void overlayViewportUsesGraphicsSafeInsets() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command panelAtZero = lastLayout(kit.commands(), ShellGame.ID_HUD_PANEL);
        assertNotNull(panelAtZero);
        assertEquals(0f, panelAtZero.y, 0.01f, "zero host insets do not pad the HUD panel");
        FakeUiKit.Command titleAtZero = lastLayout(kit.commands(), ShellGame.ID_TITLE);
        assertNotNull(titleAtZero);
        assertEquals(
                ShellGame.HUD_PANEL_PAD,
                titleAtZero.y,
                0.01f,
                "title sits inside Panel pad with zero host insets");
        assertEquals(ShellGame.HUD_PANEL_PAD, titleAtZero.x, 0.01f);

        services.graphics().setSafeInsets(new Insets(40, 24, 12, 8));
        game.renderOverlay();
        FakeUiKit.Command panel = lastLayout(kit.commands(), ShellGame.ID_HUD_PANEL);
        assertNotNull(panel);
        assertEquals(40f, panel.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(24f, panel.x, 0.01f, "left inset comes from Graphics.safeInsets");
        FakeUiKit.Command title = lastLayout(kit.commands(), ShellGame.ID_TITLE);
        assertNotNull(title);
        assertEquals(
                panel.y + ShellGame.HUD_PANEL_PAD,
                title.y,
                0.01f,
                "title stays inside padded Panel under safe insets");
        assertEquals(panel.x + ShellGame.HUD_PANEL_PAD, title.x, 0.01f);

        FakeUiKit.Command chrome = lastLayout(kit.commands(), ShellGame.ID_BOTTOM_CHROME);
        assertNotNull(chrome);
        assertEquals(
                services.graphics().getHeight() - 12f,
                chrome.y + chrome.height,
                0.01f,
                "bottom dock sits above Graphics.safeInsets bottom");

        services.graphics().setSize(800, 1200);
        services.graphics().setSafeInsets(Insets.ZERO);
        game.renderOverlay();
        FakeUiKit.Command tall = lastLayout(kit.commands(), ShellGame.ID_HUD_PANEL);
        assertNotNull(tall);
        assertEquals(0f, tall.y, 0.01f, "a tall window stays at zero when the host reports zero");
    }

    @Test
    void overlayViewportUsesGraphicsDensityAsUiScale() {
        FakeEngineServices atOne = seededServices(new HashMap<String, Object>());
        atOne.graphics().setDensity(1f);
        ShellGame gameOne = new ShellGame();
        gameOne.create(atOne);
        gameOne.renderOverlay();

        FakeEngineServices atTwo = seededServices(new HashMap<String, Object>());
        atTwo.graphics().setDensity(2f);
        ShellGame gameTwo = new ShellGame();
        gameTwo.create(atTwo);
        gameTwo.renderOverlay();

        FakeUiKit.Command playOne = lastLayout(atOne.uiKit().commands(), ShellGame.ID_PLAY);
        FakeUiKit.Command playTwo = lastLayout(atTwo.uiKit().commands(), ShellGame.ID_PLAY);
        assertNotNull(playOne);
        assertNotNull(playTwo);
        assertEquals(
                playOne.height * 2f,
                playTwo.height,
                0.5f,
                "Play height must follow graphics.density() as uiScale");
        FakeUiKit.Command panelTwo = lastLayout(atTwo.uiKit().commands(), ShellGame.ID_HUD_PANEL);
        assertNotNull(panelTwo);
        assertEquals(
                800f,
                panelTwo.width,
                0.5f,
                "HUD panel canvas stays graphics width at density 2");
    }

    @Test
    void menuShowsSkinnedHudPanelWithPad() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_HUD_PANEL),
                "menu must CREATE a HUD Panel");
        FakeUiKit.Command panel = lastLayout(kit.commands(), ShellGame.ID_HUD_PANEL);
        FakeUiKit.Command title = lastLayout(kit.commands(), ShellGame.ID_TITLE);
        assertNotNull(panel);
        assertNotNull(title);
        assertEquals(panel.x + ShellGame.HUD_PANEL_PAD, title.x, 0.01f);
        assertEquals(panel.y + ShellGame.HUD_PANEL_PAD, title.y, 0.01f);

        kit.clearCommands();
        services.draw2d().clear();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL));
        int regions = 0;
        for (FakeDraw2D.Command cmd : services.draw2d().commands()) {
            if (cmd.kind == FakeDraw2D.Command.Kind.TEXTURED_REGION
                    && ShellGame.PANEL_SKIN.equals(cmd.path)) {
                regions++;
            }
        }
        assertTrue(regions >= 1 && regions <= 9, "skinned Panel paints nine-slice region patches");
    }

    @Test
    void settingsUsesGridForMusicAndVolumeRows() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);

        FakeUiKit kit = services.uiKit();
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_SETTINGS_GRID),
                "Settings packs music/volume in a Grid");
        FakeUiKit.Command musicLabel = lastLayout(kit.commands(), ShellGame.ID_MUSIC_LABEL);
        FakeUiKit.Command musicToggle = lastLayout(kit.commands(), ShellGame.ID_MUSIC_TOGGLE);
        FakeUiKit.Command volumeLabel = lastLayout(kit.commands(), ShellGame.ID_VOLUME_LABEL);
        FakeUiKit.Command volumeSlider = lastLayout(kit.commands(), ShellGame.ID_VOLUME_SLIDER);
        assertNotNull(musicLabel);
        assertNotNull(musicToggle);
        assertNotNull(volumeLabel);
        assertNotNull(volumeSlider);
        assertEquals(musicLabel.y, musicToggle.y, 0.01f, "music row shares y");
        assertEquals(volumeLabel.y, volumeSlider.y, 0.01f, "volume row shares y");
        assertTrue(musicToggle.x > musicLabel.x, "toggle sits right of music label");
        assertTrue(volumeSlider.x > volumeLabel.x, "slider sits right of volume label");
        assertTrue(volumeLabel.y >= musicLabel.y + musicLabel.height - 0.01f, "volume below music");
    }

    @Test
    void volumeLabelHitFocusesSliderWithoutChangingValue() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        float volumeBefore = services.save().getFloat(ShellGame.KEY_VOLUME, 0.5f);
        FakeUiKit.Command label = lastLayout(kit.commands(), ShellGame.ID_VOLUME_LABEL);
        assertNotNull(label);
        int x = (int) (label.x + label.width * 0.5f);
        int y = (int) (label.y + Math.min(label.height, 16f) * 0.5f);

        kit.clearCommands();
        services.input().tap(x, y);
        game.update(0.016f);
        services.input().beginFrame();
        services.input().release();
        game.update(0.016f);

        assertEquals(ShellGame.ID_VOLUME_SLIDER, kit.focusScope().focusedId());
        assertEquals(
                volumeBefore,
                services.save().getFloat(ShellGame.KEY_VOLUME, -1f),
                0.01f,
                "volume label release must not change Slider value");
        assertFalse(
                containsUiKitValue(kit.commands(), ShellGame.ID_VOLUME_SLIDER, volumeBefore),
                "label release must not record VALUE");
    }

    @Test
    void musicLabelHitFlipsToggleAndStaysOutOfFocusRing() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        assertEquals(ShellGame.ID_MUSIC_TOGGLE, kit.focusScope().focusedId());
        FakeUiKit.Command label = lastLayout(kit.commands(), ShellGame.ID_MUSIC_LABEL);
        assertNotNull(label);
        int x = (int) (label.x + label.width * 0.5f);
        int y = (int) (label.y + Math.min(label.height, 16f) * 0.5f);

        kit.clearCommands();
        services.input().tap(x, y);
        game.update(0.016f);
        services.input().beginFrame();
        services.input().release();
        game.update(0.016f);

        assertTrue(
                containsUiKitValue(kit.commands(), ShellGame.ID_MUSIC_TOGGLE, 0f),
                "music label hit must flip the labelled toggle");
        assertNotEquals(ShellGame.ID_MUSIC_LABEL, kit.focusScope().focusedId());
        assertEquals(0f, services.save().getFloat(ShellGame.KEY_MUSIC, 1f), 0.01f);
    }

    @Test
    void settingsRoundTripKeepsHudStripAndLocaleDismissCopy() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);

        openSettings(services, game);
        assertTrue(game.settingsOpen());
        services.ui().clear();
        game.renderOverlay();
        assertTrue(
                containsDrawnText(services.ui().commands(), "Español"),
                "locale control must paint the active locale string");
        assertTrue(
                containsUiKitCreate(services.uiKit().commands(), ShellGame.ID_HUD_ICON),
                "settings keeps the HUD image strip");

        while (!ShellGame.ID_LOCALE_TOGGLE.equals(services.uiKit().focusScope().focusedId())) {
            services.actions().setKeyDown(Key.TAB, true);
            services.actions().tick();
            game.update(0.016f);
            services.actions().setKeyDown(Key.TAB, false);
            services.actions().tick();
        }
        pressAccept(services, game);
        assertEquals("es", services.localization().locale());
        pressCancel(services, game);
        assertFalse(game.settingsOpen());
        assertTrue(game.menuMode());

        game.renderOverlay();
        FakeUiKit.Command icon = lastLayout(services.uiKit().commands(), ShellGame.ID_HUD_ICON);
        FakeUiKit.Command progress =
                lastLayout(services.uiKit().commands(), ShellGame.ID_LOAD_PROGRESS);
        assertNotNull(icon, "menu after Settings still lays out the HUD image");
        assertNotNull(progress);
        assertTrue(icon.x < progress.x);
    }

    @Test
    void overlayViewportUsesGraphicsNotFitLogical() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        // FIT logical is deliberately smaller than the window/graphics size.
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(320, 180);
        services.viewport().onWindowResize(800, 600);
        assertEquals(320, services.viewport().logicalWidth());
        assertEquals(800, services.graphics().getWidth());

        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        assertEquals(800, game.lastOverlayViewportWidth());
        assertEquals(600, game.lastOverlayViewportHeight());
        assertNotEquals(
                services.viewport().logicalWidth(),
                game.lastOverlayViewportWidth(),
                "UiKit overlay must use graphics width, not FIT logical");
    }

    @Test
    void settingsShowsProgressCheckBoxDropdownAndBottomDock() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);

        openSettings(services, game);
        FakeUiKit kit = services.uiKit();
        assertTrue(game.settingsOpen());

        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_MUSIC_TOGGLE),
                "Settings keeps music Toggle");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_LOAD_PROGRESS),
                "Settings must CREATE ProgressBar");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_HINTS_CHECKBOX),
                "Settings must CREATE labeled CheckBox");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_DIFFICULTY),
                "Settings must CREATE difficulty Dropdown");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_DIFF_EASY),
                "Dropdown needs Easy item");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_DIFF_HARD),
                "Dropdown needs Hard item");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_BOTTOM_CHROME),
                "Settings must CREATE bottom chrome strip");

        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_LOAD_PROGRESS));
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_HINTS_CHECKBOX));
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_DIFFICULTY));
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_BOTTOM_CHROME));

        FakeUiKit.Command chromeLayout = lastLayout(kit.commands(), ShellGame.ID_BOTTOM_CHROME);
        assertNotNull(chromeLayout);
        float contentBottom = services.graphics().getHeight();
        assertEquals(
                contentBottom,
                chromeLayout.y + chromeLayout.height,
                0.01f,
                "BOTTOM dock must sit on content bottom in one layout");

        FakeUiKit.Command menuLayout = lastLayout(kit.commands(), ShellGame.ID_MENU);
        assertNotNull(menuLayout);
        assertTrue(
                menuLayout.y + menuLayout.height <= chromeLayout.y + 0.01f,
                "flow menu must stay above reserved BOTTOM chrome");

        kit.clearCommands();
        kit.draw(services.draw2d(), services.ui().createFont(ShellGame.HUD_FONT));
        assertTrue(
                containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PROGRESS),
                "ProgressBar must DRAW_PROGRESS (not DRAW_BUTTON fallback)");
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_CHECKBOX));
        assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_DROPDOWN));
    }

    @Test
    void settingsDropdownNestsCancelInsideTheModal() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);
        game.renderOverlay();

        while (!ShellGame.ID_DIFFICULTY.equals(services.uiKit().focusScope().focusedId())) {
            services.actions().setKeyDown(Key.TAB, true);
            services.actions().tick();
            game.update(0.016f);
            services.actions().setKeyDown(Key.TAB, false);
            services.actions().tick();
        }
        pressAccept(services, game);
        game.renderOverlay();
        assertTrue(game.settingsOpen(), "opening the dropdown must not close Settings");

        pressCancel(services, game);
        assertTrue(game.settingsOpen(), "first cancel pops only the dropdown popup");

        pressCancel(services, game);
        assertFalse(game.settingsOpen(), "second cancel pops the modal");
        assertTrue(game.menuMode());
    }

    @Test
    void settingsShowsToggleAndSliderRowsAndObservesInteraction() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);

        openSettings(services, game);
        FakeUiKit kit = services.uiKit();
        assertTrue(game.settingsOpen());

        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_MUSIC_TOGGLE),
                "Settings must CREATE music Toggle");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_VOLUME_SLIDER),
                "Settings must CREATE volume Slider");
        assertTrue(
                containsUiKitCreate(kit.commands(), ShellGame.ID_LOCALE_TOGGLE),
                "Settings keeps locale control inside the dialog");
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_MUSIC_TOGGLE));
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_VOLUME_SLIDER));

        kit.clearCommands();
        // Focus music toggle (first focusable in Settings) and accept → flips checked + VALUE.
        assertEquals(ShellGame.ID_MUSIC_TOGGLE, kit.focusScope().focusedId());
        pressAccept(services, game);
        // Default music is on (1f); accept flips to off → VALUE 0.
        assertTrue(containsUiKitValue(kit.commands(), ShellGame.ID_MUSIC_TOGGLE, 0f));

        // Move focus to volume Slider and step right via ui_right.
        services.actions().setKeyDown(Key.TAB, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.TAB, false);
        services.actions().tick();
        assertEquals(ShellGame.ID_VOLUME_SLIDER, kit.focusScope().focusedId());

        kit.clearCommands();
        float volumeBefore = services.save().getFloat(ShellGame.KEY_VOLUME, 0.5f);
        services.actions().setKeyDown(Key.RIGHT, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.RIGHT, false);
        services.actions().tick();
        game.update(0.016f);

        assertTrue(
                containsUiKitValueAbove(kit.commands(), ShellGame.ID_VOLUME_SLIDER, volumeBefore),
                "Slider ui_right should record VALUE");
        assertTrue(
                services.save().getFloat(ShellGame.KEY_VOLUME, -1f) > volumeBefore - 0.0001f,
                "volume stub save float must update");
    }

    @Test
    void settingsModalShellDoesNotActivatePlay() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        game.renderOverlay();

        // Focus Settings and accept to open modal.
        services.actions().setKeyDown(Key.TAB, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.TAB, false);
        services.actions().tick();
        assertEquals(ShellGame.ID_SETTINGS, services.uiKit().focusScope().focusedId());
        pressAccept(services, game);
        assertTrue(game.settingsOpen());

        FakeUiKit kit = services.uiKit();
        kit.layout();
        // Dimmed menu Play must not load gameplay.
        FakeUiKit.Command playLayout = lastLayout(kit.commands(), ShellGame.ID_PLAY);
        assertNotNull(playLayout);
        UiHit underlay =
                kit.hit(playLayout.x + playLayout.width * 0.5f, playLayout.y + playLayout.height * 0.5f);
        assertFalse(underlay.activated() && ShellGame.ID_PLAY.equals(underlay.id()));
        assertEquals(ShellGame.ID_SETTINGS_MODAL, underlay.id());

        services.input().tap(
                (int) (playLayout.x + playLayout.width * 0.5f),
                (int) (playLayout.y + playLayout.height * 0.5f));
        game.update(0.016f);
        services.input().beginFrame();
        services.input().release();
        game.update(0.016f);

        assertEquals("Menu", services.scenes().current().name);
        assertTrue(game.menuMode());
        assertTrue(game.settingsOpen());
    }

    @Test
    void settingsControlsLiveInsideTheModalAndTabWraps() {
        FakeEngineServices services = seededServices(new HashMap<String, Object>());
        ShellGame game = new ShellGame();
        game.create(services);
        openSettings(services, game);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command modal = lastLayout(kit.commands(), ShellGame.ID_SETTINGS_MODAL);
        FakeUiKit.Command music = lastLayout(kit.commands(), ShellGame.ID_MUSIC_TOGGLE);
        FakeUiKit.Command locale = lastLayout(kit.commands(), ShellGame.ID_LOCALE_TOGGLE);
        assertNotNull(modal);
        assertNotNull(music);
        assertNotNull(locale);
        assertTrue(
                music.x >= modal.x - 0.01f && music.y >= modal.y - 0.01f,
                "music toggle is inside settings_modal");
        assertTrue(
                locale.x >= modal.x - 0.01f && locale.y >= modal.y - 0.01f,
                "locale control is inside settings_modal");
        assertNotNull(lastLayout(kit.commands(), ShellGame.ID_PLAY), "menu tree stays live");

        assertEquals(ShellGame.ID_MUSIC_TOGGLE, kit.focusScope().focusedId());
        String first = kit.focusScope().focusedId();
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        for (int i = 0; i < 12; i++) {
            seen.add(kit.focusScope().focusedId());
            services.actions().setKeyDown(Key.TAB, true);
            services.actions().tick();
            game.update(0.016f);
            services.actions().setKeyDown(Key.TAB, false);
            services.actions().tick();
            assertFalse(
                    ShellGame.ID_PLAY.equals(kit.focusScope().focusedId()),
                    "Tab must stay inside the dialog");
            assertFalse(
                    ShellGame.ID_SETTINGS.equals(kit.focusScope().focusedId()),
                    "Tab must stay inside the dialog");
        }
        assertTrue(seen.contains(first));
        pressCancel(services, game);
        assertFalse(game.settingsOpen());
        assertEquals(ShellGame.ID_PLAY, kit.focusScope().focusedId());
    }

    private static void openSettings(FakeEngineServices services, ShellGame game) {
        services.actions().setKeyDown(Key.TAB, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.TAB, false);
        services.actions().tick();
        pressAccept(services, game);
        assertTrue(game.settingsOpen());
    }

    private static void openSettingsAndToggleLocale(FakeEngineServices services, ShellGame game) {
        openSettings(services, game);

        while (!ShellGame.ID_LOCALE_TOGGLE.equals(services.uiKit().focusScope().focusedId())) {
            services.actions().setKeyDown(Key.TAB, true);
            services.actions().tick();
            game.update(0.016f);
            services.actions().setKeyDown(Key.TAB, false);
            services.actions().tick();
        }
        pressAccept(services, game);
        assertEquals("es", services.localization().locale());
        pressCancel(services, game);
        assertFalse(game.settingsOpen());
    }

    private static void pressCancel(FakeEngineServices services, ShellGame game) {
        services.actions().setKeyDown(Key.ESCAPE, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.ESCAPE, false);
        services.actions().tick();
        game.update(0.016f);
    }

    private static void pressAccept(FakeEngineServices services, ShellGame game) {
        services.actions().setKeyDown(Key.ENTER, true);
        services.actions().tick();
        game.update(0.016f);
        services.actions().setKeyDown(Key.ENTER, false);
        services.actions().tick();
        game.update(0.016f);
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

    private static FakeEngineServices seededServices(Map<String, Object> durable) {
        FakeEngineServices services = new FakeEngineServices(durable);
        services.graphics().setSize(800, 600);
        services.files().putInternal(ShellGame.STRINGS_PATH, PACKAGED_CSV);
        services.files().putInternal(ShellGame.MENU_PATH, MENU_JSON);
        services.files().putInternal(ShellGame.GAMEPLAY_PATH, GAMEPLAY_JSON);
        services.files().putInternal(ShellGame.UI_THEME_PATH, UI_THEME_JSON);
        services.files().putInternal(ShellGame.UI_MENU_PATH, UI_MENU_JSON);
        services.files().putInternal(ShellGame.UI_SETTINGS_PATH, UI_SETTINGS_JSON);
        services.ui().putFont(ShellGame.HUD_FONT);
        services.textures().putTexture(ShellGame.HUD_ICON);
        services.textures().putTexture(ShellGame.PANEL_SKIN, 32, 32);

        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("shell.title", "Shell");
        en.put("shell.play", "Play");
        en.put("shell.settings", "Settings");
        en.put("shell.locale_toggle", "Español");
        en.put("shell.music", "Music");
        en.put("shell.volume", "Volume");
        en.put("shell.hints", "Hints");
        en.put("shell.diff_easy", "Easy");
        en.put("shell.diff_hard", "Hard");
        en.put("shell.chrome_label", "Load");
        Map<String, String> es = new HashMap<String, String>();
        es.put("shell.title", "Caparazón");
        es.put("shell.play", "Jugar");
        es.put("shell.settings", "Ajustes");
        es.put("shell.locale_toggle", "English");
        es.put("shell.music", "Música");
        es.put("shell.volume", "Volumen");
        es.put("shell.hints", "Pistas");
        es.put("shell.diff_easy", "Fácil");
        es.put("shell.diff_hard", "Difícil");
        es.put("shell.chrome_label", "Carga");
        loc.putTable("en", en);
        loc.putTable("es", es);

        FakeUiKit uiKit = services.uiKit();
        seedMeasure(
                uiKit,
                "Shell",
                "Caparazón",
                "Play",
                "Jugar",
                "Settings",
                "Ajustes",
                "Español",
                "English",
                "Music",
                "Música",
                "Volume",
                "Volumen",
                "Hints",
                "Pistas",
                "Easy",
                "Fácil",
                "Hard",
                "Difícil",
                "Load",
                "Carga");
        return services;
    }

    private static void seedMeasure(FakeUiKit uiKit, String... texts) {
        for (String text : texts) {
            uiKit.seedMeasureAdvance(text, Math.max(48f, text.length() * 8f));
        }
    }

    private static boolean containsLoad(List<FakeScenes.Command> commands, String path) {
        return countLoad(commands, path) > 0;
    }

    private static int countLoad(List<FakeScenes.Command> commands, String path) {
        int n = 0;
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.LOAD && path.equals(cmd.path)) {
                n++;
            }
        }
        return n;
    }

    private static int countKind(List<FakeScenes.Command> commands, FakeScenes.Command.Kind kind) {
        int n = 0;
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == kind) {
                n++;
            }
        }
        return n;
    }

    private static boolean containsEnterNamed(List<FakeScenes.Command> commands, String name) {
        for (FakeScenes.Command cmd : commands) {
            if (cmd.kind == FakeScenes.Command.Kind.ENTER
                    && cmd.scene != null
                    && name.equals(cmd.scene.name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static FakeDraw2D.Command playIconBlit(FakeDraw2D draw2d, FakeUiKit.Command play) {
        float playDrawY = 600f - play.y - play.height;
        for (FakeDraw2D.Command command : draw2d.commands()) {
            if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_RECT
                    && ShellGame.HUD_ICON.equals(command.path)
                    && command.x1 >= play.x - 0.01f
                    && command.x1 + command.x2 <= play.x + play.width + 0.01f
                    && command.y1 >= playDrawY - 0.01f
                    && command.y1 + command.y2 <= playDrawY + play.height + 0.01f
                    && command.x2 < play.width) {
                return command;
            }
        }
        return null;
    }

    private static FakeDraw2D.Command hudImageBlit(FakeDraw2D draw2d, FakeUiKit.Command hud) {
        float drawY = 600f - hud.y - hud.height;
        for (FakeDraw2D.Command command : draw2d.commands()) {
            if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_RECT
                    && ShellGame.HUD_ICON.equals(command.path)
                    && Math.abs(command.x1 - hud.x) < 0.01f
                    && Math.abs(command.y1 - drawY) < 0.01f
                    && Math.abs(command.x2 - hud.width) < 0.01f
                    && Math.abs(command.y2 - hud.height) < 0.01f) {
                return command;
            }
        }
        return null;
    }

    private static boolean containsFilledColor(
            FakeDraw2D draw2d, float r, float g, float b, float a) {
        DrawMode mode = null;
        for (FakeDraw2D.Command cmd : draw2d.commands()) {
            if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
                mode = cmd.mode;
            } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
                mode = null;
            } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
                    && mode == DrawMode.FILLED
                    && Math.abs(cmd.r - r) < 0.0001f
                    && Math.abs(cmd.g - g) < 0.0001f
                    && Math.abs(cmd.b - b) < 0.0001f
                    && Math.abs(cmd.alpha - a) < 0.0001f) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsUiKitCreate(List<FakeUiKit.Command> commands, String id) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.CREATE && id.equals(command.id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsUiKitValue(
            List<FakeUiKit.Command> commands, String id, float value) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.VALUE
                    && id.equals(command.id)
                    && Math.abs(command.value - value) < 0.0001f) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsUiKitValueAbove(
            List<FakeUiKit.Command> commands, String id, float minExclusive) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.VALUE
                    && id.equals(command.id)
                    && command.value > minExclusive + 0.0001f) {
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

    private static boolean containsDrawnText(List<FakeUi.Command> commands, String text) {
        for (FakeUi.Command command : commands) {
            if (command.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(command.text)) {
                return true;
            }
        }
        return false;
    }
}
