/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * <p>This class extends the FlowchartElement class, so besides the
 * logical element of the flowchart it also holds the data needed by any layout. In general
 * it is information that can potentially differ in some way
 * between the layouts. At the same time it is generic, and the
 * Abstract Layout draws it.<br />
 * The data in this class concern only the specific element it
 * wraps - for example the data about the connecting line (path) leading from this element to
 * the next one, and so on. An element-line pair is always kept.</p>
 *
 * <p>The class has methods for working with the inner "layout" data and methods
 * for manipulating the graphical connecting line leading from this element to
 * the next one.<br />
 * The class can also keep any number of numeric data (the so-called extra data).
 * The layout usually uses them to store a note about the structure of the flowchart
 * after analyzing it.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "layoutElement")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "layoutElement")
public final class LayoutElement extends FlowchartElement<LayoutSegment, LayoutElement>
{

    private ArrayList<Integer> extraLayoutData = new ArrayList<>(1);
    private Path2D pathToNextSymbol = new Path2D.Double(Path2D.WIND_NON_ZERO, 4);

    private LayoutElement()
    {
    }

    /**
     * Constructor that creates an element wrapping the given symbol.
     *
     * @param parentSegment the requested parent segment of this element
     * @param symbol the symbol this element represents
     */
    public LayoutElement(LayoutSegment parentSegment, Symbol symbol)
    {
        this(parentSegment, symbol, 0);
    }

    /**
     * Constructor with parameters for the parent segment, for the flowchart symbol
     * that this element represents, and for the number of inner segments of the
     * symbol. If the symbol has a fixed number of inner segments, the
     * "innerOutCount" parameter doesn't matter.
     *
     * @param parentSegment the parent segment of this element
     * @param symbol the symbol this element represents
     * @param innerOutCount the number of inner segments of the symbol; if the symbol has a fixed
     * number of inner segments, this parameter doesn't matter
     */
    public LayoutElement(LayoutSegment parentSegment, Symbol symbol, int innerOutCount)
    {
        super(parentSegment, symbol, innerOutCount);
        if (symbol.getInnerOutsCount() != 0) {
            if (symbol.getInnerOutsCount() != -1) {
                if (symbol.hasElseSegment()) {
                    for (int i = 0; i < symbol.getInnerOutsCount(); i++) {
                        super.setInnerSegment(i, new LayoutSegment(this));
                    }
                } else {
                    for (int i = 1; i < symbol.getInnerOutsCount() + 1; i++) {
                        super.setInnerSegment(i, new LayoutSegment(this));
                    }
                }
            } else if (symbol.hasElseSegment() && innerOutCount > 0) {
                for (int i = 0; i < innerOutCount; i++) {
                    super.setInnerSegment(i, new LayoutSegment(this));
                }
            } else if (!symbol.hasElseSegment() && innerOutCount > 0) {
                for (int i = 1; i < innerOutCount + 1; i++) {
                    super.setInnerSegment(i, new LayoutSegment(this));
                }
            } else if (innerOutCount == 0) {
                throw new Error("You must specify number of inner outs for this symbol!");
            } else {
                throw new Error("Specified number of inner outs is incorrect!");
            }

            // assign the descriptions to the segments
            for (int i = 0; i < symbol.getDefaultSegmentDescriptions().length; i++) {
                this.getInnerSegment(i).setDescription(symbol.getDefaultSegmentDescriptions()[i]);
            }
        }
    }

    /**
     * Returns the numeric extra-data value at the given index.
     *
     * @param index the index of the requested numeric value
     * @return the numeric extra-data value at the given index
     */
    public int getExtraLayoutData(int index)
    {
        return extraLayoutData.get(index);
    }

    /**
     * Sets the given numeric value at the given extra-data index. Any skipped
     * indexes in the collection are filled with zero automatically.
     *
     * @param index the index to store the data at
     * @param data the data to store
     */
    public void setExtraLayoutData(int index, int data)
    {
        while (index >= extraLayoutData.size()) {
            extraLayoutData.add(0);
        }
        extraLayoutData.set(index, data);
    }

    /**
     * Deletes all the extra data.
     */
    public void clearExtraData()
    {
        extraLayoutData.clear();
    }

    /**
     * Sets the connecting line (path) to the next symbol (element) that logically
     * follows this one.
     *
     * @param path the connecting line that leads to the next
     * symbol.
     */
    public void setPathToNextSymbol(Path2D path)
    {
        pathToNextSymbol = path;
    }

    /**
     * Returns the connecting line leading to the next symbol.
     *
     * @return the connecting line leading to the next symbol
     */
    public Path2D getPathToNextSymbol()
    {
        return pathToNextSymbol;
    }

    /**
     * Counts and returns the number of line segments in the connecting line to the
     * next symbol of the flowchart.
     *
     * @return the number of line segments in the connecting line to the next symbol
     * of the flowchart
     */
    public int SizeOfPathToNextSymbol()
    {
        PathIterator pathIterator = pathToNextSymbol.getPathIterator(null);
        int i;
        for (i = 0; !pathIterator.isDone(); i++) {
            pathIterator.next();
        }
        return i;
    }

    /**
     * Returns the path from the main root segment to this element.<br
     * />
     * The path is an array of numbers, in which each number is the index of an
     * element/inner segment. The path goes from the root segment
     * towards this element, but the root segment is left out, because its
     * index is always 0 and it is always present in the flowchart.
     *
     * @return the index path from the main root segment to this element
     */
    public int[] getPathFromMainSegment()
    {
        return getPathFromMainSegment(new int[1], 1);
    }

    protected int[] getPathFromMainSegment(int[] path, int depth)
    {
        if (depth == 0) {
            depth = 1; // always start from 0
        }
        int[] retPath = super.getParentSegment().getPathFromMainSegment(new int[path.length + 1],
                depth + 1);
        retPath[retPath.length - depth] = super.getParentSegment().indexOfElement(this);
        return retPath;
    }

}
