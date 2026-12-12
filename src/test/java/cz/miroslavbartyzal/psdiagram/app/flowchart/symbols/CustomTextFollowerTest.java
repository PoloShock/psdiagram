package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * A custom text that differs from the default one only by whitespace follows the function, and the user's whitespace
 * stays. The function changes with every typed character, so {@link #type} goes through all the texts in between.
 */
public class CustomTextFollowerTest
{

    @Test
    public void whitespaceFarFromTheEditStays()
    {
        assertEquals("a > 1 ||\nb > 25", type("a > 1 || b > 2", "a > 1 ||\nb > 2", "a > 1 || b > 25"));
        assertEquals("ab > 1 ||\nb > 2", type("a > 1 || b > 2", "a > 1 ||\nb > 2", "ab > 1 || b > 2"));
        assertEquals("a   >   1 || c", type("a > 1 || b", "a   >   1 || b", "a > 1 || ", "a > 1 || c"));
    }

    @Test
    public void lineBreakNextToTheEditStaysWithItsOperator()
    {
        assertEquals("a > 15\n|| b", type("a > 1 || b", "a > 1\n|| b", "a > 15 || b"));
        assertEquals("a > 1\n|| b", type("a > 15 || b", "a > 15\n|| b", "a > 1 || b"));
        assertEquals("a > 1 && c\n|| b", type("a > 1 || b", "a > 1\n|| b",
                "a > 1 & || b", "a > 1 && || b", "a > 1 && c || b"));
        assertEquals("a ||\nc && b", type("a || b", "a ||\nb", "a || cb", "a || c b", "a || c &b", "a || c && b"));
        assertEquals("a > 1 && c\n|| b", type("a > 1 || b", "a > 1\n|| b",
                "a > 1  || b", "a > 1 & || b", "a > 1 && || b", "a > 1 &&  || b", "a > 1 && c || b"));
        assertEquals("a ||\nxb", type("a || b", "a ||\nb", "a || xb"));
        assertEquals("a >=\nb", type("a > b", "a >\nb", "a >= b"));
        assertEquals("a >=\nb", type("a > b", "a >\nb", "a >", "a >=", "a >= b"));
    }

    @Test
    public void replacedOperandKeepsTheLineBreak()
    {
        // the default text with the operand deleted has both spaces, or one when the form trims it
        assertEquals("a || d\n&& c", type("a || b && c", "a || b\n&& c", "a ||  && c", "a || d && c"));
        assertEquals("a ||\nd && c", type("a || b && c", "a ||\nb && c", "a ||  && c", "a || d && c"));
        assertEquals("a ||\nc", type("a || b", "a ||\nb", "a ||", "a || c"));
        assertEquals("i ← 1;\ni < 20", CustomTextFollower.follow("i ← 1; i < 10", "i ← 1;\ni < 10", "i ← 1; i < 20"));
    }

    @Test
    public void deletedTextTakesItsWhitespaceAway()
    {
        assertEquals("a", type("a || b", "a ||\nb", "a"));
        assertEquals("a ||\nc", CustomTextFollower.follow("a || b || c", "a ||\nb ||\nc", "a || c"));
    }

    @Test
    public void lineBreakStaysBetweenWords()
    {
        String text = "\"Hello world\"";
        assertEquals("\"Hello \nbig world\"", type(text, "\"Hello \nworld\"",
                "\"Hello bworld\"", "\"Hello biworld\"", "\"Hello bigworld\"", "\"Hello big world\""));
        assertEquals("\"Hellow \nworld\"", type(text, "\"Hello \nworld\"", "\"Hellow world\""));
        assertEquals("\"Hello,\nworld\"", type(text, "\"Hello\nworld\"", "\"Hello, world\""));
    }

    @Test
    public void whitespaceOfTheFunctionChanges()
    {
        assertEquals("\"Hello world\"\n→", type("\"Helloworld\" →", "\"Helloworld\"\n→", "\"Hello world\" →"));
        assertEquals("a >  1 ||\nb", type("a > 1 || b", "a > 1 ||\nb", "a >  1 || b"));
    }

    @Test
    public void whitespaceAtTheEndsStaysThere()
    {
        assertEquals("\na > 15\n", type("a > 1", "\na > 1\n", "a > 15"));
        assertEquals("\nba > 1\n", type("a > 1", "\na > 1\n", "ba > 1"));
    }

    @Test
    public void severalChangesAtOnceKeepTheLineBreaks()
    {
        assertEquals("a == 1 ||\nb == 2 ||\nc == 3",
                CustomTextFollower.follow("a = 1 || b = 2 || c = 3", "a = 1 ||\nb = 2 ||\nc = 3", "a == 1 || b == 2 || c == 3"));
    }

    @Test
    public void joinedLinesStayJoined()
    {
        assertEquals("a||b||cd", type("a || b || c", "a||b||c", "a || b || cd"));
    }

    @Test
    public void otherCustomTextsDontFollow()
    {
        assertNull(CustomTextFollower.follow("a > 1", "a is big", "a > 2"));
        assertNull(CustomTextFollower.follow("a > 1", "A > 1", "a > 2"));
        assertNull(CustomTextFollower.follow("a > 1", null, "a > 2"));
        assertNull(CustomTextFollower.follow("a > 1", "", "a > 2"));
        assertNull(CustomTextFollower.follow(null, "a > 1", "a > 2"));
        assertNull(CustomTextFollower.follow("a > 1", "a >\n1", null));
        assertNull(CustomTextFollower.follow("a > 1", "a >\n1", ""));
    }

    /** Follows the default texts one by one, as they change while the user types the function. */
    private static String type(String defaultText, String custom, String... newDefaults)
    {
        for (String newDefault : newDefaults) {
            custom = CustomTextFollower.follow(defaultText, custom, newDefault);
            assertEquals(newDefault.replaceAll("\\s", ""), custom.replaceAll("\\s", ""));
            defaultText = newDefault;
        }
        return custom;
    }

}
