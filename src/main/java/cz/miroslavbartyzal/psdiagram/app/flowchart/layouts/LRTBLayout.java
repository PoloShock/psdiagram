/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import javax.swing.JComponent;

/**
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class LRTBLayout extends TBLRLayout
{

    /**
     * Basic constructor with a parameter for the canvas to draw the
     * flowchart on.<br />
     * The flowchart is created automatically and contains only the
     * StartEnd symbols.
     *
     * @param canvas the canvas to draw the flowchart on
     */
    public LRTBLayout(JComponent canvas)
    {
        super(canvas);
    }

    /**
     * Constructor with parameters for the canvas to draw the
     * flowchart, given by the second parameter, on.
     *
     * @param canvas the canvas to draw the flowchart on
     * @param flowchart the flowchart to draw<br />
     * If null is given, the flowchart is created automatically and contains
     * only the StartEnd symbols.
     */
    public LRTBLayout(JComponent canvas, Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        super(canvas, flowchart);
    }

    /**
     * Draws the flowchart using the Graphics2D
     * instance.
     *
     * @param g2d the Graphics2D instance used to draw the
     * flowchart
     * @param clipShadow how the shadows of the symbols should be
     * drawn.<br />
     * True - the shadows are drawn by the outline of the symbol - more computationally demanding,
     * used for the PDF export<br />
     * False - the shadows are drawn without clipping, at the full size of the symbol. The symbol
     * is drawn afterwards, which covers the required part of the shadow and gives
     * the same effect as the clipping method.
     */
    @Override
    public void paintFlowchart(Graphics2D g2d, boolean clipShadow)
    {
        AffineTransform af = g2d.getTransform();
        g2d.rotate(Math.toRadians(90));
        // MRIZKA
        if (super.getEditMode()) {
            g2d.setColor(new Color(245, 245, 245));
            for (Line2D line : super.lGrid) {
                g2d.draw(line);
            }
        }

        super.paintFlowchart(g2d, clipShadow);
        g2d.setTransform(af);
    }

    @Override
    void drawSymbol(Graphics2D g2d, Symbol symbol, LayoutElement element, boolean clipShadow)
    {
        AffineTransform af = g2d.getTransform();
        g2d.rotate(Math.toRadians(-90));
        super.drawSymbol(g2d, symbol, element, clipShadow);
        g2d.setTransform(af);
    }

}
