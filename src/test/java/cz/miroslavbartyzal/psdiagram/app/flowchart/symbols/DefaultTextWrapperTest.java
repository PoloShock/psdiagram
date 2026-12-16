package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Where a long default text gets its line breaks. The size of the symbol is replaced by the length of the longest line,
 * so that the results don't depend on the font.
 */
public class DefaultTextWrapperTest
{

    /** @param comfortableLength the longest line that fits a symbol of the comfortable size */
    private static String wrap(String text, double comfortableLength)
    {
        String wrapped = DefaultTextWrapper.wrap(text, t -> {
            int longest = 0;
            for (String line : t.split("\n")) {
                longest = Math.max(longest, line.length());
            }
            return DefaultTextWrapper.COMFORTABLE_SIZE * longest / comfortableLength;
        });
        assertEquals("only line breaks are added", text.replaceAll("\\s", ""), wrapped.replaceAll("\\s", ""));
        return wrapped;
    }

    @Test
    public void shortTextStays()
    {
        assertEquals("a || b", wrap("a || b", 6));
    }

    @Test
    public void slightlyLongTextStays()
    {
        assertEquals("isNaN(n) || n < 0 || n > 9", wrap("isNaN(n) || n < 0 || n > 9", 25.2));
    }

    @Test
    public void messageBreaksSoonerThanFormula()
    {
        assertEquals("\"The sequence \nis empty\" →", wrap("\"The sequence is empty\" →", 23.15));
        assertEquals("firstNumber ≥ secondNumber", wrap("firstNumber ≥ secondNumber", 24.07));
        assertEquals("\"The sequence is empty\" →", wrap("\"The sequence is empty\" →", 25));
    }

    @Test
    public void conditionBreaksBeforeItsOperators()
    {
        assertEquals("first > 1\n|| second > 2", wrap("first > 1 || second > 2", 13));
        assertEquals("a > 1 && b > 2\n|| c > 3 && d > 4", wrap("a > 1 && b > 2 || c > 3 && d > 4", 17));
        assertEquals("firstNumber\n≥ secondNumber", wrap("firstNumber ≥ secondNumber", 14));
    }

    @Test
    public void assignmentBreaksAfterTheArrow()
    {
        assertEquals("average ←\n(a + b + c) / 3", wrap("average ← (a + b + c) / 3", 15));
    }

    @Test
    public void outermostOperatorBreaksFirst()
    {
        assertEquals("pow(first - 1, 2)\n+ pow(second - 2, 2)", wrap("pow(first - 1, 2) + pow(second - 2, 2)", 20));
    }

    @Test
    public void textBreaksAtConcatenationAndBetweenWords()
    {
        assertEquals("\"The result is: \"\n+ result →", wrap("\"The result is: \" + result →", 18));
        assertEquals("\"Enter a non-negative \nwhole number\" →", wrap("\"Enter a non-negative whole number\" →", 22));
    }

    @Test
    public void shortWordsAndListsStayTogether()
    {
        assertEquals("\"Write \na sentence\" →", wrap("\"Write a sentence\" →", 13));
        assertEquals("\"Zadejte a, b, c \nkoeficienty\" →", wrap("\"Zadejte a, b, c koeficienty\" →", 17));
    }

    @Test
    public void arrayBreaksAfterCommas()
    {
        assertEquals("[\"Monday\",\n\"Tuesday\"]", wrap("[\"Monday\", \"Tuesday\"]", 11));
    }

    @Test
    public void shortPiecesDontStandAlone()
    {
        assertEquals("x ←\nMath.trunc(Math.random()*100-50)", wrap("x ← Math.trunc(Math.random()*100-50)", 26));
        assertEquals("a ←\nMath.floor(Math.random()*10)+1", wrap("a ← Math.floor(Math.random()*10)+1", 20));
        assertEquals("matrix[row][column + 1] = 1", wrap("matrix[row][column + 1] = 1", 23));
        assertEquals("x1 ← (-b + Math.sqrt(D))\n/ (2*a)", wrap("x1 ← (-b + Math.sqrt(D)) / (2*a)", 23));
    }

