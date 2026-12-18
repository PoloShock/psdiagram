package cz.miroslavbartyzal.psdiagram.app.gui.managers;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Decision;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.AbstractSymbolFunctionForm;
import jakarta.xml.bind.JAXBException;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.*;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;

/**
 * <p>
 * This class is the top manager of the edit mode of the application. It is also
 * the listener of the events coming from the user interface, so it takes care of
 * passing the commands on to the layout of the flowchart.</p>
 * <p>
 * The class also works closely with the FlowchartEditUndoManager class. Some
 * events are passed to the class for Undo/Redo processing deliberately late, for
 * more comfortable editing. Specifically, this is the editing of the text of a
 * symbol/segment, where recording the changes character by character isn't suitable, but
 * only after the edit is done.<p/>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FlowchartEditManager implements ActionListener, MouseListener,
        MouseMotionListener, DocumentListener, KeyListener, FocusListener
{

    // TODO pridat do nastaveni skalu barev cest pri animaci - nejmene 3
    // TODO pridat do nastaveni reset do defaultniho nastaveni
    private final Layout layout;
    private final MainWindow mainWindow;
    private JPopupMenu symbolPopup;
    private JMenuItem jSymbolPopupDelete;
    private JMenuItem jSymbolPopupCut;
    private JMenuItem jSymbolPopupCopy;
    private JMenuItem jSymbolPopupPaste;
    private final JCheckBox jCheckBoxDefaultText;
    private final JComboBox<String> jComboBoxSegment;
    private final JTextField jTextFieldTextSegment;
    private final JTextArea jTextAreaTextSymbol;
    private final FlowchartEditUndoManager flowchartEditUndoManager;
    private final FlowchartCommentSymbolManager commentsManager;
    private final FlowchartSymbolDragManager symbolDragManager;
    private LinkedHashMap<ByteArrayOutputStream, Boolean> elementsToPaste;
    private LayoutElement lastMarkedElement = null; // identifies the last element for which editing of the segment descriptions etc. was shown - so that the index of the combobox doesn't go back when it shouldn't etc.
    private boolean puttingText = false; // signals to the DocumentListener that the application is inserting text right now
    private boolean segmentTextBuffered = false; // for buffering the edit field of the segment text and recording it in the undomanager
    private boolean symbolTextBuffered = false; // for buffering the edit field of the symbol text and recording it in the undomanager
    private boolean defaultTextBeingEdited = false;
    private List<String> shownTexts = new ArrayList<>(); // the texts of the displayed symbol as they were drawn last, tells whether a change of its function changed them

    /**
     * Constructor that makes the basic connection with the key elements of the user
     * interface.
     *
     * @param layout the layout of the flowchart
     * @param mainWindow the main window of the application
     * @param canvasPanel
     * @param flowchartEditUndoManager the manager of the undo/redo function
     * @param jCheckBoxDefaultText the checkbox for switching between the
     * default/custom text of the symbol
     * @param jComboBoxSegment the combobox for choosing the branch of the symbol whose text is edited
     * @param jTextFieldTextSegment the text field of the segment text
     * @param jTextAreaTextSymbol the text area of the symbol text
     */
    public FlowchartEditManager(Layout layout, MainWindow mainWindow, JPanel canvasPanel,
            FlowchartEditUndoManager flowchartEditUndoManager, JCheckBox jCheckBoxDefaultText,
            JComboBox<String> jComboBoxSegment, JTextField jTextFieldTextSegment,
            JTextArea jTextAreaTextSymbol)
    {
        this.layout = layout;
        this.mainWindow = mainWindow;
        this.flowchartEditUndoManager = flowchartEditUndoManager;
        this.jCheckBoxDefaultText = jCheckBoxDefaultText;
        this.jComboBoxSegment = jComboBoxSegment;
        this.jTextFieldTextSegment = jTextFieldTextSegment;
        this.jTextAreaTextSymbol = jTextAreaTextSymbol;

        commentsManager = new FlowchartCommentSymbolManager(layout);
        symbolDragManager = new FlowchartSymbolDragManager(layout, canvasPanel);
        loadMarkedSymbol(false);
        flowchartEditUndoManager.init(layout);
    }

