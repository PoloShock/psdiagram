/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * This class represents the Ellipsis symbol ("Výpustka" (Ellipsis) in the UI).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "ellipsis")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "ellipsis")
public final class Ellipsis extends AbstractSymbol
{

    private final Path2D myShape = new Path2D.Double(Path2D.WIND_NON_ZERO, 7);

    private Ellipsis()
    {
        this("");
    }

    Ellipsis(String value)
    {
        super(1, 19);
        super.setShape(myShape);
        setValueAndSize(value);
        super.setPadded(true);
        setRect(0, 0, 0, 0);
    }

    /**
     * Method with an empty body - an ellipsis can't hold text.
     */
    @Override
    public void setValueAndSize(String value)
    {
    }

    /**
     * Method with an empty body - an ellipsis can't hold text.
     * <p>
     * @param defaultValue
     */
    @Override
    public void setDefaultValue(String defaultValue)
    {
    }

    /**
     * Method with an empty body - an ellipsis can't hold text.
     * <p>
     * @param customValue
     */
    @Override
    public void setCustomValue(String customValue)
    {
    }

    /**
     * Sets the position of the symbol to the requested X coordinate of the
     * center of the symbol.
     *
     * @param x the requested X coordinate of the center of the symbol
     */
    @Override
    public void setCenterX(double x)
    {
        setRect(x, myShape.getBounds2D().getY(), 0, 0);
    }

    @Override
    void setRect(double x, double y, double width, double height)
    {
        double actY = y;
        myShape.reset();
        myShape.moveTo(x, y);
        myShape.lineTo(x, y + 1);
        actY += (super.getMinHeight() / 2) / 2;
        myShape.moveTo(x, actY);

        double line = ((super.getMinHeight() / 2) / 4) * 0.6;
        double gap = ((super.getMinHeight() / 2) / 2) - line * 1.5;

        actY += line;
        myShape.lineTo(x, actY);
        actY += gap;
        myShape.moveTo(x, actY);
        actY += line;
        myShape.lineTo(x, actY);
        actY += gap;
        myShape.moveTo(x, actY);
        actY += line;
        myShape.lineTo(x, actY);

        myShape.moveTo(x, y + super.getMinHeight() - 1);
        myShape.lineTo(x, y + super.getMinHeight());
    }

    /**
     * Based on the input coordinate, returns the point where the line enters the ellipsis from the top
     * or from the bottom.
     *
     * @param sourcePointX the X coordinate of the start point of the ray
     * @param sourcePointY the Y coordinate of the start point of the ray
     * @return the point where the line enters the ellipsis from the top or from the bottom
     */
    @Override
    public Point2D getIntersectionPoint(double sourcePointX, double sourcePointY)
    {
        if (sourcePointY <= myShape.getBounds2D().getY()) {
            return new Point2D.Double(myShape.getBounds2D().getX(), myShape.getBounds2D().getY());
        } else if (sourcePointY >= myShape.getBounds2D().getMaxY()) {
            return new Point2D.Double(myShape.getBounds2D().getX(), myShape.getBounds2D().getMaxY());
        } else {
            return null;
        }
    }

    /**
     * Returns true when the given point is inside the shape of the symbol.
     * For the ellipsis, the surroundings of the center X coordinate
     * +- 5 pixels also count as the inside of the symbol.
     *
     * @param p the point to evaluate
     * @return true when the given point is inside the shape of the symbol
     */
    @Override
    public boolean contains(Point2D p)
    {
        Rectangle2D rec = myShape.getBounds2D();
        rec.setFrame(rec.getX() - 5, rec.getY(), rec.getWidth() + 10, rec.getHeight());
        return rec.contains(p);
    }

}
