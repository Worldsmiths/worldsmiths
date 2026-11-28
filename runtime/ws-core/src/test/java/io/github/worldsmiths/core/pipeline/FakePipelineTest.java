package io.github.worldsmiths.core.pipeline;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import org.junit.jupiter.api.Test;

class FakePipelineTest {

    @Test
    void pipelineReturnsNonNullStableIdentity() {
        FakeEngineServices services = new FakeEngineServices();

        Pipeline first = services.pipeline();
        Pipeline second = services.pipeline();

        assertNotNull(first);
        assertSame(first, second);
        assertTrue(first instanceof FakePipeline);
    }
}
