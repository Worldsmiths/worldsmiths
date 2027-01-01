package io.github.worldsmiths.samples.uikittext;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.CheckBox;
import io.github.worldsmiths.core.ui.ColorRect;
import io.github.worldsmiths.core.ui.Dock;
import io.github.worldsmiths.core.ui.Dropdown;
import io.github.worldsmiths.core.ui.FocusScope;
import io.github.worldsmiths.core.ui.Grid;
import io.github.worldsmiths.core.ui.HBox;
import io.github.worldsmiths.core.ui.Image;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.List;
import io.github.worldsmiths.core.ui.ModalOverlay;
import io.github.worldsmiths.core.ui.Panel;
import io.github.worldsmiths.core.ui.ProgressBar;
import io.github.worldsmiths.core.ui.Radio;
import io.github.worldsmiths.core.ui.RadioGroup;
import io.github.worldsmiths.core.ui.Scroll;
import io.github.worldsmiths.core.ui.Slider;
import io.github.worldsmiths.core.ui.Spacer;
import io.github.worldsmiths.core.ui.Tabs;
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
 * Golden gallery for Input text / UiKit {@link TextField} plus founder visual proof for Theme
 * skins, ColorRect, Image tint, Button icon, Radio wrap chips, Label skins, and previously missing
 * kit widgets. Author loop polls {@link UiActions}, {@link UiPointers}, and {@link UiText} once per
 * frame, then layout/draw from {@link #renderOverlay()}.
 */
public final class UiKitTextGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";
    public static final String PANEL_SKIN = "ui/panel.png";
    public static final String GALLERY_ICON = "ui/gallery-icon.png";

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

    public static final String ID_SECTION_BUTTONS = "section-buttons";
    public static final String ID_BTN_DEFAULT = "btn-default";
    public static final String ID_BTN_GHOST = "btn-ghost";
    public static final String ID_BTN_SELECTED = "btn-selected";
    public static final String ID_BTN_DISABLED = "btn-disabled";
    public static final String ID_BTN_ICON = "btn-icon";
    public static final String ID_BTN_ICON_TINT = "btn-icon-tint";
    public static final String ID_SECTION_IMAGES = "section-images";
    public static final String ID_IMAGE_DEFAULT = "image-default";
    public static final String ID_IMAGE_TINTED = "image-tinted";
    public static final String ID_SECTION_COLOR_RECTS = "section-color-rects";
    public static final String ID_COLOR_RECT = "color-rect";
    public static final String ID_COLOR_CIRCLE = "color-circle";
    public static final String ID_SECTION_RADIOS = "section-radios";
    public static final String ID_CHIP_GROUP = "chip-group";
    public static final String ID_CHIP_FIRE = "chip-fire";
    public static final String ID_CHIP_ICE = "chip-ice";
    public static final String ID_CHIP_VOLT = "chip-volt";
    public static final String ID_CHIP_WIND = "chip-wind";
    public static final String ID_CHIP_EARTH = "chip-earth";
    public static final String ID_CHIP_LIGHT = "chip-light";
    public static final String ID_CHIP_DARK = "chip-dark";
    public static final String ID_CHIP_AQUA = "chip-aqua";
    public static final String ID_CHIP_METAL = "chip-metal";
    public static final String ID_CHIP_WOOD = "chip-wood";
    public static final String ID_CHIP_SAND = "chip-sand";
    public static final String ID_CHIP_MIST = "chip-mist";
    public static final String ID_SECTION_LABELS = "section-labels";
    public static final String ID_LABEL_UNSET = "label-unset";
    public static final String ID_LABEL_CAPTION = "label-caption";
    public static final String ID_LABEL_BANNER = "label-banner";
    public static final String ID_LABEL_PRACTICE = "label-practice";
    public static final String ID_LABEL_EXPLICIT = "label-explicit";
    public static final String ID_SECTION_WIDGETS = "section-widgets";
    public static final String ID_HBOX_SPACER = "hbox-spacer";
    public static final String ID_SPACER = "gallery-spacer";
    public static final String ID_DROPDOWN = "gallery-dropdown";
    public static final String ID_LIST = "gallery-list";
    public static final String ID_TABS = "gallery-tabs";
    public static final String ID_MODAL_OPEN = "btn-open-modal";
    public static final String ID_MODAL = "gallery-modal";
    public static final String ID_MODAL_DISMISS = "modal-dismiss";
    public static final String ID_DOCK_STRIP = "dock-strip";
    public static final String ID_DOCK_FILL = "dock-fill";

    public static final String TR_TITLE = "uikit_text.title";
    public static final String TR_NAME = "uikit_text.name";
    public static final String TR_MUSIC = "uikit_text.music";
    public static final String TR_VOLUME = "uikit_text.volume";
    public static final String TR_HINTS = "uikit_text.hints";
    public static final String TR_DIFF_EASY = "uikit_text.diff_easy";
    public static final String TR_DIFF_HARD = "uikit_text.diff_hard";
    public static final String TR_SECTION_BUTTONS = "uikit_text.section_buttons";
    public static final String TR_BTN_DEFAULT = "uikit_text.btn_default";
    public static final String TR_BTN_GHOST = "uikit_text.btn_ghost";
    public static final String TR_BTN_SELECTED = "uikit_text.btn_selected";
    public static final String TR_BTN_DISABLED = "uikit_text.btn_disabled";
    public static final String TR_BTN_ICON = "uikit_text.btn_icon";
    public static final String TR_BTN_ICON_TINT = "uikit_text.btn_icon_tint";
    public static final String TR_SECTION_IMAGES = "uikit_text.section_images";
    public static final String TR_IMAGE_DEFAULT = "uikit_text.image_default";
    public static final String TR_IMAGE_TINTED = "uikit_text.image_tinted";
    public static final String TR_SECTION_COLOR_RECTS = "uikit_text.section_color_rects";
    public static final String TR_COLOR_RECT = "uikit_text.color_rect";
    public static final String TR_COLOR_CIRCLE = "uikit_text.color_circle";
    public static final String TR_SECTION_RADIOS = "uikit_text.section_radios";
    public static final String TR_CHIP_FIRE = "uikit_text.chip_fire";
    public static final String TR_CHIP_ICE = "uikit_text.chip_ice";
    public static final String TR_CHIP_VOLT = "uikit_text.chip_volt";
    public static final String TR_CHIP_WIND = "uikit_text.chip_wind";
    public static final String TR_CHIP_EARTH = "uikit_text.chip_earth";
    public static final String TR_CHIP_LIGHT = "uikit_text.chip_light";
    public static final String TR_CHIP_DARK = "uikit_text.chip_dark";
    public static final String TR_CHIP_AQUA = "uikit_text.chip_aqua";
    public static final String TR_CHIP_METAL = "uikit_text.chip_metal";
    public static final String TR_CHIP_WOOD = "uikit_text.chip_wood";
    public static final String TR_CHIP_SAND = "uikit_text.chip_sand";
    public static final String TR_CHIP_MIST = "uikit_text.chip_mist";
    public static final String TR_SECTION_LABELS = "uikit_text.section_labels";
    public static final String TR_LABEL_UNSET = "uikit_text.label_unset";
    public static final String TR_LABEL_CAPTION = "uikit_text.label_caption";
    public static final String TR_LABEL_BANNER = "uikit_text.label_banner";
    public static final String TR_LABEL_PRACTICE = "uikit_text.label_practice";
    public static final String TR_LABEL_EXPLICIT = "uikit_text.label_explicit";
    public static final String TR_SECTION_WIDGETS = "uikit_text.section_widgets";
    public static final String TR_HBOX_LEFT = "uikit_text.hbox_left";
    public static final String TR_HBOX_RIGHT = "uikit_text.hbox_right";
    public static final String TR_DROP_EASY = "uikit_text.drop_easy";
    public static final String TR_DROP_HARD = "uikit_text.drop_hard";
    public static final String TR_LIST_ALPHA = "uikit_text.list_alpha";
    public static final String TR_LIST_BETA = "uikit_text.list_beta";
    public static final String TR_LIST_GAMMA = "uikit_text.list_gamma";
    public static final String TR_TAB_ONE = "uikit_text.tab_one";
    public static final String TR_TAB_TWO = "uikit_text.tab_two";
    public static final String TR_TAB_ONE_BODY = "uikit_text.tab_one_body";
    public static final String TR_TAB_TWO_BODY = "uikit_text.tab_two_body";
    public static final String TR_MODAL_OPEN = "uikit_text.modal_open";
    public static final String TR_MODAL_BODY = "uikit_text.modal_body";
    public static final String TR_MODAL_DISMISS = "uikit_text.modal_dismiss";
    public static final String TR_DOCK_LABEL = "uikit_text.dock_label";

    public static final float PANEL_PAD = 8f;
    public static final float PANEL_NINE_BORDER = 8f;
    public static final float GALLERY_ICON_SIZE = 32f;
    public static final float COLOR_RECT_W = 48f;
    public static final float COLOR_RECT_H = 24f;
    public static final float COLOR_CIRCLE_SIZE = 24f;
    public static final float SPACER_SIZE = 48f;
    public static final float LIST_VIEWPORT_H = 96f;

    public static final float GHOST_FILL_R = 0.38f;
    public static final float GHOST_FILL_G = 0.42f;
    public static final float GHOST_FILL_B = 0.50f;
    public static final float GHOST_FILL_A = 0.92f;
    public static final float GHOST_SELECTED_R = 0.55f;
    public static final float GHOST_SELECTED_G = 0.28f;
    public static final float GHOST_SELECTED_B = 0.78f;
    public static final float GHOST_SELECTED_A = 1f;
    public static final float CHIP_FILL_R = 0.78f;
    public static final float CHIP_FILL_G = 0.32f;
    public static final float CHIP_FILL_B = 0.12f;
    public static final float CHIP_FILL_A = 1f;
    public static final float CHIP_SELECTED_R = 0.18f;
    public static final float CHIP_SELECTED_G = 0.62f;
    public static final float CHIP_SELECTED_B = 0.48f;
    public static final float CHIP_SELECTED_A = 1f;

    private EngineServices services;
    private Font hudFont;
    private TextField nameField;
    private ModalOverlay modal;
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
        handleHit(UiPointers.poll(services.input(), kit));
        UiText.poll(services.input(), services.actions(), focus);

        if (services.actions().justPressed("ui_accept")
                && !ID_PLAYER_NAME.equals(focus.focusedId())) {
            handleHit(focus.activateFocused());
        }
        if (modal != null
                && modal.visible()
                && services.actions().justPressed("ui_cancel")) {
            closeModal();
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
        if (hit == null || !hit.activated()) {
            return;
        }
        if (ID_MODAL_OPEN.equals(hit.id())) {
            openModal();
        } else if (ID_MODAL_DISMISS.equals(hit.id())) {
            closeModal();
        }
    }

    private void openModal() {
        if (modal == null) {
            return;
        }
        modal.visible(true);
        services.uiKit().layout();
    }

    private void closeModal() {
        if (modal == null) {
            return;
        }
        modal.visible(false);
        services.uiKit().layout();
    }

    private void buildGallery() {
        UiKit kit = services.uiKit();
        kit.clear();
        applyViewport(kit);
        kit.setTheme(galleryTheme());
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

        FocusScope focus = kit.focusScope();
        focus.add(nameField);
        focus.add(music);
        focus.add(volume);
        focus.add(hints);
        focus.add(easy);
        focus.add(hard);

        addButtonSection(kit, root, focus);
        addImageSection(kit, root);
        addColorRectSection(kit, root);
        addChipSection(kit, root, focus);
        addLabelSection(kit, root);
        addWidgetSection(kit, root, focus);

        Scroll scroll = kit.scroll(ID_SCROLL);
        scroll.followFocus(true);
        scroll.add(root);

        dockStrip(kit);
        buildModal(kit, focus);

        kit.refreshLocalized(services.localization());
        kit.layout();
    }

    private Theme galleryTheme() {
        return Theme.defaults()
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
                        GHOST_SELECTED_A)
                .withRadioVariation(
                        "chip",
                        CHIP_FILL_R,
                        CHIP_FILL_G,
                        CHIP_FILL_B,
                        CHIP_FILL_A,
                        CHIP_SELECTED_R,
                        CHIP_SELECTED_G,
                        CHIP_SELECTED_B,
                        CHIP_SELECTED_A)
                .withLabelVariation(
                        "caption", 0.70f, 0.74f, 0.80f, 1f, 0.16f, 0.16f, 0.20f, 1f)
                .withLabelVariation(
                        "banner", 0.98f, 0.92f, 0.52f, 1f, 0.40f, 0.18f, 0.06f, 1f)
                .withLabelVariation(
                        "practice", 0.82f, 0.98f, 0.88f, 1f, 0.06f, 0.32f, 0.24f, 1f);
    }

    private void addButtonSection(UiKit kit, VBox root, FocusScope focus) {
        root.add(kit.labelKey(ID_SECTION_BUTTONS, TR_SECTION_BUTTONS).role(TextStyle.Role.TITLE));
        Grid row = kit.grid("buttons-grid").columns(2).gap(8f);
        Button def = kit.buttonKey(ID_BTN_DEFAULT, TR_BTN_DEFAULT);
        Button ghost = kit.buttonKey(ID_BTN_GHOST, TR_BTN_GHOST).variation("ghost");
        Button selected = kit.buttonKey(ID_BTN_SELECTED, TR_BTN_SELECTED).selected(true);
        Button disabled = kit.buttonKey(ID_BTN_DISABLED, TR_BTN_DISABLED).enabled(false);
        Button icon = kit.buttonKey(ID_BTN_ICON, TR_BTN_ICON).icon(GALLERY_ICON);
        Button iconTint =
                kit.buttonKey(ID_BTN_ICON_TINT, TR_BTN_ICON_TINT)
                        .icon(GALLERY_ICON)
                        .iconTint(0.20f, 0.85f, 0.35f, 1f);
        row.add(def).add(ghost).add(selected).add(disabled).add(icon).add(iconTint);
        root.add(row);
        focus.add(def);
        focus.add(ghost);
        focus.add(selected);
        focus.add(disabled);
        focus.add(icon);
        focus.add(iconTint);
    }

    private void addImageSection(UiKit kit, VBox root) {
        root.add(kit.labelKey(ID_SECTION_IMAGES, TR_SECTION_IMAGES).role(TextStyle.Role.TITLE));
        HBox row = kit.hbox("images-row").gap(8f);
        VBox defCol = kit.vbox("images-default-col").gap(4f);
        defCol.add(kit.labelKey("image-default-label", TR_IMAGE_DEFAULT));
        Image def = kit.image(ID_IMAGE_DEFAULT, GALLERY_ICON).size(GALLERY_ICON_SIZE, GALLERY_ICON_SIZE);
        defCol.add(def);
        VBox tintCol = kit.vbox("images-tint-col").gap(4f);
        tintCol.add(kit.labelKey("image-tinted-label", TR_IMAGE_TINTED));
        Image tinted =
                kit.image(ID_IMAGE_TINTED, GALLERY_ICON)
                        .size(GALLERY_ICON_SIZE, GALLERY_ICON_SIZE)
                        .tint(0.95f, 0.25f, 0.55f, 1f);
        tintCol.add(tinted);
        row.add(defCol).add(tintCol);
        root.add(row);
    }

    private void addColorRectSection(UiKit kit, VBox root) {
        root.add(
                kit.labelKey(ID_SECTION_COLOR_RECTS, TR_SECTION_COLOR_RECTS)
                        .role(TextStyle.Role.TITLE));
        HBox row = kit.hbox("color-rects-row").gap(8f);
        VBox rectCol = kit.vbox("color-rect-col").gap(4f);
        rectCol.add(kit.labelKey("color-rect-label", TR_COLOR_RECT));
        ColorRect rect =
                kit.colorRect(ID_COLOR_RECT)
                        .size(COLOR_RECT_W, COLOR_RECT_H)
                        .color(0.90f, 0.22f, 0.20f, 1f);
        rectCol.add(rect);
        VBox circleCol = kit.vbox("color-circle-col").gap(4f);
        circleCol.add(kit.labelKey("color-circle-label", TR_COLOR_CIRCLE));
        ColorRect circle =
                kit.colorRect(ID_COLOR_CIRCLE)
                        .size(COLOR_CIRCLE_SIZE, COLOR_CIRCLE_SIZE)
                        .shape(ColorRect.Shape.CIRCLE)
                        .color(0.20f, 0.78f, 0.88f, 1f);
        circleCol.add(circle);
        row.add(rectCol).add(circleCol);
        root.add(row);
    }

    private void addChipSection(UiKit kit, VBox root, FocusScope focus) {
        root.add(kit.labelKey(ID_SECTION_RADIOS, TR_SECTION_RADIOS).role(TextStyle.Role.TITLE));
        RadioGroup chips = kit.radioGroup(ID_CHIP_GROUP);
        chips.orientation(RadioGroup.Orientation.HORIZONTAL).wrap(true);
        addChip(kit, chips, focus, ID_CHIP_FIRE, TR_CHIP_FIRE);
        addChip(kit, chips, focus, ID_CHIP_ICE, TR_CHIP_ICE);
        addChip(kit, chips, focus, ID_CHIP_VOLT, TR_CHIP_VOLT);
        addChip(kit, chips, focus, ID_CHIP_WIND, TR_CHIP_WIND);
        addChip(kit, chips, focus, ID_CHIP_EARTH, TR_CHIP_EARTH);
        addChip(kit, chips, focus, ID_CHIP_LIGHT, TR_CHIP_LIGHT);
        addChip(kit, chips, focus, ID_CHIP_DARK, TR_CHIP_DARK);
        addChip(kit, chips, focus, ID_CHIP_AQUA, TR_CHIP_AQUA);
        addChip(kit, chips, focus, ID_CHIP_METAL, TR_CHIP_METAL);
        addChip(kit, chips, focus, ID_CHIP_WOOD, TR_CHIP_WOOD);
        addChip(kit, chips, focus, ID_CHIP_SAND, TR_CHIP_SAND);
        addChip(kit, chips, focus, ID_CHIP_MIST, TR_CHIP_MIST);
        chips.selected(ID_CHIP_FIRE);
        root.add(chips);
    }

    private void addChip(
            UiKit kit, RadioGroup group, FocusScope focus, String id, String key) {
        Radio chip = kit.radioKey(id, key).variation("chip");
        group.add(chip);
        focus.add(chip);
    }

    private void addLabelSection(UiKit kit, VBox root) {
        root.add(kit.labelKey(ID_SECTION_LABELS, TR_SECTION_LABELS).role(TextStyle.Role.TITLE));
        root.add(kit.labelKey(ID_LABEL_UNSET, TR_LABEL_UNSET));
        root.add(kit.labelKey(ID_LABEL_CAPTION, TR_LABEL_CAPTION).variation("caption"));
        root.add(kit.labelKey(ID_LABEL_BANNER, TR_LABEL_BANNER).variation("banner"));
        root.add(kit.labelKey(ID_LABEL_PRACTICE, TR_LABEL_PRACTICE).variation("practice"));
        root.add(
                kit.labelKey(ID_LABEL_EXPLICIT, TR_LABEL_EXPLICIT)
                        .color(1f, 0.55f, 0.15f, 1f)
                        .fill(0.28f, 0.06f, 0.18f, 1f));
    }

    private void addWidgetSection(UiKit kit, VBox root, FocusScope focus) {
        root.add(kit.labelKey(ID_SECTION_WIDGETS, TR_SECTION_WIDGETS).role(TextStyle.Role.TITLE));

        HBox spacerRow = kit.hbox(ID_HBOX_SPACER).gap(8f);
        spacerRow.add(kit.labelKey("hbox-left-label", TR_HBOX_LEFT));
        Spacer spacer = kit.spacer(ID_SPACER).size(SPACER_SIZE);
        spacerRow.add(spacer);
        spacerRow.add(kit.labelKey("hbox-right-label", TR_HBOX_RIGHT));
        root.add(spacerRow);

        Dropdown dropdown = kit.dropdown(ID_DROPDOWN);
        dropdown.itemKey("gallery-drop-easy", TR_DROP_EASY);
        dropdown.itemKey("gallery-drop-hard", TR_DROP_HARD);
        dropdown.selected("gallery-drop-easy");
        root.add(dropdown);
        focus.add(dropdown);

        List list = kit.list(ID_LIST).viewportHeight(LIST_VIEWPORT_H);
        list.itemKey("gallery-list-alpha", TR_LIST_ALPHA);
        list.itemKey("gallery-list-beta", TR_LIST_BETA);
        list.itemKey("gallery-list-gamma", TR_LIST_GAMMA);
        list.selected("gallery-list-alpha");
        root.add(list);

        Label tabOne = kit.labelKey("tab-one-body", TR_TAB_ONE_BODY);
        Label tabTwo = kit.labelKey("tab-two-body", TR_TAB_TWO_BODY);
        Tabs tabs = kit.tabs(ID_TABS);
        tabs.tabKey("gallery-tab-one", TR_TAB_ONE).page("gallery-tab-one", tabOne);
        tabs.tabKey("gallery-tab-two", TR_TAB_TWO).page("gallery-tab-two", tabTwo);
        root.add(tabs);

        Button openModal = kit.buttonKey(ID_MODAL_OPEN, TR_MODAL_OPEN);
        root.add(openModal);
        focus.add(openModal);
    }

    private void dockStrip(UiKit kit) {
        HBox strip = kit.hbox(ID_DOCK_STRIP).gap(8f);
        strip.add(kit.labelKey("dock-label", TR_DOCK_LABEL));
        ColorRect fill = kit.colorRect(ID_DOCK_FILL).size(24f, 24f).color(0.55f, 0.32f, 0.90f, 1f);
        strip.add(fill);
        kit.dock(strip, Dock.BOTTOM);
    }

    private void buildModal(UiKit kit, FocusScope focus) {
        modal = kit.modalOverlay(ID_MODAL);
        modal.add(kit.labelKey("modal-body", TR_MODAL_BODY));
        Button dismiss = modal.dismissKey(ID_MODAL_DISMISS, TR_MODAL_DISMISS);
        focus.add(dismiss);
        modal.visible(false);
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
