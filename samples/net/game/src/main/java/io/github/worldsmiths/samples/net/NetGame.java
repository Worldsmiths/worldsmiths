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
import io.github.worldsmiths.core.net.LanAddresses;
import io.github.worldsmiths.core.net.NetSessionState;
import io.github.worldsmiths.core.ui.Button;
import io.github.worldsmiths.core.ui.HBox;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.Scroll;
import io.github.worldsmiths.core.ui.TextStyle;
import io.github.worldsmiths.core.ui.Theme;
import io.github.worldsmiths.core.ui.UiActions;
import io.github.worldsmiths.core.ui.UiHit;
import io.github.worldsmiths.core.ui.UiKit;
import io.github.worldsmiths.core.ui.UiPointers;
import io.github.worldsmiths.core.ui.VBox;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal networked score sample for ticket **12** (T4): host/join on loopback/LAN, host-authoritative
 * {@code score} int channel in HUD/title, disconnect once. Touch-first UiKit; keyboard H/J/P/X on
 * desktop. Game depends only on {@code ws-core}.
 *
 * <p>UiKit lays out in <strong>graphics pixels</strong>. Desktop window (~400px) looks fine at
 * {@code uiScale≈1}; phones (~1080px+) need {@code uiScale ≈ width/360} so text/hits match density.
 *
 * <p>Join defaults to {@code 127.0.0.1}. For phone↔PC: host HUD shows LAN IP; joiner taps
 * <strong>LAN</strong>, nudges last octet to match, then <strong>Join</strong>. Override start with
 * {@code -Dws.net.joinHost=a.b.c.d}.
 */
public final class NetGame implements WorldsmithsGame {

    public static final String STRINGS_PATH = "i18n/strings.csv";
    public static final String HUD_FONT = "fonts/hud.fnt";

    /** Replicated int channel key (host-only writes). */
    public static final String CHANNEL_SCORE = "score";

    public static final int DEFAULT_PORT = 7777;
    public static final String DEFAULT_JOIN_HOST = "127.0.0.1";
    public static final String JOIN_HOST_PROP = "ws.net.joinHost";

    /** Phone-oriented FIT design size (portrait). UiKit uses graphics pixels + density uiScale. */
    static final int DESIGN_W = 360;

    static final int DESIGN_H = 640;

    static final String KIT_TITLE_ID = "net-title";
    static final String KIT_HOST_ID = "net-host";
    static final String KIT_JOIN_ID = "net-join";
    static final String KIT_LAN_ID = "net-lan";
    static final String KIT_LOOPBACK_ID = "net-loopback";
    static final String KIT_OCTET_MINUS10_ID = "net-octet-m10";
    static final String KIT_OCTET_MINUS1_ID = "net-octet-m1";
    static final String KIT_OCTET_PLUS1_ID = "net-octet-p1";
    static final String KIT_OCTET_PLUS10_ID = "net-octet-p10";
    static final String KIT_SCORE_ID = "net-score";
    static final String KIT_DISCONNECT_ID = "net-disconnect";
    static final String KIT_SCROLL_ID = "net-scroll";

    static final String TR_HUD_TITLE = "hud.title";
    static final String TR_HUD_BANNER = "hud.banner";
    static final String TR_HUD_SCORE = "hud.score";
    static final String TR_HUD_SESSION = "hud.session";
    static final String TR_UI_HOST = "ui.host";
    static final String TR_UI_JOIN = "ui.join";
    static final String TR_UI_LAN = "ui.lan";
    static final String TR_UI_LOOPBACK = "ui.loopback";
    static final String TR_UI_OCTET_MINUS10 = "ui.octetMinus10";
    static final String TR_UI_OCTET_MINUS1 = "ui.octetMinus1";
    static final String TR_UI_OCTET_PLUS1 = "ui.octetPlus1";
    static final String TR_UI_OCTET_PLUS10 = "ui.octetPlus10";
    static final String TR_UI_SCORE = "ui.score";
    static final String TR_UI_DISCONNECT = "ui.disconnect";

    private EngineServices services;
    private Font hudFont;
    private boolean uiKitBuilt;
    private boolean hostKeyWasDown;
    private boolean joinKeyWasDown;
    private boolean scoreKeyWasDown;
    private boolean disconnectKeyWasDown;

