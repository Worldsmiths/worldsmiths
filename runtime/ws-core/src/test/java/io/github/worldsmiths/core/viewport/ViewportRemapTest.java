package io.github.worldsmiths.core.viewport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Window↔content remap. FIT letterbox miss/hit locked in FakeViewportTest; FILL crop mapping
 * (C5) maps the full present window onto the visible crop of logical space.
 */
class ViewportRemapTest {

    @Test
    void fillCropMapsWindowOntoCroppedLogicalRegion() {
        // Design 800×600 into 1280×720: scale = max(1.6, 1.2) = 1.6
        // visible = 800×450, offsetY = 75
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FILL);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);

        float[] out = new float[2];
        assertTrue(viewport.windowToContent(0f, 0f, out));
        assertEquals(0f, out[0], 1e-3f);
        assertEquals(75f, out[1], 1e-3f);

        assertTrue(viewport.windowToContent(640f, 360f, out));
        assertEquals(400f, out[0], 1e-3f);
        assertEquals(300f, out[1], 1e-3f);

        // PresentRect.contains is half-open on the far edge; sample just inside.
        assertTrue(viewport.windowToContent(1279.5f, 719.5f, out));
        assertEquals(799.6875f, out[0], 0.05f);
        assertEquals(524.6875f, out[1], 0.05f);
    }

    @Test
    void fillContentToWindowInvertsCropRemap() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FILL);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);

        float[] out = new float[2];
        assertTrue(viewport.contentToWindow(0f, 75f, out));
        assertEquals(0f, out[0], 1e-3f);
        assertEquals(0f, out[1], 1e-3f);

        assertTrue(viewport.contentToWindow(400f, 300f, out));
        assertEquals(640f, out[0], 1e-3f);
        assertEquals(360f, out[1], 1e-3f);

        assertFalse(viewport.contentToWindow(400f, 10f, out));
    }

    @Test
    void fitContentToWindowInvertsPresentStretch() {
        FakeViewport viewport = new FakeViewport();
        viewport.setScaleMode(ScaleMode.FIT);
        viewport.setLogicalResolution(800, 600);
        viewport.onWindowResize(1280, 720);

        float[] out = new float[2];
        assertTrue(viewport.contentToWindow(400f, 300f, out));
        assertEquals(640f, out[0], 1e-3f);
        assertEquals(360f, out[1], 1e-3f);
    }
}
