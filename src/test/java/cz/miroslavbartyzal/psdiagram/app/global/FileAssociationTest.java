package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

public class FileAssociationTest
{

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();
    private File mine;
    private File other;

    @Before
    public void onWindows() throws IOException
    {
        assumeTrue(File.separatorChar == '\\');
        mine = install("PS Diagram");
        other = install("PS Diagram 2");
    }

    @Test
    public void theProgramRunningTheApplicationIsUsed()
    {
        assertEquals(launcherCommand(mine), command(launcher(mine).getPath(), launcher(mine)));
        assertEquals(javawCommand(mine), command(javaw(mine).getPath(), launcher(mine))); // the launcher is blocked
        assertEquals(javawCommand(mine), command(javaw(mine).getPath(), null)); // the launcher is missing
    }

    @Test
    public void withoutAReleaseOnlyTheLauncherIsUsed()
    {
        String process = "C:\\jdk\\bin\\java.exe";
        assertNull(FileAssociation.command(process, null, javaw(mine), null));
        assertEquals(launcherCommand(mine), FileAssociation.command(process, launcher(mine), javaw(mine), null));
        assertEquals(launcherCommand(mine), FileAssociation.command(null, launcher(mine), javaw(mine), jar(mine)));
    }

    @Test
    public void bothCommandsOfThisInstallationAreItsOwn()
    {
        assertFalse(FileAssociation.isAnotherInstallation(launcherCommand(mine), mine));
        assertFalse(FileAssociation.isAnotherInstallation(javawCommand(mine), mine));
    }

    @Test
    public void bothCommandsOfAnotherInstallationAreRecognized()
    {
        assertTrue(FileAssociation.isAnotherInstallation(launcherCommand(other), mine));
        assertTrue(FileAssociation.isAnotherInstallation(javawCommand(other), mine));
    }

    @Test
    public void aDeletedInstallationDoesNotCount()
    {
        assertTrue(launcher(other).delete());
        assertTrue(jar(other).delete());
        assertFalse(FileAssociation.isAnotherInstallation(launcherCommand(other), mine));
        assertFalse(FileAssociation.isAnotherInstallation(javawCommand(other), mine));
        assertFalse(FileAssociation.isAnotherInstallation("", mine));
    }

    private String command(String process, File launcher)
    {
        return FileAssociation.command(process, launcher, javaw(mine), jar(mine));
    }

    private File install(String name) throws IOException
    {
        File dir = folder.newFolder(name);
        assertTrue(launcher(dir).createNewFile());
        assertTrue(jar(dir).createNewFile());
        return dir;
    }

    private static File launcher(File dir)
    {
        return new File(dir, "PS Diagram.exe");
    }

    private static File javaw(File dir)
    {
        return new File(dir, "jre\\bin\\javaw.exe");
    }

    private static File jar(File dir)
    {
        return new File(dir, "psdiagram.jar");
    }

    private static String launcherCommand(File dir)
    {
        return "\"" + dir + "\\PS Diagram.exe\" \"%1\"";
    }

    private static String javawCommand(File dir)
    {
        return "\"" + dir + "\\jre\\bin\\javaw.exe\" -jar \"" + dir + "\\psdiagram.jar\" \"%1\"";
    }

}
