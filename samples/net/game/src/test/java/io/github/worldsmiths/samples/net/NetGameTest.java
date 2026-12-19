package io.github.worldsmiths.samples.net;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeNet;
import io.github.worldsmiths.core.net.NetSessionState;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Headless net sample: two Fake bags share a bus — score HUD oracle and disconnect terminal. */
class NetGameTest {

    private static final String PACKAGED_CSV =
            "key,en,es\n"
                    + "hud.title,Net demo,Demostración red\n"
                    + "hud.banner,Host: read LAN line. Join: LAN then +/- octet.,Banner\n"
                    + "hud.score,Score,Puntuación\n"
                    + "hud.session,Session,Sesión\n"
                    + "ui.host,Host,Anfitrión\n"
                    + "ui.join,Join,Unir\n"
                    + "ui.lan,LAN,LAN\n"
                    + "ui.loopback,Loopback 127,Loopback 127\n"
                    + "ui.octetMinus10,-10,-10\n"
                    + "ui.octetMinus1,-1,-1\n"
                    + "ui.octetPlus1,+1,+1\n"
                    + "ui.octetPlus10,+10,+10\n"
                    + "ui.score,+1 Score,+1 Puntos\n"
                    + "ui.disconnect,Disconnect,Desconectar\n";

    @Test
    void createBindsMeasureBeforeLayoutWhenHudFontExists() {
        FakeEngineServices services = seededServices(FakeNet.sharedBus(), FakeNet.Role.HOST);
        NetGame game = new NetGame();
        game.create(services);

        assertBindMeasureBeforeLayout(services.uiKit().commands());
    }

    @Test
    void twoFakeBagsShowSameScoreInHudAfterHostBump() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeEngineServices hostBag = seededServices(bus, FakeNet.Role.HOST);
        FakeEngineServices joinBag = seededServices(bus, FakeNet.Role.JOINER);

        NetGame hostGame = new NetGame();
        NetGame joinGame = new NetGame();
        hostGame.create(hostBag);
        joinGame.create(joinBag);

        hostGame.hostSession();
        joinGame.joinSession();
        pumpBoth(hostGame, joinGame);

        assertEquals(NetSessionState.CONNECTED, hostGame.sessionState());
        assertEquals(NetSessionState.CONNECTED, joinGame.sessionState());

        for (int i = 0; i < 3; i++) {
            hostGame.bumpScore();
            pumpBoth(hostGame, joinGame);
        }

