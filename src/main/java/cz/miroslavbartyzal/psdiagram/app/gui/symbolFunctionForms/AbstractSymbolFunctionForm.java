package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.global.RegexFunctions;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.AbstractFilter;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentListener;
import javax.swing.event.UndoableEditEvent;
import javax.swing.event.UndoableEditListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;

/**
 * This abstract class represents a generic form for editing the symbol
 * function.<br />
 * It provides some of its basic, generic methods, valid for all the
 * forms that build on it.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public abstract class AbstractSymbolFunctionForm extends javax.swing.JPanel implements
        DocumentListener
{

    private FlowchartEditManager flowchartEditManager;
    private final LayoutElement element;
    private boolean changingAsOneEdit = false;
    private boolean changeEventWaiting = false; // a change came while changingAsOneEdit
    private boolean hasCommandsToSet = true; // indicates whether this form has text fields that affect the symbol function - used when dispatching the symbol text while the function tab is selected

    AbstractSymbolFunctionForm(LayoutElement element, FlowchartEditManager flowchartEditManager)
    {
        this.element = element;
        this.flowchartEditManager = flowchartEditManager;
    }

    abstract void addDocumentListeners();

    abstract void generateValues();

    public abstract JTextField getJTextFieldToDispatchKeyEventsAt();

    /*
     * FlowchartEditManager getFlowchartEditManager() {
     * return flowchartEditManager;
     * }
     */
    LayoutElement getElement()
    {
        return element;
    }

    void fireChangeEventToEditManager()
    {
        if (changingAsOneEdit) {
            changeEventWaiting = true;
            return;
        }
        flowchartEditManager.actionPerformed(new ActionEvent(this, this.hashCode(),
                "edit/defaultsChanged"));
    }

    /**
     * Runs a change of several fields as one edit of the function, so that it is one undo step. The focus then goes
     * to the canvas, where the undo shortcut takes back the whole change (in a field it undoes only that field).
     *
     * @param change the change of the fields
     */
    void changeAsOneEdit(Runnable change)
    {
        changingAsOneEdit = true;
        try {
            change.run();
        } finally {
            changingAsOneEdit = false;
            if (changeEventWaiting) {
                changeEventWaiting = false;
                fireChangeEventToEditManager();
            }
        }
        flowchartEditManager.focusCanvas();
    }

    void trimSize()
    {
        this.setPreferredSize(this.getLayout().minimumLayoutSize(this));
        this.repaint();
    }

    /**
     * Before returning the preferred size of the form from the parent class,
     * it adjusts its size so that it really is optimal (there was a problem with
     * the changing number of text lines of the radio buttons).
     *
     * @return the preferred size of the form
     */
    @Override
    public Dimension getPreferredSize()
    {
        trimSize(); // when the for radio buttons became multi-line, the size didn't update, this solves it..
        return super.getPreferredSize();
    }

    FlowchartEditManager getFlowchartEditManager()
    {
        return flowchartEditManager;
    }

    void setFlowchartEditManager(FlowchartEditManager flowchartEditManager)
    {
        this.flowchartEditManager = flowchartEditManager;
    }

    /**
     * Returns true when the form has text fields with the settings of the symbol function.
     * This is usually used for editing the symbol text
     * right from the focused flowchart canvas.
     *
     * @return true when the form has text fields with the settings of the symbol function
     */
    public boolean hasCommandsToSet()
    {
        return hasCommandsToSet;
    }

    void setHasCommandsToSet(boolean hasCommandsToSet)
    {
        this.hasCommandsToSet = hasCommandsToSet;
    }

    public static void enhanceWithUndoRedoCapability(final JTextComponent textcomp)
    {
        final UndoManager undo = new UndoManager();
        undo.setLimit(1000);
        // Listen for undo and redo events
        textcomp.getDocument().addUndoableEditListener(new UndoableEditListener()
        {
            @Override
            public void undoableEditHappened(UndoableEditEvent evt)
            {
                undo.addEdit(evt.getEdit());
            }
        });
        // Create an undo action and add it to the text component
        textcomp.getActionMap().put("Undo",
                new AbstractAction("Undo")
                {
                    @Override
                    public void actionPerformed(ActionEvent evt)
                    {
                        try {
                            if (undo.canUndo()) {
                                undo.undo();
                                DocumentFilter documentFilter = ((AbstractDocument) textcomp.getDocument()).getDocumentFilter();
                                if (documentFilter != null && documentFilter instanceof AbstractFilter) {
                                    ((AbstractFilter) documentFilter).parseInputAndUpdateGUI();
                                }
                            }
                        } catch (CannotUndoException e) {
                        }
                    }
                });
        // Bind the undo action to ctl-Z
        textcomp.getInputMap().put(KeyStroke.getKeyStroke("control Z"), "Undo");
        // Create a redo action and add it to the text component
        textcomp.getActionMap().put("Redo",
                new AbstractAction("Redo")
                {
                    @Override
                    public void actionPerformed(ActionEvent evt)
                    {
                        try {
                            if (undo.canRedo()) {
                                undo.redo();
                                DocumentFilter documentFilter = ((AbstractDocument) textcomp.getDocument()).getDocumentFilter();
                                if (documentFilter != null && documentFilter instanceof AbstractFilter) {
                                    ((AbstractFilter) documentFilter).parseInputAndUpdateGUI();
                                }
                            }
                        } catch (CannotRedoException e) {
                        }
                    }
                });
        // Bind the redo action to ctl-Y
        textcomp.getInputMap().put(KeyStroke.getKeyStroke("control Y"), "Redo");
    }

    /**
     *
     * @param command a || b
     * @return a | b
     */
    public static String convertToPSDDisplayCommands(String command)
    {
        if (command == null) {
            return command;
        }

        // ignore everything inside quotes
        String[] commandWithoutQ = RegexFunctions.splitString(command, "\"([^\"\\\\]|\\\\.)*\"?");
        for (int i = 0; i < commandWithoutQ.length; i += 2) {
            commandWithoutQ[i] = commandWithoutQ[i].replace("!=", "≠").replace("!", "¬").replace(
                    ">=", "≥").replace("<=", "≤");
        }

        String cmnd = "";
        for (String commandPart : commandWithoutQ) {
            cmnd += commandPart;
        }

        return cmnd;
    }

}
