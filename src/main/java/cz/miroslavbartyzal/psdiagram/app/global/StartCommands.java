package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Windows {@code cmd} commands PS Diagram uses to start Java programs: another PS Diagram instance (through
 * {@value #LAUNCHER} when it is next to the jar, else javaw) and the updater.
 * <p>
 * {@code javaw.exe} reads its command line in the ANSI code page (see {@link LaunchArgs}), so the jar path is
 * not passed on it: {@code start /d} sets the working directory and the jar is named relative to it. The
 * arguments are passed both plainly and encoded; the program uses the encoded form.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class StartCommands
{

    /**
     * The updater's argument naming the PS Diagram folder.
     */
    public static final String PSDIR = "-psdir";
    /**
     * The updater's argument naming the PS Diagram folder, encoded by {@link LaunchArgs#encode(List)}.
     */
    public static final String PSDIR64 = "-psdir64";
    /**
     * The updater's argument with the UI language ({@code cs} or {@code en}), so the updater speaks it too.
     */
    public static final String LANG = "-lang";

    private StartCommands()
    {
        throw new AssertionError();
    }

    /**
     * The file name of the Windows launcher, which release builds ship next to psdiagram.jar.
     */
    public static final String LAUNCHER = "PS Diagram.exe";

    /**
     * @param jar psdiagram.jar
     * @param windows whether this is Windows
     * @return the launcher next to the jar, or null when there is none (development runs, other systems)
     */
    public static File launcherOf(File jar, boolean windows)
    {
        if (!windows || jar == null || jar.getParentFile() == null) {
            return null;
        }
        File launcher = new File(jar.getParentFile(), LAUNCHER);
        return launcher.isFile() ? launcher : null;
    }

    /**
     * Another instance through the launcher, which runs Java in its own process with UTF-8 as the ANSI code page
     * (Windows 10 1903 and newer), so the new instance has the same code page as one started by the user. The
     * launcher gets its arguments as UTF-16 and encodes them for Java itself.
     *
     * @param windowTitle title for {@code start}
     * @param launcher PS Diagram.exe; {@code start /d} sets its folder as the working directory, where the
     * launcher looks for psdiagram.jar first
     * @param args arguments for the new instance
     * @return the command for {@code cmd /s /c}
     */
    public static String anotherInstanceThroughLauncher(String windowTitle, File launcher, List<String> args)
    {
        StringBuilder command = new StringBuilder("start \"").append(windowTitle).append("\" /d \"")
                .append(launcher.getParentFile().getAbsolutePath()).append("\" \"")
                .append(launcher.getAbsolutePath()).append("\"");
        for (String arg : args) {
            command.append(" \"").append(arg).append("\"");
        }
        return command.toString();
    }

    /**
     * Another instance through the launcher, as a direct child process. Unlike {@code cmd}'s {@code start}, starting
     * it throws an exception when Windows or an antivirus doesn't let the launcher run, so the caller can use javaw
     * instead.
     *
     * @param launcher PS Diagram.exe
     * @param args arguments for the new instance
     * @return the process to start, in the launcher's folder and with its output discarded
     */
    public static ProcessBuilder launcherProcess(File launcher, List<String> args)
    {
        List<String> command = new ArrayList<>();
        command.add(launcher.getAbsolutePath());
        command.addAll(args);
        return new ProcessBuilder(command)
                .directory(launcher.getAbsoluteFile().getParentFile())
                .redirectInput(new File(File.separatorChar == '\\' ? "NUL" : "/dev/null"))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD);
    }

    /**
     * @param process the process to start
     * @return whether it started
     */
    public static boolean tryStart(ProcessBuilder process)
    {
        try {
            process.start();
            return true;
        } catch (IOException ex) {
            MyExceptionHandler.handle(ex);
            return false;
        }
    }

    /**
     * @param windowTitle title for {@code start}
     * @param jar psdiagram.jar
     * @param javaw javaw.exe, or null to start the jar through its file association; that start can't carry
     * {@link LaunchArgs#PROPERTY}, so the new instance gets the arguments in the ANSI code page only
     * @param args arguments for the new instance
     * @return the command for {@code cmd /s /c}
     */
    public static String anotherInstance(String windowTitle, File jar, File javaw, List<String> args)
    {
        StringBuilder command = new StringBuilder("start \"").append(windowTitle).append("\" /d \"")
                .append(jar.getParentFile().getAbsolutePath()).append("\"");
        if (javaw == null) {
            command.append(" \"").append(jar.getAbsolutePath()).append("\"");
        } else {
            command.append(" \"").append(javaw.getAbsolutePath()).append("\"");
            command.append(" ").append(LaunchArgs.jvmOption(args));
            command.append(" -jar \"").append(jar.getName()).append("\"");
        }
        for (String arg : args) {
            command.append(" \"").append(arg).append("\"");
        }
        return command.toString();
    }

    /**
     * @param updaterJar the updater's jar
     * @param javaw javaw.exe, or null to start the jar through its file association
     * @param psDir the PS Diagram folder to update
     * @return the command for {@code cmd /s /c}, with the UI language ({@value #LANG})
     */
    public static String updater(File updaterJar, File javaw, File psDir)
    {
        StringBuilder command = new StringBuilder("start \"updater\" /d \"")
                .append(updaterJar.getParentFile().getAbsolutePath()).append("\"");
        if (javaw == null) {
            command.append(" \"").append(updaterJar.getAbsolutePath()).append("\"");
        } else {
            command.append(" \"").append(javaw.getAbsolutePath()).append("\"");
            command.append(" -jar \"").append(updaterJar.getName()).append("\"");
        }
        command.append(" ").append(PSDIR).append(" \"").append(psDir.getAbsolutePath()).append("\"");
        command.append(" ").append(PSDIR64).append(" ")
                .append(LaunchArgs.encode(Collections.singletonList(psDir.getAbsolutePath())));
        command.append(" ").append(LANG).append(" ").append(UiLanguage.current().code());
        return command.toString();
    }

}
