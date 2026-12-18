package cz.miroslavbartyzal.psdiagram.app.debug.function;

import cz.miroslavbartyzal.psdiagram.app.debug.DebugAnimator;
import cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes.BlockScopeVariables;
import cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes.GlobalScopeVariables;
import cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes.VariablesScope;
import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.For;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Goto;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartDebugManager;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.geom.Path2D;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.LinkedBlockingDeque;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;

/**
 * <p>
 * This class controls the whole run of the flowchart based on the
 * processed symbol functions.<br />
 * It is a kind of manager that controls the Animator class and listens to
 * commands from above, from the FlowchartAnimationManager class. The symbol
 * function itself is processed by the ElementFunctionBed class, whose methods
 * are called by this class.</p>
 * <p>
 * The class also keeps a memory stack for the "krok zpět" (step back)
 * function (see the StepBack class). By default the stack is limited to 1000 steps.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FunctionManager
{

    private final int STACKLIMIT = 1000;
    private Thread launchThread;
    private final FlowchartDebugManager flowchartDebugManager;
    private final JPanel jPanelDiagram;
    private final DebugAnimator animator;
    private final Layout layout;
    //private boolean blockScopeVariables;
    private VariablesScope variables;
    private LinkedBlockingDeque<StepBack> stepBacks = new LinkedBlockingDeque<>(STACKLIMIT);
    private final ArrayList<Symbol> breakpointSymbols = new ArrayList<>();
    private LayoutElement nextElement = null;
    private LayoutElement actualElement = null;
    private HashMap<Symbol, String> forVarValue = new HashMap<>();
    private boolean deleteForVar = false;

    /**
     * Constructor with the parameters needed to control the flow of the animation.
     *
     * @param layout the Layout instance holding the flowchart to pass
     * through
     * @param jPanelDiagram the JPanel to use as the drawing canvas
     * @param jSliderSpeed the JSlider that controls the speed of the ball
     * @param flowchartDebugManager the FlowchartAnimationManager
     * instance, which is notified about the progress of the pass through the
     * flowchart
     */
    public FunctionManager(Layout layout, JPanel jPanelDiagram, JSlider jSliderSpeed,
            FlowchartDebugManager flowchartDebugManager)
    {
        this.jPanelDiagram = jPanelDiagram;
        this.layout = layout;
        this.animator = new DebugAnimator(layout, jPanelDiagram, jSliderSpeed, this);
        this.flowchartDebugManager = flowchartDebugManager;
    }

    /**
     * Initializes the Animator class, which also starts the graphical transition
     * into the animation mode of the application.
     */
    public void entryAnimMode()
    {
        animator.init();
    }

    /**
     * Resets the whole animation and gives the components back the original
     * values needed for leaving the animation mode.
     */
    public void exitAnimMode()
    {
        stop();
        breakpointSymbols.clear();
        jPanelDiagram.setBackground(Color.WHITE);
    }

    /**
     * Starts the animation of the pass through the flowchart.
     */
    public void play()
    {
        animator.play();
        if (!animator.isPlayBuffered() && next().debugShouldBeHalted) {
            globalPause();
        }
    }

    public void globalPause()
    {
        SwingUtilities.invokeLater(new Runnable()
        {
            @Override
            public void run()
            {
                flowchartDebugManager.actionPerformed(new ActionEvent(this,
                        this.hashCode(), "animation/pause"));
                jPanelDiagram.repaint();
            }
        });
    }

    /**
     * Pauses the running animation of the pass through the flowchart.
     * If a fast forward is running, it pauses that.
     *
     * @return the state of the step-back stack. True means that the stack has at
     * least one possible step back, false means an empty stack.
     */
    public boolean pause()
    {
        if (launchThread != null && launchThread.isAlive()) {
            launchThread.interrupt();
            try {
                launchThread.join();
            } catch (InterruptedException ex) {
            }
        } else if (animator.isPlaying()) {
            animator.pause();
        }
        return !stepBacks.isEmpty();
    }

    /**
     * Starts a fast forward through the flowchart. A new thread is used for it, so
     * that the process can be paused and drawn while it
     * runs.
     */
    public void launch()
    {
        launchThread = new Thread(() -> {
            Runnable runnable = new Runnable()
            {
                private boolean paused = false;
                
                @Override
                public void run()
                {
                    if (!paused) { // don't allow further next()s if the run interrupted itself
                        paused = next().debugShouldBeHalted;
                        if (paused) {
                            globalPause();
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            };
            
            do {
                try {
                    SwingUtilities.invokeAndWait(runnable);
                } catch (InterruptedException | InvocationTargetException ex) {
                    return;
                }
            } while (nextElement != null && !isBreakPointReached());
            if (isBreakPointReached()) {
                globalPause();
            }
        });
        launchThread.start();
    }
    
    public boolean isBreakPointReached() {
        return nextElement != null && breakpointSymbols.contains(nextElement.getSymbol());
    }

    /**
     * Performs a step back. The previously highlighted connecting line (path) and symbol
     * return to their original look, and so do the other parameters of the pass
     * through the flowchart, such as the text above the symbol describing its
     * executed function, and the variables.
     *
     * @return the state of the step-back stack. True means that the stack has at
     * least one possible step back, false means an empty stack.
     */
    public boolean previous()
    {
        StepBack stepBack = stepBacks.pop();

        nextElement = actualElement;
        actualElement = stepBack.prevElement;

        variables.setActualSegment(nextElement.getParentSegment());

        variables.hackupdateVariables(stepBack.prevVariables);
        flowchartDebugManager.updateVariables(stepBack.prevDisplayVariables);
        flowchartDebugManager.updateVariables(stepBack.prevPrevDisplayVariables);

        for (Symbol forSymbol : stepBack.prevForValues.keySet()) {
            if (stepBack.prevForValues.get(forSymbol) == null) {
                forVarValue.remove(forSymbol);
            } else {
                /*
                 * if (!nextElement.getSymbol().equals(forSymbol) &&
                 * forVarValue.get(forSymbol) != null) {
                 * // the variable has to be given back to the for branches
                 * HashMap<String, String> forVar = new HashMap<>();
                 * forVar.put(forSymbol.getCommands().get("var"),
                 * forVarValue.get(forSymbol));
                 * variables.updateVariables(forVar);
                 * }
                 */
                forVarValue.put(forSymbol, stepBack.prevForValues.get(forSymbol));
            }
        }

        animator.doPath(nextElement.getSymbol(), stepBack.prevProgressDesc, stepBack.paths,
                stepBack.segmentDesc, false);
        if (!layout.getFlowchart().getMainSegment().getElement(0).equals(nextElement)) {
            animator.setActiveSymbol(nextElement.getSymbol());
        } else {
            animator.setActiveSymbol(null);
        }

        return !stepBacks.isEmpty();
    }

    /**
     * Performs a step forward. This executes the function of the current
     * symbol that waits to be executed, highlights it, and also highlights
     * the connecting line (path) leading to the next symbol.
     *
     * @return a NextOutput object with the state of the step-back stack. True means that the stack has
     * at least one possible step back, false means an empty stack. It also tells
     * whether the automatic run of commands should pause (because of an error or a cancelled
     * dialog of an In/Out symbol)
     */
    public NextOutput next()
    {
        StepBack stepBack = new StepBack();
        Path2D gotoLabelPath = null;
        LayoutElement waitingElement = nextElement;

        stepBack.prevElement = actualElement;
        if (actualElement != null) {
            if (actualElement.getSymbol() instanceof Goto && nextElement.getSymbol() instanceof GotoLabel) { // the pass goes from a label, the connecting line (path) from the GotoLabel has to be added
                GotoLabel gotoLabel = (GotoLabel) nextElement.getSymbol();
                gotoLabelPath = new Path2D.Double();
                gotoLabelPath.moveTo(gotoLabel.getCenterX() - gotoLabel.getMyHair(),
                        gotoLabel.getCenterY());
                gotoLabelPath.lineTo(gotoLabel.getCenterX(), gotoLabel.getCenterY());
            }
            actualElement = nextElement;
        } else {
            // first step
            initVariablesScope();
            actualElement = layout.getFlowchart().getMainSegment().getElement(0);
            if (actualElement.getSymbol() instanceof Comment) {
                actualElement = layout.getFlowchart().getMainSegment().getElement(1);
            }
            variables.setActualSegment(actualElement.getParentSegment());
        }

        HashMap<String, String> allVars = variables.getAllVariables();

        if (actualElement.getSymbol() instanceof For && actualElement.getSymbol().getCommands() != null) {
            if (!forVarValue.containsKey(actualElement.getSymbol())) {
                // first initialization of the For symbol
                if (allVars.containsKey(actualElement.getSymbol().getCommands().get("var"))) {
                    /*
                     * Rename the loop variable so that it gets initialized (it is a signal for the ElementFunctionBed class,
                     * which expects a variable starting with the character "0") - after ElementFunctionBed is called, only the
                     * original name stays (even if it isn't initialized - for-each when the array has zero length).
                     */
                    allVars.put("0" + actualElement.getSymbol().getCommands().get("var"),
                            allVars.remove(actualElement.getSymbol().getCommands().get("var")));
                }

                stepBack.prevForValues.put(actualElement.getSymbol(), null);
                forVarValue.put(actualElement.getSymbol(), "");
            } else {
                // one-time addition of the already initialized For variable
                allVars.put(actualElement.getSymbol().getCommands().get("var"), forVarValue.get(
                        actualElement.getSymbol()));
            }
        }

        // the ball waits while the symbol function runs, so that it can't reach the next symbol under an open dialog
        boolean playing = animator.isPlaying();
        if (playing) {
            animator.pause();
        }
        boolean running = playing || (launchThread != null && launchThread.isAlive());
        FunctionResult functionResult = null;
        try {
            functionResult = ElementFunctionBed.getResult(actualElement, allVars, running);
        } finally {
            if (playing && (functionResult == null || !functionResult.notExecuted)) {
                animator.play();
            }
        }

        if (functionResult.notExecuted) {
            // the symbol stays the next one to execute, and a For symbol initialized in this step stays uninitialized
            forVarValue.keySet().removeAll(stepBack.prevForValues.keySet());
            actualElement = stepBack.prevElement;
            nextElement = waitingElement;
            return new NextOutput(!stepBacks.isEmpty(), functionResult.haltDebug);
        }

        nextElement = functionResult.nextElement;
        if (nextElement == null) { // end of the pass through the flowchart
            if (actualElement.getSymbol() instanceof StartEnd) { // if the symbol isn't StartEnd, an error happened and the symbol isn't drawn as executed
                animator.doPath(actualElement.getSymbol(), functionResult.progressDesc, null, null,
                        true);
            }
            animator.setActiveSymbol(null);
            flowchartDebugManager.animationDone(!stepBacks.isEmpty());

            stepBacks.addFirst(stepBack);
            return new NextOutput(!stepBacks.isEmpty(), functionResult.haltDebug);
        }
        FlowchartSegment updateSegment = nextElement.getParentSegment();

        HashMap<String, String> updateDisplayVars = new HashMap<>();
        HashMap<FlowchartSegment, HashMap<String, String>> prevVariables = new HashMap<>();

        if (!functionResult.updatedVariables.isEmpty()) {
            updateDisplayVars.putAll(functionResult.updatedVariables);

            if (actualElement.getSymbol() instanceof For) {
                variables.setActualSegment(actualElement.getInnerSegment(1)); // for provides its variable to the inner branch, not to the branch it is in
                if (!actualElement.equals(nextElement) && !actualElement.getInnerSegment(1).equals(
                        updateSegment)) {
                    // leaving the for deletes the variable it keeps
                    stepBack.prevForValues.put(actualElement.getSymbol(), forVarValue.get(
                            actualElement.getSymbol()));
                    forVarValue.remove(actualElement.getSymbol());
                    if (deleteForVar) {
                        updateDisplayVars.put(actualElement.getSymbol().getCommands().get("var"), ""); // remove the loop variable from the visual overview after the earlier delayed removal
                    }
                }
                deleteForVar = false;
            }
            prevVariables.putAll(variables.updateVariables(functionResult.updatedVariables));
        }

        // when the pass was inside a for and is about to leave it, the loop variable has to be kept
        String forVar = null;
        String forValue = null;
        if (nextElement.getSymbol() instanceof For && forVarValue.containsKey(
                nextElement.getSymbol()) && !nextElement.getInnerSegment(1).equals(updateSegment)) {
            if (!isWithinMe(nextElement, variables.getActualSegment())) {
                // a goto jump (or break) out of this for happened earlier, so the record of the pass has to be deleted
                stepBack.prevForValues.put(nextElement.getSymbol(), forVarValue.get(
                        nextElement.getSymbol()));
                forVarValue.remove(nextElement.getSymbol());
            } else {
                forVar = nextElement.getSymbol().getCommands().get("var");
                forValue = variables.getSegmentVariables(nextElement.getInnerSegment(1)).get(forVar); // first try to get the variable from the for branch itself - when the variable was declared by the for
                if (forValue == null) { // the loop variable doesn't have to be declared by the loop itself
                    forValue = variables.getAllVariables().get(forVar);
                }
                if (!actualElement.equals(nextElement) || !forVarValue.get(nextElement.getSymbol()).equals(
                        "")) {
                    // with an empty for body, the original initialization has to stay in the stepback
                    stepBack.prevForValues.put(nextElement.getSymbol(), forVarValue.get(
                            nextElement.getSymbol()));
                }
                forVarValue.put(nextElement.getSymbol(), forValue);
            }
        }

        HashMap<FlowchartSegment, HashMap<String, String>> ErasedVars = variables.setActualSegment(
                updateSegment);
        prevVariables.putAll(ErasedVars);
        for (HashMap<String, String> vars : ErasedVars.values()) {
            for (String var : vars.keySet()) {
                updateDisplayVars.put(var, "");
            }
        }
        if (forVar != null && forValue != null) {
            if (updateDisplayVars.get(forVar) != null && updateDisplayVars.get(forVar).equals("")) {
                if (!actualElement.equals(nextElement)) {
                    deleteForVar = true;
                    updateDisplayVars.remove(forVar); // delay the loop variable in the visual overview of the variables
                } else {
                    // the variable hasn't even been drawn yet, because this is a loop with an empty body
                    updateDisplayVars.put(forVar, forValue);
                }
            }
        }

        stepBack.prevPrevDisplayVariables = flowchartDebugManager.getLastUpdateVars();
        stepBack.prevDisplayVariables = flowchartDebugManager.updateVariables(updateDisplayVars);
        stepBack.prevVariables = prevVariables;

        Path2D[] paths = null;
        if (functionResult.paths != null) {
            if (gotoLabelPath == null) {
                paths = functionResult.paths;
            } else { // the pass goes from a label, the connecting line (path) from the GotoLabel has to be added
                paths = new Path2D[functionResult.paths.length + 1];
                paths[0] = gotoLabelPath;
                for (int i = 1; i < paths.length; i++) {
                    paths[i] = functionResult.paths[i - 1];
                }
            }
        }

        stepBack.paths = paths;
        stepBack.prevProgressDesc = animator.getSymbolProgressDesc(actualElement.getSymbol());
        stepBack.segmentDesc = functionResult.segmentDesc;

        if (animator.isPlaying()) {
            animator.animPath(actualElement.getSymbol(), functionResult.progressDesc, paths,
                    functionResult.segmentDesc);
        } else {
            animator.doPath(actualElement.getSymbol(), functionResult.progressDesc, paths,
                    functionResult.segmentDesc, true);
        }
        animator.setActiveSymbol(nextElement.getSymbol());

        if (stepBacks.size() == STACKLIMIT) { // the number of kept steps is limited, so they don't take too much memory
            stepBacks.removeLast();
        }
        stepBacks.addFirst(stepBack);
        return new NextOutput(!stepBacks.isEmpty(), functionResult.haltDebug);
    }

    /**
     * Resets the animation of the pass through the flowchart.
     * All the symbols and connecting lines (paths) return to the "not passed" state, and
     * the variables and the step-back stack are cleared.
     */
    public void stop()
    {
        if (launchThread != null && launchThread.isAlive()) {
            launchThread.interrupt();
            try {
                launchThread.join();
            } catch (InterruptedException ex) {
            }

            SwingUtilities.invokeLater(() -> {
                myStop();
            } // the code has to run only after the sleep - at this moment the methods from launch are most probably still running
            );
        } else {
            myStop();
        }
    }

    private void myStop()
    {
        animator.stop();
        animator.setActiveSymbol(null);
        nextElement = null;
        actualElement = null;
        forVarValue = new HashMap<>();
        stepBacks = new LinkedBlockingDeque<>(STACKLIMIT);
    }

    /**
     * Sets a breakpoint on the given symbol. A breakpoint pauses the fast
     * forward through the flowchart whenever it reaches this
     * symbol.
     *
     * @param symbol the symbol that becomes the breakpoint
     */
    public void toggleBreakpoint(Symbol symbol)
    {
        if (symbol != null) {
            if (breakpointSymbols.contains(symbol)) {
                breakpointSymbols.remove(symbol);
            } else {
                breakpointSymbols.add(symbol);
            }
            jPanelDiagram.repaint();
        }
    }

    /**
     * Returns all the breakpoints set at the moment.
     *
     * @return the breakpoints set at the moment - symbols
     */
    public ArrayList<Symbol> getBreakpointSymbols()
    {
        return breakpointSymbols;
    }

    /**
     * Returns the Animator instance that animates the pass through
     * this flowchart.
     *
     * @return the Animator instance that animates the pass through
     * this flowchart
     */
    public DebugAnimator getAnimator()
    {
        return animator;
    }

    // ***********************************************************
    // **********************PRIVATE METHODS**********************
    // ***********************************************************
    private boolean isWithinMe(FlowchartElement me, FlowchartSegment segment)
    {
        if (segment.getParentElement() != null) {
            if (segment.getParentElement().equals(me)) {
                return true;
            } else {
                return isWithinMe(me, segment.getParentElement().getParentSegment());
            }
        } else {
            return false;
        }
    }

    private void initVariablesScope()
    {
        //blockScopeVariables = Settings.isBlockScopeVariables();
        if (SettingsHolder.settings.isBlockScopeVariables()) {
            variables = new BlockScopeVariables();
        } else {
            variables = new GlobalScopeVariables();
        }
    }

    /*
     * private void countSymbol(Symbol symbol) {
     * if (symbolCounter.get(symbol) != null) {
     * symbolCounter.put(symbol, symbolCounter.get(symbol) + 1);
     * } else {
     * symbolCounter.put(symbol, 1);
     * }
     * }
     */
    public final class NextOutput
    {

        public boolean stepBacksNotEmpty;
        public boolean debugShouldBeHalted;

        public NextOutput(boolean stepBacksNotEmpty, boolean debugShouldBeHalted)
        {
            this.stepBacksNotEmpty = stepBacksNotEmpty;
            this.debugShouldBeHalted = debugShouldBeHalted;
        }

    }

}
