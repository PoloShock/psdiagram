/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.util.ArrayList;
import java.util.TreeSet;
import jakarta.xml.bind.annotation.*;

/**
 * <p>This abstract class represents a logical element of the flowchart - a
 * flowchart symbol.<br />
 * The element wraps the flowchart symbol itself. The element can also
 * own its inner segments (see the FlowchartSegment class), for
 * example a Decision (the true and else branch) or a loop.<br />
 * Each element also stores its parent segment, because every element
 * must be part of some segment.</p>
 *
 * <p>The class has methods for working with the inner segments of the element and for
 * setting the parent segment.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "flowchartElement")
public abstract class FlowchartElement<S extends FlowchartSegment<S, E>, E extends FlowchartElement<S, E>>
{

    @XmlAttribute(name = "xmlID", required = true)
    @XmlID
    private String xmlID;
    @XmlAttribute(name = "parentSegment", required = true)
    @XmlIDREF
    private S parentSegment;
    @XmlAnyElement(lax = true)
    private Symbol symbol;
    @XmlElement(name = "segment", nillable = true)
    private ArrayList<S> lInnerSegments; // index zero marks the else branch!

    protected FlowchartElement()
    {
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
    protected FlowchartElement(S parentSegment, Symbol symbol, int innerOutCount)
    {
//        xmlID = parentSegment.getUniqueID(parentSegment.getBookedIDs(null));
        this.parentSegment = parentSegment;
        this.symbol = symbol;
        if (symbol.getInnerOutsCount() != 0) {
            if (symbol.getInnerOutsCount() != -1) {
                if (symbol.hasElseSegment()) {
                    lInnerSegments = new ArrayList<>(symbol.getInnerOutsCount());
                    for (int i = 0; i < symbol.getInnerOutsCount(); i++) {
                        lInnerSegments.add(null);
                    }
                } else {
                    lInnerSegments = new ArrayList<>(symbol.getInnerOutsCount() + 1);
                    for (int i = 0; i < symbol.getInnerOutsCount() + 1; i++) {
                        lInnerSegments.add(null);
                    }
                }
            } else if (symbol.hasElseSegment() && innerOutCount > 0) {
                lInnerSegments = new ArrayList<>(innerOutCount);
                for (int i = 0; i < innerOutCount; i++) {
                    lInnerSegments.add(null);
                }
            } else if (!symbol.hasElseSegment() && innerOutCount > 0) {
                lInnerSegments = new ArrayList<>(innerOutCount + 1);
                for (int i = 0; i < innerOutCount + 1; i++) {
                    lInnerSegments.add(null);
                }
            } else if (innerOutCount == 0) {
                //MyJOptionPane.showMessageDialog(null, "You must specify number of inner outs for this symbol!", "Error", JOptionPane.ERROR_MESSAGE);
                throw new Error("You must specify number of inner outs for this symbol!");
            } else {
                throw new Error("Specified number of inner outs is incorrect!");
            }
        }
    }

    /**
     * Adds an inner segment.
     *
     * @param segment the segment to add as an inner one
     */
    public void addInnerSegment(S segment)
    {
        if (symbol.getInnerOutsCount() != -1) {
            throw new Error("You can not add inner outs for this symbol!");
        }
        lInnerSegments.ensureCapacity(lInnerSegments.size() + 1);
        lInnerSegments.add(segment);
        segment.checkIDUniqueness();
    }

    /**
     * Sets the given segment at a specific index of the inner
     * segments.
     *
     * @param index the index of the place to put the segment
     * @param segment the segment to put in as an inner one
     */
    public void setInnerSegment(int index, S segment)
    {
        if (index > lInnerSegments.size() - 1 || index < 0) {
            throw new Error("Specified index is out of innerSegments range!");
        }
        lInnerSegments.set(index, segment);
        segment.checkIDUniqueness();
    }

    /**
     * Removes the given inner segment of this element.
     *
     * @param segment the segment to remove
     */
    public void removeInnerSegment(S segment)
    {
        if (symbol.getInnerOutsCount() != -1) {
            throw new Error("You can not remove inner outs for this symbol!");
        } else if ((!symbol.hasElseSegment() && getInnerSegmentsCount() < 2) || (symbol.hasElseSegment() && getInnerSegmentsCount() < 3)) {
            throw new Error("You can not remove any more inner outs for this symbol!");
        }
        lInnerSegments.remove(segment);
        lInnerSegments.trimToSize();
    }

    /**
     * Returns the inner segment at the given index.
     *
     * @param index the index of the place to return the inner segment from
     * @return the inner segment at the given index
     */
    public S getInnerSegment(int index)
    {
        return lInnerSegments.get(index);
    }

    /**
     * Returns the collection of all the inner segments of this element.
     *
     * @return the collection of all the inner segments of this element
     */
    public ArrayList<S> getInnerSegments()
    {
        return lInnerSegments;
    }

    /**
     * Returns the index of the given inner segment.
     *
     * @param segment the segment whose index to find
     * @return the index of the given segment
     */
    public int indexOfInnerSegment(S segment)
    {
        return lInnerSegments.indexOf(segment);
    }

    /**
     * Returns the number of inner segments of this element.
     *
     * @return the number of inner segments of this element
     */
    public int getInnerSegmentsCount()
    {
        if (lInnerSegments == null) {
            return 0;
        }
        return lInnerSegments.size();
    }

    /**
     * Finds out whether the given segment is one of the inner segments
     * of this element.
     *
     * @param segment the segment whose presence to find out
     * @return true if the segment is one of the inner segments of this
     * element, false if not
     */
    public boolean containsInnerSegment(S segment)
    {
        return lInnerSegments.contains(segment);
    }

    /**
     * Sets the parent segment of this element.
     *
     * @param parentSegment the segment to set as the parent
     */
    void setParentSegment(S parentSegment)
    {
        this.parentSegment = parentSegment;
    }

    /**
     * Returns the symbol that this element wraps.
     *
     * @return the symbol that this element wraps
     */
    public Symbol getSymbol()
    {
        return symbol;
    }

    /**
     * Returns the parent segment of this element.
     *
     * @return the parent segment of this element
     */
    public S getParentSegment()
    {
        return parentSegment;
    }

    /**
     * Makes sure that the identification number of this element and of
     * all its inner segments (and their elements etc.) is unique within the whole
     * flowchart.<br />
     * The identification number is needed when the flowchart is saved to XML.
     */
    public void checkIDUniqueness()
    {
        S mainSegment = parentSegment;
        while (mainSegment.getParentElement() != null) {
            mainSegment = mainSegment.getParentElement().getParentSegment();
        }
        TreeSet<Integer> bookedIDs = new TreeSet<>();
        parentSegment.getBookedIDs(this, mainSegment, bookedIDs);
        checkIDUniqueness(bookedIDs);
    }

    protected final void checkIDUniqueness(TreeSet<Integer> bookedIDs)
    {
        if (xmlID == null || bookedIDs.contains(Integer.valueOf(xmlID))) {
            // a unique ID has to be obtained
            xmlID = parentSegment.getUniqueID(bookedIDs);
        }
        bookedIDs.add(Integer.valueOf(xmlID));
        if (lInnerSegments != null) {
            for (S segment : lInnerSegments) {
                if (segment != null) {
                    segment.checkIDUniqueness(bookedIDs);
                }
            }
        }
    }

    protected String getXmlID()
    {
        return xmlID;
    }

}
