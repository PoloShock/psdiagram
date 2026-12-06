package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.*;
import java.awt.geom.AffineTransform;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/**
 * This class represents the form with the graphical representation of the symbol whose
 * function is being edited. It also allows adding an informative
 * text.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class JPanelSymbol extends javax.swing.JPanel
{

    private Symbol symbol;
    private int minWidth;
    private int minHeight;
    private int symbolBottomPadding = 10;
    public JLabel jLabelDescription;
    private int describedWidth = -1; // the width the height of the description was computed for
    private String describedText; // the description text the height was computed for

    protected JPanelSymbol(Symbol symbol, JLabel jLabelDescription)
    {
        this.symbol = symbol;
        this.jLabelDescription = jLabelDescription;

        super.setBorder(javax.swing.BorderFactory.createTitledBorder("<html>Symbol</html>"));
        super.setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        Insets ins = super.getInsets();

        minWidth = (int) symbol.getWidth() + ins.left + ins.right;
        minHeight = (int) symbol.getHeight() + symbolBottomPadding;
        super.add(Box.createRigidArea(new Dimension(0, minHeight)));
        if (jLabelDescription != null) {
            minHeight += jLabelDescription.getPreferredSize().height + ins.top + ins.bottom;
            super.add(jLabelDescription);
            SymbolMentions.install(jLabelDescription);
        }
        Dimension dim = new Dimension(minWidth, minHeight);
        super.setMinimumSize(dim);
        super.setPreferredSize(dim);
    }

    /**
     * Sizes the description to its text wrapped at the given width, and this panel to fit it. The description is
     * laid out again in this layout pass, and the editor in the next one.
     *
     * @param width the width of this panel
     */
    private void fitDescription(int width)
    {
        String text = jLabelDescription.getText();
        if (width == describedWidth && text.equals(describedText)) {
            return;
        }
        describedWidth = width;
        describedText = text;
        Insets ins = super.getInsets();
        if (!WrappedHtml.fit(jLabelDescription, width - ins.left - ins.right)) {
            return;
        }
        minHeight = (int) symbol.getHeight() + symbolBottomPadding + jLabelDescription.getPreferredSize().height
                + ins.top + ins.bottom;
        super.setMinimumSize(new Dimension(minWidth, minHeight));
        super.setPreferredSize(new Dimension(minWidth, minHeight));
        super.invalidate();
        SwingUtilities.invokeLater(this::revalidate);
    }

    private void initSymbol()
    {
        Insets ins = super.getInsets();
        Dimension dm = super.getSize();
        //symbol.setCenterX((dm.width - ins.left - ins.right)/2 + ins.left);
        symbol.setCenterX(dm.width / 2);
        //symbol.setCenterY((dm.height - ins.top - ins.bottom)/2 + ins.top);
        symbol.setCenterY(ins.top + symbol.getHeight() / 2);
    }

    /**
     * Calls the parent method setBounds(x,y,w,h) and then initializes the graphical
     * representation of the symbol so that it is placed in the right spot.
     */
    @Override
    public void setBounds(int x, int y, int w, int h)
    {
        super.setBounds(x, y, w, h);
        initSymbol();
        if (jLabelDescription != null) {
            fitDescription(w);
        }
    }

    /**
     * Calls the parent method setBounds(rctngl) and then initializes the graphical
     * representation of the symbol so that it is placed in the right spot.
     */
    @Override
    public void setBounds(Rectangle rctngl)
    {
        this.setBounds(rctngl.x, rctngl.y, rctngl.width, rctngl.height);
    }

    /**
     * Calls the parent method setMinimumSize(dmnsn) with the values calculated for
     * the graphical representation of the symbol and its informative text. The parameter of this
     * method plays no role.
     *
     * @param dmnsn has no effect on the method
     */
    @Override
    public void setMinimumSize(Dimension dmnsn)
    { // it has to be ensured that the component isn't smaller than the minimum values
        super.setMinimumSize(new Dimension(minWidth, minHeight));
    }

    /**
     * Calls the parent method setPreferredSize(dmnsn), but first it
     * checks whether the dimensions given by the parameter are smaller
     * than the minimum. In that case they are automatically adjusted to
     * equal the minimum ones. Then the method initializes the graphical representation
     * of the symbol so that it is placed in the right spot.
     */
    @Override
    public void setPreferredSize(Dimension dmnsn)
    { // it has to be ensured that the symbol is always initialized and the preferedsize isn't smaller than the minimum values
        if (dmnsn.width < minWidth) {
            dmnsn.width = minWidth;
        }
        if (dmnsn.height < minHeight) {
            dmnsn.height = minHeight;
        }
        super.setPreferredSize(dmnsn);
        initSymbol();
    }

    @Override
    public void setLayout(LayoutManager lm)
    {
    }

    @Override
    protected void paintChildren(Graphics g)
    {
        super.paintChildren(g);
        if (jLabelDescription != null && jLabelDescription.isVisible()) {
            Graphics labelGraphics = g.create(jLabelDescription.getX(), jLabelDescription.getY(),
                    jLabelDescription.getWidth(), jLabelDescription.getHeight());
            try {
                SymbolMentions.paintUnderlines(labelGraphics, jLabelDescription);
            } finally {
                labelGraphics.dispose();
            }
        }
    }

    @Override
    protected void paintComponent(Graphics grphcs)
    {
        super.paintComponent(grphcs);
        if (grphcs instanceof Graphics2D) {
            Graphics2D g2d = (Graphics2D) grphcs;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            //g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            AffineTransform af = g2d.getTransform();
            Color shapeUpColor = symbol.getShapeUpColor();
            Color shapeDownColor = symbol.getShapeDownColor();
            Color borderColor = symbol.getBorderColor();
            Color ShadowColor = new Color(0, 0, 0, 100);
            if (!super.isEnabled()) {
                shapeUpColor = null;
                borderColor = new Color(100, 100, 100);
                ShadowColor = new Color(0, 0, 0, 50);
            }

            if (shapeUpColor != null) {
                if (symbol.hasShadow()) {
                    // draw the shadow
                    g2d.setColor(ShadowColor);
                    g2d.translate(2, 2);
                    g2d.fill(symbol.getShape());
                    g2d.setTransform(af);
                }

                // initialize the colors (gradient or not)
                if (symbol.getShapeUpColor().equals(symbol.getShapeDownColor())) {
                    g2d.setColor(shapeUpColor);
                } else {
                    g2d.setPaint(new GradientPaint(
                            (float) (symbol.getX() + symbol.getWidth() * 0.25),
                            (float) symbol.getY(), shapeUpColor,
                            (float) (symbol.getX() + symbol.getWidth() * 0.75),
                            (float) (symbol.getY() + symbol.getHeight()), shapeDownColor));
                }
                // draw the symbol
                g2d.fill(symbol.getShape());
            } else if (symbol.hasShadow()) {
                // draw the shadow of the transparent symbol
                g2d.setColor(ShadowColor);
                g2d.translate(1, 1);
                g2d.draw(symbol.getShape());
                g2d.setTransform(af);
            }
            // draw the symbol border
            g2d.setColor(borderColor);
            g2d.draw(symbol.getShape());
        } else {
            throw new Error("Parameter Graphics g is not instance of Graphics2D!");
        }
    }

}
