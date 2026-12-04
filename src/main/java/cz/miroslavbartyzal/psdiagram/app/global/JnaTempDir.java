package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.file.Files;
import java.util.function.Predicate;

/**
 * Picks the folder JNA extracts its native library into ({@code jna.tmpdir}).
 * <p>
 * JNA extracts {@code jnidispatch.dll} into the temporary folder and loads it with {@code System.load}. On
 * Windows the JDK loads native libraries through ANSI paths and expands 8.3 short names first, so the load
 * fails when the folder's real path has a character outside the ANSI code page, typically a user name like
 * "Barča" on a Western European PC. In that case JNA gets {@value #FOLDER} under {@code %ProgramData%}
 * instead, which normal users may create.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class JnaTempDir
{

    /**
     * The JNA property naming the extraction folder.
     */
    public static final String PROPERTY = "jna.tmpdir";
    /**
     * The folder under {@code %ProgramData%} used when the temporary folder can't be used.
     */
    public static final String FOLDER = "PS Diagram\\jna";

    private JnaTempDir()
    {
        throw new AssertionError();
    }

    /**
     * Sets {@value #PROPERTY} when JNA couldn't load from the temporary folder. Call it before the first use of
     * JNA. Does nothing outside Windows.
     */
    public static void configure()
    {
        if (!GlobalFunctions.isWindows()) {
            return;
        }
        String chosen = choose(longForm(System.getProperty("java.io.tmpdir")), System.getProperty(PROPERTY),
                System.getenv("ProgramData"), JnaTempDir::isAnsiSafe, JnaTempDir::createWritable);
        if (chosen != null) {
            System.setProperty(PROPERTY, chosen);
        }
    }

    /**
     * @param path a path, or null
     * @return its canonical form, in which 8.3 short names are expanded as the JDK does before loading a native
     * library; {@code path} itself when that fails
     */
    private static String longForm(String path)
    {
        if (path == null) {
            return null;
        }
        try {
            return new File(path).getCanonicalPath();
        } catch (IOException ex) {
            return path;
        }
    }

    /**
     * @param tmpDir {@code java.io.tmpdir}
     * @param jnaTmpDir the current {@value #PROPERTY}, or null
     * @param programData {@code %ProgramData%}, or null
     * @param ansiSafe whether a path can be expressed in the ANSI code page
     * @param createWritable creates the folder if needed and tells whether it is a writable folder
     * @return the folder to set as {@value #PROPERTY}, or null to leave it as it is
     */
    static String choose(String tmpDir, String jnaTmpDir, String programData, Predicate<String> ansiSafe,
            Predicate<File> createWritable)
    {
        if (jnaTmpDir != null || tmpDir == null || ansiSafe.test(tmpDir)) {
            return null;
        }
        if (programData == null || programData.isEmpty()) {
            return null;
        }
        File folder = new File(programData, FOLDER);
        if (!ansiSafe.test(folder.getAbsolutePath()) || !createWritable.test(folder)) {
            return null;
        }
        return folder.getAbsolutePath();
    }

    /**
     * @param path a path
     * @return true if {@code sun.jnu.encoding} (the ANSI code page on Windows) can express {@code path}
     */
    public static boolean isAnsiSafe(String path)
    {
        String encoding = System.getProperty("sun.jnu.encoding");
        if (encoding == null || !Charset.isSupported(encoding)) {
            return true;
        }
        CharsetEncoder encoder = Charset.forName(encoding).newEncoder();
        return encoder.canEncode(path);
    }

    private static boolean createWritable(File folder)
    {
        folder.mkdirs();
        return folder.isDirectory() && Files.isWritable(folder.toPath());
    }

}
