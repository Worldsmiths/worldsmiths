package io.github.worldsmiths.core.viewport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ViewportCalculatorTest {

    @Test
    void rawDefaultIsIdentityPresentAndRender() {
        ViewportPolicy policy = ViewportCalculator.calculate(1280, 720, null, 0, 0, 0, 0);

        assertEquals(1280, policy.logicalWidth);
        assertEquals(720, policy.logicalHeight);
        assertEquals(1280, policy.renderWidth);
        assertEquals(720, policy.renderHeight);
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @Test
    void fitLetterboxesDesignAspectIntoWiderWindow() {
        // Design 800×600 (4:3) into 1280×720 (16:9): scale = min(1.6, 1.2) = 1.2
        // present = 960×720 centered → x=160; render tracks logical when fixed render unset
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.FIT, 800, 600, 0, 0);

        assertEquals(800, policy.logicalWidth);
        assertEquals(600, policy.logicalHeight);
        assertEquals(800, policy.renderWidth);
        assertEquals(600, policy.renderHeight);
        assertEquals(new PresentRect(160, 0, 960, 720), policy.presentRect);
    }

    @Test
    void fitPillarboxesDesignAspectIntoTallerWindow() {
        // Design 1280×720 into 800×600: scale = min(800/1280, 600/720) = min(0.625, 0.833) = 0.625
        // present = 800×450 centered → y=75; render tracks logical when fixed render unset
        ViewportPolicy policy =
                ViewportCalculator.calculate(800, 600, ScaleMode.FIT, 1280, 720, 0, 0);

        assertEquals(1280, policy.logicalWidth);
        assertEquals(720, policy.logicalHeight);
        assertEquals(1280, policy.renderWidth);
        assertEquals(720, policy.renderHeight);
        assertEquals(new PresentRect(0, 75, 800, 450), policy.presentRect);
    }

    @Test
    void stretchFillsWindowNonUniform() {
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.STRETCH, 800, 600, 0, 0);

        assertEquals(800, policy.logicalWidth);
        assertEquals(600, policy.logicalHeight);
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @Test
    void fillCoversWindowWithFullPresent() {
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.FILL, 800, 600, 0, 0);

        assertEquals(800, policy.logicalWidth);
        assertEquals(600, policy.logicalHeight);
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @Test
    void extendGrowsLogicalWidthForWiderWindow() {
        // Design 800×600; window 1280×720 aspect 16:9 > 4:3 → logical ≈1067×600
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.EXTEND, 800, 600, 0, 0);

        assertEquals(1067, policy.logicalWidth);
        assertEquals(600, policy.logicalHeight);
        assertEquals(1067, policy.renderWidth);
        assertEquals(600, policy.renderHeight);
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @Test
    void extendGrowsLogicalHeightForTallerWindow() {
        // Design 1280×720; window 800×600 aspect 4:3 < 16:9 → logical 1280×960
        ViewportPolicy policy =
                ViewportCalculator.calculate(800, 600, ScaleMode.EXTEND, 1280, 720, 0, 0);

        assertEquals(1280, policy.logicalWidth);
        assertEquals(960, policy.logicalHeight);
        assertEquals(1280, policy.renderWidth);
        assertEquals(960, policy.renderHeight);
        assertEquals(new PresentRect(0, 0, 800, 600), policy.presentRect);
    }

    @Test
    void fixedRenderResolutionSizesRenderTargetUnderFit() {
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.FIT, 0, 0, 960, 540);

        assertEquals(960, policy.logicalWidth);
        assertEquals(540, policy.logicalHeight);
        assertEquals(960, policy.renderWidth);
        assertEquals(540, policy.renderHeight);
        // Same 16:9 → present fills window
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @Test
    void fixedRenderWithLogicalDesignUsesLogicalAspectAndFixedRenderSize() {
        ViewportPolicy policy =
                ViewportCalculator.calculate(1280, 720, ScaleMode.FIT, 800, 600, 960, 540);

        assertEquals(800, policy.logicalWidth);
        assertEquals(600, policy.logicalHeight);
        assertEquals(960, policy.renderWidth);
        assertEquals(540, policy.renderHeight);
        assertEquals(new PresentRect(160, 0, 960, 720), policy.presentRect);
    }

    @Test
    void rawDefaultWithFixedRenderKeepsFullPresent() {
        ViewportPolicy policy = ViewportCalculator.calculate(1280, 720, null, 0, 0, 960, 540);

        assertEquals(1280, policy.logicalWidth);
        assertEquals(720, policy.logicalHeight);
        assertEquals(960, policy.renderWidth);
        assertEquals(540, policy.renderHeight);
        assertEquals(new PresentRect(0, 0, 1280, 720), policy.presentRect);
    }

    @ParameterizedTest
    @CsvSource({
        "1280,720,800,600,160,0,960,720",
        "800,600,1280,720,0,75,800,450",
        "1920,1080,1920,1080,0,0,1920,1080"
    })
    void fitPresentTable(
            int windowW,
            int windowH,
            int designW,
            int designH,
            int expectX,
            int expectY,
            int expectW,
            int expectH) {
        PresentRect present = ViewportCalculator.fitPresent(designW, designH, windowW, windowH);
        assertEquals(new PresentRect(expectX, expectY, expectW, expectH), present);
    }
}
