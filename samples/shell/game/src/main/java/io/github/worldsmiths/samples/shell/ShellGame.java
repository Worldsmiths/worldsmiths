package io.github.worldsmiths.samples.shell;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Save;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.CheckBox;
import io.github.worldsmiths.core.ui.Dropdown;
import io.github.worldsmiths.core.ui.ModalOverlay;
import io.github.worldsmiths.core.ui.Slider;
import io.github.worldsmiths.core.ui.Toggle;
import io.github.worldsmiths.core.ui.UiActions;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.UiPointers;

/**
 * Product-shell sample for ticket <b>11</b> / UiKit basics chrome: menu VBox Play/Settings under a
 * padded skinned HUD Panel, Settings hosted inside {@code settings-modal} with music/volume in a
 * Grid, labeled CheckBox, difficulty Dropdown, locale toggle, determinate ProgressBar beside an
 * Image in a bottom-docked HUD strip, save + {@link UiKit#refreshLocalized}, music Toggle and
 * volume Slider {@code labelledBy}. Overlay {@code setViewport} passes {@code
 * graphics.safeInsets()} and {@code graphics.density()} as {@code uiScale}. Escape / Android Back /
 * pad B close an open dropdown first, then Settings. Play → {@code scenes().load} gameplay with
 * UiKit clear on hop. Polls {@link UiActions} and {@link UiPointers} only while the menu (or
 * Settings) is current; draws UiKit from {@link #renderOverlay()} using graphics width/height (not
 * FIT logical). Menu tree and Theme load from packaged {@code ui/menu.json} and {@code
 * ui/theme.json}; Settings attaches from {@code ui/settings.json} so document ids stay. Java still
 * applies save-backed Settings values after attach.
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
    public static final String UI_MENU_PATH = "ui/menu.json";
    public static final String UI_SETTINGS_PATH = "ui/settings.json";
    public static final String UI_THEME_PATH = "ui/theme.json";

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
            Dropdown dropdown = difficulty();
            if (dropdown != null && dropdown.open()) {
                dropdown.open(false);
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

    /** Play button from the last menu load (test harness may disable it). */
    Button playButton() {
        if (services != null) {
            playButton = services.uiKit().findButton(ID_PLAY);
        }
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
        bindLoadedWidgets();
        if (settingsModal != null) {
            settingsModal.visible(true);
            services.uiKit().layout();
        }
        persistSettingsStub();
    }

    private void closeSettings() {
        persistSettingsStub();
        ModalOverlay modal = settings();
        if (modal != null) {
            modal.visible(false);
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
        playButton = null;
        musicToggle = null;
        volumeSlider = null;
        hintsCheckBox = null;
        difficultyDropdown = null;
        settingsModal = null;
        applyViewport(kit);
        kit.bindMeasure(hudFont);
        kit.loadTheme(UI_THEME_PATH);
        kit.load(UI_MENU_PATH);
        kit.add(UI_SETTINGS_PATH);
        bindLoadedWidgets();
        applySavedSettings();
        kit.refreshLocalized(services.localization());
        kit.layout();
    }

    private void bindLoadedWidgets() {
        UiKit kit = services.uiKit();
        playButton = kit.findButton(ID_PLAY);
        musicToggle = kit.findToggle(ID_MUSIC_TOGGLE);
        volumeSlider = kit.findSlider(ID_VOLUME_SLIDER);
        hintsCheckBox = kit.findCheckBox(ID_HINTS_CHECKBOX);
        difficultyDropdown = kit.findDropdown(ID_DIFFICULTY);
        settingsModal = kit.findModal(ID_SETTINGS_MODAL);
    }

    /** Save-backed Settings values cannot live in the static UI document. */
    private void applySavedSettings() {
        boolean musicOn = services.save().getFloat(KEY_MUSIC, 1f) >= 0.5f;
        float volume = services.save().getFloat(KEY_VOLUME, 0.5f);
        boolean hintsOn = services.save().getFloat(KEY_HINTS, 1f) >= 0.5f;
        String difficulty = services.save().getString(KEY_DIFFICULTY, ID_DIFF_EASY);

        Toggle music = music();
        if (music != null) {
            music.checked(musicOn);
        }
        Slider volumeControl = volume();
        if (volumeControl != null) {
            volumeControl.min(0f).max(1f).step(0.1f).value(volume);
        }
        CheckBox hints = hints();
        if (hints != null) {
            hints.checked(hintsOn);
        }
        Dropdown dropdown = difficulty();
        if (dropdown != null) {
            if (ID_DIFF_HARD.equals(difficulty) || LEGACY_DIFF_HARD.equals(difficulty)) {
                dropdown.selected(ID_DIFF_HARD);
            } else {
                dropdown.selected(ID_DIFF_EASY);
            }
        }
    }

    private Toggle music() {
        if (services != null) {
            musicToggle = services.uiKit().findToggle(ID_MUSIC_TOGGLE);
        }
        return musicToggle;
    }

    private Slider volume() {
        if (services != null) {
            volumeSlider = services.uiKit().findSlider(ID_VOLUME_SLIDER);
        }
        return volumeSlider;
    }

    private CheckBox hints() {
        if (services != null) {
            hintsCheckBox = services.uiKit().findCheckBox(ID_HINTS_CHECKBOX);
        }
        return hintsCheckBox;
    }

    private Dropdown difficulty() {
        if (services != null) {
            difficultyDropdown = services.uiKit().findDropdown(ID_DIFFICULTY);
        }
        return difficultyDropdown;
    }

    private ModalOverlay settings() {
        if (services != null) {
            settingsModal = services.uiKit().findModal(ID_SETTINGS_MODAL);
        }
        return settingsModal;
    }

    /** Stub persist for music Toggle, volume Slider, hints CheckBox, difficulty Dropdown. */
    private void persistSettingsStub() {
        if (services == null) {
            return;
        }
        Save save = services.save();
        Toggle music = music();
        if (music != null) {
            save.putFloat(KEY_MUSIC, music.checked() ? 1f : 0f);
        }
        Slider volumeControl = volume();
        if (volumeControl != null) {
            save.putFloat(KEY_VOLUME, volumeControl.value());
        }
        CheckBox hintsBox = hints();
        if (hintsBox != null) {
            save.putFloat(KEY_HINTS, hintsBox.checked() ? 1f : 0f);
        }
        Dropdown dropdown = difficulty();
        if (dropdown != null && dropdown.selectedId() != null) {
            save.putString(KEY_DIFFICULTY, dropdown.selectedId());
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
