package cz.miroslavbartyzal.psdiagram.app.debug.function.variables;

import static org.junit.Assert.assertEquals;

import java.util.Collections;
import java.util.HashMap;
import org.junit.Test;

/**
 * Checks the displayed variables when the run is reset.
 */
public class VariableModelTest
{

    @Test
    public void clearingForgetsTheLastUpdate()
    {
        VariableModel model = new VariableModel();
        model.updateVariables(new HashMap<>(Collections.singletonMap("a", "0")));
        assertEquals(1, model.getChildCount(model.getRoot()));

        model.clearVariables();

        assertEquals(0, model.getChildCount(model.getRoot()));
        // the first step of the next run saves it for the step back, which then displays it
        assertEquals(Collections.emptyMap(), model.getLastUpdateVars());
    }

}