    /** First three IPv4 octets, e.g. {@code 192.168.1} or {@code 127.0.0}. */
    private String joinSubnet = "127.0.0";

    private int joinOctet = 1;
    private Scroll menuScroll;
    private final List<String> cachedLanIps = new ArrayList<String>();

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        services.scenes().switchTo(new Scene("net"));
        services.localization().load(STRINGS_PATH);
        hudFont = services.ui().createFont(HUD_FONT);
        refreshLanIps();
        applyJoinHost(resolveInitialJoinHost());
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

    /** Current join target {@code host:port} (package-visible for tests). */
    String joinTargetLine() {
        return "Join → " + joinHost() + ":" + DEFAULT_PORT;
    }

    NetSessionState sessionState() {
        return services.net().state();
    }

    String joinHost() {
        return joinSubnet + "." + joinOctet;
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
        refreshLanIps();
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
        net.join(joinHost(), DEFAULT_PORT);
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

    void useLanSubnet() {
        refreshLanIps();
        if (cachedLanIps.isEmpty()) {
            return;
        }
        applyJoinHost(LanAddresses.withLastOctet(cachedLanIps.get(0), 1));
    }

    void useLoopback() {
        applyJoinHost(DEFAULT_JOIN_HOST);
    }

    void nudgeJoinOctet(int delta) {
        joinOctet = clampOctet(joinOctet + delta);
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
        } else if (KIT_LAN_ID.equals(id)) {
            useLanSubnet();
        } else if (KIT_LOOPBACK_ID.equals(id)) {
            useLoopback();
        } else if (KIT_OCTET_MINUS10_ID.equals(id)) {
            nudgeJoinOctet(-10);
        } else if (KIT_OCTET_MINUS1_ID.equals(id)) {
            nudgeJoinOctet(-1);
        } else if (KIT_OCTET_PLUS1_ID.equals(id)) {
            nudgeJoinOctet(1);
        } else if (KIT_OCTET_PLUS10_ID.equals(id)) {
            nudgeJoinOctet(10);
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

    /**
     * Density vs the 360-wide design. Desktop 400×720 → ~1.1; a 1080-wide phone → 3 so 48px hits and
     * 20px type read as phone-sized chrome.
     */
    static float phoneUiScale(float graphicsW) {
        float w = graphicsW > 0f ? graphicsW : DESIGN_W;
        float scale = w / (float) DESIGN_W;
        if (scale < 1f) {
            return 1f;
        }
        if (scale > 3.5f) {
            return 3.5f;
        }
        return scale;
    }

    /** Body/title logical sizes; {@code uiScale} multiplies them once at measure/draw. */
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
                new TextStyle(22f),
                new TextStyle(34f));
    }

    private Insets safeInsets(float w, float h, float scale) {
        // Scale with density so notch / status / gesture clearance stays meaningful on phones.
        int edge = Math.round(14f * scale);
        int top = Math.round((h >= 1000f ? 52f : 36f) * scale);
        int bottom = Math.round((h >= 1000f ? 28f : 20f) * scale);
        return new Insets(top, edge, bottom, edge);
    }

    private float hudBandPx(float w, float h) {
        float sizePx = Math.max(22f * phoneUiScale(w), Math.min(w, h) / 18f);
        return 4f * (sizePx + 8f) + 36f;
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
        float scale = phoneUiScale(w);
        Insets insets = safeInsets(w, h, scale);
        kit.setViewport((int) w, (int) h, insets, scale);
        if (menuScroll != null) {
            float scrollH = Math.max(160f * scale, h - insets.top - insets.bottom - hudBandPx(w, h));
            menuScroll.viewportHeight(scrollH);
        }
    }

