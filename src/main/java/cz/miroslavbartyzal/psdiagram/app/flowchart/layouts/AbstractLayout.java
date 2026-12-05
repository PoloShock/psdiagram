package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Goto;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import javax.swing.JComponent;
import javax.swing.JMenuItem;

/**
 * This abstract class provides the basic implementation of the Layout interface.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public abstract class AbstractLayout implements Layout
{
    // TODO mozne nastaveni: gradient - barvy, stiny, rozestup symbolu, odsazeni diagramu, mrizka symbolova, mrizka pravidelna
    // TODO multiselect?
    // TODO pridat do nastaveni nastaveni layoutu

    public static int flowchartPadding = 15;
    private int symbolPadding = 14;
    private int arrowLength = 12;
    private boolean editMode = true;
    private final Color pathColor = Color.BLACK;
    private final Color shadowColor = new Color(0, 0, 0, 100);
    private final BasicStroke commentStroke = new BasicStroke(1, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_MITER, 10.0f, new float[]{10, 5}, 0);
    private final BasicStroke commentBoldStroke = new BasicStroke(4, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_ROUND, 10.0f, new float[]{10, 5}, 0);
    private final BasicStroke highlightStroke = new BasicStroke(1, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_MITER, 10.0f, new float[]{4, 4}, 0);
    private final BasicStroke gotoStroke = highlightStroke;
    private Flowchart<LayoutSegment, LayoutElement> flowchart;
    private JComponent canvas;
    private ArrayList<Joint> lJoints = new ArrayList<>(30);
    private LayoutElement focusedElement = null; // when not null, it is focused with priority
    private Joint focusedJoint = null;
    private Comment boldPathComment = null; // stores the Comment whose connecting line (path) should be drawn highlighted
    private boolean focusJointOnly = false;
    private boolean noFocusPaint = false;

    /**
     * Basic constructor with a parameter for the canvas to draw the
     * flowchart on.<br />
     * The flowchart is created automatically and contains only the
     * StartEnd symbols.
     *
     * @param canvas the canvas to draw the flowchart on
     */
    public AbstractLayout(JComponent canvas)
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
    public AbstractLayout(JComponent canvas, Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        this.canvas = canvas;
        if (flowchart != null) {
            this.flowchart = flowchart;
        } else {
            this.flowchart = new Flowchart<>(new LayoutSegment(null));
            focusedElement = this.flowchart.getMainSegment().addSymbol(null,
                    EnumSymbol.STARTEND.getInstance(I18n.tr("flowchart.start")));
            this.flowchart.getMainSegment().addSymbol(focusedElement,
                    EnumSymbol.STARTEND.getInstance(I18n.tr("flowchart.end")));

            //TEST
                /*
             * Comment comment;
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 3);
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 6);
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 6);
             * focusedElement.getInnerSegment(5).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(4).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(2).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(2).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 4);
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(2).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(2).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(2).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(2).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONDOWN.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(0).getElement(0).getSymbol();
             * comment.setRelativeX(-20);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).getElement(0).getSymbol();
             * comment.setRelativeX(-20);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.IO.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setHasPairSymbol(true);
             * comment.setRelativeX(100);
             * comment.setRelativeY(-50);
             * comment.getRelativeMiddlePointsToSymbol().add(new
             * Point2D.Double(50, -50));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(1).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(-10);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(20);
             * comment.setRelativeY(0);
             * comment.getRelativeMiddlePointsToSymbol().add(new
             * Point2D.Double(10, -10));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(30);
             * comment.setRelativeY(15);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(10);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(15);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(80);
             * comment.setRelativeY(-30);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(-20);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.IO.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.GOTO.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment = (Comment)focusedElement.getSymbol();
             * comment.setHasPairSymbol(true);
             * comment.setRelativeX(110);
             * comment.setRelativeY(10);
             * comment.getRelativeMiddlePointsToSymbol().add(new
             * Point2D.Double(20, 20));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.GOTOLABEL.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.GOTO.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(0).getElement(0).getSymbol();
             * comment.setHasPairSymbol(true);
             * comment.setRelativeX(-30);
             * comment.setRelativeY(10);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.GOTO.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * new LoopEnd(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * new LoopEnd(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setHasPairSymbol(true);
             * comment.setRelativeX(60);
             * comment.setRelativeY(70);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONDOWN.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONDOWN.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONDOWN.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONDOWN.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(80);
             * comment.setRelativeY(-30);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement, new
             * LoopEnd(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.LOOPCONDITIONUP.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setHasPairSymbol(true);
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(80);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(0);
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SUBROUTINE.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.ELLIPSIS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.ELLIPSIS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.ELLIPSIS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.GOTOLABEL.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.SWITCH.getInstance(null), 6);
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(0).getElement(0).getSymbol();
             * comment.setRelativeX(20);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment =
             * (Comment)focusedElement.getInnerSegment(0).getElement(0).getSymbol();
             * comment.setRelativeX(-20);
             * comment.setRelativeY(0);
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(0).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(0).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.SUBROUTINE.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.SUBROUTINE.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.GOTOLABEL.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.DECISION.getInstance(null));
             * focusedElement.getInnerSegment(1).getElement(0).getInnerSegment(1).getElement(0).getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.SUBROUTINE.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(2).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(3).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(5).addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(5).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.COMMENT.getInstance(null));
             * comment = (Comment)focusedElement.getSymbol();
             * comment.setRelativeX(50);
             * comment.setRelativeY(20);focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.FOR.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement.getInnerSegment(1).addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             * focusedElement =
             * this.flowchart.getMainSegment().addSymbol(focusedElement,
             * EnumSymbol.PROCESS.getInstance(null));
             */
        }
        focusedElement = null;
    }

    /**
     * Returns the possible settings of the specific layout.
     *
     * @return the possible settings of the specific layout
     */
    @Override
    public abstract ArrayList<JMenuItem> getSettings();

    /**
     * Returns the current height of the flowchart.
     *
     * @return the current height of the flowchart
     */
    @Override
    public abstract double getHeight();

    /**
     * Returns the current width of the flowchart.
     *
     * @return the current width of the flowchart
     */
    @Override
    public abstract double getWidth();

    /**
     * The key method of the layout. It makes the layout recalculate the whole
     * placement of the symbols, connecting lines (paths) and segment descriptions.
     */
    public abstract void prepareMyFlowchart();

    /**
     * The key method of the layout. It makes the layout recalculate the whole
     * placement of the symbols, connecting lines (paths) and segment descriptions. It also restores
     * the currently focused joint with its symbol.
     */
    @Override
    public void prepareFlowchart()
    { // called from outside only when really needed..
        prepareMyFlowchart();
        for (Joint joint : lJoints) {
            if (joint.getParentElement().equals(focusedJoint.getParentElement()) && joint.getParentSegment().equals(
                    focusedJoint.getParentSegment())) {
                focusedJoint = joint;
                return;
            }
        }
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
    public abstract Path2D getCommentPathFromRelative(Comment commentSymbol, Symbol fromSymbol);

    /**
     * Returns all the Comment symbols of the flowchart.
     *
     * @return a collection of all the Comment symbols of the flowchart
     */
    @Override
    public abstract ArrayList<Comment> getlCommentSymbols();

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
        ArrayList<Path2D> lCommentsPaths = new ArrayList<>();
        ArrayList<Path2D> lGotoPaths = new ArrayList<>();
        ArrayList<LayoutElement> lCommentElements = new ArrayList<>(); // comments are drawn last, so they don't get covered by the other symbols when moved

        g2d.setColor(pathColor);
        for (LayoutSegment segment : getFlowchart()) {
            if (segment != null) {
                drawPath(g2d, segment.getPathToThisSegment());
                if (segment.getDescriptionLayout() != null) {
                    segment.getDescriptionLayout().draw(g2d,
                            (float) segment.getDescriptionLocation().getX(),
                            (float) segment.getDescriptionLocation().getY()); // draw the segment description
                }

                boolean lastGoto = false;
                for (LayoutElement element : segment) {
                    if (element.getSymbol() instanceof Comment) {
                        lCommentElements.add(element);
                    } else {
                        drawSymbol(g2d, element.getSymbol(), element, clipShadow);
                    }
                    boolean EndStartEnd = element.getSymbol() instanceof StartEnd && (element.getParentSegment().getParentElement() != null || element.getParentSegment().indexOfElement(
                            element) > 1 || (element.getParentSegment().indexOfElement(element) == 1 && !(element.getParentSegment().getElement(
                                    0).getSymbol() instanceof Comment)));
                    if (!(element.getSymbol() instanceof Comment) && !(element.getSymbol() instanceof Goto) && !(EndStartEnd)) {
                        drawPath(g2d, element.getPathToNextSymbol());
                        lastGoto = false;
                    } else if (element.getSymbol() instanceof Goto || (EndStartEnd)) {
                        lGotoPaths.add(element.getPathToNextSymbol());
                        lastGoto = true;
                    } else if (!element.getSymbol().equals(boldPathComment)) {
                        lCommentsPaths.add(element.getPathToNextSymbol());
                    }
                }
                if (!lastGoto) {
                    drawPath(g2d, segment.getPathFromThisSegment());
                } else {
                    lGotoPaths.add(segment.getPathFromThisSegment());
                }
            }
        }
        // additionally draw the connecting lines (paths) from Goto
        if (lGotoPaths.size() > 0) {
            Stroke stroke = g2d.getStroke();
            g2d.setColor(new Color(200, 200, 200));
            g2d.setStroke(gotoStroke);
            for (Path2D path : lGotoPaths) {
                g2d.draw(path);
            }
            g2d.setColor(pathColor);
            g2d.setStroke(stroke);
        }
        if (editMode) { // additionally draw the joints
            for (Joint joint : lJoints) {
                drawSymbol(g2d, joint, null, clipShadow);
            }
        }
        // additionally draw the connecting lines (paths) to the comments
        if (lCommentsPaths.size() > 0) {
            g2d.setStroke(commentStroke);
            for (Path2D path : lCommentsPaths) {
                g2d.draw(path);
            }
        }
        // draw the comments additionally
        if (lCommentElements.size() > 0) {
            g2d.setStroke(new BasicStroke(1));
            for (LayoutElement commentElement : lCommentElements) {
                if (commentElement.getSymbol().equals(boldPathComment)) { // the boldPathComment's connecting line (path) has to be drawn additionally
                    g2d.setStroke(commentBoldStroke);
                    g2d.draw(commentElement.getPathToNextSymbol());
                    g2d.setStroke(new BasicStroke(1));
                }
                drawSymbol(g2d, commentElement.getSymbol(), commentElement, clipShadow);
            }
        }
        // border of the focused symbol
        if (editMode && !focusJointOnly && !noFocusPaint) {
            Symbol focused;
            if (focusedElement != null) {
                focused = focusedElement.getSymbol();
            } else {
                focused = focusedJoint;
            }
            double focusedWidth = focused.getWidth();
            if (focused instanceof GotoLabel) {
                focusedWidth /= 2;
            }
            g2d.setColor(Color.LIGHT_GRAY);
            g2d.setStroke(highlightStroke);
            g2d.draw(new Rectangle2D.Double(focused.getX() - 5, focused.getY() - 4,
                    focusedWidth + 10, focused.getHeight() + 8));
            g2d.setColor(pathColor);
        }
    }

    void drawSymbol(Graphics2D g2d, Symbol symbol, LayoutElement element, boolean clipShadow)
    {
        AffineTransform af = g2d.getTransform();
        Color shapeUpColor;
        Color shapeDownColor;
        Color borderColor;
        if (!symbol.areCommandsValid()
                && EnumSymbol.getEnumSymbol(symbol.getClass()).areAllCommandsPresent(element)) {
            shapeUpColor = symbol.getErrorShapeUpColor();
            shapeDownColor = symbol.getErrorShapeDownColor();
            borderColor = symbol.getErrorBorderColor();
        } else {
            shapeUpColor = symbol.getShapeUpColor();
            shapeDownColor = symbol.getShapeDownColor();
            borderColor = symbol.getBorderColor();
        }

        if ((editMode && element != null && !focusJointOnly && !noFocusPaint && !(symbol instanceof Comment)
                && (element.equals(focusedElement) || (focusedElement == null && focusedJoint != null && element.equals(
                        focusedJoint.getParentElement())))) || (symbol.equals(focusedJoint) && !noFocusPaint)) {

            if (!symbol.areCommandsValid()
                    && EnumSymbol.getEnumSymbol(symbol.getClass()).areAllCommandsPresent(element)) {
//                shapeUpColor = Layout.FOCUSED_ERROR_UP_COLOR;
//                shapeDownColor = Layout.FOCUSED_ERROR_DOWN_COLOR;
//                borderColor = symbol.getBorderColor();
            } else {
                shapeUpColor = Layout.FOCUSED_UP_COLOR;
                shapeDownColor = Layout.FOCUSED_DOWN_COLOR;
            }
            if (symbol.getShapeUpColor() == null) {
                borderColor = Layout.FOCUSED_UP_COLOR;
            }
        }
        if (symbol.getShapeUpColor() != null) {
            if (symbol.hasShadow()) {
                // draw the shadow
                g2d.setColor(shadowColor);
                if (clipShadow) {
                    Area outside = new Area(new Rectangle2D.Double(0, 0, getWidth(), getHeight()));
                    outside.subtract(new Area(symbol.getShape()));
                    g2d.setClip(outside);
                }
                g2d.translate(2, 2);
                g2d.fill(symbol.getShape());
                if (clipShadow) {
                    g2d.setClip(null);
                }
                g2d.setTransform(af);
            }

            // initialize the colors (gradient or not)
            if (symbol.getShapeUpColor().equals(symbol.getShapeDownColor())) {
                g2d.setColor(shapeUpColor);
            } else {
                //g2d.setPaint(new GradientPaint((float)symbol.getX(), (float)symbol.getY(), symbol.getShapeUpColor(), (float)symbol.getX(), (float)(symbol.getY() + symbol.getHeight()), symbol.getShapeDownColor()));
                //g2d.setPaint(new GradientPaint((float)symbol.getX(), (float)symbol.getY(), symbol.getShapeUpColor(), (float)(symbol.getX() + symbol.getWidth()), (float)(symbol.getY() + symbol.getHeight()), symbol.getShapeDownColor()));
                if (!(symbol instanceof GotoLabel)) {
                    g2d.setPaint(new GradientPaint(
                            (float) (symbol.getX() + symbol.getWidth() * 0.25),
                            (float) symbol.getY(), shapeUpColor,
                            (float) (symbol.getX() + symbol.getWidth() * 0.75),
                            (float) (symbol.getY() + symbol.getHeight()), shapeDownColor));
                } else {
                    GotoLabel gotoLabel = (GotoLabel) symbol;
                    g2d.setPaint(new GradientPaint(
                            (float) (gotoLabel.getX() + (gotoLabel.getWidth() / 2 - gotoLabel.getMyHair()) * 0.25),
                            (float) gotoLabel.getY(), shapeUpColor,
                            (float) (gotoLabel.getX() + (gotoLabel.getWidth() / 2 - gotoLabel.getMyHair()) * 0.75),
                            (float) (gotoLabel.getY() + gotoLabel.getHeight()), shapeDownColor));
                }
            }

            // draw the symbol
            g2d.fill(symbol.getShape());
        } else if (symbol.hasShadow()) {
            // draw the shadow of the transparent symbol
            g2d.setColor(shadowColor);
            g2d.translate(1, 1);
            g2d.draw(symbol.getShape());
            g2d.setTransform(af);
        }
            // draw the symbol border
        g2d.setColor(borderColor);
        g2d.draw(symbol.getShape());

        // draw the symbol text
        //g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        for (int i = 0; i < symbol.getTextLayoutLines().size(); i++) {
            Point2D p = symbol.getTextLayoutOrigins().get(i);
            symbol.getTextLayoutLines().get(i).draw(g2d, (float) p.getX(), (float) p.getY());
        }
        //g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(pathColor);
    }

    private void drawPath(Graphics2D g2d, Path2D path)
    {
        Path2D[] newPath = shouldBeArrow(path);
        g2d.draw(newPath[0]);
        if (newPath[1] != null) {
            g2d.fill(newPath[1]);
        }
    }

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
    @Override
    public Path2D[] shouldBeArrow(Path2D path)
    {
        // next, decide whether to draw an arrow
        Path2D newPath = new Path2D.Double(path.getWindingRule());
        Path2D[] retPath = new Path2D[]{newPath, null};
        PathIterator pathIterator = path.getPathIterator(null);
        double resultX = 0;
        double resultY = 0;
        double[] previousCoordinates = new double[2];
        while (!pathIterator.isDone()) {
            double[] coordinates = new double[2];
            int type = pathIterator.currentSegment(coordinates);
            pathIterator.next();
            switch (type) {
                case PathIterator.SEG_MOVETO: {
                    newPath.moveTo(coordinates[0], coordinates[1]);
                    break;
                }
                case PathIterator.SEG_LINETO: {
                    try {
                        resultX += coordinates[0] - previousCoordinates[0];
                        resultY += coordinates[1] - previousCoordinates[1];
                        if (pathIterator.isDone() && (resultX < -0.0001 || resultY < -0.0001)) { // -0.0001: ignore small double deviations
                            // the line has to be moved so that it doesn't end inside the arrow
                            double lengthX = coordinates[0] - previousCoordinates[0];
                            double lengthY = coordinates[1] - previousCoordinates[1];
                            double length = Math.sqrt(Math.pow(lengthX, 2) + Math.pow(lengthY, 2));
                            newPath.lineTo(coordinates[0] - (lengthX / length) * (arrowLength - 1),
                                    coordinates[1] - (lengthY / length) * (arrowLength - 1));

                            // calculate the arrow
                            double angleL = Math.atan2(previousCoordinates[0] - coordinates[0],
                                    previousCoordinates[1] - coordinates[1]);
                            Path2D arrow = new Path2D.Double();
                            arrow.moveTo(coordinates[0] + Math.sin(angleL + 0.3) * arrowLength,
                                    coordinates[1] + Math.cos(angleL + 0.3) * arrowLength);
                            arrow.lineTo(coordinates[0], coordinates[1]);
                            arrow.lineTo(coordinates[0] + Math.sin(angleL - 0.3) * arrowLength,
                                    coordinates[1] + Math.cos(angleL - 0.3) * arrowLength);
                            retPath[1] = arrow;
                        } else {
                            newPath.lineTo(coordinates[0], coordinates[1]);
                        }
                    } catch (NullPointerException e) {
                        throw new Error("NullPointerException: " + e.getMessage());
                    }
                    break;
                }
                default: {
                    throw new Error("Unexpected currentSegment!");
                }
            }
            if (!pathIterator.isDone()) {
                previousCoordinates = coordinates;
            }
        }
        return retPath;
    }

    /**
     * Adds the given symbol in place of the focused joint.
     *
     * @param symbol the symbol to add
     * @param innerOutCount the requested number of inner segments of the added
     * symbol
     * @return the element that represents the added symbol
     */
    @Override
    public LayoutElement addNewSymbol(Symbol symbol, int innerOutCount)
    {
        setFocusPaintToDefault();

        LayoutElement element;
        if (symbol instanceof Comment) {
            if (symbol.hasPairSymbol() && focusedElement != null) {
                int indexOfFocusedElement = focusedElement.getParentSegment().indexOfElement(
                        focusedElement);
                if (focusedElement.getSymbol() instanceof Comment || (indexOfFocusedElement - 1 >= 0 && focusedElement.getParentSegment().getElement(
                        indexOfFocusedElement - 1).getSymbol() instanceof Comment && focusedElement.getParentSegment().getElement(
                                indexOfFocusedElement - 1).getSymbol().hasPairSymbol())) {
                    symbol.setHasPairSymbol(false);
                    element = focusedJoint.getParentSegment().addSymbol(
                            focusedJoint.getParentElement(), symbol, innerOutCount);
                    /*
                     * int i;
                     * for (i = indexOfFocusedElement;
                     * focusedElement.getParentSegment().getElement(i).getSymbol().hasPairSymbol();
                     * i++) {}
                     * element =
                     * focusedElement.getParentSegment().addSymbol(focusedElement.getParentSegment().getElement(i),
                     * symbol);
                     */
                } else if (indexOfFocusedElement - 1 >= 0) {
                    element = focusedElement.getParentSegment().addSymbol(
                            focusedElement.getParentSegment().getElement(indexOfFocusedElement - 1),
                            symbol, innerOutCount);
                } else {
                    element = focusedElement.getParentSegment().addSymbol(
                            focusedElement.getParentSegment().getParentElement(), symbol,
                            innerOutCount);
                }
            } else {
                symbol.setHasPairSymbol(false);
                element = focusedJoint.getParentSegment().addSymbol(focusedJoint.getParentElement(),
                        symbol, innerOutCount);
            }
        } else if (symbol instanceof LoopEnd) {
            return focusedJoint.getParentSegment().addSymbol(focusedJoint.getParentElement(), symbol,
                    innerOutCount); // next time the next part of the loop is expected, so the focus isn't restored
        } else {
            element = focusedJoint.getParentSegment().addSymbol(focusedJoint.getParentElement(),
                    symbol, innerOutCount);
        }
        prepareMyFlowchart();
        setFocusedElement(element);
        return element;
    }

    /**
     * Adds the given symbol in place of the focused joint.
     *
     * @param symbol the symbol to add
     * @return the element that represents the added symbol
     */
    @Override
    public LayoutElement addNewSymbol(Symbol symbol)
    {
        return addNewSymbol(symbol, 0);
    }

    /**
     * Inserts several elements at once. The elements are inserted in place of the
     * currently focused joint.
     *
     * @param elements the collection of elements to insert
     */
    @Override
    public void addElements(ArrayList<LayoutElement> elements)
    {
        setFocusPaintToDefault();

        if (elements.size() == 1 && elements.get(0).getSymbol() instanceof Comment) {
            // if the only symbol is a comment, decide whether to attach it to a symbol or leave it in its own position
            if (focusedElement != null) {
                elements.get(0).getSymbol().setHasPairSymbol(true);
            } else {
                elements.get(0).getSymbol().setHasPairSymbol(false);
            }
            addNewSymbol(elements.get(0).getSymbol(), 0); // the addNewSymbol method validates the comment pairing that was set
            return;
        }

        LayoutElement parentElement = focusedJoint.getParentElement();
        LayoutSegment segment = focusedJoint.getParentSegment();
        for (int i = 0; i < elements.size(); i++) {
            parentElement = segment.addElement(parentElement, elements.get(i));
        }

        prepareMyFlowchart();
        setFocusedElement(elements.get(elements.size() - 1));
    }

    /**
     * Moves the given element in the order after the given element.
     *
     * @param elementToMove the element to move
     * @param destinationBeforeElement the element after which the moved
     * element should go
     */
    @Override
    public void moveElement(LayoutElement elementToMove, LayoutElement destinationBeforeElement)
    {
        elementToMove.getParentSegment().moveElement(elementToMove, destinationBeforeElement);
        prepareMyFlowchart();
        setFocusedElement(elementToMove);
    }

    /**
     * Deletes the given element. Any other elements that depend on it, such as
     * paired comments or paired elements, are deleted with
     * it.
     *
     * @param element the element to delete
     */
    @Override
    public void removeElement(LayoutElement element)
    {
        int elementIndex = myRemoveElement(element);
        if (elementIndex < 0) {
            return;
        }

        LayoutSegment parentSegment = element.getParentSegment();
        LayoutElement elmet;
        if (parentSegment.isEmpty()) { // if the element was the only one in the segment
            elmet = parentSegment.getParentElement(); // parentElement is always available, because every flowchart has at least two symbols (start, end)
        } else {
            if (elementIndex < parentSegment.size()) { // if there is an element under this element
                elmet = parentSegment.getElement(elementIndex);
            } else {
                elmet = parentSegment.getElement(elementIndex - 1);
            }
        }
        setFocusedElement(elmet);
    }

    /**
     * Deletes the given element. Any other elements that depend on it, such as
     * paired comments or paired elements, are deleted with
     * it.
     * The focused joint will be the one where an added symbol would replace
     * the symbol just deleted.
     *
     * @param element the element to delete
     */
    @Override
    public void removeElementFocusItsJoint(LayoutElement element)
    {
        int elementIndex = myRemoveElement(element);
        if (elementIndex < 0) {
            return;
        }

        LayoutSegment parentSegment = element.getParentSegment();
        LayoutElement elmet;
        if (parentSegment.isEmpty() || elementIndex == 0) { // if the element was the only one in the segment
            elmet = parentSegment.getParentElement(); // parentElement is always available, because every flowchart has at least two symbols (start, end)
        } else {
            elmet = parentSegment.getElement(elementIndex - 1);
        }

        for (Joint joint : lJoints) {
            if (joint.getParentElement().equals(elmet) && joint.getParentSegment().equals(
                    parentSegment)) {
                setFocusedJoint(joint);
            }
        }
    }

    /**
     * The focus marking of the corresponding symbol won't be drawn. Calling this method cancels
     * noFocusPaint.
     * This state is cancelled by adding a new symbol to the flowchart.
     */
    @Override
    public void setFocusJointOnly()
    {
        focusedElement = null;
        focusJointOnly = true;
        noFocusPaint = false;
    }

    /**
     * The layout visually stops drawing any focus.
     * This state is cancelled by adding a new symbol to the flowchart.
     */
    @Override
    public void setNoFocusPaint()
    {
        noFocusPaint = true;
    }

    @Override
    public void setFocusPaintToDefault()
    {
        focusJointOnly = false;
        noFocusPaint = false;
    }

    private int myRemoveElement(LayoutElement element)
    {
        if (element.getParentSegment().getParentElement() == null && (element.getParentSegment().indexOfElement(
                element) + 1 == element.getParentSegment().size() || (element.getParentSegment().indexOfElement(
                        element) == 0 && element.getSymbol() instanceof StartEnd))) {
            return -1; // if it is the first or the end symbol
        }
        LayoutSegment parentSegment = element.getParentSegment();

        /*
         * int elementIndex = parentSegment.indexOfElement(element);
         * // next, handle any paired symbols that depend on this one
         * if (!(element.getSymbol() instanceof Comment)) {
         * if (element.getSymbol().hasPairSymbol()) {
         * for (int i = elementIndex + 1; i < parentSegment.size() &&
         * parentSegment.getElement(i).getSymbol().hasPairSymbol();
         * parentSegment.removeElement(parentSegment.getElement(i))){}
         * parentSegment.removeElement(parentSegment.getElement(elementIndex +
         * 1));
         * }
         * for (int i = elementIndex - 1; i >= 0 &&
         * parentSegment.getElement(i).getSymbol().hasPairSymbol(); i--) {
         * parentSegment.removeElement(parentSegment.getElement(i));
         * elementIndex--;
         * }
         * }
         */
        ArrayList<LayoutElement> arrElementToDelete = getMeAndMyDependants(element);
        int elementIndex = parentSegment.indexOfElement(arrElementToDelete.get(0));
        for (int i = elementIndex - 1; i >= 0; i--) {
            if (!arrElementToDelete.contains(parentSegment.getElement(i))) {
                //fi
                break;
            }
        }
        for (LayoutElement elm : arrElementToDelete) {
            parentSegment.removeElement(elm);
        }
        prepareMyFlowchart();
        return elementIndex;
    }

    /**
     * Returns all the elements that depend on the given element.<br />
     * It is used e.g. when deleting an element, where the element has to be deleted
     * together with all its dependent elements.
     *
     * @param element the element whose dependent elements have to be found
     * @return a collection of the elements that depend on the given element
     */
    @Override
    public ArrayList<LayoutElement> getMeAndMyDependants(LayoutElement element)
    {
        ArrayList<LayoutElement> arr = new ArrayList<>();
        LayoutSegment parentSegment = element.getParentSegment();
        int elementIndex = parentSegment.indexOfElement(element);

        // next, handle any paired symbols that depend on this one
        if (!(element.getSymbol() instanceof Comment)) {
            for (int i = elementIndex - 1; i >= 0 && parentSegment.getElement(i).getSymbol().hasPairSymbol(); i--) {
                arr.add(0, parentSegment.getElement(i));
            }
            arr.add(element);
            if (element.getSymbol().hasPairSymbol()) {
                int i;
                for (i = elementIndex + 1; i < parentSegment.size() && parentSegment.getElement(i).getSymbol().hasPairSymbol(); i++) {
                    arr.add(parentSegment.getElement(i));
                }
                arr.add(parentSegment.getElement(i));
            }
        } else {
            arr.add(element);
        }

        return arr;
    }

    /**
     * Sets the Comment symbol whose connecting line (path) should be
     * highlighted.
     *
     * @param boldPathComment the Comment symbol whose connecting line should be highlighted
     */
    @Override
    public void setBoldPathComment(Comment boldPathComment)
    {
        this.boldPathComment = boldPathComment;
    }

    /**
     * Returns the Comment symbol whose connecting line (path) is currently highlighted
     * for shaping it.
     *
     * @return the Comment symbol whose connecting line is currently highlighted for
     * shaping
     */
    @Override
    public Comment getBoldPathComment()
    {
        return boldPathComment;
    }

    /**
     * Finds the other element of a pair.
     *
     * @param element the first element of the pair
     * @return the second element of the pair
     */
    @Override
    public LayoutElement findMyPairedElement(LayoutElement element)
    {
        if (element.getSymbol().hasPairSymbol()) {
            for (int i = element.getParentSegment().indexOfElement(element) + 1; i < element.getParentSegment().size(); i++) {
                LayoutElement pairedElement = element.getParentSegment().getElement(i);
                if (element.getSymbol() instanceof Comment || !pairedElement.getSymbol().hasPairSymbol()) {
                    return pairedElement;
                }
            }
        } else {
            for (int i = element.getParentSegment().indexOfElement(element) - 1; i >= 0; i--) {
                LayoutElement pairedElement = element.getParentSegment().getElement(i);
                if (!(pairedElement.getSymbol() instanceof Comment) && pairedElement.getSymbol().hasPairSymbol()) {
                    return pairedElement;
                }
            }
        }
        return null;
    }

    /**
     * Finds the other symbol of a pair.
     *
     * @param symbol the first symbol of the pair
     * @return the second symbol of the pair
     */
    @Override
    public Symbol findMyPairedSymbol(Symbol symbol)
    {
        LayoutElement element = findMyElement(symbol);
        if (element != null) {
            return findMyPairedElement(element).getSymbol();
        }
        return null;
    }

    /**
     * Finds the corresponding element that represents the given
     * symbol.
     *
     * @param symbol the symbol whose element should be found
     * @return the element representing the given symbol
     */
    @Override
    public LayoutElement findMyElement(Symbol symbol)
    {
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    if (element.getSymbol().equals(symbol)) {
                        return element;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Returns the flowchart as a Flowchart instance.
     *
     * @return the Flowchart instance representing the flowchart
     */
    @Override
    public Flowchart<LayoutSegment, LayoutElement> getFlowchart()
    {
        return flowchart;
    }

    /**
     * Sets the flowchart to display.
     * <p/>
     * @param flowchart the flowchart to display
     */
    @Override
    public void setFlowchart(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        if (flowchart != null) {
            this.flowchart = flowchart;
        } else {
            this.flowchart = new Flowchart<>(new LayoutSegment(null));
            focusedElement = this.flowchart.getMainSegment().addSymbol(null,
                    EnumSymbol.STARTEND.getInstance(I18n.tr("flowchart.start")));
            this.flowchart.getMainSegment().addSymbol(focusedElement,
                    EnumSymbol.STARTEND.getInstance(I18n.tr("flowchart.end")));
        }
        focusedElement = null;
        prepareMyFlowchart();
        setFocusedJoint(getlJoints().get(0));
    }

    /**
     * Returns the set length of the arrow of a connecting line.
     *
     * @return the set length of the arrow of a connecting line
     */
    @Override
    public int getArrowLength()
    {
        return arrowLength;
    }

    /**
     * Sets the arrow length.
     *
     * @param arrowLength the requested arrow length
     */
    @Override
    public void setArrowLength(int arrowLength)
    {
        this.arrowLength = arrowLength;
    }

    /**
     * Returns the set flowchart padding.<br />
     * The flowchart padding is a padding of the set number of pixels on each side
     * of the flowchart.
     *
     * @return the set flowchart padding
     */
    @Override
    public int getFlowchartPadding()
    {
        return flowchartPadding;
    }

    /**
     * Returns the set "between-symbol" padding.<br />
     * The between-symbol padding is the minimum padding between
     * symbols.
     *
     * @return the set minimum between-symbol padding
     */
    @Override
    public int getSymbolPadding()
    {
        return symbolPadding;
    }

    JComponent getCanvas()
    {
        return canvas;
    }

    /**
     * Returns the collection of all the joints of the flowchart.
     *
     * @return the collection of all the joints of the flowchart
     */
    @Override
    public ArrayList<Joint> getlJoints()
    {
        return lJoints;
    }

    /**
     * Returns the state of the edit mode.
     *
     * @return the state of the edit mode
     */
    @Override
    public boolean getEditMode()
    {
        return editMode;
    }

    /**
     * Sets the flowchart padding.<br />
     * The flowchart padding is a padding of the set number of pixels on each side
     * of the flowchart.
     *
     * @param flowchartPadding the requested flowchart padding
     */
    @Override
    public void setFlowchartPadding(int flowchartPadding)
    {
        AbstractLayout.flowchartPadding = flowchartPadding;
        prepareFlowchart();
    }

    /**
     * Sets the "between-symbol" padding..<br />
     * The between-symbol padding is the minimum padding between
     * symbols.
     *
     * @param symbolPadding the requested minimum between-symbol
     * padding
     */
    @Override
    public void setSymbolPadding(int symbolPadding)
    {
        this.symbolPadding = symbolPadding;
        /*
         * for (LayoutSegment segment: getFlowchart()) {
         * if (segment != null) {
         * for (LayoutElement element: segment) {
         * if (element.getSymbol() instanceof GotoLabel) {
         * GotoLabel gotolabel = (GotoLabel)element.getSymbol();
         * gotolabel.setSymbolPaddingValue(symbolPadding);
         * }
         * }
         * }
         * }
         */
        prepareFlowchart();
    }

    void setlJoints(ArrayList<Joint> lJoints)
    {
        this.lJoints = lJoints;
    }

    private Joint findMeJoint(LayoutElement element)
    {
        return findMeJoint(element, false, false, true);
    }

    /**
     * Recursive method, watch the parameters!
     *
     * @param element the element to find a joint for
     * @param reverse whether to go through the joints of multi-joint symbols in reverse
     * order - turns on automatically when a joint is missing at least once
     * @param upDirection whether to search upwards or not
     * @param firstDirection whether the opposite direction has already been searched
     * @return the nearest joint of the given element
     */
    private Joint findMeJoint(LayoutElement element, boolean reverse, boolean upDirection,
            boolean firstDirection)
    {
        Joint j = null;
        for (Joint joint : lJoints) {
            if (joint.getParentElement() == element) {
                if (!reverse && (element.getInnerSegmentsCount() < 2 || element.getInnerSegment(0) == null || !element.getInnerSegment(
                        0).equals(joint.getParentSegment()))) {
                    return joint;
                }
                j = joint;
            }
        }
        if (j != null) {
            return j;
        }

        if (element.getParentSegment().size() > 1) { // if the element isn't the only one in the segment
            int elementIndex = element.getParentSegment().indexOfElement(element);
            if (!upDirection) {
                if (elementIndex + 1 < element.getParentSegment().size()) { // if there is an element under this element
                    return findMeJoint(element.getParentSegment().getElement(elementIndex + 1), true,
                            upDirection, firstDirection);
                } else if (firstDirection && elementIndex - 1 >= 0) {
                    return findMeJoint(element.getParentSegment().getElement(elementIndex - 1), true,
                            !upDirection, !firstDirection); // elements get checked repeatedly here, but with the numbers of elements going through this method it doesn't matter (1-2?)
                }
            } else {
                if (elementIndex - 1 >= 0) { // if there is an element above this element
                    return findMeJoint(element.getParentSegment().getElement(elementIndex - 1), true,
                            upDirection, firstDirection);
                } else if (firstDirection && elementIndex + 1 < element.getParentSegment().size()) {
                    return findMeJoint(element.getParentSegment().getElement(elementIndex + 1), true,
                            !upDirection, !firstDirection); // elements get checked repeatedly here, but with the numbers of elements going through this method it doesn't matter (1-2?)
                }
            }
        }
        return findMeJoint(element.getParentSegment().getParentElement());
    }

    /**
     * Sets the given element as focused.<br />
     * It also sets the corresponding joint as focused.
     *
     * @param focusedElement the element to set as focused
     */
    @Override
    public void setFocusedElement(LayoutElement focusedElement)
    {
        this.focusedElement = focusedElement;
        focusedJoint = findMeJoint(focusedElement);
    }

    /**
     * Returns the currently focused (framed) symbol.<br />
     * If a joint is focused, it returns null. To get the focused element that
     * has no focus, use the getFocusedJoint method.
     *
     * @return the currently focused symbol
     */
    @Override
    public LayoutElement getFocusedElement()
    {
        return focusedElement;
    }

    /**
     * Sets the given joint as focused.<br />
     * It also sets the corresponding element as focused.
     *
     * @param focusedJoint the joint to set as focused
     */
    @Override
    public void setFocusedJoint(Joint focusedJoint)
    {
        if (lJoints.contains(focusedJoint)) {
            this.focusedJoint = focusedJoint;
        } else {
            // an old joint, look up the corresponding one
            for (Joint joint : lJoints) {
                if (joint.getParentElement().equals(focusedJoint.getParentElement()) && joint.getParentSegment().equals(
                        focusedJoint.getParentSegment())) {
                    this.focusedJoint = joint;
                    break;
                }
            }
        }
        focusedElement = null;
    }

    /**
     * Returns the currently focused (framed) joint.
     *
     * @return the currently focused joint
     */
    @Override
    public Joint getFocusedJoint()
    {
        if (focusedElement == null) {
            return focusedJoint;
        } else {
            return null;
        }
    }

    /**
     * Sets the edit mode.
     *
     * @param editMode the requested state of the edit mode
     */
    @Override
    public void setEditMode(boolean editMode)
    {
        this.editMode = editMode;
    }

    /**
     * Returns the Stroke instance used to draw the connecting lines (paths) after the Goto
     * symbol
     *
     * @return the Stroke instance used to draw the connecting lines after the Goto symbol
     */
    @Override
    public BasicStroke getGotoStroke()
    {
        return gotoStroke;
    }

    /**
     * Returns the Stroke instance used to draw the comments'
     * connecting lines (paths)
     *
     * @return the Stroke instance used to draw the comments' connecting lines
     */
    @Override
    public BasicStroke getCommentStroke()
    {
        return commentStroke;
    }

}
