package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.worldsmiths.core.ui.Insets;
import org.junit.jupiter.api.Test;

class FakeGraphicsTest {

    @Test
    void safeInsetsReturnsSeededInsetsAndDefaultsToZero() {
        FakeGraphics graphics = new FakeGraphics();

        Insets unset = graphics.safeInsets();
        assertEquals(0, unset.top);
        assertEquals(0, unset.left);
        assertEquals(0, unset.bottom);
        assertEquals(0, unset.right);

        graphics.setSafeInsets(new Insets(10, 20, 30, 40));

        Insets seeded = graphics.safeInsets();
        assertEquals(10, seeded.top);
        assertEquals(20, seeded.left);
        assertEquals(30, seeded.bottom);
        assertEquals(40, seeded.right);
    }

    @Test
    void densityReturnsSeededValueAndDefaultsToMdpi() {
        FakeGraphics graphics = new FakeGraphics();

        assertEquals(1f, graphics.density(), 0f);

        graphics.setDensity(2.5f);

        assertEquals(2.5f, graphics.density(), 0f);
    }
}
