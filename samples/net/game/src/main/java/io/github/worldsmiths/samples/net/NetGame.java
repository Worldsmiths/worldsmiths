package io.github.worldsmiths.samples.net;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeNet;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Net;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.net.NetSessionState;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.VBox;

/**
 * Minimal networked score sample for ticket **12** (T4): host/join on loopback/LAN, host-authoritative
 * {@code score} int channel in HUD/title, disconnect once via {@code X}. Game depends only on
 * {@code ws-core} (no {@code ws-net} imports).
 */
public final class NetGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";

    /** Replicated int channel key (host-only writes). */
    public static final String CHANNEL_SCORE = "score";

    public static final int DEFAULT_PORT = 7777;
    public static final String DEFAULT_JOIN_HOST = "127.0.0.1";

    static final String KIT_TITLE_ID = "net-title";
    static final String KIT_HOST_ID = "net-host";
    static final String KIT_JOIN_ID = "net-join";

    static final String TR_HUD_TITLE = "hud.title";
    static final String TR_HUD_BANNER = "hud.banner";
    static final String TR_HUD_SCORE = "hud.score";
    static final String TR_HUD_SESSION = "hud.session";
    static final String TR_UI_HOST = "ui.host";
    static final String TR_UI_JOIN = "ui.join";

    private static final float HUD_X = 8f;
    private static final float HUD_Y = 112f;
    private static final float SCORE_Y = 88f;
    private static final float SESSION_Y = 64f;

    private EngineServices services;
    private Font hudFont;
    private boolean uiKitBuilt;
    private boolean hostKeyWasDown;
    private boolean joinKeyWasDown;
    private boolean scoreKeyWasDown;
    private boolean disconnectKeyWasDown;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        services.scenes().switchTo(new Scene("net"));
        services.localization().load(STRINGS_PATH);
        hudFont = services.ui().createFont(HUD_FONT);
        buildUiKit();
        refreshTitle();
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        pumpFakeNetIfNeeded();

        Input input = services.input();
        boolean hostDown = input.isKeyDown(Key.H);
        if (hostDown && !hostKeyWasDown) {
            hostSession();
        }
        hostKeyWasDown = hostDown;

        boolean joinDown = input.isKeyDown(Key.J);
        if (joinDown && !joinKeyWasDown) {
            joinSession();
        }
        joinKeyWasDown = joinDown;

        boolean scoreDown = input.isKeyDown(Key.P);
        if (scoreDown && !scoreKeyWasDown) {
            bumpScore();
        }
        scoreKeyWasDown = scoreDown;

        boolean disconnectDown = input.isKeyDown(Key.X);
        if (disconnectDown && !disconnectKeyWasDown) {
            disconnectSession();
        }
        disconnectKeyWasDown = disconnectDown;

        refreshTitle();
    }

    @Override
    public void render() {
        // Blank world — overlay carries net HUD.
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

    /** Replicated score visible in HUD/title (package-visible for headless tests). */
    int replicatedScore() {
        return services.net().getInt(CHANNEL_SCORE, 0);
    }

    /** Localized HUD score line as drawn in {@link #drawHud()}. */
    String hudScoreLine() {
        Localization loc = services.localization();
        return loc.tr(TR_HUD_SCORE) + ": " + replicatedScore();
    }

    /** Localized session status line (state + optional failure message). */
    String sessionStatusLine() {
        Localization loc = services.localization();
        Net net = services.net();
        String state = net.state().name();
        String msg = net.failureMessage();
        if (msg != null && !msg.isEmpty()) {
            return loc.tr(TR_HUD_SESSION) + ": " + state + " — " + msg;
        }
        return loc.tr(TR_HUD_SESSION) + ": " + state;
    }

    NetSessionState sessionState() {
        return services.net().state();
    }

    void hostSession() {
        services.net().host(DEFAULT_PORT);
    }

    void joinSession() {
        services.net().join(DEFAULT_JOIN_HOST, DEFAULT_PORT);
    }

    void bumpScore() {
        Net net = services.net();
        if (!net.isHost()) {
            return;
        }
        int next = net.getInt(CHANNEL_SCORE, 0) + 1;
        net.setInt(CHANNEL_SCORE, next);
    }

    void disconnectSession() {
        services.net().disconnect();
    }

    /**
     * Headless Fake bags do not receive {@code pumpAssets} DefaultNet pumping; advance Fake
     * replication when tests drive {@link #update(float)}.
     */
    void pumpFakeNetIfNeeded() {
        Net net = services.net();
        if (net instanceof FakeNet) {
            ((FakeNet) net).pump();
        }
    }

    private void refreshTitle() {
        services.graphics().setTitle(hudScoreLine() + " — " + services.net().state().name());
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
        kit.setViewport((int) w, (int) h, Insets.ZERO, 1f);
        if (hudFont != null) {
            kit.bindMeasure(hudFont);
        }
        VBox menu = kit.vbox("net-menu");
        Label title = kit.labelKey(KIT_TITLE_ID, TR_HUD_TITLE);
        Button hostButton = kit.buttonKey(KIT_HOST_ID, TR_UI_HOST);
        Button joinButton = kit.buttonKey(KIT_JOIN_ID, TR_UI_JOIN);
        menu.add(title);
        menu.add(hostButton);
        menu.add(joinButton);
        kit.focusScope().add(hostButton);
        kit.focusScope().add(joinButton);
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
        hudFont.drawString(hudScoreLine(), HUD_X, SCORE_Y);
        hudFont.drawString(sessionStatusLine(), HUD_X, SESSION_Y);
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
        kit.setViewport((int) w, (int) h, Insets.ZERO, 1f);
        kit.layout();
        kit.draw(services.draw2d(), hudFont);
    }
}