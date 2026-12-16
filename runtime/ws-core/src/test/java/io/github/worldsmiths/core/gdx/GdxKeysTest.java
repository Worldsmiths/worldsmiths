package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.Input.Keys;
import io.github.worldsmiths.core.Key;
import org.junit.jupiter.api.Test;

class GdxKeysTest {

    @Test
    void backMapsToAndroidBackKeycode() {
        assertEquals(Keys.BACK, GdxKeys.code(Key.BACK));
    }
}