    @Test
    public void shortPiecesOfConcatenationAndArgumentsStay()
    {
        assertEquals("\"The biggest number is\"\n+ c →", wrap("\"The biggest number is\" + c →", 26));
        assertEquals("x ← Math.pow(10,\nnumber.length - i - 1)", wrap("x ← Math.pow(10, number.length - i - 1)", 22));
    }

    @Test
    public void plainWordsBreak()
    {
        assertEquals("Send F5 and\nF6 to Jim →", wrap("Send F5 and F6 to Jim →", 13));
        assertEquals("Vypis cislo\na jeho druhou\nmocninu →", wrap("Vypis cislo a jeho druhou mocninu →", 14));
    }

    @Test
    public void listInQuotesBreaksAfterCommas()
    {
        assertEquals("\"2,4,6,8,10,12,\n14,16,18,20\" →", wrap("\"2,4,6,8,10,12,14,16,18,20\" →", 15));
        assertEquals("\"Pi is about \n3,14159265358979\" →", wrap("\"Pi is about 3,14159265358979\" →", 18));
    }

    @Test
    public void operatorsInsideQuotesAreText()
    {
        assertEquals("\"a||b\\\"||c\"\n+ d →", wrap("\"a||b\\\"||c\" + d →", 11));
        assertEquals("\"aaaaaaaa||bbbbbbbbbb\" →", wrap("\"aaaaaaaa||bbbbbbbbbb\" →", 5));
    }

    @Test
    public void unbreakablePlacesStay()
    {
        for (String text : new String[]{"veryLongNameOfAVariable", "object.property.another.length", "¬isNumberValid(value)",
            "-veryLongNameOfAVariable", "array[index].length ←", "3.14159265358979323846"}) {
            assertEquals(text, wrap(text, 4));
        }
        assertEquals("x ←\n-veryLongName", wrap("x ← -veryLongName", 4));
        assertFalse(wrap("firstNumber + secondNumber →", 4).contains("\n→"));
        assertFalse(wrap("\"a long text to be shown\" →", 2).contains("\n\""));
    }

    @Test
    public void incompleteTextsAreHandled()
    {
        for (String text : new String[]{"", "\"", "\"\\", "\"not closed text", "\"a\\", "a +", "|| b", "x ←", "←", ")) + ((", "a && ",
            "\", a, b", "\" a ,b", "0..", "a,", "\"a, b", "\"x, a"}) {
            wrap(text, 1);
        }
    }

    @Test
    public void existingLineBreaksStay()
    {
        assertEquals("__\nBR\n__", wrap("__\nBR\n__", 1));
        assertEquals(null, DefaultTextWrapper.wrap(null, t -> 1));
    }

    @Test
    public void realSymbolsGetSmaller()
    {
        assertTrue("on by default", DefaultTextWrapper.isEnabled());
        for (EnumSymbol type : new EnumSymbol[]{EnumSymbol.PROCESS, EnumSymbol.IO, EnumSymbol.DECISION, EnumSymbol.FOR,
            EnumSymbol.LOOPCONDITIONUP, EnumSymbol.LOOPCONDITIONDOWN}) {
            String text = "numberOfItems > 100 || numberOfItems < 50 || numberOfItems = 75";
            Symbol symbol = type.getInstance("");
            symbol.setValueAndSize(text);
            double oneLine = symbol.getWidth();

            symbol.setDefaultValue(text);
            String wrapped = symbol.getDefaultValue();
            assertEquals(type + ": measuring keeps the symbol", oneLine, symbol.getWidth(), 0);
            assertEquals(text, symbol.getValue());
            assertEquals(1, symbol.getTextLayoutLines().size());

            symbol.setValueAndSize(wrapped);
            assertTrue(type + ": " + symbol.getWidth(), symbol.getWidth() < oneLine / 1.5);

            symbol.setDefaultValue("i > 10");
            assertEquals("i > 10", symbol.getDefaultValue());
        }
    }

}
