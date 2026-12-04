/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import java.awt.geom.Path2D;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * This class represents the For symbol, a for and for-each loop ("Příprava - cyklus s pevným počtem opakování" (Preparation - loop with a fixed number of repetitions) in the UI).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "for")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "for")
public final class For extends AbstractSymbol
{

    private final Path2D myShape = new Path2D.Double(Path2D.WIND_NON_ZERO, 6);

    private For()
    {
        this("");
    }

    For(String value)
    {
        // width:height ratio - 3:2
        //super(60,40);
        super(75, 50);
        super.setShape(myShape);
        setValueAndSize(value);
        super.setOverHang(true);
        super.setInnerOutsCount(1);
    }

    @Override
    void setRect(double x, double y, double width, double height)
    {
        myShape.reset();
        myShape.moveTo(x, y + height / 2);
        myShape.lineTo(x + width / 6, y);
        myShape.lineTo(x + width - width / 6, y);
        myShape.lineTo(x + width, y + height / 2);
        myShape.lineTo(x + width - width / 6, y + height);
        myShape.lineTo(x + width / 6, y + height);
        myShape.lineTo(x, y + height / 2);
        myShape.closePath();
    }

}
