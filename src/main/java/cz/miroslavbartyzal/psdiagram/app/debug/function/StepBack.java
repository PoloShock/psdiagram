/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.debug.function;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import java.awt.font.TextLayout;
import java.awt.geom.Path2D;
import java.util.HashMap;

/**
 * <p>This class wraps all the data needed to perform
 * one step back in the pass through the flowchart.<br />
 * This is done by restoring the previous states of the variables, i.e. by
 * putting back the saved states that this wrapper class holds.</p>
 *
 * <p>To store as many of these steps back as possible, one step has to
 * take as little memory as possible. This is achieved by storing
 * not all the variables, but only those that changed in the following
 * step.</p>
 *
 * <p>So a step back holds this information:<br />
 * - the element whose symbol function was executed (used for highlighting
 * backwards)<br />
 * - the connecting lines (paths) to highlight backwards<br />
 * - the previous text of the symbol describing its executed function<br />
 * - the variables that changed after the symbol function was executed<br />
 * - the variables that were highlighted before the symbol function of this
 * symbol was executed</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class StepBack
{

    public LayoutElement prevElement;
    public Path2D[] paths; // which connecting lines (paths) lead from this element
    public String prevProgressDesc; // the previous progress label of the symbol
    public TextLayout segmentDesc;
    public HashMap<FlowchartSegment, HashMap<String, String>> prevVariables = new HashMap<>();
    public HashMap<String, String> prevPrevDisplayVariables = new HashMap<>();
    public HashMap<String, String> prevDisplayVariables = new HashMap<>();
    public HashMap<Symbol, String> prevForValues = new HashMap<>();

}
