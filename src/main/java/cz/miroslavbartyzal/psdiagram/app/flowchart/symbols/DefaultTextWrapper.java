package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Adds line breaks to a long default text of a symbol, so that the symbol doesn't grow uncomfortably big. Reading well
 * comes first: every line break has a penalty by how much it hurts the reading, and a break is worth it only when it
 * saves enough of the size above {@link #COMFORTABLE_SIZE}. So a text stays on one line while its symbol is only a little bigger.
 */
public final class DefaultTextWrapper
{

    /**
     * A symbol up to this size (the square root of its area) needs no line breaks. It is 178 x 118 for most symbols and
     * 205 x 103 for the IO symbol; the smallest symbols have the size of 61 and 64.
     */
    static final double COMFORTABLE_SIZE = 145;
    /** The penalty of a symbol twice as big as the comfortable one. */
    private static final double SIZE_PENALTY = 25;
    /** The penalty of a too big message on one line: a message reads well on two lines, so it breaks sooner than a formula. */
    private static final double ONE_LINE_MESSAGE = 1;

    // the penalties of a line break at the given place
    private static final double OR = 1;
    private static final double ASSIGNMENT = 1.1;
    private static final double AND = 1.2;
    private static final double ESCAPED_NEW_LINE = 0.3;
    private static final double TEXT_CONCATENATION = 1.3;
    private static final double PLUS_MINUS = 1.5;
    private static final double COMMA = 1.5;
    private static final double SENTENCE = 2;
    private static final double COMPARISON = 2.5;
    private static final double WORD = 2.5;
    private static final double SHORT_WORD = 6;
    private static final double MULTIPLICATION = 4;
    private static final double RANGE = 4;
    /** Each level of brackets multiplies the penalty, so the outermost operators break first. */
    private static final double BRACKET_DEPTH = 2.2;
    /**
     * Added to a break that leaves a short piece between itself and its bracket or the end of the text: "-50)" or "+1"
     * doesn't read well on its own line. The target of an assignment ("x ←"), the first argument before a comma and
     * the pieces of a concatenation are fine on their own.
     */
    private static final double SHORT_PIECE = 3;
    /** The most characters of a short piece, without spaces and arrows. */
    private static final int SHORT_PIECE_LENGTH = 3;

    // the state of this process; the settings in memory can change when another instance saves its own
    private static boolean enabled = SettingsHolder.settings.isWrapDefaultTexts();

    private DefaultTextWrapper()
    {
    }

    /**
     * @return true when the long default texts get line breaks
     */
    public static boolean isEnabled()
    {
        return enabled;
    }

    /**
     * @param enabled true if the long default texts should get line breaks; the caller sets the default texts of the
     * symbols again
     */
    public static void setEnabled(boolean enabled)
    {
        DefaultTextWrapper.enabled = enabled;
    }

    /**
     * Adds line breaks to the text when its symbol would be too big.
     *
     * @param text the default text, on one line
     * @param symbolSize gives the size of the symbol (the square root of its area) with the given text inside
     * @return the text with line breaks, or the same text when it needs none or has some already
     */
    static String wrap(String text, ToDoubleFunction<String> symbolSize)
    {
        if (text == null || text.indexOf('\n') >= 0) {
            return text;
        }
        double bestSize = symbolSize.applyAsDouble(text);
        if (bestSize <= COMFORTABLE_SIZE) {
            return text;
        }
        String best = text;
        double bestPenalty = sizePenalty(bestSize) + (isMessage(text) ? ONE_LINE_MESSAGE : 0);
        List<Break> breaks = findBreaks(text);
        Set<String> measured = new HashSet<>();
        measured.add(text);
        for (int maxLength : lineLengths(text, breaks)) {
            Wrapping wrapping = wrap(text, breaks, maxLength);
            if (wrapping != null && measured.add(wrapping.text)) {
                double size = symbolSize.applyAsDouble(wrapping.text);
                double penalty = wrapping.penalty + sizePenalty(size);
                if (penalty < bestPenalty - 1e-9 || (penalty < bestPenalty + 1e-9 && size < bestSize)) {
                    best = wrapping.text;
                    bestPenalty = penalty;
                    bestSize = size;
                }
            }
        }
        return best;
    }

    /** @return true when the text is only one quoted text, possibly with the arrow of an output */
    private static boolean isMessage(String text)
    {
        if (!text.startsWith("\"")) {
            return false;
        }
        String rest = text.substring(stringLength(text, 0)).trim();
        return rest.isEmpty() || rest.equals("→");
    }

    private static double sizePenalty(double size)
    {
        return Math.max(0, size / COMFORTABLE_SIZE - 1) * SIZE_PENALTY;
    }

    /**
     * @return the lengths of all the lines that the breaks can create (the font of the symbols is monospaced)
     */
    private static Set<Integer> lineLengths(String text, List<Break> breaks)
    {
        Set<Integer> lengths = new HashSet<>();
        for (int from = -1; from < breaks.size(); from++) {
            for (int to = from + 1; to <= breaks.size(); to++) {
                lengths.add(lineLength(text, breaks, from, to));
            }
        }
        return lengths;
    }

    /**
     * @param from the index of the break before the line, -1 for the start of the text
     * @param to the index of the break after the line, the number of breaks for the end of the text
     */
    private static int lineLength(String text, List<Break> breaks, int from, int to)
    {
        int start = from < 0 ? 0 : breaks.get(from).nextLine;
        int end = to == breaks.size() ? text.length() : breaks.get(to).lineEnd;
        return end - start;
    }

    /**
     * Finds the line breaks with the lowest total penalty that keep every line within the given length. Of equal ones,
     * the most even lines win.
     *
     * @return the wrapped text, or null when the text can't be wrapped to the length
     */
    private static Wrapping wrap(String text, List<Break> breaks, int maxLength)
    {
        int count = breaks.size();
        double[] penalties = new double[count + 1]; // the best penalty of the text up to the break (count = the whole text)
        long[] unevenness = new long[count + 1];
        int[] previous = new int[count + 1];
        for (int to = 0; to <= count; to++) {
            penalties[to] = Double.POSITIVE_INFINITY;
            double own = to == count ? 0 : breaks.get(to).penalty;
            for (int from = to - 1; from >= -1; from--) {
                long length = lineLength(text, breaks, from, to);
                if (length > maxLength) {
                    break; // an earlier start only makes the line longer
                }
                double penalty = own + (from < 0 ? 0 : penalties[from]);
                long uneven = length * length + (from < 0 ? 0 : unevenness[from]);
                if (penalty < penalties[to] - 1e-9 || (penalty < penalties[to] + 1e-9 && uneven < unevenness[to])) {
                    penalties[to] = penalty;
                    unevenness[to] = uneven;
                    previous[to] = from;
                }
            }
        }
        if (Double.isInfinite(penalties[count])) {
            return null;
        }

        StringBuilder wrapped = new StringBuilder(text);
        for (int i = previous[count]; i >= 0; i = previous[i]) {
            wrapped.replace(breaks.get(i).lineEnd, breaks.get(i).nextLine, "\n");
        }
        return new Wrapping(wrapped.toString(), penalties[count]);
    }

    /**
     * Finds the places where the text can be broken. The text is a display text (with ←, →, ≠, ¬...) and it can be
     * incomplete while the user is typing, so it is only scanned, not parsed.
     */
    private static List<Break> findBreaks(String text)
    {
        List<Break> breaks = new ArrayList<>();
        Deque<Integer> openings = new ArrayDeque<>(); // the indexes of the open brackets
        int[] closings = new int[text.length()]; // the index of the closing bracket for the index of an opening one
        Arrays.fill(closings, text.length());
        boolean afterOperand = false; // tells a binary plus or minus from a unary one
        boolean afterString = false;
        boolean afterName = false;
        boolean spaced = false;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                spaced = true;
                i++;
                continue;
            }
            int depth = openings.size();
            int opening = openings.isEmpty() ? -1 : openings.peek();
            int length = 1;
            boolean operand = false;
            boolean string = false;
            boolean name = false;
            switch (c) {
                case '"':
                    length = stringLength(text, i);
                    addStringBreaks(breaks, text, i, i + length, depth);
                    operand = true;
                    string = true;
                    break;
                case '(':
                case '[':
                case '{':
                    openings.push(i);
                    break;
                case ')':
                case ']':
                case '}':
                    if (!openings.isEmpty()) {
                        closings[openings.pop()] = i;
                    }
                    operand = true;
                    break;
                case '←':
                    addBreak(breaks, text, i + 1, ASSIGNMENT, depth, opening, false);
                    break;
                case ',':
                    addBreak(breaks, text, i + 1, COMMA, depth, opening, false);
                    break;
                case '|':
                case '&':
                    length = operatorLength(text, i, c);
                    addBreak(breaks, text, i, c == '|' ? OR : AND, depth, opening, true);
                    break;
                case '+':
                case '-':
                    if (afterOperand) {
                        boolean concatenation = c == '+' && (afterString || nextIsString(text, i + 1));
                        addBreak(breaks, text, i, concatenation ? TEXT_CONCATENATION : PLUS_MINUS, depth,
                                concatenation ? Break.ANY_PIECES : opening, true);
                    }
                    break;
                case '<':
                case '>':
                case '=':
                case '≤':
                case '≥':
                case '≠':
                    addBreak(breaks, text, i, COMPARISON, depth, opening, true);
                    break;
                case '*':
                case '/':
                case '%':
                    length = c == '/' ? operatorLength(text, i, c) : 1;
                    addBreak(breaks, text, i, MULTIPLICATION, depth, opening, true);
                    break;
                case '.':
                    if (text.startsWith("..", i)) {
                        length = 2;
                        addBreak(breaks, text, i, RANGE, depth, opening, true);
                    }
                    break;
                case '¬':
                case '!':
                case '→':
                    break;
                default: // a name or a number
                    while (i + length < text.length() && Character.isJavaIdentifierPart(text.charAt(i + length))) {
                        length++;
                    }
                    if (afterName && spaced) { // words that aren't a command: "Send the report"
                        addBreak(breaks, text, i, isOneLetterBefore(text, i) ? SHORT_WORD : WORD, depth, opening, true);
                    }
                    operand = true;
                    name = true;
            }
            afterOperand = operand;
            afterString = string;
            afterName = name;
            spaced = false;
            i += length;
        }
        return addShortPiecePenalties(text, breaks, closings);
    }

    /** @return true when the word before the spaces in front of the index is one letter, like "a" or "v" */
    private static boolean isOneLetterBefore(String text, int index)
    {
        int end = index;
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return end >= 1 && Character.isLetter(text.charAt(end - 1))
                && (end == 1 || !Character.isJavaIdentifierPart(text.charAt(end - 2)));
    }

    /**
     * @param closings the index of the closing bracket for the index of an opening one, the length of the text when
     * the bracket isn't closed
     * @return the breaks, with {@link #SHORT_PIECE} added to those that leave a short piece before or after them
     */
    private static List<Break> addShortPiecePenalties(String text, List<Break> breaks, int[] closings)
    {
        List<Break> result = new ArrayList<>(breaks.size());
        for (Break b : breaks) {
            boolean shortPiece = false;
            if (b.opening != Break.ANY_PIECES) {
                int end = b.opening < 0 ? text.length() : closings[b.opening];
                shortPiece = (b.checkBefore && pieceLength(text, b.opening + 1, b.lineEnd) <= SHORT_PIECE_LENGTH)
                        || pieceLength(text, b.nextLine, end) <= SHORT_PIECE_LENGTH;
            }
            result.add(shortPiece ? new Break(b.lineEnd, b.nextLine, b.penalty + SHORT_PIECE, b.opening, b.checkBefore) : b);
        }
        return result;
    }

    /** @return the number of characters between the indexes, without spaces and arrows */
    private static int pieceLength(String text, int from, int to)
    {
        int length = 0;
        for (int i = from; i < to; i++) {
            char c = text.charAt(i);
            if (!Character.isWhitespace(c) && c != '←' && c != '→') {
                length++;
            }
        }
        return length;
    }

    /** @return 2 for a doubled operator (||, &amp;&amp;, //), otherwise 1 */
    private static int operatorLength(String text, int index, char operator)
    {
        return index + 1 < text.length() && text.charAt(index + 1) == operator ? 2 : 1;
    }

    private static boolean nextIsString(String text, int index)
    {
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index < text.length() && text.charAt(index) == '"';
    }

    /** @return the length of the quoted text that starts at the index, up to the end of the text when it isn't closed */
    private static int stringLength(String text, int start)
    {
        for (int i = start + 1; i < text.length(); i++) {
            if (text.charAt(i) == '\\') {
                i++;
            } else if (text.charAt(i) == '"') {
                return i + 1 - start;
            }
        }
        return text.length() - start;
    }

    /**
     * Adds the breaks between the words of a quoted text, and after the commas of a list without spaces ("2,4,6,8").
     * The spaces belong to the text, so they stay at the end of the line.
     */
    private static void addStringBreaks(List<Break> breaks, String text, int start, int end, int depth)
    {
        int wordStart = start + 1;
        boolean hasWord = false; // punctuation at the start (", ") belongs to the first word
        boolean list = tightCommas(text, start, end) >= 2; // one comma can be a decimal one: "3,14"
        for (int i = start + 1; i < end - 1; i++) {
            char c = text.charAt(i);
            double penalty = -1;
            hasWord |= Character.isLetterOrDigit(c);
            if (c == '\\') {
                i++;
                if (text.charAt(i) == 'n') {
                    penalty = ESCAPED_NEW_LINE;
                }
            } else if (c == ',' && list && hasWord && isTightComma(text, i)) {
                penalty = WORD;
            } else if (c == ' ' && text.charAt(i + 1) != ' ' && hasWord) {
                boolean shortWord = i - wordStart == 1 && Character.isLetter(text.charAt(wordStart));
                if (shortWord && !isListedLetter(text, wordStart) || isListedLetter(text, i + 1)) {
                    penalty = SHORT_WORD; // "a", "v"... belong to the next word, and "a, b, c" stays together
                } else if (i > wordStart) {
                    penalty = ".,:;?!".indexOf(text.charAt(i - 1)) >= 0 ? SENTENCE : WORD;
                }
            }
            if (penalty > 0 && i + 1 < end - 1) { // the closing quotation mark doesn't stand alone
                breaks.add(new Break(i + 1, i + 1, penalty(penalty, depth), Break.ANY_PIECES, false));
            }
            if (c == ' ' || penalty > 0) {
                wordStart = i + 1;
            }
        }
    }

    /** @return the number of commas in the quoted text that a letter or a digit follows */
    private static int tightCommas(String text, int start, int end)
    {
        int count = 0;
        for (int i = start + 1; i < end - 1; i++) {
            if (text.charAt(i) == ',' && isTightComma(text, i)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isTightComma(String text, int index)
    {
        return index + 1 < text.length() && Character.isLetterOrDigit(text.charAt(index + 1));
    }

    /** @return true when a single letter is at the index, as a part of a list ("a, b, c") */
    private static boolean isListedLetter(String text, int index)
    {
        if (index + 1 >= text.length() || !Character.isLetter(text.charAt(index))
                || Character.isLetterOrDigit(text.charAt(index + 1))) {
            return false;
        }
        boolean afterListed = index >= 4 && text.charAt(index - 2) == ',' && Character.isLetter(text.charAt(index - 3))
                && !Character.isLetterOrDigit(text.charAt(index - 4));
        return text.charAt(index + 1) == ',' || afterListed;
    }

    /**
     * Adds a break at the index; the spaces around it disappear.
     *
     * @param opening the index of the bracket that the break is in, -1 for none, {@link Break#ANY_PIECES} when the
     * pieces can be short
     * @param checkBefore false when the piece before the break can be short (the target of an assignment, an argument)
     */
    private static void addBreak(List<Break> breaks, String text, int index, double penalty, int depth, int opening,
            boolean checkBefore)
    {
        int lineEnd = index;
        while (lineEnd > 0 && Character.isWhitespace(text.charAt(lineEnd - 1))) {
            lineEnd--;
        }
        int nextLine = index;
        while (nextLine < text.length() && Character.isWhitespace(text.charAt(nextLine))) {
            nextLine++;
        }
        if (lineEnd > 0 && nextLine < text.length() && text.charAt(nextLine) != '→') {
            breaks.add(new Break(lineEnd, nextLine, penalty(penalty, depth), opening, checkBefore));
        }
    }

    private static double penalty(double penalty, int depth)
    {
        return penalty * Math.pow(BRACKET_DEPTH, depth);
    }

    /** A place where the text can be broken. */
    private static final class Break
    {

        /**
         * The opening of a break whose pieces read well however short they are: in a quoted text, or a concatenation
         * ("The maximum is " + m).
         */
        private static final int ANY_PIECES = -2;

        private final int lineEnd; // the index after the last character of the line
        private final int nextLine; // the index of the first character of the next line
        private final double penalty;
        private final int opening; // the index of the bracket that the break is in, -1 for none, or ANY_PIECES
        private final boolean checkBefore; // false when the piece before the break can be short

        private Break(int lineEnd, int nextLine, double penalty, int opening, boolean checkBefore)
        {
            this.lineEnd = lineEnd;
            this.nextLine = nextLine;
            this.penalty = penalty;
            this.opening = opening;
            this.checkBefore = checkBefore;
        }

    }

    private static final class Wrapping
    {

        private final String text;
        private final double penalty;

        private Wrapping(String text, double penalty)
        {
            this.text = text;
            this.penalty = penalty;
        }

    }

}
