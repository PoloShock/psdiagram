package cz.miroslavbartyzal.psdiagram.app.persistence;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.DefaultTextWrapper;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.After;
import org.junit.Test;

/**
 * The automatic line breaks of a default text aren't saved, and they are added again when the symbol is loaded. A
 * custom text is saved and loaded exactly as the user wrote it.
 */
public class WrappedDefaultTextsTest
{

    private static final String TEXT = "numberOfItems > 100 || numberOfItems < 50 || numberOfItems = 75";
    private static final String SAVED_VALUE = "<value>" + TEXT.replace("<", "&lt;").replace(">", "&gt;") + "</value>";

    @After
    public void turnOn()
    {
        DefaultTextWrapper.setEnabled(true);
    }

    @Test
    public void defaultTextIsSavedOnOneLine() throws Exception
    {
        Symbol symbol = symbol();
        symbol.setValueAndSize(symbol.getDefaultValue());
        assertTrue(symbol.getValue().contains("\n"));

        String xml = save(symbol);
        assertTrue(xml, xml.replace("&gt;", ">").contains(SAVED_VALUE.replace("&gt;", ">")));

        Symbol loaded = load(xml);
        assertEquals(symbol.getValue(), loaded.getValue());
        assertEquals(loaded.getDefaultValue(), loaded.getValue());
        assertEquals(symbol.getWidth(), loaded.getWidth(), 0.001);
        assertEquals(xml, save(loaded));
    }

    @Test
    public void turnedOffTheTextIsOnOneLine() throws Exception
    {
        Symbol symbol = symbol();
        symbol.setValueAndSize(symbol.getDefaultValue());
        String xml = save(symbol);

        DefaultTextWrapper.setEnabled(false);
        Symbol loaded = load(xml);
        assertEquals(TEXT, loaded.getValue());
        assertEquals(TEXT, loaded.getDefaultValue());
        assertEquals(xml, save(loaded));
    }

    @Test
    public void customTextStaysExact() throws Exception
    {
        String wrapped = symbol().getDefaultValue();
        for (String custom : new String[]{"a long custom text that nobody breaks into several lines for the user",
            "numberOfItems\n> 100", TEXT, wrapped}) {
            Symbol symbol = symbol();
            symbol.setCustomValue(custom);
            symbol.setValueAndSize(custom);
            assertEquals(custom, load(save(symbol)).getValue());
        }
    }

    private static Symbol symbol()
    {
        Symbol symbol = EnumSymbol.PROCESS.getInstance("");
        symbol.setDefaultValue(TEXT);
        return symbol;
    }

    private static String save(Symbol symbol) throws Exception
    {
        // a single element, as for copying, pasting and dragging
        ByteArrayOutputStream xml = new ByteArrayOutputStream();
        MainWindow.marshal(new LayoutElement(null, symbol), xml, false);
        return new String(xml.toByteArray(), StandardCharsets.UTF_8);
    }

    private static Symbol load(String xml) throws Exception
    {
        return ((LayoutElement) MainWindow.unmarshal(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))).getSymbol();
    }

}
