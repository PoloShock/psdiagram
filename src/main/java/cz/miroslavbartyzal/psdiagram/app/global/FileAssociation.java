package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The registry commands that open a .psdiagram file on a double-click: through {@value StartCommands#LAUNCHER}, or
 * with javaw when the application runs without the launcher (Windows or an antivirus can block it).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FileAssociation
{

    private static final Pattern LAUNCHER_COMMAND = Pattern.compile(
            "\"([^\"]+\\\\" + Pattern.quote(StartCommands.LAUNCHER) + ")\" \"%1\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern JAVAW_COMMAND = Pattern.compile(
            "\"[^\"]+\\\\javaw\\.exe\" -jar \"([^\"]+)\" \"%1\"", Pattern.CASE_INSENSITIVE);

    private FileAssociation()
    {
        throw new AssertionError();
    }

    /**
     * The command for the program that runs the application now, because that one is known to work: the launcher
     * when Java runs inside it, else javaw.
     *
     * @param process the executable of this process, or null when it isn't known
     * @param launcher PS Diagram.exe next to the jar, or null when there is none
     * @param javaw javaw.exe, or null when there is none
     * @param jar psdiagram.jar, or null when the application doesn't run from a release
     * @return the command, or null when files can't be associated
     */
    public static String command(String process, File launcher, File javaw, File jar)
    {
        boolean inLauncher = process != null && new File(process).getName().equalsIgnoreCase(StartCommands.LAUNCHER);
        if (!inLauncher && process != null && javaw != null && jar != null) {
            return "\"" + javaw.getAbsolutePath() + "\" -jar \"" + jar.getAbsolutePath() + "\" \"%1\"";
        }
        return launcher == null ? null : "\"" + launcher.getAbsolutePath() + "\" \"%1\"";
    }

    /**
     * @param command a command from the registry
     * @param installDir the folder of this PS Diagram
     * @return whether the command starts a PS Diagram that exists in another folder
     */
    public static boolean isAnotherInstallation(String command, File installDir)
    {
        for (Pattern pattern : new Pattern[]{LAUNCHER_COMMAND, JAVAW_COMMAND}) {
            Matcher matcher = pattern.matcher(command);
            if (matcher.matches()) {
                File program = new File(matcher.group(1));
                return program.exists() && !program.getParentFile().equals(installDir);
            }
        }
        return false;
    }

}
