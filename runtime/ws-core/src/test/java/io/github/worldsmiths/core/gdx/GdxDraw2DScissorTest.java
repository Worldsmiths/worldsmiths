package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Draw2D;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/**
 * Compile / API seat for {@link GdxDraw2D} scissor. Live GL behaviour is covered by desktop smoke
 * once Scroll (T4) uses push/pop; this asserts the public {@link Draw2D} methods are implemented.
 */
class GdxDraw2DScissorTest {

    @Test
    void implementsDraw2DScissorApi() throws Exception {
        assertTrue(Draw2D.class.isAssignableFrom(GdxDraw2D.class));

        Method push =
                GdxDraw2D.class.getMethod(
                        "pushScissor", float.class, float.class, float.class, float.class);
        Method pop = GdxDraw2D.class.getMethod("popScissor");
        assertNotNull(push);
        assertNotNull(pop);
    }
}
