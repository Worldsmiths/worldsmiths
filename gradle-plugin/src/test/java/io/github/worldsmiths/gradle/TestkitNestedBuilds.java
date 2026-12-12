package io.github.worldsmiths.gradle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.UnexpectedBuildFailure;

/**
 * Helpers for Gradle TestKit builds that {@code includeBuild} the live engine tree.
 *
 * <p>On GitHub Actions, {@code gradle/actions/setup-gradle} exports {@code GRADLE_USER_HOME} and
 * {@code DEVELOCITY_INJECTION_*} variables for the Job step. TestKit forks nested Gradle builds with
 * the same environment unless {@link GradleRunner#withEnvironment(Map)} is used. Nested builds then
 * load the Job's init scripts and share caches with the outer {@code ./gradlew build} while also
 * composite-including the same checkout — which fails consistently on Linux for compile/package tasks.
 */
public final class TestkitNestedBuilds {

    private TestkitNestedBuilds() {}

    static Map<String, String> environmentForNestedBuild(Path gradleUserHome) {
        try {
            Files.createDirectories(gradleUserHome);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, String> env = new HashMap<>(System.getenv());
        env.put("GRADLE_USER_HOME", gradleUserHome.toAbsolutePath().normalize().toString());
        env.keySet().removeIf(TestkitNestedBuilds::isGradleActionsInjectionVar);
        return env;
    }

    private static boolean isGradleActionsInjectionVar(String key) {
        return key.startsWith("DEVELOCITY_INJECTION_")
                || key.equals("GRADLE_ACTION_ID")
                || key.equals("GRADLE_BUILD_ACTION_SETUP_COMPLETED");
    }

    static BuildResult runBuild(GradleRunner runner) {
        try {
            return runner.build();
        } catch (UnexpectedBuildFailure e) {
            throw withNestedOutput(e);
        }
    }

    private static AssertionError withNestedOutput(UnexpectedBuildFailure e) {
        BuildResult result = e.getBuildResult();
        String output = result != null ? result.getOutput() : "(no BuildResult on UnexpectedBuildFailure)";
        return new AssertionError(
                "Nested Gradle build failed unexpectedly.\n---- nested output ----\n" + output,
                e);
    }
}