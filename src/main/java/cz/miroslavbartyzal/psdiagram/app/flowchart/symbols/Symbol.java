package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import java.awt.Color;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * <p>
 * This interface defines a flowchart symbol.<br />
 * A symbol is further defined by several key attributes, such as its shape,
 * text, text position, color and several logical parameters that are important for
 * the layout to draw it correctly.
 * </p>
 * <p>
 * The functions of the logical parameters:<br />
 * - hasElseSegment: whether the symbol has an else branch (like if,
 * switch).<br />
 * - hasPairSymbol: whether the symbol owns a paired element. A paired element
 * is e.g. the LoopEnd symbol. So the hasPairSymbol attribute says that
 * the layout expects the paired part after this symbol. The paired part itself
 * doesn't have this attribute on.<br />
 * - overHang: the connecting line (path) from this symbol to the next one is
 * drawn as a side arrow.<br />
 * - padded: whether the symbol is indented. This means that a connecting line (path)
 * can enter/leave the symbol only from the top/bottom.<br />
 * </p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public interface Symbol
{

    /**
     * Sets the text inside the symbol to the requested
     * value. The required size of the symbol is recalculated as well.
     *
     * @param value the requested text inside the symbol
     */
    public void setValueAndSize(String value);

    /**
     * Sets a different font style. Only the look of the text changes: the size of the symbol and the positions of the
     * text lines stay as they are for the plain text.
     * Use java.awt.Font.PLAIN or Font.BOLD.
     * <p/>
     * @param style the requested font style
     */
    public void resetFontStyle(int style);

    /**
     * Sets the position of the symbol to the requested X coordinate of the
     * center of the symbol.
     *
     * @param x the requested X coordinate of the center of the symbol
     */
    public void setCenterX(double x);

    /**
     * Sets the position of the symbol to the requested Y coordinate of the
     * center of the symbol.
     *
     * @param y the requested Y coordinate of the center of the symbol
     */
    public void setCenterY(double y);

    /**
     * Returns the X coordinate of the center of the symbol.
     *
     * @return the X coordinate of the center of the symbol
     */
    public double getCenterX();

    /**
     * Returns the Y coordinate of the center of the symbol.
     *
     * @return the Y coordinate of the center of the symbol
     */
    public double getCenterY();

    /**
     * Returns the X coordinate of the symbol.
     *
     * @return the X coordinate of the symbol
     */
    public double getX();

    /**
     * Returns the Y coordinate of the symbol.
     *
     * @return the Y coordinate of the symbol
     */
    public double getY();

    //public void setShape(Shape shape);
    /**
     * Returns the current width of the symbol.
     *
     * @return the current width of the symbol
     */
    public double getWidth();

    /**
     * Returns the current height of the symbol.
     *
     * @return the current height of the symbol
     */
    public double getHeight();

    //public void setValue(String value);
    //public void setInnerOutsCount(int innerOutsCount);
    /**
     * Sets the border color of the symbol.
     *
     * @param borderColor the requested border color of the symbol
     */
    public void setBorderColor(Color borderColor);

    /**
     * Returns the border color of the symbol
     *
     * @return the border color of the symbol
     */
    public Color getBorderColor();

    /**
     * Sets the top color of the fill gradient of the symbol.<br />
     * If null is set, the symbol isn't filled with any color.<br />
     * If the bottom fill color isn't set, the symbol isn't filled with a
     * gradient.
     *
     * @param shapeUpColor the requested top fill color of the symbol
     */
    public void setShapeUpColor(Color shapeUpColor);

    /**
     * Returns the top color of the fill gradient of the symbol.
     *
     * @return the top fill color of the symbol
     */
    public Color getShapeUpColor();

    /**
     * Sets the bottom color of the fill gradient of the symbol. If null is
     * given, the symbol isn't filled with a gradient, and the top color
     * of the symbol is used.
     *
     * @param shapeDownColor the requested bottom fill color of the symbol
     */
    public void setShapeDownColor(Color shapeDownColor);

    /**
     * Returns the bottom color of the fill gradient of the symbol.
     *
     * @return the bottom fill color of the symbol
     */
    public Color getShapeDownColor();

    /**
     * Returns the current text value inside the symbol.
     *
     * @return the current text value inside the symbol
     */
    public String getValue();

    /**
     * Returns the custom text value inside the symbol.
     *
     * @return the custom text value inside the symbol
     */
    public String getCustomValue();

    /**
     * Sets the custom text value inside the symbol. This
     * text is usually written by the user, unlike the default one.
     *
     * @param customValue the requested custom text value inside the symbol
     */
    public void setCustomValue(String customValue);

    /**
     * Returns the default text value inside the symbol.
     *
     * @return the default text value inside the symbol
     */
    public String getDefaultValue();

    /**
     * Sets the default text value inside the symbol. This text
     * is usually generated automatically, unlike the user's one.
     *
     * @param defaultValue the requested default text value inside the symbol
     */
    public void setDefaultValue(String defaultValue);

    /**
     * Returns the text inside the symbol line by line, as
     * TextLayout instances.
     *
     * @return the text inside the symbol line by line, as TextLayout instances
     */
    public ArrayList<TextLayout> getTextLayoutLines();

    /**
     * Returns the points that give the positions of the text lines of the symbol.
     *
     * @return a collection of the points that give the positions of the text lines
     */
    public ArrayList<Point2D> getTextLayoutOrigins();

    /**
     * Returns the possible number of inner segments of the symbol.<br />
     * 0 - the symbol can't have any inner segments
     * -1 - the symbol can have any number of inner segments
     * x - the symbol has exactly x inner segments
     *
     * @return the possible number of inner segments of the symbol
     */
    public int getInnerOutsCount();

    /**
     * Returns the minimum height of the symbol.
     *
     * @return the minimum height of the symbol
     */
    public double getMinHeight();

    /**
     * Returns the minimum width of the symbol.
     *
     * @return the minimum width of the symbol
     */
    public double getMinWidth();

    /**
     * Returns the definition of the shape of the symbol through the Shape interface.
     *
     * @return the shape of the symbol
     */
    public Shape getShape();

    //public void setHasElseSegment(boolean hasElseSegment);
    /**
     * Returns whether the symbol should be drawn with its shadow.
     *
     * @return true when the symbol should be drawn with its own shadow
     */
    public boolean hasShadow();

    /**
     * Sets whether the symbol should be drawn with its
     * shadow.
     *
     * @param hasShadow whether the symbol has a shadow
     */
    public void setHasShadow(boolean hasShadow);

    /**
     * Returns whether the symbol has an else branch.
     *
     * @return true when the symbol has an else branch
     */
    public boolean hasElseSegment();

    /**
     * Sets whether this symbol has a paired symbol.
     *
     * @param hasPairSymbol whether this symbol has a paired symbol
     */
    public void setHasPairSymbol(boolean hasPairSymbol);

    /**
     * Returns whether the symbol has its paired symbol.
     *
     * @return true when the symbol has its paired symbol
     */
    public boolean hasPairSymbol();

    //public void setOverHang(boolean overHang);
    /**
     * Returns whether the symbol should be drawn with a side
     * arrow.
     *
     * @return true when the symbol should be drawn with a side arrow
     */
    public boolean isOverHang();

    //public void setPadded(boolean padded);
    /**
     * Returns whether the symbol should be indented.
     *
     * @return true when the symbol should be indented
     */
    public boolean isPadded();

    /**
     * Returns the point where the border of the symbol meets the ray given by
     * the input coordinates and the center of the symbol.
     *
     * @param sourcePointX the X coordinate of the start point of the ray
     * @param sourcePointY the Y coordinate of the start point of the ray
     * @return the point where the border of the symbol meets the ray given by the input
     * coordinates and the center of the symbol
     */
    public Point2D getIntersectionPoint(double sourcePointX, double sourcePointY);

    /**
     * Returns true when the given point is inside the shape of the symbol.
     *
     * @param p the point to evaluate
     * @return true when the given point is inside the shape of the symbol
     */
    public boolean contains(Point2D p);

    /**
     * Returns the default description texts of the inner segments of the
     * symbol (for example the Decision symbol with its "Ano", "Ne" (Yes, No)).<br />
     * These default descriptions concern only the branches that don't get any
     * default value from the symbol function.
     *
     * @return the default description texts of the inner segments of the symbol
     */
    public String[] getDefaultSegmentDescriptions(); // these descriptions concern only the branches that don't get any default value from the symbol function!

    /**
     * Returns the symbol function. The symbol functions are returned as a
     * map, where the key is the command identifier and the value is the command value.
     *
     * @return the symbol function
     */
    public LinkedHashMap<String, String> getCommands(); // LinkedHashMap is required because of saving to xml - to always get the same result, the commands of the function must always be in the same order. Otherwise checking whether the saved flowchart equals the current one wouldn't work, and undo/redo wouldn't work correctly

    /**
     * Sets the symbol function.
     *
     * @param commands the map that defines the symbol functions
     */
    public void setCommands(LinkedHashMap<String, String> commands); // LinkedHashMap is required because of saving to xml - to always get the same result, the commands of the function must always be in the same order. Otherwise checking whether the saved flowchart equals the current one wouldn't work, and undo/redo wouldn't work correctly

    public boolean areCommandsValid();

    public void setCommandsValid(boolean commandsValid);

    public Color getErrorBorderColor();

    public Color getErrorShapeUpColor();

    public Color getErrorShapeDownColor();

}
