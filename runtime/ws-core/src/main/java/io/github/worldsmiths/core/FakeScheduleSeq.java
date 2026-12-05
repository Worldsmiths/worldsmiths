package io.github.worldsmiths.core;

/**
 * Monotonic index shared by Fake physics STEP, Fake animation TICK, and Fake particle UPDATE
 * recordings so one-frame schedule order can be asserted across facades.
 */
public final class FakeScheduleSeq {
    private int next;

    public int next() {
        return next++;
    }
}
