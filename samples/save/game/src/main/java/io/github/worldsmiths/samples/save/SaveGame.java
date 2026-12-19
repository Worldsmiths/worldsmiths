package io.github.worldsmiths.samples.save;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Save;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.VBox;

/**
 * Save facade proof for ticket **10** (ported for ticket **11**): load i18n tables, restore {@code
 * locale} + {@code progress} from {@link EngineServices#save()}, mutate via L/P, flush on S and
 * {@link #pause()}. Locale toggle uses key-bound {@link UiKit#refreshLocalized}. Overlay
 * {@code setViewport} passes {@code graphics.safeInsets()} and {@code graphics.density()} as
 * {@code uiScale}.
 */
public final class SaveGame implements WorldsmithsGame {

    /** Packaged internal path for the multi-locale string table. */
    public static final String STRINGS_PATH = "i18n/strings.csv";

    /** Packaged internal BitmapFont path for HUD + UiKit draw. */
    public static final String HUD_FONT = "fonts/hud.fnt";

    /** Game-owned Preferences keys. */
    public static final String KEY_LOCALE = "locale";

    public static final String KEY_PROGRESS = "progress";

    static final String KIT_SAVE_ID = "save-flush";
    static final String KIT_TITLE_ID = "save-title";

    static final String TR_HUD_TITLE = "hud.title";
    static final String TR_HUD_BANNER = "hud.banner";
    static final String TR_HUD_PROGRESS = "hud.progress";
    static final String TR_UI_SAVE = "ui.save";

    private static final float HUD_X = 8f;
    private static final float HUD_Y = 112f;
    private static final float PROGRESS_Y = 88f;

    private EngineServices services;
    private Font hudFont;
    private int progress;
    private boolean uiKitBuilt;
    private boolean localeKeyWasDown;
    private boolean progressKeyWasDown;
    private boolean saveKeyWasDown;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        services.scenes().switchTo(new Scene("save"));
        services.localization().load(STRINGS_PATH);

        Save save = services.save();
        String locale = save.getString(KEY_LOCALE, "en");
        services.localization().setLocale(locale);
        progress = save.getInt(KEY_PROGRESS, 0);

        hudFont = services.ui().createFont(HUD_FONT);
        buildUiKit();
        services.graphics().setTitle("Save — ticket 10");
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        Input input = services.input();
        boolean localeDown = input.isKeyDown(Key.L);
        if (localeDown && !localeKeyWasDown) {
            toggleLocale();
        }
        localeKeyWasDown = localeDown;

        boolean progressDown = input.isKeyDown(Key.P);
        if (progressDown && !progressKeyWasDown) {
            bumpProgress();
        }
        progressKeyWasDown = progressDown;

        boolean saveDown = input.isKeyDown(Key.S);
        if (saveDown && !saveKeyWasDown) {
            persistNow();
        }
        saveKeyWasDown = saveDown;
    }

    @Override
    public void render() {
        // Blank world — overlay carries save UI.
    }

    @Override
    public void renderOverlay() {
        drawHud();
        drawUiKitPanel();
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

    /** Visible progress restored/mutated by the sample (package-visible for headless tests). */
    int progress() {
        return progress;
    }

    /** Package-visible for headless tests (same path as {@code L}). */
    void toggleLocale() {
        Localization loc = services.localization();
        String next = "en".equals(loc.locale()) ? "es" : "en";
        loc.setLocale(next);
        services.save().putString(KEY_LOCALE, next);
        UiKit kit = services.uiKit();
        kit.refreshLocalized(loc);
        kit.layout();
    }

    /** Package-visible for headless tests (same path as {@code P}). */
    void bumpProgress() {
        progress += 1;
        services.save().putInt(KEY_PROGRESS, progress);
    }

    /** Package-visible for headless tests (same path as {@code S} / Save button). */
    void persistNow() {
        Save save = services.save();
        save.putString(KEY_LOCALE, services.localization().locale());
        save.putInt(KEY_PROGRESS, progress);
        save.flush();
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
        VBox menu = kit.vbox("save-menu");
        Label title = kit.labelKey(KIT_TITLE_ID, TR_HUD_TITLE);
        Button saveButton = kit.buttonKey(KIT_SAVE_ID, TR_UI_SAVE);
        menu.add(title);
        menu.add(saveButton);
        kit.focusScope().add(saveButton);
        kit.refreshLocalized(loc);
        kit.layout();
        uiKitBuilt = true;
    }

    private void drawHud() {
        if (hudFont == null || services == null) {
            return;
        }
        Localization loc = services.localization();
        hudFont.drawString(loc.tr(TR_HUD_BANNER), HUD_X, HUD_Y);
        hudFont.drawString(loc.tr(TR_HUD_PROGRESS) + ": " + progress, HUD_X, PROGRESS_Y);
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
