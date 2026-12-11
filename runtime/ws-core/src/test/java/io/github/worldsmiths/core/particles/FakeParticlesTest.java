package io.github.worldsmiths.core.particles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.viewport.PresentRect;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakeParticlesTest {

    @Test
    void fitWorldDrawRecordsLogicalOrthoAndPresentStaysLetterbox() {
        FakeEngineServices services = fitWindowServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        FakeParticles.Command draw = findFirst(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD);
        assertEquals(ParticlePass.WORLD, draw.pass);
        assertEquals(800, draw.orthoWidth);
        assertEquals(600, draw.orthoHeight);
        assertEquals(new PresentRect(160, 0, 960, 720), services.viewport().presentRect());
    }

    @Test
    void fitOverlayDrawRecordsDisplayOrtho() {
        FakeEngineServices services = fitWindowServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.OVERLAY));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        FakeParticles.Command draw =
                findFirst(particles.commands(), FakeParticles.Command.Kind.DRAW_OVERLAY);
        assertEquals(ParticlePass.OVERLAY, draw.pass);
        assertEquals(1280, draw.orthoWidth);
        assertEquals(720, draw.orthoHeight);
        assertEquals(800, services.viewport().logicalWidth());
        assertEquals(600, services.viewport().logicalHeight());
    }

    @Test
    void rawOneToOneWorldOrthoMatchesWindow() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().onWindowResize(1280, 720);
        services.graphics().setSize(1280, 720);

        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(1280, services.viewport().logicalWidth());
        assertEquals(720, services.viewport().logicalHeight());
        FakeParticles.Command draw = findFirst(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD);
        assertEquals(1280, draw.orthoWidth);
        assertEquals(720, draw.orthoHeight);
    }

    @Test
    void fixedRenderUnderFitWorldOrthoStaysLogical() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        services.viewport().setRenderResolution(960, 540);
        services.viewport().onWindowResize(1280, 720);
        services.graphics().setSize(1280, 720);

        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(960, services.viewport().renderWidth());
        assertEquals(540, services.viewport().renderHeight());
        FakeParticles.Command draw = findFirst(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD);
        assertEquals(800, draw.orthoWidth);
        assertEquals(600, draw.orthoHeight);
        assertEquals(new PresentRect(160, 0, 960, 720), services.viewport().presentRect());
    }

    @Test
    void preResizeLogicalNonPositiveWorldOrthoFallsBackToGraphics() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(1280, 720);
        assertEquals(0, services.viewport().logicalWidth());
        assertEquals(0, services.viewport().logicalHeight());

        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        FakeParticles.Command draw = findFirst(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD);
        assertEquals(1280, draw.orthoWidth);
        assertEquals(720, draw.orthoHeight);
    }

    private static FakeEngineServices fitWindowServices() {
        FakeEngineServices services = new FakeEngineServices();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        services.viewport().onWindowResize(1280, 720);
        services.graphics().setSize(1280, 720);
        return services;
    }

    @Test
    void createEmitRunFrameRecordsEmitThenUpdateByIndexThenDieDispose() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD)
                                .maxParticles(16));
        sparks.setPosition(10f, 20f);
        sparks.emit();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        sparks.stop();
        sparks.dispose();

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(FakeParticles.Command.Kind.CREATE_EMITTER_2D, commands.get(0).kind);
        assertEquals("textures/spark.png", commands.get(0).path);
        assertEquals(ParticlePass.WORLD, commands.get(0).pass);
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, commands.get(1).kind);
        assertEquals(10f, commands.get(1).x, 1e-5f);
        assertEquals(20f, commands.get(1).y, 1e-5f);
        assertEquals(FakeParticles.Command.Kind.EMIT, commands.get(2).kind);
        assertEquals(FakeParticles.Command.Kind.UPDATE, commands.get(3).kind);
        assertEquals(1f / 60f, commands.get(3).delta, 1e-5f);
        assertEquals(FakeParticles.Command.Kind.DRAW_WORLD, commands.get(4).kind);
        assertEquals(ParticlePass.WORLD, commands.get(4).pass);
        assertEquals(FakeParticles.Command.Kind.DIE, commands.get(5).kind);
        assertEquals(FakeParticles.Command.Kind.DISPOSE, commands.get(6).kind);
        assertEquals(7, commands.size());
    }

    @Test
    void worldTaggedEmitterRecordsDrawWorldNotOverlayDuringRunFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(FakeParticles.Command.Kind.UPDATE, commands.get(0).kind);
        assertEquals(FakeParticles.Command.Kind.DRAW_WORLD, commands.get(1).kind);
        assertEquals(ParticlePass.WORLD, commands.get(1).pass);
        assertEquals(0, countKind(commands, FakeParticles.Command.Kind.DRAW_OVERLAY));
    }

    @Test
    void overlayTaggedEmitterRecordsDrawOverlayNotWorldDuringRunFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.OVERLAY));
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(FakeParticles.Command.Kind.UPDATE, commands.get(0).kind);
        assertEquals(FakeParticles.Command.Kind.DRAW_OVERLAY, commands.get(1).kind);
        assertEquals(ParticlePass.OVERLAY, commands.get(1).pass);
        assertEquals(0, countKind(commands, FakeParticles.Command.Kind.DRAW_WORLD));
    }

    @Test
    void createMissingTextureFailsClosedWithNoStickyEmitterCommands() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();

        assertThrows(
                EngineException.class,
                () ->
                        particles.createEmitter2D(
                                new Emitter2DConfig().texture("textures/missing.png")));

        assertTrue(particles.commands().isEmpty());
    }

    @Test
    void createPastMaxEmittersFailsClosedWithEngineException() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        particles.setMaxEmitters(1);

        particles.createEmitter2D(new Emitter2DConfig().texture("textures/spark.png"));

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                particles.createEmitter2D(
                                        new Emitter2DConfig().texture("textures/spark.png")));
        assertTrue(thrown.getMessage().contains("Emitter cap exceeded"));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void createEmitter3DPastMaxEmittersFailsClosedWithEngineException() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/smoke.png");
        particles.setMaxEmitters(1);

        particles.createEmitter3D(
                new Emitter3DConfig().texture("textures/smoke.png").billboard());

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                particles.createEmitter3D(
                                        new Emitter3DConfig()
                                                .texture("textures/smoke.png")
                                                .billboard()));
        assertTrue(thrown.getMessage().contains("Emitter cap exceeded"));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void secondDisposeIsIdempotentAndDoesNotDoubleRecord() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/spark.png"));
        sparks.emit();
        sparks.dispose();
        int sizeAfterFirst = particles.commands().size();

        sparks.dispose();

        assertEquals(sizeAfterFirst, particles.commands().size());
        assertEquals(
                FakeParticles.Command.Kind.DISPOSE,
                particles.commands().get(sizeAfterFirst - 1).kind);
    }

    @Test
    void emitOverCapDoesNotThrow() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");
        particles.setMaxParticles(1);

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .maxParticles(8));
        sparks.emit();
        sparks.emit();

        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.EMIT));
    }

    /**
     * Global soft cap bounds worst-case live particles: each successful emit reserves the
     * emitter's maxParticles (or remaining budget), not +1 per emit() call.
     */
    @Test
    void emitReservesEmitterMaxParticlesFromGlobalBudget() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/a.png");
        particles.putTexture("textures/b.png");
        particles.putTexture("textures/c.png");
        particles.setMaxParticles(10);

        Emitter2D first =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/a.png").maxParticles(8));
        Emitter2D second =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/b.png").maxParticles(8));
        Emitter2D third =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/c.png").maxParticles(8));

        first.emit();
        second.emit();
        third.emit();

        assertEquals(2, countKind(particles.commands(), FakeParticles.Command.Kind.EMIT));
        assertEquals(FakeParticles.Command.Kind.EMIT, particles.commands().get(3).kind);
        assertEquals("textures/a.png", particles.commands().get(3).path);
        assertEquals(FakeParticles.Command.Kind.EMIT, particles.commands().get(4).kind);
        assertEquals("textures/b.png", particles.commands().get(4).path);
    }

    @Test
    void stopReleasesReservedBudgetSoAnotherEmitterCanEmit() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/a.png");
        particles.putTexture("textures/b.png");
        particles.setMaxParticles(8);

        Emitter2D first =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/a.png").maxParticles(8));
        Emitter2D second =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/b.png").maxParticles(8));

        first.emit();
        second.emit();
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.EMIT));

        first.stop();
        second.emit();

        assertEquals(2, countKind(particles.commands(), FakeParticles.Command.Kind.EMIT));
    }

    @Test
    void createEmitter3DRecordsCreateKind() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/smoke.png");

        Emitter3D smoke =
                particles.createEmitter3D(
                        new Emitter3DConfig()
                                .texture("textures/smoke.png")
                                .pass(ParticlePass.OVERLAY)
                                .billboard());
        smoke.emit();

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(FakeParticles.Command.Kind.CREATE_EMITTER_3D, commands.get(0).kind);
        assertEquals(ParticlePass.OVERLAY, commands.get(0).pass);
        assertEquals(FakeParticles.Command.Kind.EMIT, commands.get(1).kind);
        assertFalse(commands.isEmpty());
    }

    @Test
    void setPosition2DRecordsSetPositionWithXy() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig().texture("textures/spark.png"));
        particles.clear();

        sparks.setPosition(32f, 64f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, commands.get(0).kind);
        assertEquals("textures/spark.png", commands.get(0).path);
        assertEquals(32f, commands.get(0).x, 1e-5f);
        assertEquals(64f, commands.get(0).y, 1e-5f);
        assertEquals(0f, commands.get(0).z, 1e-5f);
    }

    @Test
    void setPosition3DRecordsSetPositionWithXyz() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/smoke.png");

        Emitter3D smoke =
                particles.createEmitter3D(
                        new Emitter3DConfig()
                                .texture("textures/smoke.png")
                                .billboard());
        particles.clear();

        smoke.setPosition(1f, 2f, 3f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, commands.get(0).kind);
        assertEquals("textures/smoke.png", commands.get(0).path);
        assertEquals(1f, commands.get(0).x, 1e-5f);
        assertEquals(2f, commands.get(0).y, 1e-5f);
        assertEquals(3f, commands.get(0).z, 1e-5f);
    }

    @Test
    void worldTaggedEmitter3DRecordsDraw3DDuringRunFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/smoke.png");
        particles.setActiveCamera(services.d3().createPerspectiveCamera(60f, 800f, 600f));

        Emitter3D smoke =
                particles.createEmitter3D(
                        new Emitter3DConfig()
                                .texture("textures/smoke.png")
                                .pass(ParticlePass.WORLD)
                                .billboard());
        smoke.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(FakeParticles.Command.Kind.UPDATE, commands.get(0).kind);
        assertEquals(FakeParticles.Command.Kind.DRAW_3D, commands.get(1).kind);
        assertEquals(ParticlePass.WORLD, commands.get(1).pass);
        assertEquals(0, countKind(commands, FakeParticles.Command.Kind.DRAW_WORLD));
        assertEquals(0, countKind(commands, FakeParticles.Command.Kind.DRAW_OVERLAY));
    }

    /**
     * Two live world 3D emitters must both remain drawable in one pass. Mirrors the GDX
     * multi-emitter requirement (shared BillboardParticleBatch.setTexture must not clobber).
     */
    @Test
    void twoWorldTagged3DEmittersBothRecordDraw3DDuringRunFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/smoke.png");
        particles.putTexture("textures/spark.png");
        particles.setActiveCamera(services.d3().createPerspectiveCamera(60f, 800f, 600f));

        Emitter3D smoke =
                particles.createEmitter3D(
                        new Emitter3DConfig()
                                .texture("textures/smoke.png")
                                .pass(ParticlePass.WORLD)
                                .billboard());
        Emitter3D sparks =
                particles.createEmitter3D(
                        new Emitter3DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD)
                                .billboard());
        smoke.emit();
        sparks.emit();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        List<FakeParticles.Command> commands = particles.commands();
        assertEquals(2, countKind(commands, FakeParticles.Command.Kind.DRAW_3D));
        assertEquals(2, countKind(commands, FakeParticles.Command.Kind.UPDATE));
    }

    @Test
    void capsApiIsConfigurable() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();

        assertEquals(Particles.DEFAULT_MAX_PARTICLES, particles.maxParticles());
        assertEquals(Particles.DEFAULT_MAX_EMITTERS, particles.maxEmitters());
        particles.setMaxParticles(32);
        particles.setMaxEmitters(4);
        assertEquals(32, particles.maxParticles());
        assertEquals(4, particles.maxEmitters());
    }

    private static int countKind(List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        int count = 0;
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                count++;
            }
        }
        return count;
    }

    private static FakeParticles.Command findFirst(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return commands.get(i);
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }

    private static final class IdleGame implements WorldsmithsGame {
        @Override
        public void create(EngineServices services) {}

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}

        @Override
        public void renderOverlay() {}
    }
}
