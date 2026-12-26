package io.github.worldsmiths.samples.shell;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Save;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.CheckBox;
import io.github.worldsmiths.core.ui.ColorRect;
import io.github.worldsmiths.core.ui.Dock;
import io.github.worldsmiths.core.ui.Dropdown;
import io.github.worldsmiths.core.ui.Grid;
import io.github.worldsmiths.core.ui.HBox;
import io.github.worldsmiths.core.ui.Image;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.ModalOverlay;
import io.github.worldsmiths.core.ui.Panel;
import io.github.worldsmiths.core.ui.ProgressBar;
import io.github.worldsmiths.core.ui.Slider;
import io.github.worldsmiths.core.ui.TextStyle;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.Toggle;
import io.github.worldsmiths.core.ui.UiActions;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.UiPointers;
import io.github.worldsmiths.core.ui.VBox;

/**
 * Product-shell sample for ticket <b>11</b> / UiKit basics chrome: menu VBox Play/Settings under a
 * padded skinned HUD {@link Panel}, Settings hosted inside {@code settings-modal} with music/volume
 * in a {@link Grid}, labeled CheckBox, difficulty {@link Dropdown}, locale toggle, determinate ProgressBar
 * beside an Image in a bottom-docked HUD strip, save + {@link UiKit#refreshLocalized}, music Toggle
 * and volume Slider {@code labelledBy}. Overlay {@code setViewport} passes {@code
 * graphics.safeInsets()} and {@code graphics.density()} as {@code uiScale}. Escape / Android Back /
 * pad B close an open dropdown first, then Settings. Play → {@code scenes().load} gameplay with UiKit clear on hop. Polls {@link
 * UiActions} and {@link UiPointers} only while the menu (or Settings) is current; draws UiKit from
 * {@link #renderOverlay()} using graphics width/height (not FIT logical).
 */
