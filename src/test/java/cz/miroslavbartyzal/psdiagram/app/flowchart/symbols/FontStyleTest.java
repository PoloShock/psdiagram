package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.Font;
import java.awt.font.TextLayout;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * The bold text of the animation mode changes only the look of a symbol, not its size or the positions of its text.
 */
public class FontStyleTest
{

    private static final String[] TEXTS = {"i", "total <- total + price * quantity",
        "a long first line of the text\n\nshort\nthe last line"};

    @Test
    public void fontStyleKeepsTheGeometry()
    {
        for (EnumSymbol type : EnumSymbol.values()) {
            for (String text : TEXTS) {
                String message = type + ": " + text;
                Symbol symbol = type.getInstance("");
                symbol.setValueAndSize(text);
                symbol.setCenterX(200);
                symbol.setCenterY(100);
                Rectangle2D bounds = symbol.getShape().getBounds2D();
                List<Point2D> origins = copy(symbol.getTextLayoutOrigins());
                List<TextLayout> plain = new ArrayList<>(symbol.getTextLayoutLines());

                symbol.resetFontStyle(Font.BOLD);
                assertEquals(message, bounds, symbol.getShape().getBounds2D());
                assertEquals(message, origins, symbol.getTextLayoutOrigins());
                assertEquals(message, plain.size(), symbol.getTextLayoutLines().size());
                for (int i = 0; i < plain.size(); i++) {
                    TextLayout bold = symbol.getTextLayoutLines().get(i);
                    assertTrue(message, bold.getAdvance() <= plain.get(i).getAdvance());
                }
                if (!plain.isEmpty()) {
                    assertNotEquals(message, plain.get(0).getBounds(), symbol.getTextLayoutLines().get(0).getBounds());
                }

                symbol.resetFontStyle(Font.PLAIN);
                assertEquals(message, bounds, symbol.getShape().getBounds2D());
                assertEquals(message, origins, symbol.getTextLayoutOrigins());
                for (int i = 0; i < plain.size(); i++) {
                    assertEquals(message, plain.get(i).getBounds(), symbol.getTextLayoutLines().get(i).getBounds());
                }
            }
        }
    }

    @Test
    public void symbolWithoutTextStaysWithoutText()
    {
        for (EnumSymbol type : EnumSymbol.values()) {
            Symbol symbol = type.getInstance("");
            symbol.setValueAndSize("");
            Rectangle2D bounds = symbol.getShape().getBounds2D();
            symbol.resetFontStyle(Font.BOLD);
            assertEquals(type.toString(), bounds, symbol.getShape().getBounds2D());
            assertTrue(type.toString(), symbol.getTextLayoutLines().isEmpty());
        }
    }

    @Test
    public void lineThatTheBoldFontCannotDisplayStaysRegular()
    {
        Symbol symbol = EnumSymbol.COMMENT.getInstance("");
        symbol.setValueAndSize("table\n\u250c\u2500\u2510");
        List<TextLayout> plain = new ArrayList<>(symbol.getTextLayoutLines());
        symbol.resetFontStyle(Font.BOLD);
        assertNotEquals(plain.get(0).getBounds(), symbol.getTextLayoutLines().get(0).getBounds());
        if (!SettingsHolder.BOLD_CODEFONT.canDisplay('\u250c')) { // the bundled font; Consolas has its own bold ones
            assertEquals(plain.get(1).getBounds(), symbol.getTextLayoutLines().get(1).getBounds());
        }
    }

    private static List<Point2D> copy(List<Point2D> points)
    {
        List<Point2D> copy = new ArrayList<>();
        for (Point2D point : points) {
            copy.add((Point2D) point.clone());
        }
        return copy;
    }

}