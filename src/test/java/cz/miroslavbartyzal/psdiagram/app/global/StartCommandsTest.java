package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StartCommandsTest
{

    private static final File APP_DIR = new File("C:\\Users\\Barča Plassová\\Plocha\\PSDiagram");
    private static final File JAR = new File(APP_DIR, "psdiagram.jar");
    private static final File JAVAW = new File(APP_DIR, "jre\\bin\\javaw.exe");
    private static final String FLOWCHART = "C:\\Users\\Barča Plassová\\Dokumenty\\součet λ.psdiagram";
    // parent + name, so the test also runs where '\' is no separator (CI on Linux)
    private static final File UPDATER_JAR = new File(
            new File("C:\\Users\\Barča Plassová\\AppData\\Local\\Temp\\psdupdate"), "updater.jar");

    /**
     * The part of the command after the program to start: what javaw itself reads in the ANSI code page.
     */
    private static String javawPart(String command, File javaw)
    {
        String program = "\"" + javaw.getAbsolutePath() + "\"";
        int index = command.indexOf(program);
        assertTrue(command, index >= 0);
        return command.substring(index + program.length());
    }

    private static String encodedOption(String command, String option)
    {
        Matcher m = Pattern.compile(Pattern.quote(option) + "([A-Za-z0-9_-]*)").matcher(command);
        assertTrue(command, m.find());
        return m.group(1);
    }

    @Test
    public void anotherInstanceNamesTheJarRelativeToTheWorkingDirectory()
    {
        String command = StartCommands.anotherInstance("PS Diagram", JAR, JAVAW, Collections.emptyList());
        assertTrue(command, command.startsWith("start \"PS Diagram\" /d \"" + APP_DIR.getAbsolutePath() + "\" "));
        String javaw = javawPart(command, JAVAW);
        assertTrue(javaw, javaw.contains(" -jar \"psdiagram.jar\""));
        assertFalse("the jar path must not reach javaw: " + javaw, javaw.contains("Barča"));
    }

    @Test
    public void anotherInstancePassesNonAnsiArgumentsEncoded()
    {
        String command = StartCommands.anotherInstance("PS Diagram", JAR, JAVAW,
                Collections.singletonList(FLOWCHART));
        String javaw = javawPart(command, JAVAW);
        String encoded = encodedOption(javaw, "-D" + LaunchArgs.PROPERTY + "=");
        assertArrayEquals(new String[]{FLOWCHART}, LaunchArgs.decode(encoded));
        assertTrue("the JVM option comes before -jar: " + javaw,
                javaw.indexOf("-D" + LaunchArgs.PROPERTY) < javaw.indexOf("-jar"));
        assertTrue(javaw, javaw.endsWith(" \"" + FLOWCHART + "\""));
        assertFalse("no doubled quotes: " + javaw, javaw.contains("\"\""));
    }

    @Test
    public void anotherInstanceWithoutJavawStartsTheJarThroughItsAssociation()
    {
        String command = StartCommands.anotherInstance("PS Diagram", JAR, null,
                Collections.singletonList(FLOWCHART));
        assertEquals("start \"PS Diagram\" /d \"" + APP_DIR.getAbsolutePath() + "\" \"" + JAR.getAbsolutePath()
                + "\" \"" + FLOWCHART + "\"", command);
    }

    @Test
    public void updaterGetsAPlainAndAnEncodedPsdir()
    {
        String command = StartCommands.updater(UPDATER_JAR, JAVAW, APP_DIR);
        assertTrue(command, command.startsWith(
                "start \"updater\" /d \"" + UPDATER_JAR.getParentFile().getAbsolutePath() + "\" "));
        String javaw = javawPart(command, JAVAW);
        assertTrue(javaw, javaw.startsWith(" -jar \"updater.jar\""));
        assertTrue(javaw, javaw.contains(" " + StartCommands.PSDIR + " \"" + APP_DIR.getAbsolutePath() + "\""));
        String encoded = encodedOption(javaw, StartCommands.PSDIR64 + " ");
        assertArrayEquals(new String[]{APP_DIR.getAbsolutePath()}, LaunchArgs.decode(encoded));
    }

    @Test
    public void updaterGetsTheUiLanguage()
    {
        // the tests run with psdiagram.lang=cs (pom.xml)
        assertEquals(UiLanguage.Language.CZECH, UiLanguage.current());
        String command = StartCommands.updater(UPDATER_JAR, JAVAW, APP_DIR);
        assertTrue(command, command.endsWith(" " + StartCommands.LANG + " cs"));
    }

    @Test
    public void updaterWithoutJavawStillGetsTheEncodedPsdir()
    {
        String command = StartCommands.updater(UPDATER_JAR, null, APP_DIR);
        assertTrue(command, command.contains(" \"" + UPDATER_JAR.getAbsolutePath() + "\" "));
        String encoded = encodedOption(command, StartCommands.PSDIR64 + " ");
        assertEquals(Arrays.asList(APP_DIR.getAbsolutePath()), Arrays.asList(LaunchArgs.decode(encoded)));
    }

    @Test
    public void anotherInstanceThroughLauncherStartsTheExeInItsFolder()
    {
        File launcher = new File(APP_DIR, StartCommands.LAUNCHER);
        String command = StartCommands.anotherInstanceThroughLauncher("PS Diagram", launcher,
                Collections.singletonList(FLOWCHART));
        assertEquals("start \"PS Diagram\" /d \"" + APP_DIR.getAbsolutePath() + "\" \"" + launcher.getAbsolutePath()
                + "\" \"" + FLOWCHART + "\"", command);
    }

    @Test
    public void anotherInstanceThroughLauncherWithoutArguments()
    {
        File launcher = new File(APP_DIR, StartCommands.LAUNCHER);
        assertEquals("start \"PS Diagram\" /d \"" + APP_DIR.getAbsolutePath() + "\" \"" + launcher.getAbsolutePath()
                + "\"", StartCommands.anotherInstanceThroughLauncher("PS Diagram", launcher, Collections.emptyList()));
    }

    @Test
    public void launcherOfFindsTheExeNextToTheJarOnWindowsOnly() throws java.io.IOException
    {
        File dir = java.nio.file.Files.createTempDirectory("psd-launcher").toFile();
        File jar = new File(dir, "psdiagram.jar");
        File exe = new File(dir, StartCommands.LAUNCHER);
        try {
            assertEquals(null, StartCommands.launcherOf(jar, true)); // no exe (development runs)
            assertTrue(exe.createNewFile());
            assertEquals(exe, StartCommands.launcherOf(jar, true));
            assertEquals(null, StartCommands.launcherOf(jar, false));
            assertEquals(null, StartCommands.launcherOf(null, true));
        } finally {
            exe.delete();
            dir.delete();
        }
    }

}
