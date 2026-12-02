package io.github.worldsmiths.core.viewport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakeViewportTest {

    @Test
    void defaultPolicyKeepsRawOneToOnePresentAndRender() {
        FakeViewport viewport = new FakeViewport();

        viewport.onWindowResize(1280, 720);

        assertEquals(1280, viewport.logicalWidth());
        assertEquals(720, viewport.logicalHeight());
        assertEquals(1280, viewport.renderWidth());
        assertEquals(720, viewport.renderHeight());
        PresentRect present = viewport.presentRect();
        assertEquals(0, present.x);
        assertEquals(0, present.y);
        assertEquals(1280, present.width);
        assertEquals(720, present.height);
    }

    @Test
    void fitModeRecordsLetterboxPresentOnWindowResize() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);

        viewport.onWindowResize(1280, 720);

        assertEquals(800, viewport.logicalWidth());
        assertEquals(600, viewport.logicalHeight());
        assertEquals(800, viewport.renderWidth());
        assertEquals(600, viewport.renderHeight());
        assertEquals(new PresentRect(160, 0, 960, 720), viewport.presentRect());
        List<FakeViewport.Command> commands = viewport.commands();
        assertEquals(FakeViewport.Command.Kind.SET_SCALE_MODE, commands.get(0).kind);
        assertEquals(ScaleMode.FIT, commands.get(0).mode);
        assertEquals(FakeViewport.Command.Kind.SET_LOGICAL_RESOLUTION, commands.get(1).kind);
        assertEquals(FakeViewport.Command.Kind.WINDOW_RESIZE, commands.get(2).kind);
        assertEquals(1280, commands.get(2).width);
        assertEquals(720, commands.get(2).height);
        assertEquals(new PresentRect(160, 0, 960, 720), commands.get(2).presentRect);
    }

    @Test
    void nonPositiveWindowResizeIsIgnored() {
        FakeViewport viewport = new FakeViewport();
        viewport.onWindowResize(1280, 720);
        viewport.clear();

        viewport.onWindowResize(0, 720);
        viewport.onWindowResize(1280, 0);
        viewport.onWindowResize(-1, -1);

        assertEquals(1280, viewport.logicalWidth());
        assertEquals(720, viewport.logicalHeight());
        assertTrue(viewport.commands().isEmpty());
    }

    @Test
    void nullScaleModeFailsClosedWithoutChangingPriorMode() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);

        assertThrows(IllegalArgumentException.class, () -> viewport.setScaleMode(null));

        assertSame(ScaleMode.FIT, viewport.scaleMode());
        assertEquals(1, countKind(viewport.commands(), FakeViewport.Command.Kind.SET_SCALE_MODE));
    }

    @Test
    void nonPositiveLogicalResolutionFailsClosedWithoutSticking() {
        FakeViewport viewport = new FakeViewport();
        viewport.setLogicalResolution(800, 600);

        assertThrows(EngineException.class, () -> viewport.setLogicalResolution(0, 600));
        assertThrows(EngineException.class, () -> viewport.setLogicalResolution(800, -1));

        viewport.setScaleMode(ScaleMode.FIT);
        viewport.onWindowResize(1280, 720);
        assertEquals(800, viewport.logicalWidth());
        assertEquals(600, viewport.logicalHeight());
    }

    @Test
    void nonPositiveRenderResolutionFailsClosedWithoutSticking() {
        FakeViewport viewport = new FakeViewport();
        viewport.setRenderResolution(960, 540);

        assertThrows(EngineException.class, () -> viewport.setRenderResolution(0, 540));
        assertThrows(EngineException.class, () -> viewport.setRenderResolution(960, 0));

        viewport.onWindowResize(1280, 720);
        assertEquals(960, viewport.renderWidth());
        assertEquals(540, viewport.renderHeight());
    }

    @Test
    void badConfigureAfterValidResizeLeavesPriorPolicySizes() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);
        PresentRect before = viewport.presentRect();

        assertThrows(EngineException.class, () -> viewport.setRenderResolution(-10, 540));

        assertEquals(before, viewport.presentRect());
        assertEquals(800, viewport.logicalWidth());
        assertEquals(ScaleMode.FIT, viewport.scaleMode());
    }

    @Test
    void windowToContentMissesLetterboxGutterAndHitsCentre() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);
        // present = (160,0,960,720)

        float[] out = new float[2];
        assertFalse(viewport.windowToContent(80f, 360f, out));
        assertFalse(viewport.windowToContent(1200f, 360f, out));

        assertTrue(viewport.windowToContent(640f, 360f, out));
        assertEquals(400f, out[0], 1e-3f);
        assertEquals(300f, out[1], 1e-3f);
    }

    @Test
    void extendModeGrowsLogicalAndRecordsFullPresent() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.EXTEND);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);

        assertEquals(1067, viewport.logicalWidth());
        assertEquals(600, viewport.logicalHeight());
        assertEquals(new PresentRect(0, 0, 1280, 720), viewport.presentRect());
    }

    @Test
    void stretchAndFillRecordFullPresentWithFixedLogical() {
        FakeViewport stretch = new FakeViewport();
        stretch.setScaleMode(ScaleMode.STRETCH);
        stretch.setLogicalResolution(800, 600);
        stretch.onWindowResize(1280, 720);
        assertEquals(new PresentRect(0, 0, 1280, 720), stretch.presentRect());
        assertEquals(800, stretch.logicalWidth());

        FakeViewport fill = new FakeViewport();
        fill.setScaleMode(ScaleMode.FILL);
        fill.setLogicalResolution(800, 600);
        fill.onWindowResize(1280, 720);
        assertEquals(new PresentRect(0, 0, 1280, 720), fill.presentRect());
        assertEquals(800, fill.logicalWidth());
    }

    @Test
    void configureThenResizeRecomputesWhenModeChanges() {
        FakeViewport viewport = new FakeViewport();
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);
        assertEquals(new PresentRect(0, 0, 1280, 720), viewport.presentRect());

        viewport.setScaleMode(ScaleMode.FIT);
        assertEquals(new PresentRect(160, 0, 960, 720), viewport.presentRect());
    }

    private static int countKind(List<FakeViewport.Command> commands, FakeViewport.Command.Kind kind) {
        int count = 0;
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                count++;
            }
        }
        return count;
    }
}
