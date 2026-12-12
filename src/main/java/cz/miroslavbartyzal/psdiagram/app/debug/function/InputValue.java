package cz.miroslavbartyzal.psdiagram.app.debug.function;

import cz.miroslavbartyzal.psdiagram.app.parser.psd.AntlrPsdParser;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PsdParser;

/**
 * Decides what value the text typed into the input dialog stands for.
 * <p>
 * Text can be typed without quotes. A number, true, false, null, an array of constants and a text in quotes have the same
 * meaning as in an expression; anything else is a string that holds exactly what the user typed.
 */
final class InputValue
{

    private static final PsdParser PARSER = new AntlrPsdParser();
    private static final String NUMBER = "[+-]?(0|[1-9][0-9]*)(\\.[0-9]+)?";
    private static final String QUOTED_STRING = "\"([^\"\\\\]|\\\\[tbnrf\"'\\\\])*+\"";

    private InputValue()
    {
    }

    /**
     * @param input the text the user typed into the input dialog
     * @return the JavaScript constant of the typed value
     */
    static String toJavaScript(String input)
    {
        String trimmed = input.trim();
        if (trimmed.matches(NUMBER) || trimmed.matches("true|false|null") || trimmed.matches(QUOTED_STRING)
                || (trimmed.startsWith("[") && PARSER.parseConstantArray(trimmed))) {
            return trimmed;
        }
        return "\"" + input.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

}
