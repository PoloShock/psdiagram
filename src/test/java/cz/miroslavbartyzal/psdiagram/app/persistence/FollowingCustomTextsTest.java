package cz.miroslavbartyzal.psdiagram.app.persistence;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.Switch;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import org.junit.Test;

/**
 * The custom texts of a symbol and of its branches follow the symbol function when they differ from the default ones
 * only by whitespace.
 */
public class FollowingCustomTextsTest
{

    @Test
    public void shownCustomTextFollows()
    {
        Symbol symbol = symbol("a > 1 || b", "a > 1 ||\nb");
        double width = symbol.getWidth();
        symbol.setDefaultValue("a > 1 || b > 1000000000");
        assertEquals("a > 1 ||\nb > 1000000000", symbol.getValue());
        assertEquals("a > 1 ||\nb > 1000000000", symbol.getCustomValue());
        assertTrue(symbol.getWidth() > width);
    }

    @Test
    public void hiddenCustomTextFollowsWithoutBeingShown()
    {
        Symbol symbol = symbol("a > 1 || b", "a > 1 ||\nb");
        symbol.setValueAndSize(symbol.getDefaultValue());
        symbol.setDefaultValue("a > 1 || c");
        assertEquals("a > 1 || b", symbol.getValue()); // the edit manager shows the new default text
        assertEquals("a > 1 ||\nc", symbol.getCustomValue());
    }

    @Test
    public void otherCustomTextStays()
    {
        Symbol symbol = symbol("a > 1 || b", "a is big or b");
        symbol.setDefaultValue("a > 1 || c");
        assertEquals("a is big or b", symbol.getValue());
        assertEquals("a is big or b", symbol.getCustomValue());
    }

    @Test
    public void textWaitsForCompleteFunction()
    {
        for (String incomplete : new String[]{null, ""}) {
            Symbol symbol = symbol("i ← 1; i < 10", "i ← 1;\ni < 10");
            symbol.setDefaultValue(incomplete);
            symbol.setDefaultValue(incomplete);
            assertEquals("i ← 1;\ni < 10", symbol.getValue());
            symbol.setDefaultValue("i ← 1; i < 2");
            assertEquals("i ← 1;\ni < 2", symbol.getValue());
        }
    }

    @Test
    public void loadedTextFollows() throws Exception
    {
        ByteArrayOutputStream xml = new ByteArrayOutputStream();
        MainWindow.marshal(new LayoutElement(null, symbol("a > 1 || b", "a > 1 ||\nb")), xml, false);
        Symbol loaded = ((LayoutElement) MainWindow.unmarshal(new ByteArrayInputStream(xml.toByteArray()))).getSymbol();
        loaded.setDefaultValue("a > 1 || c");
        assertEquals("a > 1 ||\nc", loaded.getValue());
    }

    @Test
    public void branchTextsFollowTheirConstants()
    {
        LayoutElement element = new LayoutSegment(null).addSymbol(null, EnumSymbol.SWITCH.getInstance(""), 4);
        Switch.generateValues(element, "x", new String[]{"1", "[1, 2]", "3"});
        element.getInnerSegment(1).setDescription("1");
        element.getInnerSegment(2).setDescription("[1,2]");
        element.getInnerSegment(2).setCustomDescription("[1,2]");
        element.getInnerSegment(3).setDescription("three");
        element.getInnerSegment(3).setCustomDescription("three");

        Switch.generateValues(element, "x", new String[]{"1", "", "3"}); // the user retypes the constant
        assertEquals("[1,2]", element.getInnerSegment(2).getDescription());
        Switch.generateValues(element, "x", new String[]{"15", "[1, 25]", "4"});
        assertEquals("15", element.getInnerSegment(1).getDescription());
        assertEquals("[1,25]", element.getInnerSegment(2).getDescription());
        assertEquals("[1,25]", element.getInnerSegment(2).getCustomDescription());
        assertEquals("three", element.getInnerSegment(3).getDescription());
    }

    private static Symbol symbol(String defaultText, String customText)
    {
        Symbol symbol = EnumSymbol.PROCESS.getInstance("");
        symbol.setDefaultValue(defaultText);
        symbol.setCustomValue(customText);
        symbol.setValueAndSize(customText);
        return symbol;
    }

}
