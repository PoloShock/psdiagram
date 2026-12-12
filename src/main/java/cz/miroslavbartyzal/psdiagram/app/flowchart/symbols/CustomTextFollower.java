package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import java.util.Arrays;

/**
 * Keeps a custom text up to date with the symbol function when the user changed only the whitespace of the default
 * text, e.g. placed the line breaks elsewhere. The text follows the new default text and the user's whitespace stays.
 */
public final class CustomTextFollower
{

    /** Whitespace next to an edit stays after these characters; after other ones it stays before the following text. */
    private static final String OPERATORS = "|&+-*/%<>=≤≥≠←,([{";
    /** Operators that have an operand on both sides, so whitespace between two of them belongs to the second one. */
    private static final String BINARY_OPERATORS = "|&+*/%<>=≤≥≠";
    /** Characters that can continue an operator, as in {@code >=}. */
    private static final String OPERATOR_ENDS = "|&=";
    /** The longest part of the texts (the product of both lengths) that is compared character by character. */
    private static final int MAX_COMPARED = 4_000_000;

    private CustomTextFollower()
    {
    }

    /**
     * Updates a custom text to a new default text.
     *
     * @param oldDefault the default text that the custom text was made from
     * @param custom the custom text
     * @param newDefault the new default text
     * @return the new default text with the user's whitespace, or null when the custom text doesn't follow the default
     * one: they differ by more than whitespace, or one of the texts is empty
     */
    public static String follow(String oldDefault, String custom, String newDefault)
    {
        if (isBlank(oldDefault) || isBlank(custom) || isBlank(newDefault)) {
            return null;
        }
        Text oldText = new Text(oldDefault);
        Text customText = new Text(custom);
        if (!oldText.characters.equals(customText.characters)) {
            return null;
        }
        Text newText = new Text(newDefault);
        int oldCount = oldText.characters.length();
        int newCount = newText.characters.length();
        int[] kept = findKeptCharacters(oldDefault, newDefault, oldText, newText);

        // go through the places between two neighbouring kept characters; the start and the end of the text count as kept
        int oldFrom = -1;
        int newFrom = -1;
        for (int newTo = 0; newTo <= newCount; newTo++) {
            int oldTo = newTo == newCount ? oldCount : kept[newTo];
            if (oldTo >= 0) {
                placeWhitespace(oldText, customText, newText, oldFrom + 1, oldTo, newFrom + 1, newTo);
                oldFrom = oldTo;
                newFrom = newTo;
            }
        }
        return newText.toString();
    }

    private static boolean isBlank(String text)
    {
        return text == null || text.trim().isEmpty();
    }

    /**
     * Puts the user's whitespace between two kept characters of the new text. The indices are those of the gaps, see
     * {@link Text#gaps}; there is more than one gap when something was deleted from or inserted between the characters.
     */
    private static void placeWhitespace(Text oldText, Text customText, Text newText, int oldFirst, int oldLast,
            int newFirst, int newLast)
    {
        boolean firstEdited = !customText.gaps[oldFirst].equals(oldText.gaps[oldFirst]);
        boolean lastEdited = !customText.gaps[oldLast].equals(oldText.gaps[oldLast]);
        if (!firstEdited && !lastEdited) {
            return;
        }
        if (oldFirst == oldLast) {
            if (newFirst == newLast) {
                newText.gaps[newFirst] = customText.gaps[oldFirst];
            } else {
                splitWhitespace(oldText, customText.gaps[oldFirst], newText, oldFirst, newFirst, newLast);
            }
        } else if (newFirst == newLast) {
            if (newText.gaps[newFirst].equals(oldText.gaps[oldFirst] + oldText.gaps[oldLast])) {
                // keeping both parts tells where the whitespace belongs when the user types a replacement
                newText.gaps[newFirst] = customText.gaps[oldFirst] + customText.gaps[oldLast];
            } else {
                newText.gaps[newFirst] = customText.gaps[lastEdited ? oldLast : oldFirst];
            }
        } else {
            if (firstEdited) {
                newText.gaps[newFirst] = customText.gaps[oldFirst];
            }
            if (lastEdited) {
                newText.gaps[newLast] = customText.gaps[oldLast];
            }
        }
    }

