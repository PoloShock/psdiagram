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
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.ValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.VariableFilter;
import java.util.LinkedHashMap;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;

/**
 * This class represents the form for editing the function of the IO symbol.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class IO extends AbstractSymbolFunctionForm
{

    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.IO.getInstance(null);
    private final IOValidationListener validationListener = new IOValidationListener();
    private final JRadioButton jRadioButtonInput = new JRadioButton("Vstup");
    private final JRadioButton jRadioButtonOutput = new JRadioButton("Výstup");
    // input
    private final JLabel jLabelVar = new JLabel("Do proměnné:");
    private final JTextField jTextFieldVar = new WatermarkJTextField("kam uložit co uživatel napíše");
    // output
    private final JLabel jLabelValue = new JLabel("Hodnota pro výstup:");
    private final JTextField jTextFieldValue = new WatermarkJTextField("co uživateli zobrazit");
    private final JLabel jLabelExamplesTitle = new JLabel("Příklady:");
    private final JLabel jLabelExamples = new JLabel("<html>\n- A<br />\n- \"nějaký text\"<br />\n- \"hodnota A: \" + A<br />\n- \"A+B = \" + (A+B)<br />\n- pole[2][0]<br />\n</html>");

    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public IO(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        /*
         * jLabelDescription = new JLabel("<html>"
         * + "- vstup/výstup pomocí<br />dialogu<br />"
         * + "- v případě, že při vstupní<br />operaci cílová proměnná<br />neexistuje, bude vytvoře-<br />na"
         * + "</html>");
         */
        jLabelDescription = new JLabel("<html><p>"
                + "- vstup/výstup pomocí dialogu<br />"
                + "- v případě, že při vstupní operaci cílová proměnná neexistuje, bude vytvořena"
                + "</p></html>");
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);

        buildForm();

        jTextFieldVar.setFont(SettingsHolder.CODEFONT);
        jTextFieldValue.setFont(SettingsHolder.CODEFONT);
        jLabelExamples.setFont(SettingsHolder.SMALL_CODEFONT);

        if (element.getSymbol().getCommands() != null) {
            if (element.getSymbol().getCommands().containsKey("var")) {
                jTextFieldVar.setText(element.getSymbol().getCommands().get("var"));
                jRadioButtonInput.setSelected(true);
                setInputVisible();
            } else {
                jTextFieldValue.setText(element.getSymbol().getCommands().get("value"));
                jRadioButtonOutput.setSelected(true);
                setOutputVisible();
            }
        } else {
            jRadioButtonInput.setSelected(true);
            setInputVisible();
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

        if (jRadioButtonInput.isSelected()) {
            generateIValues(super.getElement().getSymbol(), var.trim());
        } else if (jRadioButtonOutput.isSelected()) {
            generateOValues(super.getElement().getSymbol(), value.trim());
        }
    }

    /**
     * Generates the input function command for the given symbol and also sets
     * the default text of the symbol.
     * <p/>
     * @param symbol the symbol to generate the values for
     * @param var the variable to store the input in
     */
    public static void generateIValues(Symbol symbol, String var)
    {
        if (!var.isEmpty()) {
            symbol.setDefaultValue(
                    AbstractSymbolFunctionForm.convertToPSDDisplayCommands(var) + " ←");
        } else {
            symbol.setDefaultValue(null);
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("var", var);
        symbol.setCommands(commands);
    }

    /**
     * Generates the output function command for the given symbol and also sets
     * the default text of the symbol
     * <p/>
     * @param symbol the symbol to generate the values for
     * @param value the value to send to the output
     */
    public static void generateOValues(Symbol symbol, String value)
    {
        if (!value.isEmpty()) {
            symbol.setDefaultValue(AbstractSymbolFunctionForm.convertToPSDDisplayCommands(
                    value) + " →");
        } else {
            symbol.setDefaultValue(null);
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("value", value);
        symbol.setCommands(commands);
    }
    
    public static boolean isIVarValid(String var) {
        return VariableFilter.isValid(var);
    }
    
    public static boolean isOValueValid(String value) {
        return ValueFilter.isValid(value);
    }

    private void setInputVisible()
    {
        jLabelValue.setVisible(false);
        jTextFieldValue.setVisible(false);
        jLabelExamplesTitle.setVisible(false);
        jLabelExamples.setVisible(false);
        jLabelVar.setVisible(true);
        jTextFieldVar.setVisible(true);
    }

    private void setOutputVisible()
    {
        jLabelValue.setVisible(true);
        jTextFieldValue.setVisible(true);
        jLabelExamplesTitle.setVisible(true);
        jLabelExamples.setVisible(true);
        jLabelVar.setVisible(false);
        jTextFieldVar.setVisible(false);
    }

    /**
     * Builds the form: the symbol, the choice between input and output, and the field of the chosen direction (the
     * input variable, or the output value with examples; the other one is hidden).
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder("<html>Vstup/Výstup</html>"));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);
        jTextFieldVar.setToolTipText("Proměnná, do které bude vstupní hodnota uložena.");
        jTextFieldValue.setToolTipText("<html>\nHodnota, která se má zobrazit na výstupu.<br />\nŘetězcovou hodnotu ohraničte uvozovkami, matematické operace závorkami.\n</html>");
        jLabelExamples.setVerticalAlignment(SwingConstants.TOP);

        ButtonGroup directions = new ButtonGroup();
        directions.add(jRadioButtonInput);
        directions.add(jRadioButtonOutput);
        jRadioButtonInput.addActionListener(e -> directionChanged());
        jRadioButtonOutput.addActionListener(e -> directionChanged());

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelVar, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelValue, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldValue)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelExamples, PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addComponent(jLabelExamplesTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldVar)
                .addComponent(jRadioButtonInput, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jRadioButtonOutput, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonInput)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonOutput)
                .addPreferredGap(UNRELATED)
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
                .addContainerGap(169, Short.MAX_VALUE));
    }

    private void directionChanged()
    {
        if (jRadioButtonInput.isSelected()) {
            setInputVisible();
        } else {
            setOutputVisible();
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
        if (jRadioButtonInput.isSelected()) {
            return jTextFieldVar;
        } else if (jRadioButtonOutput.isSelected()) {
            return jTextFieldValue;
        }
        return null;
    }

    private class IOValidationListener implements ValidationListener
    {

        @Override
        public void validationStateChanged()
        {
            if (jRadioButtonInput.isSelected()) {
                Boolean varValid = (Boolean) jTextFieldVar.getDocument().getProperty("commandValid");
                if (varValid == null) {
                    // validation not completed on every command yet
                    return;
                }
                IO.super.getElement().getSymbol().setCommandsValid(varValid);
            } else if (jRadioButtonOutput.isSelected()) {
                Boolean valueValid = (Boolean) jTextFieldValue.getDocument().getProperty(
                        "commandValid");
                if (valueValid == null) {
                    // validation not completed on every command yet
                    return;
                }
                IO.super.getElement().getSymbol().setCommandsValid(valueValid);
            }

            IO.super.getFlowchartEditManager().repaintJPanelDiagram();
        }

    }

}
