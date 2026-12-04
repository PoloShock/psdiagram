/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters;

import java.awt.Color;
import jakarta.xml.bind.annotation.adapters.XmlAdapter;

/**
 * This class is a JAXB adapter for the Color class.
 * <p/>
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class ColorAdapter extends XmlAdapter<String, Color>
{

    /**
     * The JAXB marshalling method.
     * <p/>
     * @param c the color to marshal
     * @return the XML representation of the given color
     */
    @Override
    public String marshal(Color c)
    {
        if (c == null) {
            return null;
        }
        return c.getRed() + "," + c.getGreen() + "," + c.getBlue() + "," + c.getAlpha();
    }

    /**
     * The JAXB unmarshalling method.
     * <p/>
     * @param s the XML representation of the Color class
     * @return a Color instance based on the input XML value
     */
    @Override
    public Color unmarshal(String s)
    {
        String[] rgba = s.split(",");
        return new Color(Integer.parseInt(rgba[0]), Integer.parseInt(rgba[1]), Integer.parseInt(
                rgba[2]), Integer.parseInt(rgba[3]));
    }

}
