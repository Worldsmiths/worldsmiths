package io.github.worldsmiths.gradle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GenerateAndroidManifestTest {

    @Test
    void manifestOmitsInternetPermissionByDefault() {
        String xml = GenerateAndroidManifest.manifestXml("Game", false);
        assertFalse(xml.contains("android.permission.INTERNET"), xml);
    }

    @Test
    void manifestIncludesInternetWhenOptedIn() {
        String xml = GenerateAndroidManifest.manifestXml("Game", true);
        assertTrue(xml.contains("<uses-permission android:name=\"android.permission.INTERNET\" />"), xml);
        assertTrue(xml.contains("android:usesCleartextTraffic=\"true\""), xml);
    }

    @Test
    void manifestOmitsCleartextWhenInternetOff() {
        String xml = GenerateAndroidManifest.manifestXml("Game", false);
        assertFalse(xml.contains("usesCleartextTraffic"), xml);
    }
}