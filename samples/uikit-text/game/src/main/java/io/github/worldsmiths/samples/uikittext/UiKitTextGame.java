package io.github.worldsmiths.samples.uikittext;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.CheckBox;
import io.github.worldsmiths.core.ui.FocusScope;
import io.github.worldsmiths.core.ui.Grid;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.Panel;
import io.github.worldsmiths.core.ui.ProgressBar;
import io.github.worldsmiths.core.ui.Radio;
import io.github.worldsmiths.core.ui.RadioGroup;
import io.github.worldsmiths.core.ui.Scroll;
import io.github.worldsmiths.core.ui.Slider;
import io.github.worldsmiths.core.ui.TextField;
import io.github.worldsmiths.core.ui.TextStyle;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.Toggle;
import io.github.worldsmiths.core.ui.UiActions;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.UiPointers;
import io.github.worldsmiths.core.ui.UiText;
import io.github.worldsmiths.core.ui.VBox;

/**
 * Golden gallery for Input text / UiKit {@link TextField}: Panel + Grid of Toggle / Slider /
 * CheckBox / Radio / Progress beside a name TextField row. Author loop polls {@link UiActions},
 * {@link UiPointers}, and {@link UiText} once per frame, then layout/draw from {@link
 * #renderOverlay()}.
 */
