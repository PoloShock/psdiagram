package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

/**
 * Issue #4 on a real JVM: paths with a character outside the ANSI code page (a user name like "Barča" on a
 * Western European Windows). Windows only; the character is picked so that the current code page can't
 * express it.
 */
public class NonAnsiLaunchTest
{

    private static final String[] CANDIDATES = {"č", "ø", "λ", "中"};

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private String nonAnsi;
    private File work;

    @Before
    public void requireWindowsAndANonAnsiCharacter() throws IOException
    {
        assumeTrue("Windows only", GlobalFunctions.isWindows());
        for (String candidate : CANDIDATES) {
            if (!JnaTempDir.isAnsiSafe(candidate)) {
                nonAnsi = candidate;
                break;
            }
        }
        assumeNotNull("the ANSI code page expresses all candidates", nonAnsi);
        work = temp.newFolder("work");
        // the probe's output file and class path go on the command line, so they must be ANSI-safe themselves
        assumeTrue("ANSI-safe temp folder", JnaTempDir.isAnsiSafe(work.getAbsolutePath())
                && JnaTempDir.isAnsiSafe(classPath()));
    }

    @Test
    public void rawArgumentIsMangledButTheEncodedOneArrives() throws Exception
    {
        File flowchart = new File(work, "Bar" + nonAnsi + "a\\sou" + nonAnsi + "et.psdiagram");
        String arg = flowchart.getAbsolutePath();
        Map<String, String> result = runProbe(work, Arrays.asList("-cp", classPath(),
                LaunchArgs.jvmOption(arg), NonAnsiProbe.class.getName(), arg), null);

        assertNotEquals("javaw reads its command line in the ANSI code page", arg, result.get("raw"));
        assertEquals(arg, result.get("resolved"));
    }

    @Test
    public void relativeJarStartsFromANonAnsiFolder() throws Exception
    {
        File appDir = new File(work, "Bar" + nonAnsi + "a Plassová");
        assertTrue(appDir.mkdirs());
        File jar = probeJar(new File(appDir, "probe.jar"));

        Map<String, String> result = runProbe(appDir, Arrays.asList("-jar", "probe.jar"), null);

        assertEquals(jar.getAbsolutePath(), result.get("codesource"));
    }

    @Test
    public void jnaFailsInANonAnsiTempFolderAndLoadsAfterJnaTempDir() throws Exception
    {
        File nonAnsiTemp = new File(work, "Bar" + nonAnsi + "a\\Temp");
        File programData = new File(work, "ProgramData"); // stand-in, the real one stays untouched
        assertTrue(nonAnsiTemp.mkdirs() && programData.mkdirs());
        Map<String, String> env = new HashMap<>();
        env.put("TEMP", nonAnsiTemp.getAbsolutePath());
        env.put("TMP", nonAnsiTemp.getAbsolutePath());
        env.put("ProgramData", programData.getAbsolutePath());

        Map<String, String> without = runProbe(work, Arrays.asList("-cp", classPath(), "-Dprobe.jna=true",
                NonAnsiProbe.class.getName()), env);
        assertTrue(without.get("jna"), without.get("jna").contains("UnsatisfiedLinkError"));

        Map<String, String> with = runProbe(work, Arrays.asList("-cp", classPath(), "-Dprobe.jna=true",
                "-Dprobe.jnaTempDir=true", NonAnsiProbe.class.getName()), env);
        assertEquals("ok", with.get("jna"));
        assertEquals(new File(programData, JnaTempDir.FOLDER).getAbsolutePath(), with.get("jna.tmpdir"));
    }

    private Map<String, String> runProbe(File dir, List<String> javaArgs, Map<String, String> env)
            throws IOException, InterruptedException
    {
        File out = new File(work, "probe-" + System.nanoTime() + ".txt");
        List<String> command = new ArrayList<>();
        command.add(new File(System.getProperty("java.home"), "bin\\java.exe").getAbsolutePath());
        command.add("-Dprobe.out=" + out.getAbsolutePath());
        command.addAll(javaArgs);
        ProcessBuilder pb = new ProcessBuilder(command).directory(dir).redirectErrorStream(true)
                .redirectOutput(new File(work, "probe-console.txt"));
        if (env != null) {
            pb.environment().putAll(env);
        }
        Process p = pb.start();
        assertTrue("probe timed out", p.waitFor(60, TimeUnit.SECONDS));
        assertTrue("probe wrote nothing (exit " + p.exitValue() + "): "
                + new String(Files.readAllBytes(new File(work, "probe-console.txt").toPath()),
                        StandardCharsets.UTF_8), out.isFile());
        Map<String, String> result = new HashMap<>();
        for (String line : Files.readAllLines(out.toPath(), StandardCharsets.UTF_8)) {
            int eq = line.indexOf('=');
            result.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return result;
    }

    /**
     * target/classes, target/test-classes and the JNA jar.
     */
    private static String classPath()
    {
        return String.join(File.pathSeparator, location(LaunchArgs.class).getAbsolutePath(),
                location(NonAnsiProbe.class).getAbsolutePath(),
                location(com.sun.jna.Native.class).getAbsolutePath());
    }

    private static File location(Class<?> c)
    {
        try {
            return new File(c.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * A jar with only the probe class; the rest comes through its Class-Path.
     */
    private static File probeJar(File jar) throws IOException
    {
        Manifest manifest = new Manifest();
        Attributes attributes = manifest.getMainAttributes();
        attributes.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        attributes.put(Attributes.Name.MAIN_CLASS, NonAnsiProbe.class.getName());
        attributes.put(Attributes.Name.CLASS_PATH, location(LaunchArgs.class).toURI() + " "
                + location(com.sun.jna.Native.class).toURI());
        String entry = NonAnsiProbe.class.getName().replace('.', '/') + ".class";
        try (OutputStream os = Files.newOutputStream(jar.toPath());
                JarOutputStream jos = new JarOutputStream(os, manifest)) {
            jos.putNextEntry(new JarEntry(entry));
            jos.write(Files.readAllBytes(new File(location(NonAnsiProbe.class), entry).toPath()));
            jos.closeEntry();
        }
        return jar;
    }

}
