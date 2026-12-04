/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters;

import java.awt.geom.Point2D;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.adapters.XmlAdapter;

/**
 * This class is a JAXB adapter for the Point2D.Double class.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Point2DDoubleAdapter extends XmlAdapter<Point2DDoubleAdapter.Point2DDoubleType, Point2D>
{

    /**
     * The JAXB marshalling method.
     *
     * @param point the point to marshal
     * @return the XML representation of the given point
     */
    @Override
    public Point2DDoubleType marshal(Point2D point)
    {
        if (point == null) {
            return null;
        }
        return new Point2DDoubleType(point);
    }

    /**
     * The JAXB unmarshalling method.
     *
     * @param type the Point2DDoubleType instance to unmarshal the object
     * from
     * @return a Point2D instance
     */
    @Override
    public Point2D unmarshal(Point2DDoubleType type) throws Exception
    {
        return new Point2D.Double(type.x, type.y);
    }

    /**
     * A class that JAXB can process.
     */
    public static class Point2DDoubleType
    {

        @XmlAttribute(name = "x")
        private double x;
        @XmlAttribute(name = "y")
        private double y;

        private Point2DDoubleType()
        {
        }

        public Point2DDoubleType(Point2D point)
        {
            x = point.getX();
            y = point.getY();
        }

    }

}
