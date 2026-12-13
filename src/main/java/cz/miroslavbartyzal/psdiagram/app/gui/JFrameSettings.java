package cz.miroslavbartyzal.psdiagram.app.gui;

import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.Win32Exception;
import com.sun.jna.platform.win32.WinReg;
import cz.miroslavbartyzal.psdiagram.app.global.FileAssociation;
import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.StartCommands;
import cz.miroslavbartyzal.psdiagram.app.global.UiScale;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.LayoutStyle.ComponentPlacement;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.View;

/**
 * This class represents the form with the optional settings of the application.
 * <p>
 * The window has three tabs ("General", "Animation mode", "Export"). Each tab is a vertical column of blocks with a border
 * and a title; the blocks are built by the {@code build*Block()} methods. Each change is saved to {@link SettingsHolder} right away.
 *
 * @author Miroslav Bartyzal
 */
public final class JFrameSettings extends JFrame
{

    private static final int DEFAULT_WIDTH = 459;
    private static final int DEFAULT_TABS_HEIGHT = 352;

    private boolean initializing = true;
    private int fittedHeight = -1; // window height set by fitToTallestTab()
    private final FlowchartEditManager flowchartEditManager;
    // General
    private final JCheckBox jCheckBoxLoadLast = new JCheckBox(I18n.tr("settings.loadLast"));
    private final JCheckBox jCheckBoxAssoc = new JCheckBox(I18n.tr("settings.association"));
    private final JCheckBox jCheckBoxStatistics = new JCheckBox(I18n.tr("settings.statistics.send"));
    // Animation mode
    private final JRadioButton jRadioButtonGlobalScope = new JRadioButton(I18n.tr("settings.variables.global"));
    private final JRadioButton jRadioButtonBlockScope = new JRadioButton(I18n.tr("settings.variables.block"));
    private final JCheckBox jCheckBoxBallShine = new JCheckBox(I18n.tr("settings.ballShine"));
    private final JSlider jSliderRadius = new JSlider(50, 400, 200);
    private final JLabel jLabelRadius = new JLabel(radiusText(200));
    private final JSpinner jSpinnerFPS = new JSpinner(new SpinnerNumberModel(10, 10, 40, 1));
    // Export
    private final JCheckBox jCheckBoxExportTransparency = new JCheckBox(
            I18n.tr("settings.exportImage.transparency"));
    private final JTextField jTextFieldPadding = new JTextField();

    private final JTabbedPane jTabbedPaneSettings = new JTabbedPane();
    /** the scrollable content of each tab (its preferred size is managed by setPreferedSizes()) */
    private final List<JScrollPane> tabScrollPanes = new ArrayList<>();

    /**
     * Creates a new JFrameSettings form.
     * <p>
     * @param flowchartEditManager
     */
    public JFrameSettings(FlowchartEditManager flowchartEditManager)
    {
        this.flowchartEditManager = flowchartEditManager;
        buildWindow();
        loadValues();
        loadAssociation();
        installListeners();
        installFitToTallestTab();
        initializing = false;
    }

    // ---------------------------------------------------------------------------------------------------- layout
    private void buildWindow()
    {        setTitle(I18n.tr("settings.title"));
        setAlwaysOnTop(true);
        setMinimumSize(new Dimension(150, 300));
        setType(Window.Type.UTILITY);

        List<JPanel> general = new ArrayList<>();
        general.add(buildStartupBlock());
        if (GlobalFunctions.isLinux()) {
            general.add(buildUiScaleBlock()); // Windows and macOS scale Java apps themselves
        }
        general.add(buildStatisticsBlock());        addTab(I18n.tr("settings.tab.general"), 0, general.toArray(new JPanel[0]));
        addTab(I18n.tr("settings.tab.animation"), 0, buildVariablesBlock(), buildAnimationBlock());
        addTab(I18n.tr("settings.tab.export"), 1, buildExportGeneralBlock(), buildExportImageBlock());
        jTabbedPaneSettings.setPreferredSize(new Dimension(DEFAULT_WIDTH, DEFAULT_TABS_HEIGHT));
        JLabel jLabelAutoSave = new JLabel(I18n.tr("settings.autoSave"), SwingConstants.CENTER);
        jLabelAutoSave.setBorder(BorderFactory.createEmptyBorder(6, 0, 10, 0));

        Container content = getContentPane();
        content.setLayout(new BorderLayout());
        content.add(jTabbedPaneSettings, BorderLayout.CENTER);
        content.add(jLabelAutoSave, BorderLayout.SOUTH);
        pack();
    }

