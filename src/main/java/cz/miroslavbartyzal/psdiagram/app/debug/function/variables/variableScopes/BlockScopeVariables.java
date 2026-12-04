/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import java.util.HashMap;

/**
 * <p>This class represents block scope access to variables and is also their
 * storage.</p>
 *
 * <p>With block scope, variables are valid only
 * as long as the program flow is in the segment (or its
 * subsegments) where these variables were created. As soon as the flow through
 * the flowchart gets outside, into the parent segment, these variables
 * cease to exist.<br />
 * This kind of variable access is known for example from the Java
 * programming language...</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class BlockScopeVariables implements VariablesScope
{

    private HashMap<FlowchartSegment, HashMap<String, String>> segmentVars = new HashMap<>();
    private FlowchartSegment actualSegment;

    /**
     * Sets the current segment that the next set variables will
     * belong to.
     *
     * @param segment the segment the next variables are bound to
     * @return the variables and their values that were deleted because of the
     * segment change
     */
    @Override
    public HashMap<FlowchartSegment, HashMap<String, String>> setActualSegment(
            FlowchartSegment segment)
    {
        if (actualSegment != null && actualSegment.equals(segment)) {
            return new HashMap<>();
        }
        actualSegment = segment;
        HashMap<FlowchartSegment, HashMap<String, String>> sVars = new HashMap<>();

        sVars.put(segment, getSegmentVariables(segment));
        while (segment.getParentElement() != null) {
            segment = segment.getParentElement().getParentSegment();
            sVars.put(segment, getSegmentVariables(segment));
        }

        HashMap<FlowchartSegment, HashMap<String, String>> erasedVars = new HashMap<>();
        for (FlowchartSegment sgmnt : segmentVars.keySet()) {
            if (!sVars.containsKey(sgmnt)) {
                erasedVars.put(sgmnt, getSegmentVariables(sgmnt));
            }
        }

        segmentVars = sVars;
        return erasedVars;
    }

    /**
     * Returns the currently set segment.
     *
     * @return the currently set segment
     */
    @Override
    public FlowchartSegment getActualSegment()
    {
        return actualSegment;
    }

    /**
     * Returns a copy of all the variables with their values that are currently
     * declared, regardless of the segments they are bound to.
     *
     * @return a copy of all the variables with their values that are currently
     * declared
     */
    @Override
    public HashMap<String, String> getAllVariables()
    {
        HashMap<String, String> variables = new HashMap<>();
        for (HashMap<String, String> hashMap : segmentVars.values()) {
            variables.putAll(hashMap);
        }
        return variables;
    }

    /**
     * Updates all the variables with the values of the given variables.
     *
     * @param updatedVariables the variables and their values to
     * set
     * @return the previous values of the variables and their bound segment that
     * the update lost
     */
    @Override
    public HashMap<FlowchartSegment, HashMap<String, String>> updateVariables(
            HashMap<String, String> updatedVariables)
    {
        HashMap<FlowchartSegment, HashMap<String, String>> prevVars = new HashMap<>();

        HashMap<String, String> updatedVars = new HashMap<>(updatedVariables);
        for (FlowchartSegment segment : segmentVars.keySet()) {
            for (String var : updatedVars.keySet()) {
                if (segmentVars.get(segment).containsKey(var)) {
                    if (prevVars.get(segment) == null) {
                        prevVars.put(segment, new HashMap<String, String>());
                    }
                    prevVars.get(segment).put(var, segmentVars.get(segment).get(var));

                    if (updatedVars.get(var).equals("")) {
                        // command to delete the variable - used only for a step back
                        segmentVars.get(segment).remove(var);
                    } else {
                        segmentVars.get(segment).put(var, updatedVars.remove(var));
                    }
                }
            }
        }

        if (!updatedVars.isEmpty()) { // new variables were created
            if (prevVars.get(actualSegment) == null) {
                prevVars.put(actualSegment, new HashMap<String, String>());
            }
            for (String var : updatedVars.keySet()) {
                if (!updatedVars.get(var).equals("")) {
                    prevVars.get(actualSegment).put(var, "");
                    segmentVars.get(actualSegment).put(var, updatedVars.get(var));
                }
            }
        }

        return prevVars;
    }

    /*
     * @Override
     * public void putVariable(String variable, String value) {
     * for (FlowchartSegment segment : segmentVars.keySet()) {
     * for (String var: segmentVars.get(segment).keySet()) {
     * if (var.equals(variable)) {
     * segmentVars.get(segment).put(variable, value);
     * return;
     * }
     * }
     * }
     * segmentVars.get(actualSegment).put(variable, value);
     * }
     */
    /**
     * Returns all the variables bound to the given segment.
     *
     * @param segment the segment whose variables to get
     * @return the variables bound to the currently set segment
     */
    @Override
    public HashMap<String, String> getSegmentVariables(FlowchartSegment segment)
    {
        HashMap<String, String> variables = segmentVars.get(segment);
        if (variables != null) {
            return variables;
        } else {
            return new HashMap<>();
        }
    }

    /**
     * This method is basically the same as the updateVariables method, except
     * that it also allows specifying the segment that the
     * individual variables to update should be bound to.<br />
     * This approach shouldn't be used, the exception is "krok zpět" (step back), which needs this
     * more precise specification.<br />
     * To delete a variable, give its name and an empty string as the value.
     *
     * @param hackUpdateVariables the variables to set, with their values and the segment
     * they should be bound to
     */
    @Override
    public void hackupdateVariables(
            HashMap<FlowchartSegment, HashMap<String, String>> hackUpdateVariables)
    {
        for (FlowchartSegment segment : hackUpdateVariables.keySet()) {
            for (String var : hackUpdateVariables.get(segment).keySet()) {
                if (segmentVars.get(segment) != null) {
                    if (hackUpdateVariables.get(segment).get(var).equals("")) {
                        // command to delete the variable - used only for a step back
                        segmentVars.get(segment).remove(var);
                    } else {
                        segmentVars.get(segment).put(var, hackUpdateVariables.get(segment).get(var));
                    }
                }
            }
        }
    }

}
