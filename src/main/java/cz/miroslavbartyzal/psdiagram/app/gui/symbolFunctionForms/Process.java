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
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.ValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.VariableFilter;
import java.util.LinkedHashMap;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;

/**
 * This class represents the form for editing the function of the Process symbol.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Process extends AbstractSymbolFunctionForm
{

    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.PROCESS.getInstance(null);
    private final ProcessValidationListener validationListener = new ProcessValidationListener();
    private final JTextField jTextFieldVar = new WatermarkJTextField("do jaké proměnné ukládat");
    private final JTextField jTextFieldValue = new WatermarkJTextField("co uložit");
    private final JLabel jLabelExamples = new JLabel("<html>\n- A; 0<br />\n- B; B + A<br />\n- D; A // 5<br />\n- A; Math.sqrt(A*2)<br />\n- A; Math.floor(<br />Math.random()*10)+1<br />\n- A; B % C<br />\n- C; \"text\"<br />\n- C; \"hodnota A: \" + A<br />\n- A; \"B na druhou: \" + Math.pow(B,2)<br />\n- A; \"retezec\"[2]<br />\n- D; false<br />\n- pole; [1, 2, 3]<br />\n- pole[3]; 4<br />\n- pole[pole.length]; 5<br />\n- E; pole[2][0]<br />\n</html>");

    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public Process(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        /*
         * jLabelDescription = new JLabel("<html>"
         * + "- přiřazení hodnoty do pro-<br />měnné<br />"
         * + "- v případě, že proměnná<br />neexistuje, bude vytvoře-<br />na"
         * + "</html>");
         */
        jLabelDescription = new JLabel("<html><p>"
                + "- přiřazení hodnoty do proměnné<br />"
                + "- v případě, že proměnná neexistuje, bude vytvořena"
                + "</p></html>");
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);
        buildForm();

        jTextFieldVar.setFont(SettingsHolder.CODEFONT);
        jTextFieldValue.setFont(SettingsHolder.CODEFONT);
        jLabelExamples.setFont(SettingsHolder.SMALL_CODEFONT);

        if (element.getSymbol().getCommands() != null) {
            jTextFieldVar.setText(element.getSymbol().getCommands().get("var"));
            jTextFieldValue.setText(element.getSymbol().getCommands().get("value"));
        }

        ((AbstractDocument) jTextFieldVar.getDocument()).setDocumentFilter(new VariableFilter(
                jTextFieldVar, validationListener, maxBalloonSizeCallback));
        ((AbstractDocument) jTextFieldValue.getDocument()).setDocumentFilter(new ValueFilter(
                jTextFieldValue, validationListener, maxBalloonSizeCallback));
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldVar);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldValue);
        addDocumentListeners();
        super.trimSize();
    }

    @Override
    void addDocumentListeners()
    {
        jTextFieldVar.getDocument().addDocumentListener(this);
        jTextFieldValue.getDocument().addDocumentListener(this);
    }

    @Override
    void generateValues()
    {
        String var = "";
        String value = "";
        try {
            var = jTextFieldVar.getDocument().getText(0, jTextFieldVar.getDocument().getLength());
            value = jTextFieldValue.getDocument().getText(0,
                    jTextFieldValue.getDocument().getLength());
        } catch (BadLocationException ex) {
        }

        generateValues(super.getElement().getSymbol(), var.trim(), value.trim());
    }

    /**
     * Generates the given function commands for the given symbol and also sets
     * the default text of the symbol.
     * 
     * @param symbol the symbol to generate the values for
     * @param var the variable to work with
     * @param value the value to store in the variable
     */
    public static void generateValues(Symbol symbol, String var, String value)
    {
        if (!var.isEmpty() && !value.isEmpty()) {
            symbol.setDefaultValue(
                    AbstractSymbolFunctionForm.convertToPSDDisplayCommands(var) + " ← "
                    + AbstractSymbolFunctionForm.convertToPSDDisplayCommands(value));
        } else {
            symbol.setDefaultValue(null);
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("var", var);
        commands.put("value", value);
        symbol.setCommands(commands);
    }
    
    public static boolean areValuesValid(String var, String value) {
        return VariableFilter.isValid(var) 
                && ValueFilter.isValid(value);
    }

    /**
     * Builds the form: the symbol, the variable, the value and examples.
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder("<html>Zpracování</html>"));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);
        JLabel jLabelVar = new JLabel("Proměnná:");
        jTextFieldVar.setToolTipText("Proměnná, do které se uloží hodnota níže.");
        JLabel jLabelValue = new JLabel("Hodnota:");
        jTextFieldValue.setToolTipText("<html>\nHodnota, která se uloží do proměnné výše.<br />\nŘetězcovou hodnotu ohraničte uvozovkami.\n</html>");
        JLabel jLabelExamplesTitle = new JLabel("Příklady:");
        jLabelExamples.setVerticalAlignment(SwingConstants.TOP);

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelVar, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelValue, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldValue)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelExamples)
                .addComponent(jLabelExamplesTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldVar));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jLabelVar)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldVar, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jLabelValue)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldValue, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jLabelExamplesTitle)
                .addPreferredGap(RELATED)
                .addComponent(jLabelExamples, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));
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

    private class ProcessValidationListener implements ValidationListener
    {

        @Override
        public void validationStateChanged()
        {
            Boolean varValid = (Boolean) jTextFieldVar.getDocument().getProperty("commandValid");
            Boolean valueValid = (Boolean) jTextFieldValue.getDocument().getProperty("commandValid");
            if (varValid == null || valueValid == null) {
                // validation not completed on every command yet
                return;
            }

            if (varValid && valueValid) {
                Process.super.getElement().getSymbol().setCommandsValid(true);
            } else {
                Process.super.getElement().getSymbol().setCommandsValid(false);
            }

            Process.super.getFlowchartEditManager().repaintJPanelDiagram();
        }

    }

}
