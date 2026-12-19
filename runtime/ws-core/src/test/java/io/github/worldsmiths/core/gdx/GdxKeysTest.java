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

    @Test
    void homeMapsToAndroidMoveHome122() {
        assertEquals(122, GdxKeys.code(Key.HOME));
    }

    @Test
    void deleteEndAndPageKeysJoinTheMap() {
        assertEquals(Keys.FORWARD_DEL, GdxKeys.code(Key.DELETE));
        assertEquals(Keys.END, GdxKeys.code(Key.END));
        assertEquals(Keys.PAGE_UP, GdxKeys.code(Key.PAGE_UP));
        assertEquals(Keys.PAGE_DOWN, GdxKeys.code(Key.PAGE_DOWN));
    }
}
