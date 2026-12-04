/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers.undoableEdits;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import java.util.ArrayList;
import java.util.HashMap;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

/**
 * This class is deprecated and its methods are commented out. It served as an
 * Undo/Redo action, but the UniversalEdit class replaced it.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
// This approach isn't used: it is memory-intensive, complicated, and desynchronization can happen because of Java's byValue
class AddSymbolEdit extends AbstractUndoableEdit
{
//    private FlowchartEditManager flowchartEditManager;
//    private LayoutElement preFocusedElement;
//    private Joint preFocusedJoint;
//
//    private ArrayList<LayoutElement> addedElements;
//
//    public AddSymbolEdit(FlowchartEditManager flowchartEditManager, LayoutElement preFocusedElement, Joint preFocusedJoint, ArrayList<LayoutElement> addedElements) {
//        this.flowchartEditManager = flowchartEditManager;
//        this.preFocusedElement = preFocusedElement;
//        this.preFocusedJoint = preFocusedJoint;
//        this.addedElements = addedElements;
//    }
//
//    @Override
//    public synchronized void redo() throws CannotRedoException {
//        super.redo();
//        if (preFocusedElement != null) {
//            flowchartEditManager.getLayout().setFocusedElement(preFocusedElement);
//        } else {
//            flowchartEditManager.getLayout().setFocusedJoint(preFocusedJoint);
//        }
//        flowchartEditManager.getLayout().addElements(addedElements);
//
//        // the positions of the comments have to be saved, they can get out of sync...
//        HashMap<LayoutElement, Integer> commentIndexs = new HashMap<>();
//        for (LayoutElement element: addedElements) {
//            if (element.getSymbol() instanceof Comment) {
//                commentIndexs.put(element, element.getParentSegment().indexOfElement(element));
//            }
//        }
//
//        flowchartEditManager.refreshComments();
//
//        for (LayoutElement element: commentIndexs.keySet()) { // this prevents the comments from getting out of sync
//            addedElements.set(addedElements.indexOf(element), element.getParentSegment().getElement(commentIndexs.get(element)));
//        }
//
//        flowchartEditManager.loadMarkedSymbol();
//        flowchartEditManager.repaintJPanelDiagram();
//    }
//
//    @Override
//    public synchronized void undo() throws CannotUndoException {
//        super.undo();
//        for (LayoutElement element: addedElements) {
//            if (element.getParentSegment().containsElement(element)) { // test it, when inserting several symbols it should loop forever otherwise?
//                flowchartEditManager.getLayout().setFocusedElement(element);
//                flowchartEditManager.removeFocusedElement();
//            }
//        }
//        if (preFocusedElement != null) {
//            flowchartEditManager.getLayout().setFocusedElement(preFocusedElement);
//        } else {
//            flowchartEditManager.getLayout().setFocusedJoint(preFocusedJoint);
//        }
//        flowchartEditManager.loadMarkedSymbol();
//        flowchartEditManager.repaintJPanelDiagram();
//    }
//
//    @Override
//    public String getPresentationName() {
//        return "Přidání symbolu";
//    }
}
