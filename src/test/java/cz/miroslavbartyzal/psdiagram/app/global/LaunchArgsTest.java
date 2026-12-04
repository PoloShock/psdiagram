package cz.miroslavbartyzal.psdiagram.app.global;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LaunchArgsTest
{

    // a Czech user name, a Danish letter, Greek and Chinese: none of them fits every ANSI code page
    private static final String CZECH = "C:\\Users\\Barča Plassová\\Plocha\\Ciferný součet.psdiagram";
    private static final String OTHERS = "D:\\Øre λ 中文\\\"quoted\" & ^%PATH%.psdiagram";

    @After
    public void clearProperty()
    {
        System.clearProperty(LaunchArgs.PROPERTY);
    }

    @Test
    public void roundTripKeepsNonAnsiCharacters()
    {
        List<String> args = Arrays.asList(CZECH, OTHERS, "-updated", "", "with space");
        assertArrayEquals(args.toArray(), LaunchArgs.decode(LaunchArgs.encode(args)));
    }

    @Test
    public void encodedFormIsPlainAscii()
    {
        String encoded = LaunchArgs.encode(Arrays.asList(CZECH, OTHERS));
        assertTrue(encoded, encoded.matches("[A-Za-z0-9_-]+"));
    }

    @Test
    public void sameFormatAsTheLauncherAndTheUpdater()
    {
        // the vector of tools/launcher/test/launcher_test.c and the updater's ArgsCodecTest
        assertEquals("QzpcQmFyxI1hXHNvdcSNZXQucHNkaWFncmFtCi11",
                LaunchArgs.encode(Arrays.asList("C:\\Barča\\součet.psdiagram", "-u")));
    }

    @Test
    public void noArguments()
    {
        assertEquals("", LaunchArgs.encode(Collections.emptyList()));
        assertArrayEquals(new String[0], LaunchArgs.decode(""));
    }

    @Test(expected = IllegalArgumentException.class)
    public void lineBreakIsRejected()
    {
        LaunchArgs.encode(Collections.singletonList("a\nb"));
    }

    @Test
    public void resolvePrefersTheProperty()
    {
        System.setProperty(LaunchArgs.PROPERTY, LaunchArgs.encode(Collections.singletonList(CZECH)));
        // what javaw makes of the same argument on a Western European Windows
        String[] mangled = {"C:\\Users\\Barca Plassová\\Plocha\\Ciferný soucet.psdiagram"};
        assertArrayEquals(new String[]{CZECH}, LaunchArgs.resolve(mangled));
    }

    @Test
    public void resolveWithoutThePropertyKeepsTheArguments()
    {
        String[] args = {"-updated"};
        assertArrayEquals(args, LaunchArgs.resolve(args));
    }

    @Test
    public void resolveWithAnInvalidPropertyKeepsTheArguments()
    {
        System.setProperty(LaunchArgs.PROPERTY, "not base64!");
        String[] args = {"x"};
        assertArrayEquals(args, LaunchArgs.resolve(args));
    }

    @Test
    public void jvmOptionCarriesTheArguments()
    {
        String option = LaunchArgs.jvmOption(CZECH);
        String prefix = "-D" + LaunchArgs.PROPERTY + "=";
        assertTrue(option, option.startsWith(prefix));
        assertArrayEquals(new String[]{CZECH}, LaunchArgs.decode(option.substring(prefix.length())));
    }

}
