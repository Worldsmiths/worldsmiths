package io.github.worldsmiths.core.pipeline;

/** Author callback invoked at a {@link PipelineStage}. */
@FunctionalInterface
public interface PipelineHook {
    void invoke(PipelineContext context);
}
