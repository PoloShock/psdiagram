package cz.miroslavbartyzal.psdiagram.app.persistence;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.ExamplesLoader;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import org.junit.Assert;
import org.junit.Test;

/**
 * Loading and saving a flowchart file gives back the same XML. This catches a renamed or
 * missing JAXB element, which would make the app lose data from existing files.
 */
public class SaveRoundTripTest
{

    @Test
    public void libraryFilesSaveBackUnchanged() throws JAXBException, IOException
    {
        // each shipped set is shown only in its own UI language, so it is checked in that language: the build runs
        // this test once per language (surefire executions in pom.xml)
        String shippedSet = ExamplesLoader.SHIPPED_EXAMPLES_DIR;
        ArrayList<File> libraryItems = ExamplesLoader.loadFiles(new File(SettingsHolder.MY_WORKING_DIR,
                "src/main/resources/intozip/" + shippedSet));
        int checked = 0;
        for (File libraryItem : libraryItems) {
            if (libraryItem.isDirectory()) {
                continue;
            }
            ByteArrayOutputStream saved = new ByteArrayOutputStream();
            MainWindow.marshal(MainWindow.unmarshal(libraryItem), saved, true);

            String original = new String(Files.readAllBytes(libraryItem.toPath()), StandardCharsets.UTF_8);
            Assert.assertEquals("Saving changes the XML of " + libraryItem.getName(),
                    normalize(original), normalize(new String(saved.toByteArray(), StandardCharsets.UTF_8)));
            checked++;
        }
        Assert.assertTrue("Library of algorithms appears to be empty: " + shippedSet, checked > 0);
    }

    /**
     * Ignores the formatting: line endings, indentation and whitespace between tags.
     */
    private static String normalize(String xml)
    {
        return xml.replace("\r", "").replaceAll(">\\s+<", "><").trim();
    }

}
