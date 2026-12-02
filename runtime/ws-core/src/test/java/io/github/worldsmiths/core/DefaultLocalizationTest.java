package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DefaultLocalizationTest {

    private static final String TABLE =
            "key,en,es\n" + "ui.go,Go,Ir\n" + "hud.title,Demo kit,Kit demo\n";

    @Test
    void defaultLocaleIsEnBeforeLoad() {
        FakeFiles files = new FakeFiles();
        DefaultLocalization loc = new DefaultLocalization(files);
        assertEquals("en", loc.locale());
    }

    @Test
    void loadResolvesTrInTwoLocalesAfterSetLocale() {
        FakeFiles files = new FakeFiles();
        files.putInternal("i18n/strings.csv", TABLE);
        DefaultLocalization loc = new DefaultLocalization(files);
        loc.load("i18n/strings.csv");

        loc.setLocale("en");
        assertEquals("Go", loc.tr("ui.go"));
        assertEquals("Demo kit", loc.tr("hud.title"));
        loc.setLocale("es");
        assertEquals("Ir", loc.tr("ui.go"));
        assertEquals("Kit demo", loc.tr("hud.title"));
    }

    @Test
    void missingKeyReturnsSentinelWithoutThrowing() {
        FakeFiles files = new FakeFiles();
        files.putInternal("i18n/strings.csv", TABLE);
        DefaultLocalization loc = new DefaultLocalization(files);
        loc.load("i18n/strings.csv");

        assertEquals("???demo.missing???", loc.tr("demo.missing"));
    }

    @Test
    void loadMissingPathThrowsWithPathInMessage() {
        FakeFiles files = new FakeFiles();
        DefaultLocalization loc = new DefaultLocalization(files);

        EngineException thrown =
                assertThrows(
                        EngineException.class, () -> loc.load("i18n/missing.csv"));
        assertTrue(thrown.getMessage().contains("i18n/missing.csv"));
    }

    @Test
    void loadBadCsvThrowsWithPathInMessage() {
        FakeFiles files = new FakeFiles();
        files.putInternal("i18n/bad.csv", "not,a,valid,header\n");
        DefaultLocalization loc = new DefaultLocalization(files);

        EngineException thrown =
                assertThrows(EngineException.class, () -> loc.load("i18n/bad.csv"));
        assertTrue(thrown.getMessage().contains("i18n/bad.csv"));
    }

    @Test
    void loadDuplicateKeyThrowsEngineException() {
        FakeFiles files = new FakeFiles();
        files.putInternal("i18n/dup.csv", "key,en\n" + "same.key,First\n" + "same.key,Second\n");
        DefaultLocalization loc = new DefaultLocalization(files);

        EngineException thrown =
                assertThrows(EngineException.class, () -> loc.load("i18n/dup.csv"));
        assertTrue(thrown.getMessage().contains("i18n/dup.csv"));
        assertTrue(thrown.getMessage().contains("duplicate key"));
    }

    @Test
    void secondLoadReplacesPriorTables() {
        FakeFiles files = new FakeFiles();
        files.putInternal("i18n/first.csv", "key,en\n" + "only.first,First\n");
        files.putInternal(
                "i18n/second.csv",
                "key,en\n" + "only.second,Second\n");
        DefaultLocalization loc = new DefaultLocalization(files);
        loc.load("i18n/first.csv");
        assertEquals("First", loc.tr("only.first"));

        loc.load("i18n/second.csv");
        assertEquals("???only.first???", loc.tr("only.first"));
        assertEquals("Second", loc.tr("only.second"));
    }

}