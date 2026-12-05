package cz.miroslavbartyzal.psdiagram.app.persistence;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;

/**
 * Puts the built-in texts of a loaded flowchart into the UI language.
 * <p>
 * A file stores the text of every StartEnd symbol and every branch, including the built-in defaults ("Začátek",
 * "Konec", "Ano", "Ne", "Jinak" (Start, End, Yes, No, Else)) in the language the file was saved in, so older
 * PS Diagram versions show them. A text the user typed is also stored as the custom text ({@code customValue},
 * {@code customDescription}); a built-in default never is. So a text without its custom copy is a default, and
 * it is replaced by the default of the UI language: Start for the first StartEnd symbol of the main segment (a
 * Comment can come before it), End for the other StartEnd symbols, and the symbol's default branch texts.
 */
public final class DefaultTexts
{

    private DefaultTexts()
    {
        throw new AssertionError();
    }

    /**
     * @param flowchart a flowchart just loaded from XML
     */
    public static void localize(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        LayoutSegment mainSegment = flowchart.getMainSegment();
        boolean startFound = false;
        for (LayoutSegment segment : flowchart) {
            if (segment == null) {
                continue;
            }
            for (int i = 0; i < segment.size(); i++) {
                LayoutElement element = segment.getElement(i);
                Symbol symbol = element.getSymbol();
                if (symbol instanceof StartEnd) {
                    boolean start = segment == mainSegment && !startFound;
                    startFound |= start;
                    if (symbol.getCustomValue() == null) {
                        symbol.setValueAndSize(I18n.tr(start ? "flowchart.start" : "flowchart.end"));
                    }
                }
                String[] branchTexts = symbol.getDefaultSegmentDescriptions();
                for (int b = 0; b < branchTexts.length && b < element.getInnerSegmentsCount(); b++) {
                    LayoutSegment branch = element.getInnerSegment(b);
                    if (branch != null && branch.getCustomDescription() == null) {
                        branch.setDescription(branchTexts[b]);
                    }
                }
            }
        }
    }

}
