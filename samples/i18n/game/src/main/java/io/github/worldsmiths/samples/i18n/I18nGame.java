package io.github.worldsmiths.samples.i18n;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.VBox;

/**
 * Localization facade proof for ticket **09** (ported for ticket **11**): packaged multi-locale CSV,
 * key-bound UiKit leaves + one HUD {@link Font#drawString}, locale toggle via {@code L} → {@link
 * Localization#setLocale} → {@link UiKit#refreshLocalized}. Widget ids stay stable and differ from
 * translation keys. The {@code demo.missing} key is deliberately absent from the CSV to show the
 * {@code ???key???} sentinel on a label leaf. Overlay {@code setViewport} passes
 * {@code graphics.safeInsets()} and {@code graphics.density()} as {@code uiScale}.
 */
public final class I18nGame implements WorldsmithsGame {

    /** Packaged internal path for the multi-locale string table. */
    public static final String STRINGS_PATH = "i18n/strings.csv";

    /** Packaged internal BitmapFont path for HUD + UiKit draw. */
    public static final String HUD_FONT = "fonts/hud.fnt";

    /** Stable UiKit ids (≠ translation keys). */
    static final String KIT_TOGGLE_ID = "i18n-toggle";

    static final String KIT_TITLE_ID = "i18n-title";
    static final String KIT_MISSING_ID = "i18n-missing";

    /** Opaque translation keys (packaged CSV holds {@code ui.go}, {@code hud.title}, {@code hud.banner}). */
    static final String KEY_UI_GO = "ui.go";

    static final String KEY_HUD_TITLE = "hud.title";
    static final String KEY_HUD_BANNER = "hud.banner";
    static final String KEY_DEMO_MISSING = "demo.missing";

    private static final float HUD_X = 8f;
    /** Under the VBox stack so UiKit paint does not cover the banner. */
    private static final float HUD_Y = 112f;

    private EngineServices services;
    private Font hudFont;
    private boolean uiKitBuilt;
    private boolean localeKeyWasDown;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        services.scenes().switchTo(new Scene("i18n"));
        services.localization().load(STRINGS_PATH);
        hudFont = services.ui().createFont(HUD_FONT);
        buildUiKit();
        services.graphics().setTitle("Localization — ticket 09");
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        boolean localeKeyDown = services.input().isKeyDown(Key.L);
        if (localeKeyDown && !localeKeyWasDown) {
            toggleLocale();
        }
        localeKeyWasDown = localeKeyDown;
    }

    @Override
    public void render() {
        // Blank world — overlay carries localized UI.
    }

    @Override
    public void renderOverlay() {
        drawHud();
        drawUiKitPanel();
    }

    @Override
    public void dispose() {
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }

    /** Package-visible for headless tests (same path as {@code L} key). */
    void toggleLocale() {
        Localization loc = services.localization();
        String next = "en".equals(loc.locale()) ? "es" : "en";
        loc.setLocale(next);
        UiKit kit = services.uiKit();
        kit.refreshLocalized(loc);
        kit.layout();
    }

    private void buildUiKit() {
        if (services == null) {
            return;
        }
        Localization loc = services.localization();
        UiKit kit = services.uiKit();
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        kit.setTheme(Theme.defaults());
        kit.setViewport(
                (int) w, (int) h, services.graphics().safeInsets(), overlayUiScale());
        if (hudFont != null) {
            kit.bindMeasure(hudFont);
        }
        VBox menu = kit.vbox("i18n-menu");
        Label title = kit.labelKey(KIT_TITLE_ID, KEY_HUD_TITLE);
        Label missing = kit.labelKey(KIT_MISSING_ID, KEY_DEMO_MISSING);
        Button toggle = kit.buttonKey(KIT_TOGGLE_ID, KEY_UI_GO);
        menu.add(title);
        menu.add(missing);
        menu.add(toggle);
        kit.focusScope().add(toggle);
        kit.refreshLocalized(loc);
        kit.layout();
        uiKitBuilt = true;
    }

    private void drawHud() {
        if (hudFont == null || services == null) {
            return;
        }
        hudFont.drawString(services.localization().tr(KEY_HUD_BANNER), HUD_X, HUD_Y);
    }

    private void drawUiKitPanel() {
        if (services == null || !uiKitBuilt || hudFont == null) {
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
        UiKit kit = services.uiKit();
        kit.setViewport(
                (int) w, (int) h, services.graphics().safeInsets(), overlayUiScale());
        kit.layout();
        kit.draw(services.draw2d(), hudFont);
    }

    /** Density relative to mdpi so overlay leaves keep a similar physical size across hosts. */
    private float overlayUiScale() {
        return services.graphics().density();
    }
}
