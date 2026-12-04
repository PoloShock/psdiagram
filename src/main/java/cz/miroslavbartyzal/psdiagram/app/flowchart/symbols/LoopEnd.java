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
 * This class represents the LoopEnd symbol, the end of a loop. This symbol is always paired with
 * the LoopStart symbol.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "loopEnd")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "loopEnd")
public final class LoopEnd extends AbstractSymbol
{

    private final Path2D myShape = new Path2D.Double(Path2D.WIND_NON_ZERO, 6);

    /**
     * The basic constructor of this class. It creates a loop end instance with an empty
     * inner text.
     */
    public LoopEnd()
    {
        this("");
    }

    /**
     * Constructor that sets the inner text of the symbol.
     * <p/>
     * @param value the inner text of the symbol
     */
    public LoopEnd(String value)
    {
        // width:height ratio - 3:2
        //super(60,40);
        super(75, 50);
        super.setShape(myShape);
        setValueAndSize(value);
    }

    @Override
    void setRect(double x, double y, double width, double height)
    {
        myShape.reset();
        myShape.moveTo(x, y);
        myShape.lineTo(x + width, y);
        myShape.lineTo(x + width, y + height / 2);
        myShape.lineTo(x + width - width / 4, y + height);
        myShape.lineTo(x + width / 4, y + height);
        myShape.lineTo(x, y + height / 2);
        myShape.lineTo(x, y);
        myShape.closePath();
    }

}
