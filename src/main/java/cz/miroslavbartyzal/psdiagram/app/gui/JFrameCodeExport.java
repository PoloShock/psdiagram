package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;
import static javax.swing.LayoutStyle.ComponentPlacement.UNRELATED;

import cz.miroslavbartyzal.psdiagram.app.codeImportExport.EnumSourceCode;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.SwingConstants;

/**
 * This class represents the window "Export do zdrojového kódu" (Export to source code), which converts the
 * flowchart to source code.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class JFrameCodeExport extends JFrame
{

    private final MainWindow mainwindow;
    private final ButtonGroup buttonGroup = new ButtonGroup();
    private final JPanel jPanelCodes = new JPanel();
    private final JTextArea jTextAreaCode = new JTextArea();
    private final JButton jButtonGenerate = new JButton("Generuj kód");

    /**
     * Creates a new JFrameCodeExport window.
     */
    public JFrameCodeExport(MainWindow mainwindow)
    {
        this.mainwindow = mainwindow;

        buildWindow();

        for (EnumSourceCode enumSourceCode : EnumSourceCode.values()) {
            JRadioButton jRadioButton = new JRadioButton(enumSourceCode.getUniqueTextValue());
            jRadioButton.setActionCommand(enumSourceCode.name());
            jRadioButton.addActionListener(e -> jButtonGenerate.setEnabled(true));
            buttonGroup.add(jRadioButton);
            jPanelCodes.add(jRadioButton);
        }

        super.setMinimumSize(super.getPreferredSize());
    }

    /**
     * If the parameter is false, it deletes the exported text and sets the right enabled state
     * of the right buttons.
     */
    @Override
    public void setVisible(boolean bln)
    {
        super.setVisible(bln);
        if (!bln) {
            buttonGroup.clearSelection();
            jTextAreaCode.setEnabled(false);
            jTextAreaCode.setText("");
            jButtonGenerate.setEnabled(false);
        }
    }

    /**
     * Builds the window: the language choice and the description at the top, the generated code below, and the
     * "Generuj kód" (Generate code) button at the bottom.
     */
    private void buildWindow()
    {
        setTitle("Export do zdrojového kódu");
        setAlwaysOnTop(true);
        setType(Window.Type.UTILITY);

        JPanel jPanelTop = buildTopBlock();
        JPanel jPanelOutput = buildOutputBlock();
        JPanel jPanelButton = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        jButtonGenerate.setEnabled(false);
        jButtonGenerate.addActionListener(e -> generateCode());
        jPanelButton.add(jButtonGenerate);

        JPanel jPanelMain = new JPanel();
        GroupLayout mainLayout = new GroupLayout(jPanelMain);
        jPanelMain.setLayout(mainLayout);
        mainLayout.setHorizontalGroup(mainLayout.createSequentialGroup()
                .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                        .addComponent(jPanelButton, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(mainLayout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                                        .addComponent(jPanelOutput, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(jPanelTop, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE))))
                .addContainerGap());
        mainLayout.setVerticalGroup(mainLayout.createSequentialGroup()
                .addComponent(jPanelTop, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelOutput, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelButton, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap());

        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelMain, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelMain, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));

        pack();
    }

    /**
     * "Volba programovacího jazyka" (Choice of the programming language; the radio buttons are added by the
     * constructor) next to "Popis funkce" (Description of the function).
     */
    private JPanel buildTopBlock()
    {
        jPanelCodes.setBorder(BorderFactory.createTitledBorder("<html>Volba programovacího jazyka</html>"));
        jPanelCodes.setMinimumSize(new Dimension(150, 0));
        jPanelCodes.setPreferredSize(new Dimension(150, 42));
        jPanelCodes.setLayout(new BoxLayout(jPanelCodes, BoxLayout.PAGE_AXIS));

        JLabel jLabelDescription = new JLabel("<html>\nTato funkce slouží k přepisu vývojového diagramu do zdrojového kódu vybraného programovacího jazyka.<br /><br />\nSprávnost vygenerovaného zdrojového kódu není vždy stoprocentní, je proto doporučeno výsledný kód ještě překontrolovat.\n</html>");
        jLabelDescription.setVerticalAlignment(SwingConstants.TOP);
        JPanel jPanelDescription = new JPanel();
        jPanelDescription.setBorder(BorderFactory.createTitledBorder("<html>Popis funkce</html>"));
        GroupLayout descriptionLayout = new GroupLayout(jPanelDescription);
        jPanelDescription.setLayout(descriptionLayout);
        descriptionLayout.setHorizontalGroup(descriptionLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelDescription, PREFERRED_SIZE, 0, Short.MAX_VALUE));
        descriptionLayout.setVerticalGroup(descriptionLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelDescription, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));

        JPanel jPanelTop = new JPanel();
        GroupLayout layout = new GroupLayout(jPanelTop);
        jPanelTop.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addComponent(jPanelCodes, PREFERRED_SIZE, 156, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jPanelDescription, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(Alignment.LEADING, false)
                        .addComponent(jPanelDescription, DEFAULT_SIZE, 90, Short.MAX_VALUE)
                        .addComponent(jPanelCodes, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)));
        return jPanelTop;
    }

    /**
     * "Výstupní zdrojový kód" (Output source code): the generated code.
     */
    private JPanel buildOutputBlock()
    {
        jTextAreaCode.setColumns(20);
        jTextAreaCode.setRows(5);
        jTextAreaCode.setTabSize(3);
        jTextAreaCode.setEnabled(false);
        JScrollPane jScrollPaneCode = new JScrollPane(jTextAreaCode);
        jScrollPaneCode.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)

        JPanel jPanelOutput = new JPanel();
        jPanelOutput.setBorder(BorderFactory.createTitledBorder("<html>Výstupní zdrojový kód</html>"));
        GroupLayout layout = new GroupLayout(jPanelOutput);
        jPanelOutput.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneCode, Alignment.TRAILING, DEFAULT_SIZE, 537, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneCode, DEFAULT_SIZE, 248, Short.MAX_VALUE));
        return jPanelOutput;
    }

    private void generateCode()
    {
        String name;
        File actualFlowchartFile = SettingsHolder.settings.getActualFlowchartFile();
        if (actualFlowchartFile != null) {
            name = actualFlowchartFile.getName().substring(0, actualFlowchartFile.getName().lastIndexOf('.'));
        } else {
            name = "Bez_nazvu";
        }
        super.setAlwaysOnTop(false); // in case generating the flowchart throws a warning message
        EnumSourceCode language = EnumSourceCode.valueOf(buttonGroup.getSelection().getActionCommand());
        String sourceCode = language.getSourceCode(
                mainwindow.getFlowchartLayout().getFlowchart(), name, SettingsHolder.settings.isBlockScopeVariables());
        super.setAlwaysOnTop(true);
        if (sourceCode != null && !sourceCode.isEmpty()) {
            UsageStats.count(language == EnumSourceCode.JAVA ? UsageStats.EXPORT_JAVA : UsageStats.EXPORT_PASCAL);
            jTextAreaCode.setEnabled(true);
            jTextAreaCode.setText(sourceCode);
        }
    }

}
