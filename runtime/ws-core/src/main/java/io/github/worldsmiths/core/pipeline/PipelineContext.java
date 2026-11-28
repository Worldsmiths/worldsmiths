package io.github.worldsmiths.core.pipeline;

/** Per-frame context passed to {@link PipelineHook#invoke}. */
public interface PipelineContext {
    float delta();
}
