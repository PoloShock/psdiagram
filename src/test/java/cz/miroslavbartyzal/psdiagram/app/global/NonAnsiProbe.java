package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs in a child JVM started by {@link NonAnsiLaunchTest} and writes what it received to the UTF-8 file named
 * by the {@code probe.out} property, one {@code key=value} per line.
 */
public final class NonAnsiProbe
{

    private NonAnsiProbe()
    {
    }

    public static void main(String[] args) throws Exception
    {
        List<String> out = new ArrayList<>();
        out.add("raw=" + (args.length > 0 ? args[0] : ""));
        String[] resolved = LaunchArgs.resolve(args);
        out.add("resolved=" + (resolved.length > 0 ? resolved[0] : ""));
        out.add("codesource=" + new File(NonAnsiProbe.class.getProtectionDomain().getCodeSource().getLocation()
                .toURI()).getAbsolutePath());
        if (Boolean.getBoolean("probe.jnaTempDir")) {
            JnaTempDir.configure();
        }
        if (Boolean.getBoolean("probe.jna")) {
            out.add("jna.tmpdir=" + System.getProperty(JnaTempDir.PROPERTY));
            try {
                com.sun.jna.Native.isProtected(); // loads jnidispatch
                out.add("jna=ok");
            } catch (LinkageError ex) {
                out.add("jna=" + ex);
            }
        }
        Files.write(Paths.get(System.getProperty("probe.out")), out, StandardCharsets.UTF_8);
    }

}