        assertEquals(3, hostGame.replicatedScore());
        assertEquals(3, joinGame.replicatedScore());
        assertEquals("Score: 3", hostGame.hudScoreLine());
        assertEquals("Score: 3", joinGame.hudScoreLine());
    }

    @Test
    void injectDropShowsJoinerTerminalInSessionLine() {
        FakeNet.Bus bus = FakeNet.sharedBus();
        FakeEngineServices hostBag = seededServices(bus, FakeNet.Role.HOST);
        FakeEngineServices joinBag = seededServices(bus, FakeNet.Role.JOINER);

        NetGame hostGame = new NetGame();
        NetGame joinGame = new NetGame();
        hostGame.create(hostBag);
        joinGame.create(joinBag);
        hostGame.hostSession();
        joinGame.joinSession();
        pumpBoth(hostGame, joinGame);

        bus.injectDropPeer();
        pumpBoth(hostGame, joinGame);

        NetSessionState joinerState = joinGame.sessionState();
        assertTrue(
                joinerState == NetSessionState.DISCONNECTED || joinerState == NetSessionState.FAILED,
                "joiner must reach terminal state, was " + joinerState);
        assertTrue(
                joinGame.sessionStatusLine().contains("DISCONNECTED")
                        || joinGame.sessionStatusLine().contains("FAILED"),
                joinGame.sessionStatusLine());
    }

    @Test
    void idleCreateDoesNotThrow() {
        FakeEngineServices services = seededServices(FakeNet.sharedBus(), FakeNet.Role.HOST);
        NetGame game = new NetGame();
        assertDoesNotThrow(() -> game.create(services));
        assertEquals("Score: 0", game.hudScoreLine());
        assertTrue(game.sessionStatusLine().contains("IDLE"));
        assertEquals("Join → 127.0.0.1:7777", game.joinTargetLine());
    }

    @Test
    void useLanSubnetThenLoopbackUpdatesJoinTarget() {
        FakeEngineServices services = seededServices(FakeNet.sharedBus(), FakeNet.Role.JOINER);
        NetGame game = new NetGame();
        game.create(services);
        assertEquals(NetGame.DEFAULT_JOIN_HOST, game.joinHost());

        game.useLanSubnet();
        String afterLan = game.joinHost();
        assertTrue(afterLan.endsWith(".1") || afterLan.equals(NetGame.DEFAULT_JOIN_HOST), afterLan);

        game.useLoopback();
        assertEquals(NetGame.DEFAULT_JOIN_HOST, game.joinHost());
    }

    @Test
    void nudgeJoinOctetClampsAndSteps() {
        FakeEngineServices services = seededServices(FakeNet.sharedBus(), FakeNet.Role.JOINER);
        NetGame game = new NetGame();
        game.create(services);
        game.nudgeJoinOctet(10);
        assertEquals("127.0.0.11", game.joinHost());
        game.nudgeJoinOctet(300);
        assertEquals("127.0.0.255", game.joinHost());
        game.nudgeJoinOctet(-400);
        assertEquals("127.0.0.0", game.joinHost());
    }

    @Test
    void phoneUiScaleTracksGraphicsWidth() {
        assertEquals(1f, NetGame.phoneUiScale(360f), 0.01f);
        assertEquals(1f, NetGame.phoneUiScale(200f), 0.01f);
        assertEquals(3f, NetGame.phoneUiScale(1080f), 0.01f);
        assertEquals(3.5f, NetGame.phoneUiScale(2000f), 0.01f);
    }

    @Test
    void uiViewportUsesGraphicsSafeInsetsWithoutHeuristicPadding() {
        FakeEngineServices services = seededServices(FakeNet.sharedBus(), FakeNet.Role.JOINER);
        services.graphics().setSize(360, 1200);
        services.graphics().setSafeInsets(Insets.ZERO);
        NetGame game = new NetGame();
        game.create(services);

        FakeUiKit.Command titleAtZero = lastLayout(services.uiKit().commands(), NetGame.KIT_TITLE_ID);
        assertNotNull(titleAtZero);
        assertEquals(0f, titleAtZero.y, 0.01f, "zero host insets must not add notch padding");

        services.graphics().setSafeInsets(new Insets(17, 9, 5, 3));
        game.renderOverlay();
        FakeUiKit.Command title = lastLayout(services.uiKit().commands(), NetGame.KIT_TITLE_ID);
        assertNotNull(title);
        assertEquals(17f, title.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(titleAtZero.x + 9f, title.x, 0.01f, "left inset comes from Graphics.safeInsets");
    }

    @Test
    void overlayUiScaleFollowsWidthOver360NotDensity() {
        FakeEngineServices atDesign = seededServices(FakeNet.sharedBus(), FakeNet.Role.HOST);
        atDesign.graphics().setSize(360, 640);
        atDesign.graphics().setDensity(2f);
        NetGame designGame = new NetGame();
        designGame.create(atDesign);
        designGame.renderOverlay();
        FakeUiKit.Command hostAtDesign =
                lastLayout(atDesign.uiKit().commands(), NetGame.KIT_HOST_ID);
        assertNotNull(hostAtDesign);

        FakeEngineServices atPhone = seededServices(FakeNet.sharedBus(), FakeNet.Role.HOST);
        atPhone.graphics().setSize(1080, 1920);
        atPhone.graphics().setDensity(1f);
        NetGame phoneGame = new NetGame();
        phoneGame.create(atPhone);
        phoneGame.renderOverlay();
        FakeUiKit.Command hostAtPhone = lastLayout(atPhone.uiKit().commands(), NetGame.KIT_HOST_ID);
        assertNotNull(hostAtPhone);

        assertEquals(
                hostAtDesign.height * 3f,
                hostAtPhone.height,
                0.5f,
                "Host height must follow documented uiScale ≈ width/360, not graphics.density()");
    }

    private static FakeUiKit.Command lastLayout(List<FakeUiKit.Command> commands, String id) {
        FakeUiKit.Command last = null;
        for (FakeUiKit.Command command : commands) {
            if (command.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(command.id)) {
                last = command;
            }
        }
        return last;
    }

    private static void pumpBoth(NetGame hostGame, NetGame joinGame) {
        hostGame.pumpFakeNetIfNeeded();
        joinGame.pumpFakeNetIfNeeded();
    }

    private static FakeEngineServices seededServices(FakeNet.Bus bus, FakeNet.Role role) {
        FakeEngineServices services = FakeEngineServices.withNetBus(bus, role);
        services.graphics().setSize(360, 640);
        services.files().putInternal(NetGame.STRINGS_PATH, PACKAGED_CSV);
        services.ui().putFont(NetGame.HUD_FONT);

        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("hud.title", "Net demo");
        en.put("hud.banner", "Host: read LAN line. Join: LAN then +/- octet.");
        en.put("hud.score", "Score");
        en.put("hud.session", "Session");
        en.put("ui.host", "Host");
        en.put("ui.join", "Join");
        en.put("ui.lan", "LAN");
        en.put("ui.loopback", "Loopback 127");
        en.put("ui.octetMinus10", "-10");
        en.put("ui.octetMinus1", "-1");
        en.put("ui.octetPlus1", "+1");
        en.put("ui.octetPlus10", "+10");
        en.put("ui.score", "+1 Score");
        en.put("ui.disconnect", "Disconnect");
        loc.putTable("en", en);

        FakeUiKit uiKit = services.uiKit();
        uiKit.seedMeasureAdvance("Net demo", 120f);
        uiKit.seedMeasureAdvance("Host", 48f);
        uiKit.seedMeasureAdvance("LAN", 48f);
        uiKit.seedMeasureAdvance("Loopback 127", 96f);
        uiKit.seedMeasureAdvance("-10", 40f);
        uiKit.seedMeasureAdvance("-1", 32f);
        uiKit.seedMeasureAdvance("+1", 32f);
        uiKit.seedMeasureAdvance("+10", 40f);
        uiKit.seedMeasureAdvance("Join", 48f);
        uiKit.seedMeasureAdvance("+1 Score", 72f);
        uiKit.seedMeasureAdvance("Disconnect", 96f);
        return services;
    }

    private static void assertBindMeasureBeforeLayout(List<FakeUiKit.Command> commands) {
        int bind = -1;
        int layout = -1;
        for (int i = 0; i < commands.size(); i++) {
            FakeUiKit.Command.Kind kind = commands.get(i).kind;
            if (kind == FakeUiKit.Command.Kind.BIND_MEASURE && bind < 0) {
                bind = i;
            }
            if (kind == FakeUiKit.Command.Kind.LAYOUT && layout < 0) {
                layout = i;
            }
        }
        assertTrue(bind >= 0, "create must call bindMeasure when HUD Font exists");
        assertTrue(layout >= 0, "create must layout UiKit");
        assertTrue(bind < layout, "bindMeasure must precede layout");
    }
}
