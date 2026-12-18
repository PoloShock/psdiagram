package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * The examples of a symbol editor. Each part of an example has the colour of the field it belongs to, and the field
 * and its label are marked with the same colour. Hovering over an example previews it in the fields; a click fills
 * them in.
 * <p>
 * The examples come from the language files as text: one example per line, the values of the fields separated by
 * " ¦ ", and a short description as the last part (may be empty). A value may contain {@code <br />} to wrap a long
 * value in the list; the break isn't filled into the field.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
final class ExamplesPanel extends JPanel
{

    /** the colours of the fields, in the order of the fields */
    static final Color[] FIELD_COLORS = {new Color(0x1F5FBF), new Color(0x2E8B2E), new Color(0xC06000),
        new Color(0x8040A0)};
    private static final String NOTE_COLOR = "#808080";
    private static final String JOINER_COLOR = "#A0A0A0";
    private static final Color HOVER_BACKGROUND = new Color(0xDCE8F8);
    private static final String SEPARATOR = " ¦ ";
    private static final String BREAK = "<br />";

    private final JTextField[] fields;
    private final Color[] colors;
    private int rowsWidth = -1; // the width the heights of the examples were computed for

    /**
     * @param examples the examples, in the format of the language files (see the class description)
     * @param joiner the text shown between the values of an example, e.g. " ← "
     * @param colors the colour of each field, or null for an editor with one field (no colours)
     * @param fields the fields the values of an example go into, in their order
     */
    ExamplesPanel(String examples, String joiner, Color[] colors, JTextField... fields)
    {
        this.fields = fields;
        this.colors = colors;
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        setOpaque(false);
        if (colors != null) {
            for (int i = 0; i < fields.length; i++) {
                if (fields[i] instanceof WatermarkJTextField) {
                    ((WatermarkJTextField) fields[i]).setMarkColor(colors[i]);
                }
            }
        }
        for (String example : examples.split("\n")) {
            if (!example.trim().isEmpty()) {
                add(createRow(example, joiner));
            }
        }
    }

    /**
     * The colours of an editor whose fields each have their own colour.
     *
     * @param count the number of fields
     * @return the first count colours
     */
    static Color[] colors(int count)
    {
        Color[] colors = new Color[count];
        System.arraycopy(FIELD_COLORS, 0, colors, 0, count);
        return colors;
    }

    /**
     * Gives a field's label the colour of the field.
     *
     * @param label the label
     * @param field the index of the field
     */
    void markLabel(JLabel label, int field)
    {
        if (colors != null) {
            label.setForeground(colors[field]);
        }
    }

    private JLabel createRow(String example, String joiner)
    {
        String[] parts = example.split(SEPARATOR, -1);
        String[] values = new String[parts.length - 1];
        StringBuilder html = new StringBuilder("<html>- ");
        for (int i = 0; i < values.length; i++) {
            values[i] = parts[i].trim();
            if (i > 0) {
                html.append(colors == null ? escape(joiner) : colored(escape(joiner), JOINER_COLOR));
            }
            String value = escape(values[i]).replace(escape(BREAK), BREAK + "&nbsp;&nbsp;");
            html.append(colors == null ? value : colored(value, hex(colorOf(i))));
            values[i] = values[i].replace(BREAK, "");
        }
        String description = parts[parts.length - 1].trim();
        if (!description.isEmpty()) {
            // indented as a block, so a wrapped description keeps its indent; the text font is narrower than code
            html.append("<div style=\"margin-left: 8px; font-family: ")
                    .append(SettingsHolder.SMALLFONT_SYMBOLDESC.getFamily()).append("; color: ").append(NOTE_COLOR)
                    .append("\">").append(escape(description)).append("</div>");
        }
        JLabel row = new JLabel(html.append("</html>").toString());
        row.setFont(SettingsHolder.SMALL_CODEFONT);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(1, 2, 1, 2));
        row.setBackground(HOVER_BACKGROUND);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent e)
            {
                row.setOpaque(true);
                row.repaint();
                setPreview(values);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                row.setOpaque(false);
                row.repaint();
                setPreview(null);
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                setPreview(null);
                fillIn(values);
            }
        });
        return row;
    }

    private void fillIn(String[] values)
    {
        AbstractSymbolFunctionForm form = (AbstractSymbolFunctionForm) SwingUtilities.getAncestorOfClass(
                AbstractSymbolFunctionForm.class, this);
        form.changeAsOneEdit(() -> {
            for (int i = 0; i < fields.length && i < values.length; i++) {
                fields[i].setText(values[i]);
            }
        });
    }

    /**
     * Sizes each example to its text wrapped at the given width. The examples are laid out again in this layout
     * pass, and the editor in the next one.
     */
    @Override
    public void setBounds(int x, int y, int width, int height)
    {
        super.setBounds(x, y, width, height);
        if (width == rowsWidth) {
            return;
        }
        rowsWidth = width;
        boolean changed = false;
        for (Component row : getComponents()) {
            changed |= WrappedHtml.fit((JLabel) row, width - getInsets().left - getInsets().right);
        }
        if (changed) {
            invalidate();
            SwingUtilities.invokeLater(this::revalidate);
        }
    }

    private void setPreview(String[] values)
    {
        for (int i = 0; i < fields.length; i++) {
            if (fields[i] instanceof WatermarkJTextField) {
                ((WatermarkJTextField) fields[i]).setPreviewText(
                        values != null && i < values.length ? values[i] : null);
            }
        }
    }

    private Color colorOf(int value)
    {
        return colors[Math.min(value, colors.length - 1)];
    }

    private static String colored(String html, String color)
    {
        return "<font color=\"" + color + "\">" + html + "</font>";
    }

    private static String hex(Color color)
    {
        return String.format("#%06X", color.getRGB() & 0xFFFFFF);
    }

    private static String escape(String text)
    {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

}