public final class ShellGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";
    /** Packaged icon drawn beside the HUD progress bar. */
    public static final String HUD_ICON = "ui/hud-icon.png";
    /** Nine-slice Panel skin (texel borders {@link #PANEL_NINE_BORDER}). */
    public static final String PANEL_SKIN = "ui/panel.png";
    public static final String MENU_PATH = "scenes/menu.json";
    public static final String GAMEPLAY_PATH = "scenes/gameplay.json";

    public static final String KEY_LOCALE = "locale";
    public static final String KEY_MUSIC = "music";
    public static final String KEY_VOLUME = "volume";
    public static final String KEY_HINTS = "hints";
    public static final String KEY_DIFFICULTY = "difficulty";

    public static final String ID_MENU = "shell-menu";
    public static final String ID_HUD_PANEL = "hud-panel";
    public static final String ID_TITLE = "shell-title";
    public static final String ID_PLAY = "play";
    public static final String ID_SETTINGS = "settings";
    public static final String ID_SETTINGS_MODAL = "settings-modal";
    public static final String ID_LOCALE_TOGGLE = "locale-toggle";
    public static final String ID_SETTINGS_ROWS = "settings-rows";
    public static final String ID_SETTINGS_GRID = "settings-grid";
    public static final String ID_MUSIC_LABEL = "music-label";
    public static final String ID_MUSIC_TOGGLE = "music-toggle";
    public static final String ID_VOLUME_LABEL = "volume-label";
    public static final String ID_VOLUME_SLIDER = "volume-slider";
    public static final String ID_HINTS_CHECKBOX = "hints-checkbox";
    public static final String ID_DIFFICULTY = "difficulty";
    public static final String ID_DIFF_EASY = "easy";
    public static final String ID_DIFF_HARD = "hard";
    /** Legacy save values from the RadioGroup Settings body. */
    public static final String LEGACY_DIFF_EASY = "diff-easy";
    public static final String LEGACY_DIFF_HARD = "diff-hard";
    public static final String ID_BOTTOM_CHROME = "bottom-chrome";
    public static final String ID_HUD_ICON = "hud-icon";
    public static final String ID_HUD_FILL = "hud-fill";
    public static final String ID_CHROME_LABEL = "chrome-label";
    public static final String ID_LOAD_PROGRESS = "load-progress";
    /** Logical pixel size of {@link #ID_HUD_ICON}. */
    public static final float HUD_ICON_SIZE = 32f;
    /** Logical pixel width of {@link #ID_HUD_FILL}. */
    public static final float HUD_FILL_WIDTH = 16f;
    /** Logical pixel height of {@link #ID_HUD_FILL}. */
    public static final float HUD_FILL_HEIGHT = 16f;
    /** Uniform Panel pad (logical px) for the HUD title band. */
    public static final float HUD_PANEL_PAD = 8f;
    /** Nine-slice border insets in texels for {@link #PANEL_SKIN}. */
    public static final float PANEL_NINE_BORDER = 8f;
    /** Ghost Button rest fill authored on the shell Theme. */
    public static final float GHOST_FILL_R = 0.10f;
    public static final float GHOST_FILL_G = 0.12f;
    public static final float GHOST_FILL_B = 0.16f;
    public static final float GHOST_FILL_A = 0.45f;
    public static final float GHOST_SELECTED_R = 0.22f;
    public static final float GHOST_SELECTED_G = 0.55f;
    public static final float GHOST_SELECTED_B = 0.40f;
    public static final float GHOST_SELECTED_A = 1f;

    public static final String TR_TITLE = "shell.title";
    public static final String TR_PLAY = "shell.play";
    public static final String TR_SETTINGS = "shell.settings";
    public static final String TR_LOCALE_TOGGLE = "shell.locale_toggle";
    public static final String TR_MUSIC = "shell.music";
    public static final String TR_VOLUME = "shell.volume";
    public static final String TR_HINTS = "shell.hints";
    public static final String TR_DIFF_EASY = "shell.diff_easy";
    public static final String TR_DIFF_HARD = "shell.diff_hard";
    public static final String TR_CHROME_LABEL = "shell.chrome_label";

    private enum Mode {
        MENU,
        SETTINGS,
        GAMEPLAY
    }

    private EngineServices services;
    private Font hudFont;
    private Mode mode = Mode.MENU;
    private int lastOverlayW;
    private int lastOverlayH;
    private Button playButton;
    private Toggle musicToggle;
    private Slider volumeSlider;
    private CheckBox hintsCheckBox;
    private Dropdown difficultyDropdown;
    private ModalOverlay settingsModal;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        services.localization().load(STRINGS_PATH);
        String locale = services.save().getString(KEY_LOCALE, "en");
        services.localization().setLocale(locale);

        services.scenes().load(MENU_PATH);
        hudFont = services.ui().createFont(HUD_FONT);
        mode = Mode.MENU;
        buildMenuUi();
        services.graphics().setTitle("Shell — ticket 11");
    }

    @Override
    public void update(float delta) {
        if (services == null || mode == Mode.GAMEPLAY) {
            return;
        }

        UiKit kit = services.uiKit();
        UiActions.poll(services.actions(), kit.focusScope());
        // Slider drag / Scroll pan / same-target release activate (pan + drag-off cancel).
        handleHit(UiPointers.poll(services.input(), kit));

        if (services.actions().justPressed("ui_accept")) {
            handleHit(kit.focusScope().activateFocused());
        }

        if (mode == Mode.SETTINGS && services.actions().justPressed("ui_cancel")) {
            if (difficultyDropdown != null && difficultyDropdown.open()) {
                difficultyDropdown.open(false);
                services.uiKit().layout();
            } else {
                closeSettings();
            }
        }

        if (mode == Mode.SETTINGS) {
            persistSettingsStub();
        }
    }

    @Override
    public void render() {
        // World retained scene is drawn by the backend; overlay carries UiKit.
    }

    @Override
    public void renderOverlay() {
        if (services == null || mode == Mode.GAMEPLAY || hudFont == null) {
            return;
        }
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        lastOverlayW = (int) w;
        lastOverlayH = (int) h;
        UiKit kit = services.uiKit();
        kit.setViewport(
                lastOverlayW,
                lastOverlayH,
                services.graphics().safeInsets(),
                overlayUiScale());
        kit.layout();
        kit.draw(services.draw2d(), hudFont);
    }

    @Override
    public void pause() {
        if (services == null) {
            return;
        }
        services.save().flush();
    }

    @Override
    public void dispose() {
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }

    /** {@code true} while menu or Settings modal is current (UiActions / UiPointers polled). */
    boolean menuMode() {
        return mode == Mode.MENU || mode == Mode.SETTINGS;
    }

    /** {@code true} while the Settings modal is open. */
    boolean settingsOpen() {
        return mode == Mode.SETTINGS;
    }

    /** Last graphics width passed to {@link UiKit#setViewport} from {@link #renderOverlay()}. */
    int lastOverlayViewportWidth() {
        return lastOverlayW;
    }

    /** Last graphics height passed to {@link UiKit#setViewport} from {@link #renderOverlay()}. */
    int lastOverlayViewportHeight() {
        return lastOverlayH;
    }

    /** Play button from the last menu build (test harness may disable it). */
    Button playButton() {
        return playButton;
    }

    private void handleHit(UiHit hit) {
        if (hit == null || !hit.activated()) {
            return;
        }
        String id = hit.id();
        if (ID_PLAY.equals(id)) {
            if (mode == Mode.SETTINGS) {
                return;
            }
            startGameplay();
        } else if (ID_SETTINGS.equals(id)) {
            if (mode == Mode.SETTINGS) {
                return;
            }
            openSettings();
        } else if (ID_LOCALE_TOGGLE.equals(id)) {
            toggleLocale();
        } else if (ID_MUSIC_TOGGLE.equals(id)
                || ID_HINTS_CHECKBOX.equals(id)
                || ID_DIFFICULTY.equals(id)
                || ID_DIFF_EASY.equals(id)
                || ID_DIFF_HARD.equals(id)) {
            persistSettingsStub();
        }
    }

    private void startGameplay() {
        services.uiKit().clear();
        playButton = null;
        musicToggle = null;
        volumeSlider = null;
        hintsCheckBox = null;
        difficultyDropdown = null;
        settingsModal = null;
        mode = Mode.GAMEPLAY;
        services.scenes().load(GAMEPLAY_PATH);
        services.log().info("Shell: gameplay — menu UiActions no longer polled");
    }

    private void openSettings() {
        mode = Mode.SETTINGS;
        if (settingsModal == null) {
            buildSettingsUi();
        } else {
            settingsModal.visible(true);
            services.uiKit().layout();
        }
        persistSettingsStub();
    }

    private void closeSettings() {
        persistSettingsStub();
        if (settingsModal != null) {
            settingsModal.visible(false);
        }
        mode = Mode.MENU;
        services.uiKit().layout();
    }

    private void toggleLocale() {
        Localization loc = services.localization();
        String next = "en".equals(loc.locale()) ? "es" : "en";
        loc.setLocale(next);
        Save save = services.save();
        save.putString(KEY_LOCALE, next);
        save.flush();
        services.uiKit().refreshLocalized(loc);
        services.uiKit().layout();
    }

    private void buildMenuUi() {
        UiKit kit = services.uiKit();
        kit.clear();
        musicToggle = null;
        volumeSlider = null;
        hintsCheckBox = null;
        difficultyDropdown = null;
        settingsModal = null;
        applyViewport(kit);
        applyTheme(kit);
        kit.bindMeasure(hudFont);

        buildHudPanel(kit);

        VBox menu = kit.vbox(ID_MENU);
        playButton = kit.buttonKey(ID_PLAY, TR_PLAY).icon(HUD_ICON);
        Button settings = kit.buttonKey(ID_SETTINGS, TR_SETTINGS).variation("ghost");
        menu.add(playButton);
        menu.add(settings);
        kit.focusScope().add(playButton);
        kit.focusScope().add(settings);
        dockHudStrip(kit);
        kit.refreshLocalized(services.localization());
        kit.layout();
    }

    private void buildSettingsUi() {
        UiKit kit = services.uiKit();
        boolean musicOn = services.save().getFloat(KEY_MUSIC, 1f) >= 0.5f;
        float volume = services.save().getFloat(KEY_VOLUME, 0.5f);
        boolean hintsOn = services.save().getFloat(KEY_HINTS, 1f) >= 0.5f;
        String difficulty = services.save().getString(KEY_DIFFICULTY, ID_DIFF_EASY);

        VBox rows = kit.vbox(ID_SETTINGS_ROWS);
        Grid settingsGrid = kit.grid(ID_SETTINGS_GRID).columns(2).gap(8f).pad(4f);
        Label musicLabel = kit.labelKey(ID_MUSIC_LABEL, TR_MUSIC);
        musicToggle = kit.toggle(ID_MUSIC_TOGGLE).checked(musicOn);
        musicToggle.labelledBy(musicLabel);
        Label volumeLabel = kit.labelKey(ID_VOLUME_LABEL, TR_VOLUME);
        volumeSlider =
                kit.slider(ID_VOLUME_SLIDER).min(0f).max(1f).step(0.1f).value(volume);
        volumeSlider.labelledBy(volumeLabel);
        settingsGrid.add(musicLabel).add(musicToggle).add(volumeLabel).add(volumeSlider);

        hintsCheckBox = kit.checkboxKey(ID_HINTS_CHECKBOX, TR_HINTS).checked(hintsOn);

        difficultyDropdown = kit.dropdown(ID_DIFFICULTY);
        difficultyDropdown.itemKey(ID_DIFF_EASY, TR_DIFF_EASY).itemKey(ID_DIFF_HARD, TR_DIFF_HARD);
        if (ID_DIFF_HARD.equals(difficulty) || LEGACY_DIFF_HARD.equals(difficulty)) {
            difficultyDropdown.selected(ID_DIFF_HARD);
        } else {
            difficultyDropdown.selected(ID_DIFF_EASY);
        }

        Button localeToggle = kit.buttonKey(ID_LOCALE_TOGGLE, TR_LOCALE_TOGGLE).selected(true);
        rows.add(settingsGrid);
        rows.add(hintsCheckBox);
        rows.add(difficultyDropdown);
        rows.add(localeToggle);

        settingsModal = kit.modalOverlay(ID_SETTINGS_MODAL);
        settingsModal.add(rows);
        kit.refreshLocalized(services.localization());
        kit.layout();
    }

    private void applyTheme(UiKit kit) {
        kit.setTheme(
                Theme.defaults()
                        .withPanelNine(
                                PANEL_SKIN,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER)
                        .withButtonVariation(
                                "ghost",
                                GHOST_FILL_R,
                                GHOST_FILL_G,
                                GHOST_FILL_B,
                                GHOST_FILL_A,
                                GHOST_SELECTED_R,
                                GHOST_SELECTED_G,
                                GHOST_SELECTED_B,
                                GHOST_SELECTED_A));
    }

    /** Top HUD band: padded Panel title with Theme nine-slice skin. */
    private void buildHudPanel(UiKit kit) {
        Panel hud = kit.panel(ID_HUD_PANEL).pad(HUD_PANEL_PAD);
        hud.labelKey(ID_TITLE, TR_TITLE).role(TextStyle.Role.TITLE);
    }

    /** Icon, ColorRect fill, and determinate progress, docked to the bottom of the content area. */
    private void dockHudStrip(UiKit kit) {
        HBox chrome = kit.hbox(ID_BOTTOM_CHROME);
        Image icon = kit.image(ID_HUD_ICON, HUD_ICON).size(HUD_ICON_SIZE, HUD_ICON_SIZE);
        ColorRect fill =
                kit.colorRect(ID_HUD_FILL)
                        .size(HUD_FILL_WIDTH, HUD_FILL_HEIGHT)
                        .color(0.90f, 0.28f, 0.24f, 1f);
        Label chromeLabel = kit.labelKey(ID_CHROME_LABEL, TR_CHROME_LABEL);
        ProgressBar loadProgress = kit.progress(ID_LOAD_PROGRESS).min(0f).max(1f).value(0.4f);
        chrome.add(icon);
        chrome.add(fill);
        chrome.add(chromeLabel);
        chrome.expand(loadProgress);
        chrome.add(loadProgress);
        kit.dock(chrome, Dock.BOTTOM);
    }

    /** Stub persist for music Toggle, volume Slider, hints CheckBox, difficulty Dropdown. */
    private void persistSettingsStub() {
        if (services == null) {
            return;
        }
        Save save = services.save();
        if (musicToggle != null) {
            save.putFloat(KEY_MUSIC, musicToggle.checked() ? 1f : 0f);
        }
        if (volumeSlider != null) {
            save.putFloat(KEY_VOLUME, volumeSlider.value());
        }
        if (hintsCheckBox != null) {
            save.putFloat(KEY_HINTS, hintsCheckBox.checked() ? 1f : 0f);
        }
        if (difficultyDropdown != null && difficultyDropdown.selectedId() != null) {
            save.putString(KEY_DIFFICULTY, difficultyDropdown.selectedId());
        }
    }

    private void applyViewport(UiKit kit) {
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        kit.setViewport(
                (int) w, (int) h, services.graphics().safeInsets(), overlayUiScale());
    }

    /** Density relative to mdpi so overlay leaves keep a similar physical size across hosts. */
    private float overlayUiScale() {
        return services.graphics().density();
    }
}
