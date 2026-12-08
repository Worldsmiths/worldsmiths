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
import io.github.worldsmiths.core.ui.TextStyle;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiActions;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.UiPointers;
import io.github.worldsmiths.core.ui.VBox;
import io.github.worldsmiths.core.viewport.ScaleMode;

/**
 * Minimal networked score sample for ticket **12** (T4): host/join on loopback/LAN, host-authoritative
 * {@code score} int channel in HUD/title, disconnect once. Touch-first UiKit (phone-friendly sizes /
 * safe insets); keyboard H/J/P/X still works on desktop. Game depends only on {@code ws-core}.
 */
public final class NetGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";

    /** Replicated int channel key (host-only writes). */
    public static final String CHANNEL_SCORE = "score";

    public static final int DEFAULT_PORT = 7777;
    public static final String DEFAULT_JOIN_HOST = "127.0.0.1";

    /** Phone-oriented FIT design size (portrait). UiKit still uses graphics pixels (Shell pattern). */
    static final int DESIGN_W = 360;

    static final int DESIGN_H = 640;

    static final String KIT_TITLE_ID = "net-title";
    static final String KIT_HOST_ID = "net-host";
    static final String KIT_JOIN_ID = "net-join";
    static final String KIT_SCORE_ID = "net-score";
    static final String KIT_DISCONNECT_ID = "net-disconnect";

    static final String TR_HUD_TITLE = "hud.title";
    static final String TR_HUD_BANNER = "hud.banner";
    static final String TR_HUD_SCORE = "hud.score";
    static final String TR_HUD_SESSION = "hud.session";
    static final String TR_UI_HOST = "ui.host";
    static final String TR_UI_JOIN = "ui.join";
    static final String TR_UI_SCORE = "ui.score";
    static final String TR_UI_DISCONNECT = "ui.disconnect";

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
        applyWorldViewport(services.graphics().getWidth(), services.graphics().getHeight());
        buildUiKit();
        refreshTitle();
    }

    @Override
    public void resize(int width, int height) {
        if (services == null) {
            return;
        }
        applyWorldViewport(width, height);
        if (uiKitBuilt) {
            applyUiViewport(services.uiKit());
            services.uiKit().layout();
        }
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        pumpFakeNetIfNeeded();

        UiKit kit = services.uiKit();
        if (uiKitBuilt) {
            UiActions.poll(services.actions(), kit.focusScope());
            handleHit(UiPointers.poll(services.input(), kit));
            // activateFocused always marks the focused leaf activated — only call on accept edge
            // (Shell pattern). Ungated calls re-host every frame and throw once CONNECTED.
            if (services.actions().justPressed("ui_accept")) {
                handleHit(kit.focusScope().activateFocused());
            }
        }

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
        Net net = services.net();
        NetSessionState state = net.state();
        if (state == NetSessionState.CONNECTED
                || state == NetSessionState.CONNECTING
                || state == NetSessionState.FAILED
                || state == NetSessionState.DISCONNECTED) {
            return;
        }
        net.host(DEFAULT_PORT);
    }

    void joinSession() {
        Net net = services.net();
        NetSessionState state = net.state();
        if (state == NetSessionState.CONNECTED
                || state == NetSessionState.CONNECTING
                || state == NetSessionState.FAILED
                || state == NetSessionState.DISCONNECTED) {
            return;
        }
        net.join(DEFAULT_JOIN_HOST, DEFAULT_PORT);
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

    private void handleHit(UiHit hit) {
        if (hit == null || !hit.activated()) {
            return;
        }
        String id = hit.id();
        if (KIT_HOST_ID.equals(id)) {
            hostSession();
        } else if (KIT_JOIN_ID.equals(id)) {
            joinSession();
        } else if (KIT_SCORE_ID.equals(id)) {
            bumpScore();
        } else if (KIT_DISCONNECT_ID.equals(id)) {
            disconnectSession();
        }
    }

    private void refreshTitle() {
        services.graphics().setTitle(hudScoreLine() + " — " + services.net().state().name());
    }

    private void applyWorldViewport(int windowW, int windowH) {
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(DESIGN_W, DESIGN_H);
        int w = windowW > 0 ? windowW : DESIGN_W;
        int h = windowH > 0 ? windowH : DESIGN_H;
        services.viewport().onWindowResize(w, h);
    }

    /** Larger body/title for phone readability; chrome colors match defaults. */
    private static Theme phoneTheme() {
        Theme d = Theme.defaults();
        return new Theme(
                d.panelR,
                d.panelG,
                d.panelB,
                d.panelA,
                d.buttonR,
                d.buttonG,
                d.buttonB,
                d.buttonA,
                d.focusR,
                d.focusG,
                d.focusB,
                d.focusA,
                d.toggleOnR,
                d.toggleOnG,
                d.toggleOnB,
                d.toggleOnA,
                d.toggleOffR,
                d.toggleOffG,
                d.toggleOffB,
                d.toggleOffA,
                d.sliderTrackR,
                d.sliderTrackG,
                d.sliderTrackB,
                d.sliderTrackA,
                d.sliderFillR,
                d.sliderFillG,
                d.sliderFillB,
                d.sliderFillA,
                d.sliderThumbR,
                d.sliderThumbG,
                d.sliderThumbB,
                d.sliderThumbA,
                d.scrollTrackR,
                d.scrollTrackG,
                d.scrollTrackB,
                d.scrollTrackA,
                new TextStyle(20f),
                new TextStyle(30f));
    }

    private Insets safeInsets(float w, float h) {
        // Generous edges for notches / gesture bars; scale a bit on very tall phones.
        int edge = h >= 1000f ? 32 : 24;
        int top = h >= 1000f ? 56 : 40;
        int bottom = h >= 1000f ? 48 : 32;
        return new Insets(top, edge, bottom, edge);
    }

    private void applyUiViewport(UiKit kit) {
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = DESIGN_W;
        }
        if (h <= 0f) {
            h = DESIGN_H;
        }
        // uiScale stays 1 — larger TextStyle + MIN_HIT already grow touch targets. (uiScale>1
        // expands layout space past the pixel viewport in UiSession.)
        kit.setViewport((int) w, (int) h, safeInsets(w, h), 1f);
    }

    private void buildUiKit() {
        if (services == null) {
            return;
        }
        Localization loc = services.localization();
        UiKit kit = services.uiKit();
        kit.clear();
        applyUiViewport(kit);
        kit.setTheme(phoneTheme());
        if (hudFont != null) {
            kit.bindMeasure(hudFont);
        }
        VBox menu = kit.vbox("net-menu");
        Label title = kit.labelKey(KIT_TITLE_ID, TR_HUD_TITLE).role(TextStyle.Role.TITLE);
        Button hostButton = kit.buttonKey(KIT_HOST_ID, TR_UI_HOST);
        Button joinButton = kit.buttonKey(KIT_JOIN_ID, TR_UI_JOIN);
        Button scoreButton = kit.buttonKey(KIT_SCORE_ID, TR_UI_SCORE);
        Button disconnectButton = kit.buttonKey(KIT_DISCONNECT_ID, TR_UI_DISCONNECT);
        menu.add(title);
        menu.add(hostButton);
        menu.add(joinButton);
        menu.add(scoreButton);
        menu.add(disconnectButton);
        kit.focusScope().add(hostButton);
        kit.focusScope().add(joinButton);
        kit.focusScope().add(scoreButton);
        kit.focusScope().add(disconnectButton);
        kit.refreshLocalized(loc);
        kit.layout();
        uiKitBuilt = true;
    }

    private void drawHud() {
        if (hudFont == null || services == null) {
            return;
        }
        float h = services.graphics().getHeight();
        if (h <= 0f) {
            h = DESIGN_H;
        }
        float w = services.graphics().getWidth();
        if (w <= 0f) {
            w = DESIGN_W;
        }
        // BitmapFont Y is from the bottom; park status above the gesture bar with phone-readable size.
        float sizePx = Math.max(22f, Math.min(w, h) / 18f);
        float x = 24f;
        float line = sizePx + 8f;
        float y0 = 28f + sizePx;
        Localization loc = services.localization();
        hudFont.drawString(loc.tr(TR_HUD_BANNER), x, y0 + 2f * line, sizePx * 0.75f, w - 48f);
        hudFont.drawString(hudScoreLine(), x, y0 + line, sizePx);
        hudFont.drawString(sessionStatusLine(), x, y0, sizePx * 0.9f, w - 48f);
    }

    private void drawUiKitPanel() {
        if (services == null || !uiKitBuilt || hudFont == null) {
            return;
        }
        UiKit kit = services.uiKit();
        applyUiViewport(kit);
        kit.layout();
        kit.draw(services.draw2d(), hudFont);
    }
}
