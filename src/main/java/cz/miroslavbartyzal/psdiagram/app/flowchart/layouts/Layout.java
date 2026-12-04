/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import javax.swing.JMenuItem;

/**
 * <p>
 * This interface defines a layout.<br />
 * The layout takes care of the whole graphical display of the flowchart, i.e.
 * for example drawing the symbols and their texts at the right positions, drawing
 * the connecting lines (paths) between the symbols and, last but not least, placing the segment descriptions.
 * </p>
 * <p>
 * The layout also provides the operations on the flowchart itself, such as
 * adding, moving and deleting a symbol.
 * </p>
 * <p>
 * In general a layout can work in two different modes: the edit mode
 * and the non-edit preview mode.<br />
 * In edit mode the flowchart is shown including the so-called "joints" (see
 * below) and the currently focused symbol-joint pair is drawn.<br />
 * The non-edit preview mode shows the flowchart in its basic form, without
 * joints and without the focused pair. No changes to the flowchart are
 * expected in this mode.
 * </p>
 * <p>
 * A joint is the place of a potential new symbol. When the user inserts a
 * symbol, it always goes in place of the focused joint, most often after the focused
 * symbol. A joint-symbol pair is always focused. There must always be exactly
 * one such focused pair.
 * </p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public interface Layout
{

    public static final Color FOCUSED_UP_COLOR = new Color(184, 209, 255);
    public static final Color FOCUSED_DOWN_COLOR = FOCUSED_UP_COLOR.darker();
    public static final Color FOCUSED_ERROR_UP_COLOR = new Color(246, 176, 175);
    public static final Color FOCUSED_ERROR_DOWN_COLOR = new Color(183, 49, 47);

//     static final int defaultSymbolPadding = 14;
//     public static final int defaultFlowchartPadding = 15;
//     public static final int defaultArrowLength = 12;
    /**
     * Draws the flowchart using the Graphics2D
     * instance.
     *
     * @param g2d the Graphics2D instance used to draw the
     * flowchart
     * @param clipShadow how the shadows of the symbols should be
     * drawn.<br />
     * True - the shadows are drawn by the outline of the symbol - more computationally demanding,
     * used for the PDF export<br />
     * False - the shadows are drawn without clipping, at the full size of the symbol. The symbol
     * is drawn afterwards, which covers the required part of the shadow and gives
     * the same effect as the clipping method.
     */
    public void paintFlowchart(Graphics2D g2d, boolean clipShadow);

    /**
     * Checks whether the given connecting line (path) should have an arrow at its end.<br />
     * It is calculated from the orientation of the line. If its end is to the left of
     * or above its start, the line should have an arrow according to the Czech
     * standard.<br />
     * The method returns the original line (shortened by the length of the
     * arrow, if any) and the shape of the arrow itself.
     *
     * @param path the connecting line to check
     * @return an array of two items. The first is the original line (shortened by the length
     * of the arrow, if any), the second item is the arrow itself; null when no arrow is needed.
     */
    public Path2D[] shouldBeArrow(Path2D path);

    /**
     * Adds the given symbol in place of the focused joint.
     *
     * @param symbol the symbol to add
     * @return the element that represents the added symbol
     */
    public LayoutElement addNewSymbol(Symbol symbol);

    /**
     * Adds the given symbol in place of the focused joint.
     *
     * @param symbol the symbol to add
     * @param innerOutCount the requested number of inner segments of the added
     * symbol
     * @return the element that represents the added symbol
     */
    public LayoutElement addNewSymbol(Symbol symbol, int innerOutCount);

    /**
     * Moves the given element in the order after the given element.
     *
     * @param elementToMove the element to move
     * @param destinationBeforeElement the element after which the moved
     * element should go
     */
    public void moveElement(LayoutElement elementToMove, LayoutElement destinationBeforeElement);

    /**
     * Deletes the given element. Any other elements that depend on it, such as
     * paired comments or paired elements, are deleted with
     * it.
     *
     * @param element the element to delete
     */
    public void removeElement(LayoutElement element);

    /**
     * Deletes the given element. Any other elements that depend on it, such as
     * paired comments or paired elements, are deleted with
     * it.
     * The focused joint will be the one where an added symbol would replace
     * the symbol just deleted.
     *
     * @param element the element to delete
     */
    public void removeElementFocusItsJoint(LayoutElement element);

    /**
     * The focus marking of the corresponding symbol won't be drawn. Calling this method cancels
     * noFocusPaint.
     * This state is cancelled by adding a new symbol to the flowchart.
     */
    public void setFocusJointOnly();

    /**
     * The layout visually stops drawing any focus.
     * This state is cancelled by adding a new symbol to the flowchart.
     */
    public void setNoFocusPaint();

    public void setFocusPaintToDefault();

    /**
     * Returns the flowchart as a Flowchart instance.
     *
     * @return the Flowchart instance representing the flowchart
     */
    public Flowchart<LayoutSegment, LayoutElement> getFlowchart();

    /**
     * Sets the flowchart to display.
     * <p/>
     * @param flowchart the flowchart to display
     */
    public void setFlowchart(Flowchart<LayoutSegment, LayoutElement> flowchart);

    /**
     * Returns the state of the edit mode.
     *
     * @return the state of the edit mode
     */
    public boolean getEditMode();

    /**
     * Sets the edit mode.
     *
     * @param editMode the requested state of the edit mode
     */
    public void setEditMode(boolean editMode);

    /**
     * Returns the set length of the arrow of a connecting line.
     *
     * @return the set length of the arrow of a connecting line
     */
    public int getArrowLength();

    /**
     * Sets the arrow length.
     *
     * @param arrowLength the requested arrow length
     */
    public void setArrowLength(int arrowLength);

    /**
     * Returns the set flowchart padding.<br />
     * The flowchart padding is a padding of the set number of pixels on each side
     * of the flowchart.
     *
     * @return the set flowchart padding
     */
    public int getFlowchartPadding();

    /**
     * Sets the flowchart padding.<br />
     * The flowchart padding is a padding of the set number of pixels on each side
     * of the flowchart.
     *
     * @param flowchartPadding the requested flowchart padding
     */
    public void setFlowchartPadding(int flowchartPadding);

    /**
     * Returns the set "between-symbol" padding.<br />
     * The between-symbol padding is the minimum padding between
     * symbols.
     *
     * @return the set minimum between-symbol padding
     */
    public int getSymbolPadding();

    /**
     * Sets the "between-symbol" padding..<br />
     * The between-symbol padding is the minimum padding between
     * symbols.
     *
     * @param symbolPadding the requested minimum between-symbol
     * padding
     */
    public void setSymbolPadding(int symbolPadding);

    /**
     * Sets the given element as focused.<br />
     * It also sets the corresponding joint as focused.
     *
     * @param focusedElement the element to set as focused
     */
    public void setFocusedElement(LayoutElement focusedElement);

    /**
     * Returns the currently focused symbol.<br />
     * If a joint is focused, it returns null. To get the focused element that
     * has no focus, use the getFocusedJoint method.
     *
     * @return the currently focused symbol
     */
    public LayoutElement getFocusedElement();

    /**
     * Sets the given joint as focused.<br />
     * It also sets the corresponding element as focused.
     *
     * @param focusedJoint the joint to set as focused
     */
    public void setFocusedJoint(Joint focusedJoint);

    /**
     * Returns the collection of all the joints of the flowchart.
     *
     * @return the collection of all the joints of the flowchart
     */
    public ArrayList<Joint> getlJoints();

    /**
     * Creates and returns the connecting line (path) of a Comment symbol.<br />
     * (the connecting line of a Comment symbol is given by coordinates relative
     * to its start)
     *
     * @param commentSymbol the Comment symbol whose connecting line should be returned
     * @param fromSymbol for a paired comment, the symbol the comment
     * belongs to; for an unpaired comment, null
     * @return the connecting line of the Comment symbol
     */
    public Path2D getCommentPathFromRelative(Comment commentSymbol, Symbol fromSymbol);

    /**
     * Finds the other element of a pair.
     *
     * @param element the first element of the pair
     * @return the second element of the pair
     */
    public LayoutElement findMyPairedElement(LayoutElement element);

    /**
     * Finds the other symbol of a pair.
     *
     * @param symbol the first symbol of the pair
     * @return the second symbol of the pair
     */
    public Symbol findMyPairedSymbol(Symbol symbol);

    /**
     * Finds the corresponding element that represents the given
     * symbol.
     *
     * @param symbol the symbol whose element should be found
     * @return the element representing the given symbol
     */
    public LayoutElement findMyElement(Symbol symbol);

    /**
     * Returns all the Comment symbols of the flowchart.
     *
     * @return a collection of all the Comment symbols of the flowchart
     */
    public ArrayList<Comment> getlCommentSymbols();

    /**
     * The key method of the layout. It makes the layout recalculate the whole
     * placement of the symbols, connecting lines (paths) and segment descriptions.
     */
    public void prepareFlowchart();

    /**
     * Sets the Comment symbol whose connecting line (path) should be
     * highlighted.
     *
     * @param boldPathComment the Comment symbol whose connecting line should be highlighted
     */
    public void setBoldPathComment(Comment boldPathComment);

    /**
     * Returns the Comment symbol whose connecting line (path) is currently highlighted
     * for shaping it.
     *
     * @return the Comment symbol whose connecting line is currently highlighted for
     * shaping
     */
    public Comment getBoldPathComment();

    /**
     * Returns the current height of the flowchart.
     *
     * @return the current height of the flowchart
     */
    public double getHeight();

    /**
     * Returns the current width of the flowchart.
     *
     * @return the current width of the flowchart
     */
    public double getWidth();

    /**
     * Returns all the elements that depend on the given element.<br />
     * It is used e.g. when deleting an element, where the element has to be deleted
     * together with all its dependent elements.
     *
     * @param element the element whose dependent elements have to be found
     * @return a collection of the elements that depend on the given element
     */
    public ArrayList<LayoutElement> getMeAndMyDependants(LayoutElement element);

    /**
     * Inserts several elements at once. The elements are inserted in place of the
     * currently focused joint.
     *
     * @param elements the collection of elements to insert
     */
    public void addElements(ArrayList<LayoutElement> elements);

    /**
     * Returns the currently focused joint.
     *
     * @return the currently focused joint
     */
    public Joint getFocusedJoint();

    /**
     * Returns the possible settings of the specific layout.
     *
     * @return the possible settings of the specific layout
     */
    public ArrayList<JMenuItem> getSettings();

    /**
     * Returns the Stroke instance used to draw the connecting lines (paths) after the Goto
     * symbol
     *
     * @return the Stroke instance used to draw the connecting lines after the Goto symbol
     */
    public BasicStroke getGotoStroke();

    /**
     * Returns the Stroke instance used to draw the comments'
     * connecting lines (paths)
     *
     * @return the Stroke instance used to draw the comments' connecting lines
     */
    public BasicStroke getCommentStroke();

}
