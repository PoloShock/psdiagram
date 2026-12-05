package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;

import cz.miroslavbartyzal.psdiagram.app.debug.function.variables.VariableModel;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.gui.treeTable.JTreeTable;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JViewport;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeCellRenderer;

/**
 * This class wraps the TreeTable component, i.e. a combination of a tree and
 * a table, for showing the list of variables.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class JPanelVariables extends JPanel
{

    private final VariableModel variableModel = new VariableModel();
    private final JTreeTable jTreeTable = new JTreeTable(variableModel);

    /**
     * Creates a new JPanelVariables panel: one tab "Variables" with the tree table.
     */
    public JPanelVariables()
    {
        JScrollPane jScrollPaneVariables = new JScrollPane(jTreeTable);
        jScrollPaneVariables.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
        JPanel jPanelVariables = new JPanel();
        GroupLayout panelLayout = new GroupLayout(jPanelVariables);
        jPanelVariables.setLayout(panelLayout);
        panelLayout.setHorizontalGroup(panelLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneVariables, DEFAULT_SIZE, 350, Short.MAX_VALUE));
        panelLayout.setVerticalGroup(panelLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneVariables, DEFAULT_SIZE, 367, Short.MAX_VALUE));

        JTabbedPane jTabbedPaneVariables = new JTabbedPane();
        jTabbedPaneVariables.setFocusable(false);
        jTabbedPaneVariables.addTab(I18n.tr("variables.title"), jPanelVariables);

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING).addComponent(jTabbedPaneVariables));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING).addComponent(jTabbedPaneVariables));

        jTreeTable.getTree().setRootVisible(false);
        jTreeTable.setFocusable(false);
        TreeCellRenderer tcr = jTreeTable.getTree().getCellRenderer();
        if (tcr instanceof DefaultTreeCellRenderer) {
            DefaultTreeCellRenderer dtcr = ((DefaultTreeCellRenderer) tcr);
            dtcr.setLeafIcon(new ImageIcon(getClass().getResource("/img/variables/16-Variable.png")));
            dtcr.setOpenIcon(new ImageIcon(getClass().getResource("/img/variables/16-Array.png")));
            dtcr.setClosedIcon(new ImageIcon(getClass().getResource("/img/variables/16-Array.png")));
        }
    }

    /**
     * Returns the model of the TreeTable instance that shows the list of variables.
     * <p/>
     * @return the model of the TreeTable instance that shows the list of variables
     */
    public VariableModel getVariableModel()
    {
        return variableModel;
    }

}