    /**
     * Places the user's whitespace around a text inserted into it: before the inserted text, or after it.
     */
    private static void splitWhitespace(Text oldText, String whitespace, Text newText, int oldGap, int newFirst,
            int newLast)
    {
        String before = newText.gaps[newFirst];
        String after = newText.gaps[newLast];
        boolean atEnd = oldGap == oldText.characters.length();
        boolean afterOperator = belongsAfterOperator(oldText, oldGap, atEnd)
                && !(before.isEmpty() && OPERATOR_ENDS.indexOf(newText.characters.charAt(newFirst)) >= 0);
        if (atEnd && afterOperator) { // the operand after the operator is being typed
            newText.gaps[newFirst] = whitespace;
            return;
        }
        boolean sameBefore = before.equals(oldText.gaps[oldGap]);
        boolean sameAfter = after.equals(oldText.gaps[oldGap]);
        if (sameBefore != sameAfter) {
            newText.gaps[sameBefore ? newFirst : newLast] = whitespace;
            return;
        }
        boolean startsWithBefore = whitespace.startsWith(before);
        boolean endsWithAfter = whitespace.endsWith(after);
        if (startsWithBefore && !endsWithAfter) {
            newText.gaps[newLast] = whitespace.substring(before.length());
        } else if (endsWithAfter && !startsWithBefore) {
            newText.gaps[newFirst] = whitespace.substring(0, whitespace.length() - after.length());
        } else {
            newText.gaps[afterOperator ? newFirst : newLast] = whitespace;
        }
    }

    private static boolean belongsAfterOperator(Text text, int gap, boolean atEnd)
    {
        return gap == 0 || OPERATORS.indexOf(text.characters.charAt(gap - 1)) >= 0
                && (atEnd || BINARY_OPERATORS.indexOf(text.characters.charAt(gap)) < 0);
    }

    /**
     * Compares the default texts, including their spaces: in "Hello world" → "Hellow world" the first "w" is the new one.
     *
     * @return for each non-whitespace character of the new text, its index among those of the old text, or -1 for a new one
     */
    private static int[] findKeptCharacters(String oldDefault, String newDefault, Text oldText, Text newText)
    {
        int[] kept = new int[newText.characters.length()];
        Arrays.fill(kept, -1);

        int oldEnd = oldDefault.length();
        int newEnd = newDefault.length();
        int start = 0;
        while (start < oldEnd && start < newEnd && oldDefault.charAt(start) == newDefault.charAt(start)) {
            keep(kept, oldText, newText, start, start);
            start++;
        }
        while (oldEnd > start && newEnd > start && oldDefault.charAt(oldEnd - 1) == newDefault.charAt(newEnd - 1)) {
            oldEnd--;
            newEnd--;
            keep(kept, oldText, newText, oldEnd, newEnd);
        }

        int oldLength = oldEnd - start;
        int newLength = newEnd - start;
        if ((long) oldLength * newLength > MAX_COMPARED) {
            return kept;
        }
        // the longest common subsequence of the rest; common[i][j] is its length for the texts from i and j on
        int[][] common = new int[oldLength + 1][newLength + 1];
        for (int i = oldLength - 1; i >= 0; i--) {
            for (int j = newLength - 1; j >= 0; j--) {
                common[i][j] = oldDefault.charAt(start + i) == newDefault.charAt(start + j)
                        ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        while (i < oldLength && j < newLength) {
            if (oldDefault.charAt(start + i) == newDefault.charAt(start + j)) {
                keep(kept, oldText, newText, start + i, start + j);
                i++;
                j++;
            } else if (common[i + 1][j] >= common[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
        return kept;
    }

    private static void keep(int[] kept, Text oldText, Text newText, int oldIndex, int newIndex)
    {
        if (newText.order[newIndex] >= 0) {
            kept[newText.order[newIndex]] = oldText.order[oldIndex];
        }
    }

    /** A text divided into its non-whitespace characters and the whitespace between them. */
    private static final class Text
    {

        private final String characters;
        private final String[] gaps; // the whitespace before each of the characters, and after the last one
        private final int[] order; // for each index of the text, the index in the characters, -1 for whitespace

        private Text(String text)
        {
            StringBuilder nonWhitespace = new StringBuilder();
            order = new int[text.length()];
            for (int i = 0; i < text.length(); i++) {
                if (Character.isWhitespace(text.charAt(i))) {
                    order[i] = -1;
                } else {
                    order[i] = nonWhitespace.length();
                    nonWhitespace.append(text.charAt(i));
                }
            }
            characters = nonWhitespace.toString();
            gaps = new String[characters.length() + 1];
            int gapStart = 0;
            for (int i = 0; i < text.length(); i++) {
                if (order[i] >= 0) {
                    gaps[order[i]] = text.substring(gapStart, i);
                    gapStart = i + 1;
                }
            }
            gaps[characters.length()] = text.substring(gapStart);
        }

        @Override
        public String toString()
        {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < characters.length(); i++) {
                text.append(gaps[i]).append(characters.charAt(i));
            }
            return text.append(gaps[characters.length()]).toString();
        }

    }

}
