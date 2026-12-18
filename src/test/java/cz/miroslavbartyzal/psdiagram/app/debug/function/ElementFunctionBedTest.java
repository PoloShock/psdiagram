package cz.miroslavbartyzal.psdiagram.app.debug.function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import org.junit.Test;

/**
 * Checks the message shown when a symbol function can't be evaluated.
 */
public class ElementFunctionBedTest
{

    @Test
    public void aVariableWithoutValueIsNamed()
    {
        assertVariable("A", "A > 0");
        assertVariable("b", "a + b");
        assertVariable("list", "list[0]");
        assertVariable("i", "m[i]");
        assertVariable("s", "s.length");
        assertVariable("x", "Math.abs(x)");
    }

    @Test
    public void otherErrorsGetTheGeneralMessage()
    {
        assertGeneral("m[5][0]");
        assertGeneral("foo(1)");
        assertGeneral("foo (a)");
        assertGeneral("a.foo()");
        assertGeneral("a(1)");
    }

    @Test
    public void theNameIsFoundInAnyLanguageOfRhino()
    {
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : new Locale[]{Locale.ENGLISH, Locale.FRENCH, new Locale("cs")}) {
                Locale.setDefault(locale);
                assertVariable("A", "A > 0");
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    private static void assertVariable(String name, String expression)
    {
        assertEquals(expression, I18n.tr("debug.variableWithoutValue.message", name), message(expression));
    }

    private static void assertGeneral(String expression)
    {
        assertEquals(expression, I18n.tr("debug.evaluationFailed.message"), message(expression));
    }

    private static String message(String expression)
    {
        HashMap<String, String> variables = new HashMap<>();
        variables.put("a", "0");
        variables.put("m", "[[1]]");
        RuntimeException error = assertThrows(expression, RuntimeException.class, () -> ElementFunctionBed.doSymbolScript(
                variables, "_extraRet_[0] = myUneval(" + expression + ");", new String[1], false));
        return ElementFunctionBed.getErrorMessage(error, Collections.singletonMap("condition", expression));
    }

}
