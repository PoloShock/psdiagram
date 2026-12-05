package cz.miroslavbartyzal.psdiagram.app.gui.managers;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;

/**
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class FlowchartCommentSymbolManager
{

    private final Layout layout;
    private int procesCommentsPointIndex = -1; // stores the index of the relative point of the comment's connecting line (path) that is being moved
    private Ellipse2D commentBendPoint = null; // stores the bend point of the comment's connecting line (path) that is being manipulated
    private int futureRelativePointIndex = -1;
    private Comment procesComment; // stores the comment that is being manipulated
    private LayoutElement procesCommentElement;
    private Symbol pairedSymbol; // stores the paired symbol of the comment being manipulated
    private double cursorRelX; // stores the relative coordinate of the mouse against the comment
    private double cursorRelY; // -||-
    private String commentAction;
    private boolean dragging = false;

    protected FlowchartCommentSymbolManager(Layout layout)
    {
        this.layout = layout;
    }

    protected void analyzeMouseToCommentPathAndBendPoint(Point2D p)
    {
        Comment boldPathComment = null;
        for (Comment comment : layout.getlCommentSymbols()) {
            // while searching for the commentBendPoint, also search for a potential Path highlight.. if a commentBendPoint is found, they aren't needed any more, so the return comes in handy
            double origAbsX = comment.getCenterX() - comment.getRelativeX();
            double origAbsY = comment.getCenterY() - comment.getRelativeY();
            Point2D prevPoint = new Point2D.Double(origAbsX, origAbsY);

            for (Point2D pnt : comment.getRelativeMiddlePointsToSymbol()) {
                Point2D point = new Point2D.Double(origAbsX + pnt.getX(), origAbsY + pnt.getY());
                if (point.distance(p.getX(), p.getY()) < 4) {
                    setCommentBendPoint(point.getX(), point.getY());
                    layout.setBoldPathComment(null);
                    //repaintJPanelDiagram();
                    return;
                }
                if (boldPathComment == null) {
                    if (shouldBeBold(comment, prevPoint, point, p)) {
                        boldPathComment = comment;
                        futureRelativePointIndex = comment.getRelativeMiddlePointsToSymbol().indexOf(
                                pnt);
                    } else {
                        prevPoint = point;
                    }
                }
            }
            if (boldPathComment == null) {
                if (shouldBeBold(comment, prevPoint, new Point2D.Double(comment.getCenterX(),
                        comment.getCenterY()), p)) {
                    boldPathComment = comment;
                    futureRelativePointIndex = comment.getRelativeMiddlePointsToSymbol().size();
                }
            }
        }
        if (commentBendPoint != null) { // .., delete the commentBendPoint only when the popup menu for deleting it isn't shown
            commentBendPoint = null;
        }
        layout.setBoldPathComment(boldPathComment);
        //repaintJPanelDiagram();
    }

    protected void resetVariables()
    {
        procesComment = null;
        procesCommentsPointIndex = -1;
        if (layout.getBoldPathComment() == null) {
            futureRelativePointIndex = -1;
        }
        procesCommentElement = null;
        pairedSymbol = null;
        cursorRelX = 0;
        cursorRelY = 0;
        dragging = false;
    }

    protected boolean wasMousePressedEventRelevantForConnector(Point2D mouseCoords)
    {
        if (commentBendPoint != null) {
            if (commentBendPoint.contains(mouseCoords)) {
                for (Comment comment : layout.getlCommentSymbols()) {
                    int i = 0;
                    for (Point2D point : comment.getRelativeMiddlePointsToSymbol()) {
                        if (comment.getCenterX() - comment.getRelativeX() + point.getX() == commentBendPoint.getCenterX() && comment.getCenterY() - comment.getRelativeY() + point.getY() == commentBendPoint.getCenterY()) {
                            procesComment = comment;
                            procesCommentsPointIndex = i;
                            procesCommentElement = layout.findMyElement(comment);
                            if (comment.hasPairSymbol()) {
                                pairedSymbol = layout.findMyPairedElement(procesCommentElement).getSymbol();
                            }
                            return true;
                        }
                        i++;
                    }
                }
            } else {
                commentBendPoint = null;
            }
        }
        return false;
    }

    protected boolean wereMouseReleasedCoordsInsideConnector(Point2D mouseCoords)
    {
        if (commentBendPoint != null) {
            if (!commentBendPoint.contains(mouseCoords)) {
                commentBendPoint = null;
            } else {
                return true;
            }
        }
        return false;
    }

    protected void mousePressedOnComment(LayoutElement commentElement, Point2D mouseCoords)
    {
        procesCommentElement = commentElement;
        procesComment = (Comment) commentElement.getSymbol();
        setCursorRelCoords(mouseCoords.getX(), mouseCoords.getY());
        if (procesCommentElement.getSymbol().hasPairSymbol()) {
            pairedSymbol = layout.findMyPairedElement(commentElement).getSymbol();
        }
    }

    protected void setCommentBendPointFromDraggedMouse(Point2D mouseCoords)
    {
        Comment comment = layout.getBoldPathComment();
        setCommentBendPoint(mouseCoords.getX(), mouseCoords.getY());
        procesComment = comment;
        comment.getRelativeMiddlePointsToSymbol().add(futureRelativePointIndex, null);
        procesCommentsPointIndex = futureRelativePointIndex;
        procesCommentElement = layout.findMyElement(comment);
        if (comment.hasPairSymbol()) {
            pairedSymbol = layout.findMyPairedElement(procesCommentElement).getSymbol();
        }
        layout.setBoldPathComment(null);
        futureRelativePointIndex = -1;
    }

    private void dragCommentBendPoint(Point2D mouseCoords)
    {
        Point2D point = new Point2D.Double(
                mouseCoords.getX() - procesComment.getCenterX() + procesComment.getRelativeX(),
                mouseCoords.getY() - procesComment.getCenterY() + procesComment.getRelativeY());
        procesComment.getRelativeMiddlePointsToSymbol().set(procesCommentsPointIndex, point);
        setCommentBendPoint(mouseCoords.getX(), mouseCoords.getY());
        procesCommentElement.setPathToNextSymbol(layout.getCommentPathFromRelative(procesComment,
                pairedSymbol)); // adjust the path to the comment
    }

    private void dragCommentElement(Point2D mouseCoords)
    {
        double relX = (mouseCoords.getX() - procesComment.getCenterX()) - cursorRelX;
        double relY = (mouseCoords.getY() - procesComment.getCenterY()) - cursorRelY;
        procesComment.setCenterX(procesComment.getCenterX() + relX);
        procesComment.setCenterY(procesComment.getCenterY() + relY);
        procesComment.setRelativeX(procesComment.getRelativeX() + relX);
        procesComment.setRelativeY(procesComment.getRelativeY() + relY);
        boolean toRightSite = procesComment.istoRightSite();
        procesCommentElement.setPathToNextSymbol(
                layout.getCommentPathFromRelative(procesComment, pairedSymbol)); // adjust the path to the comment
        if (toRightSite != procesComment.istoRightSite()) { // if the comment turned around, CursorRelCoords have to be updated
            setCursorRelCoords(mouseCoords.getX(), mouseCoords.getY());
        }
    }

    protected boolean isCommentBendPointDeletable()
    {
        return procesCommentsPointIndex >= 0; // when the commentBendPoint is only pointed at and the paired symbol of the comment is focused, it would be confusing..
    }

    protected void deleteCommentBendPoint()
    {
        procesComment.getRelativeMiddlePointsToSymbol().remove(procesCommentsPointIndex);
        procesCommentElement.setPathToNextSymbol(layout.getCommentPathFromRelative(procesComment,
                pairedSymbol)); // adjust the path to the comment
        commentBendPoint = null;
        resetVariables();
    }

    protected boolean isCommentBendPointVisible()
    {
        return commentBendPoint != null;
    }

    protected boolean isCommentElementBeingProcessed()
    {
        return procesCommentElement != null;
    }

    protected Ellipse2D getCommentBendPoint()
    {
        return commentBendPoint;
    }

    private boolean shouldBeBold(Comment comment, Point2D p1, Point2D p2, Point2D p3)
    {
        return Line2D.ptSegDist(p1.getX(), p1.getY(), p2.getX(), p2.getY(), p3.getX(), p3.getY()) <= 3 && !comment.contains(
                p3) && (!comment.hasPairSymbol() || !layout.findMyPairedSymbol(comment).contains(p3));
    }

    private void setCommentBendPoint(double centerPointX, double centerPointY)
    {
        double width = 8;
        commentBendPoint = new Ellipse2D.Double(centerPointX - width / 2,
                centerPointY - width / 2, width, width);
    }

    private void setCursorRelCoords(double mouseX, double mouseY)
    {
        cursorRelX = mouseX - procesCommentElement.getSymbol().getCenterX();
        cursorRelY = mouseY - procesCommentElement.getSymbol().getCenterY();
    }

    protected boolean isAbleToDrag()
    {
        return isCommentElementBeingProcessed() || layout.getBoldPathComment() != null || isCommentBendPointVisible();
    }

    protected void performDrag(Point2D p)
    {
        if (layout.getBoldPathComment() != null) {
            commentAction = I18n.tr("undo.edit.createBendPoint");
            dragging = true;

            setCommentBendPointFromDraggedMouse(p);
        }
        if (isCommentBendPointVisible()) {
            if (!dragging) {
                commentAction = I18n.tr("undo.edit.moveBendPoint");
                dragging = true;
            }

            dragCommentBendPoint(p);
        } else if (isCommentElementBeingProcessed()) {
            if (!dragging) {
                commentAction = I18n.tr("undo.edit.moveComment");
                dragging = true;
            }

            dragCommentElement(p);
        }
    }

    protected boolean isCommentOrJointBeingDragged()
    {
        return dragging;
    }

    public String getCommentAction()
    {
        return commentAction;
    }

    public void paint(Graphics2D grphcs2D)
    {
        if (commentBendPoint != null) {
            float dash[] = {4, 4};
            grphcs2D.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER, 10.0f, dash, 0));
            grphcs2D.setColor(new Color(230, 230, 230));
            grphcs2D.fill(commentBendPoint);
            grphcs2D.setColor(Color.BLACK);
            grphcs2D.draw(commentBendPoint);
        }
    }

}
