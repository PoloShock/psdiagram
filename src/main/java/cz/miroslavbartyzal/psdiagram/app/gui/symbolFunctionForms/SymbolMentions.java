package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.gui.SymbolIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.GlyphView;
import javax.swing.text.Position;
import javax.swing.text.View;
import javax.swing.text.html.HTML;

/**
 * Mentions of other symbols in a symbol description. A mention is a link in the description's HTML,
 * {@code <a href="symbol:GOTOLABEL">Connector label</a>}, with the name of the symbol's {@link EnumSymbol}. It has
 * the colour of the text around it and a dotted underline. While the mouse is over a mention, the symbol's button in
 * the symbol column of the main window is highlighted, so the user sees which symbol it is and where to find it.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
final class SymbolMentions
{

    private static final String PREFIX = "symbol:";
    /** the start of a mention without a style of its own, as the language files write it */
    private static final String MENTION = "<a href=\"" + PREFIX;
    /** the underline of a mention: dotted, like a term with an explanation on a web page */
    private static final BasicStroke DOTTED = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
            new float[]{1f, 1.5f}, 0f);
    /** the distance of the underline below the baseline */
    private static final int UNDERLINE_GAP = 2;
    /** the action command of a symbol's button in the symbol column (MainWindow), followed by the symbol's name */
    private static final String SYMBOL_BUTTON_COMMAND = "addSymbol/";

    /** the highlighted button of the symbol column, or null */
    private static AbstractButton highlighted;
    /** the icon of the highlighted button outside the highlight */
    private static Icon highlightedIcon;

    private SymbolMentions()
    {
    }

    /**
     * Highlights the symbol of a mention in the symbol column while the mouse is over the mention.
     *
     * @param label a symbol description
     */
    static void install(JLabel label)
    {
        colorMentions(label);
        label.addPropertyChangeListener("text", e -> colorMentions(label));
        MouseAdapter mouse = new MouseAdapter()
        {
            @Override
            public void mouseMoved(MouseEvent e)
            {
                highlight(label, symbolAt(label, e.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                highlight(label, null);
            }
        };
        label.addMouseListener(mouse);
        label.addMouseMotionListener(mouse);
        // the editor is closed or replaced (another symbol focused) while a symbol is highlighted
        label.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !label.isShowing()) {
                highlight(label, null);
            }
        });
    }

    /**
     * Gives the mentions without a style of their own the label's text colour and no underline of a link (instead
     * of the blue, underlined default look of a link); {@link #paintUnderlines} underlines them.
     */
    private static void colorMentions(JLabel label)
    {
        String text = label.getText();
        if (text != null && text.contains(MENTION)) {
            Color color = label.getForeground();
            label.setText(colorMentions(text, String.format("#%06X", color.getRGB() & 0xFFFFFF)));
        }
    }

    /**
     * Gives the mentions in a piece of a description the colour of the text around them, e.g. the grey of a
     * greyed-out part.
     *
     * @param html a piece of a description
     * @param color the colour, as in HTML
     * @return the piece with its mentions in the colour
     */
    static String colorMentions(String html, String color)
    {
        return html.replace(MENTION, "<a style=\"color: " + color + "; text-decoration: none\" href=\"" + PREFIX);
    }

    /**
     * Underlines the mentions of the label with a dotted line in their text colour.
     *
     * @param g graphics in the label's coordinates
     * @param label a symbol description
     */
    static void paintUnderlines(Graphics g, JLabel label)
    {
        View view = (View) label.getClientProperty(BasicHTML.propertyKey);
        if (view == null || !label.getText().contains(PREFIX)) {
            return;
        }
        Rectangle textRect = textRect(label);
        Graphics2D g2d = (Graphics2D) g.create();
        try {
            g2d.setStroke(DOTTED);
            int ascent = label.getFontMetrics(label.getFont()).getAscent();
            Rectangle line = null;
            Color lineColor = null;
            for (int position = 0; position < view.getDocument().getLength(); position++) {
                if (symbolOf(view.getDocument().getDefaultRootElement(), position) == null) {
                    continue;
                }
                Rectangle character = view.modelToView(position, Position.Bias.Forward, position + 1,
                        Position.Bias.Backward, textRect).getBounds();
                Color color = colorAt(view, position);
                if (line != null && line.y == character.y && line.x + line.width >= character.x - 1
                        && color.equals(lineColor)) {
                    line.add(character);
                    continue;
                }
                drawDotted(g2d, line, lineColor, ascent);
                line = character;
                lineColor = color;
            }
            drawDotted(g2d, line, lineColor, ascent);
        } catch (BadLocationException ex) {
            // the text changed while it was painted; the next paint draws the lines
        } finally {
            g2d.dispose();
        }
    }

    private static void drawDotted(Graphics2D g2d, Rectangle line, Color color, int ascent)
    {
        if (line != null) {
            g2d.setColor(color);
            int y = line.y + ascent + UNDERLINE_GAP;
            g2d.drawLine(line.x, y, line.x + line.width - 1, y);
        }
    }

    /**
     * The colour the text at the given position is drawn in.
     */
    private static Color colorAt(View root, int position)
    {
        View view = root;
        while (view.getViewCount() > 0) {
            int index = view.getViewIndex(position, Position.Bias.Forward);
            if (index < 0) {
                break;
            }
            view = view.getView(index);
        }
        return view instanceof GlyphView ? ((GlyphView) view).getForeground() : Color.BLACK;
    }

    /**
     * The symbol mentioned at the given point of the label.
     *
     * @return the symbol, or null if the point isn't on a mention
     */
    private static EnumSymbol symbolAt(JLabel label, Point point)
    {
        View view = (View) label.getClientProperty(BasicHTML.propertyKey);
        if (view == null) {
            return null;
        }
        Rectangle textRect = textRect(label);
        Position.Bias[] bias = new Position.Bias[1];
        int offset = view.viewToModel(point.x, point.y, textRect, bias);
        // the nearest offset is given even for a point beside the text, so the character must be under the point;
        // over the right half of a character the offset after it is given
        for (int position : new int[]{offset, offset - 1}) {
            if (position < 0 || position >= view.getDocument().getLength()) {
                continue;
            }
            try {
                Shape character = view.modelToView(position, Position.Bias.Forward, position + 1,
                        Position.Bias.Backward, textRect);
                if (character != null && character.getBounds().contains(point)) {
                    return symbolOf(view.getDocument().getDefaultRootElement(), position);
                }
            } catch (BadLocationException ex) {
                return null;
            }
        }
        return null;
    }

    private static EnumSymbol symbolOf(Element root, int position)
    {
        Element element = root;
        while (!element.isLeaf()) {
            element = element.getElement(element.getElementIndex(position));
        }
        Object link = element.getAttributes().getAttribute(HTML.Tag.A);
        if (!(link instanceof AttributeSet)) {
            return null;
        }
        Object href = ((AttributeSet) link).getAttribute(HTML.Attribute.HREF);
        if (href == null || !href.toString().startsWith(PREFIX)) {
            return null;
        }
        try {
            return EnumSymbol.valueOf(href.toString().substring(PREFIX.length()));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * The rectangle the label draws its text in (as its UI lays it out).
     */
    private static Rectangle textRect(JLabel label)
    {
        Insets insets = label.getInsets();
        Rectangle viewRect = new Rectangle(insets.left, insets.top, label.getWidth() - insets.left - insets.right,
                label.getHeight() - insets.top - insets.bottom);
        Rectangle iconRect = new Rectangle();
        Rectangle textRect = new Rectangle();
        SwingUtilities.layoutCompoundLabel(label, label.getFontMetrics(label.getFont()), label.getText(), null,
                label.getVerticalAlignment(), label.getHorizontalAlignment(), label.getVerticalTextPosition(),
                label.getHorizontalTextPosition(), viewRect, iconRect, textRect, 0);
        return textRect;
    }

    /**
     * Highlights the symbol's button in the symbol column of the label's window, and takes the highlight off the
     * button highlighted before.
     *
     * @param label the symbol description the mouse is over
     * @param symbol the symbol to highlight, or null for none
     */
    private static void highlight(JLabel label, EnumSymbol symbol)
    {
        AbstractButton button = symbol == null ? null
                : findButton(SwingUtilities.getWindowAncestor(label), SYMBOL_BUTTON_COMMAND + symbol.name());
        if (button == highlighted) {
            return;
        }
        if (highlighted != null) {
            highlighted.setIcon(highlightedIcon);
        }
        highlighted = button;
        if (button != null) {
            highlightedIcon = button.getIcon();
            button.setIcon(new HighlightIcon(symbol));
        }
    }

    private static AbstractButton findButton(Container container, String command)
    {
        if (container == null) {
            return null;
        }
        for (Component child : container.getComponents()) {
            if (child instanceof JButton && command.equals(((JButton) child).getActionCommand())) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                AbstractButton found = findButton((Container) child, command);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The icon of a highlighted button in the symbol column: the symbol on an amber background.
     */
    private static final class HighlightIcon implements Icon
    {

        private static final Color BACKGROUND = new Color(0xFFE6A0);
        private static final Color OUTLINE = new Color(0xD9A400);
        /** how far the background reaches beyond the icon */
        private static final int MARGIN = 4;

        private final SymbolIcon symbol;

        HighlightIcon(EnumSymbol symbol)
        {
            this.symbol = new SymbolIcon(symbol);
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            Graphics2D g2d = (Graphics2D) g.create();
            try {
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D.Double background = new RoundRectangle2D.Double(x - MARGIN, y - MARGIN,
                        getIconWidth() + 2 * MARGIN, getIconHeight() + 2 * MARGIN, 8, 8);
                g2d.setColor(BACKGROUND);
                g2d.fill(background);
                g2d.setColor(OUTLINE);
                g2d.setStroke(new BasicStroke(1.2f));
                g2d.draw(background);
            } finally {
                g2d.dispose();
            }
            symbol.paintIcon(c, g, x, y);
        }

        @Override
        public int getIconWidth()
        {
            return symbol.getIconWidth();
        }

        @Override
        public int getIconHeight()
        {
            return symbol.getIconHeight();
        }

    }

}
