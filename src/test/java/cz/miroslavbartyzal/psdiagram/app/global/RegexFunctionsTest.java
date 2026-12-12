package cz.miroslavbartyzal.psdiagram.app.global;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class RegexFunctionsTest
{

    @Test
    public void bracketElementsOfAnArray()
    {
        assertElements("[1, \"a, b\", [2, 3]]", "1", "\"a, b\"", "[2, 3]");
        assertElements("[\"a\\\", b\", 2]", "\"a\\\", b\"", "2");
        assertElements("[\"C:\\\\\", 2]", "\"C:\\\\\"", "2");
    }

    @Test
    public void textWithBracketsHasNoElements()
    {
        assertElements("\"[1, 2]\"");
        assertElements("\"a\\\" [b]\"");
    }

    private static void assertElements(String value, String... expected)
    {
        assertArrayEquals(value, expected, RegexFunctions.getBracketElements(value));
    }

}