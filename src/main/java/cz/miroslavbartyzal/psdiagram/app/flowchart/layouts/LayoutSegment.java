/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/**
 * <p>This class extends the FlowchartSegment class, so besides the
 * logical segment of the flowchart it also holds the data needed by any layout. In general
 * it is information that can potentially differ in some way
 * between the layouts. At the same time it is generic, and the
 * Abstract Layout draws it.<br />
 * The data in this class are, for example, the data about the connecting lines (paths) leading to
 * this segment and out of this segment. If the segment is empty, or contains
 * only Comment symbols, it should contain only the connecting line from this segment,
 * and the connecting line leading to this segment should be empty.<br />
 * These connecting lines belong to the segments, because an element stores only the lines
 * leading to the next element.</p>
 *
 * <p>The class has methods for working with the inner "layout" data and methods
 * for manipulating the graphical connecting line leading to/from this segment.<br />
 * The class can also keep any number of numeric data (the so-called extra data).
 * The layout usually uses them to store a note about the structure of the flowchart
 * after analyzing it.<br />
 * Each segment can also hold a text with its description, for
 * example "Ano"/"Ne" (Yes/No) for the branches of a decision, and the LayoutSegment class stores
 * its position, as calculated by the layout.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "layoutSegment")
public final class LayoutSegment extends FlowchartSegment<LayoutSegment, LayoutElement>
{

    private ArrayList<Integer> extraLayoutData = new ArrayList<>(2);
    private Path2D pathToThisSegment = new Path2D.Double(Path2D.WIND_NON_ZERO, 2);
    private Path2D pathFromThisSegment = new Path2D.Double(Path2D.WIND_NON_ZERO, 5);
    private Point2D descriptionLocation = null;

    private LayoutSegment()
    {
    }

    /**
     * Constructor with a parameter for the parent element of the segment. If
     * this segment is the root, use null.
     *
     * @param parentElement the parent element of the segment
     */
    public LayoutSegment(LayoutElement parentElement)
    {
        super(parentElement);
    }

    @Override
    protected LayoutSegment getThis()
    {
        return this;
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
     * Adds a symbol to this segment, in the order after the given element.
     * The symbol is automatically wrapped by the LayoutElement class.
     *
     * @param parentElement the element after which the symbol goes
     * @param symbol the symbol to insert into this segment
     * @return the element that represents the symbol just inserted
     */
    public LayoutElement addSymbol(LayoutElement parentElement, Symbol symbol)
    {
        return addSymbol(parentElement, symbol, 0);
    }

    /**
     * Adds a symbol with the given number of inner segments to this
     * segment, in the order after the given element. The symbol is automatically wrapped
     * by the LayoutElement class.
     *
     * @param parentElement the element after which the symbol goes
     * @param symbol the symbol to insert into this segment
     * @param innerOutCount the number of inner segments of the inserted symbol
     * @return the element that represents the symbol just inserted
     */
    public LayoutElement addSymbol(LayoutElement parentElement, Symbol symbol, int innerOutCount)
    {
        return super.addElement(parentElement, new LayoutElement(this, symbol, innerOutCount));
    }

    /**
     * Sets the connecting line (path) leading to this segment.
     *
     * @param path the connecting line (path) leading to this segment
     */
    public void setPathToThisSegment(Path2D path)
    {
        pathToThisSegment = path;
    }

    /**
     * Sets the connecting line (path) leading from this segment.
     *
     * @param path the connecting line (path) leading from this segment
     */
    public void setPathFromThisSegment(Path2D path)
    {
        pathFromThisSegment = path;
    }

    /**
     * Returns the connecting line leading to this segment.
     *
     * @return the connecting line leading to this segment
     */
    public Path2D getPathToThisSegment()
    {
        return pathToThisSegment;
    }

    /**
     * Returns the connecting line leading from this segment.
     *
     * @return the connecting line leading from this segment
     */
    public Path2D getPathFromThisSegment()
    {
        return pathFromThisSegment;
    }

    /**
     * Removes an element. If the segment is empty after the removal,
     * or contains only comments, the connecting line (path) to
     * this segment is deleted automatically.
     *
     * @param element the element to remove
     */
    @Override
    public void removeElement(LayoutElement element)
    {
        super.removeElement(element);
        for (LayoutElement elmnt : this) {
            if (!(elmnt.getSymbol() instanceof Comment)) {
                return;
            }
        }
        pathToThisSegment = new Path2D.Double(Path2D.WIND_NON_ZERO, 2); // when the segment is empty or contains only comments, its pathToThisSegment has to be deleted
    }

    /**
     * Sets the point where the description is placed. This setting
     * is specific to the layout.
     *
     * @param descriptionLocation the point that gives the place where the
     * segment description is shown.
     */
    public void setDescriptionLocation(Point2D descriptionLocation)
    {
        this.descriptionLocation = descriptionLocation;
    }

    public Point2D getDescriptionLocation()
    {
        return descriptionLocation;
    }

    /**
     * Returns the path from the main root segment to this segment.<br
     * />
     * The path is an array of numbers, in which each number is the index of an
     * element/inner segment. The path goes from the root segment
     * towards this segment, but the root segment is left out, because its
     * index is always 0 and it is always present in the flowchart. If this segment
     * is the root, the method returns an array of size 0.
     *
     * @return the index path from the main root segment to this segment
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
        if (super.getParentElement() == null) {
            return new int[path.length - 1]; // the root segment is implied
        } else {
            int[] retPath = super.getParentElement().getPathFromMainSegment(new int[path.length + 1],
                    depth + 1);
            retPath[retPath.length - depth] = super.getParentElement().indexOfInnerSegment(this);
            return retPath;
        }
    }

}
