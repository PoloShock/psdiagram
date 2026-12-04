/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers.undoableEdits;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Joint;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import java.util.ArrayList;

/**
 * This class is deprecated and its methods are commented out. It served as an
 * Undo/Redo action, but the UniversalEdit class replaced it.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
// This approach isn't used: it is memory-intensive, complicated, and desynchronization can happen because of Java's byValue
final class PasteSymbolEdit extends AddSymbolEdit
{
//    public PasteSymbolEdit(FlowchartEditManager flowchartEditManager, LayoutElement preFocusedElement, Joint preFocusedJoint, ArrayList<LayoutElement> addedElements) {
//        super(flowchartEditManager, preFocusedElement, preFocusedJoint, addedElements);
//    }
//
//    @Override
//    public String getPresentationName() {
//        return "Vložení symbolu";
//    }
}
