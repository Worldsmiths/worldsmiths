package io.github.worldsmiths.samples.particles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless particles sample: create emits world + overlay 2D emitters and a world 3D billboard
 * (CREATE/SET_POSITION/EMIT each); Fake {@code runFrame} records UPDATE then DRAW by pass tag /
 * DRAW_3D; stop/dispose records DIE/DISPOSE.
 */
class ParticlesGameTest {

    @Test
    void createAndRunFrameRecordsEmitUpdateDrawByPassThenDieDispose() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);
        services.particles().putTexture(ParticlesGame.SPARK_TEXTURE);

        ParticlesGame game = new ParticlesGame();
        game.create(services);

        assertNotNull(game.worldSparks());
        assertNotNull(game.overlaySparks());
        assertNotNull(game.worldSmoke());
        assertTrue(services.pipeline().stockTintEnabled(), "create should enable stock tint");
        assertNotNull(services.particles().activeCamera(), "3D proof binds bag-level camera");

        FakeParticles particles = services.particles();
        List<FakeParticles.Command> afterCreate = particles.commands();
        // CREATE → SET_POSITION → EMIT per emitter (Fake records setPosition since T2).
        assertEquals(FakeParticles.Command.Kind.CREATE_EMITTER_2D, afterCreate.get(0).kind);
        assertEquals(ParticlePass.WORLD, afterCreate.get(0).pass);
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, afterCreate.get(1).kind);
        assertEquals(FakeParticles.Command.Kind.EMIT, afterCreate.get(2).kind);
        assertEquals(FakeParticles.Command.Kind.CREATE_EMITTER_2D, afterCreate.get(3).kind);
        assertEquals(ParticlePass.OVERLAY, afterCreate.get(3).pass);
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, afterCreate.get(4).kind);
        assertEquals(FakeParticles.Command.Kind.EMIT, afterCreate.get(5).kind);
        assertEquals(FakeParticles.Command.Kind.CREATE_EMITTER_3D, afterCreate.get(6).kind);
        assertEquals(ParticlePass.WORLD, afterCreate.get(6).pass);
        assertEquals(FakeParticles.Command.Kind.SET_POSITION, afterCreate.get(7).kind);
        assertEquals(FakeParticles.Command.Kind.EMIT, afterCreate.get(8).kind);

        particles.clear();
        FakePipeline pipeline = services.pipeline();
        pipeline.clear();
        pipeline.runFrame(game, 1f / 60f);

        List<FakeParticles.Command> frame = particles.commands();
        int update0 = indexOf(frame, FakeParticles.Command.Kind.UPDATE, 0);
        int update1 = indexOf(frame, FakeParticles.Command.Kind.UPDATE, update0 + 1);
        int update2 = indexOf(frame, FakeParticles.Command.Kind.UPDATE, update1 + 1);
        int drawWorld = indexOf(frame, FakeParticles.Command.Kind.DRAW_WORLD, 0);
        int draw3d = indexOf(frame, FakeParticles.Command.Kind.DRAW_3D, 0);
        int drawOverlay = indexOf(frame, FakeParticles.Command.Kind.DRAW_OVERLAY, 0);
        assertTrue(update0 >= 0, "expected UPDATE for live emitters");
        assertTrue(update1 >= 0, "expected UPDATE for both 2D emitters");
        assertTrue(update2 >= 0, "expected UPDATE for 3D emitter");
        assertTrue(drawWorld >= 0, "expected DRAW_WORLD for world-tagged 2D emitter");
        assertTrue(draw3d >= 0, "expected DRAW_3D for world-tagged 3D emitter");
        assertTrue(drawOverlay >= 0, "expected DRAW_OVERLAY for overlay-tagged emitter");
        assertTrue(update0 < drawWorld, "tick before world draw");
        assertTrue(drawWorld < drawOverlay || draw3d < drawOverlay, "world draws before overlay");
        assertEquals(ParticlePass.WORLD, frame.get(drawWorld).pass);
        assertEquals(ParticlePass.WORLD, frame.get(draw3d).pass);
        assertEquals(ParticlePass.OVERLAY, frame.get(drawOverlay).pass);

        List<FakePipeline.Command> pipe = pipeline.commands();
        int passWorld = indexOfPipe(pipe, FakePipeline.Command.Kind.PASS_WORLD);
        int post = indexOfPipe(pipe, FakePipeline.Command.Kind.POST_TINT);
        int passOverlay = indexOfPipe(pipe, FakePipeline.Command.Kind.PASS_OVERLAY);
        assertTrue(passWorld >= 0 && post >= 0 && passOverlay >= 0);
        assertTrue(passWorld < post && post < passOverlay);

        game.worldSparks().stop();
        game.overlaySparks().stop();
        game.worldSmoke().stop();
        game.dispose();

        List<FakeParticles.Command> afterDispose = particles.commands();
        assertTrue(countKind(afterDispose, FakeParticles.Command.Kind.DIE) >= 3);
        assertTrue(countKind(afterDispose, FakeParticles.Command.Kind.DISPOSE) >= 3);
    }

    private static int indexOf(List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind, int from) {
        for (int i = Math.max(0, from); i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfPipe(List<FakePipeline.Command> commands, FakePipeline.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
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
}
