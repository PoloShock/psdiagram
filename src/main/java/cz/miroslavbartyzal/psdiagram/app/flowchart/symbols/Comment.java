package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.Font;
import java.awt.font.TextLayout;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * <p>
 * This class represents the Comment symbol ("Anotace - komentář" (Annotation - comment) in the UI).<br />
 * A comment can be paired, i.e. bound to some other non-comment symbol,
 * or unpaired, standing alone on its own row.</p>
 *
 * <p>
 * The comment also holds the relative coordinates of the connecting line (path) that leads from
 * its start to this symbol. This line can be broken at any number of
 * points.<br />
 * Based on the last relative point of the line, the comment is also automatically
 * oriented to the right or to the left, so that the line doesn't reach into the space
 * of the symbol itself.</p>
 *
 * <p>
 * When the comment is wrapped as an Element, the connecting line (path) to the next element holds
 * exactly the comment's connecting line to the Comment symbol itself. So the comment
 * element stands alone with its line, and it is up to the layout to calculate and store
 * correctly the line that leads past this comment from the previous non-comment element to
 * the next non-comment element.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
@XmlRootElement(name = "comment")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "comment")
public final class Comment extends AbstractSymbol
{

    private final Path2D myShape = new Path2D.Double(Path2D.WIND_NON_ZERO, 3);
    @XmlElement(name = "relativePointToSymbol")
    private ArrayList<Point2D> lRelativeMiddlePointsToSymbol = new ArrayList<>();
    private boolean toRightSite = true;
    @XmlElement(name = "alwaysLeftAlign")
    private boolean alwaysLeftAlign = false;
    @XmlElement(name = "relativeX")
    private double relativeX = 0; // relative position of the comment against the start, points to the center X coordinate, not the real X
    @XmlElement(name = "relativeY")
    private double relativeY = 0; // points to the center Y coordinate, not the real one
    private double maxWidthText = 0;
    private Symbol followedSymbol = null; // the paired symbol that the relative coordinates belong to
    private double followedHalfWidth; // the half size of the paired symbol that the relative coordinates belong to
    private double followedHalfHeight;

    private Comment()
    {
        this("", false);
    }

    private boolean getPaired()
    {
        return super.hasPairSymbol();
    }

    @XmlElement(name = "paired")
    private void setPaired(boolean paired)
    {
        super.setHasPairSymbol(paired);
    }

    Comment(boolean paired)
    {
        this(null, paired);
    }

    Comment(String value, boolean paired)
    {
        // width:height ratio - 1.5:10
        super(7.5, 50);
        super.setShape(myShape);
        setValueAndSize(value);
        super.setShapeUpColor(null);
        if (paired) {
            super.setHasPairSymbol(paired);
        }
        relativeX = 50;
        relativeY = -10;
    }

    @Override
    public void resetFontStyle(int style)
    {
        if (super.getValue() != null && !super.getValue().equals("")) {
            setValueAndSize(super.getValue(), style);
        }
    }

