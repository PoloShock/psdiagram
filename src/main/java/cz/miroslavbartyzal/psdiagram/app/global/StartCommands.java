package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.util.Collections;
import java.util.List;

/**
 * The Windows {@code cmd} commands PS Diagram uses to start Java programs: another PS Diagram instance and the
 * updater.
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

    private StartCommands()
    {
        throw new AssertionError();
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
     * @return the command for {@code cmd /s /c}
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
        return command.toString();
    }

}
