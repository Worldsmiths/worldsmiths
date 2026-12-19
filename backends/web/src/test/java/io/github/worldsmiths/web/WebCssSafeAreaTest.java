package io.github.worldsmiths.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.worldsmiths.core.ui.Insets;
import org.junit.jupiter.api.Test;

class WebCssSafeAreaTest {

    @Test
    void cssReadWithoutABrowserStaysZero() {
        Insets insets = WebCssSafeArea.safeInsets();

        assertEquals(0, insets.top);
        assertEquals(0, insets.left);
        assertEquals(0, insets.bottom);
        assertEquals(0, insets.right);
    }
}
