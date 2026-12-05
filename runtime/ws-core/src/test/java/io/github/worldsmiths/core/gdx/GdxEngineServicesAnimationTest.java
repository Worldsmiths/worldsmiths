package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.animation.DefaultAnimation;
import org.junit.jupiter.api.Test;

class GdxEngineServicesAnimationTest {

    @Test
    void bagForAssetsTestExposesStableDefaultAnimation() {
        GdxTextures textures = new GdxTextures();
        GdxAssets assets = new GdxAssets(textures);
        EngineServices bag = GdxEngineServices.bagForAssetsTest(textures, assets);
        try {
            assertTrue(bag.animation() instanceof DefaultAnimation);
            assertSame(bag.animation(), bag.animation());
        } finally {
            GdxEngineServices.disposeTextures(bag);
        }
    }
}
