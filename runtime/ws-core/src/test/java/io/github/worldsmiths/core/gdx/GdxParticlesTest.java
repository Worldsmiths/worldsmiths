package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxParticles} coverage: create fails closed when {@link GdxTextures} cannot bind.
 * GPU ParticleEffect / SpriteBatch paths need a live GL context (sample smoke).
 */
class GdxParticlesTest {

    @Test
    void createEmitter2DMissingTextureFailsClosed() {
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxParticles particles = new GdxParticles(textures);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                particles.createEmitter2D(
                                        new Emitter2DConfig().texture("textures/missing.png")));
        assertTrue(thrown.getMessage().contains("textures/missing.png"));
    }

    @Test
    void createEmitter3DMissingTextureFailsClosed() {
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxParticles particles = new GdxParticles(textures);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                particles.createEmitter3D(
                                        new Emitter3DConfig().texture("textures/missing.png")));
        assertTrue(thrown.getMessage().contains("textures/missing.png"));
    }
}
