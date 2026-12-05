package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/**
 * The English and Czech text bundles have the same keys, the same arguments, and every text is a valid
 * {@link MessageFormat} pattern, as {@link I18n} uses them.
 */
public class I18nBundlesTest
{

    private static final String ENGLISH = "/i18n/messages.properties";
    private static final String CZECH = "/i18n/messages_cs.properties";
    /** a lone apostrophe, which MessageFormat would swallow (a literal one is written '') */
    private static final Pattern LONE_APOSTROPHE = Pattern.compile("(?<!')'(?!')");

    @Test
    public void bothLanguagesHaveTheSameKeys()
    {
        Properties english = load(ENGLISH);
        Properties czech = load(CZECH);
        assertFalse("The English bundle is empty.", english.isEmpty());

        TreeSet<String> missingInCzech = new TreeSet<>(english.stringPropertyNames());
        missingInCzech.removeAll(czech.stringPropertyNames());
        TreeSet<String> missingInEnglish = new TreeSet<>(czech.stringPropertyNames());
        missingInEnglish.removeAll(english.stringPropertyNames());
        assertEquals("Keys missing in " + CZECH, new TreeSet<String>(), missingInCzech);
        assertEquals("Keys missing in " + ENGLISH, new TreeSet<String>(), missingInEnglish);
    }

    @Test
    public void bothLanguagesHaveTheSameArguments()
    {
        Properties english = load(ENGLISH);
        Properties czech = load(CZECH);
        for (String key : english.stringPropertyNames()) {
            if (czech.containsKey(key)) {
                assertEquals("The number of arguments of " + key,
                        argumentCount(ENGLISH, key, english.getProperty(key)),
                        argumentCount(CZECH, key, czech.getProperty(key)));
            }
        }
    }

    @Test
    public void everyTextIsAValidPattern()
    {
        for (String bundle : new String[]{ENGLISH, CZECH}) {
            Properties texts = load(bundle);
            for (String key : texts.stringPropertyNames()) {
                String text = texts.getProperty(key);
                argumentCount(bundle, key, text);
                assertFalse(bundle + " " + key + ": a literal apostrophe must be written '' (MessageFormat): " + text,
                        LONE_APOSTROPHE.matcher(text).find());
            }
        }
    }

    private static int argumentCount(String bundle, String key, String text)
    {
        try {
            return new MessageFormat(text).getFormatsByArgumentIndex().length;
        } catch (IllegalArgumentException ex) {
            fail(bundle + " " + key + " is not a valid MessageFormat pattern: " + ex.getMessage());
            return -1;
        }
    }

    private static Properties load(String resource)
    {
        Properties texts = new Properties();
        try (InputStream in = I18nBundlesTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing " + resource, in);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                texts.load(reader);
            }
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
        return texts;
    }

}
