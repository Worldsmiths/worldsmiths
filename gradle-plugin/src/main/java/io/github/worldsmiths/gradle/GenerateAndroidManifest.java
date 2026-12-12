package io.github.worldsmiths.gradle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;

/** Writes the Android Manifest for the generated {@code :android} module. */
@CacheableTask
public abstract class GenerateAndroidManifest extends DefaultTask {

    static final String LAUNCHER_ACTIVITY = "io.github.worldsmiths.generated.android.AndroidLauncher";

    @Input
    public abstract Property<String> getTitle();

    /** When true, emit {@code android.permission.INTERNET} (LAN samples opt in via settings DSL). */
    @Input
    public abstract Property<Boolean> getInternetPermission();

    @Input
    public abstract Property<Boolean> getOrientationPortrait();

    @Input
    public abstract Property<Boolean> getOrientationLandscape();

    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    static String manifestXml(
            String title,
            boolean internetPermission,
            boolean orientationPortrait,
            boolean orientationLandscape) {
        String escapedTitle = JavaStringEscapes.escapeXml(title);
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        xml.append("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n");
        if (internetPermission) {
            xml.append("    <uses-permission android:name=\"android.permission.INTERNET\" />\n");
        }
        xml.append("    <application\n");
        xml.append("        android:label=\"").append(escapedTitle).append("\"\n");
        // Debug LAN samples use cleartext ws://; required on modern targetSdk when INTERNET is opted in.
        if (internetPermission) {
            xml.append("        android:usesCleartextTraffic=\"true\"\n");
        }
        xml.append("        android:theme=\"@android:style/Theme.NoTitleBar.Fullscreen\">\n");
        xml.append("        <activity\n");
        xml.append("            android:name=\"").append(LAUNCHER_ACTIVITY).append("\"\n");
        xml.append("            android:exported=\"true\"\n");
        xml.append(
                "            android:configChanges=\"keyboard|keyboardHidden|navigation|orientation|screenSize|screenLayout\"");
        String screenOrientation = screenOrientationLock(orientationPortrait, orientationLandscape);
        if (screenOrientation != null) {
            xml.append("\n");
            xml.append("            android:screenOrientation=\"").append(screenOrientation).append("\"");
        }
        xml.append(">\n");
        xml.append("            <intent-filter>\n");
        xml.append("                <action android:name=\"android.intent.action.MAIN\" />\n");
        xml.append("                <category android:name=\"android.intent.category.LAUNCHER\" />\n");
        xml.append("            </intent-filter>\n");
        xml.append("        </activity>\n");
        xml.append("    </application>\n");
        xml.append("</manifest>\n");
        return xml.toString();
    }

    static String screenOrientationLock(boolean orientationPortrait, boolean orientationLandscape) {
        if (orientationPortrait && !orientationLandscape) {
            return "portrait";
        }
        if (!orientationPortrait && orientationLandscape) {
            return "landscape";
        }
        return null;
    }

    @TaskAction
    public void generate() {
        boolean internet = Boolean.TRUE.equals(getInternetPermission().getOrNull());
        boolean portrait = Boolean.TRUE.equals(getOrientationPortrait().getOrNull());
        boolean landscape = Boolean.TRUE.equals(getOrientationLandscape().getOrNull());
        String xml = manifestXml(getTitle().get(), internet, portrait, landscape);
        Path out = getOutputFile().get().getAsFile().toPath();
        try {
            Files.createDirectories(out.getParent());
            Files.write(out, xml.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
