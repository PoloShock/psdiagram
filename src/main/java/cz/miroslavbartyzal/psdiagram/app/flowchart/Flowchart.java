/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart;

import java.util.ArrayList;
import java.util.Iterator;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * <p>This class wraps the flowchart itself, including its logical
 * structure (segments with elements).<br />
 * It has some basic operations on the flowchart, such as iterating over its
 * segments and getting the root segment.</p>
 *
 * <p>The flowchart is logically arranged into segments. Segments contain
 * only any number of elements. Elements, which hold the flowchart symbols, can
 * in turn contain segments. So in the end the flowchart consists of variously
 * nested segments, which contain the elements (symbols) of the
 * flowchart.</p>
 *
 * <p>The whole structure resembles a tree, with its own specific
 * rules.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "flowchart")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "flowchart")
public final class Flowchart<S extends FlowchartSegment<S, E>, E extends FlowchartElement<S, E>>
        implements Iterable<S>
{

    @XmlElement(name = "mainSegment", required = true)
    private S mainSegment;

    private Flowchart()
    {
    }

    /**
     * Constructor with the required parameter for the root (first) segment of the flowchart.
     *
     * @param mainSegment the root (first) segment of the flowchart
     */
    public Flowchart(S mainSegment)
    {
        this.mainSegment = mainSegment;
    }

    /**
     * Returns the root segment of the flowchart.
     *
     * @return the root segment of the flowchart
     */
    public S getMainSegment()
    {
        return mainSegment;
    }

    //Handled in the segment itself...
    /*
     * public E findParentElement(S segment) {
     * if (segment.equals(mainSegment)) {
     * return null;
     * }
     * for (S sgmnt: this) {
     * for (E element: sgmnt) {
     * if (element.containsInnerSegment(segment)) {
     * return element;
     * }
     * }
     * }
     * return null;
     * }
     */
    //?
    /*
     * public E getIncompleteElement() {
     * for (S segment: this) {
     * if (segment.isEmpty()) {
     * E element = segment.getParentElement();
     * if (!(element.getSymbol() instanceof Decision)) {
     * return element;
     * } else if (element.indexOfInnerSegment(segment) == 0) {
     * return element;
     * }
     * }
     * }
     * return null;
     * }
     */
    /**
     * Returns an iterator over the segments that this flowchart contains.
     *
     * @return an iterator over the segments that this flowchart contains
     */
    @Override
    public Iterator<S> iterator()
    {
        return new myIterator();
    }

    private final class myIterator implements Iterator<S>
    {

        private ArrayList<S> lSubFlowchartSegments = new ArrayList<>(20);
        private S actualSegment;

        public myIterator()
        {
            lSubFlowchartSegments.add(mainSegment);
        }

        @Override
        public boolean hasNext()
        {
            if (lSubFlowchartSegments.size() > 0) {
                return true;
            }
            return false;
        }

        @Override
        public S next()
        {
            actualSegment = lSubFlowchartSegments.get(0);
            lSubFlowchartSegments.remove(0);
            if (actualSegment != null) {
                for (E element : actualSegment) {
                    if (element.getInnerSegmentsCount() > 0) {
                        lSubFlowchartSegments.addAll(element.getInnerSegments());
                    }
                }
            }
            return actualSegment;
        }

        @Override
        public void remove()
        {
            actualSegment.getParentElement().removeInnerSegment(actualSegment);
            actualSegment = null;
        }

    }

}
