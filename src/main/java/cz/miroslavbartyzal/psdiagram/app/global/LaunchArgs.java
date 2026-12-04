package cz.miroslavbartyzal.psdiagram.app.global;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Command-line arguments that survive Windows' ANSI conversion.
 * <p>
 * On Windows, {@code java.exe}/{@code javaw.exe} read their command line in the ANSI code page, so a
 * character outside it (e.g. "č" on a Western European PC) arrives as "c" or "?". Whoever starts PS Diagram
 * (the launcher {@code PS Diagram.exe}, or the application itself) therefore also passes the arguments as
 * the system property {@value #PROPERTY}: the UTF-8 arguments joined by '\n', in unpadded base64url, which
 * is pure ASCII. The property is not inherited by child processes.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class LaunchArgs
{

    /**
     * The system property carrying the encoded arguments.
     */
    public static final String PROPERTY = "psdiagram.args";

    private LaunchArgs()
    {
        throw new AssertionError();
    }

    /**
     * @param args arguments (none of them may contain '\n')
     * @return the ASCII form of the arguments
     */
    public static String encode(List<String> args)
    {
        for (String arg : args) {
            if (arg.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("argument contains a line break: " + arg);
            }
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                String.join("\n", args).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * @param encoded output of {@link #encode(List)}
     * @return the arguments
     * @throws IllegalArgumentException if {@code encoded} is not valid base64url
     */
    public static String[] decode(String encoded)
    {
        if (encoded.isEmpty()) {
            return new String[0];
        }
        String joined = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
        return joined.split("\n", -1);
    }

    /**
     * The arguments of this run: the decoded {@value #PROPERTY} property when present and valid, else
     * {@code args} as the JVM received them.
     *
     * @param args the arguments of {@code main}
     * @return the arguments to use
     */
    public static String[] resolve(String[] args)
    {
        String encoded = System.getProperty(PROPERTY);
        if (encoded != null) {
            try {
                return decode(encoded);
            } catch (IllegalArgumentException ex) {
                MyExceptionHandler.handle(ex);
            }
        }
        return args;
    }

    /**
     * @param args arguments for a new PS Diagram process
     * @return the JVM option passing them, for example {@code -Dpsdiagram.args=QzpcQmFyxI1h}
     */
    public static String jvmOption(List<String> args)
    {
        return "-D" + PROPERTY + "=" + encode(args);
    }

    /**
     * @param args arguments for a new PS Diagram process
     * @return the JVM option passing them
     */
    public static String jvmOption(String... args)
    {
        return jvmOption(Arrays.asList(args));
    }

}
