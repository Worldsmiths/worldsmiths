package io.github.worldsmiths.samples.net;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeNet;
import io.github.worldsmiths.core.net.NetSessionState;
import io.github.worldsmiths.core.ui.FakeUiKit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Headless net sample: two Fake bags share a bus — score HUD oracle and disconnect terminal. */
class NetGameTest {

    private static final String PACKAGED_CSV =
            "key,en,es\n"
                    + "hud.title,Net demo,Demostración red\n"
                    + "hud.banner,Tap buttons or H/J/P/X,Toca botones o H/J/P/X\n"
                    + "hud.score,Score,Puntuación\n"
                    + "hud.session,Session,Sesión\n"
                    + "ui.host,Host,Anfitrión\n"
                    + "ui.join,Join,Unir\n"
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
        en.put("hud.banner", "Tap buttons or H/J/P/X");
        en.put("hud.score", "Score");
        en.put("hud.session", "Session");
        en.put("ui.host", "Host");
        en.put("ui.join", "Join");
        en.put("ui.score", "+1 Score");
        en.put("ui.disconnect", "Disconnect");
        loc.putTable("en", en);

        FakeUiKit uiKit = services.uiKit();
        uiKit.seedMeasureAdvance("Net demo", 120f);
        uiKit.seedMeasureAdvance("Host", 48f);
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