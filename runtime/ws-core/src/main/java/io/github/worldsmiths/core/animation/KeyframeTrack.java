package io.github.worldsmiths.core.animation;

import io.github.worldsmiths.core.EngineException;

/**
 * Thin in-memory float key track: alternating time/value pairs sorted by non-decreasing time.
 * Empty tracks fail closed at create.
 */
public final class KeyframeTrack {
    private final float[] times;
    private final float[] values;

    private KeyframeTrack(float[] times, float[] values) {
        this.times = times;
        this.values = values;
    }

    /** Empty track — play factories fail closed when given this. */
    public static KeyframeTrack empty() {
        return new KeyframeTrack(new float[0], new float[0]);
    }

    /**
     * Build from alternating {@code time, value, time, value, ...}. At least one key required;
     * times must be non-decreasing.
     */
    public static KeyframeTrack floats(float... timeValuePairs) {
        if (timeValuePairs == null || timeValuePairs.length < 2 || (timeValuePairs.length % 2) != 0) {
            throw new EngineException("KeyframeTrack requires alternating time/value pairs");
        }
        int n = timeValuePairs.length / 2;
        float[] times = new float[n];
        float[] values = new float[n];
        for (int i = 0; i < n; i++) {
            times[i] = timeValuePairs[i * 2];
            values[i] = timeValuePairs[i * 2 + 1];
            if (i > 0 && times[i] < times[i - 1]) {
                throw new EngineException("KeyframeTrack times must be non-decreasing");
            }
        }
        return new KeyframeTrack(times, values);
    }

    public int size() {
        return times.length;
    }

    public boolean isEmpty() {
        return times.length == 0;
    }

    public float timeAt(int index) {
        return times[index];
    }

    public float valueAt(int index) {
        return values[index];
    }

    /** Sample the track at {@code t} with step hold before first / after last and lerp between. */
    public float sample(float t) {
        if (times.length == 1) {
            return values[0];
        }
        if (t <= times[0]) {
            return values[0];
        }
        int last = times.length - 1;
        if (t >= times[last]) {
            return values[last];
        }
        for (int i = 0; i < last; i++) {
            if (t <= times[i + 1]) {
                float t0 = times[i];
                float t1 = times[i + 1];
                float span = t1 - t0;
                float u = span <= 0f ? 0f : (t - t0) / span;
                return values[i] + (values[i + 1] - values[i]) * u;
            }
        }
        return values[last];
    }

    public float endTime() {
        if (times.length == 0) {
            return 0f;
        }
        return times[times.length - 1];
    }
}
