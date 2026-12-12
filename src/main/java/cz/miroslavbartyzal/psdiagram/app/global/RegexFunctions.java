package cz.miroslavbartyzal.psdiagram.app.global;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * This class provides a set of string functions for which regular
 * expressions alone fall short.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class RegexFunctions
{

    /**
     * <p>
     * Splits the input string by the given regular expression.
     * Unlike the usual String.split() function, it doesn't lose the parts
     * that matched the given regular expression.</p>
     * <p>
     * The output is formatted so that the odd indexes are the parts of the string that
     * matched the regular expression, and the even indexes are the text between
     * them.</p>
     *
     * @param str the string to split
     * @param regex the regular expression to split the string by
     * @return an array with the split string. The odd indexes are the matches of the regular
     * expression, the even ones the text between them.
     */
    public static String[] splitString(String str, String regex)
    {
        // the odd indexes are the matches
        ArrayList<String> strSplit = new ArrayList<>();
        Matcher matcher = Pattern.compile(regex).matcher(str);
        int lastEndIndex = 0;
        if (matcher.find()) {
            do {
                strSplit.add(str.substring(lastEndIndex, matcher.start()));
                lastEndIndex = matcher.end();
                strSplit.add(str.substring(matcher.start(), lastEndIndex));
            } while (matcher.find());
            if (lastEndIndex < str.length()) {
                strSplit.add(str.substring(lastEndIndex, str.length()));
            }
        } else {
            strSplit.add(str);
        }
        return strSplit.toArray(new String[0]);
    }

    /**
     * This method is the same as the splitString(String str, String regex) method,
     * except that it ignores the content of text enclosed in double quotes.
     *
     * @param str the string to split
     * @param regex the regular expression to split the string by
     * @return an array with the split string. The odd indexes are the matches of the regular
     * expression, the even ones the text between them.
     */
    public static String[] splitStringIgnoreQuotesInsides(String str, String regex)
    {
        // the odd indexes are the matches
        ArrayList<String> strSplit = new ArrayList<>();
        String[] withoutQ = splitString(str, "\"([^\"\\\\]|\\\\.)*\"?");
        String part = "";
        for (int i = 0; i < withoutQ.length; i++) {
            if (i % 2 == 1) {
                part += withoutQ[i];
            } else {
                String[] split = splitString(withoutQ[i], regex);
                for (int j = 0; j < split.length; j++) {
                    if (j % 2 == 0) {
                        part += split[j];
                    } else {
                        strSplit.add(part);
                        part = "";
                        strSplit.add(split[j]);
                    }
                }
            }
        }
        if (!part.equals("")) {
            strSplit.add(part);
        }
        return strSplit.toArray(new String[0]);
    }

    /**
     * <p>
     * Returns the insides of the square brackets from the input text of a variable.</p>
     * <p>
     * The output is formatted so that the odd indexes hold the insides of the brackets
     * and the even indexes hold the rest of the string.</p>
     *
     * @param variable the input text of the variable
     * @return an array with the split string. The odd indexes are the insides of the brackets,
     * the even ones the text between them.
     */
    public static String[] varBracketsInsides(String variable)
    {
        // the insides of the brackets on the odd indexes
        ArrayList<String> strOut = new ArrayList<>();
        int brackets = 0;
        int lastEndIndex = 0;
        for (int i = 1; i <= variable.length(); i++) {
            switch (variable.substring(i - 1, i)) {
                case "[":
                    if (brackets == 0) {
                        strOut.add(variable.substring(lastEndIndex, i));
                        lastEndIndex = i;
                    }
                    brackets++;
                    break;
                case "]":
                    brackets--;
                    if (brackets == 0) {
                        strOut.add(variable.substring(lastEndIndex, i - 1));
                        lastEndIndex = i - 1;
                    }
                    break;
            }
        }
        if (lastEndIndex < variable.length()) {
            strOut.add(variable.substring(lastEndIndex, variable.length()));
        }
        return strOut.toArray(new String[0]);
    }

    /**
     * <p>
     * Returns the insides of any brackets from the input text of a variable.</p>
     * <p>
     * The output is formatted so that the odd indexes hold the insides of the brackets
     * and the even indexes hold the rest of the string.</p>
     *
     * @param variable the input text of the variable
     * @param openingBracket the chosen opening bracket
     * @param closingingBracket the chosen closing bracket
     * @return an array with the split string. The odd indexes are the insides of the brackets,
     * the even ones the text between them.
     */
    public static String[] varBracketsInsides(String variable, String openingBracket,
            String closingingBracket)
    {
        // the insides of the brackets on the odd indexes
        ArrayList<String> strOut = new ArrayList<>();
        int brackets = 0;
        int lastEndIndex = 0;
        for (int i = 1; i <= variable.length(); i++) {
            if (variable.substring(i - 1, i).equals(openingBracket)) {
                if (brackets == 0) {
                    strOut.add(variable.substring(lastEndIndex, i));
                    lastEndIndex = i;
                }
                brackets++;
            } else if (variable.substring(i - 1, i).equals(closingingBracket)) {
                brackets--;
                if (brackets == 0) {
                    strOut.add(variable.substring(lastEndIndex, i - 1));
                    lastEndIndex = i - 1;
                }
            }
        }
        if (lastEndIndex < variable.length()) {
            strOut.add(variable.substring(lastEndIndex, variable.length()));
        }
        return strOut.toArray(new String[0]);
    }

    /**
     * <p>
     * Returns an array holding the inner elements of square brackets,
     * separated
     * by commas.</p>
     * <p>
     * The method goes through the input string until it reaches the first opening
     * square bracket ("[") and keeps scanning the string until it reaches
     * the closing character of the same bracket ("]"). The method handles nested
     * brackets.</p>
     *
     * @param arrayVariable the array variable
     * @return an array holding the inner elements of the square brackets, separated
     * by commas
     */
    public static String[] getBracketElements(String arrayVariable)
    {
        ArrayList<String> strOut = new ArrayList<>();
        int brackets = 0;
        int lastEndIndex = 0;
        boolean quote = false;
        for (int i = 1; i <= arrayVariable.length(); i++) {
            switch (arrayVariable.substring(i - 1, i)) {
                case "[":
                    if (!quote) {
                        if (brackets == 0) {
                            lastEndIndex = i;
                        }
                        brackets++;
                    }
                    break;
                case "]":
                    if (!quote) {
                        brackets--;
                        if (brackets == 0) {
                            strOut.add(arrayVariable.substring(lastEndIndex, i - 1).trim());
                            return strOut.toArray(new String[0]);
                        }
                    }
                    break;
                case ",":
                    if (!quote) {
                        if (brackets == 1) {
                            strOut.add(arrayVariable.substring(lastEndIndex, i - 1).trim());
                            lastEndIndex = i;
                        }
                    }
                    break;
                case "\\":
                    i++; // an escaped character, e.g. a quote, has no meaning of its own
                    break;
                case "\"":
                    quote = !quote;
                    break;
            }
        }
        return strOut.toArray(new String[0]);
    }

    /**
     * <p>
     * Splits the input string around any methods.</p>
     * <p>
     * The output is formatted so that the odd indexes are the parts of the string that
     * contain methods, and the even indexes are the text between them.</p>
     * <p/>
     * @param value the input text, potentially containing methods
     * @return an array with the split string. The odd indexes are the methods, the even ones the text
     * between them.
     */
    public static String[] splitByMethods(String value)
    { // value must already be stripped of quotes
        // methods on the odd indexes
        String functionRegex = "([a-zA-Z\\_\\$][a-zA-Z0-9\\_\\$]*\\.)*[a-zA-Z\\_\\$][a-zA-Z0-9\\_\\$]*\\(.*\\)";
        ArrayList<String> strOut = new ArrayList<>();
        int brackets = 0;
        int lastEndIndex = 0;
        Matcher matcher = Pattern.compile(functionRegex).matcher(value);

        while (matcher.find()) {
            //int index = value.substring(lastEndIndex).replaceFirst(functionRegex, "←").indexOf("←");
            int index = lastEndIndex + matcher.start();
            strOut.add(value.substring(lastEndIndex, index));
            lastEndIndex = index;
            outer:
            for (int i = lastEndIndex + 1; i <= value.length(); i++) {
                switch (value.substring(i - 1, i)) {
                    case "(":
                        brackets++;
                        break;
                    case ")":
                        brackets--;
                        if (brackets == 0) {
                            strOut.add(value.substring(lastEndIndex, i));
                            lastEndIndex = i;
                            break outer;
                        }
                        break;
                }
            }
            matcher = Pattern.compile(functionRegex).matcher(value.substring(lastEndIndex));
        }
        if (lastEndIndex < value.length()) {
            strOut.add(value.substring(lastEndIndex, value.length()));
        }
        return strOut.toArray(new String[strOut.size()]);
    }

}
