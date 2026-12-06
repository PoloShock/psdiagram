package cz.miroslavbartyzal.psdiagram.app.persistence;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Decision;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Loading a flowchart puts its default texts into the UI language ({@link DefaultTexts}) and keeps the texts the
 * user typed. The tests run in Czech (surefire sets psdiagram.lang=cs), so a file saved with English defaults must
 * open with Czech ones.
 * <p>
 * The flowchart is the library's "Největší společný dělitel" (greatest common divisor): a Comment before the start
 * symbol, a Start and an End symbol, and one Decision with the branches "Ne" (no) and "Ano" (yes).
 */
public class DefaultTextsTest
{

    private static final String FLOWCHART = "src/main/resources/intozip/examples-cs/Matematické/"
            + "Největší společný dělitel.psdiagram";

    @Test
    public void englishDefaultsOpenInCzech() throws Exception
    {
        String xml = english(original());
        Flowchart<LayoutSegment, LayoutElement> flowchart = load(xml);

        assertEquals(List.of("Začátek", "Konec"), startEndTexts(flowchart));
        assertEquals(List.of("Ne", "Ano"), branchTexts(flowchart));
    }

    @Test
    public void startAndEndFollowThePosition() throws Exception
    {
        // the defaults swapped: the first StartEnd symbol is still the start
        String xml = original().replace("<value>Začátek</value>", "<value>X</value>")
                .replace("<value>Konec</value>", "<value>Start</value>")
                .replace("<value>X</value>", "<value>End</value>");
        assertEquals(List.of("Začátek", "Konec"), startEndTexts(load(xml)));
    }

    @Test
    public void customTextsStay() throws Exception
    {
        String xml = english(original())
                .replace("<value>End</value>", "<customValue>Hotovo</customValue><value>Hotovo</value>")
                .replace("<description>Yes</description>",
                        "<customDescription>Jo</customDescription><description>Jo</description>");
        Flowchart<LayoutSegment, LayoutElement> flowchart = load(xml);

        assertEquals(List.of("Začátek", "Hotovo"), startEndTexts(flowchart));
        assertEquals(List.of("Ne", "Jo"), branchTexts(flowchart));
    }

    @Test
    public void czechDefaultsStayCzech() throws Exception
    {
        Flowchart<LayoutSegment, LayoutElement> flowchart = load(original());

        assertEquals(List.of("Začátek", "Konec"), startEndTexts(flowchart));
        assertEquals(List.of("Ne", "Ano"), branchTexts(flowchart));
    }

    private static String original() throws IOException
    {
        String xml = new String(Files.readAllBytes(new File(SettingsHolder.MY_WORKING_DIR, FLOWCHART).toPath()),
                StandardCharsets.UTF_8);
        // the test relies on these texts being saved as defaults (no custom copy)
        assertTrue(xml.contains("<value>Začátek</value>") && xml.contains("<value>Konec</value>"));
        assertTrue(xml.contains("<description>Ne</description>") && xml.contains("<description>Ano</description>"));
        return xml;
    }

    /**
     * @return the flowchart as an English UI saves it
     */
    private static String english(String xml)
    {
        return xml.replace("<value>Začátek</value>", "<value>Start</value>")
                .replace("<value>Konec</value>", "<value>End</value>")
                .replace("<description>Ne</description>", "<description>No</description>")
                .replace("<description>Ano</description>", "<description>Yes</description>");
    }

    private static Flowchart<LayoutSegment, LayoutElement> load(String xml) throws JAXBException
    {
        Object loaded = MainWindow.unmarshal(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return ((FlowchartSaveContainer) loaded).flowchart;
    }

    private static List<String> startEndTexts(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        List<String> texts = new ArrayList<>();
        for (LayoutSegment segment : flowchart) {
            for (int i = 0; segment != null && i < segment.size(); i++) {
                if (segment.getElement(i).getSymbol() instanceof StartEnd) {
                    texts.add(segment.getElement(i).getSymbol().getValue());
                }
            }
        }
        return texts;
    }

    private static List<String> branchTexts(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        List<String> texts = new ArrayList<>();
        for (LayoutSegment segment : flowchart) {
            for (int i = 0; segment != null && i < segment.size(); i++) {
                LayoutElement element = segment.getElement(i);
                if (element.getSymbol() instanceof Decision) {
                    for (int b = 0; b < element.getInnerSegmentsCount(); b++) {
                        texts.add(element.getInnerSegment(b).getDescription());
                    }
                }
            }
        }
        return texts;
    }


}
