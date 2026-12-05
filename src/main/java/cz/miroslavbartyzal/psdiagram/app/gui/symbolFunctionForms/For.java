package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;
import static javax.swing.LayoutStyle.ComponentPlacement.UNRELATED;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.NoArrayVariableFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.NumericValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.VariableFilter;
import java.util.LinkedHashMap;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;

/**
 * This class represents the form for editing the function of the For symbol.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class For extends AbstractSymbolFunctionForm
{

    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.FOR.getInstance(null);
    private final ForValidationListener validationListener = new ForValidationListener();

    private final JRadioButton jRadioButtonFor = new JRadioButton(
            "<html>\nZadaný počet opakování<br />\n(cyklus for)\n</html>");
    private final JRadioButton jRadioButtonForeach = new JRadioButton(
            "<html>\nProjít všechny prvky pole<br />\n(cyklus for-each)\n</html>");
    private final WatermarkJTextField jTextFieldVar = new WatermarkJTextField("");
    // the for loop
    private final JPanel jPanelFor = new JPanel();
    private final JTextField jTextFieldFrom = new WatermarkJTextField("od kolika počítat");
    private final JTextField jTextFieldForTo = new WatermarkJTextField("do kolika počítat");
    private final JTextField jTextFieldIncrement = new JTextField("1");
    private final JLabel jLabelExamples1 = new JLabel(
            "<html>\n- I; 1; 10;1<br />\n- I; 10; 1;-1<br />\n- I; 0; pole.length-1;1\n</html>");
    // the for-each loop
    private final JPanel jPanelForeach = new JPanel();
    private final JTextField jTextFieldForeach = new WatermarkJTextField("pole, které procházet");
    private final JLabel jLabelExamples2 = new JLabel("<html>\n- prvek; pole<br />\n</html>");

    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public For(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        /*
         * jLabelDescription = new JLabel("<html>"
         * + "- hodnota proměnné cyklu<br />se postupně mění a je k<br />dispozici pro výpočty v tě-<br />le cyklu<br />"
         * + "- proměnné, vytvořené<br />uvnitř těla cyklu, existují<br />jen po dobu aktuální, pro-<br />bíhající smyčky"
         * + "</html>");
         */
        jLabelDescription = new JLabel("<html><p>"
                + "- hodnota proměnné cyklu se postupně mění a je k dispozici pro výpočty v těle cyklu");
        if (SettingsHolder.settings.isBlockScopeVariables()) {
            jLabelDescription.setText(
                    jLabelDescription.getText() + "<br />- proměnné, vytvořené uvnitř těla cyklu, existují jen po dobu aktuální, probíhající smyčky");
        }
        jLabelDescription.setText(jLabelDescription.getText() + "</p></html>");
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);

        buildForm();
        jTextFieldVar.setFont(SettingsHolder.CODEFONT);
        jTextFieldFrom.setFont(SettingsHolder.CODEFONT);
        jTextFieldForTo.setFont(SettingsHolder.CODEFONT);
        jTextFieldIncrement.setFont(SettingsHolder.CODEFONT);
        jTextFieldForeach.setFont(SettingsHolder.CODEFONT);
        jLabelExamples1.setFont(SettingsHolder.SMALL_CODEFONT);
        jLabelExamples2.setFont(SettingsHolder.SMALL_CODEFONT);

        if (element.getSymbol().getCommands() != null) {
            jTextFieldVar.setText(element.getSymbol().getCommands().get("var"));
            if (element.getSymbol().getCommands().containsKey("from")) {
                jTextFieldFrom.setText(element.getSymbol().getCommands().get("from"));
                jTextFieldForTo.setText(element.getSymbol().getCommands().get("to"));
                jTextFieldIncrement.setText(element.getSymbol().getCommands().get("inc"));
                jRadioButtonFor.setSelected(true);
                setForVisible();
            } else {
                jTextFieldForeach.setText(element.getSymbol().getCommands().get("array"));
                jRadioButtonForeach.setSelected(true);
                setForeachVisible();
            }
        } else {
            jRadioButtonFor.setSelected(true);
            setForVisible();
        }

        ((AbstractDocument) jTextFieldVar.getDocument()).setDocumentFilter(new NoArrayVariableFilter(jTextFieldVar, validationListener,
                        maxBalloonSizeCallback));
        ((AbstractDocument) jTextFieldFrom.getDocument()).setDocumentFilter(new NumericValueFilter(
                jTextFieldFrom, validationListener,
                maxBalloonSizeCallback));
        ((AbstractDocument) jTextFieldForTo.getDocument()).setDocumentFilter(new NumericValueFilter(
                jTextFieldForTo, validationListener,
                maxBalloonSizeCallback));
        ((AbstractDocument) jTextFieldIncrement.getDocument()).setDocumentFilter(new NumericValueFilter(jTextFieldIncrement, validationListener,
                        maxBalloonSizeCallback));
        ((AbstractDocument) jTextFieldForeach.getDocument()).setDocumentFilter(new VariableFilter(
                jTextFieldForeach, validationListener,
                maxBalloonSizeCallback));
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldVar);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldFrom);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldForTo);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldIncrement);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldForeach);
        addDocumentListeners();
        super.trimSize();
    }

    @Override
    void addDocumentListeners()
    {
        jTextFieldVar.getDocument().addDocumentListener(this);
        jTextFieldFrom.getDocument().addDocumentListener(this);
        jTextFieldForTo.getDocument().addDocumentListener(this);
        jTextFieldIncrement.getDocument().addDocumentListener(this);
        jTextFieldForeach.getDocument().addDocumentListener(this);
    }

    @Override
    void generateValues()
    {
        String var = "";
        String from = "";
        String to = "";
        String inc = "";
        String array = "";
        try {
            var = jTextFieldVar.getDocument().getText(0, jTextFieldVar.getDocument().getLength());
            from = jTextFieldFrom.getDocument().getText(0, jTextFieldFrom.getDocument().getLength());
            to = jTextFieldForTo.getDocument().getText(0, jTextFieldForTo.getDocument().getLength());
            inc = jTextFieldIncrement.getDocument().getText(0,
                    jTextFieldIncrement.getDocument().getLength());
            array = jTextFieldForeach.getDocument().getText(0,
                    jTextFieldForeach.getDocument().getLength());
        } catch (BadLocationException ex) {
        }

        if (jRadioButtonFor.isSelected()) {
            generateForValues(super.getElement().getSymbol(), var.trim(), from.trim(), to.trim(),
                    inc.trim());
        } else if (jRadioButtonForeach.isSelected()) {
            generateForeachValues(super.getElement().getSymbol(), var.trim(), array.trim());
        }
    }

    /**
     * Generates the given function commands of the for loop for the given symbol and also
     * sets the default text of the symbol.
     * <p/>
     * @param symbol the symbol to generate the values for
     * @param var the array variable
     * @param from start from
     * @param to count to
     * @param inc the increment
     */
    public static void generateForValues(Symbol symbol, String var, String from, String to,
            String inc)
    {
        if (!var.isEmpty() && !from.isEmpty() && !to.isEmpty() && !inc.isEmpty()) {
            boolean setIncToDef = false;
            if (!inc.equals("1")) {
                setIncToDef = true;
            }

            try {
                double dfrom = Double.parseDouble(from);
                double dto = Double.parseDouble(to);
                double dinc = Double.parseDouble(inc);

                if (dfrom > dto) {
                    if (dinc == -1) {
                        setIncToDef = false;
                    } else if (dinc == 1) {
                        setIncToDef = true;
                    }
                }
            } catch (NumberFormatException ex) {
            }

            symbol.setDefaultValue(
                    AbstractSymbolFunctionForm.convertToPSDDisplayCommands(var) + " ← "
                    + AbstractSymbolFunctionForm.convertToPSDDisplayCommands(from) + ".."
                    + AbstractSymbolFunctionForm.convertToPSDDisplayCommands(to));
            if (setIncToDef) {
                symbol.setDefaultValue(symbol.getDefaultValue() + "("
                        + AbstractSymbolFunctionForm.convertToPSDDisplayCommands(inc) + ")");
            }
        } else {
            symbol.setDefaultValue(null);
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("var", var);
        commands.put("from", from);
        commands.put("to", to);
        commands.put("inc", inc);
        symbol.setCommands(commands);
    }

    /**
     * Generates the given function commands of the for-each loop for the given symbol and also
     * sets the default text of the symbol.
     * <p/>
     * @param symbol the symbol to generate the values for
     * @param var the loop variable
     * @param array the array variable
     */
    public static void generateForeachValues(Symbol symbol, String var, String array)
    {
        if (!var.isEmpty() && !array.isEmpty()) {
            symbol.setDefaultValue(
                    AbstractSymbolFunctionForm.convertToPSDDisplayCommands(var) + " ← "
                    + AbstractSymbolFunctionForm.convertToPSDDisplayCommands(array) + "[]");
        } else {
            symbol.setDefaultValue(null);
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("var", var);
        commands.put("array", array);
        symbol.setCommands(commands);
    }
    
    public static boolean areValuesValid(String var, String from, String to, String inc)
    {
        return NoArrayVariableFilter.isValid(var) 
                && NumericValueFilter.isValid(from) 
                && NumericValueFilter.isValid(to)
                && NumericValueFilter.isValid(inc);
    }
    
    public static boolean areValuesValid(String var, String array) {
        return NoArrayVariableFilter.isValid(var) 
                && VariableFilter.isValid(array);
    }

    private void setForVisible()
    {
        jTextFieldVar.setWatermarkText("do které ukládat počítání");
        jPanelForeach.setVisible(false);
        jPanelFor.setVisible(true);
    }

    private void setForeachVisible()
    {
        jTextFieldVar.setWatermarkText("do které ukládat prvky pole");
        jPanelFor.setVisible(false);
        jPanelForeach.setVisible(true);
    }

    /**
     * Builds the form: the symbol, the choice between the for and the for-each loop, the loop variable, and below it
     * the fields of the chosen loop kind ({@link #buildForPanel()} or {@link #buildForeachPanel()}; only one of them is
     * visible).
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder("<html>Cyklus s pevným počtem opakování</html>"));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);
        JLabel jLabelVar = new JLabel("Proměnná cyklu:");
        jTextFieldVar.setToolTipText("<html>\nProměnná, do které bude ukládána aktuální hodnota probíhajícího cyklu.<br />\nV případě for cyklu se hodnota rovná aktuální hodnotě počítadla.<br />\nV případě for-each cyklu se hodnota rovná aktuálnímu prvku z daného pole.<br />\n</html>");

        ButtonGroup loopKinds = new ButtonGroup();
        loopKinds.add(jRadioButtonFor);
        loopKinds.add(jRadioButtonForeach);
        jRadioButtonFor.addActionListener(e -> loopKindChanged());
        jRadioButtonForeach.addActionListener(e -> loopKindChanged());
        buildForPanel();
        buildForeachPanel();

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelVar, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldVar)
                .addComponent(jRadioButtonFor, DEFAULT_SIZE, 159, Short.MAX_VALUE)
                .addComponent(jRadioButtonForeach)
                .addComponent(jPanelFor, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelForeach, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonFor, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonForeach, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jLabelVar)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldVar, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelFor, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelForeach, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));
    }

    /**
     * The fields of the for loop: "Začít od", "Počítat do (včetně)", "Inkrement" (Start from, Count to (inclusive),
     * Increment) and examples.
     */
    private void buildForPanel()
    {
        String rangeToolTip = "<html>\nCyklus inkrementuje (navyšuje) počáteční číselnou hodnotu vždy o hodnotu inkrementu,<br />\ndokud není dosažena maximální stanovená hodnota - tím cyklus končí.\n</html>";
        JLabel jLabelFrom = new JLabel("Začít od:");
        jTextFieldFrom.setToolTipText(rangeToolTip);
        JLabel jLabelTo = new JLabel("Počítat do (včetně):");
        jTextFieldForTo.setToolTipText(rangeToolTip);
        JLabel jLabelIncrement = new JLabel("Inkrement:");
        jTextFieldIncrement.setToolTipText("<html>\nNejčastěji se používá inkrement 1. Pro dekrementaci použijte zápornou hodnotu.\n</html>");
        JLabel jLabelExamplesTitle = new JLabel("Příklady:");
        jLabelExamples1.setVerticalAlignment(SwingConstants.TOP);

        GroupLayout layout = new GroupLayout(jPanelFor);
        jPanelFor.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelFrom, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldFrom)
                .addComponent(jLabelTo, DEFAULT_SIZE, 206, Short.MAX_VALUE)
                .addComponent(jTextFieldForTo)
                .addComponent(jLabelExamplesTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelExamples1, PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addComponent(jLabelIncrement, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldIncrement));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jLabelFrom)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldFrom, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jLabelTo)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldForTo, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jLabelIncrement)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldIncrement, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jLabelExamplesTitle)
                .addPreferredGap(RELATED)
                .addComponent(jLabelExamples1, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));
    }

    /**
     * The fields of the for-each loop: "Proměnná pole" (Array variable) and examples.
     */
    private void buildForeachPanel()
    {
        JLabel jLabelArray = new JLabel("Proměnná pole:");
        JLabel jLabelExamplesTitle = new JLabel("Příklady:");
        jLabelExamples2.setVerticalAlignment(SwingConstants.TOP);

        GroupLayout layout = new GroupLayout(jPanelForeach);
        jPanelForeach.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelArray, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldForeach)
                .addComponent(jLabelExamplesTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelExamples2, PREFERRED_SIZE, 0, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jLabelArray)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldForeach, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jLabelExamplesTitle)
                .addPreferredGap(RELATED)
                .addComponent(jLabelExamples2, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));
    }

    private void loopKindChanged()
    {
        if (jRadioButtonFor.isSelected()) {
            setForVisible();
        } else {
            setForeachVisible();
        }
        super.trimSize();
        generateValues();
        validationListener.validationStateChanged();
        super.fireChangeEventToEditManager();
    }

    @Override
    public void changedUpdate(DocumentEvent de)
    {
    }

    /**
     * Automatically generates the values from the filled-in symbol function and
     * notifies the FlowchartEditManager about this event.
     *
     * @param de the new event of a function change
     */
    @Override
    public void insertUpdate(DocumentEvent de)
    {
        generateValues();
        super.fireChangeEventToEditManager();
    }

    /**
     * Automatically generates the values from the filled-in symbol function and
     * notifies the FlowchartEditManager about this event.
     *
     * @param de the new event of a function change
     */
    @Override
    public void removeUpdate(DocumentEvent de)
    {
        generateValues();
        super.fireChangeEventToEditManager();
    }

    @Override
    public JTextField getJTextFieldToDispatchKeyEventsAt()
    {
        return jTextFieldVar;
    }

    private class ForValidationListener implements ValidationListener
    {

        @Override
        public void validationStateChanged()
        {
            Boolean varValid = (Boolean) jTextFieldVar.getDocument().getProperty("commandValid");
            if (jRadioButtonFor.isSelected()) {
                Boolean fromValid = (Boolean) jTextFieldFrom.getDocument().getProperty(
                        "commandValid");
                Boolean toValid = (Boolean) jTextFieldForTo.getDocument().getProperty("commandValid");
                Boolean incValid = (Boolean) jTextFieldIncrement.getDocument().getProperty(
                        "commandValid");
                if (varValid == null || fromValid == null || toValid == null || incValid == null) {
                    // validation not completed on every command yet
                    return;
                }

                if (varValid && fromValid && toValid && incValid) {
                    For.super.getElement().getSymbol().setCommandsValid(true);
                } else {
                    For.super.getElement().getSymbol().setCommandsValid(false);
                }
            } else if (jRadioButtonForeach.isSelected()) {
                Boolean arrayValid = (Boolean) jTextFieldForeach.getDocument().getProperty(
                        "commandValid");
                if (varValid == null || arrayValid == null) {
                    // validation not completed on every command yet
                    return;
                }

                if (varValid && arrayValid) {
                    For.super.getElement().getSymbol().setCommandsValid(true);
                } else {
                    For.super.getElement().getSymbol().setCommandsValid(false);
                }
            }

            For.super.getFlowchartEditManager().repaintJPanelDiagram();
        }

    }

}
