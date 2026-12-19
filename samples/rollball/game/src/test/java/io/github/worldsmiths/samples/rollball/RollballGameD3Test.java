package io.github.worldsmiths.samples.rollball;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.d3.FakeD3;
import io.github.worldsmiths.core.ui.Insets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless create/render coverage via {@link FakeD3} — no GL / display required.
 */
class RollballGameD3Test {

    @Test
    void createAndRenderRecordPrimitivesBatchAndTitleWithoutGl() {
        FakeEngineServices services = hudServices();
        services.graphics().setSize(800, 600);
        RollballGame game = new RollballGame();
        game.create(services);

        assertNotNull(services.scenes().current());
        assertEquals("Rollball — score: 0", services.graphics().lastTitle());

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
    void updateMovesBallWhenKeyDownViaBagInput() {
        FakeEngineServices services = hudServices();
        services.graphics().setSize(800, 600);
        RollballController controller = new RollballController();
        float startX = controller.ballX();
        RollballGame game = new RollballGame(controller);
        game.create(services);
        services.input().setKeyDown(Key.D, true);

        game.update(0.1f);

        assertTrue(controller.ballX() > startX);
    }

    @Test
    void overlayRecordsScoreStringAndSetColorWhileTitleStaysPublished() {
        FakeEngineServices services = hudServices();
        services.graphics().setSize(800, 600);
        RollballGame game = new RollballGame();
        game.create(services);

        game.renderOverlay();

        FakeUi.Command color = lastUiKind(services.ui().commands(), FakeUi.Command.Kind.SET_COLOR);
        FakeUi.Command draw = lastUiKind(services.ui().commands(), FakeUi.Command.Kind.DRAW_STRING);
        assertNotNull(color, "overlay must set Font color");
        assertNotNull(draw, "overlay must draw the score string");
        assertTrue(
                draw.text != null && draw.text.contains("0"),
                "score DRAW_STRING must include 0: " + draw.text);
        assertEquals("Rollball — score: 0", services.graphics().lastTitle());
        game.dispose();
    }

    @Test
    void overlayScoreInsetsFromSafeArea() {
        FakeEngineServices services = hudServices();
        services.graphics().setSize(800, 600);
        services.graphics().setSafeInsets(new Insets(16, 10, 0, 0));
        RollballGame game = new RollballGame();
        game.create(services);

        game.renderOverlay();

        FakeUi.Command draw = lastUiKind(services.ui().commands(), FakeUi.Command.Kind.DRAW_STRING);
        assertNotNull(draw, "overlay must draw the score inside the safe area");
        assertEquals(10f + 8f, draw.x, 1e-5f);
        assertEquals(600f - 16f - 24f, draw.y, 1e-5f);
        assertEquals("Rollball — score: 0", services.graphics().lastTitle());
        game.dispose();
    }

    private static FakeEngineServices hudServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.ui().putFont("fonts/hud.fnt");
        return services;
    }

    private static FakeUi.Command lastUiKind(List<FakeUi.Command> commands, FakeUi.Command.Kind kind) {
        FakeUi.Command found = null;
        for (FakeUi.Command command : commands) {
            if (command.kind == kind) {
                found = command;
            }
        }
        return found;
    }

    private static boolean containsKind(List<FakeD3.Command> commands, FakeD3.Command.Kind kind) {
        for (FakeD3.Command command : commands) {
            if (command.kind == kind) {
                return true;
            }
        }
        return false;
    }
}
