package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import java.awt.Dimension;
import javax.swing.JLabel;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;

/**
 * Sizes an HTML label to its text wrapped at a given width. A label wraps its text only when it is painted, so a
 * layout that depends on the wrapped height would settle a pass late, and the first paint would cut the text off
 * after its first line; this wraps it right away.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
final class WrappedHtml
{

    private WrappedHtml()
    {
    }

    /**
     * Sizes the label to its text wrapped at the given width: as wide as its longest line, at most the given width,
     * and as tall as the wrapped text. The label's own text is wrapped at that width too, so even its first paint
     * shows every line.
     *
     * A label sized during its parent's layout (from setBounds) changes that layout only once the parent is
     * invalidated and laid out again.
     *
     * @param label a label; one without HTML text is left as it is
     * @param width the width available to the label
     * @return whether the label's preferred size changed
     */
    static boolean fit(JLabel label, int width)
    {
        String text = label.getText();
        View ownView = (View) label.getClientProperty(BasicHTML.propertyKey);
        if (text == null || ownView == null) {
            return false;
        }
        // measured with a separate view of the text, whose width is the unwrapped one
        View view = BasicHTML.createHTMLView(label, text);
        int insetsWidth = label.getInsets().left + label.getInsets().right;
        int insetsHeight = label.getInsets().top + label.getInsets().bottom;
        int textWidth = Math.max(1, Math.min(width - insetsWidth, (int) Math.ceil(view.getPreferredSpan(View.X_AXIS))));
        view.setSize(textWidth, 0);
        Dimension size = new Dimension(textWidth + insetsWidth,
                (int) Math.ceil(view.getPreferredSpan(View.Y_AXIS)) + insetsHeight);
        boolean changed = !label.isPreferredSizeSet() || !size.equals(label.getPreferredSize());
        if (changed) {
            label.setPreferredSize(size);
        }
        ownView.setSize(textWidth, 0);
        return changed;
    }

}
