package cz.miroslavbartyzal.psdiagram.app.debug.function;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;
import org.junit.Test;

/**
 * Checks what value the text typed into the input dialog becomes, how it is stored by the script, and how the output
 * dialog shows it.
 */
public class InputValueTest
{

    @Test
    public void numbersAreNumbers() throws Exception
    {
        assertStored("5", "5");
        assertStored("+5", "5");
        assertStored("-3.5", "-3.5");
        assertStored("-0.5", "-0.5");
        assertStored("0", "0");
        assertStored(" 5 ", "5");
    }

    @Test
    public void booleansAndNullAreConstants() throws Exception
    {
        assertStored("true", "true");
        assertStored("false", "false");
        assertStored(" true ", "true");
        assertStored("null", "null");
    }

    @Test
    public void constantArraysAreArrays() throws Exception
    {
        assertStored("[]", "[]");
        assertStored("[1, -2.5]", "[1, -2.5]");
        assertStored("[1, \"a\", true, null]", "[1, \"a\", true, null]");
        assertStored("[[1, 2], [3, 4]]", "[[1, 2], [3, 4]]");
        assertStored("[[], [[1]]]", "[[], [[1]]]");
    }

    @Test
    public void quotedTextIsReadAsInAnExpression() throws Exception
    {
        assertText("\"5\"", "5");
        assertText("\"true\"", "true");
        assertText("\"\"", "");
        assertText(" \" a \" ", " a ");
        assertText("\"a\\nb\"", "a\nb");
        assertText("\"say \\\"hi\\\"\"", "say \"hi\"");
        assertText("\"C:\\\\users\"", "C:\\users");
    }

    @Test
    public void anythingElseIsTextExactlyAsTyped() throws Exception
    {
        String[] inputs = {"", " ", "hello", " two  words ", "it's", "\u017elu\u0165ou\u010dk\u00fd",
            "say \"hi\"", "\"abc", "\"a\"b\"", "\"bad \\q\"", "\"",
            "C:\\temp", "C:\\users", "C:\\x41", "a\\nb", "ends with \\", "\\",
            "007", "5.", ".5", "1e3", "5,3", "1,000", "1,2,3", "1 2",
            "True", "Null", "undefined", "a + 1",
            "[a]", "[yes, no]", "[1,]", "[,]", "[[1], x]", "[1", "[1] + 1", "[5.]", "[1][0]"};
        for (String input : inputs) {
            assertText(input, input);
        }
    }

    @Test
    public void storesIntoAnArrayItem() throws Exception
    {
        HashMap<String, String> variables = new HashMap<>();
        variables.put("a", "[1, 2]");
        String[] storedValue = new String[1];
        HashMap<String, String> updated = ElementFunctionBed.doSymbolScript(variables,
                ElementFunctionBed.getInputScript("a[1]", "hello"), storedValue, true);
        assertEquals("[1, \"hello\"]", updated.get("a"));
        assertEquals("\"hello\"", storedValue[0]);
    }

    @Test
    public void arraysWithEmptyItemsAndSelfReferencesAreStored() throws Exception
    {
        assertEquals("[, , 1]", run("var a = []; a[2] = 1;"));
        assertEquals("[1, , ]", run("var a = [1]; a.length = 2;"));
        assertEquals("[[1, 2], [1, 2]]", run("var b = [1, 2]; var a = [b, b];"));
        assertEquals("[1, []]", run("var a = [1]; a[1] = a;"));
    }

    private static String run(String script) throws Exception
    {
        return ElementFunctionBed.doSymbolScript(new HashMap<>(), script, null, true).get("a");
    }

    private static void assertText(String input, String expectedText) throws Exception
    {
        String stored = store(input);
        assertEquals("is a string: " + input, '"', stored.charAt(0));
        assertEquals("output of " + input, expectedText, ElementFunctionBed.getOutputText(stored));
    }

    private static void assertStored(String input, String expected) throws Exception
    {
        assertEquals("stored value of " + input, expected, store(input));
    }

    /**
     * Stores the input in a variable and passes the variable through one more script, the way the next symbol gets it.
     */
    private static String store(String input) throws Exception
    {
        String[] storedValue = new String[1];
        HashMap<String, String> variables = ElementFunctionBed.doSymbolScript(new HashMap<>(),
                ElementFunctionBed.getInputScript("a", input), storedValue, false);
        assertEquals("text above the symbol for " + input, variables.get("a"), storedValue[0]);

        String[] nextValue = new String[1];
        ElementFunctionBed.doSymbolScript(variables, "_extraRet_[0] = myUneval(a);", nextValue, false);
        assertEquals("value in the next symbol for " + input, storedValue[0], nextValue[0]);
        return storedValue[0];
    }

}