    private void setValueAndSize(String value, int fontStyle)
    {
        maxWidthText = 0;
        ArrayList<TextLayout> textLayoutLines = super.getTextLayoutLines();
        ArrayList<Point2D> textLayoutOrigins = super.getTextLayoutOrigins();
        textLayoutLines.clear();
        textLayoutOrigins.clear();
        if (value == null) {
            value = "";
        }
        super.setValue(value);

        if (value.equals("")) {
            reposResizeSymbol(getCenterX(), myShape.getBounds2D().getY(), super.getMinWidth(),
                    super.getMinHeight()); // to the minimum values
            return;
        }
        int textPadding = super.getTextPadding();
        int textLeading = super.getTextLeading();
        String[] lines = value.split("\\n");
        double textsHeigt = textPadding;
        for (int i = 0; i < lines.length; i++) { // measure the height of the texts and the widest text
            if (lines[i].equals("")) {
                lines[i] = " ";
            }
            TextLayout textLayout = new TextLayout(lines[i], SettingsHolder.CODEFONT.deriveFont(
                    fontStyle), SettingsHolder.FONTRENDERCONTEXT);
            if (textLayout.getBounds().getWidth() > maxWidthText) {
                maxWidthText = textLayout.getBounds().getWidth();
            }
            textsHeigt += textLayout.getBounds().getHeight() + textLeading;
            textLayoutLines.add(textLayout);
        }
        textsHeigt += textPadding - textLeading; // correction - the last textlayout shouldn't have contained textLeading...

        if (textsHeigt != myShape.getBounds2D().getHeight()) {
            if (textsHeigt > super.getMinHeight()) {
                reposResizeSymbol(getCenterX(), myShape.getBounds2D().getY(), super.getMinWidth(),
                        textsHeigt); // adjust the height to match the height of the texts - important for the following calculation of the text placement
                textsHeigt = textPadding;
            } else {
                reposResizeSymbol(getCenterX(), myShape.getBounds2D().getY(), super.getMinWidth(),
                        super.getMinHeight()); // minimum values
                textsHeigt = (myShape.getBounds2D().getHeight() - textsHeigt + 2 * textPadding) / 2;
            }
        } else {
            textsHeigt = textPadding;
        }

        for (int i = 0; i < lines.length; i++) { // this can't be done in the first loop, because the height of the symbol has to be adjusted first to match
            TextLayout textLayout = textLayoutLines.get(i);
            double boundsX = getCenterX(); // the mouth of the arrow
            if (toRightSite) {
                boundsX += super.getMinWidth();
            } else if (!alwaysLeftAlign) {
                boundsX -= super.getMinWidth() + textLayout.getBounds().getWidth();
            } else {
                boundsX -= super.getMinWidth() + maxWidthText;
            }

            textLayoutOrigins.add(new Point2D.Double(boundsX - textLayout.getBounds().getX(),
                    myShape.getBounds2D().getY() + textsHeigt - textLayout.getBounds().getY()));
            textsHeigt += textLayout.getBounds().getHeight() + textLeading;
        }
    }

    /**
     * The method overrides the AbstractSymbol one, so that the symbol is
     * enlarged/shrunk only along its Y coordinate - i.e. only its height.
     *
     * @param value the requested text inside the symbol
     */
    @Override
    public void setValueAndSize(String value)
    { // only the height matters here, so this overrides the abstract class
        setValueAndSize(value, Font.PLAIN);
    }

    /**
     * Sets the position of the symbol to the requested X coordinate of the
     * center of the symbol. The relative coordinates of the comment line
     * are also recalculated automatically.
     *
     * @param x the requested X coordinate of the center of the symbol
     */
    @Override
    public void setCenterX(double x)
    {
        // centrerX = X of the mouth
        reposResizeSymbol(x, myShape.getBounds2D().getY(), super.getMinWidth(),
                myShape.getBounds2D().getHeight());
    }

    /**
     * Sets the position of the symbol to the requested Y coordinate of the
     * center of the symbol. The relative coordinates of the comment line
     * are also recalculated automatically.
     *
     * @param y the requested Y coordinate of the center of the symbol
     */
    @Override
    public void setCenterY(double y)
    {
        // centrerY = Y of the mouth
        reposResizeSymbol(getCenterX(), y - myShape.getBounds2D().getHeight() / 2,
                super.getMinWidth(), myShape.getBounds2D().getHeight());
    }

    @Override
    void setRect(double x, double y, double width, double height)
    {
        /*
         * myShape.reset();
         * if (toRightSite) {
         * myShape.moveTo(x + super.getMinWidth(), y);
         * myShape.lineTo(x, y);
         * myShape.lineTo(x, y + height);
         * myShape.lineTo(x + super.getMinWidth(), y + height);
         * } else {
         * myShape.moveTo(x, y);
         * myShape.lineTo(x + super.getMinWidth(), y);
         * myShape.lineTo(x + super.getMinWidth(), y + height);
         * myShape.lineTo(x, y + height);
         * }
         */

        myShape.reset();
        double myWidth;
        if (toRightSite) {
            myWidth = super.getMinWidth();
        } else {
            myWidth = -super.getMinWidth();
        }
        myShape.moveTo(x + myWidth, y);
        myShape.lineTo(x, y);
        myShape.lineTo(x, y + height);
        myShape.lineTo(x + myWidth, y + height);
    }

