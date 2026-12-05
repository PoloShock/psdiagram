package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;
import static javax.swing.LayoutStyle.ComponentPlacement.UNRELATED;

import cz.miroslavbartyzal.psdiagram.app.codeImportExport.EnumSourceCode;
import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * This class represents the window "Import ze zdrojového kódu" (Import from source code), which generates a
 * flowchart from pasted source code.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class JFrameCodeImport extends JFrame
{

    private final MainWindow mainwindow;
    private final ButtonGroup buttonGroup = new ButtonGroup();
    private final JPanel jPanelCodes = new JPanel();
    private final JTextArea jTextAreaCode = new JTextArea();
    private final JButton jButtonGenerate = new JButton("Generuj diagram");

    /**
     * Creates a new JFrameCodeImport window.
     * <p/>
     * @param mainwindow
     */
    public JFrameCodeImport(MainWindow mainwindow)
    {
        this.mainwindow = mainwindow;

        buildWindow();

        for (EnumSourceCode enumSourceCode : EnumSourceCode.values()) {
            JRadioButton jRadioButton = new JRadioButton(enumSourceCode.getUniqueTextValue());
            jRadioButton.setActionCommand(enumSourceCode.name());
            jRadioButton.addActionListener(e -> {
                jTextAreaCode.setText(selectedLanguage().getGuideText());
                jTextAreaCode.setEnabled(true);
                jTextAreaCode.requestFocusInWindow();
            });
            buttonGroup.add(jRadioButton);
            jPanelCodes.add(jRadioButton);
        }

        super.setMinimumSize(super.getPreferredSize());
        jTextAreaCode.getDocument().addDocumentListener(new DocumentListener()
        {
            @Override
            public void insertUpdate(DocumentEvent de)
            {
                setGenerateEnabled();
            }

            @Override
            public void removeUpdate(DocumentEvent de)
            {
                setGenerateEnabled();
            }

            @Override
            public void changedUpdate(DocumentEvent de)
            {
                setGenerateEnabled();
            }
        });
        // a click or focus selects the whole guide text, so typing or pasting replaces it
        jTextAreaCode.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent me)
            {
                selectGuideText();
            }

            @Override
            public void mouseReleased(MouseEvent me)
            {
                selectGuideText();
            }
        });
        jTextAreaCode.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusGained(FocusEvent fe)
            {
                selectGuideText();
            }
        });
    }

    /**
     * Builds the window: the language choice and the description at the top, the source code below, and the
     * "Generuj diagram" (Generate flowchart) button at the bottom.
     */
    private void buildWindow()
    {
        setTitle("Import ze zdrojového kódu");
        setAlwaysOnTop(true);
        setType(Window.Type.UTILITY);

        JPanel jPanelTop = buildTopBlock();
        JPanel jPanelInput = buildInputBlock();
        JPanel jPanelButton = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        jButtonGenerate.setEnabled(false);
        jButtonGenerate.addActionListener(e -> generateFlowchart());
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
                                        .addComponent(jPanelInput, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(jPanelTop, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE))))
                .addContainerGap());
        mainLayout.setVerticalGroup(mainLayout.createSequentialGroup()
                .addComponent(jPanelTop, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelInput, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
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

        JLabel jLabelDescription = new JLabel("<html>\nTato funkce slouží k rychlému vygenerování vývojového diagramu z vloženého zdrojového kódu některého z podporovaných programovacích jazyků.<br /><br />\nSprávnost vygenerovaného diagramu není vždy stoprocentní, proto je doporučeno výsledný diagram ještě překontrolovat.\n</html>");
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
                        .addComponent(jPanelDescription, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanelCodes, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)));
        return jPanelTop;
    }

    /**
     * "Vstupní zdrojový kód" (Input source code): the code to convert.
     */
    private JPanel buildInputBlock()
    {
        jTextAreaCode.setColumns(20);
        jTextAreaCode.setRows(5);
        jTextAreaCode.setTabSize(3);
        jTextAreaCode.setEnabled(false);
        JScrollPane jScrollPaneCode = new JScrollPane(jTextAreaCode);
        jScrollPaneCode.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)

        JPanel jPanelInput = new JPanel();
        jPanelInput.setBorder(BorderFactory.createTitledBorder("<html>Vstupní zdrojový kód</html>"));
        GroupLayout layout = new GroupLayout(jPanelInput);
        jPanelInput.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneCode, Alignment.TRAILING, DEFAULT_SIZE, 525, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneCode, DEFAULT_SIZE, 178, Short.MAX_VALUE));
        return jPanelInput;
    }

    private EnumSourceCode selectedLanguage()
    {
        return EnumSourceCode.valueOf(buttonGroup.getSelection().getActionCommand());
    }

    private void selectGuideText()
    {
        if (jTextAreaCode.getText().equals(selectedLanguage().getGuideText())) {
            jTextAreaCode.selectAll();
        }
    }

    private void generateFlowchart()
    {
        super.setAlwaysOnTop(false); // in case generating the flowchart throws an errormessage
        EnumSourceCode language = selectedLanguage();
        Flowchart<LayoutSegment, LayoutElement> flowchart = language.getFlowchart(jTextAreaCode.getText());
        super.setAlwaysOnTop(true);

        if (flowchart != null) {
            super.setAlwaysOnTop(false);
            if (mainwindow.openGeneratedDiagram(flowchart)) {
                UsageStats.count(language == EnumSourceCode.JAVA ? UsageStats.IMPORT_JAVA : UsageStats.IMPORT_PASCAL);
                buttonGroup.clearSelection();
                jTextAreaCode.setEnabled(false);
                jTextAreaCode.setText("");
                super.setVisible(false);
            }
            super.setAlwaysOnTop(true);
        }
    }

    private void setGenerateEnabled()
    {
        if (jTextAreaCode.getText().equals("") || jTextAreaCode.getText().equals(
                selectedLanguage().getGuideText())) {
            jButtonGenerate.setEnabled(false);
        } else {
            jButtonGenerate.setEnabled(true);
        }
    }

}