public final class UiKitTextGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";
    public static final String PANEL_SKIN = "ui/panel.png";

    public static final String ID_HUD_PANEL = "hud-panel";
    public static final String ID_TITLE = "gallery-title";
    public static final String ID_SCROLL = "gallery-scroll";
    public static final String ID_ROOT = "gallery-root";
    public static final String ID_WIDGET_GRID = "widget-grid";
    public static final String ID_NAME_LABEL = "name-label";
    public static final String ID_PLAYER_NAME = "player_name";
    public static final String ID_MUSIC_LABEL = "music-label";
    public static final String ID_MUSIC_TOGGLE = "music-toggle";
    public static final String ID_VOLUME_LABEL = "volume-label";
    public static final String ID_VOLUME_SLIDER = "volume-slider";
    public static final String ID_HINTS_CHECKBOX = "hints-checkbox";
    public static final String ID_DIFFICULTY_GROUP = "difficulty-group";
    public static final String ID_DIFF_EASY = "diff-easy";
    public static final String ID_DIFF_HARD = "diff-hard";
    public static final String ID_LOAD_PROGRESS = "load-progress";

    public static final String TR_TITLE = "uikit_text.title";
    public static final String TR_NAME = "uikit_text.name";
    public static final String TR_MUSIC = "uikit_text.music";
    public static final String TR_VOLUME = "uikit_text.volume";
    public static final String TR_HINTS = "uikit_text.hints";
    public static final String TR_DIFF_EASY = "uikit_text.diff_easy";
    public static final String TR_DIFF_HARD = "uikit_text.diff_hard";

    public static final float PANEL_PAD = 8f;
    public static final float PANEL_NINE_BORDER = 8f;

    private EngineServices services;
    private Font hudFont;
    private TextField nameField;
    private int lastOverlayW;
    private int lastOverlayH;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.localization().load(STRINGS_PATH);
        hudFont = services.ui().createFont(HUD_FONT);
        services.graphics().setTitle("UiKit Text — gallery");
        buildGallery();
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        UiKit kit = services.uiKit();
        FocusScope focus = kit.focusScope();
        UiActions.poll(services.actions(), focus);
        UiPointers.poll(services.input(), kit);
        UiText.poll(services.input(), services.actions(), focus);

        if (services.actions().justPressed("ui_accept")
                && !ID_PLAYER_NAME.equals(focus.focusedId())) {
            handleHit(focus.activateFocused());
        }
    }

    @Override
    public void render() {
        // World retained scene unused; overlay carries UiKit.
    }

    @Override
    public void renderOverlay() {
        if (services == null || hudFont == null) {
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
                lastOverlayW, lastOverlayH, services.graphics().safeInsets(), overlayUiScale());
        kit.layout();
        kit.draw(services.draw2d(), hudFont);
    }

    @Override
    public void dispose() {
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }

    /** Name TextField from the gallery build. */
    TextField nameField() {
        return nameField;
    }

    int lastOverlayViewportWidth() {
        return lastOverlayW;
    }

    int lastOverlayViewportHeight() {
        return lastOverlayH;
    }

    private void handleHit(UiHit hit) {
        // Gallery is observational — Toggle / CheckBox / Radio activate via FocusScope already.
        if (hit == null || !hit.activated()) {
            return;
        }
    }

    private void buildGallery() {
        UiKit kit = services.uiKit();
        kit.clear();
        applyViewport(kit);
        kit.setTheme(
                Theme.defaults()
                        .withPanelNine(
                                PANEL_SKIN,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER,
                                PANEL_NINE_BORDER));
        kit.bindMeasure(hudFont);
        kit.bindInput(services.input());

        Panel hud = kit.panel(ID_HUD_PANEL).pad(PANEL_PAD);
        hud.labelKey(ID_TITLE, TR_TITLE).role(TextStyle.Role.TITLE);

        VBox root = kit.vbox(ID_ROOT);

        Label nameLabel = kit.labelKey(ID_NAME_LABEL, TR_NAME);
        nameField = kit.textField(ID_PLAYER_NAME).placeholder("Name");
        nameField.labelledBy(nameLabel);
        Grid nameRow = kit.grid("name-row").columns(2).gap(8f);
        nameRow.add(nameLabel).add(nameField);

        Grid widgets = kit.grid(ID_WIDGET_GRID).columns(2).gap(8f).pad(4f);
        Label musicLabel = kit.labelKey(ID_MUSIC_LABEL, TR_MUSIC);
        Toggle music = kit.toggle(ID_MUSIC_TOGGLE).checked(true);
        music.labelledBy(musicLabel);
        Label volumeLabel = kit.labelKey(ID_VOLUME_LABEL, TR_VOLUME);
        Slider volume = kit.slider(ID_VOLUME_SLIDER).min(0f).max(1f).step(0.1f).value(0.5f);
        volume.labelledBy(volumeLabel);
        widgets.add(musicLabel).add(music).add(volumeLabel).add(volume);

        CheckBox hints = kit.checkboxKey(ID_HINTS_CHECKBOX, TR_HINTS).checked(true);
        RadioGroup difficulty = kit.radioGroup(ID_DIFFICULTY_GROUP);
        Radio easy = kit.radioKey(ID_DIFF_EASY, TR_DIFF_EASY);
        Radio hard = kit.radioKey(ID_DIFF_HARD, TR_DIFF_HARD);
        difficulty.add(easy).add(hard);
        difficulty.selected(ID_DIFF_EASY);
        ProgressBar load = kit.progress(ID_LOAD_PROGRESS).min(0f).max(1f).value(0.4f);

        root.add(nameRow);
        root.add(widgets);
        root.add(hints);
        root.add(difficulty);
        root.add(load);

        Scroll scroll = kit.scroll(ID_SCROLL);
        scroll.add(root);

        FocusScope focus = kit.focusScope();
        focus.add(nameField);
        focus.add(music);
        focus.add(volume);
        focus.add(hints);
        focus.add(easy);
        focus.add(hard);

        kit.refreshLocalized(services.localization());
        kit.layout();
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
        kit.setViewport((int) w, (int) h, services.graphics().safeInsets(), overlayUiScale());
    }

    /** Density relative to mdpi so every UiKit leaf keeps a similar physical size across hosts. */
    private float overlayUiScale() {
        float density = services.graphics().density();
        if (!(density > 0f) || Float.isInfinite(density)) {
            return 1f;
        }
        return density;
    }
}
