/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.debug.function.variables.variableScopes;

import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartSegment;
import java.util.HashMap;

/**
 * This interface defines access to variables and is also their storage.<br />
 * For the specific kinds of variable access, please see one of the
 * implementing classes.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public interface VariablesScope
{

    /**
     * Sets the current segment that the next set variables will
     * belong to.
     *
     * @param segment the segment the next variables are bound to
     * @return the variables and their values that were deleted because of the
     * segment change
     */
    public HashMap<FlowchartSegment, HashMap<String, String>> setActualSegment(
            FlowchartSegment segment);

    /**
     * Returns the currently set segment.
     *
     * @return the currently set segment
     */
    public FlowchartSegment getActualSegment();

    /**
     * Returns a copy of all the variables with their values that are currently
     * declared.
     *
     * @return a copy of all the variables with their values that are currently
     * declared
     */
    public HashMap<String, String> getAllVariables();

    //public void putVariable(String variable, String value);
    /**
     * Returns all the variables bound to the given segment.
     *
     * @param segment the segment whose variables to get
     * @return the variables bound to the currently set segment
     */
    public HashMap<String, String> getSegmentVariables(FlowchartSegment segment);

    /**
     * Updates all the variables with the values of the given variables.
     *
     * @param updatedVariables the variables and their values to
     * set
     * @return the previous values of the variables and their bound segment that
     * the update lost
     */
    public HashMap<FlowchartSegment, HashMap<String, String>> updateVariables(
            HashMap<String, String> updatedVariables);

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
    public void hackupdateVariables(
            HashMap<FlowchartSegment, HashMap<String, String>> hackUpdateVariables);

}