    /**
     * Returns the point where the line enters the comment.<br />
     * It is assumed that the layout asks for it in order to place
     * this comment. So based on the result, the comment is reoriented to
     * the left/right side if needed.
     *
     * @param sourcePointX the X coordinate of the start point of the ray
     * @param sourcePointY the Y coordinate of the start point of the ray
     * @return the point where the line enters the comment
     */
    @Override
    public Point2D getIntersectionPoint(double sourcePointX, double sourcePointY)
    {
        if (!toRightSite && sourcePointX < getCenterX()) {
            toRightSite = true;
            //relativeX += super.getMinWidth();
            reposResizeSymbol(myShape.getBounds2D().getMaxX(), myShape.getBounds2D().getY(),
                    super.getMinWidth(), myShape.getBounds2D().getHeight());
            setValueAndSize(super.getValue());
        } else if (toRightSite && sourcePointX > getCenterX()) {
            toRightSite = false;
            //relativeX -= super.getMinWidth();
            reposResizeSymbol(myShape.getBounds2D().getX(), myShape.getBounds2D().getY(),
                    super.getMinWidth(), myShape.getBounds2D().getHeight());
            setValueAndSize(super.getValue());
        }
        return new Point2D.Double(getCenterX(), super.getCenterY());

        /*
         * double x = getX();
         * if (sourcePointX < x && !toRightSite) {
         * toRightSite = true;
         * relativeX -= getWidth();
         * reposResizeSymbol(x, myShape.getBounds2D().getY(),
         * super.getMinWidth(), myShape.getBounds2D().getHeight());
         * } else if (sourcePointX > x + getWidth() && toRightSite) {
         * toRightSite = false;
         * relativeX += getWidth();
         * reposResizeSymbol(x + getWidth(), myShape.getBounds2D().getY(),
         * super.getMinWidth(), myShape.getBounds2D().getHeight());
         * }
         * return new Point2D.Double(getCenterX(), super.getCenterY());
         */
    }

    @Override
    void reposResizeSymbol(double x, double y, double width, double height)
    {
        if (toRightSite) {
            for (Point2D p : super.getTextLayoutOrigins()) {
                p.setLocation(p.getX() - getCenterX() + x,
                        p.getY() - myShape.getBounds2D().getY() + y + (height - myShape.getBounds2D().getHeight()) / 2);
            }
        } else {
            for (Point2D p : super.getTextLayoutOrigins()) {
                p.setLocation(p.getX() - getCenterX() + x,
                        p.getY() - myShape.getBounds2D().getY() + y + (height - myShape.getBounds2D().getHeight()) / 2);
            }
        }
        setRect(x, y, width, height);
    }

    /**
     * Returns the X coordinate of the entry into the comment. Not of its
     * center!
     *
     * @return the X coordinate of the entry into the comment
     */
    @Override
    public double getCenterX()
    {
        // centrerX = X of the mouth
        if (toRightSite) {
            return myShape.getBounds2D().getX();
        }
        return myShape.getBounds2D().getMaxX();
    }

    /**
     * Returns the Y coordinate of the entry into the comment. Not of its
     * center!
     *
     * @return the Y coordinate of the entry into the comment
     */
    @Override
    public double getX()
    {
        if (toRightSite) {
            return myShape.getBounds2D().getX();
        } else {
            return myShape.getBounds2D().getX() - maxWidthText;
        }
    }

    /**
     * Returns the current orientation of the comment.
     *
     * @return true when the comment is oriented to the right
     */
    public boolean istoRightSite()
    {
        return toRightSite;
    }

    /**
     * Returns the current width of the comment, including its text.
     *
     * @return the current width of the symbol
     */
    @Override
    public double getWidth()
    {
        return super.getMinWidth() + maxWidthText;
    }

    /**
     * Returns true when the given point is inside the comment
     * symbol, including the text.
     *
     * @param p the point to evaluate
     * @return true when the given point is inside the Comment symbol, including
     * the text
     */
    @Override
    public boolean contains(Point2D p)
    {
        Rectangle2D frame = new Rectangle2D.Double(getX(), myShape.getBounds2D().getY(), getWidth(),
                myShape.getBounds2D().getHeight());
        return frame.contains(p);
    }