//    /**
//     * Returns the currently focused bend point of the comment's connecting line (path). If none is
//     * focused, it returns null.
//     *
//     * @return the currently focused bend point of the comment's connecting line (path). If none is
//     * focused, it returns null.
//     */
//    public Ellipse2D getCommentBendPoint()
//    {
//        return commentsManager.getCommentBendPoint();
//    }
    /**
     * Deletes all the records of the UndoManager.
     */
    public void resetUndoManager()
    {
        flowchartEditUndoManager.discardAllEdits();
        flowchartEditUndoManager.init(layout);
    }

    public void undo()
    {
        doPendingUndoRedos(true);
        flowchartEditUndoManager.undo();
    }

    public void redo()
    {
        doPendingUndoRedos(true);
        flowchartEditUndoManager.redo();
    }

    /**
     * Resets all the variables of this class to their default values.
     */
    public void resetVariables()
    {
        resetVariables(true);
    }

    private void resetVariables(boolean resetCommentsManager)
    {
        if (resetCommentsManager) {
            commentsManager.resetVariables();
        }
        defaultTextBeingEdited = false;
    }

    public void paint(Graphics2D grphcs2D)
    {
        commentsManager.paint(grphcs2D);
        symbolDragManager.paint(grphcs2D);
    }

    /**
     * Repaints the canvas and with it the flowchart.
     */
    public void repaintJPanelDiagram()
    {
        mainWindow.repaintJPanelDiagram();
    }

    /**
     * Moves the focus to the canvas.
     */
    public void focusCanvas()
    {
        mainWindow.setJPanelDiagramFocus();
    }

    /**
     * Returns the layout currently used to draw the flowchart.
     *
     * @return the currently used layout of the flowchart
     */
    public Layout getLayout()
    {
        return layout;
    }

    /**
     * Loads the text of the currently focused symbol, and of its segments if any, into
     * the corresponding text fields.
     */
    public void loadMarkedSymbolText()
    {
        puttingText = true;
        loadMarkedSymbol(false);
        puttingText = false;
    }

    /**
     * Stores the popup dialog with the options for editing a symbol.
     *
     * @param symbolPopup the popup dialog with the options for editing a symbol
     */
    public void setSymbolPopup(JPopupMenu symbolPopup)
    {
        this.symbolPopup = symbolPopup;
        for (MenuElement menuElement : symbolPopup.getSubElements()) {
            if (menuElement instanceof JMenuItem) {
                JMenuItem jMenuItem = (JMenuItem) menuElement;
                switch (jMenuItem.getActionCommand()) {
                    case "edit/delete":
                        jSymbolPopupDelete = jMenuItem;
                        break;
                    case "edit/cut":
                        jSymbolPopupCut = jMenuItem;
                        break;
                    case "edit/copy":
                        jSymbolPopupCopy = jMenuItem;
                        break;
                    case "edit/paste":
                        jSymbolPopupPaste = jMenuItem;
                        break;
                    default:
                        this.symbolPopup.remove(jMenuItem);
                        break;
                }
                jMenuItem.setActionCommand(jMenuItem.getActionCommand() + "/popup");
            }
        }

        // remove a possible first/last separator
        for (Component c : this.symbolPopup.getComponents()) {
            if (c instanceof JSeparator) {
                this.symbolPopup.remove(c);
            } else {
                break;
            }
        }
        Component[] cps = this.symbolPopup.getComponents();
        for (int i = cps.length - 1; i > 0; i--) {
            if (cps[i] instanceof JSeparator) {
                this.symbolPopup.remove(cps[i]);
            } else {
                break;
            }
        }

        this.symbolPopup.addPopupMenuListener(new PopupMenuListener()
        {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e)
            {
                updateEditMenuEnablers();
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e)
            {
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e)
            {
            }
        });
    }

    /**
     * Processes all the operations waiting to be written to the UndoManager.
     */
    private void doPendingUndoRedos(boolean resetCommentsManager)
    {
        if (segmentTextBuffered) {
            segmentTextBuffered = false;
            flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.branchText"));
        } else if (symbolTextBuffered) {
            symbolTextBuffered = false;
            flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.symbolText"));
        }

        if (commentsManager.isCommentOrJointBeingDragged() || symbolDragManager.isAbleToDrag() || symbolDragManager.isCreatingSymbol()) {
            if (commentsManager.isCommentOrJointBeingDragged()) {
                layout.prepareFlowchart(); // in case a point or comment is placed outside the canvas, or was and was moved into the canvas
                flowchartEditUndoManager.addEdit(layout, this, commentsManager.getCommentAction());
            } else if (symbolDragManager.isAbleToDrag()) {
                if (symbolDragManager.mouseReleased()) {
                    flowchartEditUndoManager.addEdit(layout, this, symbolDragManager.getDragAction());
                    puttingText = true;
                    loadMarkedSymbol(false);
                    puttingText = false;
                }
            } else if (symbolDragManager.isCreatingSymbol()) {
                symbolDragManager.cancelCreationProcess();
            }
            repaintJPanelDiagram();
        }

        resetVariables(resetCommentsManager);

    }

    public void cancelDragCreationProcess()
    {
        if (symbolDragManager.isCreatingSymbol()) {
            symbolDragManager.cancelCreationProcess();
            repaintJPanelDiagram();
        }
    }

    public void refreshSymbolTextsDueToChangeOfFunctionFiltersState()
    {
        // regenerate values so for example the '=' translates to '==' corectly in default texts
        for (LayoutSegment segment : layout.getFlowchart()) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    boolean setDefaults = defaultsEqualsValues(element);
                    EnumSymbol.getEnumSymbol(element.getSymbol().getClass()).regenerateSymbolValues(
                            element);
                    if (setDefaults) {
                        // defaults were set previously, so set them again
                        element.getSymbol().setValueAndSize(element.getSymbol().getDefaultValue());
                    } else if (jCheckBoxDefaultText.isVisible() && !jCheckBoxDefaultText.isSelected() && defaultsEqualsValues(
                            element)) {
                        // there was a custom value set previously which is now same as the default value -> the checkbox indicating defaults should be changed
                        jCheckBoxDefaultText.removeActionListener(this);
                        jCheckBoxDefaultText.setSelected(true);
                        jCheckBoxDefaultText.addActionListener(this);
                    }
                }
            }
        }
        puttingText = true;
        loadMarkedSymbol(true);
        puttingText = false;
        repaintJPanelDiagram();
    }

    // **********************ActionListener**********************
    /**
     * Receives the events concerning the editing of the flowchart.
     *
     * @param ae the new event
     */
    @Override
    public void actionPerformed(final ActionEvent ae)
    {
        String[] action = ae.getActionCommand().split("/");
        boolean resetCommentsManager = !(action.length == 3 && commentsManager.isCommentBendPointVisible() && action[0].equals(
                "edit") && action[1].equals("delete") && action[2].equals("popup")); // reset the comments manager only when the bend point can't be deleted.. otherwise leave it, so it has the state for deleting the bend available
        doPendingUndoRedos(resetCommentsManager);
        switch (action[0]) {
            case "mode": {
                if (action[1].equals("editMode")) {
                    if (!mainWindow.getEditMode()) {
                        lastMarkedElement = null;
                        loadMarkedSymbol(false);
                    }
                    mainWindow.setEditMode(!mainWindow.getEditMode());
                    repaintJPanelDiagram();
                }
                break;
            }
            case "addSymbol": {
                switch (action[1]) {
                    case "COMMENT": {
                        Symbol symbol = EnumSymbol.valueOf(action[1]).getInstance("");
                        if (layout.getFocusedElement() != null) {
                            symbol.setHasPairSymbol(true);
                        }
                        layout.addNewSymbol(symbol);
                        break;
                    }
                    case "LOOPCONDITIONUP":
                        if (action.length == 3 && action[2].equals("byDnD")) {
                            symbolDragManager.createSymbol(
                                    EnumSymbol.valueOf(action[1]).getInstance(""),
                                    new FlowchartSymbolDragManager.ValidSymbolJointDropListener()
                                    {
                                        @Override
                                        public void validDropPerformed()
                                        {
                                            actionPerformed(new ActionEvent(ae.getSource(),
                                                            ae.getID(),
                                                            ae.getActionCommand().substring(0,
                                                                    ae.getActionCommand().lastIndexOf(
                                                                            "/"))));
                                        }
                                    });
                            return;
                        }
                    case "LOOPCONDITIONDOWN": {
                        if (action.length == 3 && action[2].equals("byDnD")) {
                            symbolDragManager.createSymbol(new LoopEnd(),
                                    new FlowchartSymbolDragManager.ValidSymbolJointDropListener()
                                    {
                                        @Override
                                        public void validDropPerformed()
                                        {
                                            actionPerformed(new ActionEvent(ae.getSource(),
                                                            ae.getID(),
                                                            ae.getActionCommand().substring(0,
                                                                    ae.getActionCommand().lastIndexOf(
                                                                            "/"))));
                                        }
                                    });
                            return;
                        }
                        layout.addNewSymbol(new LoopEnd());
                        layout.addNewSymbol(EnumSymbol.valueOf(action[1]).getInstance(""));
                        break;
                    }
                    case "STARTEND": {
                        Symbol symbol = EnumSymbol.valueOf(action[1]).getInstance(I18n.tr("flowchart.end"));
                        if (action.length == 3 && action[2].equals("byDnD")) {
                            symbolDragManager.createSymbol(symbol,
                                    new FlowchartSymbolDragManager.ValidSymbolJointDropListener()
                                    {
                                        @Override
                                        public void validDropPerformed()
                                        {
                                            actionPerformed(new ActionEvent(ae.getSource(),
                                                            ae.getID(),
                                                            ae.getActionCommand().substring(0,
                                                                    ae.getActionCommand().lastIndexOf(
                                                                            "/"))));
                                        }
                                    });
                            return;
                        }
                        layout.addNewSymbol(symbol);
                        break;
                    }
                    default: {
                        Symbol symbol = EnumSymbol.valueOf(action[1]).getInstance("");
                        if (action.length == 3 && action[2].equals("byDnD")) {
                            symbolDragManager.createSymbol(symbol,
                                    new FlowchartSymbolDragManager.ValidSymbolJointDropListener()
                                    {
                                        @Override
                                        public void validDropPerformed()
                                        {
                                            actionPerformed(new ActionEvent(ae.getSource(),
                                                            ae.getID(),
                                                            ae.getActionCommand().substring(0,
                                                                    ae.getActionCommand().lastIndexOf(
                                                                            "/"))));
                                        }
                                    });
                            return;
                        }

                        int innerOutCount = 0;

                        if (symbol.getInnerOutsCount() == -1) {
                            int max = 50;
                            int min = 0;
                            int def = min + 1;
                            if (symbol.hasElseSegment()) {
                                def++;
                            }
                            String defaultString = String.valueOf(def);
                            do {
                                String str = askForNumber(min, max, defaultString);
                                try {
                                    innerOutCount = Integer.parseInt(str);
                                } catch (NumberFormatException e) {
                                    if (str == null) {
                                        return;
                                    }
                                }
                                defaultString = str;
                            } while (innerOutCount < min || innerOutCount > max);
                            if (symbol.hasElseSegment()) {
                                innerOutCount++;
                            }
                        }

                        layout.addNewSymbol(symbol, innerOutCount);

                        /*
                         * // assign the descriptions to the segments
                         * LayoutElement element = layout.addNewSymbol(symbol,
                         * innerOutCount);
                         * for (int i = 0; i <
                         * symbol.getDefaultSegmentDescriptions().length; i++) {
                         * element.getInnerSegment(i).setDescription(symbol.getDefaultSegmentDescriptions()[i]);
                         * if (i ==
                         * symbol.getDefaultSegmentDescriptions().length - 1) {
                         * layout.prepareFlowchart();
                         * }
                         * }
                         * break;
                         */
                    }
                }

                repaintJPanelDiagram();
                puttingText = true;
                loadMarkedSymbol(false);
                puttingText = false;

                flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.addSymbol"));
                break;
            }
            case "edit": {
                switch (action[1]) {
                    case "delete": {
                        if (commentsManager.isCommentBendPointVisible()) { // if the ball of a bend point of the comment's connecting line (path) is shown
                            if (!commentsManager.isCommentBendPointDeletable()) {
                                break;
                            }

                            commentsManager.deleteCommentBendPoint();
                            resetVariables();
                            layout.prepareFlowchart();
                            repaintJPanelDiagram();

                            flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.deleteBendPoint"));
                        } else {
                            removeFocusedElement();
                            repaintJPanelDiagram();
                            flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.deleteSymbol"));
                        }
                        break;
                    }
                    case "cut":
                    case "copy": {
                        if (commentsManager.isCommentBendPointVisible()) {
                            break;
                        }
                        LayoutElement focusedElement = layout.getFocusedElement();
                        if (focusedElement != null) {
                            elementsToPaste = new LinkedHashMap<>();
                            try {
                                for (LayoutElement element : layout.getMeAndMyDependants(
                                        focusedElement)) {
                                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                                    MainWindow.marshal(element, baos, false);
                                    elementsToPaste.put(baos,
                                            element.getSymbol().hasPairSymbol() && element.getSymbol() instanceof Comment);
                                }
                            } catch (JAXBException ex) {
                                MyExceptionHandler.handle(ex);
                                elementsToPaste = null;
                                break;
                            }
                            if (action[1].equals("cut")) {
                                removeFocusedElement();
                                repaintJPanelDiagram();
                                flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.cutSymbol"));
                            }
                        }
                        break;
                    }
                    case "paste": {
                        if (commentsManager.isCommentBendPointVisible() || elementsToPaste == null) {
                            break;
                        }
                        ArrayList<LayoutElement> elementsToAdd = new ArrayList<>();
                        try {
                            for (ByteArrayOutputStream baos : elementsToPaste.keySet()) {
                                LayoutElement newElement = GlobalFunctions.unsafeCast(
                                        MainWindow.unmarshal(new ByteArrayInputStream(baos.toByteArray())));
                                elementsToAdd.add(newElement);
                            }
                        } catch (JAXBException ex) {
                            MyExceptionHandler.handle(ex);
                            break;
                        }

                        layout.addElements(elementsToAdd);
                        //elementsToMove = null;
                        repaintJPanelDiagram();

                        flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.pasteSymbol"));
                        break;
                    }
                    case "segmentText": {
                        puttingText = true;
                        jTextFieldTextSegment.setText(getMarkedElement().getInnerSegment(
                                jComboBoxSegment.getSelectedIndex()).getDescription());
                        puttingText = false;
                        return;
                    }
                    case "defaultText": {
                        if (jCheckBoxDefaultText.isSelected()) {
                            loadDefaults(getMarkedElement());
                        } else {
                            defaultTextBeingEdited = true;
                            loadCustom(getMarkedElement());
                        }
                        layout.prepareFlowchart();
                        repaintJPanelDiagram();

                        flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.defaultText"));
                        break;
                    }
                    case "defaultsChanged": { // event fired when the default text values of the currently displayed symbol change
                        defaultTextBeingEdited = true;
                        LayoutElement element = getMarkedElement();
                        if (!defaultsEqualsValues(element)
                                && ((jCheckBoxDefaultText.isVisible() && jCheckBoxDefaultText.isSelected())
                                || (!jCheckBoxDefaultText.isVisible() && !jCheckBoxDefaultText.isSelected() && !consistsCustomValues(
                                        element)))) {
                            //load the defaults even if they were just deleted
                            loadDefaults(element);
                        } else if (getTexts(element).equals(shownTexts)) {
                            // the change happened only inside the form for editing the symbol function and didn't show on the canvas
                            break;
                        }
                        layout.prepareFlowchart();
                        repaintJPanelDiagram();

                        flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.symbolFunction"));
                        break;
                    }
                }
                puttingText = true;
                loadMarkedSymbol(false);
                puttingText = false;
                break;
            }
        }
        if (action.length < 2 || !action[1].equals("defaultsChanged")) {
            mainWindow.setJPanelDiagramFocus();
        }
    }

    // **********************MouseListener**********************
    @Override
    public void mouseClicked(MouseEvent me)
    {
    }

    @Override
    public void mouseEntered(MouseEvent me)
    {
    }

    @Override
    public void mouseExited(MouseEvent me)
    {
    }

    /**
     * Unless the control key is pressed, the method searches for any focusable element
     * based on the cursor position. Before that it also calls the
     * doPendingUndoRedos() method.
     *
     * @param me the new event
     */
    @Override
    public void mousePressed(MouseEvent me)
    {
        Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
        doPendingUndoRedos(true);

        if (commentsManager.wasMousePressedEventRelevantForConnector(p)) {
            maybeShowPopup(me);
            return;
        }

        Joint joint = getJointContaining(p);
        if (joint != null) {
            layout.setFocusedJoint(joint);
            puttingText = true;
            loadMarkedSymbol(false);
            puttingText = false;
            repaintJPanelDiagram();
            maybeShowPopup(me);
            return;
        }

        LayoutElement element = getElementContaining(layout.getFlowchart(), p);
        if (element != null) {
            layout.setFocusedElement(element);
            puttingText = true;
            loadMarkedSymbol(false);
            puttingText = false;
            repaintJPanelDiagram();
            if (element.getSymbol() instanceof Comment) {
                commentsManager.mousePressedOnComment(element, p);
            } else {
                updateEditMenuEnablers();
                if (jSymbolPopupCut.isEnabled()) {
                    symbolDragManager.mousePressedOnSymbol(element, p);
                }
            }
            maybeShowPopup(me);
            return;
        }

        if (layout.getBoldPathComment() == null) {
            // no action was performed, so dragGrab can be allowed
            mainWindow.getFlowchartOverlookManager().setStartDragGrab(me);
        }
    }

    /**
     * If a comment was dragged, it makes the layout recalculate the
     * flowchart. It can also (depending on the platform) show the popup dialog
     * for editing the symbol.
     *
     * @param me the new event
     */
    @Override
    public void mouseReleased(MouseEvent me)
    {
        //if (commentBendPoint.getCenterX() > mainWindow.setJPanelDiagramFocus().getWidth() - layout.getFlowchartPadding() || commentBendPoint.getCenterX() < 0 + layout.getFlowchartPadding() || commentBendPoint.getCenterY() > mainWindow.setJPanelDiagramFocus().getHeight() - layout.getFlowchartPadding() || commentBendPoint.getCenterY() < 0 + layout.getFlowchartPadding()) {
        //if (procesComment.getX() + procesComment.getWidth() > mainWindow.setJPanelDiagramFocus().getWidth() - layout.getFlowchartPadding() || procesComment.getX() < 0 + layout.getFlowchartPadding() || procesComment.getY() + procesComment.getHeight() > mainWindow.setJPanelDiagramFocus().getHeight() - layout.getFlowchartPadding() || procesComment.getY() < 0 + layout.getFlowchartPadding()) {

        if (symbolDragManager.isCreatingSymbol()) {
            if (!symbolDragManager.mouseReleased()) {
                // nothing was added, so repaint to make the dragged symbol disappear
                repaintJPanelDiagram();
            }
        }

        if (commentsManager.isCommentOrJointBeingDragged()) {
            layout.prepareFlowchart(); // in case a point or comment is placed outside the canvas, or was and was moved into the canvas
        } else if (symbolDragManager.isAbleToDrag()) {
            if (symbolDragManager.mouseReleased()) {
                flowchartEditUndoManager.addEdit(layout, this, symbolDragManager.getDragAction());
                puttingText = true;
                loadMarkedSymbol(false);
                puttingText = false;
            }
            repaintJPanelDiagram();
        }
        Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
        if (commentsManager.isCommentOrJointBeingDragged()) {
            if (!symbolPopup.isVisible()) {
                commentsManager.analyzeMouseToCommentPathAndBendPoint(p);
            }
            repaintJPanelDiagram();
            flowchartEditUndoManager.addEdit(layout, this, commentsManager.getCommentAction());
        }
        if (commentsManager.isCommentBendPointVisible()) {
            if (commentsManager.wereMouseReleasedCoordsInsideConnector(p)) {
                if (maybeShowPopup(me)) {
                    //commentsManager.wasMousePressedEventRelevantForConnector(p);
                    return;
                }
            }
        } else if ((layout.getFocusedElement() != null && layout.getFocusedElement().getSymbol().contains(
                p)) || (layout.getFocusedJoint() != null && layout.getFocusedJoint().contains(p))) {
            maybeShowPopup(me);
        }
        resetVariables();
    }

    // **********************MouseMotionListener**********************
    /**
     * If the cursor is over a comment, its connecting line (path) or a bend point, it gets
     * moved.
     *
     * @param me the new event
     */
    @Override
    public void mouseDragged(MouseEvent me)
    {
        Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());

        if (commentsManager.isAbleToDrag()) {
            commentsManager.performDrag(p);
            repaintJPanelDiagram();
        } else if (symbolDragManager.isCreatingSymbol()) {
            symbolDragManager.performSymbolCreationDrag(p);
            repaintJPanelDiagram();
        } else if (symbolDragManager.isAbleToDrag()) {
            symbolDragManager.performDrag(p, me.isControlDown());
            repaintJPanelDiagram();
        }
    }

    /**
     * Unless the ctrl key is pressed, it checks whether the cursor
     * is over a bend point of a comment's connecting line (path). In that case the point for editing it
     * is shown.
     *
     * @param me the new event
     */
    @Override
    public void mouseMoved(MouseEvent me)
    {
        Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
        if (!symbolPopup.isVisible()) {
            commentsManager.analyzeMouseToCommentPathAndBendPoint(p);
        }
        repaintJPanelDiagram();
    }

    // **********************DocumentListener**********************
    @Override
    public void changedUpdate(DocumentEvent de)
    {
    }

    /**
     * Unless the text is inserted programmatically, this method sets the currently
     * edited text of the symbol/segment.
     *
     * @param de the new event
     */
    @Override
    public void insertUpdate(DocumentEvent de)
    {
        if (puttingText) {
            return;
        }
        try {
            if (de.getDocument().equals(jTextFieldTextSegment.getDocument())) {
                setSegmentDescription(getMarkedElement().getInnerSegment(
                        jComboBoxSegment.getSelectedIndex()), de.getDocument().getText(0,
                                de.getDocument().getLength()));
            } else {
                setSymbolText(getMarkedElement(), de.getDocument().getText(0,
                        de.getDocument().getLength()));
            }
        } catch (BadLocationException ex) {
        }
    }

    /**
     * Unless the text is inserted programmatically, this method sets the currently
     * edited text of the symbol/segment.
     *
     * @param de the new event
     */
    @Override
    public void removeUpdate(DocumentEvent de)
    {
        if (puttingText) {
            return;
        }
        try {
            if (de.getDocument().equals(jTextFieldTextSegment.getDocument())) {
                setSegmentDescription(getMarkedElement().getInnerSegment(
                        jComboBoxSegment.getSelectedIndex()), de.getDocument().getText(0,
                                de.getDocument().getLength()));
            } else {
                setSymbolText(getMarkedElement(), de.getDocument().getText(0,
                        de.getDocument().getLength()));
            }
        } catch (BadLocationException ex) {
        }
    }

    // **********************KeyListener**********************
    /**
     * Listener of the keys pressed over the canvas. If the
     * back space key is pressed, the event is redirected to the text field for editing the text of the
     * symbol.
     *
     * @param ke the new event
     */
    @Override
    public void keyPressed(KeyEvent ke)
    {
        updateEditMenuEnablers(); // update it so the shortcuts (delete, ctrl+c, ...) are handled correctly
        if (ke.getKeyCode() == KeyEvent.VK_BACK_SPACE) {// || ke.getKeyCode() == KeyEvent.VK_ENTER) {
            dispatchKeyEventToSymbolTextComponent(ke); // pass the KeyEvent to the symbol text editing
        } else if (symbolDragManager.isDragging() && ke.getKeyCode() == KeyEvent.VK_CONTROL) {
            if (symbolDragManager.controlKeyUpdate(true)) {
                repaintJPanelDiagram();
            }
        }
    }

    /**
     * Listener of the keys pressed over the canvas. If the
     * back space key is pressed, the event is redirected to the text field for editing the text of the
     * symbol.
     *
     * @param ke the new event
     */
    @Override
    public void keyReleased(KeyEvent ke)
    {
        if (ke.getKeyCode() == KeyEvent.VK_BACK_SPACE) {// || ke.getKeyCode() == KeyEvent.VK_ENTER) {
            dispatchKeyEventToSymbolTextComponent(ke); // pass the KeyEvent to the symbol text editing
        } else if (symbolDragManager.isDragging() && ke.getKeyCode() == KeyEvent.VK_CONTROL) {
            if (symbolDragManager.controlKeyUpdate(false)) {
                repaintJPanelDiagram();
            }
        }
    }

    /**
     * Listener of the keys pressed over the canvas. Unless Delete or
     * Enter is pressed, the event is redirected to the text field for editing the text of the
     * symbol.
     *
     * @param ke the new event
     */
    @Override
    public void keyTyped(KeyEvent ke)
    {
        if (!ke.isControlDown() && !ke.isAltDown() && (int) ke.getKeyChar() != KeyEvent.VK_DELETE && (int) ke.getKeyChar() != KeyEvent.VK_ENTER) {
            dispatchKeyEventToSymbolTextComponent(ke); // pass the KeyEvent to the symbol text editing
        }
    }

    // **********************FocusListener**********************
    @Override
    public void focusGained(FocusEvent fe)
    {
    }

    /**
     * If some command for saving a change of the symbol/segment text to the
     * UndoManager is waiting, it is executed right now.
     *
     * @param fe the new event
     */
    @Override
    public void focusLost(FocusEvent fe)
    {
        if (fe.getComponent().equals(jTextFieldTextSegment)) {
            if (segmentTextBuffered) {
                segmentTextBuffered = false;
                flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.branchText"));
            }
        } else { // jTextAreaTextSymbol
            if (symbolTextBuffered) {
                symbolTextBuffered = false;
                flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.symbolText"));
            }
        }
    }

    // ***********************************************************
    // **********************PRIVATE METHODS**********************
    // ***********************************************************
    private void dispatchKeyEventToSymbolTextComponent(final KeyEvent ke)
    {
        boolean focusSuccess;
        final JTextComponent textCompToEditIn;
        if (mainWindow.getJTabbedPaneEdit().getSelectedIndex() == 0
                && mainWindow.getJScrollPaneFunctionViewportView() instanceof AbstractSymbolFunctionForm
                && ((AbstractSymbolFunctionForm) mainWindow.getJScrollPaneFunctionViewportView()).hasCommandsToSet()) {
            // symbol function form is selected
            textCompToEditIn = ((AbstractSymbolFunctionForm) mainWindow.getJScrollPaneFunctionViewportView()).getJTextFieldToDispatchKeyEventsAt();
            if (textCompToEditIn == null) {
                return;
            }
            focusSuccess = textCompToEditIn.requestFocusInWindow();
        } else {
            // symbol function form is not selected -> it should be dispatched to custom symbol text editor
            textCompToEditIn = jTextAreaTextSymbol;
            focusSuccess = textCompToEditIn.requestFocusInWindow();
            if (!focusSuccess && mainWindow.getJTabbedPaneEdit().getSelectedIndex() == 1) {
                // focus couldn't be set even with the tab on the right index -> the textComp is probably disabled
                return;
            }
        }

        textCompToEditIn.setCaretPosition(textCompToEditIn.getDocument().getLength());
        if (focusSuccess) {
            SwingUtilities.invokeLater(new Runnable()
            {
                @Override
                public void run()
                {
                    textCompToEditIn.dispatchEvent(ke); // wait for the focus gain
                }
            });
        } else {
            textCompToEditIn.dispatchEvent(ke);
        }
    }

    private void loadMarkedSymbol(boolean forced)
    {
        LayoutElement markedElement = getMarkedElement();
        if (!markedElement.equals(lastMarkedElement)) {
            defaultTextBeingEdited = false; // a new symbol is loading, so the user isn't editing the default texts any more
        }
        loadMarkedSymbolText(markedElement);
        loadMarkedSymbolFunction(markedElement, forced);
        lastMarkedElement = markedElement;
        shownTexts = getTexts(markedElement);
    }

    /**
     * @return the texts of the symbol shown on the canvas: its own one and the descriptions of its segments
     */
    private static List<String> getTexts(LayoutElement element)
    {
        List<String> texts = new ArrayList<>();
        texts.add(element.getSymbol().getValue());
        for (int i = 0; i < element.getInnerSegmentsCount(); i++) {
            LayoutSegment segment = element.getInnerSegment(i);
            texts.add(segment == null ? null : segment.getDescription());
        }
        return texts;
    }

    private LayoutElement getMarkedElement()
    {
        LayoutElement element = layout.getFocusedElement();
        if (element == null) {
            element = layout.getFocusedJoint().getParentElement();
        }
        return element;
    }

    private void loadDefaults(LayoutElement element)
    {
        element.getSymbol().setValueAndSize(element.getSymbol().getDefaultValue());
        if (element.getSymbol().getInnerOutsCount() == -1) {
            for (int i = element.getSymbol().getDefaultSegmentDescriptions().length; i < element.getInnerSegments().size(); i++) {
                //for(LayoutSegment segment: element.getInnerSegments()) {
                element.getInnerSegment(i).setDescription(
                        element.getInnerSegment(i).getDefaultDescription());
            }
        }
    }

    private void loadCustom(LayoutElement element)
    {
        element.getSymbol().setValueAndSize(element.getSymbol().getCustomValue());
        if (element.getSymbol().getInnerOutsCount() == -1) {
            for (int i = element.getSymbol().getDefaultSegmentDescriptions().length; i < element.getInnerSegments().size(); i++) {
                element.getInnerSegment(i).setDescription(
                        element.getInnerSegment(i).getCustomDescription());
            }
        }
    }

    private void loadMarkedSymbolText(LayoutElement markedElement)
    {
        jTextAreaTextSymbol.setText(markedElement.getSymbol().getValue());
        if (markedElement.getSymbol() instanceof Decision) {
            if (lastMarkedElement == null || !lastMarkedElement.equals(markedElement)) { // unless the symbol is already displayed
                mainWindow.setJPanelTextSegmentVisible(true);

                /*
                 * DefaultComboBoxModel<String> comboBoxModel = new
                 * DefaultComboBoxModel<>();
                 * for (int i = 0; i < markedElement.getInnerSegmentsCount();
                 * i++) {
                 * if (i == 0) {
                 * comboBoxModel.addElement(i + ". - Else větev");
                 * } else {
                 * comboBoxModel.addElement(i + ".");
                 * }
                 * }
                 * comboBoxModel.addListDataListener(this);
                 * jComboBoxSegment.setModel(comboBoxModel);
                 */
                //if (lastMarkedElement != null) { // i.e. unless the action listener is removed
                jComboBoxSegment.removeActionListener(this);
                //}
                jComboBoxSegment.removeAllItems();
                for (int i = 0; i < markedElement.getInnerSegmentsCount(); i++) {
                    if (i == 0) {
                        jComboBoxSegment.addItem(I18n.tr("edit.branch.else", i));
                    } else {
                        jComboBoxSegment.addItem(i + ".");
                    }
                }
                jComboBoxSegment.setSelectedIndex(0);
                jComboBoxSegment.addActionListener(this);
                jTextFieldTextSegment.setText(markedElement.getInnerSegment(0).getDescription());
            } else if (jComboBoxSegment.getSelectedIndex() >= 0) { // the description could change with the symbol function
                jTextFieldTextSegment.setText(markedElement.getInnerSegment(
                        jComboBoxSegment.getSelectedIndex()).getDescription());
            }
        } else {
            jComboBoxSegment.removeActionListener(this);
            mainWindow.setJPanelTextSegmentVisible(false);
        }
        if (consistsDefaultValues(markedElement) || (consistsCustomValues(markedElement) && defaultsEqualsValues(
                markedElement))) {
            // if the symbol has default texts, or if it doesn't have them but has custom ones and is currently set to an empty text (= default)
            // while the user edits the function, the line breaks of a custom text can meet the automatic ones; the text is still the custom one
            boolean customTextStays = markedElement.equals(lastMarkedElement) && jCheckBoxDefaultText.isVisible()
                    && !jCheckBoxDefaultText.isSelected() && consistsCustomValues(markedElement)
                    && markedElement.getSymbol().getCustomValue().equals(markedElement.getSymbol().getValue());
            if (jCheckBoxDefaultText.isVisible()) {
                jCheckBoxDefaultText.removeActionListener(this);
            }
            if (defaultsEqualsValues(markedElement) && !customTextStays) {
                jCheckBoxDefaultText.setSelected(true); // if the texts match the default ones, check the default checkbox
            } else {
                jCheckBoxDefaultText.setSelected(false);
            }
            jCheckBoxDefaultText.setVisible(true); // if default texts are defined, make the checkbox visible
            jCheckBoxDefaultText.addActionListener(this);
        } else if (jCheckBoxDefaultText.isVisible() && !defaultTextBeingEdited) {
            jCheckBoxDefaultText.removeActionListener(this);
            jCheckBoxDefaultText.setSelected(false);
            jCheckBoxDefaultText.setVisible(false);
        }
        mainWindow.packJPanelInnerText();
    }

    private void loadMarkedSymbolFunction(LayoutElement markedElement, boolean forced)
    {
        if (!forced && lastMarkedElement != null && lastMarkedElement.equals(markedElement)) { // if the symbol is already displayed
            return;
        }
        mainWindow.setJScrollPaneFunctionViewportView(EnumSymbol.getEnumSymbol(
                markedElement.getSymbol().getClass()).getFunctionFormInstance(markedElement, this,
                        mainWindow.getMaxBalloonSizeCallback()));
    }

    private boolean defaultsEqualsValues(LayoutElement element)
    {
        if (element.getSymbol().getValue() != null && element.getSymbol().getValue().equals(
                element.getSymbol().getDefaultValue())
                || (element.getSymbol().getValue() == null || element.getSymbol().getValue().isEmpty()) && (element.getSymbol().getDefaultValue() == null || element.getSymbol().getDefaultValue().isEmpty())) {
            if (element.getSymbol().getInnerOutsCount() == -1) { // if the symbol is an instance of a Decision or Switch, the segment descriptions have to be tested too
                for (int i = element.getSymbol().getDefaultSegmentDescriptions().length; i < element.getInnerSegments().size(); i++) {
                    String desc = element.getInnerSegment(i).getDescription();
                    String defDesc = element.getInnerSegment(i).getDefaultDescription();

                    if ((desc != null || defDesc != null)
                            && ((desc != null || defDesc == null) || !defDesc.equals(""))
                            && ((defDesc != null || desc == null) || !desc.equals(""))
                            && (desc == null || !desc.equals(defDesc))) {
                        // if the default and current segment descriptions aren't equal (null counts too)
                        return false;
                    }
                }
            }
        } else {
            return false;
        }
        return true;
    }

    private boolean consistsDefaultValues(LayoutElement element)
    {
        if (element.getSymbol().getDefaultValue() != null && !element.getSymbol().getDefaultValue().equals(
                "")) {
            if (element.getSymbol().getInnerOutsCount() == -1) { // if the symbol is an instance of a Decision or Switch, the segment descriptions have to be tested too
                for (int i = element.getSymbol().getDefaultSegmentDescriptions().length; i < element.getInnerSegments().size(); i++) {
                    if (element.getInnerSegment(i).getDefaultDescription() == null || element.getInnerSegment(
                            i).getDefaultDescription().equals("")) {
                        return false;
                    }
                }
            }
        } else {
            return false;
        }
        return true;
    }

    private boolean consistsCustomValues(LayoutElement element)
    {
        if (element.getSymbol().getCustomValue() != null && !element.getSymbol().getCustomValue().equals(
                "")) {
            if (element.getSymbol().getInnerOutsCount() == -1) { // if the symbol is an instance of a Decision or Switch, the segment descriptions have to be tested too
                for (int i = element.getSymbol().getDefaultSegmentDescriptions().length; i < element.getInnerSegments().size(); i++) {
                    if (element.getInnerSegment(i).getCustomDescription() == null || element.getInnerSegment(
                            i).getCustomDescription().equals("")) {
                        return false;
                    }
                }
            }
        } else {
            return false;
        }
        return true;
    }

    // WARNING! only the document listener may use this method - watch out for the undoManager
    private void setSegmentDescription(LayoutSegment segment, String text)
    {
        if (segment.getDescription() == null || !segment.getDescription().equals(text)) {
            if (!segmentTextBuffered) {
                segmentTextBuffered = true;
            }
            segment.setDescription(text);
            if (segment.getDefaultDescription() != null) {
                if (!segment.getDefaultDescription().equals(text)) {
                    segment.setCustomDescription(text);
                    if (jCheckBoxDefaultText.isVisible() && jCheckBoxDefaultText.isSelected()) {
                        jCheckBoxDefaultText.removeActionListener(this);
                        jCheckBoxDefaultText.setSelected(false);
                        jCheckBoxDefaultText.addActionListener(this);
                    }
                } else if (jCheckBoxDefaultText.isVisible() && !jCheckBoxDefaultText.isSelected() && defaultsEqualsValues(
                        getMarkedElement())) {
                    jCheckBoxDefaultText.removeActionListener(this);
                    jCheckBoxDefaultText.setSelected(true);
                    jCheckBoxDefaultText.addActionListener(this);
                }
            } else {
                segment.setCustomDescription(text);
            }
            shownTexts = getTexts(getMarkedElement());

            layout.prepareFlowchart(); // the size can't be tested here as in setSymbolText(..), because it stays the same - stretching happens only when the grid is defined
            repaintJPanelDiagram();
        }
    }

    // WARNING! only the document listener may use this method - watch out for the undoManager
    private void setSymbolText(LayoutElement element, String text)
    {
        if (element.getSymbol().getValue() == null || !element.getSymbol().getValue().equals(text)) {
            if (jTextAreaTextSymbol.isFocusOwner()) {
                if (!symbolTextBuffered) {
                    symbolTextBuffered = true;
                }
            } else {
                symbolTextBuffered = false;
            }
            double prevSymbolWidth = element.getSymbol().getWidth();
            double prevSymbolHeight = element.getSymbol().getHeight();

            element.getSymbol().setValueAndSize(text);
            if (element.getSymbol().getDefaultValue() != null) {
                if (!element.getSymbol().getDefaultValue().equals(text)) {
                    element.getSymbol().setCustomValue(text);
                    if (jCheckBoxDefaultText.isVisible() && jCheckBoxDefaultText.isSelected()) {
                        jCheckBoxDefaultText.removeActionListener(this);
                        jCheckBoxDefaultText.setSelected(false);
                        jCheckBoxDefaultText.addActionListener(this);
                    }
                } else if (jCheckBoxDefaultText.isVisible() && !jCheckBoxDefaultText.isSelected() && defaultsEqualsValues(
                        element)) {
                    jCheckBoxDefaultText.removeActionListener(this);
                    jCheckBoxDefaultText.setSelected(true);
                    jCheckBoxDefaultText.addActionListener(this);
                }
            } else {
                element.getSymbol().setCustomValue(text);
            }
            shownTexts = getTexts(element);

            if (element.getSymbol().getWidth() != prevSymbolWidth || element.getSymbol().getHeight() != prevSymbolHeight) {
                layout.prepareFlowchart(); // to place it again in case the size of the symbol changed
            }
            if (!symbolTextBuffered) {
                flowchartEditUndoManager.addEdit(layout, this, I18n.tr("undo.edit.symbolText"));
            }
            repaintJPanelDiagram();
        }
    }

    private void removeFocusedElement()
    {
        LayoutElement focusedElement = layout.getFocusedElement();
        if (focusedElement != null) {
            layout.removeElement(focusedElement);
        }
    }

    private Point2D getTransformedPoint(Point2D mousePoint, Point2D destPoint)
    {
        try {
            mainWindow.getAffineTransform().createInverse().transform(mousePoint, destPoint);
        } catch (NoninvertibleTransformException e) {
            throw new Error("Error while transforming coordnates!");
        } catch (NullPointerException e) {
        }
        return destPoint;
    }

    private String askForNumber(int min, int max, String defaultString)
    {
        return (String) MyJOptionPane.showInputDialog(mainWindow,
                I18n.tr("edit.branchCount.message", min, max),
                I18n.tr("edit.branchCount.title"), JOptionPane.QUESTION_MESSAGE, null, null, defaultString);
    }

    public void updateUndoRedoEnablers()
    {
        flowchartEditUndoManager.setButtons();
    }

    /**
     * Sets the corresponding enabled values of the items in the menu for editing a
     * symbol.
     */
    public void updateEditMenuEnablers()
    {
        if (!mainWindow.getEditMode()) {
            setEditMenuEnablers(false);
        } else if (commentsManager.isCommentBendPointVisible()) {
            setEditMenuEnablers(true);
        } else {
            LayoutElement element = layout.getFocusedElement();
            if (element != null && !(element.getParentSegment().getParentElement() == null && (element.getParentSegment().indexOfElement(
                    element) + 1 == element.getParentSegment().size() || (element.getParentSegment().indexOfElement(
                            element) == 0 && element.getSymbol() instanceof StartEnd) || (element.getParentSegment().indexOfElement(
                            element) == 1 && element.getParentSegment().getElement(0).getSymbol() instanceof Comment)))) {
                mainWindow.setjMenuItemDeleteEnabled(true);
                mainWindow.setjMenuItemCutEnabled(true);
                mainWindow.setjMenuItemCopyEnabled(true);
                if (jSymbolPopupDelete != null) {
                    jSymbolPopupDelete.setEnabled(true);
                }
                if (jSymbolPopupCut != null) {
                    jSymbolPopupCut.setEnabled(true);
                }
                if (jSymbolPopupCopy != null) {
                    jSymbolPopupCopy.setEnabled(true);
                }
            } else {
                mainWindow.setjMenuItemDeleteEnabled(false);
                mainWindow.setjMenuItemCutEnabled(false);
                mainWindow.setjMenuItemCopyEnabled(false);
                if (jSymbolPopupDelete != null) {
                    jSymbolPopupDelete.setEnabled(false);
                }
                if (jSymbolPopupCut != null) {
                    jSymbolPopupCut.setEnabled(false);
                }
                if (jSymbolPopupCopy != null) {
                    jSymbolPopupCopy.setEnabled(false);
                }
            }
            setPasteEnabled();
        }
    }

    public void revalidateSymbolCommands()
    {
        SwingUtilities.invokeLater(new Runnable() // invoke later in EWT thread so it is quaranteed that everything else is done
        {
            @Override
            public void run()
            {
                new Thread(new Runnable() // now run validation in separate thread so EWT is not busy by that
                {
                    @Override
                    public void run()
                    {
                        for (LayoutSegment segment : layout.getFlowchart()) {
                            if (segment != null) {
                                for (LayoutElement element : segment) {
                                    Symbol symbol = element.getSymbol();
                                    symbol.setCommandsValid(
                                            EnumSymbol.getEnumSymbol(symbol.getClass()).areCommandsValid(
                                                    symbol));
                                }
                            }
                        }
                        SwingUtilities.invokeLater(new Runnable()
                        {
                            @Override
                            public void run()
                            {
                                FlowchartEditManager.this.repaintJPanelDiagram();
                            }
                        });
                    }
                }).start();
            }
        });
    }

    private void setEditMenuEnablers(boolean enabled)
    {
        if (jSymbolPopupDelete != null) {
            jSymbolPopupDelete.setEnabled(enabled);
        }
        mainWindow.setjMenuItemDeleteEnabled(enabled);

        if (enabled) {
            setPasteEnabled();
        } else {
            if (jSymbolPopupPaste != null) {
                jSymbolPopupPaste.setEnabled(false);
            }
            mainWindow.setjMenuItemPasteEnabled(false);
        }

        if (commentsManager.isCommentBendPointVisible()) {
            enabled = false;
        }
        if (jSymbolPopupCut != null) {
            jSymbolPopupCut.setEnabled(enabled);
        }
        if (jSymbolPopupCopy != null) {
            jSymbolPopupCopy.setEnabled(enabled);
        }
        mainWindow.setjMenuItemCutEnabled(enabled);
        mainWindow.setjMenuItemCopyEnabled(enabled);
    }

    private void setPasteEnabled()
    {
        if (elementsToPaste != null && !elementsToPaste.isEmpty() && !commentsManager.isCommentBendPointVisible()) {
            if (jSymbolPopupPaste != null) {
                jSymbolPopupPaste.setEnabled(true);
            }
            mainWindow.setjMenuItemPasteEnabled(true);
        } else {
            if (jSymbolPopupPaste != null) {
                jSymbolPopupPaste.setEnabled(false);
            }
            mainWindow.setjMenuItemPasteEnabled(false);
        }
    }

    private boolean maybeShowPopup(MouseEvent me)
    {
        if (me.isPopupTrigger()) {
            if (symbolPopup != null) {
                //Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
                symbolPopup.show(me.getComponent(), me.getX(), me.getY());
            }
            return true;
        }
        return false;
    }

    private Joint getJointContaining(Point2D p)
    {
        for (Joint joint : layout.getlJoints()) {
            if (joint.getShape().contains(p)) {
                return joint;
            }
        }
        return null;
    }

    private LayoutElement getElementContaining(Flowchart<LayoutSegment, LayoutElement> flowchart,
            Point2D p)
    {
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    if (element.getSymbol().contains(p)) {
                        return element;
                    }
                }
            }
        }
        return null;
    }

}