    private void buildUiKit() {
        if (services == null) {
            return;
        }
        Localization loc = services.localization();
        UiKit kit = services.uiKit();
        kit.clear();
        menuScroll = null;
        applyUiViewport(kit);
        kit.setTheme(phoneTheme());
        if (hudFont != null) {
            kit.bindMeasure(hudFont);
        }

        // Title stays above the scroll so controls never paint over it.
        VBox root = kit.vbox("net-root");
        Label title = kit.labelKey(KIT_TITLE_ID, TR_HUD_TITLE).role(TextStyle.Role.TITLE);
        root.add(title);

        menuScroll = kit.scroll(KIT_SCROLL_ID);
        VBox menu = kit.vbox("net-menu");
        Button hostButton = kit.buttonKey(KIT_HOST_ID, TR_UI_HOST);
        Button lanButton = kit.buttonKey(KIT_LAN_ID, TR_UI_LAN);
        Button loopbackButton = kit.buttonKey(KIT_LOOPBACK_ID, TR_UI_LOOPBACK);
        HBox octetRow = kit.hbox("net-octet-row");
        Button minus10 = kit.buttonKey(KIT_OCTET_MINUS10_ID, TR_UI_OCTET_MINUS10);
        Button minus1 = kit.buttonKey(KIT_OCTET_MINUS1_ID, TR_UI_OCTET_MINUS1);
        Button plus1 = kit.buttonKey(KIT_OCTET_PLUS1_ID, TR_UI_OCTET_PLUS1);
        Button plus10 = kit.buttonKey(KIT_OCTET_PLUS10_ID, TR_UI_OCTET_PLUS10);
        octetRow.add(minus10);
        octetRow.add(minus1);
        octetRow.add(plus1);
        octetRow.add(plus10);
        Button joinButton = kit.buttonKey(KIT_JOIN_ID, TR_UI_JOIN);
        Button scoreButton = kit.buttonKey(KIT_SCORE_ID, TR_UI_SCORE);
        Button disconnectButton = kit.buttonKey(KIT_DISCONNECT_ID, TR_UI_DISCONNECT);
        menu.add(hostButton);
        menu.add(lanButton);
        menu.add(loopbackButton);
        menu.add(octetRow);
        menu.add(joinButton);
        menu.add(scoreButton);
        menu.add(disconnectButton);
        menuScroll.add(menu);
        root.add(menuScroll);

        applyUiViewport(kit);

        kit.focusScope().add(hostButton);
        kit.focusScope().add(lanButton);
        kit.focusScope().add(loopbackButton);
        kit.focusScope().add(minus10);
        kit.focusScope().add(minus1);
        kit.focusScope().add(plus1);
        kit.focusScope().add(plus10);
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
        float scale = phoneUiScale(w);
        float sizePx = Math.max(22f * scale, Math.min(w, h) / 18f);
        float x = 16f * scale;
        float line = sizePx + 8f;
        float y0 = 20f * scale + sizePx;
        Localization loc = services.localization();
        // Bottom status only — keep it out of the title / button column.
        hudFont.drawString(hudScoreLine(), x, y0 + 2f * line, sizePx);
        hudFont.drawString(sessionStatusLine(), x, y0 + line, sizePx * 0.9f, w - 2f * x);
        hudFont.drawString(joinTargetLine() + "  |  " + deviceLanLine(), x, y0, sizePx * 0.8f, w - 2f * x);
    }

    private String deviceLanLine() {
        if (cachedLanIps.isEmpty()) {
            return "LAN (none)";
        }
        StringBuilder sb = new StringBuilder("LAN ");
        for (int i = 0; i < cachedLanIps.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(cachedLanIps.get(i));
            if (services.net().isHost()) {
                sb.append(':').append(DEFAULT_PORT);
            }
        }
        return sb.toString();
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

    private void applyJoinHost(String host) {
        String trimmed = host == null ? "" : host.trim();
        if (trimmed.isEmpty()) {
            trimmed = DEFAULT_JOIN_HOST;
        }
        int lastDot = trimmed.lastIndexOf('.');
        if (lastDot <= 0 || lastDot == trimmed.length() - 1) {
            joinSubnet = "127.0.0";
            joinOctet = 1;
        } else {
            joinSubnet = trimmed.substring(0, lastDot);
            joinOctet = clampOctet(parseOctet(trimmed.substring(lastDot + 1)));
        }
    }

    private static String resolveInitialJoinHost() {
        String prop = System.getProperty(JOIN_HOST_PROP);
        if (prop != null && !prop.trim().isEmpty()) {
            return prop.trim();
        }
        return DEFAULT_JOIN_HOST;
    }

    private void refreshLanIps() {
        cachedLanIps.clear();
        cachedLanIps.addAll(LanAddresses.ipv4());
    }

    private static int parseOctet(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private static int clampOctet(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }
}
