package cz.miroslavbartyzal.psdiagram.app.debug.function.variables;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.gui.treeTable.AbstractTreeTableModel;
import cz.miroslavbartyzal.psdiagram.app.gui.treeTable.TreeTableModel;
import java.util.HashMap;

/**
 * Model for the TreeTable instance that represents the current state of all
 * variables. It uses a tree structure.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class VariableModel extends AbstractTreeTableModel
{

    private final String[] CNAMES = {I18n.tr("variables.column.name"), I18n.tr("variables.column.value")};
    private VariableNode myRoot;
    private HashMap<String, String> lastUpdateVars = new HashMap<>();

    /**
     * Constructor without parameters that does the basic initialization of this
     * model.
     */
    public VariableModel()
    {
        super(null);
        myRoot = new VariableNode(new VariableNode[0], "root", "");
        super.root = myRoot;
    }

    /**
     * Updates the variables from the given parameter.
     *
     * @param variablesToUpdate the variables with their values, used to
     * update the existing ones
     * @return the variables with their former values that the update
     * changed/deleted
     */
    public HashMap<String, String> updateVariables(HashMap<String, String> variablesToUpdate)
    {
        lastUpdateVars = new HashMap<>(variablesToUpdate);

        myRoot.setHighlightFalse(this);
        HashMap<String, String> previousValues = myRoot.updateVariables(lastUpdateVars, this);
        //fireTreeStructureChanged(this, new Object[]{myRoot}, null, null);
        return previousValues;
    }

    /**
     * Deletes all the displayed variables and forgets the last update.
     */
    public void clearVariables()
    {
        lastUpdateVars = new HashMap<>();
        myRoot.clearChildren();
        fireTreeStructureChanged(this, new Object[]{myRoot}, null, null);

        /*
         * HashMap<String, String> u = new HashMap<>();
         * u.put("a", "100");
         * myRoot.updateVariables(u, this);
         * fireTreeNodesInserted(this, new Object[]{myRoot}, new int[]{0}, new
         * Object[]{myRoot.getChild(0)});
         */
    }

    /**
     * Returns the last variables with their values that were used to
     * update this model.
     *
     * @return the last variables with their values that were used to
     * update this model
     */
    public HashMap<String, String> getLastUpdateVars()
    {
        return lastUpdateVars;
    }

    @Override
    public int getColumnCount()
    {
        return CNAMES.length;
    }

    @Override
    public String getColumnName(int column)
    {
        return CNAMES[column];
    }

    @Override
    public Object getValueAt(Object node, int column)
    {
        if (column == 0) {
            return ((VariableNode) node).getNameFormated();
        } else {
            return ((VariableNode) node).getValue();
        }
    }

    @Override
    public Object getChild(Object node, int i)
    {
        return ((VariableNode) node).getChild(i);
    }

    @Override
    public int getChildCount(Object node)
    {
        return ((VariableNode) node).getChildCount();
    }

    @Override
    public Class getColumnClass(int col)
    {
        return col == 0 ? TreeTableModel.class : Object.class;
    }

}
