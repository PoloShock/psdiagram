/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import java.awt.Color;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/**
 * <p>
 * This class represents a Joint, which the user can't insert.<br />
 * A Joint represents and marks the place in the flowchart where the user
 * can insert one of the other symbols available to them.</p>
 *
 * <p>
 * A Joint must always belong to a parent element and a parent segment. This
 * also makes the Joint uniquely identifiable.</p>
 * <p/>
 * <p>
 * The color of the Joint is given by the color of its parent element.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Joint extends AbstractSymbol
{

    private final Ellipse2D.Double myShape;
    private final LayoutElement parentElement;
    private final LayoutSegment parentSegment; // present to tell the branches apart, e.g. for a Decision (the parentelement will be the same twice), and also to speed up looking up elements in the flowchart

    /**
     * Constructor that initializes the Joint.
     * <p/>
     * @param parentElement the parent element
     * @param parentSegment the parent segment
     */
    public Joint(LayoutElement parentElement, LayoutSegment parentSegment)
    {
        super(8, 8);
        this.parentElement = parentElement;
        this.parentSegment = parentSegment;
        myShape = new Ellipse2D.Double(0, 0, super.getMinWidth(), super.getMinHeight());
        super.setShape(myShape);
        // set the color to that of the parent element
        super.setBorderColor(parentElement.getSymbol().getBorderColor());
        if (parentElement.getSymbol().getShapeUpColor() != null) {
            super.setShapeUpColor(parentElement.getSymbol().getShapeUpColor());
            super.setShapeDownColor(parentElement.getSymbol().getShapeDownColor());
        } else {
            super.setShapeUpColor(Color.WHITE);
            super.setShapeDownColor(new Color(230, 230, 230));
        }
        super.setHasShadow(false);
    }

    /**
     * Returns the parent element of this Joint.
     * <p/>
     * @return the parent element of this Joint
     */
    public LayoutElement getParentElement()
    {
        return parentElement;
    }

    /**
     * Returns the parent segment of this Joint.
     * <p/>
     * @return the parent segment of this Joint
     */
    public LayoutSegment getParentSegment()
    {
        return parentSegment;
    }

    /**
     * Method with an empty body - a Joint can't hold text.
     */
    @Override
    public void setValueAndSize(String value)
    {
    }

    /**
     * Method with an empty body - a Joint can't hold text.
     * <p>
     * @param defaultValue
     */
    @Override
    public void setDefaultValue(String defaultValue)
    {
    }

    /**
     * Method with an empty body - a Joint can't hold text.
     * <p>
     * @param customValue
     */
    @Override
    public void setCustomValue(String customValue)
    {
    }

    /**
     * Always returns the coordinates of the center of the symbol.
     * <p>
     * @return
     */
    @Override
    public Point2D getIntersectionPoint(double sourcePointX, double sourcePointY)
    {
        return new Point2D.Double(myShape.getCenterX(), myShape.getCenterY());
    }

    @Override
    void setRect(double x, double y, double width, double height)
    {
        myShape.setFrame(x, y, width, height);
    }

}
