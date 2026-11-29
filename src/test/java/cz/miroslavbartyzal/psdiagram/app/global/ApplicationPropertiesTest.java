package cz.miroslavbartyzal.psdiagram.app.global;

import java.util.ResourceBundle;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guards the Maven resource filtering of {@code application.properties}: SettingsHolder reads the server URL,
 * version and build profile from it. With maven-resources-plugin 3.4.0 an unfiltered second copy overwrote the
 * filtered one, so the app got the literal {@code ${psdiagram.web.url}}.
 */
public class ApplicationPropertiesTest
{

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("application");

    @Test
    public void mavenPropertiesAreFiltered()
    {
        // buildInfo is filled by buildnumber-maven-plugin, which runs only in the release profile
        for (String key : new String[]{"version", "buildProfile", "psdiagramWebUrl"}) {
            String value = BUNDLE.getString(key);
            assertFalse(key + " is not filtered: " + value, value.contains("${"));
        }
    }

    @Test
    public void serverUrlIsPlainHttp()
    {
        String url = BUNDLE.getString("psdiagramWebUrl");
        assertTrue("psdiagramWebUrl must be plain http (old clients can't follow redirects): " + url,
                url.startsWith("http://"));
    }

}
