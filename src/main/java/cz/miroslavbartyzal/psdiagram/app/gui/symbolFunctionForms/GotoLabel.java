package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;

/**
 * This class represents the form for editing the function of the GotoLabel symbol (label).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class GotoLabel extends AbstractSymbolFunctionForm
{

    private final JLabel jLabelDescription;
    private final Symbol mySymbol = EnumSymbol.GOTOLABEL.getInstance(null);

    /**
     * Constructor that initializes this form.
     *
     * @param element the element this form concerns
     * @param flowchartEditManager the FlowchartEditManager that manages the edit
     * mode of the application
     * @param maxBalloonSizeCallback
     */
    public GotoLabel(LayoutElement element, FlowchartEditManager flowchartEditManager,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        super(element, flowchartEditManager);
        super.setHasCommandsToSet(false);
        /*
         * jLabelDescription = new JLabel("<html>"
         * + "- označuje cílové místo<br />skoku pro goto stejného<br />identifikátoru<br />"
         * + "- identifikátor se automa-<br />ticky přejímá z textu sym-<br />bolu"
         * + "</html>");
         */
        jLabelDescription = new JLabel("<html><p>"
                + "- označuje cílové místo skoku pro goto stejného identifikátoru<br />"
                + "- identifikátor se automaticky přejímá z textu symbolu"
                + "</p></html>");
        jLabelDescription.setFont(SettingsHolder.SMALLFONT_SYMBOLDESC);
        buildForm();
        super.trimSize();
    }

    @Override
    void addDocumentListeners()
    {
    }

    @Override
    void generateValues()
    {
    }

    /**
     * Builds the form: only the symbol with its description (the label is the symbol text).
     */
    private void buildForm()
    {
        setBorder(BorderFactory.createTitledBorder("<html>Spojka - návěští</html>"));
        JPanelSymbol jPanelSymbol = new JPanelSymbol(mySymbol, jLabelDescription);

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jPanelSymbol, DEFAULT_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(441, Short.MAX_VALUE));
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
