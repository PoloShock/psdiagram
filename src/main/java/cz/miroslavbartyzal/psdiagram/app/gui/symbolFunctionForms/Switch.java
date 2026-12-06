package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;
import static javax.swing.LayoutStyle.ComponentPlacement.UNRELATED;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.ConstantFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.NoArrayVariableFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.VariableFilter;
import java.awt.Dimension;
import java.awt.Color;
import java.awt.LayoutManager;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;

/**
 * This class represents the form for editing the function of the Switch
 * symbol.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Switch extends AbstractSymbolFunctionForm
{

    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.SWITCH.getInstance(null);
    private JTextField[] jTextFieldSegments;
    private final SwitchValidationListener validationListener = new SwitchValidationListener();
    private final MaxBalloonSizeCallback maxBalloonSizeCallback;
    private final JTextField jTextFieldConditionVar = new WatermarkJTextField(I18n.tr("form.switch.var.watermark"));
    private ExamplesPanel jPanelExamples;


    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public Switch(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        this.maxBalloonSizeCallback = maxBalloonSizeCallback;
        jLabelDescription = new JLabel("<html><p>" + I18n.tr("form.switch.description") + "</p></html>");
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);
        buildForm();

        jTextFieldConditionVar.setFont(SettingsHolder.CODEFONT);

        if (element.getSymbol().getCommands() != null) {
            jTextFieldConditionVar.setText(element.getSymbol().getCommands().get("conditionVar"));
            for (int i = 0; i < jTextFieldSegments.length; i++) {
                jTextFieldSegments[i].setText(element.getSymbol().getCommands().get("" + (i + 1)));
            }
        }

        ((AbstractDocument) jTextFieldConditionVar.getDocument()).setDocumentFilter(new VariableFilter(jTextFieldConditionVar, validationListener,
                        maxBalloonSizeCallback));
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldConditionVar);
        addDocumentListeners();
        super.trimSize();
    }

    @Override
    void addDocumentListeners()
    {
        jTextFieldConditionVar.getDocument().addDocumentListener(this);
        for (JTextField jTextField : jTextFieldSegments) {
            jTextField.getDocument().addDocumentListener(this);
        }
    }

    @Override
    void generateValues()
    {
        String conditionVar = "";
        String[] segmentConstants = new String[jTextFieldSegments.length];
        try {
            conditionVar = jTextFieldConditionVar.getDocument().getText(0,
                    jTextFieldConditionVar.getDocument().getLength());
            for (int i = 0; i < jTextFieldSegments.length; i++) {
                segmentConstants[i] = jTextFieldSegments[i].getDocument().getText(0,
                        jTextFieldSegments[i].getDocument().getLength()).trim();
            }
        } catch (BadLocationException ex) {
        }

        generateValues(super.getElement(), conditionVar.trim(), segmentConstants);
    }

    /**
     * Generates the given function commands for the symbol of the given element and also sets
     * the default text of the symbol.
     * <p/>
     * @param element the element to generate the values for
     * @param conditionVar the variable this Switch command concerns
     * @param segmentConstants the constants of the individual branches of this symbol
     */
    public static void generateValues(LayoutElement element, String conditionVar,
            String[] segmentConstants)
    {
        boolean setDefaultDescripton = !conditionVar.isEmpty() && segmentConstants.length == element.getInnerSegmentsCount() - 1;
        if (setDefaultDescripton) {
            for (String segmentConstant : segmentConstants) {
                if (segmentConstant.isEmpty()) {
                    setDefaultDescripton = false;
                    break;
                }
            }
        }

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        if (setDefaultDescripton) {
            element.getSymbol().setDefaultValue(
                    AbstractSymbolFunctionForm.convertToPSDDisplayCommands(conditionVar) + "?");
        } else {
            element.getSymbol().setDefaultValue("");
        }
        commands.put("conditionVar", conditionVar);
        for (int i = 0; i < segmentConstants.length; i++) {
            if (setDefaultDescripton) {
                element.getInnerSegment(i + 1).setDefaultDescripton(segmentConstants[i]);
            } else {
                element.getInnerSegment(i + 1).setDefaultDescripton(null);
            }
            commands.put("" + (i + 1), segmentConstants[i]);
        }
        element.getSymbol().setCommands(commands);
    }
    
    public static boolean areValuesValid(String conditionVar, Collection<String> segmentConstants) {
        for (String segmentConstant : segmentConstants) {
            if (!ConstantFilter.isValid(segmentConstant)) {
                return false;
            }
        }
        return VariableFilter.isValid(conditionVar);
    }

    /**
     * Builds the form: the symbol, the input variable, one constant field per branch (except the else branch) and
     * examples.
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder(I18n.tr("form.switch.title")));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);
        JLabel jLabelConditionVar = new JLabel(I18n.tr("form.switch.var"));
        JPanelSegments jPanelSegments = new JPanelSegments(super.getElement());
        jPanelSegments.setPreferredSize(new Dimension(20, 20)); // raised to the panel's minimum size
        JLabel jPanelExamplesTitle = new JLabel(I18n.tr("form.examples"));
        // the variable has one colour, every branch value another
        Color[] colors = new Color[jTextFieldSegments.length + 1];
        Arrays.fill(colors, ExamplesPanel.FIELD_COLORS[1]);
        colors[0] = ExamplesPanel.FIELD_COLORS[0];
        JTextField[] fields = new JTextField[colors.length];
        fields[0] = jTextFieldConditionVar;
        System.arraycopy(jTextFieldSegments, 0, fields, 1, jTextFieldSegments.length);
        jPanelExamples = new ExamplesPanel(I18n.tr("form.switch.examples"), "; ", colors, fields);
        jPanelExamples.markLabel(jLabelConditionVar, 0);
        for (JLabel jLabelSegment : jPanelSegments.jLabelSegments) {
            jPanelExamples.markLabel(jLabelSegment, 1);
        }

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelExamples, PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addComponent(jPanelExamplesTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jTextFieldConditionVar)
                .addComponent(jPanelSegments, DEFAULT_SIZE, 159, Short.MAX_VALUE)
                .addComponent(jLabelConditionVar, Alignment.TRAILING, DEFAULT_SIZE, 159, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jLabelConditionVar)
                .addPreferredGap(RELATED)
                .addComponent(jTextFieldConditionVar, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelSegments, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jPanelExamplesTitle)
                .addPreferredGap(RELATED)
                .addComponent(jPanelExamples, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(213, Short.MAX_VALUE));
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
        return jTextFieldConditionVar;
    }

    private class JPanelSegments extends JPanel
    {

        private int minWidth = 0;
        private int minHeight = 0;
        private final int componentPadding = 5;
        private final JLabel[] jLabelSegments;

        public JPanelSegments(LayoutElement element)
        {
            super.setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
            jTextFieldSegments = new JTextField[element.getInnerSegmentsCount() - 1];
            jLabelSegments = new JLabel[jTextFieldSegments.length];

            for (int i = 0; i < jTextFieldSegments.length; i++) {
                JLabel jLabel = new JLabel(I18n.tr("form.switch.branchConstant", i + 1));
                jLabelSegments[i] = jLabel;
                jLabel.setSize(jLabel.getPreferredSize());
                jLabel.setAlignmentX(0);
                if (jLabel.getSize().width > minWidth) {
                    minWidth = jLabel.getSize().width;
                }
                //jLabel.setBounds(0, minHeight, jLabel.getSize().width, jLabel.getSize().height);
                super.add(jLabel);
                super.add(Box.createRigidArea(new Dimension(0, componentPadding)));
                minHeight += jLabel.getSize().height + componentPadding;

                jTextFieldSegments[i] = new WatermarkJTextField(I18n.tr("form.switch.branchConstant.watermark"));
                jTextFieldSegments[i].setSize(jTextFieldSegments[i].getPreferredSize());
                jTextFieldSegments[i].setAlignmentX(0);
                jTextFieldSegments[i].setFont(SettingsHolder.CODEFONT);
                ((AbstractDocument) jTextFieldSegments[i].getDocument()).setDocumentFilter(new ConstantFilter(jTextFieldSegments[i], validationListener,
                                maxBalloonSizeCallback));
                AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextFieldSegments[i]);
                //jTextFieldSegments[i].setBounds(0, minHeight, minWidth, jTextFieldSegments[i].getSize().height);
                super.add(jTextFieldSegments[i]);
                minHeight += jTextFieldSegments[i].getSize().height;
                if (i + 1 < jTextFieldSegments.length) { //it will repeat again
                    super.add(Box.createRigidArea(new Dimension(0, componentPadding)));
                    minHeight += componentPadding;
                }
            }

            Dimension dim = new Dimension(minWidth, minHeight);
            super.setMinimumSize(dim);
        }

        @Override
        public void setMinimumSize(Dimension dmnsn)
        { // it has to be ensured that the component isn't smaller than the minimum values
            super.setMinimumSize(new Dimension(minWidth, minHeight));
        }

        @Override
        public void setPreferredSize(Dimension dmnsn)
        { // it has to be ensured that the symbol is always initialized and the preferedsize isn't smaller than the minimum values
            if (dmnsn.width < minWidth) {
                dmnsn.width = minWidth;
            }
            if (dmnsn.height < minHeight) {
                dmnsn.height = minHeight;
            }
            /*
             * for (JTextField jTextField: jTextFieldSegments) {
             * jTextField.setPreferredSize(new Dimension(dmnsn.width,
             * jTextField.getSize().height));
             * }
             */
            super.setPreferredSize(dmnsn);
        }

        @Override
        public void setLayout(LayoutManager lm)
        {
        }

    }

    private class SwitchValidationListener implements ValidationListener
    {

        @Override
        public void validationStateChanged()
        {
            Boolean varValid = (Boolean) jTextFieldConditionVar.getDocument().getProperty(
                    "commandValid");
            if (varValid == null) {
                return;
            } else if (!varValid) {
                Switch.super.getElement().getSymbol().setCommandsValid(false);
                Switch.super.getFlowchartEditManager().repaintJPanelDiagram();
                return;
            }
            // varValid is true
            for (JTextField jTextFieldSegment : jTextFieldSegments) {
                Boolean segmentValid = (Boolean) jTextFieldSegment.getDocument().getProperty(
                        "commandValid");
                if (segmentValid == null) {
                    return;
                } else if (!segmentValid) {
                    Switch.super.getElement().getSymbol().setCommandsValid(false);
                    Switch.super.getFlowchartEditManager().repaintJPanelDiagram();
                    return;
                }
            }
            
            Switch.super.getElement().getSymbol().setCommandsValid(true);
            Switch.super.getFlowchartEditManager().repaintJPanelDiagram();
        }

    }

}
