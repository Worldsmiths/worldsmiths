package io.github.worldsmiths.gradle;

import org.gradle.api.provider.Property;

/** The {@code targets.android {}} block in {@code settings.gradle.kts}. */
public abstract class AndroidTargetExtension {

    public abstract Property<String> getTitle();

    public abstract Property<Integer> getWidth();

    public abstract Property<Integer> getHeight();

    /**
     * When true, generated manifests include {@code INTERNET}. Debug LAN over cleartext {@code
     * ws://} on targetSdk 36+ requires a network security config (documented in net sample README,
     * T4).
     */
    public abstract Property<Boolean> getInternet();

    /** When true, portrait is allowed (default). Pair with {@link #getOrientationLandscape()} for lock. */
    public abstract Property<Boolean> getOrientationPortrait();

    /** When false while portrait is true, generated manifest locks {@code screenOrientation=portrait}. */
    public abstract Property<Boolean> getOrientationLandscape();
}
