package cz.miroslavbartyzal.psdiagram.app.global;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import java.io.File;
import org.junit.Test;

public class LauncherStatusTest
{

    private static final String EXE = new File("PS Diagram", "PS Diagram.exe").getPath();
    private static final String JAVAW = new File("jre", "javaw.exe").getPath();

    @Test
    public void aWorkingLauncherHasNoStatus()
    {
        assertNull(LauncherStatus.of(EXE, true, null));
        assertNull(LauncherStatus.of(EXE, true, LauncherStatus.BLOCKED)); // it runs, so it isn't blocked
        assertNull(LauncherStatus.of(null, true, null));
    }

    @Test
    public void theLauncherOfThePreviousVersionIsReported()
    {
        assertEquals("kept", LauncherStatus.of(EXE, true, LauncherStatus.KEPT));
    }

    @Test
    public void javawTellsWhyTheLauncherDoesntRun()
    {
        assertEquals("blocked", LauncherStatus.of(JAVAW, true, LauncherStatus.BLOCKED));
        assertEquals("missing", LauncherStatus.of(JAVAW, false, null));
        assertEquals("missing", LauncherStatus.of(JAVAW, false, LauncherStatus.BLOCKED));
        assertEquals("unused", LauncherStatus.of(JAVAW, true, null));
        assertEquals("unused", LauncherStatus.of(JAVAW, true, "something else"));
    }

    @Test
    public void theStatusIsPassedInTheEnvironmentAndNotInherited()
    {
        ProcessBuilder process = new ProcessBuilder("x");
        LauncherStatus.pass(process, LauncherStatus.BLOCKED);
        assertEquals("blocked", process.environment().get("PSDIAGRAM_EXE"));
        LauncherStatus.pass(process, null);
        assertFalse(process.environment().containsKey("PSDIAGRAM_EXE"));
    }

}
