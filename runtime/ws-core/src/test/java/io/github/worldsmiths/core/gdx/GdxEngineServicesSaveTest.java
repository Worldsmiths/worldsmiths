package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DefaultSave;
import io.github.worldsmiths.core.EngineServices;
import org.junit.jupiter.api.Test;

class GdxEngineServicesSaveTest {

    @Test
    void bagForAssetsTestExposesStableDefaultSave() {
        GdxTextures textures = new GdxTextures();
        GdxAssets assets = new GdxAssets(textures);
        EngineServices bag = GdxEngineServices.bagForAssetsTest(textures, assets);
        try {
            assertTrue(bag.save() instanceof DefaultSave);
            assertSame(bag.save(), bag.save());
        } finally {
            GdxEngineServices.disposeTextures(bag);
        }
    }
}
