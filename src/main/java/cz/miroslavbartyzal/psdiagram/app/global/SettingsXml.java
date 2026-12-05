package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Reads single values from {@code settings.xml} for the classes that decide things before {@link SettingsHolder}
 * loads ({@link UiScale}, {@link UiLanguage}). It uses StAX only, so it touches neither JAXB nor AWT.
 */
final class SettingsXml
{

    private SettingsXml()
    {
        throw new AssertionError();
    }

    /**
     * @return {@code <user.home>/.psdiagram/settings.xml}, the file {@link SettingsHolder} uses
     */
    static File file()
    {
        return new File(new File(System.getProperty("user.home"), ".psdiagram"), "settings.xml");
    }

    /**
     * @param element the name of an element directly under the {@code settings} root
     * @return its text from {@link #file()}, or null when the file or the element is missing or unreadable
     */
    static String readTopLevel(String element)
    {
        File settingsFile = file();
        if (!settingsFile.isFile()) {
            return null;
        }
        try (InputStream in = Files.newInputStream(settingsFile.toPath())) {
            return readTopLevel(in, element);
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * @param settingsXml content of settings.xml
     * @param element the name of an element directly under the root
     * @return its text, or null when it is missing or the XML is unreadable
     */
    static String readTopLevel(InputStream settingsXml, String element)
    {
        try {
            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            XMLStreamReader reader = factory.createXMLStreamReader(settingsXml);
            try {
                int depth = 0;
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        depth++;
                        if (depth == 2 && element.equals(reader.getLocalName())) {
                            return reader.getElementText();
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT) {
                        depth--;
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException | RuntimeException ex) {
            return null;
        }
        return null;
    }

}
