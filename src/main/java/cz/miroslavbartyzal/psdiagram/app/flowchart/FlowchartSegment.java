package cz.miroslavbartyzal.psdiagram.app.flowchart;

import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.CustomTextFollower;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.font.TextLayout;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.TreeSet;
import jakarta.xml.bind.annotation.*;

/**
 * <p>
 * This abstract class represents a logical segment of the flowchart - a logical
 * unit that in turn contains elements (the flowchart symbols themselves).
 * Every element must be contained in exactly one such segment.</p>
 *
 * <p>
 * The first segment is always the root and is stored in the Flowchart class.
 * A segment contains any number of elements - flowchart symbols. Some
 * elements also allow inserting their own segment (for example the Decision
 * symbol). Such a segment then represents a separate branch of the element,
 * and the segment also holds a reference to its parent element - the
 * element that owns this segment (the decision element in this example).</p>
 *
 * <p>
 * The class has some basic operations for manipulating its
 * elements, such as adding, moving or deleting an element
 * etc., and it also holds the segment description (e.g. "Ano"/"Ne"/"Jinak" (Yes/No/Else)). The class
 * also implements the Iterable interface, so its elements can be iterated
 * in the standard way.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "flowchartSegment")
public abstract class FlowchartSegment<S extends FlowchartSegment<S, E>, E extends FlowchartElement<S, E>>
        implements Iterable<E>
{

    @XmlAttribute(name = "xmlID", required = true)
    @XmlID
    private String xmlID;
    @XmlAttribute(name = "parentElement", required = true)
    @XmlIDREF
    private E parentElement;
    @XmlElement(name = "element")
    private ArrayList<E> lElements = new ArrayList<>(20); // collection holding the elements
    private TextLayout descriptionLayout = null;
    private String description = null;
    @XmlElement(name = "defaultDescription")
    private String defaultDescription = null;
    @XmlElement(name = "customDescription")
    private String customDescription = null;
    private String lastFilledDefaultDescription = null; // the default description before the function became incomplete

    protected FlowchartSegment()
    {
    }

    /**
     * Constructor with a parameter for the parent element of the segment. If
     * this segment is the root, use null.
     *
     * @param parentElement the parent element of the segment
     */
    @SuppressWarnings("LeakingThisInConstructor")
    protected FlowchartSegment(E parentElement)
    {
        if (parentElement == null) {
            xmlID = "0";
        }
        this.parentElement = parentElement;
    }

    /**
     * Abstract method that makes the implementing class return its own
     * instance. It is needed for adding an element to work correctly, because
     * every element must hold a reference to its parent segment.
     *
     * @return the instance of the segment itself
     */
    protected abstract S getThis();

    /**
     * Inserts an element. The "beforeElement" parameter has to be
     * given,
     * which identifies where the inserted element goes. The
     * "element" parameter is the element itself, which is inserted right after
     * the "beforeElement" element.<br />
     * After inserting the element, the method also calls its checkIDUniqueness() method,
     * to keep the identification numbers unique within the whole
     * flowchart.
     *
     * @param beforeElement the element under which the element is inserted
     * @param element the element to insert
     * @return the inserted element
     */
    public E addElement(E beforeElement, E element)
    {
        if (beforeElement == null && lElements.isEmpty()) {
            lElements.add(element);
            element.setParentSegment(getThis());
            element.checkIDUniqueness();
            return lElements.get(0);
        }
        
        int destIndex = lElements.indexOf(beforeElement) + 1;
        if (destIndex < lElements.size()) {
            offsetPairedCommentIfAdded(lElements.get(destIndex), element);
        }
        lElements.add(destIndex, element);
        element.setParentSegment(getThis());
        element.checkIDUniqueness();
        return lElements.get(destIndex);
    }

    /*
     * Inserts an element. The "destIndex" parameter has to be given,
     * which sets the position for the inserted element, as well as the
     * "element" parameter, which is the inserted element itself.<br />
     * The method returns the inserted element.
     *
     * @param destIndex the index to insert the element at
     * @param element the element to insert
     * @return the inserted element
     *
     * protected E addElement(int destIndex, E element) {
     * try {
     * lElements.add(destIndex, element);
     * return lElements.get(destIndex);
     * } catch (IndexOutOfBoundsException e) {
     * throw new Error("IndexOutOfBoundsException!");
     * }
     * }
     */
    /**
     * Moves the given element after the destination element. The given element
     * to move must be contained in this segment, the destination element
     * doesn't have to be.
     *
     * @param elementToMove the element to move
     * @param destinationBeforeElement the element after which the moved
     * element goes
     */
    public void moveElement(E elementToMove, E destinationBeforeElement)
    {
        lElements.remove(elementToMove);
        destinationBeforeElement.getParentSegment().addElement(destinationBeforeElement,
                elementToMove);
    }

    /**
     * Removes an element.
     *
     * @param element the element to remove
     */
    public void removeElement(E element)
    {
        lElements.remove(element);
    }

    /**
     * Returns the requested element by its index.
     *
     * @param index the index of the requested element
     * @return the requested element
     */
    public E getElement(int index)
    {
        return lElements.get(index);
    }

    /**
     * Returns the index of the given element.
     *
     * @param element the element whose index to get
     * @return the index of the given element
     */
    public int indexOfElement(E element)
    {
        return lElements.indexOf(element);
    }

    /**
     * Returns the number of elements in the segment.
     *
     * @return the number of elements in the segment
     */
    public int size()
    {
        return lElements.size();
    }

    /**
     * Finds out whether the segment is empty, i.e. without elements.
     *
     * @return true if the segment is empty
     */
    public boolean isEmpty()
    {
        return lElements.isEmpty();
    }

    /**
     * Finds out whether the given element is contained in this segment.
     *
     * @param element the element whose presence to find out
     * @return true if the element is contained in the segment
     */
    public boolean containsElement(E element)
    {
        return lElements.contains(element);
    }

    /**
     * Returns the parent element of this segment. If the segment is
     * the root, it returns null.
     *
     * @return the parent element of this segment
     */
    public E getParentElement()
    {
        return parentElement;
    }

    /**
     * Sets the segment description. Depending on the layout used, the description
     * text is shown near the segment.
     * The description is used for example with the Decision symbol, where it
     * clearly tells the user which of its branches runs when the condition is
     * not met, or when it is met.
     *
     * @param description the text to set as the segment description
     */
    @XmlElement(name = "description")
    public void setDescription(String description)
    {
        if (description == null || description.equals("")) {
            descriptionLayout = null;
            this.description = null;
        } else {
            TextLayout desc = new TextLayout(description, SettingsHolder.SMALL_CODEFONT,
                    SettingsHolder.FONTRENDERCONTEXT);
            this.descriptionLayout = desc;
            this.description = description;
        }
    }

    /**
     * Returns the segment description as a TextLayout object. This
     * object is used for example to measure the optical bounds of the text and to
     * draw it
     *
     * @return the TextLayout object holding the description text
     */
    public TextLayout getDescriptionLayout()
    {
        return descriptionLayout;
    }

    /**
     * Returns the text of the segment description.
     *
     * @return the text of the segment description
     */
    public String getDescription()
    {
        return description;
    }

    /**
     * Returns the custom text of the segment description.
     *
     * @return the custom text of the segment description
     */
    public String getCustomDescription()
    {
        return customDescription;
    }

    /**
     * Returns the default text of the segment description.
     *
     * @return the default text of the segment description
     */
    public String getDefaultDescription()
    {
        return defaultDescription;
    }

    /**
     * Sets the custom text of the segment. This text is
     * usually written by the user, unlike the default one.
     *
     * @param customDescription the text of the custom segment description
     */
    public void setCustomDescription(String customDescription)
    {
        this.customDescription = customDescription;
    }

    /**
     * Sets the default text of the segment. This text is usually
     * generated automatically, unlike the user's one. The current and the custom text are updated as well when they
     * differ from the default one at most by whitespace, see {@link CustomTextFollower}.
     *
     * @param defaultDescripton the default text of the segment description
     */
    public void setDefaultDescripton(String defaultDescripton)
    {
        if (defaultDescription != null && !defaultDescription.isEmpty()) {
            lastFilledDefaultDescription = defaultDescription;
        }
        String followingDescription = CustomTextFollower.follow(lastFilledDefaultDescription, description,
                defaultDescripton);
        if (followingDescription != null) {
            setDescription(followingDescription);
        }
        String followingCustomDescription = CustomTextFollower.follow(lastFilledDefaultDescription, customDescription,
                defaultDescripton);
        if (followingCustomDescription != null) {
            customDescription = followingCustomDescription;
        }
        this.defaultDescription = defaultDescripton;
    }

    /**
     * Returns an iterator over the elements that this segment contains.
     *
     * @return an iterator over the elements that this segment contains
     */
    @Override
    public Iterator<E> iterator()
    {
        return lElements.iterator();
        /*
         * return new Iterator<E>()
         * {
         * private int actualIndex = -1;
         *
         * @Override
         * public boolean hasNext() {
         * if (lElements.size()-1 > actualIndex) {
         * return true;
         * }
         * return false;
         * }
         *
         * @Override
         * public E next() {
         * actualIndex++;
         * return lElements.get(actualIndex);
         * }
         *
         * @Override
         * public void remove() {
         * lElements.remove(actualIndex);
         * }
         * };
         */
    }

    /**
     * Makes sure that the identification number of this segment and of
     * all its elements (and their inner segments etc.) is unique within the whole
     * flowchart.<br />
     * The identification number is needed when the flowchart is saved to XML.
     */
    public void checkIDUniqueness()
    {
        S mainSegment = getThis();
        while (mainSegment.getParentElement() != null) {
            mainSegment = mainSegment.getParentElement().getParentSegment();
        }
        TreeSet<Integer> bookedIDs = new TreeSet<>();
        getBookedIDs(this, mainSegment, bookedIDs);
        checkIDUniqueness(bookedIDs);
    }

    protected final void checkIDUniqueness(TreeSet<Integer> bookedIDs)
    {
        if (xmlID == null || bookedIDs.contains(Integer.valueOf(xmlID))) {
            // a unique ID has to be obtained
            xmlID = getUniqueID(bookedIDs);
        }
        bookedIDs.add(Integer.valueOf(xmlID));
        for (E element : lElements) {
            element.checkIDUniqueness(bookedIDs);
        }
    }

    protected final void getBookedIDs(Object exception, S segment, TreeSet<Integer> bookedSetToSave)
    {
        if (segment.getXmlID() == null || (exception != null && segment.equals(exception))) {
            return;
        }
        bookedSetToSave.add(Integer.valueOf(segment.getXmlID()));
        for (E element : segment) {
            if (exception == null || !element.equals(exception)) {
                bookedSetToSave.add(Integer.valueOf(element.getXmlID()));
                if (element.getInnerSegments() != null) {
                    for (S innerSegment : element.getInnerSegments()) {
                        if (innerSegment != null) {
                            getBookedIDs(exception, innerSegment, bookedSetToSave);
                        }
                    }
                }
            }
        }
    }

    protected final String getUniqueID(TreeSet<Integer> bookedIDs)
    {
        for (int i = 0; i <= Integer.MAX_VALUE; i++) {
            if (!bookedIDs.contains(i)) {
                return String.valueOf(i);
            }
        }
        return null;
    }

    protected String getXmlID()
    {
        return xmlID;
    }
    
    private void offsetPairedCommentIfAdded(E afterElement, E element) {
        Symbol symbol = element.getSymbol();
        if (symbol.hasPairSymbol() && symbol instanceof Comment) {
            double afterElementWidth = afterElement.getSymbol().getWidth();
            afterElementWidth = Math.floor(afterElementWidth / 2);
            
            Comment comment = (Comment) symbol;
            comment.setCenterX(comment.getCenterX() + afterElementWidth);
            comment.setRelativeX(comment.getRelativeX() + afterElementWidth);
        }
    }

}
