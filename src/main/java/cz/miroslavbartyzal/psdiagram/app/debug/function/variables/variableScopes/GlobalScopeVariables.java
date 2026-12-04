/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import java.util.HashMap;

/**
 * <p>This class represents global access to variables and is also their
 * storage.</p>
 *
 * <p>With global access, variables stay valid, once
 * created, for the whole run of the program,
 * regardless of the segment they were created in.<br />
 * This kind of variable access is known for example from the Pascal
 * programming language...</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class GlobalScopeVariables implements VariablesScope
{

    private HashMap<String, String> variables = new HashMap<>();
    private FlowchartSegment actualSegment;

    /**
     * Returns a copy of all the variables with their values that are currently
     * declared.
     *
     * @return a copy of all the variables with their values that are currently
     * declared
     */
    @Override
    public HashMap<String, String> getAllVariables()
    {
        return new HashMap<>(variables);
    }

    /**
     * Updates all the variables with the values of the given variables.
     *
     * @param updatedVariables the variables and their values to
     * set
     * @return the previous values of the variables that the update lost.
     * The segment plays no role.
     */
    @Override
    public HashMap<FlowchartSegment, HashMap<String, String>> updateVariables(
            HashMap<String, String> updatedVariables)
    {
        HashMap<FlowchartSegment, HashMap<String, String>> prevVars = new HashMap<>();
        prevVars.put(actualSegment, new HashMap<String, String>());

        for (String var : updatedVariables.keySet()) {
            if (variables.get(var) == null) {
                prevVars.get(actualSegment).put(var, "");
            } else {
                prevVars.get(actualSegment).put(var, variables.get(var));
            }

            if (updatedVariables.get(var).equals("")) {
                // command to delete the variable - used only for a step back
                variables.remove(var);
            } else {
                variables.put(var, updatedVariables.get(var));
            }
        }
        return prevVars;
    }

    /*
     * @Override
     * public void putVariable(String variable, String value) {
     * variables.put(variable, value);
     * }
     */
    /**
     * Sets the current segment that the next set variables should
     * belong to. In this scope it has no effect and is
     * informational only.
     *
     * @param segment the segment the next variables are bound to
     * @return always an empty map
     */
    @Override
    public HashMap<FlowchartSegment, HashMap<String, String>> setActualSegment(
            FlowchartSegment segment)
    {
        actualSegment = segment;
        return new HashMap<>();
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
     * This method only calls getAllVariables(), so it is the same.
     *
     * @param segment can be null
     * @return a copy of all the variables with their values that are currently
     * declared
     */
    @Override
    public HashMap<String, String> getSegmentVariables(FlowchartSegment segment)
    {
        return getAllVariables();
    }

    /**
     * This method is basically the same as the updateVariables method, except
     * that it also allows specifying the segment that the
     * individual variables to update should be bound to. In this class variables
     * aren't bound to segments, so the given segments play no
     * role.<br />
     * To delete a variable, give its name and an empty string as the value.
     *
     * @param hackUpdateVariables the variables with their values to
     * set
     */
    @Override
    public void hackupdateVariables(
            HashMap<FlowchartSegment, HashMap<String, String>> hackUpdateVariables)
    {
        for (HashMap<String, String> vars : hackUpdateVariables.values()) {
            for (String var : vars.keySet()) {
                if (vars.get(var).equals("")) {
                    // command to delete the variable - used only for a step back
                    variables.remove(var);
                } else {
                    variables.put(var, vars.get(var));
                }
            }
        }
    }

}
