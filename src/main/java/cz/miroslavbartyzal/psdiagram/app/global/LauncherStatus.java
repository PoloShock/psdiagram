package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;

/**
 * Whether {@value StartCommands#LAUNCHER} works on this computer, for the launch ping (Windows or an antivirus can
 * block it, and PS Diagram then runs with javaw).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class LauncherStatus
{

    /**
     * The environment variable in which the program that starts PS Diagram (the updater, another instance) passes
     * what happened to the launcher: {@link #BLOCKED} or {@link #KEPT}. The updater uses the same name and values.
     */
    public static final String ENV = "PSDIAGRAM_EXE";
    /**
     * Windows refused to start the launcher.
     */
    public static final String BLOCKED = "blocked";
    /**
     * The update couldn't replace the launcher, so the one of the previous version runs.
     */
    public static final String KEPT = "kept";
    /**
     * There is no launcher next to the jar.
     */
    public static final String MISSING = "missing";
    /**
     * The launcher is there, but PS Diagram was started without it (for example with PS Diagram.cmd).
     */
    public static final String UNUSED = "unused";

    private LauncherStatus()
    {
        throw new AssertionError();
    }

    /**
     * @return the status of this run, or null when the launcher works or isn't expected (other systems, development
     * builds)
     */
    public static String current()
    {
        if (!GlobalFunctions.isWindows() || SettingsHolder.IS_DEVELOPMENT_BUILD) {
            return null;
        }
        return of(ProcessHandle.current().info().command().orElse(null),
                StartCommands.launcherOf(SettingsHolder.MY_FILE, true) != null, System.getenv(ENV));
    }

    /**
     * @param process the executable of this process, or null when it isn't known
     * @param launcherExists whether the launcher is next to the jar
     * @param passed the value of {@link #ENV}, or null
     * @return the status, or null when the launcher works or the process isn't known
     */
    static String of(String process, boolean launcherExists, String passed)
    {
        if (process == null) {
            return null;
        }
        if (isLauncher(process)) {
            return KEPT.equals(passed) ? KEPT : null;
        }
        if (!launcherExists) {
            return MISSING;
        }
        return BLOCKED.equals(passed) ? BLOCKED : UNUSED;
    }

    /**
     * @param process the executable of a process, or null when it isn't known
     * @return whether it is the launcher, which runs Java inside its own process
     */
    static boolean isLauncher(String process)
    {
        return process != null && new File(process).getName().equalsIgnoreCase(StartCommands.LAUNCHER);
    }

    /**
     * Sets {@link #ENV} for a PS Diagram being started; without a status it removes the value this process inherited.
     *
     * @param process the process to start
     * @param status {@link #BLOCKED}, {@link #KEPT} or null
     * @return the same process
     */
    public static ProcessBuilder pass(ProcessBuilder process, String status)
    {
        if (status == null) {
            process.environment().remove(ENV);
        } else {
            process.environment().put(ENV, status);
        }
        return process;
    }

}
