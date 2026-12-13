package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class LauncherProcessTest
{

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void runsInTheLaunchersFolderWithTheArguments()
    {
        File launcher = new File(folder.getRoot(), StartCommands.LAUNCHER);
        ProcessBuilder process = StartCommands.launcherProcess(launcher,
                Collections.singletonList("C:\\Barča\\my diagram.psdiagram"));
        assertEquals(folder.getRoot().getAbsoluteFile(), process.directory());
        assertEquals(Arrays.asList(launcher.getAbsolutePath(), "C:\\Barča\\my diagram.psdiagram"), process.command());
    }

    @Test
    public void aLauncherThatCanNotRunIsReported() throws IOException
    {
        File launcher = folder.newFile(StartCommands.LAUNCHER);
        Files.write(launcher.toPath(), new byte[]{1, 2, 3});
        assertFalse(StartCommands.tryStart(StartCommands.launcherProcess(launcher, Collections.emptyList())));
    }

}