package io.github.worldsmiths.samples.relay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeAudio;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.ui.FakeUiKit;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.d3.FakeD3;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless create/render + stub-loop coverage via {@link FakeD3} — no GL / display required.
 */
class RelayGameD3Test {

    @Test
    void createAndRenderRecordPrimitivesBatchAndTitleWithoutGl() {
        FakeEngineServices services = seededServices();
        RelayGame game = new RelayGame();
        game.create(services);

        assertNotNull(services.scenes().current());
        assertTrue(services.graphics().lastTitle().contains("running"));

        FakeD3 d3 = services.d3();
        List<FakeD3.Command> created = d3.commands();
        assertTrue(containsKind(created, FakeD3.Command.Kind.CREATE_SPHERE));
        assertTrue(containsKind(created, FakeD3.Command.Kind.CREATE_BOX));
        assertTrue(containsKind(created, FakeD3.Command.Kind.CREATE_BATCH));
        assertTrue(containsKind(created, FakeD3.Command.Kind.AMBIENT_LIGHT));
        assertTrue(containsKind(created, FakeD3.Command.Kind.DIRECTIONAL_LIGHT));
        assertTrue(containsKind(created, FakeD3.Command.Kind.CREATE_CAMERA));

        d3.clear();
        game.render();

        List<FakeD3.Command> frame = d3.commands();
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_BEGIN));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_RENDER));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.BATCH_END));
        assertTrue(containsKind(frame, FakeD3.Command.Kind.CAMERA_UPDATE));

        game.dispose();
        assertTrue(d3.batchDisposed());
        assertTrue(d3.modelsDisposed());
    }

    @Test
    void formatElapsedHudExactWhileRunningAndOnTerminals() {
        RelayController controller = new RelayController();
        assertEquals("1.5  1/2", RelayGame.formatElapsedHud(1.5f, controller));

        advanceToLeg2(controller);
        assertEquals("2.0  2/2", RelayGame.formatElapsedHud(2.0f, controller));

        float[] gate2 = controller.activeCheckpointCenter();
        controller.placeAgent(gate2[0], RelayController.AGENT_RADIUS, gate2[1]);
        controller.update(0.016f, 0f, 0f, 2.0f);
        assertEquals("2.0  2/2 CLEAR", RelayGame.formatElapsedHud(2.0f, controller));

        controller.restart();
        controller.update(0.016f, 0f, 0f, RelayController.RUN_PAR_SECONDS);
        assertEquals(
                "8.0  1/2 FAIL",
                RelayGame.formatElapsedHud(RelayController.RUN_PAR_SECONDS, controller));
    }

    @Test
    void formatTitleExactForRunningClearAndFail() {
        assertEquals("Relay — running", RelayGame.formatTitle(RelayController.CourseState.RUNNING));
        assertEquals("Relay — CLEAR", RelayGame.formatTitle(RelayController.CourseState.CLEAR));
        assertEquals("Relay — FAIL", RelayGame.formatTitle(RelayController.CourseState.FAIL));
    }

    @Test
    void clearingCoursePublishesClearTitle() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        clearCourseUnderPar(controller, game);

        String title = services.graphics().lastTitle();
        assertTrue(title.contains("CLEAR"), title);
        assertTrue(controller.cleared());
    }

    @Test
    void clearPlaysPackagedCueViaFakeAudioOnce() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        FakeAudio audio = services.audio();
        assertTrue(containsAudioKind(audio.commands(), FakeAudio.Command.Kind.CREATE_SOUND));
        int playsBefore = countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY);

        advanceToLeg2ViaGame(controller, game);
        assertEquals(playsBefore, countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY));

        float[] gate2 = controller.activeCheckpointCenter();
        controller.placeAgent(gate2[0], RelayController.AGENT_RADIUS, gate2[1]);
        game.update(0.016f);

        assertTrue(controller.cleared());
        assertEquals(playsBefore + 1, countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY));

        game.update(0.016f);
        assertEquals(playsBefore + 1, countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY));

        game.dispose();
        assertTrue(containsAudioKind(audio.commands(), FakeAudio.Command.Kind.DISPOSE));
    }

    @Test
    void failDoesNotPlayCue() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        FakeAudio audio = services.audio();
        int playsBefore = countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY);

        game.update(RelayController.RUN_PAR_SECONDS);

        assertTrue(controller.failed());
        assertEquals(playsBefore, countAudioKind(audio.commands(), FakeAudio.Command.Kind.PLAY));
    }

    @Test
    void restartKeyAfterClearResetsTitle() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        clearCourseUnderPar(controller, game);
        assertTrue(controller.cleared());

        services.input().setKeyDown(Key.R, true);
        game.update(0.016f);

        assertFalse(controller.terminal());
        assertTrue(services.graphics().lastTitle().contains("running"));
    }

    @Test
    void restartKeyAfterFailResetsLegElapsedAndTitle() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        game.update(RelayController.RUN_PAR_SECONDS);
        assertTrue(controller.failed());
        assertEquals(1, controller.currentLeg());

        services.input().setKeyDown(Key.R, true);
        game.update(0.016f);

        assertFalse(controller.terminal());
        assertEquals(RelayController.CourseState.RUNNING, controller.courseState());
        assertEquals(1, controller.currentLeg());
        assertTrue(services.graphics().lastTitle().contains("running"));
        game.render();
        game.renderOverlay();
        FakeUi.Command hud = lastHudDrawString(services.ui().commands());
        assertTrue(hud.text != null && hud.text.startsWith("0.0"), hud.text);
        assertFalse(hud.text.contains("FAIL"), hud.text);
    }

    @Test
    void updateMovesAgentWhenKeyDownViaFakeInput() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        float startX = controller.agentX();
        RelayGame game = new RelayGame(controller);
        game.create(services);
        services.input().setKeyDown(Key.D, true);

        game.update(0.1f);

        assertTrue(controller.agentX() > startX);
    }

    @Test
    void midCourseAfterLeg1StillAllowsMove() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        advanceToLeg2ViaGame(controller, game);
        assertFalse(controller.terminal());
        float x = controller.agentX();

        services.input().setKeyDown(Key.A, true);
        game.update(0.1f);

        assertTrue(controller.agentX() < x);
    }

    @Test
    void hudDrawStringShowsLiveMarkerClearFailAndFrozenElapsed() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        FakeUi ui = services.ui();
        assertTrue(containsUiKind(ui.commands(), FakeUi.Command.Kind.CREATE_FONT));

        game.update(1.5f);
        game.render();
        game.renderOverlay();
        FakeUi.Command running = lastHudDrawString(ui.commands());
        assertTrue(running.text != null && running.text.contains("1.5"), running.text);
        assertTrue(running.text.contains("1/2"), running.text);

        advanceToLeg2ViaGame(controller, game);
        game.render();
        game.renderOverlay();
        FakeUi.Command leg2 = lastHudDrawString(ui.commands());
        assertTrue(leg2.text != null && leg2.text.contains("2/2"), leg2.text);
        assertFalse(leg2.text.contains("CLEAR"), leg2.text);

        float[] gate2 = controller.activeCheckpointCenter();
        controller.placeAgent(gate2[0], RelayController.AGENT_RADIUS, gate2[1]);
        game.update(0.016f);
        assertTrue(controller.cleared());
        game.render();
        game.renderOverlay();
        FakeUi.Command clearHud = lastHudDrawString(ui.commands());
        assertTrue(clearHud.text != null && clearHud.text.contains("CLEAR"), clearHud.text);
        assertTrue(clearHud.text.contains("2/2"), clearHud.text);
        float frozen = extractLeadingSeconds(clearHud.text);
        game.update(0.5f);
        game.render();
        game.renderOverlay();
        FakeUi.Command frozenHud = lastHudDrawString(ui.commands());
        assertTrue(frozenHud.text != null && frozenHud.text.contains("CLEAR"), frozenHud.text);
        assertEquals(frozen, extractLeadingSeconds(frozenHud.text), 1e-5f);

        services.input().setKeyDown(Key.R, true);
        game.update(0.016f);
        services.input().setKeyDown(Key.R, false);
        game.update(RelayController.RUN_PAR_SECONDS);
        game.render();
        game.renderOverlay();
        FakeUi.Command failHud = lastHudDrawString(ui.commands());
        assertTrue(failHud.text != null && failHud.text.contains("FAIL"), failHud.text);
        assertTrue(failHud.text.contains("1/2"), failHud.text);
        float failFrozen = extractLeadingSeconds(failHud.text);
        game.update(0.5f);
        game.render();
        game.renderOverlay();
        FakeUi.Command failFrozenHud = lastHudDrawString(ui.commands());
        assertTrue(failFrozenHud.text != null && failFrozenHud.text.contains("FAIL"), failFrozenHud.text);
        assertEquals(failFrozen, extractLeadingSeconds(failFrozenHud.text), 1e-5f);

        game.dispose();
        assertTrue(containsUiKind(ui.commands(), FakeUi.Command.Kind.DISPOSE));
    }

    @Test
    void createBindsMeasureBeforeLayoutWhenHudFontExists() {
        FakeEngineServices services = seededServices();
        RelayGame game = new RelayGame();
        game.create(services);

        assertBindMeasureBeforeLayout(services.uiKit().commands());
    }

    @Test
    void createAndRenderRecordsUiKitLeafKindsAndSparsePaint() {
        FakeEngineServices services = seededServices();
        RelayGame game = new RelayGame();
        game.create(services);

        FakeUiKit uiKit = services.uiKit();
        List<FakeUiKit.Command> afterCreate = uiKit.commands();
        assertTrue(containsUiKitKind(afterCreate, FakeUiKit.Command.Kind.CREATE));
        assertTrue(containsUiKitCreate(afterCreate, "relay-go", FakeUiKit.Command.Kind.CREATE));
        assertTrue(containsUiKitCreate(afterCreate, "relay-label", FakeUiKit.Command.Kind.CREATE));
        assertTrue(containsUiKitKind(afterCreate, FakeUiKit.Command.Kind.LAYOUT));

        uiKit.clearCommands();
        game.render();
        game.renderOverlay();

        List<FakeUiKit.Command> frame = uiKit.commands();
        assertTrue(containsUiKitKind(frame, FakeUiKit.Command.Kind.DRAW_BUTTON));
        assertTrue(containsUiKitKind(frame, FakeUiKit.Command.Kind.DRAW_LABEL));
        assertTrue(containsUiKitKind(frame, FakeUiKit.Command.Kind.LAYOUT));

        FakeDraw2D draw2d = services.draw2d();
        assertTrue(containsDraw2dKind(draw2d.commands(), FakeDraw2D.Command.Kind.RECT));

        assertTrue(containsUiKind(services.ui().commands(), FakeUi.Command.Kind.DRAW_STRING));
    }

    @Test
    void overlayViewportUsesGraphicsSafeInsets() {
        FakeEngineServices services = seededServices();
        RelayGame game = new RelayGame();
        game.create(services);
        game.renderOverlay();

        FakeUiKit kit = services.uiKit();
        FakeUiKit.Command goAtZero = lastLayout(kit.commands(), RelayGame.KIT_GO_ID);
        assertNotNull(goAtZero);

        services.graphics().setSafeInsets(new Insets(40, 24, 12, 8));
        game.renderOverlay();
        FakeUiKit.Command go = lastLayout(kit.commands(), RelayGame.KIT_GO_ID);
        assertNotNull(go);
        assertEquals(goAtZero.y + 40f, go.y, 0.01f, "top inset comes from Graphics.safeInsets");
        assertEquals(goAtZero.x + 24f, go.x, 0.01f, "left inset comes from Graphics.safeInsets");

        game.dispose();
    }

    @Test
    void overlayViewportUsesGraphicsDensityAsUiScale() {
        FakeEngineServices atOne = seededServices();
        atOne.graphics().setDensity(1f);
        RelayGame gameOne = new RelayGame();
        gameOne.create(atOne);
        gameOne.renderOverlay();

        FakeEngineServices atTwo = seededServices();
        atTwo.graphics().setDensity(2f);
        RelayGame gameTwo = new RelayGame();
        gameTwo.create(atTwo);
        gameTwo.renderOverlay();

        FakeUiKit.Command goOne = lastLayout(atOne.uiKit().commands(), RelayGame.KIT_GO_ID);
        FakeUiKit.Command goTwo = lastLayout(atTwo.uiKit().commands(), RelayGame.KIT_GO_ID);
        assertNotNull(goOne);
        assertNotNull(goTwo);
        assertEquals(
                goOne.height * 2f,
                goTwo.height,
                0.5f,
                "Go height must follow graphics.density() as uiScale");

        gameOne.dispose();
        gameTwo.dispose();
    }

    @Test
    void afterLeg1AdvanceActiveCenterAndTransformMatchLeg2() {
        FakeEngineServices services = seededServices();
        RelayController controller = new RelayController();
        RelayGame game = new RelayGame(controller);
        game.create(services);

        advanceToLeg2ViaGame(controller, game);

        float[] active = controller.activeCheckpointCenter();
        assertEquals(-3f, active[0], 1e-5f);
        assertEquals(0f, active[1], 1e-5f);
        assertEquals(-3f, game.activeGateTransform().x, 1e-5f);
        assertEquals(0f, game.activeGateTransform().z, 1e-5f);
    }

    private static void advanceToLeg2(RelayController controller) {
        float[] gate1 = controller.activeCheckpointCenter();
        controller.placeAgent(gate1[0], RelayController.AGENT_RADIUS, gate1[1]);
        controller.update(0.016f, 0f, 0f, 0.5f);
        assertEquals(2, controller.currentLeg());
    }

    private static void advanceToLeg2ViaGame(RelayController controller, RelayGame game) {
        float[] gate1 = controller.activeCheckpointCenter();
        controller.placeAgent(gate1[0], RelayController.AGENT_RADIUS, gate1[1]);
        game.update(0.016f);
        assertEquals(2, controller.currentLeg());
        assertFalse(controller.terminal());
    }

    private static void clearCourseUnderPar(RelayController controller, RelayGame game) {
        advanceToLeg2ViaGame(controller, game);
        float[] gate2 = controller.activeCheckpointCenter();
        controller.placeAgent(gate2[0], RelayController.AGENT_RADIUS, gate2[1]);
        game.update(0.016f);
        assertTrue(controller.cleared());
    }

    private static float extractLeadingSeconds(String hud) {
        int space = hud.indexOf(' ');
        return Float.parseFloat(hud.substring(0, space));
    }

    private static FakeEngineServices seededServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.audio().putSound(RelayGame.LEG_COMPLETE_CUE);
        services.ui().putFont(RelayGame.HUD_FONT);
        FakeUiKit uiKit = services.uiKit();
        uiKit.seedMeasureAdvance("Go", 48f);
        uiKit.seedMeasureAdvance("Relay kit", 80f);
        return services;
    }

    private static boolean containsKind(
            List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsAudioKind(
            List<FakeAudio.Command> commands, FakeAudio.Command.Kind kind) {
        for (FakeAudio.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static int countAudioKind(List<FakeAudio.Command> commands, FakeAudio.Command.Kind kind) {
        int n = 0;
        for (FakeAudio.Command command : commands) {
            if (command.kind == kind) {
                n++;
            }
        }
        return n;
    }

    private static boolean containsUiKind(List<FakeUi.Command> commands, FakeUi.Command.Kind kind) {
        for (FakeUi.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    /** Production DefaultUiKit requires bindMeasure before layout; Fake records the ritual. */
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

    private static boolean containsUiKitKind(
            List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsUiKitCreate(
            List<FakeUiKit.Command> commands, String id, FakeUiKit.Command.Kind kind) {
        for (FakeUiKit.Command command : commands) {
            if (command.kind == kind && id.equals(command.id)) {
                return true;
            }
        }
        return false;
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

    private static boolean containsDraw2dKind(
            List<FakeDraw2D.Command> commands, FakeDraw2D.Command.Kind kind) {
        for (FakeDraw2D.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }

    /** Last Font HUD draw (live N/M marker); excludes UiKit widget strings. */
    private static FakeUi.Command lastHudDrawString(List<FakeUi.Command> commands) {
        FakeUi.Command last = null;
        for (FakeUi.Command command : commands) {
            if (command.kind == FakeUi.Command.Kind.DRAW_STRING
                    && command.text != null
                    && command.text.contains("/")) {
                last = command;
            }
        }
        if (last == null) {
            throw new AssertionError("missing Font HUD DRAW_STRING");
        }
        return last;
    }
}
