package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.DefaultTextWrapper;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.font.TextLayout;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JMenuItem;

/**
 * <p>
 * This class is the "Normový" (standard) layout. The layout was designed so
 * that the placement and connection of the symbols match the Czech standard ČSN ISO
 * 5807 as closely as possible.<br />
 * The flowchart expands to the right and downwards, which
 * the standard specifies as the preferred direction.</p>
 * <p>
 * <p>
 * The emphasis is on a logically clear arrangement of the symbols, so
 * for example the body of a loop is indented one level to the right. With multiple
 * nested loops it is then clear which body belongs to which loop.</p>
 * <p>
 * <p>
 * The layout has two settings.<br />
 * The first setting is called "Smršťování" (shrinking). This option is useful
 * for example
 * when printing an exported image of the flowchart, because the flowchart is
 * smaller overall than with the option off. For editing the flowchart, however,
 * it is recommended to keep this option off, because the
 * Joints are drawn more clearly (see the Joint class).<br />
 * The second setting is called "Expanze Switch symbolu" (Switch symbol expansion). With this option on,
 * the closing connecting lines (paths) of the Switch symbol are drawn separately, one under another,
 * instead of being joined into one.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class TBLRLayout extends AbstractLayout
{

    private ArrayList<Double> lColumnWidth = new ArrayList<>(10);
    private ArrayList<Double> lRowWidth = new ArrayList<>(20);
    private ArrayList<Double> lColumnPos = new ArrayList<>(10);
    private ArrayList<Double> lRowPos = new ArrayList<>(20);
    ArrayList<Line2D> lGrid = new ArrayList<>(20); // keeps the grid
    private ArrayList<Joint> lJoints = super.getlJoints(); // only for storing the joints temporarily
    private ArrayList<Comment> lCommentSymbols = new ArrayList<>(9);
    private double width = 0;
    private double height = 0;

    private int incrementXSymbol = 0; // increment of the X coordinate of the symbol (used when shifting the flowchart because of a protruding comment)
    private int incrementYSymbol = 0; // increment of the Y coordinate of the symbol (used when shifting the flowchart because of a protruding comment)
    private int incrementXCanvas = 0; // increment of the X coordinate of the canvas (used when shifting the flowchart because of a protruding comment)
    private int incrementYCanvas = 0; // increment of the Y coordinate of the canvas (used when shifting the flowchart because of a protruding comment)
    private Integer lastIncrementXSymbol = null; // protection against a stack overflow when the layout redraws a comment back and forth by a pixel
    private Integer lastIncrementYSymbol = null;
    private Integer lastIncrementXCanvas = null;
    private Integer lastIncrementYCanvas = null;

    private int descElseSegmentX = -9; // relative position of the X coordinate of the segment description
    private int descElseSegmentY = 4; // relative position of the X coordinate of the segment description
    private int descFirstSegmentX = -3; // relative position of the X coordinate of the segment description against MaxX of its symbol
    private int descFirstSegmentY = -4; // relative position of the Y coordinate of the segment description against the end of its symbol
    private int descPadding = 4; // padding from a potential neighbouring symbol for the else or first branch, for a case the bottom padding from the line
    private boolean sizeTrimming = SettingsHolder.settings.isSizeTrimming();
    private boolean expandMultiSegment = SettingsHolder.settings.isExpandMultiSegment();

    /**
     * Basic constructor with a parameter for the canvas to draw the
     * flowchart on.<br />
     * The flowchart is created automatically and contains only the
     * StartEnd symbols.
     *
     * @param canvas the canvas to draw the flowchart on
     */
    public TBLRLayout(JComponent canvas)
    {
        this(canvas, null);
    }

    /**
     * Constructor with parameters for the canvas to draw the
     * flowchart, given by the second parameter, on.
     *
     * @param canvas the canvas to draw the flowchart on
     * @param flowchart the flowchart to draw<br />
     * If null is given, the flowchart is created automatically and contains
     * only the StartEnd symbols.
     */
    public TBLRLayout(JComponent canvas, Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        super(canvas, flowchart);
        prepareMyFlowchart();
        setFocusedJoint(getlJoints().get(0));
    }

    /**
     * Returns the possible settings of this layout. The button listeners
     * are anonymous, automatically bound to this class.
     *
     * @return the possible settings of this layout
     */
    @Override
    public ArrayList<JMenuItem> getSettings()
    {
        ArrayList<JMenuItem> menuItems = new ArrayList<>();
        JCheckBoxMenuItem cbMenuItemSizeTrimming = new JCheckBoxMenuItem(I18n.tr("layout.sizeTrimming"), sizeTrimming);
        cbMenuItemSizeTrimming.setSelected(sizeTrimming);
        cbMenuItemSizeTrimming.addActionListener(
                new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent ae)
            {
                JCheckBoxMenuItem cbMenuItem = (JCheckBoxMenuItem) ae.getSource();
                sizeTrimming = cbMenuItem.isSelected();
                SettingsHolder.settings.setSizeTrimming(sizeTrimming);
                prepareFlowchart();
                getCanvas().repaint();
            }
        });
        menuItems.add(cbMenuItemSizeTrimming);

        JCheckBoxMenuItem cbMenuItemExpandMultiSegment = new JCheckBoxMenuItem(
                I18n.tr("layout.expandSwitch"), expandMultiSegment);
        cbMenuItemExpandMultiSegment.setSelected(expandMultiSegment);
        cbMenuItemExpandMultiSegment.addActionListener(
                new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent ae)
            {
                JCheckBoxMenuItem cbMenuItem = (JCheckBoxMenuItem) ae.getSource();
                expandMultiSegment = cbMenuItem.isSelected();
                SettingsHolder.settings.setExpandMultiSegment(expandMultiSegment);
                prepareFlowchart();
                getCanvas().repaint();
            }
        });
        menuItems.add(cbMenuItemExpandMultiSegment);

        JCheckBoxMenuItem cbMenuItemWrapDefaultTexts = new JCheckBoxMenuItem(
                I18n.tr("layout.wrapDefaultTexts"), DefaultTextWrapper.isEnabled());
        cbMenuItemWrapDefaultTexts.addActionListener((ActionEvent ae) -> {
            setWrapDefaultTexts(cbMenuItemWrapDefaultTexts.isSelected());
            prepareFlowchart();
            getCanvas().repaint();
        });
        menuItems.add(cbMenuItemWrapDefaultTexts);

        return menuItems;
    }

    private void setWrapDefaultTexts(boolean wrapDefaultTexts)
    {
        ArrayList<Symbol> symbolsWithDefaultText = new ArrayList<>();
        for (LayoutSegment segment : super.getFlowchart()) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    Symbol symbol = element.getSymbol();
                    if (symbol.getDefaultValue() != null && symbol.getDefaultValue().equals(symbol.getValue())) {
                        symbolsWithDefaultText.add(symbol);
                    }
                }
            }
        }
        DefaultTextWrapper.setEnabled(wrapDefaultTexts);
        SettingsHolder.settings.setWrapDefaultTexts(wrapDefaultTexts);
        for (Symbol symbol : symbolsWithDefaultText) {
            symbol.setValueAndSize(symbol.getDefaultValue());
        }
    }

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
    @Override
    public void paintFlowchart(Graphics2D g2d, boolean clipShadow)
    {
        // MRIZKA
        if (super.getEditMode()) {
            g2d.setColor(new Color(245, 245, 245));
            for (Line2D line : lGrid) {
                g2d.draw(line);
            }
        }

        super.paintFlowchart(g2d, clipShadow);
    }

    /**
     * The key method of the layout. It makes the layout recalculate the whole
     * placement of the symbols, connecting lines (paths) and segment descriptions.
     */
    @Override
    public void prepareMyFlowchart()
    {
        lColumnWidth.clear();
        lRowWidth.clear();
        analyzeFlowchartGrid(super.getFlowchart().getMainSegment(), 0, 0);
        lColumnPos = new ArrayList<>(lColumnWidth);
        lRowPos = new ArrayList<>(lRowWidth);
        double overHangInc = getOverHangInc(super.getFlowchart().getMainSegment());
        defineGrid(lColumnPos, overHangInc + +incrementXSymbol);
        defineGrid(lRowPos, +incrementYSymbol);
        lCommentSymbols = new ArrayList<>(lCommentSymbols.size() + 1); // allocate 1 more than before
        lJoints = new ArrayList<>(super.getlJoints().size() + 10); // allocate 10 more than the joints there were before
        deploySymbolsAndArrows(super.getFlowchart().getMainSegment(), 0, 0);

        width = lColumnPos.get(lColumnPos.size() - 1) + lColumnWidth.get(lColumnWidth.size() - 1) / 2 + super.getFlowchartPadding() + 0.5 + 2 + incrementXCanvas;// + 0.5 for the strokesize, + 2 for the shadow
        height = lRowPos.get(lRowPos.size() - 1) + lRowWidth.get(lRowWidth.size() - 1) / 2 + super.getFlowchartPadding() + 0.5 + 2 + incrementYCanvas;// + 0.5 for the strokesize, + 2 for the shadow

        // next, recheck the positions of the comments relative to the moved canvas
        double minX = super.getFlowchartPadding() + incrementXSymbol;
        double maxX = width - super.getFlowchartPadding() - incrementXCanvas - 2; // -2 for the strokesize and the shadow
        double minY = super.getFlowchartPadding() + incrementYSymbol;
        double maxY = height - super.getFlowchartPadding() - incrementYCanvas - 2; // -2 for the strokesize and the shadow
        double myIncrementXSymbol = 0;
        double myIncrementYSymbol = 0;
        double myIncrementXCanvas = 0;
        double myIncrementYCanvas = 0;
        for (Comment comment : lCommentSymbols) {
            ArrayList<Point2D> relativeMiddlePointsToSymbol = comment.getRelativeMiddlePointsToSymbol();
            for (int i = -1; i < relativeMiddlePointsToSymbol.size(); i++) {
                double cX;
                double cMaxX;
                double cY;
                double cMaxY;
                if (i == -1) {
                    cX = comment.getX();
                    cY = comment.getY();
                    cMaxY = cY + comment.getHeight();
                } else {
                    cX = comment.getX() - comment.getRelativeX() + relativeMiddlePointsToSymbol.get(
                            i).getX();
                    cY = comment.getY() + comment.getHeight() / 2 - comment.getRelativeY() + relativeMiddlePointsToSymbol.get(
                            i).getY();
                    cMaxY = cY;
                }
                cMaxX = cX + comment.getWidth();

                if (cX < minX - myIncrementXSymbol) {
                    myIncrementXSymbol = minX - cX;
                }
                if (cMaxX > maxX + myIncrementXCanvas) {
                    myIncrementXCanvas = cMaxX - maxX;
                }
                if (cY < minY - myIncrementYSymbol) {
                    myIncrementYSymbol = minY - cY;
                }
                if (cMaxY > maxY + myIncrementYCanvas) {
                    myIncrementYCanvas = cMaxY - maxY;
                }
            }
        }
        if ((int) Math.round(myIncrementXSymbol) != incrementXSymbol
                || (int) myIncrementYSymbol != incrementYSymbol
                || (int) myIncrementXCanvas != incrementXCanvas
                || (int) myIncrementYCanvas != incrementYCanvas) {
            // a protruding comment was moved
            if (!isStackFilling((int) myIncrementXSymbol, (int) myIncrementYSymbol, (int) myIncrementXCanvas,
                    (int) myIncrementYCanvas)) {
                lastIncrementXSymbol = incrementXSymbol;
                lastIncrementYSymbol = incrementYSymbol;
                lastIncrementXCanvas = incrementXCanvas;
                lastIncrementYCanvas = incrementYCanvas;

                incrementXSymbol = (int) myIncrementXSymbol;
                incrementYSymbol = (int) myIncrementYSymbol;
                incrementXCanvas = (int) myIncrementXCanvas;
                incrementYCanvas = (int) myIncrementYCanvas;
                prepareMyFlowchart();
                return;
            }
        }
        lastIncrementXSymbol = null;
        lastIncrementYSymbol = null;
        lastIncrementXCanvas = null;
        lastIncrementYCanvas = null;

        JComponent canvas = super.getCanvas();
        canvas.setPreferredSize(new Dimension((int) width, (int) height)); // 2* + 1 for the strokesize
        super.setlJoints(lJoints);
        lJoints = null;
        lGrid.clear();
        for (int i = 0; i < lColumnPos.size(); i++) {
            lGrid.add(new Line2D.Double(lColumnPos.get(i), lRowPos.get(0), lColumnPos.get(i),
                    lRowPos.get(lRowPos.size() - 1)));
        }
        for (int i = 0; i < lRowPos.size(); i++) {
            lGrid.add(new Line2D.Double(lColumnPos.get(0), lRowPos.get(i), lColumnPos.get(
                    lColumnPos.size() - 1), lRowPos.get(i)));
        }
    }

    private boolean isStackFilling(int myIncrementXSymbol, int myIncrementYSymbol, int myIncrementXCanvas,
            int myIncrementYCanvas)
    {
        if (lastIncrementXSymbol == null || lastIncrementYSymbol == null || lastIncrementXCanvas == null || lastIncrementYCanvas == null) {
            return false;
        }

        return lastIncrementXSymbol == myIncrementXSymbol
                && lastIncrementYSymbol == myIncrementYSymbol
                && lastIncrementXCanvas == myIncrementXCanvas
                && lastIncrementYCanvas == myIncrementYCanvas;
    }

    /**
     * Returns all the Comment symbols of the flowchart.
     *
     * @return a collection of all the Comment symbols of the flowchart
     */
    @Override
    public ArrayList<Comment> getlCommentSymbols()
    {
        return lCommentSymbols;
    }

    private double getOverHangInc(LayoutSegment segment)
    {
        for (LayoutElement element : segment) {
            if (element.getSymbol().isOverHang() || (element.getSymbol().hasElseSegment() && getOverHangInc(
                    element.getInnerSegment(0)) > 0)) {
                return super.getSymbolPadding() / 2; //for the overhanging symbol - its arrow sticks out to the left
            }
        }
        return 0;
    }

    /*
     * private void reanalyzeGrid(FlowchartSegment segment, int inputColumn, int
     * inputRow) {
     * int actualRow = inputRow;
     * for (FlowchartElement element: segment) {
     * while (lColumnPos.size() <= inputColumn) {
     * lColumnPos.add(0d);
     * }
     * double elementWidth = element.getSymbol().getWidth();
     * if (lColumnPos.get(inputColumn) < elementWidth) {
     * lColumnPos.set(inputColumn, elementWidth);
     * }
     * while (lRowPos.size() <= actualRow) {
     * lRowPos.add(0d);
     * }
     * double elementHeight = element.getSymbol().getHeight();
     * if (lRowPos.get(actualRow) < elementHeight) {
     * lRowPos.set(actualRow, elementHeight);
     * }
     * if (element.getInnerSegmentsCount() > 0) {
     * for (int j = 0; j < element.getInnerSegmentsCount(); j++) {
     * FlowchartSegment innerSegment = element.getInnerSegment(j);
     * if (innerSegment != null) {
     * reanalyzeGrid(innerSegment, inputColumn + j +
     * innerSegment.getExtraLayoutData(0), actualRow +
     * innerSegment.getExtraLayoutData(1));
     * }
     * }
     * actualRow = element.getExtraLayoutData(0);
     * } else {
     * actualRow++;
     * }
     * }
     * }
     */
    private void deploySymbolsAndArrows(LayoutSegment segment, int inputColumn, int inputRow)
    {
        // TODO REFACTORING - there are few duplicates in arrow-creation - in future I want to implement it like joint-creation

        int actualRow = inputRow;
        LayoutElement previousElement = null; // stores the element preceding the current one within this segment
        LayoutElement overHangElement = null; // keeps the row of the symbol from which the arrow sticks out to the left
        LayoutElement firstPairElement = null; // keeps the first of the paired symbols, which has no side arrow
        LayoutElement commentToInitialize = null; // stores a paired comment for later processing
        int decrease = 1; // tells the row spacing of paired symbols from unpaired ones
        boolean isLastOverHanged = false; // used for indenting loops (several loops in a row)
        boolean isLastPaired = false; // records that the last symbol was paired
        boolean forFirstTime = true; // used to initialize the starting arrow of the segment
        int noPairCommentCount = 0; // records the number of unpaired comments in a row - used to create joints in the right places

        if (segment.getDescriptionLayout() != null && segment.getParentElement() != null && segment.getParentElement().getInnerSegmentsCount() > 0) { // assign positions to the segment descriptions
            TextLayout description = segment.getDescriptionLayout();
            if (segment.getParentElement().indexOfInnerSegment(segment) == 0) {
                double x = lColumnPos.get(inputColumn) - description.getBounds().getWidth() + descElseSegmentX - description.getBounds().getX();
                double y = lRowPos.get(actualRow - segment.getExtraLayoutData(1)) + segment.getParentElement().getSymbol().getHeight() / 2 - description.getBounds().getHeight() + descElseSegmentY - description.getBounds().getY();
                segment.setDescriptionLocation(new Point2D.Double(x, y));
            } else if (segment.getParentElement().getInnerSegmentsCount() > 2 && segment.getParentElement().indexOfInnerSegment(
                    segment) > 0) {
                double x = lColumnPos.get(inputColumn) - description.getBounds().getWidth() / 2 - description.getBounds().getX();
                double y = lRowPos.get(actualRow - segment.getExtraLayoutData(1)) - description.getBounds().getHeight() - descPadding - description.getBounds().getY();
                segment.setDescriptionLocation(new Point2D.Double(x, y));
            } else if (segment.getParentElement().indexOfInnerSegment(segment) == 1) {
                double x = lColumnPos.get(inputColumn - segment.getExtraLayoutData(0) - 1) + segment.getParentElement().getSymbol().getWidth() / 2 + descFirstSegmentX - description.getBounds().getX();
                double y = lRowPos.get(actualRow - segment.getExtraLayoutData(1)) - description.getBounds().getHeight() + descFirstSegmentY - description.getBounds().getY();
                segment.setDescriptionLocation(new Point2D.Double(x, y));
            }
        }

        int i = 0;
        for (Iterator<LayoutElement> it = segment.iterator(); it.hasNext(); i++) {
            LayoutElement element = it.next();
            if (element.getSymbol() instanceof Comment) { // a comment element needs special handling
                lCommentSymbols.add((Comment) element.getSymbol());
                if (!element.getSymbol().hasPairSymbol()) {
                    if ((!sizeTrimming && isLastOverHanged && !isLastPaired) && noPairCommentCount == 0) { // if the symbol continues with an arrow sticking out to the left, the layout has to adapt to it
                        actualRow++;
                    }
                    Comment comment = (Comment) element.getSymbol();
                    comment.setCenterX(lColumnPos.get(inputColumn) + comment.getRelativeX());
                    comment.setCenterY(lRowPos.get(actualRow) + comment.getRelativeY());
                    element.setPathToNextSymbol(getCommentPathFromRelative(comment, null));
                    if (noPairCommentCount > 0) { // this comment follows the previous comment, so a joint has to be assigned to the previous one
                        Joint joint = new Joint(segment.getElement(
                                segment.indexOfElement(element) - 1), segment);
                        joint.setCenterX(lColumnPos.get(inputColumn));
                        joint.setCenterY(
                                (lRowPos.get(actualRow - 1) - lRowPos.get(actualRow)) / 2 + lRowPos.get(
                                actualRow));
                        lJoints.add(joint);
                    }
                    if (it.hasNext()) {
                        actualRow++; // if the comment has no paired symbol, it has to be moved a row down (only if the comment isn't the last element)
                    }
                    noPairCommentCount++;
                } else {
                    commentToInitialize = element; // if the comment is paired, the arrow can't be assigned yet, because the second symbol it is paired with isn't placed yet
                }
            } else {
                if ((element.getSymbol().isOverHang() && isLastOverHanged) || (!sizeTrimming && isLastOverHanged && !isLastPaired) || (sizeTrimming && isLastOverHanged && element.getSymbol().isPadded())) { // if the symbol continues with an arrow sticking out to the left, the layout has to adapt to it
                    if (noPairCommentCount == 0) {
                        actualRow++;
                    }
                    decrease++;
                }
                element.getSymbol().setCenterX(lColumnPos.get(inputColumn));
                element.getSymbol().setCenterY(lRowPos.get(actualRow));
                if (segment.getParentElement() != null && forFirstTime) { // unless the segment is empty or the top parent, assign the segment an arrow from its origin
                    forFirstTime = false;
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 2);
                    int segmentRowIncrease = 0;
                    if (segment.getParentElement().indexOfInnerSegment(segment) != 0) {
                        segmentRowIncrease = segment.getExtraLayoutData(1);
                    }
                    Point2D p1 = getSymbolIntersectionPoint(segment.getParentElement().getSymbol(),
                            lColumnPos.get(inputColumn), lRowPos.get(inputRow - segmentRowIncrease));
                    path.moveTo(p1.getX(), p1.getY());
                    if (segmentRowIncrease != 0 || (inputRow != actualRow && segment.getParentElement().indexOfInnerSegment(
                            segment) != 0)) {
                        p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                inputRow - segmentRowIncrease));
                        path.lineTo(p1.getX(), p1.getY());
                    } else if (segment.getParentElement().indexOfInnerSegment(segment) != 0 && lColumnPos.get(
                            inputColumn - 1) > p1.getX()) { // when shrinking, p1 has to be adjusted so the joint is drawn near the first symbol of the segment (not in the middle of the connecting line)
                        p1 = new Point2D.Double(lColumnPos.get(inputColumn - 1), p1.getY());
                    }
                    Point2D p2 = getSymbolIntersectionPoint(element.getSymbol(), p1.getX(),
                            p1.getY());
                    path.lineTo(p2.getX(), p2.getY());
                    segment.setPathToThisSegment(path);
                    /*
                     * if (segmentRowIncrease == 0 &&
                     * segment.getParentElement().indexOfInnerSegment(segment)
                     * != 0 && (noPairCommentCount > 0 ||
                     * lColumnPos.get(inputColumn-1) > p1.getX())) {
                     * p1 = new Point2D.Double(lColumnPos.get(inputColumn-1),
                     * p1.getY());
                     * }
                     */
                    addJoint(previousElement, segment, commentToInitialize, p1, p2, null,
                            inputColumn, inputRow, actualRow, segmentRowIncrease, i,
                            noPairCommentCount, 0, 0);
                }
                if (overHangElement != null && !isLastPaired) { // (for a paired symbol additionally) assign the protruding arrow to the right element
                    // side arrow
                    if (sizeTrimming) {
                        if (noPairCommentCount > 0) {
                            decrease -= 2 - noPairCommentCount;
                        } else {
                            decrease -= 1;
                        }
                    } else {
                        decrease -= 1 - noPairCommentCount;
                    }
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 4);
                    double overHangX = lColumnPos.get(inputColumn) - (lColumnWidth.get(inputColumn) / 2) - (super.getSymbolPadding() / 2);
                    Point2D p1 = getSymbolIntersectionPoint(overHangElement.getSymbol(), overHangX,
                            overHangElement.getSymbol().getCenterY());
                    path.moveTo(p1.getX(), p1.getY());
                    path.lineTo(overHangX, overHangElement.getSymbol().getCenterY());
                    p1 = new Point2D.Double(overHangX, lRowPos.get(actualRow - decrease));
                    path.lineTo(p1.getX(), p1.getY());
                    Point2D p2;
                    if (actualRow - decrease != actualRow) {
                        p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                actualRow - decrease));
                        path.lineTo(p1.getX(), p1.getY());
                        p2 = getSymbolIntersectionPoint(element.getSymbol(), lColumnPos.get(
                                inputColumn), lRowPos.get(actualRow - decrease));
                        path.lineTo(p2.getX(), p2.getY());
                    } else {
                        p2 = getSymbolIntersectionPoint(element.getSymbol(), overHangX, lRowPos.get(
                                actualRow - decrease));
                        path.lineTo(p2.getX(), p2.getY());
                    }
                    overHangElement.setPathToNextSymbol(path);
                    overHangElement = null;
                    addJoint(previousElement, segment, commentToInitialize, p1, p2, null,
                            inputColumn, inputRow, actualRow, 0, i, noPairCommentCount, 0, overHangX);
                } else if (previousElement != null && isLastPaired) { // draw the return arrow from the second of the paired symbols to the first one
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 1);
                    Point2D p = getSymbolIntersectionPoint(element.getSymbol(),
                            previousElement.getSymbol().getCenterX(),
                            previousElement.getSymbol().getCenterY());
                    path.moveTo(p.getX(), p.getY());
                    p = getSymbolIntersectionPoint(previousElement.getSymbol(), p.getX(), p.getY());
                    path.lineTo(p.getX(), p.getY());
                    element.setPathToNextSymbol(path);
                } else if (previousElement != null && previousElement.getInnerSegmentsCount() == 0) { // draw a standard arrow between the symbols (without complex turns)
                    Point2D p1;
                    Point2D p2;
                    // in the end the arrow from goto is drawn, and told apart by color and style
                    //if (!(previousElement.getSymbol() instanceof Goto)) {
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 1);
                    p1 = getSymbolIntersectionPoint(previousElement.getSymbol(),
                            element.getSymbol().getCenterX(), element.getSymbol().getCenterY());
                    path.moveTo(p1.getX(), p1.getY());
                    p2 = getSymbolIntersectionPoint(element.getSymbol(), p1.getX(), p1.getY());
                    path.lineTo(p2.getX(), p2.getY());
                    if (firstPairElement == null) {
                        previousElement.setPathToNextSymbol(path);
                    } else { // if the first of the paired symbols without a side arrow is stored, it still needs its arrow written
                        firstPairElement.setPathToNextSymbol(path);
                        firstPairElement = null;
                    }
                    //}
                    addJoint(previousElement, segment, commentToInitialize, p1, p2, null,
                            inputColumn, inputRow, actualRow, 0, i, noPairCommentCount, 0, 0);
                } else if (previousElement != null && previousElement.getSymbol().hasElseSegment()) { // draw the arrow after a symbol that has an else branch
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 1);
                    Point2D p2;
                    if (expandMultiSegment && previousElement.getInnerSegmentsCount() > 1) {
                        p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                previousElement.getExtraLayoutData(0) - previousElement.getInnerSegmentsCount() + 1));
                    } else {
                        p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                previousElement.getExtraLayoutData(0) - 1));
                    }
                    path.moveTo(p2.getX(), p2.getY());
                    p2 = getSymbolIntersectionPoint(element.getSymbol(), p2.getX(), p2.getY());
                    path.lineTo(p2.getX(), p2.getY());
                    previousElement.setPathToNextSymbol(path);
                    Point2D p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                            previousElement.getExtraLayoutData(0) - 1));
                    addJoint(previousElement, segment, commentToInitialize, p1, p2, null,
                            inputColumn, inputRow, actualRow, 0, i, noPairCommentCount, 0, 0);
                }
                if (commentToInitialize != null) { // if a paired comment waits for its arrow, assign it now
                    Comment comment = (Comment) commentToInitialize.getSymbol();
                    comment.followSymbolSize(element.getSymbol());
                    if (element.getSymbol() instanceof GotoLabel) {
                        GotoLabel gotoLabel = (GotoLabel) element.getSymbol();
                        comment.setCenterX(
                                lColumnPos.get(inputColumn) - gotoLabel.getMyHair() - (gotoLabel.getWidth() - gotoLabel.getMyHair() * 2) * 0.25 + comment.getRelativeX());
                    } else {
                        comment.setCenterX(lColumnPos.get(inputColumn) + comment.getRelativeX());
                    }
                    comment.setCenterY(lRowPos.get(actualRow) + comment.getRelativeY());
                    commentToInitialize.setPathToNextSymbol(getCommentPathFromRelative(comment,
                            element.getSymbol()));
                    commentToInitialize = null;
                }
                if (element.getSymbol().isOverHang()) {
                    isLastOverHanged = true;
                } else if (!isLastPaired) {
                    isLastOverHanged = false;
                } else if (!isLastOverHanged) {
                    firstPairElement = previousElement;
                }
                if (element.getSymbol().hasPairSymbol()) {
                    isLastPaired = true;
                    decrease = 0;
                    // the paired element must already be placed, because of the return arrow from the segment
                    LayoutElement e = segment.getElement(i + 1);
                    for (int j = 2; e.getSymbol() instanceof Comment; j++) {
                        e = segment.getElement(i + j);
                    }
                    e.getSymbol().setCenterX(lColumnPos.get(inputColumn));
                    e.getSymbol().setCenterY(lRowPos.get(element.getExtraLayoutData(0)));
                } else {
                    isLastPaired = false;
                    decrease = 1;
                }
                if (element.getInnerSegmentsCount() > 0) {
                    if (element.getSymbol().isOverHang()) {
                        overHangElement = element;
                    }
                    for (int j = 0; j < element.getInnerSegmentsCount(); j++) {
                        LayoutSegment innerSegment = element.getInnerSegment(j);
                        if (innerSegment != null) {
                            deploySymbolsAndArrows(innerSegment,
                                    inputColumn + j + innerSegment.getExtraLayoutData(0),
                                    actualRow + innerSegment.getExtraLayoutData(1));
                        }
                    }
                    actualRow = element.getExtraLayoutData(0);
                } else {
                    actualRow++;
                }
                previousElement = element;
                noPairCommentCount = 0;
            }
        }

        // the following code runs at the end of each segment (it draws their closing arrows)
        if (commentToInitialize != null) { // if a paired comment is last, delete it because it apparently lost its pair
            segment.removeElement(commentToInitialize);
        }
        if (segment.getParentElement() != null) {
            LayoutElement parentElement = segment.getParentElement();
            int indexOfSegment = parentElement.indexOfInnerSegment(segment);
            if (parentElement.getSymbol().hasPairSymbol() || indexOfSegment == 0) {
                decrease = 0;
            } else {
                decrease = 1;
            }
            double targetY;
            if (expandMultiSegment && parentElement.getInnerSegmentsCount() > 1) {
                targetY = lRowPos.get(
                        parentElement.getExtraLayoutData(0) - decrease - (parentElement.getInnerSegmentsCount() - (indexOfSegment + 1)));
            } else if (indexOfSegment == 0) {
                targetY = lRowPos.get(parentElement.getExtraLayoutData(0) - decrease - 1);
            } else {
                targetY = lRowPos.get(parentElement.getExtraLayoutData(0) - decrease);
            }

            if (previousElement != null) {
                LayoutElement lastElement = previousElement;
                if (previousElement.getSymbol() instanceof LoopEnd) {
                    lastElement = findMyPairedElement(previousElement);
                }
                if (!lastElement.getPathToNextSymbol().getPathIterator(null).isDone()) { // this happens after the last symbol of a segment is deleted - the last symbol of a segment shouldn't hold a path to the next symbol
                    lastElement.setPathToNextSymbol(new Path2D.Double(Path2D.WIND_NON_ZERO, 4));
                }
                // in the end the arrow from goto is drawn, and told apart by color and style
                /*
                 * if (previousElement.getSymbol() instanceof Goto) { // with
                 * goto as the last symbol, the end arrow of the
                 * segment isn't drawn
                 * return;
                 * }
                 */
                if (indexOfSegment != 0) {
                    /*
                     * if (parentElement.getSymbol().hasPairSymbol()) {
                     * decrease = 0;
                     * } else {
                     * decrease = 1;
                     * }
                     */
                    if (lRowPos.get(actualRow - 1) < targetY && (noPairCommentCount > 0 || overHangElement == null || lRowPos.get(
                            actualRow) < targetY)) { // draw the vertical connecting line only when it goes from top to bottom (the opposite can happen e.g. with a For at the end of a Decision branch, with shrinking on); extended with the case where this condition isn't met with sizetrimming, when an overhang is last and has no room for the return arrow
                        Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 5);
                        Point2D p1;
                        Point2D p2;
                        Point2D p3;
                        double overHangX = 0;
                        if (overHangElement != null) {
                            // side arrow
                            overHangX = lColumnPos.get(inputColumn) - (lColumnWidth.get(inputColumn) / 2) - (super.getSymbolPadding() / 2);
                            Point2D p = getSymbolIntersectionPoint(overHangElement.getSymbol(),
                                    overHangX, overHangElement.getSymbol().getCenterY());
                            path.moveTo(p.getX(), p.getY());
                            path.lineTo(overHangX, overHangElement.getSymbol().getCenterY());
                            path.lineTo(overHangX,
                                    lRowPos.get(previousElement.getExtraLayoutData(0)));
                            p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    previousElement.getExtraLayoutData(0)));
                            path.lineTo(p1.getX(), p1.getY());
                            p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    previousElement.getExtraLayoutData(0) + 1));
                        } else {
                            if (expandMultiSegment && previousElement.getSymbol().hasElseSegment() && previousElement.getInnerSegmentsCount() > 1) {
                                p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                        previousElement.getExtraLayoutData(0) - previousElement.getInnerSegmentsCount() + 1));
                            } else if (previousElement.getSymbol().hasElseSegment()) {
                                p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                        previousElement.getExtraLayoutData(0) - 1));
                            } else {
                                p1 = getSymbolIntersectionPoint(previousElement.getSymbol(),
                                        lColumnPos.get(inputColumn), targetY);
                            }
                            path.moveTo(p1.getX(), p1.getY());
                            if (previousElement.getSymbol().hasElseSegment()) {
                                p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                        previousElement.getExtraLayoutData(0) - 1));
                            }
                            p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    actualRow));
                        }
                        path.lineTo(lColumnPos.get(inputColumn), targetY);
                        if (!parentElement.getSymbol().hasPairSymbol()) {
                            p3 = new Point2D.Double(lColumnPos.get(
                                    inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                    targetY);
                            path.lineTo(p3.getX(), p3.getY());
                            if (parentElement.getSymbol().isOverHang()) {
                                Point2D p = getSymbolIntersectionPoint(parentElement.getSymbol(),
                                        lColumnPos.get(
                                                inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                        targetY);
                                path.lineTo(p.getX(), p.getY());
                            }
                        } else {
                            p3 = getSymbolIntersectionPoint(
                                    getPairElement(parentElement).getSymbol(), lColumnPos.get(
                                    inputColumn), targetY);
                            path.lineTo(p3.getX(), p3.getY());
                        }
                        segment.setPathFromThisSegment(path);
                        //overHangElement = null;
                        addJoint(previousElement, segment, commentToInitialize, p1, p2, p3,
                                inputColumn, inputRow, actualRow, 0, i, noPairCommentCount, targetY,
                                overHangX);
                    } else { // a shortened form of the return from the symbol follows
                        Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 5);
                        Point2D p1;
                        Point2D p2;
                        if (overHangElement != null) {
                            // side arrow
                            double overHangX = lColumnPos.get(inputColumn) - (lColumnWidth.get(
                                    inputColumn) / 2) - (super.getSymbolPadding() / 2);
                            Point2D p = getSymbolIntersectionPoint(overHangElement.getSymbol(),
                                    overHangX, overHangElement.getSymbol().getCenterY());
                            path.moveTo(p.getX(), p.getY());
                            int inc = 0;
                            if (lRowPos.get(actualRow - 1) < targetY) { // if this was reached "as a bonus"
                                inc++;
                            }
                            if (overHangElement.getSymbol().hasPairSymbol()) {
                                p1 = new Point2D.Double(overHangX, lRowPos.get(
                                        overHangElement.getExtraLayoutData(0) + inc));
                            } else {
                                p1 = new Point2D.Double(overHangX, lRowPos.get(
                                        overHangElement.getExtraLayoutData(0) - 1 + inc));
                            }
                            path.lineTo(overHangX, overHangElement.getSymbol().getCenterY());
                            path.lineTo(overHangX, targetY);
                            //p2 = new Point2D.Double(overHangX, lRowPos.get(overHangElement.getExtraLayoutData(0) - 1));
                        } else {
                            p1 = getSymbolIntersectionPoint(previousElement.getSymbol(),
                                    lColumnPos.get(inputColumn - 1), targetY);
                            path.moveTo(p1.getX(), p1.getY());
                        }
                        if (!parentElement.getSymbol().hasPairSymbol()) {
                            p2 = new Point2D.Double(lColumnPos.get(inputColumn - 1), targetY);
                            path.lineTo(lColumnPos.get(
                                    inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                    targetY);
                            if (parentElement.getSymbol().isOverHang()) {
                                Point2D p = getSymbolIntersectionPoint(parentElement.getSymbol(),
                                        lColumnPos.get(
                                                inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                        targetY);
                                path.lineTo(p.getX(), p.getY());
                            }
                        } else {
                            p2 = getSymbolIntersectionPoint(
                                    getPairElement(parentElement).getSymbol(), lColumnPos.get(
                                    inputColumn), targetY);
                            path.lineTo(p2.getX(), p2.getY());
                        }
                        segment.setPathFromThisSegment(path);
                        //overHangElement = null;
                        addJoint(previousElement, segment, commentToInitialize, p1, p2, null,
                                inputColumn, inputRow, actualRow, 0, i, noPairCommentCount, targetY,
                                0);
                    }
                } else { // else branch
                    Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 5);
                    Point2D p1;
                    Point2D p2;
                    Point2D p3;
                    double overHangX = 0;
                    if (overHangElement != null) {
                        // side arrow
                        overHangX = lColumnPos.get(inputColumn) - (lColumnWidth.get(inputColumn) / 2) - (super.getSymbolPadding() / 2);
                        Point2D p = getSymbolIntersectionPoint(overHangElement.getSymbol(),
                                overHangX, overHangElement.getSymbol().getCenterY());
                        path.moveTo(p.getX(), p.getY());
                        path.lineTo(overHangX, overHangElement.getSymbol().getCenterY());
                        path.lineTo(overHangX, lRowPos.get(previousElement.getExtraLayoutData(0)));
                        p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                previousElement.getExtraLayoutData(0)));
                        path.lineTo(p1.getX(), p1.getY());
                        p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                previousElement.getExtraLayoutData(0) + 1));
                    } else {
                        if (expandMultiSegment && previousElement.getSymbol().hasElseSegment() && previousElement.getInnerSegmentsCount() > 1) {
                            p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    previousElement.getExtraLayoutData(0) - previousElement.getInnerSegmentsCount() + 1));
                        } else if (previousElement.getSymbol().hasElseSegment()) {
                            p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    previousElement.getExtraLayoutData(0) - 1));
                        } else {
                            p1 = getSymbolIntersectionPoint(previousElement.getSymbol(),
                                    lColumnPos.get(inputColumn), targetY);
                        }
                        path.moveTo(p1.getX(), p1.getY());
                        if (previousElement.getSymbol().hasElseSegment()) {
                            p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                                    previousElement.getExtraLayoutData(0) - 1));
                        }
                        p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(actualRow));
                    }
                    path.lineTo(lColumnPos.get(inputColumn), targetY);
                    p3 = new Point2D.Double(lColumnPos.get(
                            inputColumn - indexOfSegment - segment.getExtraLayoutData(0)), targetY);
                    path.lineTo(p3.getX(), p3.getY());
                    if (parentElement.getSymbol().isOverHang()) {
                        Point2D p = getSymbolIntersectionPoint(parentElement.getSymbol(),
                                lColumnPos.get(
                                        inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                targetY);
                        path.lineTo(p.getX(), p.getY());
                    }
                    segment.setPathFromThisSegment(path);
                    //overHangElement = null;
                    addJoint(previousElement, segment, commentToInitialize, p1, p2, p3, inputColumn,
                            inputRow, actualRow, 0, i, noPairCommentCount, targetY, overHangX);
                }
            } else { // empty segment
                Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 4);
                int segmentRowIncrease = 0;
                if (indexOfSegment != 0) {
                    segmentRowIncrease = segment.getExtraLayoutData(1);
                }
                Point2D p1 = getSymbolIntersectionPoint(parentElement.getSymbol(), lColumnPos.get(
                        inputColumn), lRowPos.get(inputRow - segmentRowIncrease));
                path.moveTo(p1.getX(), p1.getY());
                if (indexOfSegment > 0) {
                    p1 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(
                            inputRow - segmentRowIncrease));
                    path.lineTo(p1.getX(), p1.getY());
                }
                Point2D p3 = new Point2D.Double(lColumnPos.get(inputColumn), targetY);
                path.lineTo(p3.getX(), p3.getY());
                if (indexOfSegment > 0) {
                    if (parentElement.getSymbol().hasPairSymbol()) {
                        p3 = getSymbolIntersectionPoint(getPairElement(parentElement).getSymbol(),
                                p3.getX(), p3.getY());
                        path.lineTo(p3.getX(), p3.getY());
                    } else {
                        p3 = new Point2D.Double(lColumnPos.get(
                                inputColumn - indexOfSegment - segment.getExtraLayoutData(0)),
                                p3.getY());
                        path.lineTo(p3.getX(), p3.getY());
                        if (parentElement.getSymbol().isOverHang()) {
                            Point2D p = getSymbolIntersectionPoint(parentElement.getSymbol(),
                                    p3.getX(), p3.getY());
                            path.lineTo(p.getX(), p.getY());
                        }
                    }
                }
                segment.setPathFromThisSegment(path);
                Point2D p2;
                if (indexOfSegment != 0 && segmentRowIncrease == 0 && noPairCommentCount == 0) {
                    p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(actualRow + 1));
                } else {
                    p2 = new Point2D.Double(lColumnPos.get(inputColumn), lRowPos.get(actualRow));
                }
                addJoint(previousElement, segment, commentToInitialize, p1, p2, p3, inputColumn,
                        inputRow, actualRow, segmentRowIncrease, i, noPairCommentCount, targetY, 0);
            }
        } else { // this condition is met only at the very end of the flowchart
        }
    }

    private Point2D getSymbolIntersectionPoint(Symbol symbol, double sourceX, double sourceY)
    {
        if (symbol instanceof GotoLabel) {
            return new Point2D.Double(symbol.getCenterX(), symbol.getCenterY());
        }
        return symbol.getIntersectionPoint(sourceX, sourceY);
    }

    /**
     * Returns the current width of the flowchart.
     *
     * @return the current width of the flowchart
     */
    @Override
    public double getWidth()
    {
        return width;
    }

    /**
     * Returns the current height of the flowchart.
     *
     * @return the current height of the flowchart
     */
    @Override
    public double getHeight()
    {
        return height;
    }

    private void addJoint(LayoutElement previousElement, LayoutSegment segment,
            LayoutElement commentToInitialize, Point2D p1, Point2D p2, Point2D p3, int inputColumn,
            int inputRow, int actualRow, int segmentRowIncrease, int i, int noPairCommentCount,
            double targetY, double overHangX)
    {
        Joint joint;
        if (commentToInitialize != null) {
            i--;
        }
        if (noPairCommentCount == 0) { // if the previous symbol wasn't an unpaired comment
            if (previousElement == null) { // draw the joint to the parent element
                joint = new Joint(segment.getParentElement(), segment);
            } else { // draw the joint to the previous element
                joint = new Joint(segment.getElement(i - 1), segment);
            }
            joint.setCenterX((p1.getX() - p2.getX()) / 2 + p2.getX());
            joint.setCenterY((p1.getY() - p2.getY()) / 2 + p2.getY());
        } else { // the previous symbol was an unpaired comment, so place a joint for the comment and also adjust the joint for the parent
            // joint for the comment
            joint = new Joint(segment.getElement(i - 1), segment); // i can be used, because the joint has to be assigned only to the previous comment
            if (lRowPos.get(actualRow) < targetY) { // there is space below
                joint.setCenterX(lColumnPos.get(inputColumn));
                joint.setCenterY(
                        (lRowPos.get(actualRow + 1) - lRowPos.get(actualRow)) / 2 + lRowPos.get(
                        actualRow));
            } else if (p3 != null) { // there is no space below
                if (lColumnPos.get(inputColumn - 1) > p3.getX()) {
                    joint.setCenterX(
                            (p2.getX() - lColumnPos.get(inputColumn - 1)) / 2 + lColumnPos.get(
                            inputColumn - 1));
                } else {
                    joint.setCenterX((p2.getX() - p3.getX()) / 2 + p3.getX());
                }
                joint.setCenterY(lRowPos.get(actualRow));
            } else {
                joint.setCenterX(lColumnPos.get(inputColumn));
                joint.setCenterY((lRowPos.get(actualRow - 1) - p2.getY()) / 2 + p2.getY());
            }
            lJoints.add(joint);

            // joint of the symbol
            if (previousElement == null) { // draw the joint to the parent element
                joint = new Joint(segment.getParentElement(), segment);
                if (sizeTrimming) { // when it is on and the comment is first, the arrow behaves as when it is off. But the joint has to be drawn as when it is on
                    p1 = getSymbolIntersectionPoint(segment.getParentElement().getSymbol(),
                            lColumnPos.get(inputColumn), lRowPos.get(inputRow - segmentRowIncrease));
                    if (segment.getParentElement().indexOfInnerSegment(segment) != 0 && lColumnPos.get(
                            inputColumn - 1) > p1.getX()) {
                        p1 = new Point2D.Double(lColumnPos.get(inputColumn - 1), p1.getY());
                    }
                }
                joint.setCenterX((p1.getX() - p2.getX()) / 2 + p2.getX());
                joint.setCenterY((p1.getY() - lRowPos.get(inputRow)) / 2 + lRowPos.get(inputRow));
            } else { // draw the joint to the previous element - non-comments
                joint = new Joint(segment.getElement(i - 1 - noPairCommentCount), segment);
                if (sizeTrimming && overHangX != 0) {
                    joint.setCenterX((lColumnPos.get(inputColumn) - overHangX) / 2 + overHangX);
                } else {
                    joint.setCenterX(lColumnPos.get(inputColumn));
                }
                if (i < segment.size()) {
                    joint.setCenterY(
                            (lRowPos.get(actualRow - noPairCommentCount) - p1.getY()) / 2 + p1.getY());
                } else {
                    joint.setCenterY(
                            (lRowPos.get(actualRow - noPairCommentCount + 1) - p1.getY()) / 2 + p1.getY());
                }
            }
        }
        lJoints.add(joint);
    }

    /**
     * This method returns the second of the paired elements when
     * drawing the arrow at the end of a segment.
     *
     * @param fistElement the first of the paired elements
     * @return the second of the paired elements
     */
    private LayoutElement getPairElement(LayoutElement fistElement)
    {
        LayoutElement element = fistElement.getParentSegment().getElement(
                fistElement.getParentSegment().indexOfElement(fistElement) + 1);
        for (int i = 2; element.getSymbol() instanceof Comment; i++) {
            element = fistElement.getParentSegment().getElement(
                    fistElement.getParentSegment().indexOfElement(fistElement) + i);
        }
        return element;
    }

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
    @Override
    public Path2D getCommentPathFromRelative(Comment commentSymbol, Symbol fromSymbol)
    {
        Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO, 4);
        ArrayList<Point2D> lRelativeMiddlePoints = commentSymbol.getRelativeMiddlePointsToSymbol();
        Point2D centerP = new Point2D.Double(
                commentSymbol.getCenterX() - commentSymbol.getRelativeX(),
                commentSymbol.getCenterY() - commentSymbol.getRelativeY());
        Point2D p;

        if (fromSymbol == null) { // the start point will be in the center
            path.moveTo(centerP.getX(), centerP.getY());
        } else { // the start point will be on the symbol
            if (lRelativeMiddlePoints.isEmpty()) {
                p = fromSymbol.getIntersectionPoint(commentSymbol.getCenterX(),
                        commentSymbol.getCenterY());
            } else {
                p = fromSymbol.getIntersectionPoint(
                        centerP.getX() + lRelativeMiddlePoints.get(0).getX(),
                        centerP.getY() + lRelativeMiddlePoints.get(0).getY());
            }
            if (p != null) {
                path.moveTo(p.getX(), p.getY());
            } else {
                path.moveTo(centerP.getX(), centerP.getY());
            }
        }
        for (Point2D point : lRelativeMiddlePoints) {
            path.lineTo(centerP.getX() + point.getX(), centerP.getY() + point.getY());
        }

        /*
         * PathIterator pathIterator = inputPath.getPathIterator(null);
         * if (!pathIterator.isDone()) {
         * pathIterator.next();
         * while (!pathIterator.isDone()) {
         * double[] coordinates = new double[2];
         * pathIterator.next();
         * if (!pathIterator.isDone()) {
         * int type = pathIterator.currentSegment(coordinates);
         * switch(type) {
         * case PathIterator.SEG_LINETO: {
         * path.lineTo(coordinates[0], coordinates[1]);
         * break;
         * }
         * default: {
         * throw new Error("Unexpected currentSegment!");
         * }
         * }
         * }
         * }
         * }
         */
        //p = commentSymbol.getIntersectionPoint(centerP.getX(), centerP.getY());
        p = commentSymbol.getIntersectionPoint(path.getCurrentPoint().getX(),
                path.getCurrentPoint().getY());
        path.lineTo(p.getX(), p.getY());
        return path;
    }

    private void defineGrid(ArrayList<Double> ls, double firstExtraPadding)
    {
        double previousHalf = ls.get(0) / 2;
        ls.set(0, super.getFlowchartPadding() + previousHalf + firstExtraPadding);
        for (int i = 1; i < ls.size(); i++) {
            double actualHalf = ls.get(i) / 2;
            ls.set(i, ls.get(i - 1) + previousHalf + super.getSymbolPadding() + actualHalf);
            previousHalf = actualHalf;
        }
    }

    private int[] analyzeFlowchartGrid(LayoutSegment segment, int inputColumn, int inputRow)
    {

        int maxColumn = inputColumn;
        int actualColumn = inputColumn;
        int actualRow = inputRow;
        boolean isLastOverHanged = false; // used for indenting loops in a row, or for indenting symbols after a loop at the end of a segment
        boolean isLastPaired = false; // records that the last symbol was paired
        while (lColumnWidth.size() <= actualColumn) { //can't be inside the loop below, because the segment of the symbol doesn't have to have any elements
            lColumnWidth.add(0d);
        }
        if (segment.getDescriptionLayout() != null && segment.getParentElement() != null && segment.getParentElement().getInnerSegmentsCount() > 2 && segment.getParentElement().indexOfInnerSegment(
                segment) > 0) {
            double descWidth = segment.getDescriptionLayout().getBounds().getWidth();
            if (lColumnWidth.get(actualColumn) < descWidth) { // make room for the segment description of a multi-segment symbol (CASE)
                lColumnWidth.set(actualColumn, descWidth);
            }
        }
        for (Iterator<LayoutElement> it = segment.iterator(); it.hasNext();) {
            LayoutElement element = it.next();
            if (!(element.getSymbol() instanceof Comment) || !element.getSymbol().hasPairSymbol()) {
                //if (!sizeTrimming && !element.getSymbol().isOverHang() && isLastOverHanged && !isLastPaired && ((segment.getParentElement() != null && segment.getParentElement().indexOfInnerSegment(segment) > 0) || segment.getParentElement() == null)) { // when stretching, there has to be an indent after every symbol with a left arrow
                if (!sizeTrimming && !element.getSymbol().isOverHang() && isLastOverHanged && !isLastPaired) {
                    actualRow++;
                } else if (element.getSymbol().isOverHang()) { // if the symbol continues with an arrow sticking out to the left, the layout has to adapt to it
                    if (isLastOverHanged) { // if the previous symbol also had a protruding arrow, the row has to move so the arrows don't collide
                        actualRow++;
                    } else {
                        isLastOverHanged = true;
                    }
                    if (element.getSymbol().hasPairSymbol()) {
                        isLastPaired = true;
                    } else {
                        isLastPaired = false;
                    }
                } else if (sizeTrimming && isLastOverHanged && element.getSymbol().isPadded()) {
                    actualRow++; // if the previous symbol had a protruding arrow, the row has to move to respect the indent of the padded symbol
                }
                if (!(element.getSymbol() instanceof Comment)) {
                    double elementWidth = element.getSymbol().getWidth();
                    // calculate any indent because of the width of the segment descriptions of the symbol
                    double descriptionIncrease = 0;
                    if (element.getInnerSegmentsCount() > 0) {
                        if (element.getInnerSegment(0) != null && element.getInnerSegment(0).getDescriptionLayout() != null) {
                            double descWidth = element.getInnerSegment(0).getDescriptionLayout().getBounds().getWidth();
                            double descIncrease = -(elementWidth / 2 - descWidth + descElseSegmentX + (super.getSymbolPadding() - descPadding));
                            if (descIncrease > 0) {
                                descriptionIncrease = descIncrease;
                            }
                        }
                        if (element.getInnerSegmentsCount() > 1 && element.getInnerSegmentsCount() < 3 && element.getInnerSegment(
                                1) != null && element.getInnerSegment(1).getDescriptionLayout() != null) {
                            double descWidth = element.getInnerSegment(1).getDescriptionLayout().getBounds().getWidth();
                            double descIncrease = descFirstSegmentX + descWidth - (super.getSymbolPadding() - descPadding);
                            if (descIncrease > descriptionIncrease) {
                                descriptionIncrease = descIncrease;
                            }
                        }
                    }
                    if (lColumnWidth.get(actualColumn) < elementWidth + descriptionIncrease * 2) {
                        lColumnWidth.set(actualColumn, elementWidth + descriptionIncrease * 2);
                    }

                    while (lRowWidth.size() <= actualRow) {
                        lRowWidth.add(0d);
                    }
                    double elementHeight = element.getSymbol().getHeight();
                    if (lRowWidth.get(actualRow) < elementHeight) {
                        lRowWidth.set(actualRow, elementHeight);
                    }
                }
                if (element.getInnerSegmentsCount() > 0) {
                    int[] returnedValue;
                    int columnIncrease = 0; // the number of "column" shifts (a shift happens when the previous branch would somehow reach into the next explicit one)
                    int rowIncrease = 0; // the number of "row" shifts because of the arrows, added after the following loop
                    int maxRow = actualRow;
                    int[] maxRows = new int[element.getInnerSegmentsCount()];
                    Arrays.fill(maxRows, 0);
                    for (int i = 0; i < element.getInnerSegmentsCount(); i++) {
                        LayoutSegment innerSegment = element.getInnerSegment(i);
                        if (innerSegment != null) {
                            innerSegment.clearExtraData();
                            if (columnIncrease > 0) { // if a column shift happens, store it in the right segment, so the analysis doesn't have to be repeated
                                innerSegment.setExtraLayoutData(0, columnIncrease);
                            }
                            boolean firstPadded = false;
                            if (innerSegment.size() > 0) {
                                for (LayoutElement elmnt : innerSegment) {
                                    if (!(elmnt.getSymbol() instanceof Comment) || !elmnt.getSymbol().hasPairSymbol()) {
                                        if (elmnt.getSymbol().isPadded()) {
                                            firstPadded = true;
                                        }
                                        break;
                                    }
                                }
                            }
                            if ((!sizeTrimming && innerSegment.size() > 0) || i == 0 || element.getInnerSegmentsCount() > 2 || firstPadded) { // else(null), 1., ...
                                innerSegment.setExtraLayoutData(1, 1); // a row shift happens, store it in the right segment, so the analysis doesn't have to be repeated
                                returnedValue = analyzeFlowchartGrid(innerSegment,
                                        actualColumn + i + columnIncrease, actualRow + 1);
                            } else {
                                innerSegment.setExtraLayoutData(1, 0); // this layout needs both first indexes of the extraLayoutData filled
                                returnedValue = analyzeFlowchartGrid(innerSegment,
                                        actualColumn + i + columnIncrease, actualRow);
                            }
                            if (returnedValue[1] > maxRow) {
                                maxRow = returnedValue[1];
                                if (!element.getSymbol().hasPairSymbol()) {
                                    if (expandMultiSegment && element.getInnerSegmentsCount() > 1) {
                                        // next, calculate the back arrows
                                        rowIncrease = element.getInnerSegmentsCount() - i - 1;
                                        int myMaxRow = maxRow;
                                        for (int j = 1; j <= i; j++) {
                                            if (maxRows[i - j] > myMaxRow - j) {
                                                int increment = maxRows[i - j] - myMaxRow + j;
                                                rowIncrease += increment;
                                                myMaxRow += increment;
                                            }
                                        }
                                        maxRows[i] = maxRow;
                                        if (i == 0) {
                                            maxRows[i]--;
                                        }
                                    } else if (i == 0) {
                                        rowIncrease = 1;
                                    } else {
                                        rowIncrease = 0;
                                    }

                                    if (i > 0 && innerSegment.size() > 0) {
                                        if (!sizeTrimming || element.getInnerSegmentsCount() > 2) {
                                            rowIncrease++;
                                        }
                                    }
                                } else if (sizeTrimming) {
                                    //rowIncrease = element.getInnerSegmentsCount() - (j + 2);
                                    rowIncrease = -1;
                                }
                            }
                            if (returnedValue[0] > maxColumn) {
                                maxColumn = returnedValue[0];
                            }
                            columnIncrease = returnedValue[0] - (actualColumn + i);
                        } else {
                            maxRow++;
                            if (!element.getSymbol().hasPairSymbol()) {
                                rowIncrease = element.getInnerSegmentsCount() - i - 1; // back arrows
                            }
                        }
                    }
                    actualRow = maxRow + rowIncrease;
                    element.setExtraLayoutData(0, actualRow);
                    if (sizeTrimming && !it.hasNext() && element.getSymbol().hasElseSegment() && (segment.getParentElement() == null || (segment.getParentElement().getInnerSegmentsCount() < 3 && segment.getParentElement().indexOfInnerSegment(
                            segment) > 0))) { // move the row for the step after the else branch (room for the dot)
                        actualRow++;
                    }
                } else {
                    if (sizeTrimming && !it.hasNext() && (segment.getParentElement() == null || segment.getParentElement().indexOfInnerSegment(
                            segment) > 0) && ((isLastOverHanged && !isLastPaired) || element.getSymbol().isPadded())) { // move the row because of the arrow from the left of the previous symbol - it would collide with this closing - return one
                        actualRow++;
                    }
                    actualRow++;
                }
                if (element.getSymbol().isOverHang()) {
                    isLastOverHanged = true;
                } else if (isLastPaired) { // so the element is the second of a pair
                    isLastPaired = false;
                    element.setExtraLayoutData(0, actualRow); // the paired symbol also has to get the position of the current row
                } else {
                    isLastOverHanged = false;
                }
                if (!it.hasNext() && isLastOverHanged && !isLastPaired) { // move the row for the step after the side arrow (room for the dot)
                    if (!sizeTrimming || (isLastOverHanged && segment.getParentElement().indexOfInnerSegment(
                            segment) == 0) || (segment.getParentElement().getInnerSegmentsCount() > 2 && isLastOverHanged)) { // if sizeTrimming isn't on, or it is a case with an index above 0 and an overhang symbol last - the case is indented even with sizeTrimming
                        actualRow++;
                    }
                }
            }
        }
        return new int[]{maxColumn, actualRow};
    }

}
