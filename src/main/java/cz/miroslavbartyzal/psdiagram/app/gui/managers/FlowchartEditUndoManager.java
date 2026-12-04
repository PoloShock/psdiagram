/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.undoableEdits.UniversalEdit;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;

/**
 * This class is the top manager of the Undo/Redo functionality of the application.<br />
 * The class also automatically takes care of setting the undo/redo buttons in the application,
 * namely their enabled state and tooltip texts.<br />
 * The maximum number of undo/redo actions is 1000.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FlowchartEditUndoManager extends UndoManager
{

    private final JMenuItem jMenuItemUndo;
    private final JMenuItem jMenuItemRedo;
    private final JButton jButtonToolUndo;
    private final JButton jButtonToolRedo;
    private int[] beforeFocusedPath;
    private boolean beforeIsJoint;
    private ByteArrayOutputStream lastSeenFlowchart;

    /**
     * Constructor that makes the basic connection with the key elements of the user
     * interface.
     *
     * @param jMenuItemUndo the item for the undo action in the application menu
     * @param jMenuItemRedo the item for the redo action in the application menu
     * @param jButtonToolUndo the button for the undo action on the main toolbar of the application
     * @param jButtonToolRedo the button for the redo action on the main toolbar of the application
     */
    public FlowchartEditUndoManager(JMenuItem jMenuItemUndo, JMenuItem jMenuItemRedo,
            JButton jButtonToolUndo, JButton jButtonToolRedo)
    {
        this.jMenuItemUndo = jMenuItemUndo;
        this.jMenuItemRedo = jMenuItemRedo;
        this.jButtonToolUndo = jButtonToolUndo;
        this.jButtonToolRedo = jButtonToolRedo;

        super.setLimit(1000);
    }

    protected void init(Layout layout)
    {
        beforeFocusedPath = getFocusedPath(layout);
        beforeIsJoint = layout.getFocusedJoint() != null;
        lastSeenFlowchart = new ByteArrayOutputStream();
        try {
            MainWindow.marshal(layout.getFlowchart(), lastSeenFlowchart, false);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    protected void addEdit(Layout layout, FlowchartEditManager flowchartEditManager,
            String presentationName)
    {
        if (lastSeenFlowchart != null) {
            ByteArrayOutputStream currentFlowchart = new ByteArrayOutputStream();
            try {
                MainWindow.marshal(layout.getFlowchart(), currentFlowchart, false);
            } catch (JAXBException ex) {
                MyExceptionHandler.handle(ex);
            }
            if (!Arrays.equals(lastSeenFlowchart.toByteArray(), currentFlowchart.toByteArray())) {
                int[] currentFocusedPath = getFocusedPath(layout);
                boolean currentIsJoint = layout.getFocusedJoint() != null;

                addEdit(new UniversalEdit(flowchartEditManager, this, lastSeenFlowchart,
                        currentFlowchart, beforeFocusedPath, beforeIsJoint, currentFocusedPath,
                        currentIsJoint, presentationName));

                beforeFocusedPath = currentFocusedPath;
                beforeIsJoint = currentIsJoint;
                lastSeenFlowchart = currentFlowchart;
            }
        } else {
            discardAllEdits();
        }
    }

    private void replaceLastEdit(FlowchartEditManager flowchartEditManager)
    {
        if (!super.canUndo() || super.canRedo()) {
            /*
             * - The last edit can't be replaced when it doesn't exist.
             * - The last edit isn't replaced if redo were then possible, because
             * all the redo actions following this undo action would have to be adjusted in a similar way.
             * Otherwise the redos would be out of sync and couldn't be used.
             * Another option would be to keep this edit in case a symbol is added right away,
             * which would in fact cancel all the redo actions, or to adjust the undo action right away and cancel all the
             * redo actions immediately.
             */
            return;
        }
        Layout layout = flowchartEditManager.getLayout();

        UniversalEdit uedit = (UniversalEdit) super.editToBeUndone();
        ByteArrayOutputStream undoFlowchart = uedit.getUndoFlowchart();
        if (undoFlowchart.size() > 0) {
            ByteArrayOutputStream currentFlowchart = new ByteArrayOutputStream();
            try {
                MainWindow.marshal(layout.getFlowchart(), currentFlowchart, false);
            } catch (JAXBException ex) {
                MyExceptionHandler.handle(ex);
            }
            if (!Arrays.equals(undoFlowchart.toByteArray(), currentFlowchart.toByteArray())) {
                int[] undoFocusedPath = uedit.getBeforeFocusedPath();
                boolean undoIsJoint = uedit.isBeforeIsJoint();

                UniversalEdit ueditNew = new UniversalEdit(flowchartEditManager, this, undoFlowchart,
                        currentFlowchart, undoFocusedPath, undoIsJoint, beforeFocusedPath,
                        beforeIsJoint, uedit.getPresentationName());
                super.edits.set(super.edits.indexOf(uedit), ueditNew);
                lastSeenFlowchart = currentFlowchart;
            }
        }
    }

    /**
     * Sets the undo/redo buttons to values that match the state of this
     * class.
     */
    public synchronized void setButtons()
    {
        if (super.canUndo()) {
            String tooltip = super.editToBeUndone().getPresentationName();
            jMenuItemUndo.setEnabled(true);
            jMenuItemUndo.setToolTipText("<html>Zpět " + tooltip + "<br />(Ctrl + Z)</html>");
            jButtonToolUndo.setEnabled(true);
            jButtonToolUndo.setToolTipText("<html>Zpět " + tooltip + "<br />(Ctrl + Z)</html>");

        } else {
            jMenuItemUndo.setEnabled(false);
            jMenuItemUndo.setToolTipText("<html>Zpět<br />(Ctrl + Z)</html>");
            jButtonToolUndo.setEnabled(false);
            jButtonToolUndo.setToolTipText("<html>Zpět<br />(Ctrl + Z)</html>");
        }
        if (super.canRedo()) {
            String tooltip = super.editToBeRedone().getPresentationName();
            jMenuItemRedo.setEnabled(true);
            jMenuItemRedo.setToolTipText("<html>Znovu " + tooltip + "<br />(Ctrl + Y)</html>");
            jButtonToolRedo.setEnabled(true);
            jButtonToolRedo.setToolTipText("<html>Znovu " + tooltip + "<br />(Ctrl + Y)</html>");
        } else {
            jMenuItemRedo.setEnabled(false);
            jMenuItemRedo.setToolTipText("<html>Znovu<br />(Ctrl + Y)</html>");
            jButtonToolRedo.setEnabled(false);
            jButtonToolRedo.setToolTipText("<html>Znovu<br />(Ctrl + Y)</html>");
        }
    }

    private int[] getFocusedPath(Layout layout)
    {
        if (layout.getFocusedElement() != null) {
            return layout.getFocusedElement().getPathFromMainSegment();
        } else if (layout.getFocusedJoint().getParentElement().getInnerSegmentsCount() == 0) {
            return layout.getFocusedJoint().getParentElement().getPathFromMainSegment();
        } else {
            return layout.getFocusedJoint().getParentSegment().getPathFromMainSegment();
        }
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     * <p>
     * @param ue
     * @return
     */
    @Override
    public synchronized boolean addEdit(UndoableEdit ue)
    {
        boolean ret = super.addEdit(ue);
        setButtons();
        return ret;

    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     */
    @Override
    public synchronized void discardAllEdits()
    {
        super.discardAllEdits();
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     */
    @Override
    public synchronized void end()
    {
        super.end();
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     */
    @Override
    public synchronized void redo() throws CannotRedoException
    {
        if (super.canRedo()) {
            UniversalEdit UEdit = (UniversalEdit) super.editToBeRedone();
            super.redo();
            init(UEdit.getFlowchartEditManager().getLayout());
        }
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     * <p>
     * @param ue
     */
    @Override
    protected void redoTo(UndoableEdit ue) throws CannotRedoException
    {
        if (super.canRedo()) {
            super.redoTo(ue);
            init(((UniversalEdit) ue).getFlowchartEditManager().getLayout());
        }
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     * <p>
     * @param i
     * @param i1
     */
    @Override
    protected void trimEdits(int i, int i1)
    {
        super.trimEdits(i, i1);
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     */
    @Override
    public synchronized void undo() throws CannotUndoException
    {
        if (super.canUndo()) {
            UniversalEdit UEdit = (UniversalEdit) super.editToBeUndone();
            replaceLastEdit(UEdit.getFlowchartEditManager()); // preserve any changes that were not persisted yet in order to be possible to get back to that state later
            super.undo();
            init(UEdit.getFlowchartEditManager().getLayout());
        }
        setButtons();
    }

    /**
     * Calls the parent method, and also sets the matching state of the buttons
     * for the undo/redo action in the user interface.
     * <p>
     * @param ue
     */
    @Override
    protected void undoTo(UndoableEdit ue) throws CannotUndoException
    {
        if (super.canUndo()) {
            super.undoTo(ue);
            init(((UniversalEdit) ue).getFlowchartEditManager().getLayout());
        }
        setButtons();
    }

    public ByteArrayOutputStream getLastSeenFlowchart()
    {
        return lastSeenFlowchart;
    }

}
