package cz.miroslavbartyzal.psdiagram.app.global;

import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Resolution;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Source;
import java.util.Locale;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * How {@link UiLanguage#resolve} picks the UI language: the property, then the user's setting, then the system
 * language.
 */
public class UiLanguageTest
{

    private static final Locale CZECH_SYSTEM = Locale.forLanguageTag("cs-CZ");
    private static final Locale SLOVAK_SYSTEM = Locale.forLanguageTag("sk-SK");
    private static final Locale GERMAN_SYSTEM = Locale.forLanguageTag("de-DE");

    private static void assertResolution(Language language, Source source, boolean askAtStart, Resolution actual)
    {
        assertEquals(language, actual.language);
        assertEquals(source, actual.source);
        assertEquals(askAtStart, actual.askAtStart);
    }

    @Test
    public void czechSystemGivesCzech()
    {
        assertResolution(Language.CZECH, Source.SYSTEM, false, UiLanguage.resolve(null, null, CZECH_SYSTEM));
    }

    @Test
    public void slovakSystemGivesCzechAndAsksAtStart()
    {
        assertResolution(Language.CZECH, Source.SYSTEM, true, UiLanguage.resolve(null, null, SLOVAK_SYSTEM));
    }

    @Test
    public void otherSystemsGiveEnglish()
    {
        assertResolution(Language.ENGLISH, Source.SYSTEM, false, UiLanguage.resolve(null, null, GERMAN_SYSTEM));
        assertResolution(Language.ENGLISH, Source.SYSTEM, false, UiLanguage.resolve(null, null, Locale.US));
        assertResolution(Language.ENGLISH, Source.SYSTEM, false, UiLanguage.resolve(null, null, null));
    }

    @Test
    public void settingBeatsTheSystem()
    {
        assertResolution(Language.ENGLISH, Source.SETTING, false, UiLanguage.resolve(null, "en", CZECH_SYSTEM));
        assertResolution(Language.CZECH, Source.SETTING, false, UiLanguage.resolve(null, "cs", GERMAN_SYSTEM));
    }

    @Test
    public void settingOnSlovakSystemDoesNotAsk()
    {
        assertResolution(Language.ENGLISH, Source.SETTING, false, UiLanguage.resolve(null, "en", SLOVAK_SYSTEM));
        assertResolution(Language.CZECH, Source.SETTING, false, UiLanguage.resolve(null, "cs", SLOVAK_SYSTEM));
    }

    @Test
    public void propertyBeatsSettingAndSystem()
    {
        assertResolution(Language.CZECH, Source.PROPERTY, false, UiLanguage.resolve("cs", "en", GERMAN_SYSTEM));
        assertResolution(Language.ENGLISH, Source.PROPERTY, false, UiLanguage.resolve("en", "cs", SLOVAK_SYSTEM));
    }

    @Test
    public void unknownValuesAreIgnored()
    {
        assertResolution(Language.ENGLISH, Source.SETTING, false, UiLanguage.resolve("de", "en", CZECH_SYSTEM));
        assertResolution(Language.CZECH, Source.SYSTEM, false, UiLanguage.resolve("", "sk", CZECH_SYSTEM));
    }

    @Test
    public void codesAreReadLeniently()
    {
        assertEquals(Language.ENGLISH, Language.fromCode(" EN "));
        assertEquals(Language.CZECH, Language.fromCode("cs"));
        assertNull(Language.fromCode("cz"));
        assertNull(Language.fromCode(null));
    }

    @Test
    public void everyLanguageRoundTripsItsCode()
    {
        for (Language language : Language.values()) {
            assertEquals(language, Language.fromCode(language.code()));
            assertEquals(language.code(), language.locale().getLanguage());
            assertFalse(language.nativeName().isEmpty());
        }
        assertTrue(UiLanguage.resolve(null, null, SLOVAK_SYSTEM).toString().contains("asking at start"));
    }

}
