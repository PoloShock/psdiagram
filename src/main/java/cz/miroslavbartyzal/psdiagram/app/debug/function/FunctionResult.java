package cz.miroslavbartyzal.psdiagram.app.debug.function;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import java.awt.font.TextLayout;
import java.awt.geom.Path2D;
import java.util.HashMap;

/**
 * This class wraps the result of processing a symbol function.<br />
 * It holds the Element instance that marks the next symbol to process,
 * the connecting lines (paths) leading to that symbol, the text describing the
 * symbol function just executed, the segment description to highlight,
 * and the variables that the executed symbol added/changed.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FunctionResult
{

    public LayoutElement nextElement; // what the next element will be
    public Path2D[] paths; // which connecting line (path) leads to the next element
    public String progressDesc; // description of the progress of the current element
    public HashMap<String, String> updatedVariables = new HashMap<>();
    public boolean haltDebug = false;
    public boolean notExecuted = false; // the user stopped or closed the input/output dialog, or the symbol function can't be evaluated
    //public FlowchartSegment updateSegment;
    public TextLayout segmentDesc;
    //public String[] inputs;

}
