package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DefaultLocalization;
import io.github.worldsmiths.core.EngineServices;
import org.junit.jupiter.api.Test;

class GdxEngineServicesLocalizationTest {

    @Test
    void bagForAssetsTestExposesStableDefaultLocalization() {
        GdxTextures textures = new GdxTextures();
        GdxAssets assets = new GdxAssets(textures);
        EngineServices bag = GdxEngineServices.bagForAssetsTest(textures, assets);
        try {
            assertTrue(bag.localization() instanceof DefaultLocalization);
            assertSame(bag.localization(), bag.localization());
        } finally {
            GdxEngineServices.disposeTextures(bag);
        }
    }
}