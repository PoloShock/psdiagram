/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers.undoableEdits;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditUndoManager;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

/**
 * <p>
 * This class represents a universal Undo/Redo action. It needs less memory
 * than the other implementations (the AddSymbolEdit and
 * PasteSymbolEdit classes), it is less complicated, and it is universal. There is also no
 * desynchronization (because of Java's getByValue), which threatened the previous
 * implementations.</p>
 *
 * <p>
 * It is universal because the XML form of the flowchart is captured before
 * and after the change. These two XML records are then
 * compared, the differences are found and stored in memory. This way
 * the memory use is very low too, because the whole XML
 * export isn't stored.<br />
 * The XML export is also natively stripped of all unnecessary information. It doesn't
 * store the positions of the symbols, connecting lines (paths) and so on, only the logical
 * structure of the flowchart.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class UniversalEdit extends AbstractUndoableEdit
{

    private int firstIndex;
    private byte[] undoChange;
    private byte[] redoChange;
    private final FlowchartEditManager flowchartEditManager;
    private final FlowchartEditUndoManager flowchartEditUndoManager;
    private int[] beforeFocusedPath;
    private boolean beforeIsJoint;
    private int[] afterFocusedPath;
    private boolean afterIsJoint;
    private String presentationName;

    /**
     * Creates a universal Undo/Redo action.
     *
     * @param flowchartEditManager the FlowchartEditManager instance that manages the
     * edit mode of the application
     * @param flowchartEditUndoManager the FlowchartEditUndoManager instance that manages
     * undo/redo actions such as this one
     * @param before the previous XML form of the flowchart
     * @param after the current XML form of the flowchart (after the change)
     * @param beforeFocusedPath the path to the previously focused symbol (see the
     * getPathFromMainSegment() method in LayoutElement)
     * @param beforeIsJoint true if a joint is focused
     * @param afterFocusedPath the path to the currently focused symbol (after the change)
     * @param afterIsJoint true if a joint is currently focused (after the change)
     * @param presentationName the name under which this Undo/Redo action should be
     * presented - e.g. in the tooltip of the Undo/Redo buttons
     */
    public UniversalEdit(FlowchartEditManager flowchartEditManager,
            FlowchartEditUndoManager flowchartEditUndoManager, ByteArrayOutputStream before,
            ByteArrayOutputStream after, int[] beforeFocusedPath, boolean beforeIsJoint,
            int[] afterFocusedPath, boolean afterIsJoint, String presentationName)
    {
        this.flowchartEditManager = flowchartEditManager;
        this.flowchartEditUndoManager = flowchartEditUndoManager;
        this.beforeFocusedPath = beforeFocusedPath;
        this.beforeIsJoint = beforeIsJoint;
        this.afterFocusedPath = afterFocusedPath;
        this.afterIsJoint = afterIsJoint;
        this.presentationName = presentationName;

        byte[] smallerArr;
        byte[] largerArr;
        if (before.size() < after.size()) {
            smallerArr = before.toByteArray();
            largerArr = after.toByteArray();
        } else {
            smallerArr = after.toByteArray();
            largerArr = before.toByteArray();
        }

        for (int i = 0; i < smallerArr.length; i++) {
            if (smallerArr[i] != largerArr[i]) {
                firstIndex = i;
                break;
            }
        }
        int remainLength = smallerArr.length - firstIndex; // including the currently focused one
        for (int i = 1; i <= remainLength; i++) {
            if (smallerArr[smallerArr.length - i] != largerArr[largerArr.length - i] || i == remainLength) { // neither a duplicate nor a method call is wanted..
                if (i == remainLength && smallerArr[smallerArr.length - i] == largerArr[largerArr.length - i]) {
                    i++;
                }
                int largerLastIndex = largerArr.length - i;
                int smallerLastIndex = smallerArr.length - i;

                byte[] largerChange = new byte[largerLastIndex - firstIndex + 1];
                for (int j = firstIndex; j <= largerLastIndex; j++) {
                    largerChange[j - firstIndex] = largerArr[j];
                }
                byte[] smallerChange = new byte[smallerLastIndex - firstIndex + 1];
                for (int j = firstIndex; j <= smallerLastIndex; j++) {
                    smallerChange[j - firstIndex] = smallerArr[j];
                }

                if (before.size() < after.size()) {
                    undoChange = smallerChange;
                    redoChange = largerChange;
                } else {
                    undoChange = largerChange;
                    redoChange = smallerChange;
                }

//                System.out.println(before);
//                System.out.println(after);
//                System.out.println(new String(undoChange));
//                System.out.println(new String(redoChange));
                break;
            }
        }

    }

    /**
     * Performs the Redo action.
     */
    @Override
    public synchronized void redo() throws CannotRedoException
    {
        super.redo();

        Flowchart<LayoutSegment, LayoutElement> futureFlowchart = getFutureFlowchart(undoChange,
                redoChange);
        if (futureFlowchart != null) {
            flowchartEditManager.getLayout().setFlowchart(futureFlowchart);
            setFocused(afterFocusedPath, afterIsJoint);

            flowchartEditManager.resetVariables();
            flowchartEditManager.loadMarkedSymbolText();
            flowchartEditManager.repaintJPanelDiagram();
        }
    }

    /**
     * Performs the Undo action.
     */
    @Override
    public synchronized void undo() throws CannotUndoException
    {
        super.undo();

        Flowchart<LayoutSegment, LayoutElement> futureFlowchart = getFutureFlowchart(redoChange,
                undoChange);
        if (futureFlowchart != null) {
            flowchartEditManager.getLayout().setFlowchart(futureFlowchart);
            setFocused(beforeFocusedPath, beforeIsJoint);

            flowchartEditManager.resetVariables();
            flowchartEditManager.loadMarkedSymbolText();
            flowchartEditManager.repaintJPanelDiagram();
        }
    }

    public synchronized ByteArrayOutputStream getUndoFlowchart()
    {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] undoFlowchart = getFutureFlowchartAsArray(redoChange, undoChange);
        baos.write(undoFlowchart, 0, undoFlowchart.length);
        return baos;
    }

    /**
     * Returns the presentation name of this universal Undo/Redo action.
     * <p/>
     * @return the presentation name of this Undo/Redo action
     */
    @Override
    public String getPresentationName()
    {
        return presentationName;
    }

    private Flowchart<LayoutSegment, LayoutElement> getFutureFlowchart(byte[] currentChange,
            byte[] futureChange)
    {
        Flowchart<LayoutSegment, LayoutElement> futureFlowchart = null;
        try {
            ByteArrayInputStream bais = new ByteArrayInputStream(getFutureFlowchartAsArray(
                    currentChange, futureChange));
            futureFlowchart = GlobalFunctions.unsafeCast(
                    MainWindow.unmarshal(bais));
        } catch (JAXBException | IndexOutOfBoundsException ex) {
            MyExceptionHandler.handle(ex);
            flowchartEditManager.resetUndoManager();
        }
        return futureFlowchart;
    }

    private byte[] getFutureFlowchartAsArray(byte[] currentChange, byte[] futureChange)
    {
        ByteArrayOutputStream baos = flowchartEditUndoManager.getLastSeenFlowchart();
        byte[] curFl = baos.toByteArray();
        byte[] futureFl = new byte[curFl.length - currentChange.length + futureChange.length];

        System.arraycopy(curFl, 0, futureFl, 0, firstIndex);
        System.arraycopy(futureChange, 0, futureFl, firstIndex, futureChange.length);
        System.arraycopy(curFl, firstIndex + currentChange.length, futureFl,
                firstIndex + futureChange.length,
                futureFl.length - firstIndex - futureChange.length);

//            System.out.println();
//            System.out.println(new String(curFl));
//            System.out.println(new String(futureFl));
//
//            System.out.println();
//            System.out.println();
//            System.out.println(new String(undoChange));
//            System.out.println(new String(redoChange));
//            System.out.println();
        return futureFl;
    }

    private void setFocused(int[] focusedPath, boolean focusedIsJoint)
    {
        LayoutSegment segment = flowchartEditManager.getLayout().getFlowchart().getMainSegment();
        LayoutElement element = segment.getElement(focusedPath[0]);

        int i = 1;
        while (i < focusedPath.length) {
            segment = element.getInnerSegment(focusedPath[i]);
            if (i + 1 < focusedPath.length) {
                element = segment.getElement(focusedPath[i + 1]);
            }
            i += 2;
        }

        if (focusedIsJoint) {
            Joint joint = new Joint(element, segment);
            flowchartEditManager.getLayout().setFocusedJoint(joint);
        } else {
            flowchartEditManager.getLayout().setFocusedElement(element);
        }
    }

    public FlowchartEditManager getFlowchartEditManager()
    {
        return flowchartEditManager;
    }

    public int[] getBeforeFocusedPath()
    {
        return beforeFocusedPath;
    }

    public boolean isBeforeIsJoint()
    {
        return beforeIsJoint;
    }

}
