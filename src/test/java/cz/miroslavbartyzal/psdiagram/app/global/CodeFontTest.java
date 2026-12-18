package cz.miroslavbartyzal.psdiagram.app.global;

import static org.junit.Assert.assertEquals;

import java.awt.Font;
import org.junit.Test;

/**
 * The texts of the flowchart use the bundled font, which has the characters that the app writes.
 */
public class CodeFontTest
{

    private static final String CZECH_LETTERS = "\u00e1\u010d\u010f\u00e9\u011b\u00ed\u0148\u00f3\u0159\u0161\u0165"
            + "\u00fa\u016f\u00fd\u017e\u00c1\u010c\u010e\u00c9\u011a\u00cd\u0147\u00d3\u0158\u0160\u0164\u00da\u016e"
            + "\u00dd\u017d";
    private static final String OPERATORS = "\u2190\u2192\u2264\u2265\u2260\u00ac"; // arrows, <=, >=, !=, not

    @Test
    public void codeFontIsTheBundledFont()
    {
        assertEquals("Hack Regular", SettingsHolder.CODEFONT.getFontName());
        assertEquals("Hack Regular", SettingsHolder.SMALL_CODEFONT.getFontName());
        assertEquals("Hack Bold", SettingsHolder.BOLD_CODEFONT.getFontName());
    }

    @Test
    public void codeFontHasTheCharactersOfTheApp()
    {
        for (Font font : new Font[]{SettingsHolder.CODEFONT, SettingsHolder.BOLD_CODEFONT}) {
            assertEquals(font.getFontName(), -1, font.canDisplayUpTo(CZECH_LETTERS + OPERATORS));
        }
    }

}
