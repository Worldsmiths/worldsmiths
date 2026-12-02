package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxParticles} coverage: create fails closed when {@link GdxTextures} cannot bind.
 * GPU ParticleEffect / SpriteBatch paths need a live GL context (sample smoke).
 */
class GdxParticlesTest {

    @AfterEach
    void clearDisposeProbes() {
        GdxParticles.disposeOrderProbe = null;
        GdxTextures.disposeOrderProbe = null;
    }

    @Test
    void passAwareOrthoUsesWorldLogicalAndOverlayDisplaySuppliers() {
        AtomicInteger worldW = new AtomicInteger(800);
        AtomicInteger worldH = new AtomicInteger(600);
        AtomicInteger overlayW = new AtomicInteger(1280);
        AtomicInteger overlayH = new AtomicInteger(720);
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxParticles particles =
                new GdxParticles(
                        textures,
                        supplier(worldW),
                        supplier(worldH),
                        supplier(overlayW),
                        supplier(overlayH));

        assertEquals(800, particles.orthoWidthForPass(ParticlePass.WORLD));
        assertEquals(600, particles.orthoHeightForPass(ParticlePass.WORLD));
        assertEquals(1280, particles.orthoWidthForPass(ParticlePass.OVERLAY));
        assertEquals(720, particles.orthoHeightForPass(ParticlePass.OVERLAY));

        worldW.set(960);
        overlayW.set(1920);
        assertEquals(960, particles.orthoWidthForPass(ParticlePass.WORLD));
        assertEquals(1920, particles.orthoWidthForPass(ParticlePass.OVERLAY));
    }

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

    /**
     * LibGDX {@code BillboardParticleBatch.setTexture} frees and clears its renderable list
     * (1.14.2). Calling it once per emitter inside a shared {@code ParticleSystem} begin/end
     * drops every prior submitter — the old multi-emitter 3D bug. Production allocates one batch
     * slot per texture identity and binds at create only (never mid sibling draw).
     */
    @Test
    void multiEmitter3DUsesOneBatchSlotPerTextureWithoutMidPassRebind() {
        assertTrue(
                GdxParticles.midPassSetTextureClobbersPriorSubmitters(2),
                "two setTexture calls in one begin/end clobber prior geometry");
        assertFalse(GdxParticles.midPassSetTextureClobbersPriorSubmitters(1));

        GdxParticles.BillboardBatchSlots slots = new GdxParticles.BillboardBatchSlots();
        Object texA = new Object();
        Object texB = new Object();
        Object batchA = slots.batchKeyFor(texA);
        Object batchB = slots.batchKeyFor(texB);
        assertNotSame(batchA, batchB, "different textures must not share a batch slot");
        assertSame(batchA, slots.batchKeyFor(texA), "same texture reuses its batch slot");
        assertEquals(2, slots.size());
        assertSame(
                batchA,
                slots.batchKeyFor(texA),
                "re-resolve must not allocate a third slot for an existing texture");
        assertEquals(2, slots.size());
    }

    /**
     * Bag teardown must release particle adapters before disposing the shared texture cache so
     * live Sprite / batch refs are not left pointing at disposed GL objects (HLD R2).
     */
    @Test
    void disposeTexturesReleasesParticlesBeforeTextureCache() {
        List<String> order = new ArrayList<String>();
        GdxParticles.disposeOrderProbe = order;
        GdxTextures.disposeOrderProbe = order;

        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxParticles particles = new GdxParticles(textures);
        GdxAssets assets = new GdxAssets(textures);
        EngineServices bag = GdxEngineServices.bagForAssetsTest(textures, assets, particles);

        GdxEngineServices.disposeTextures(bag);

        assertEquals(Arrays.asList("particles", "textures"), order);
    }

    private static IntSupplier supplier(final AtomicInteger value) {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                return value.get();
            }
        };
    }
}
