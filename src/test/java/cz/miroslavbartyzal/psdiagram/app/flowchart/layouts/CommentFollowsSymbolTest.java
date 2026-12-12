package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import javax.swing.JPanel;
import org.junit.Test;

/**
 * A paired comment keeps its distance from the edge of its symbol when the size of the symbol changes.
 */
public class CommentFollowsSymbolTest
{

    private static final String LONG_TEXT = "a long condition that makes the symbol\nmuch bigger\nthan before\nin both directions";
    private static final double INACCURACY = 1e-5;

    private final TBLRLayout layout = new TBLRLayout(new JPanel());
    private Comment comment;
    private Symbol symbol;

    @Test
    public void commentBesideTheSymbolKeepsItsDistance()
    {
        add(EnumSymbol.DECISION);
        place(90, -10);
        double gap = comment.getCenterX() - bounds().getMaxX();
        double row = symbol.getCenterY() - comment.getCenterY();
        double height = bounds().getHeight();
        grow();
        assertEquals(gap, comment.getCenterX() - bounds().getMaxX(), INACCURACY);
        assertEquals(row * bounds().getHeight() / height, symbol.getCenterY() - comment.getCenterY(), INACCURACY);

        shrink();
        place(-90, 10);
        gap = bounds().getX() - comment.getCenterX();
        grow();
        assertEquals(gap, bounds().getX() - comment.getCenterX(), INACCURACY);
    }

    @Test
    public void commentAboveAndBelowTheSymbolKeepsItsDistance()
    {
        add(EnumSymbol.PROCESS);
        place(20, -70);
        double gap = bounds().getY() - comment.getCenterY();
        grow();
        assertEquals(gap, bounds().getY() - comment.getCenterY(), INACCURACY);

        shrink();
        place(20, 70);
        gap = comment.getCenterY() - bounds().getMaxY();
        grow();
        assertEquals(gap, comment.getCenterY() - bounds().getMaxY(), INACCURACY);
    }

    @Test
    public void bendPointsMoveWithTheComment()
    {
        add(EnumSymbol.DECISION);
        comment.setRelativeMiddlePointsToSymbol(new ArrayList<>(Arrays.asList(new Point2D.Double(60, -50))));
        place(90, -80);
        double halfWidth = bounds().getWidth() / 2;
        double halfHeight = bounds().getHeight() / 2;
        grow();
        Point2D bendPoint = comment.getRelativeMiddlePointsToSymbol().get(0);
        assertEquals(60 + bounds().getWidth() / 2 - halfWidth, bendPoint.getX(), INACCURACY);
        assertEquals(-50 - bounds().getHeight() / 2 + halfHeight, bendPoint.getY(), INACCURACY);
    }

    @Test
    public void commentReturnsExactlyWithTheOriginalSize()
    {
        add(EnumSymbol.DECISION);
        for (double[] position : new double[][]{{90, -10}, {-90, 33.5}, {20, -70}, {0, 0}, {37.5, 25}}) {
            shrink();
            comment.setRelativeMiddlePointsToSymbol(new ArrayList<>(Arrays.asList(new Point2D.Double(11, 48))));
            place(position[0], position[1]);
            for (int length = 1; length <= LONG_TEXT.length(); length++) { // typed letter by letter, then deleted
                resize(LONG_TEXT.substring(0, length));
            }
            for (int length = LONG_TEXT.length(); length >= 0; length--) {
                resize(LONG_TEXT.substring(0, length));
            }
            assertEquals(position[0], comment.getRelativeX(), INACCURACY);
            assertEquals(position[1], comment.getRelativeY(), INACCURACY);
            assertEquals(11, comment.getRelativeMiddlePointsToSymbol().get(0).getX(), INACCURACY);
            assertEquals(48, comment.getRelativeMiddlePointsToSymbol().get(0).getY(), INACCURACY);
        }
    }

    @Test
    public void commentOfGotoLabelKeepsItsDistance()
    {
        add(EnumSymbol.GOTOLABEL);
        place(-60, 0);
        double gap = ((GotoLabel) symbol).getMyCircle().getX() - comment.getCenterX();
        double size = ((GotoLabel) symbol).getMyCircle().getWidth();
        resize("long label");
        assertTrue(((GotoLabel) symbol).getMyCircle().getWidth() > size);
        assertEquals(gap, ((GotoLabel) symbol).getMyCircle().getX() - comment.getCenterX(), 0.5); // the layout rounds the width of the label
    }

    @Test
    public void unpairedCommentStays()
    {
        add(EnumSymbol.PROCESS);
        comment.setHasPairSymbol(false);
        place(90, -10);
        grow();
        assertEquals(90, comment.getRelativeX(), 0);
        assertEquals(-10, comment.getRelativeY(), 0);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void loadedCommentStaysWhereItWasSaved() throws Exception
    {
        add(EnumSymbol.DECISION);
        place(90, -10);
        grow();
        ByteArrayOutputStream xml = new ByteArrayOutputStream();
        MainWindow.marshal(layout.getFlowchart(), xml, false);

        TBLRLayout loaded = new TBLRLayout(new JPanel(), (Flowchart<LayoutSegment, LayoutElement>) MainWindow.unmarshal(
                new ByteArrayInputStream(xml.toByteArray())));
        loaded.prepareFlowchart();
        assertEquals(comment.getRelativeX(), loaded.getlCommentSymbols().get(0).getRelativeX(), 0);
        assertEquals(comment.getRelativeY(), loaded.getlCommentSymbols().get(0).getRelativeY(), 0);
    }

    /** Adds a symbol with a paired comment after the first symbol of the flowchart. */
    private void add(EnumSymbol type)
    {
        LayoutSegment segment = layout.getFlowchart().getMainSegment();
        symbol = type.getInstance("");
        LayoutElement element = segment.addSymbol(segment.getElement(0), symbol);
        comment = (Comment) EnumSymbol.COMMENT.getInstance("comment");
        comment.setHasPairSymbol(true);
        segment.addSymbol(segment.getElement(segment.indexOfElement(element) - 1), comment);
        layout.prepareFlowchart();
    }

    private void place(double relativeX, double relativeY)
    {
        comment.setRelativeX(relativeX);
        comment.setRelativeY(relativeY);
        layout.prepareFlowchart();
    }

    private void grow()
    {
        double width = bounds().getWidth();
        double height = bounds().getHeight();
        resize(LONG_TEXT);
        assertTrue(bounds().getWidth() > width && bounds().getHeight() > height);
    }

    private void shrink()
    {
        resize("");
    }

    private void resize(String text)
    {
        symbol.setValueAndSize(text);
        layout.prepareFlowchart();
    }

    private Rectangle2D bounds()
    {
        return symbol.getShape().getBounds2D();
    }

}
