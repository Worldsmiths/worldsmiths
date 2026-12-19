package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Headless FakeUi recordings for Font draw and color. */
class FakeUiTest {

    @Test
    void setColorRecordsSetColorCommand() {
        FakeUi ui = new FakeUi();
        ui.putFont("fonts/hud.fnt");
        Font font = ui.createFont("fonts/hud.fnt");

        font.setColor(1f, 1f, 1f, 1f);

        FakeUi.Command color = lastOfKind(ui.commands(), FakeUi.Command.Kind.SET_COLOR);
        assertNotNull(color, "FakeUi must record SET_COLOR when Font.setColor is called");
        assertEquals("fonts/hud.fnt", color.path);
        assertEquals(1f, color.r, 1e-5f);
        assertEquals(1f, color.g, 1e-5f);
        assertEquals(1f, color.b, 1e-5f);
        assertEquals(1f, color.a, 1e-5f);
    }

    private static FakeUi.Command lastOfKind(List<FakeUi.Command> commands, FakeUi.Command.Kind kind) {
        FakeUi.Command found = null;
        for (FakeUi.Command command : commands) {
            if (command.kind == kind) {
                found = command;
            }
        }
        return found;
    }
}
