package io.github.worldsmiths.samples.shell;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Save;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.HBox;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.ModalOverlay;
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
 * Product-shell sample for ticket <b>11</b>: menu VBox Play/Settings, Settings modal locale
 * toggle via save + {@link UiKit#refreshLocalized}, Play → {@code scenes().load} gameplay with
 * UiKit clear on hop. Polls {@link UiActions} and {@link UiPointers} only while the menu (or
 * Settings) is current; draws UiKit from {@link #renderOverlay()} using graphics width/height
 * (not FIT logical).
 */
public final class ShellGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";
    public static final String MENU_PATH = "scenes/menu.json";
    public static final String GAMEPLAY_PATH = "scenes/gameplay.json";

    public static final String KEY_LOCALE = "locale";
    public static final String KEY_MUSIC = "music";
    public static final String KEY_VOLUME = "volume";

    public static final String ID_MENU = "shell-menu";
    public static final String ID_TITLE = "shell-title";
    public static final String ID_PLAY = "play";
    public static final String ID_SETTINGS = "settings";
    public static final String ID_SETTINGS_MODAL = "settings-modal";
    public static final String ID_LOCALE_TOGGLE = "locale-toggle";
    public static final String ID_SETTINGS_ROWS = "settings-rows";
    public static final String ID_MUSIC_ROW = "music-row";
    public static final String ID_MUSIC_LABEL = "music-label";
    public static final String ID_MUSIC_TOGGLE = "music-toggle";
    public static final String ID_VOLUME_ROW = "volume-row";
    public static final String ID_VOLUME_LABEL = "volume-label";
    public static final String ID_VOLUME_SLIDER = "volume-slider";

    public static final String TR_TITLE = "shell.title";
    public static final String TR_PLAY = "shell.play";
    public static final String TR_SETTINGS = "shell.settings";
    public static final String TR_LOCALE_TOGGLE = "shell.locale_toggle";
    public static final String TR_MUSIC = "shell.music";
    public static final String TR_VOLUME = "shell.volume";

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
        // Slider drag / Scroll pan — must run before edged hit so pan consume can suppress activate.
        boolean pointerConsumed = UiPointers.poll(services.input(), kit);

        if (services.actions().justPressed("ui_accept")) {
            handleHit(kit.focusScope().activateFocused());
        }

        // Edged pointer only — hover / held touch must not multi-fire activate (AC9).
        // Skip hit when UiPointers consumed the gesture as pan/drag (HLD §04/§06).
        if (!pointerConsumed && services.input().justTouched()) {
            handleHit(kit.hit(services.input().getX(), services.input().getY()));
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
        kit.setViewport(lastOverlayW, lastOverlayH, Insets.ZERO, 1f);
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
            toggleLocaleAndCloseSettings();
        } else if (ID_MUSIC_TOGGLE.equals(id)) {
            persistSettingsStub();
        }
    }

    private void startGameplay() {
        services.uiKit().clear();
        playButton = null;
        musicToggle = null;
        volumeSlider = null;
        mode = Mode.GAMEPLAY;
        services.scenes().load(GAMEPLAY_PATH);
        services.log().info("Shell: gameplay — menu UiActions no longer polled");
    }

    private void openSettings() {
        mode = Mode.SETTINGS;
        buildSettingsUi();
    }

    private void toggleLocaleAndCloseSettings() {
        Localization loc = services.localization();
        String next = "en".equals(loc.locale()) ? "es" : "en";
        loc.setLocale(next);
        Save save = services.save();
        save.putString(KEY_LOCALE, next);
        save.flush();
        // Rebuild menu so key-bound leaves resolve under the new locale without a stale modal.
        mode = Mode.MENU;
        buildMenuUi();
    }

    private void buildMenuUi() {
        UiKit kit = services.uiKit();
        kit.clear();
        musicToggle = null;
        volumeSlider = null;
        applyViewport(kit);
        kit.setTheme(Theme.defaults());
        kit.bindMeasure(hudFont);

        VBox menu = kit.vbox(ID_MENU);
        Label title = kit.labelKey(ID_TITLE, TR_TITLE).role(TextStyle.Role.TITLE);
        playButton = kit.buttonKey(ID_PLAY, TR_PLAY);
        Button settings = kit.buttonKey(ID_SETTINGS, TR_SETTINGS);
        menu.add(title);
        menu.add(playButton);
        menu.add(settings);
        kit.focusScope().add(playButton);
        kit.focusScope().add(settings);
        kit.refreshLocalized(services.localization());
        kit.layout();
    }

    private void buildSettingsUi() {
        UiKit kit = services.uiKit();
        kit.clear();
        playButton = null;
        applyViewport(kit);
        kit.setTheme(Theme.defaults());
        kit.bindMeasure(hudFont);

        // Keep a title under the modal so Settings still paints localized chrome.
        VBox menu = kit.vbox(ID_MENU);
        menu.add(kit.labelKey(ID_TITLE, TR_TITLE).role(TextStyle.Role.TITLE));

        boolean musicOn = services.save().getFloat(KEY_MUSIC, 1f) >= 0.5f;
        float volume = services.save().getFloat(KEY_VOLUME, 0.5f);

        VBox rows = kit.vbox(ID_SETTINGS_ROWS);
        HBox musicRow = kit.hbox(ID_MUSIC_ROW);
        Label musicLabel = kit.labelKey(ID_MUSIC_LABEL, TR_MUSIC);
        musicToggle = kit.toggle(ID_MUSIC_TOGGLE).checked(musicOn);
        musicRow.add(musicLabel);
        musicRow.add(musicToggle);

        HBox volumeRow = kit.hbox(ID_VOLUME_ROW);
        Label volumeLabel = kit.labelKey(ID_VOLUME_LABEL, TR_VOLUME);
        volumeSlider =
                kit.slider(ID_VOLUME_SLIDER).min(0f).max(1f).step(0.1f).value(volume);
        volumeRow.add(volumeLabel);
        volumeRow.add(volumeSlider);

        rows.add(musicRow);
        rows.add(volumeRow);
        menu.add(rows);

        ModalOverlay modal = kit.modalOverlay(ID_SETTINGS_MODAL);
        // Modal dismiss API is literal-only; resolve the toggle label from the active locale.
        Button localeToggle =
                modal.dismiss(ID_LOCALE_TOGGLE, services.localization().tr(TR_LOCALE_TOGGLE));

        // Focus: settings controls first, locale dismiss last.
        kit.focusScope().add(musicToggle);
        kit.focusScope().add(volumeSlider);
        kit.focusScope().add(localeToggle);
        kit.refreshLocalized(services.localization());
        kit.layout();
        persistSettingsStub();
    }

    /** Stub persist for music Toggle + volume Slider (float OK; no audio bus yet). */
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
        kit.setViewport((int) w, (int) h, Insets.ZERO, 1f);
    }
}
