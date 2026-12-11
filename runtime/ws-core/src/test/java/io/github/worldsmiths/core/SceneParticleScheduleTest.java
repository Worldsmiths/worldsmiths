package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.particles.FakeParticles;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Frame-order peer of {@code AnimationScheduleTest}: scene particle binder sync after animation and
 * before particles tick.
 */
class SceneParticleScheduleTest {

    private static final String SCENE_JSON =
            "{\"schemaVersion\":1,\"name\":\"Particles\",\"nodes\":["
                    + "{\"name\":\"sparks\",\"components\":["
                    + "{\"type\":\"Transform2D\",\"x\":1.0,\"y\":2.0,\"rotation\":0.0,\"scaleX\":1.0,\"scaleY\":1.0},"
                    + "{\"type\":\"Emitter2D\",\"texture\":\"textures/spark.png\",\"pass\":\"WORLD\",\"maxParticles\":256,\"emitting\":true,\"visible\":true}"
                    + "],\"children\":[]}"
                    + "]}";

    @Test
    void pathLoadPreloadsEmitterTextureThenRunFrameCreatesAndSetsPositionBeforeUpdate() {
        FakeEngineServices services = new FakeEngineServices();
        services.textures().putTexture("textures/spark.png");
        services.files().putInternal("scenes/particles.json", SCENE_JSON);
        services.scenes().setRegistry(ComponentRegistries.builtins());

        services.scenes().load("scenes/particles.json");

        boolean preloaded = false;
        for (FakeTextures.Command cmd : services.textures().commands()) {
            if (cmd.kind == FakeTextures.Command.Kind.PRELOAD
                    && "textures/spark.png".equals(cmd.path)) {
                preloaded = true;
                break;
            }
        }
        assertTrue(preloaded, "expected PRELOAD for emitter texture key");

        FakeParticles particles = services.particles();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertTrue(
                containsKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D),
                "create-on-bind must succeed for a texture listed at preload: "
                        + particles.commands());
        int setPosIndex = indexOf(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        int updateIndex = indexOf(particles.commands(), FakeParticles.Command.Kind.UPDATE);
        assertTrue(setPosIndex >= 0, "expected SET_POSITION from binder sync: " + particles.commands());
        assertTrue(updateIndex >= 0, "expected UPDATE from particles tick: " + particles.commands());
        assertTrue(
                setPosIndex < updateIndex,
                "SET_POSITION command index "
                        + setPosIndex
                        + " must precede UPDATE "
                        + updateIndex
                        + ": "
                        + particles.commands());
        FakeParticles.Command setPos = particles.commands().get(setPosIndex);
        assertEquals(32f, setPos.x, 1e-5f);
        assertEquals(64f, setPos.y, 1e-5f);
    }

    private static boolean containsKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        return indexOf(commands, kind) >= 0;
    }

    private static int indexOf(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static final class IdleGame implements WorldsmithsGame {
        @Override
        public void create(EngineServices services) {}

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}
    }
}
