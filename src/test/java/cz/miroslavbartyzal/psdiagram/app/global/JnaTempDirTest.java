package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class JnaTempDirTest
{

    private static final String CZECH_TEMP = "C:\\Users\\Barča Plassová\\AppData\\Local\\Temp\\";
    private static final String ASCII_TEMP = "C:\\Users\\mira\\AppData\\Local\\Temp\\";
    private static final String PROGRAM_DATA = "C:\\ProgramData";

    // "ANSI" = code page 1252, which has á but not č, as on the PC from issue #4
    private static final Predicate<String> CP1252 = p -> Charset.forName("windows-1252").newEncoder().canEncode(p);

    private final List<File> created = new ArrayList<>();
    private final Predicate<File> creatable = f -> created.add(f);
    private final Predicate<File> notCreatable = f -> {
        created.add(f);
        return false;
    };

    @Test
    public void asciiTempIsKept()
    {
        assertNull(JnaTempDir.choose(ASCII_TEMP, null, PROGRAM_DATA, CP1252, creatable));
        assertTrue(created.isEmpty());
    }

    @Test
    public void tempWithAnsiDiacriticsIsKept()
    {
        assertNull(JnaTempDir.choose("C:\\Users\\Plassová\\Temp\\", null, PROGRAM_DATA, CP1252, creatable));
    }

    @Test
    public void nonAnsiTempMovesToProgramData()
    {
        String chosen = JnaTempDir.choose(CZECH_TEMP, null, PROGRAM_DATA, CP1252, creatable);
        assertEquals(new File(PROGRAM_DATA, "PS Diagram\\jna").getAbsolutePath(), chosen);
        assertEquals(1, created.size());
    }

    @Test
    public void explicitJnaTmpdirIsKept()
    {
        assertNull(JnaTempDir.choose(CZECH_TEMP, "D:\\jna", PROGRAM_DATA, CP1252, creatable));
        assertTrue(created.isEmpty());
    }

    @Test
    public void nonAnsiProgramDataIsNotUsed()
    {
        assertNull(JnaTempDir.choose(CZECH_TEMP, null, "C:\\Data čtení", CP1252, creatable));
        assertTrue(created.isEmpty());
    }

    @Test
    public void programDataThatCantBeCreatedIsNotUsed()
    {
        assertNull(JnaTempDir.choose(CZECH_TEMP, null, PROGRAM_DATA, CP1252, notCreatable));
    }

    @Test
    public void missingProgramDataIsNotUsed()
    {
        assertNull(JnaTempDir.choose(CZECH_TEMP, null, null, CP1252, creatable));
        assertNull(JnaTempDir.choose(CZECH_TEMP, null, "", CP1252, creatable));
    }

}