    /**
     * Moves the comment and the bend points of its connecting line (path) with the edges of the paired symbol when the
     * size of the symbol has changed. The relative coordinates lead from the center of the symbol, so without this the
     * symbol would grow under its comment.<br />
     * The first call for a symbol only remembers its size, so the comment stays where it was saved or placed.
     *
     * @param pairedSymbol the symbol this comment is paired with
     */
    public void followSymbolSize(Symbol pairedSymbol)
    {
        Rectangle2D bounds = pairedSymbol instanceof GotoLabel
                ? ((GotoLabel) pairedSymbol).getMyCircle().getBounds2D() : pairedSymbol.getShape().getBounds2D();
        double halfWidth = bounds.getWidth() / 2;
        double halfHeight = bounds.getHeight() / 2;
        if (pairedSymbol == followedSymbol && (halfWidth != followedHalfWidth || halfHeight != followedHalfHeight)) {
            relativeX = followEdge(relativeX, followedHalfWidth, halfWidth);
            relativeY = followEdge(relativeY, followedHalfHeight, halfHeight);
            for (Point2D point : lRelativeMiddlePointsToSymbol) {
                point.setLocation(followEdge(point.getX(), followedHalfWidth, halfWidth),
                        followEdge(point.getY(), followedHalfHeight, halfHeight));
            }
        }
        followedSymbol = pairedSymbol;
        followedHalfWidth = halfWidth;
        followedHalfHeight = halfHeight;
    }

    /**
     * A coordinate outside the symbol keeps its distance from the edge, one above, below or beside it keeps its
     * proportional place along the edge. Returning to the original size returns the original coordinate.
     */
    private static double followEdge(double relative, double oldHalfSize, double newHalfSize)
    {
        double moved;
        if (Math.abs(relative) >= oldHalfSize) {
            moved = relative + Math.signum(relative) * (newHalfSize - oldHalfSize);
        } else {
            moved = relative * newHalfSize / oldHalfSize;
        }
        return Math.rint(moved * 1e6) / 1e6; // without the inaccuracy of double, which would count as an unsaved change
    }

    /**
     * Sets the relative X coordinate of the Comment symbol from its entry point.
     *
     * @param relativeX the relative X coordinate of the Comment symbol from its entry point
     */
    public void setRelativeX(double relativeX)
    {
        this.relativeX = relativeX;
    }

    /**
     * Sets the relative Y coordinate of the Comment symbol from its entry point.
     *
     * @param relativeY the relative Y coordinate of the Comment symbol from its entry point
     */
    public void setRelativeY(double relativeY)
    {
        this.relativeY = relativeY;
    }

    /**
     * Sets the relative coordinates of the broken connecting line leading to this
     * comment.
     *
     * @param lRelativeMiddlePointsToSymbol the relative coordinates of the broken
     * connecting line leading to this comment
     */
    public void setRelativeMiddlePointsToSymbol(ArrayList<Point2D> lRelativeMiddlePointsToSymbol)
    {
        this.lRelativeMiddlePointsToSymbol = lRelativeMiddlePointsToSymbol;
    }

    /**
     * Returns the relative X coordinate of the Comment symbol against its entry point.
     * <p/>
     * @return the relative X coordinate of the Comment symbol against its entry point
     */
    public double getRelativeX()
    {
        return relativeX;
    }

    /**
     * Returns the relative Y coordinate of the Comment symbol against its entry point.
     * <p/>
     * @return the relative Y coordinate of the Comment symbol against its entry point
     */
    public double getRelativeY()
    {
        return relativeY;
    }

    /**
     * Returns the relative coordinates of the broken connecting line leading to this
     * comment.
     * <p/>
     * @return the relative coordinates of the broken connecting line leading to this
     * comment
     */
    public ArrayList<Point2D> getRelativeMiddlePointsToSymbol()
    {
        return lRelativeMiddlePointsToSymbol;
    }

}
