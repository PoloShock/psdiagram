package cz.miroslavbartyzal.psdiagram.app.global;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Font;
import java.awt.font.TextLayout;
import java.io.InputStream;
import org.junit.Test;

/**
 * The bold font of the animation mode fits into the symbols measured with the regular font.
 */
public class BoldCodeFontTest
{

    private static final String TEXT = "total <- total + price * quantity";

    @Test
    public void boldFontIsNotWiderThanTheRegularOne()
    {
        assertTrue(advance(SettingsHolder.BOLD_CODEFONT) <= advance(SettingsHolder.CODEFONT));
    }

    @Test
    public void bundledFontHasItsOwnBold() throws Exception
    {
        Font regular = bundledRegular();
        Font bold = SettingsHolder.getBoldCodeFont(regular);
        assertEquals("DejaVu Sans Mono Bold", bold.getFontName());
        assertEquals("not emboldened by Java", Font.PLAIN, bold.getStyle());
        assertEquals(regular.getSize2D(), bold.getSize2D(), 0);
        assertEquals(advance(regular), advance(bold), 0);
    }

    @Test
    public void widerFontGetsSmaller() throws Exception
    {
        Font regular = bundledRegular();
        Font fitted = SettingsHolder.fitAdvance(regular.deriveFont(13f), regular);
        assertTrue(fitted.getSize2D() < 13);
        assertTrue(advance(fitted) <= advance(regular));
    }

    @Test
    public void muchWiderFontIsReplacedWithTheReference() throws Exception
    {
        Font regular = bundledRegular();
        assertSame(regular, SettingsHolder.fitAdvance(regular.deriveFont(40f), regular));
    }

    private static Font bundledRegular() throws Exception
    {
        try (InputStream file = SettingsHolder.class.getResourceAsStream("/fonts/DejaVuSansMono.ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(Font.PLAIN, 11f);
        }
    }

    private static float advance(Font font)
    {
        return new TextLayout(TEXT, font, SettingsHolder.FONTRENDERCONTEXT).getAdvance();
    }

}