package io.github.worldsmiths.core.pipeline;

/** Ordered slot for a registered {@link PipelineHook}. */
public enum PipelineStage {
    /** After stock post (or after world when post is disabled); overlay-safe work. */
    AFTER_POST
}