    /**
     * Adds a tab: the blocks in a column (with the usual container gaps) inside a scroll pane. The block at
     * {@code stretchIndex} takes the spare height, the others keep their preferred height.
     */
    private void addTab(String title, int stretchIndex, JPanel... blocks)
    {
        JPanel column = new JPanel();
        column.setPreferredSize(new Dimension(0, 0));
        GroupLayout layout = new GroupLayout(column);
        column.setLayout(layout);
        GroupLayout.ParallelGroup horizontal = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.SequentialGroup vertical = layout.createSequentialGroup().addContainerGap();
        for (int i = 0; i < blocks.length; i++) {
            horizontal.addComponent(blocks[i], GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
            if (i > 0) {
                vertical.addPreferredGap(ComponentPlacement.RELATED);
            }
            if (i == stretchIndex) {
                vertical.addComponent(blocks[i], GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
            } else {
                vertical.addComponent(blocks[i], GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                        GroupLayout.PREFERRED_SIZE);
            }
        }
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addContainerGap().addGroup(horizontal).addContainerGap());
        layout.setVerticalGroup(vertical.addContainerGap());

        JScrollPane scroll = new JScrollPane(column);
        scroll.getVerticalScrollBar().setUnitIncrement(10);
        scroll.getHorizontalScrollBar().setUnitIncrement(10);
        // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        tabScrollPanes.add(scroll);

        JPanel tab = new JPanel(new BorderLayout());
        tab.setPreferredSize(new Dimension(0, 0));
        tab.add(scroll, BorderLayout.CENTER);
        jTabbedPaneSettings.addTab(title, tab);
    }

    private static JPanel titledBlock(String title)
    {
        JPanel block = new JPanel();
        block.setBorder(BorderFactory.createTitledBorder("<html>" + title + "</html>"));
        return block;
    }

    /** a wrapping description label (HTML) */
    private static JLabel description(String html)
    {
        JLabel label = new JLabel("<html>" + html + "</html>");
        label.setVerticalAlignment(SwingConstants.TOP);
        return label;
    }

    /**
     * A block of options, each a control with its description below, the options separated by a bigger gap.
     */
    private static JPanel optionsBlock(String title, Component... controlAndDescriptionPairs)
    {
        JPanel block = titledBlock(title);
        GroupLayout layout = new GroupLayout(block);
        block.setLayout(layout);
        GroupLayout.ParallelGroup horizontal = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.SequentialGroup vertical = layout.createSequentialGroup();
        for (int i = 0; i < controlAndDescriptionPairs.length; i += 2) {
            Component control = controlAndDescriptionPairs[i];
            Component desc = controlAndDescriptionPairs[i + 1];
            horizontal.addComponent(control)
                    .addComponent(desc, GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE);
            if (i > 0) {
                vertical.addPreferredGap(ComponentPlacement.UNRELATED);
            }
            vertical.addComponent(control)
                    .addPreferredGap(ComponentPlacement.RELATED)
                    .addComponent(desc, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                            GroupLayout.PREFERRED_SIZE);
        }
        layout.setHorizontalGroup(horizontal);
        layout.setVerticalGroup(vertical.addGap(0, 0, Short.MAX_VALUE));
        return block;
    }

    private JPanel buildStartupBlock()
    {        return optionsBlock(I18n.tr("settings.startup"),
                jCheckBoxLoadLast, description(I18n.tr("settings.loadLast.description")),
                jCheckBoxAssoc, description(I18n.tr("settings.association.description")));
    }

    private JPanel buildStatisticsBlock()
    {        return optionsBlock(I18n.tr("settings.statistics"),
                jCheckBoxStatistics, description(I18n.tr("settings.statistics.description")));
    }

    /**     * Interface size (Linux only; see {@link UiScale}).
     */
    private JPanel buildUiScaleBlock()
    {
        JRadioButton jRadioAuto = new JRadioButton(I18n.tr("settings.uiScale.auto"));
        JRadioButton jRadio100 = new JRadioButton("100 %");
        JRadioButton jRadio200 = new JRadioButton("200 %");
        ButtonGroup group = new ButtonGroup();
        group.add(jRadioAuto);
        group.add(jRadio100);
        group.add(jRadio200);
        String current = SettingsHolder.settings.getUiScale();
        if (UiScale.SETTING_100.equals(current)) {
            jRadio100.setSelected(true);
        } else if (UiScale.SETTING_200.equals(current)) {
            jRadio200.setSelected(true);
        } else {
            jRadioAuto.setSelected(true);
        }
        jRadioAuto.addActionListener(e -> SettingsHolder.settings.setUiScale(UiScale.SETTING_AUTO));
        jRadio100.addActionListener(e -> SettingsHolder.settings.setUiScale(UiScale.SETTING_100));
        jRadio200.addActionListener(e -> SettingsHolder.settings.setUiScale(UiScale.SETTING_200));        JLabel note = description(I18n.tr("settings.uiScale.restart"));

        JPanel block = titledBlock(I18n.tr("settings.uiScale"));
        GroupLayout layout = new GroupLayout(block);
        block.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                .addComponent(jRadioAuto)
                .addComponent(jRadio100)
                .addComponent(jRadio200)
                .addComponent(note, GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addComponent(jRadioAuto)
                .addComponent(jRadio100)
                .addComponent(jRadio200)
                .addPreferredGap(ComponentPlacement.RELATED)
                .addComponent(note, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE));
        return block;
    }

    /**     * Handling of variables: two options side by side, each a radio button with its description below.
     */
    private JPanel buildVariablesBlock()
    {
        ButtonGroup scopes = new ButtonGroup();
        scopes.add(jRadioButtonGlobalScope);
        scopes.add(jRadioButtonBlockScope);        JLabel globalDesc = description(I18n.tr("settings.variables.global.description"));
        JLabel blockDesc = description(I18n.tr("settings.variables.block.description"));

        JPanel block = titledBlock(I18n.tr("settings.variables"));
        GroupLayout layout = new GroupLayout(block);
        block.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addComponent(jRadioButtonGlobalScope)
                        .addComponent(globalDesc, GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE))
                .addGap(18)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(jRadioButtonBlockScope)
                                .addGap(0, 91, Short.MAX_VALUE)) // balances the two columns
                        .addComponent(blockDesc, GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                        .addComponent(jRadioButtonGlobalScope)
                        .addComponent(jRadioButtonBlockScope))
                .addPreferredGap(ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addComponent(globalDesc, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                GroupLayout.PREFERRED_SIZE)
                        .addComponent(blockDesc, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                GroupLayout.PREFERRED_SIZE)));
        return block;
    }

    /**     * Animation: ball glow (checkbox, radius label, slider) on the left, FPS on the right.
     */
    private JPanel buildAnimationBlock()
    {
        JLabel fpsLabel = new JLabel(I18n.tr("settings.fps"));
        JLabel fpsDesc = description(I18n.tr("settings.fps.description"));

        JPanel block = titledBlock(I18n.tr("settings.animation"));
        GroupLayout layout = new GroupLayout(block);
        block.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addComponent(jCheckBoxBallShine)
                        .addComponent(jLabelRadius)
                        .addComponent(jSliderRadius, GroupLayout.PREFERRED_SIZE, 175, GroupLayout.PREFERRED_SIZE))
                .addGap(18)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(fpsLabel)
                                .addPreferredGap(ComponentPlacement.RELATED)
                                .addComponent(jSpinnerFPS, GroupLayout.PREFERRED_SIZE, 48, GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE))
                        .addComponent(fpsDesc, GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jSpinnerFPS, GroupLayout.PREFERRED_SIZE,
                                                GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(fpsLabel))
                                .addPreferredGap(ComponentPlacement.RELATED)
                                .addComponent(fpsDesc, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                        GroupLayout.PREFERRED_SIZE))
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jCheckBoxBallShine)
                                .addPreferredGap(ComponentPlacement.UNRELATED)
                                .addComponent(jLabelRadius)
                                .addPreferredGap(ComponentPlacement.RELATED)
                                .addComponent(jSliderRadius, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                                        GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(12, Short.MAX_VALUE));
        return block;
    }

    /**     * General export settings: padding field in one row.
     */
    private JPanel buildExportGeneralBlock()
    {
        JLabel before = new JLabel(I18n.tr("settings.exportGeneral.padding"));
        JLabel after = new JLabel(I18n.tr("settings.exportGeneral.pixels"));
        jTextFieldPadding.setHorizontalAlignment(JTextField.CENTER);

        JPanel block = titledBlock(I18n.tr("settings.exportGeneral"));
        GroupLayout layout = new GroupLayout(block);
        block.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addComponent(before)
                .addPreferredGap(ComponentPlacement.RELATED)
                .addComponent(jTextFieldPadding, GroupLayout.PREFERRED_SIZE, 41, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(ComponentPlacement.RELATED)
                .addComponent(after)
                .addGap(0, 0, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                .addComponent(before)
                .addComponent(jTextFieldPadding, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
                        GroupLayout.PREFERRED_SIZE)
                .addComponent(after));
        return block;
    }

    private JPanel buildExportImageBlock()
    {        return optionsBlock(I18n.tr("settings.exportImage"),
                jCheckBoxExportTransparency, description(I18n.tr("settings.exportImage.transparency.description")));
    }

    // ---------------------------------------------------------------------------------------------------- values
    /**
     * When the window is shown: loads the current settings from the file (another running instance may have changed them) and shows them.
     */
    @Override
    public void setVisible(boolean visible)
    {
        if (visible && !isVisible()) {
            SettingsHolder.reload();
            initializing = true;
            try {
                loadValues();
            } finally {
                initializing = false;
            }
        }
        super.setVisible(visible);
    }

    /**
     * The file association (checked against the registry once, when the window is created).
     */
    private void loadAssociation()
    {
        if (!GlobalFunctions.isWindows()) {
            jCheckBoxAssoc.setEnabled(false);
            return;
        }
        Boolean requested = SettingsHolder.settings.getAssociateExtension();
        // settings not specifying the association -> try to set it, with care of possible other defaults for *.psdiagram
        boolean request = requested == null || requested;
        Optional<Boolean> state = NativeCall.attempt(() -> ensureAssociationState(request, true));
        if (!state.isPresent()) {
            disableAssociation();
            return;
        }
        jCheckBoxAssoc.setSelected(state.get());
        if (requested == null && state.get()) {
            SettingsHolder.settings.setAssociateExtension(true); // association was successfully assigned -> save it
        }
    }

    /**
     * The registry can't be accessed (JNA's native library didn't load).
     */
    private void disableAssociation()
    {
        jCheckBoxAssoc.setSelected(false);
        jCheckBoxAssoc.setEnabled(false);        jCheckBoxAssoc.setToolTipText(I18n.tr("settings.association.unavailable"));
    }

    private void loadValues()
    {
        jCheckBoxLoadLast.setSelected(SettingsHolder.settings.isLoadLastFlowchart());
        jCheckBoxStatistics.setSelected(SettingsHolder.settings.isSendUsageStats());

        jCheckBoxBallShine.setSelected(SettingsHolder.settings.isBallShine());
        jSliderRadius.setEnabled(jCheckBoxBallShine.isSelected());
        jSliderRadius.setValue(SettingsHolder.settings.getBallShineRadius());
        jLabelRadius.setText(radiusText(jSliderRadius.getValue()));
        jSpinnerFPS.getModel().setValue(SettingsHolder.settings.getFps());
        ((JSpinner.DefaultEditor) jSpinnerFPS.getEditor()).getTextField().setEditable(false);
        if (SettingsHolder.settings.isBlockScopeVariables()) {
            jRadioButtonBlockScope.setSelected(true);
        } else {
            jRadioButtonGlobalScope.setSelected(true);
        }

        jCheckBoxExportTransparency.setSelected(SettingsHolder.settings.isExportTransparency());
        jTextFieldPadding.setText(Integer.toString(SettingsHolder.settings.getExportFlowchartPadding()));
    }
    private static String radiusText(int radius)
    {
        return I18n.tr("settings.ballShine.radius", radius);
    }

    private void installListeners()
    {
        jCheckBoxLoadLast.addActionListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setLoadLastFlowchart(jCheckBoxLoadLast.isSelected());
            }
        });
        jCheckBoxAssoc.addActionListener(e -> associationToggled());
        jCheckBoxStatistics.addActionListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setSendUsageStats(jCheckBoxStatistics.isSelected());
            }
        });
        jRadioButtonGlobalScope.addActionListener(e -> scopeChanged());
        jRadioButtonBlockScope.addActionListener(e -> scopeChanged());
        jCheckBoxBallShine.addActionListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setBallShine(jCheckBoxBallShine.isSelected());
            }
            jSliderRadius.setEnabled(jCheckBoxBallShine.isSelected());
        });
        jSliderRadius.addChangeListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setBallShineRadius(jSliderRadius.getValue());
            }
            jLabelRadius.setText(radiusText(jSliderRadius.getValue()));
        });
        jSpinnerFPS.addChangeListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setFps((int) jSpinnerFPS.getValue());
            }
        });
        jCheckBoxExportTransparency.addActionListener(e -> {
            if (!initializing) {
                SettingsHolder.settings.setExportTransparency(jCheckBoxExportTransparency.isSelected());
            }
        });
        ((AbstractDocument) jTextFieldPadding.getDocument()).setDocumentFilter(new PaddingFilter());

        addComponentListener(new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent ce)
            {
                setPreferedSizes();
            }
        });
    }

    private void scopeChanged()
    {
        if (!initializing) {
            SettingsHolder.settings.setBlockScopeVariables(jRadioButtonBlockScope.isSelected());
        }
    }

    private void associationToggled()
    {
        if (initializing) {
            return;
        }
        Optional<Boolean> state = NativeCall.attempt(() -> ensureAssociationState(jCheckBoxAssoc.isSelected(), false));
        if (!state.isPresent()) {
            initializing = true;
            disableAssociation();
            initializing = false;
            return;
        }
        boolean realState = state.get();
        if (jCheckBoxAssoc.isSelected() != realState) {
            initializing = true;
            jCheckBoxAssoc.setSelected(realState);
            initializing = false;
        } else {
            // state successfuly changed
            SettingsHolder.settings.setAssociateExtension(jCheckBoxAssoc.isSelected());
        }
    }

    /**
     * Export padding: digits only, at most 3, never empty (empty becomes 0); every change is saved.
     */
    private final class PaddingFilter extends DocumentFilter
    {

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet as) throws BadLocationException
        {
            if (fb.getDocument().getLength() + text.length() > 3 || text.matches(".*[^0-9].*")) {
                return;
            }
            super.insertString(fb, offset, text, as);
            save();
        }

        @Override
        public void remove(FilterBypass fb, int offset, int length) throws BadLocationException
        {
            super.remove(fb, offset, length);
            ensureNotEmptyAndSave(fb);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet as) throws BadLocationException
        {
            if (fb.getDocument().getLength() + text.length() - length > 3 || text.matches(".*[^0-9].*")) {
                return;
            }
            super.replace(fb, offset, length, text, as);
            ensureNotEmptyAndSave(fb);
        }

        private void ensureNotEmptyAndSave(FilterBypass fb) throws BadLocationException
        {
            if (fb.getDocument().getLength() == 0) {
                insertString(fb, 0, "0", null);
                jTextFieldPadding.selectAll();
            } else {
                save();
            }
        }

        private void save()
        {
            if (initializing) {
                return; // values being loaded into the window, not changed by the user
            }
            SettingsHolder.settings.setExportFlowchartPadding(Integer.valueOf(jTextFieldPadding.getText()));
        }

    }

    // ---------------------------------------------------------------------------------------------------- file association
    private final String[] appKeysToRemove = new String[]{
        "Software\\Classes\\cz.miroslavbartyzal.psdiagram\\shell\\open\\command",
        "Software\\Classes\\cz.miroslavbartyzal.psdiagram\\shell\\open",
        "Software\\Classes\\cz.miroslavbartyzal.psdiagram\\shell",
        "Software\\Classes\\cz.miroslavbartyzal.psdiagram"};
    private final String appCallKey = "Software\\Classes\\cz.miroslavbartyzal.psdiagram\\shell\\open\\command";
    /**
     * The command that opens a file, or null when files can't be associated (development runs without a launcher).
     */
    private final String appCallValue = FileAssociation.command(
            ProcessHandle.current().info().command().orElse(null),
            StartCommands.launcherOf(SettingsHolder.MY_FILE, GlobalFunctions.isWindows()),
            SettingsHolder.JAVAW,
            SettingsHolder.IS_DEVELOPMENT_BUILD ? null : SettingsHolder.MY_FILE);
    private final String extensionKey = "Software\\Classes\\.psdiagram";
    private final String extensionValue = "cz.miroslavbartyzal.psdiagram";

    /**
     * Assigns *.psdiagram file extension association through Windows registry with this
     * version and location of PS Diagram.
     * <p>
     * @param requestAssoc true if association should be enabled
     * @param preserveOtherValuesIfPresent if true and there is different application assigned with
     * .*psdiagram file extension, enabling / disabling operation will be canceled. Note that
     * different application does not mean different path to executable but shortcut key name in the
     * registry (PS Diagram has "cz.miroslavbartyzal.psdiagram").
     * @return true if extension is assigned
     */
    private boolean ensureAssociationState(boolean requestAssoc,
            boolean preserveOtherValuesIfPresent)
    {
        if (!GlobalFunctions.isWindows() || appCallValue == null) {
            return false;
        }

        if (requestAssoc) {
            // ensure there is a record in registry so the extension is handled correctly
            if (preserveOtherValuesIfPresent && !isAirClean()) {
                return false;
            }

            Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, appCallKey);
            Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, appCallKey, "",
                    appCallValue);
            Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, extensionKey);
            Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, extensionKey, "",
                    extensionValue);
        } else {
            // ensure there is no record in registry
            if (preserveOtherValuesIfPresent && !isAirClean()) {
                return false;
            }

            if (Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, extensionKey)) {
                try {
                    Advapi32Util.registryDeleteKey(WinReg.HKEY_CURRENT_USER, extensionKey);
                } catch (Win32Exception ex) {
                    MyExceptionHandler.handle(ex);
                }
            }
            // apparently keys with key inside can't be removed directly
            for (String appKeyToRemove : appKeysToRemove) {
                if (Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, appKeyToRemove)) {
                    try {
                        Advapi32Util.registryDeleteKey(WinReg.HKEY_CURRENT_USER, appKeyToRemove);
                    } catch (Win32Exception ex) {
                        MyExceptionHandler.handle(ex);
                    }
                }
            }
        }

        return Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, extensionKey)
                && Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, extensionKey, "")
                && Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, extensionKey, "").equals(
                        extensionValue)
                && Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, appCallKey)
                && Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, appCallKey, "")
                && Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, appCallKey, "").equals(
                        appCallValue);
    }

    private boolean isAirClean()
    {
        if (Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, extensionKey) // if there is the extensionKey
                && Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, extensionKey,
                        "") // if there is a value in the extensionKey
                && !Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER,
                        extensionKey, "").equals(extensionValue)) { // if the value is not what is should be, that's it - extension is assign for something else
            return false;
        } else if (Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, appCallKey) // if there is the appCallKey
                && Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, appCallKey, "") // if there is a value in the appCallKey
                && !Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, appCallKey,
                        "").equals(appCallValue)) { // if the value is not matching with the supposed value
            String theValue = Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER,
                    appCallKey, "");
            if (FileAssociation.isAnotherInstallation(theValue, SettingsHolder.MY_DIR)) { // other PSD's associations must not change if preserveOtherValuesIfPresent is set
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------------- sizing
    /**
     * Fits the window to its tallest tab now and keeps it fitted. pack() sized it with default sizes, and fonts
     * (and the Linux-only block) differ between systems. Linux reports the real window decorations (insets) only some
     * time after the window opens, and Java then takes them from the content area. So fit again whenever the content
     * shrinks or grows while the window keeps the fitted height (a user resize changes the window height and is left
     * alone).
     */
    private void installFitToTallestTab()
    {
        fitToTallestTab();
        getRootPane().addComponentListener(new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent e)
            {
                if (getHeight() == fittedHeight) {
                    SwingUtilities.invokeLater(() -> fitToTallestTab());
                }
            }
        });
    }

    /**
     * Sets the window height so the tallest tab fits exactly, without empty stretched space, and widens the window if a
     * tab would need a horizontal scrollbar (fonts differ between systems).
     */
    private void fitToTallestTab()
    {
        for (JScrollPane pane : tabScrollPanes) {
            // no scrollbars while measuring, so the labels wrap at the full width
            pane.getViewport().getView().setPreferredSize(new Dimension(0, 0));
            pane.getViewport().invalidate();
            pane.invalidate();
        }
        validate();
        // JTabbedPane lays out only the selected tab: give the others the same bounds and lay them out too, so their
        // labels get their real widths
        Component selected = jTabbedPaneSettings.getSelectedComponent();
        for (int i = 0; i < jTabbedPaneSettings.getTabCount(); i++) {
            Component tab = jTabbedPaneSettings.getComponentAt(i);
            if (tab != selected) {
                tab.setBounds(selected.getBounds());
            }
            tab.invalidate();
            tab.validate();
        }
        int deltaHeight = Integer.MIN_VALUE;
        int deltaWidth = 0; // only ever widen, to avoid a horizontal scrollbar
        for (JScrollPane pane : tabScrollPanes) {
            Container view = (Container) pane.getViewport().getView();
            wrapHtmlLabels(view);
            Dimension needed = view.getLayout().minimumLayoutSize(view);
            deltaHeight = Math.max(deltaHeight, needed.height - pane.getViewport().getHeight());
            deltaWidth = Math.max(deltaWidth, needed.width - pane.getViewport().getWidth());
        }
        fittedHeight = getHeight() + deltaHeight;
        if (deltaHeight != 0 || deltaWidth != 0) {
            setSize(getWidth() + deltaWidth, fittedHeight);
        }
        setPreferedSizes();
    }

    /**
     * Lets the HTML labels wrap at their current width, so their (minimum) height is the real wrapped one. Swing
     * does this only when painting them.
     */
    private static void wrapHtmlLabels(Container container)
    {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel) {
                View html = (View) ((JLabel) child).getClientProperty(BasicHTML.propertyKey);
                if (html != null && child.getWidth() > 0) {
                    html.setSize(child.getWidth(), 0);
                }
            } else if (child instanceof Container) {
                wrapHtmlLabels((Container) child);
            }
        }
    }

    private void setPreferedSizes()
    {
        for (JScrollPane pane : tabScrollPanes) {
            Container view = (Container) pane.getViewport().getView();
            view.setPreferredSize(view.getLayout().minimumLayoutSize(view));
        }
    }

}
