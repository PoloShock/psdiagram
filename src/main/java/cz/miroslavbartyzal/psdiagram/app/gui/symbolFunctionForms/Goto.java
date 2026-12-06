package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import java.util.LinkedHashMap;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;

/**
 * This class represents the form for editing the function of the Goto symbol -
 * break/continue/goto.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Goto extends AbstractSymbolFunctionForm
{

    /** the colour of the descriptions of the modes that aren't selected, the grey of the example descriptions */
    private static final String OTHER_MODE_COLOR = "#808080";
    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.GOTO.getInstance(null);
    private final JRadioButton jRadioButtonBreak = new JRadioButton("Break");
    private final JRadioButton jRadioButtonContinue = new JRadioButton("Continue");
    private final JRadioButton jRadioButtonGoto = new JRadioButton("Goto");

    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public Goto(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        jLabelDescription = new JLabel(describeModes());
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);
        buildForm();

        if (element.getSymbol().getCommands() != null) {
            switch (element.getSymbol().getCommands().get("mode")) {
                case "break":
                    jRadioButtonBreak.setSelected(true);
                    break;
                case "continue":
                    jRadioButtonContinue.setSelected(true);
                    break;
                default:
                    jRadioButtonGoto.setSelected(true);
                    break;
            }
            jLabelDescription.setText(describeModes());
        } else {
            jRadioButtonBreak.setSelected(true);
            modeChanged();
        }

        super.trimSize();
    }

    @Override
    void addDocumentListeners()
    {
    }

    @Override
    void generateValues()
    {
        if (jRadioButtonBreak.isSelected()) {
            generateBreakValues(super.getElement().getSymbol());
        } else if (jRadioButtonContinue.isSelected()) {
            generateContinueValues(super.getElement().getSymbol());
        } else if (jRadioButtonGoto.isSelected()) {
            generateGotoValues(super.getElement().getSymbol());
        }
    }

    /**
     * Generates the break function for the given symbol and also sets the default text
     * of the symbol.
     *
     * @param symbol the symbol to generate the values for
     */
    public static void generateBreakValues(Symbol symbol)
    {
        symbol.setDefaultValue("__\nBR\n__");

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("mode", "break");
        symbol.setCommands(commands);
    }

    /**
     * Generates the continue function for the given symbol and also sets the default
     * text of the symbol.
     *
     * @param symbol the symbol to generate the values for
     */
    public static void generateContinueValues(Symbol symbol)
    {
        symbol.setDefaultValue("__\nCT\n__");

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("mode", "continue");
        symbol.setCommands(commands);
    }

    /**
     * Generates goto for the given symbol and also sets the default text of the symbol.
     *
     * @param symbol the symbol to generate the values for
     */
    public static void generateGotoValues(Symbol symbol)
    {
        symbol.setDefaultValue(null);

        LinkedHashMap<String, String> commands = new LinkedHashMap<>();
        commands.put("mode", "goto");
        symbol.setCommands(commands);
    }

    /**
     * Builds the form: the symbol and the choice of the mode (break, continue or goto).
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder(I18n.tr("form.goto.title")));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);
        ButtonGroup modes = new ButtonGroup();
        for (JRadioButton mode : new JRadioButton[]{jRadioButtonBreak, jRadioButtonContinue, jRadioButtonGoto}) {
            modes.add(mode);
            mode.addActionListener(e -> modeChanged());
        }

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(Alignment.LEADING)
                                .addComponent(jRadioButtonBreak)
                                .addComponent(jRadioButtonContinue)
                                .addComponent(jRadioButtonGoto))
                        .addGap(0, 0, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonBreak)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonContinue)
                .addPreferredGap(RELATED)
                .addComponent(jRadioButtonGoto)
                .addContainerGap(373, Short.MAX_VALUE));
    }

    private void modeChanged()
    {
        jLabelDescription.setText(describeModes());
        super.setHasCommandsToSet(!jRadioButtonGoto.isSelected()); // goto takes its label from the symbol text
        generateValues();
        super.fireChangeEventToEditManager();
    }

    /**
     * The description of the three modes: the selected one in the text colour, the others greyed out. All three stay,
     * so the description keeps its height when the mode changes.
     *
     * @return the description as HTML
     */
    private String describeModes()
    {
        return "<html>" + describeMode("form.goto.description.break", jRadioButtonBreak)
                + describeMode("form.goto.description.continue", jRadioButtonContinue)
                + describeMode("form.goto.description.goto", jRadioButtonGoto) + "</html>";
    }

    private static String describeMode(String key, JRadioButton mode)
    {
        return mode.isSelected() ? "<div>" + I18n.tr(key) + "</div>"
                : "<div style=\"color: " + OTHER_MODE_COLOR + "\">"
                + SymbolMentions.colorMentions(I18n.tr(key), OTHER_MODE_COLOR) + "</div>";
    }

    @Override
    public void changedUpdate(DocumentEvent de)
    {
    }

    @Override
    public void insertUpdate(DocumentEvent de)
    {
    }

    @Override
    public void removeUpdate(DocumentEvent de)
    {
    }

    @Override
    public JTextField getJTextFieldToDispatchKeyEventsAt()
    {
        return null;
    }

}
