 /*
 * MainWindow.java
 *
 * Created on 17.9.2011, 16:05:46
 */
package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.EnumLayout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Decision;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Ellipsis;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.For;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Goto;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.IO;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopStart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.SubRoutine;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Switch;
import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.LauncherStatus;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.RegexFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.StartCommands;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartDebugManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditUndoManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartOverlookManager;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.AbstractSymbolFunctionForm;
import cz.miroslavbartyzal.psdiagram.app.network.LaunchPing;
import cz.miroslavbartyzal.psdiagram.app.persistence.DefaultTexts;
import cz.miroslavbartyzal.psdiagram.app.persistence.FlowchartSaveContainer;
import cz.miroslavbartyzal.psdiagram.app.persistence.recovery.FlowchartCrashRecovery;
import cz.miroslavbartyzal.psdiagram.app.persistence.recovery.FlowchartRecovery;
import cz.miroslavbartyzal.psdiagram.app.update.Updater;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.dnd.InvalidDnDOperationException;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.event.MouseInputAdapter;
import javax.swing.GroupLayout.Alignment;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.TransferHandler.TransferSupport;
import javax.swing.TransferHandler;
import javax.swing.WindowConstants;
import org.freehep.graphics2d.VectorGraphics;
import org.freehep.graphicsio.pdf.PDFGraphics2D;

/**
 * This class represents the main window of the application.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class MainWindow extends javax.swing.JFrame
{

    private final String WINDOW_TITLE = "PS Diagram"; // BEWARE OF CHANGE - updater project is using it for process identification
    private Layout layout;
    private boolean editMode = true;
    private boolean animationMode = false;
    /** the window height while the tallest symbol editor is measured (see heightForTallestSymbolEditor) */
    private static final int PROBE_WINDOW_HEIGHT = 4000;
    private final FlowchartEditManager flowchartEditManager;
    private final FlowchartOverlookManager flowchartOverlookManager;
    private final FlowchartDebugManager flowchartDebugManager;
    private AffineTransform affineTransform;
    private boolean graphicsXTransformedByScrollbar = false;
    private boolean graphicsYTransformedByScrollbar = false;
    private final JPanelVariables jPanelVariables = new JPanelVariables();
    private final JFrameSettings jFrameSettings;
    private final JFrameCodeImport jFrameCodeImport;
    private final JFrameCodeExport jFrameCodeExport;
    private final JFrameAbout jFrameAbout;
    private final JFrameUpdate jFrameUpdate;
    private static final JAXBContext jAXBcontext = createJAXBContext();
    private final FlowchartCrashRecovery flowchartCrashRecovery;
    private static Timer statusTimer = new Timer(0, new ActionListener()
    {
        @Override
        public void actionPerformed(ActionEvent ae)
        {
            jLabelStatus.setText("");
            statusTimer.stop();
        }
    });
    private static JLabel jLabelStatus; // created by buildStatusBar; static for setStatusText

    // the main toolbar
    private final JButton jButtonToolUndo = new JButton();
    private final JButton jButtonToolRedo = new JButton();
    private final JButton jButtonToolZoomIn = new JButton();
    private final JButton jButtonToolZoomOut = new JButton();
    private final JToggleButton jButtonToolEdit = new JToggleButton();
    private final JToggleButton jButtonToolAnimation = new JToggleButton();
    private final JButton jButtonToolPlayPause = new JButton();
    private final JButton jButtonToolPrevious = new JButton();
    private final JButton jButtonToolNext = new JButton();
    private final JButton jButtonToolStop = new JButton();
    private final JButton jButtonLaunch = new JButton();
    private final JSlider jSliderSpeed = new JSlider();
    // the edit panel (left side of the split pane)
    private final JSplitPane jSplitPane = new JSplitPane();
    private final JPanel jPanelLeftSplit = new JPanel();
    private final JPanel jPanelEdit = new JPanel();
    private final JTabbedPane jTabbedPaneEdit = new JTabbedPane();
    private final JScrollPane jScrollPaneFunction = new JScrollPane();
    private final JPanel jPanelInnerFunction = new JPanel();
    private final JScrollPane jScrollPaneText = new JScrollPane();
    private final JPanel jPanelInnerText = new JPanel();
    private final JCheckBox jCheckBoxDefaultText = new JCheckBox(I18n.tr("mainWindow.text.default"));
    private final JScrollPane jScrollPaneTextSymbol = new JScrollPane();
    private final JTextArea jTextAreaTextSymbol = new JTextArea();
    private final JPanel jPanelTextSegment = new JPanel();
    private final JTextField jTextFieldTextSegment = new JTextField();
    private final JComboBox<String> jComboBoxSegment = new JComboBox<>();
    private final JToolBar jToolBarSymbols = new JToolBar();
    // the canvas (right side of the split pane)
    private final JScrollPane jScrollPaneDiagram = new JScrollPane();
    private final JPanelDiagram jPanelDiagram = new JPanelDiagram();
    // the status bar
    private final JLabel jLabelZoom = new JLabel("100%");
    private final JSlider jSliderZoom = new JSlider();
    // the menu bar
    private final JMenu jMenuEdit = new JMenu();
    private final JMenuItem jMenuItemUndo = new JMenuItem();
    private final JMenuItem jMenuItemRedo = new JMenuItem();
    private final JMenuItem jMenuItemCut = new JMenuItem();
    private final JMenuItem jMenuItemCopy = new JMenuItem();
    private final JMenuItem jMenuItemPaste = new JMenuItem();
    private final JMenuItem jMenuItemDelete = new JMenuItem();
    private final JMenu jMenuAlgorithms = new JMenu();
    private final JMenu jMenuLayouts = new JMenu();
    private final JMenu jMenuLayoutSetting = new JMenu();

    /**
     * Creates the main window.
     */
    private MainWindow(final File flowchartToOpen)
    {
        System.setProperty("java.net.useSystemProxies", "true");
        buildWindow();
        super.addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent we)
            {
                exit();
            }
        });
        //add the layout buttons
        ButtonGroup layoutGroup = new ButtonGroup();
        for (EnumLayout enumLayout : EnumLayout.values()) {
            JRadioButtonMenuItem rbMenuItem = new JRadioButtonMenuItem(enumLayout.getName());
            if (enumLayout.equals(EnumLayout.valueOf(SettingsHolder.settings.getSelectedLayout()))) { //default layout
                rbMenuItem.setSelected(true);
                layout = enumLayout.getInstance(jPanelDiagram, null);
                loadLayoutSettings();
            }
            rbMenuItem.setActionCommand("layout/" + enumLayout.name());
            layoutGroup.add(rbMenuItem);
            jMenuLayouts.add(rbMenuItem, 0);
        }

        // add the examples to the library
        ArrayList<Component> examples = ExamplesLoader.getExamplesMenuItems(
                new ExamplesLoader.ExampleActionListener()
        {
            @Override
            public void exampleActionPerformed(String examplePath)
            {
                openDiagram(new File(examplePath));
                SettingsHolder.settings.setDontSaveDirectly(true);
            }
        });
        for (Component component : examples) {
            jMenuAlgorithms.add(component);
        }
        jMenuAlgorithms.setToolTipText(ExamplesLoader.getExamplesLocationLoadToolTip());

        jPanelVariables.setVisible(false);

        // ping PS Diagram web server (launch count + launch statistics, in the background)
        LaunchPing.start(flowchartToOpen != null);
        
        jTextAreaTextSymbol.setFont(SettingsHolder.CODEFONT);
        AbstractSymbolFunctionForm.enhanceWithUndoRedoCapability(jTextAreaTextSymbol);
        jTextFieldTextSegment.setFont(SettingsHolder.SMALL_CODEFONT.deriveFont(13f));
        jPanelDiagram.setFocusable(true);
        jPanelDiagram.requestFocusInWindow();
        jPanelDiagram.setTransferHandler(createTransferHandler());
        jScrollPaneDiagram.getVerticalScrollBar().setUnitIncrement(10);
        jScrollPaneDiagram.getHorizontalScrollBar().setUnitIncrement(10);
        jScrollPaneFunction.getVerticalScrollBar().setUnitIncrement(10);
        jScrollPaneFunction.getHorizontalScrollBar().setUnitIncrement(10);
        jScrollPaneText.getVerticalScrollBar().setUnitIncrement(10);
        jScrollPaneText.getHorizontalScrollBar().setUnitIncrement(10);
        jScrollPaneTextSymbol.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
        jScrollPaneFunction.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
        jScrollPaneText.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
        jScrollPaneDiagram.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)

        Updater updater = new Updater();
        jFrameUpdate = new JFrameUpdate(updater, new Updater.BeforeExitListener()
        {
            @Override
            public void onBeforeExit()
            {
                if (!checkIfSaved(false)) {
                    flowchartCrashRecovery.backupFlowchart();
                }
                // the updater exits right after this: store this session's usage counts (the next launch sends
                // them) and don't cut a running send in half
                UsageStats.flushSession();
                LaunchPing.awaitIdle(10_000);
            }
        });

        flowchartEditManager = new FlowchartEditManager(layout, this, jPanelDiagram,
                new FlowchartEditUndoManager(jMenuItemUndo, jMenuItemRedo, jButtonToolUndo,
                        jButtonToolRedo),
                jCheckBoxDefaultText, jComboBoxSegment, jTextFieldTextSegment, jTextAreaTextSymbol);
        flowchartOverlookManager = new FlowchartOverlookManager(this,
                jScrollPaneDiagram.getHorizontalScrollBar(),
                jScrollPaneDiagram.getVerticalScrollBar(), jSliderZoom);
        flowchartDebugManager = new FlowchartDebugManager(this,
                jPanelVariables.getVariableModel(), jPanelDiagram, jSliderSpeed,
                jButtonToolPlayPause, jButtonToolPrevious, jButtonToolNext, jButtonToolStop,
                jButtonLaunch);

        jFrameSettings = new JFrameSettings(flowchartEditManager);
        jFrameCodeImport = new JFrameCodeImport(this);
        jFrameCodeExport = new JFrameCodeExport(this);
        jFrameAbout = new JFrameAbout();

        // create the Symbol popup menu.
        JPopupMenu symbolPopup = new JPopupMenu();
        for (Object menuObject : jMenuEdit.getMenuComponents()) {
            if (menuObject instanceof JMenuItem) {
                JMenuItem forItem = (JMenuItem) menuObject;
                JMenuItem jMenuItem = new JMenuItem(forItem.getText(), forItem.getIcon());
                jMenuItem.setMnemonic(forItem.getMnemonic());
                jMenuItem.setAccelerator(forItem.getAccelerator());
                jMenuItem.setActionCommand(forItem.getActionCommand());
                jMenuItem.addActionListener(flowchartEditManager);
                forItem.addActionListener(flowchartEditManager); // add the listener right away too
                symbolPopup.add(jMenuItem);
            } else if (menuObject instanceof JSeparator) {
                symbolPopup.addSeparator();
            }
        }
        flowchartEditManager.setSymbolPopup(symbolPopup);

        //add the buttons for adding symbols
        for (EnumSymbol enumSymbol : EnumSymbol.values()) {
            try {
                final JButton button = new JButton(new SymbolIcon(enumSymbol));
                button.setFocusable(false);
                button.setActionCommand("addSymbol/" + enumSymbol.name());
                button.setToolTipText(enumSymbol.getToolTipText());
                button.addActionListener(flowchartEditManager);
                if (!enumSymbol.name().equals("COMMENT")) {
                    MouseInputAdapter listener = new MouseInputAdapter()
                    {
                        // a little bit of hacking in order to achieve drag'n drop while creating symbols
                        private boolean isPressed = false;
                        private boolean isDragging = false;
                        private ActionListener[] removedListeners = null;

                        @Override
                        public void mouseExited(MouseEvent e)
                        {
                            if (isPressed) {
                                isDragging = true;
                                reAddActionListeners();
                                String action = button.getActionCommand();
                                for (ActionListener a : button.getActionListeners()) {
                                    a.actionPerformed(new ActionEvent(button,
                                            ActionEvent.ACTION_PERFORMED, action + "/byDnD"));
                                }
                            }
                        }

                        @Override
                        public void mouseEntered(MouseEvent e)
                        {
                            if (isDragging) {
                                isDragging = false;
                                // the cursor returned from the canvas to the button -> cancel the symbol creation process
                                flowchartEditManager.cancelDragCreationProcess();
                                removeActionListeners(); // remove listeners so the button doesn't add symbol after regular click anymore
                            }
                        }

                        @Override
                        public void mouseDragged(MouseEvent e)
                        {
                            if (isDragging) {
                                // the actionEvent is already sent
                                for (MouseMotionListener listener : jPanelDiagram.getMouseMotionListeners()) {
                                    listener.mouseDragged(SwingUtilities.convertMouseEvent(button,
                                            e, jPanelDiagram));
                                }
                            }
                        }

                        @Override
                        public void mouseReleased(MouseEvent e)
                        {
                            reAddActionListeners();
                            isPressed = false;
                            if (isDragging) {
                                isDragging = false;
                                // the actionEvent is already sent
                                for (MouseListener listener : jPanelDiagram.getMouseListeners()) {
                                    listener.mouseReleased(SwingUtilities.convertMouseEvent(button,
                                            e, jPanelDiagram));
                                }
                            }
                        }

                        @Override
                        public void mousePressed(MouseEvent e)
                        {
                            isPressed = true;
                        }

                        private void removeActionListeners()
                        {
                            removedListeners = button.getActionListeners();
                            for (ActionListener ac : removedListeners) {
                                button.removeActionListener(ac);
                            }
                        }

                        private void reAddActionListeners()
                        {
                            if (removedListeners != null) {
                                for (ActionListener ac : removedListeners) {
                                    button.addActionListener(ac);
                                }
                                removedListeners = null;
                            }
                        }
                    };

                    button.addMouseListener(listener);
                    button.addMouseMotionListener(listener);
                }
                jToolBarSymbols.add(button);
            } catch (NullPointerException e) {
                throw new Error("Error while loading symbol images!");
            }
        }

        // add the listeners
        /*
         * jMenuItemDelete.addActionListener(flowchartEditManager);
         * jMenuItemCut.addActionListener(flowchartEditManager);
         * jMenuItemPaste.addActionListener(flowchartEditManager);
         */
        jButtonToolEdit.addActionListener(flowchartEditManager);
        jButtonToolAnimation.addActionListener(flowchartDebugManager);
        jButtonToolZoomIn.addActionListener(flowchartOverlookManager);
        jButtonToolZoomOut.addActionListener(flowchartOverlookManager);
        jPanelDiagram.addMouseListener(flowchartOverlookManager);
        jPanelDiagram.addMouseMotionListener(flowchartOverlookManager);
        jPanelDiagram.addMouseWheelListener(flowchartOverlookManager);
        jPanelDiagram.addKeyListener(flowchartOverlookManager);
        jSliderZoom.addChangeListener(flowchartOverlookManager);
        jButtonToolPlayPause.addActionListener(flowchartDebugManager);
        jButtonToolNext.addActionListener(flowchartDebugManager);
        jButtonToolPrevious.addActionListener(flowchartDebugManager);
        jButtonToolStop.addActionListener(flowchartDebugManager);
        jButtonLaunch.addActionListener(flowchartDebugManager);

        Marshaller jAXBmarshaller = null;
        try {
            jAXBmarshaller = jAXBcontext.createMarshaller();
            jAXBmarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
        flowchartCrashRecovery = new FlowchartCrashRecovery(layout, jAXBmarshaller);

        editMode = !editMode;
        setEditMode(!editMode);

        // the window is just tall enough for the tallest symbol editor to fit without a scrollbar, and it fits into
        // the screen's work area (the screen without the taskbar)
        Rectangle workArea = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        super.setSize(Math.min(super.getWidth(), workArea.width),
                Math.min(heightForTallestSymbolEditor(), workArea.height));
        super.setLocation(workArea.x, workArea.y);

        startupFlowchartLoad(flowchartToOpen);

        updater.loadInfo(null, new Updater.InfoLoadListener()
        {
            @Override
            public void onInfoLoaded(Boolean newVersionAvailable)
            {
                if (Boolean.TRUE.equals(newVersionAvailable)) {
                    showUpdate();
                }
            }
        });
    }

    private void startupFlowchartLoad(File flowchartToOpen)
    {
        boolean dontSaveDirectly = SettingsHolder.settings.isDontSaveDirectly();
        if (flowchartCrashRecovery.isFlowchartRestorationAvailable()) {
            List<File> recoveryFiles = flowchartCrashRecovery.getFilesToRestore();
            File recoveryFile = recoveryFiles.get(0);
            try {
                FlowchartRecovery flowchartRecovery = GlobalFunctions.unsafeCast(unmarshal(recoveryFile));
                openDiagram(flowchartRecovery.flowchartSaveContainer.flowchart,
                        flowchartRecovery.actualFlowchartFile);
                SettingsHolder.settings.setDontSaveDirectly(flowchartRecovery.dontSaveDirectly); // keep that setting (a library algorithm could be open)
                flowchartCrashRecovery.realocateBackupFile(recoveryFile.getName());
                updateTitle();
                super.setTitle(super.getTitle() + " " + I18n.tr("mainWindow.recovered.titleSuffix"));
                setStatusText(I18n.tr("mainWindow.recovered.status"), 8000);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
            }

            List<String> args;
            if (flowchartToOpen != null) {
                args = Collections.singletonList(flowchartToOpen.getAbsolutePath());
            } else {
                args = Collections.emptyList();
            }
            if (recoveryFiles.size() > 1 || flowchartToOpen != null) {
                // load the rest of the files to be restored and flowchart from commandline too (if present)
                runAnotherInstance(args);
            }
        } else if (flowchartToOpen != null) {
            // open the flowchart received via the constructor parameter
            openDiagram(flowchartToOpen);
        } else if (SettingsHolder.settings.isLoadLastFlowchart() && SettingsHolder.settings.getActualFlowchartFile() != null) {
            openDiagram(SettingsHolder.settings.getActualFlowchartFile());
            SettingsHolder.settings.setDontSaveDirectly(dontSaveDirectly); // keep that setting (a library algorithm could be open)
        }
    }

    /**
     * Starts another instance through the launcher, or with javaw when the launcher is missing or blocked by Windows
     * or an antivirus.
     */
    private void runAnotherInstance(List<String> args)
    {
        try {
            File launcher = StartCommands.launcherOf(SettingsHolder.MY_FILE, GlobalFunctions.isWindows());
            String launcherStatus = null;
            if (launcher != null && SettingsHolder.JAVAW != null) {
                if (StartCommands.tryStart(LauncherStatus.pass(StartCommands.launcherProcess(launcher, args), null))) {
                    return;
                }
                launcher = null;
                launcherStatus = LauncherStatus.BLOCKED;
            }
            String command = launcher != null
                    ? StartCommands.anotherInstanceThroughLauncher(WINDOW_TITLE, launcher, args)
                    : StartCommands.anotherInstance(WINDOW_TITLE, SettingsHolder.MY_FILE, SettingsHolder.JAVAW, args);
            LauncherStatus.pass(new ProcessBuilder("cmd", "/s", "/c", "\"" + command + "\""), launcherStatus).start();
        } catch (IOException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    /**
     * Builds the window: the main toolbar at the top, the split pane with the edit panel (left) and the canvas
     * (right), the status bar at the bottom, and the menu bar.
     */
    private void buildWindow()
    {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle(WINDOW_TITLE);
        // the window icon in every size tools/icon/render_window_icon.py draws; the system picks the nearest one
        setIconImages(IntStream.of(16, 20, 24, 32, 40, 48, 64, 96, 128, 256)
                .mapToObj(size -> Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_" + size + ".png")))
                .collect(Collectors.toList()));
        setLocationByPlatform(true);
        setMinimumSize(new Dimension(712, 550));

        JToolBar jToolBarMenu = buildMainToolBar();
        buildSplitPane();
        JPanel jPanelStatus = buildStatusBar();
        setJMenuBar(buildMenuBar());

        GroupLayout contentLayout = new GroupLayout(getContentPane());
        getContentPane().setLayout(contentLayout);
        contentLayout.setHorizontalGroup(contentLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jToolBarMenu, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelStatus, DEFAULT_SIZE, 908, Short.MAX_VALUE)
                .addComponent(jSplitPane, DEFAULT_SIZE, 908, Short.MAX_VALUE));
        contentLayout.setVerticalGroup(contentLayout.createSequentialGroup()
                .addComponent(jToolBarMenu, PREFERRED_SIZE, 32, PREFERRED_SIZE)
                .addGap(0)
                .addComponent(jSplitPane)
                .addGap(0)
                .addComponent(jPanelStatus, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));

        pack();
    }

    /**
     * The main toolbar: file and undo/redo buttons, zoom, the edit and animation modes, the animation controls and
     * the animation speed.
     */
    private JToolBar buildMainToolBar()
    {
        JButton jButtonToolNew = new JButton();
        toolBarButton(jButtonToolNew, "New", "mainWindow.tool.new", null);
        jButtonToolNew.addActionListener(e -> newDiagram());
        JButton jButtonToolOpen = new JButton();
        toolBarButton(jButtonToolOpen, "Open", "mainWindow.tool.open", null);
        jButtonToolOpen.addActionListener(e -> chooseAndOpenDiagram());
        JButton jButtonToolSave = new JButton();
        toolBarButton(jButtonToolSave, "Save", "mainWindow.tool.save", null);
        jButtonToolSave.addActionListener(e -> save());

        toolBarButton(jButtonToolUndo, "Undo", "mainWindow.tool.undo", null);
        jButtonToolUndo.setEnabled(false);
        jButtonToolUndo.addActionListener(e -> undo());
        toolBarButton(jButtonToolRedo, "Redo", "mainWindow.tool.redo", null);
        jButtonToolRedo.setEnabled(false);
        jButtonToolRedo.addActionListener(e -> redo());

        toolBarButton(jButtonToolZoomIn, "ZoomIn", "mainWindow.tool.zoomIn", "overlook/zoomIn");
        toolBarButton(jButtonToolZoomOut, "ZoomOut", "mainWindow.tool.zoomOut", "overlook/zoomOut");

        toolBarButton(jButtonToolEdit, "Unlock", "mainWindow.tool.editMode", "mode/editMode");
        jButtonToolEdit.setSelected(true);
        toolBarButton(jButtonToolAnimation, "MagicWand", "mainWindow.tool.animationMode", "mode/animationMode");
        toolBarButton(jButtonToolPlayPause, "Play", "mainWindow.tool.play", "animation/play");
        toolBarButton(jButtonToolPrevious, "Previous", "mainWindow.tool.stepBack", "animation/previous");
        toolBarButton(jButtonToolNext, "Next", "mainWindow.tool.stepForward", "animation/next");
        toolBarButton(jButtonToolStop, "Stop", "mainWindow.tool.reset", "animation/stop");
        toolBarButton(jButtonLaunch, "Launch", "mainWindow.tool.fastForward", "animation/launch");
        for (JButton animationControl : new JButton[]{jButtonToolPlayPause, jButtonToolPrevious, jButtonToolNext,
            jButtonToolStop, jButtonLaunch}) {
            animationControl.setEnabled(false); // enabled in the animation mode
        }

        jSliderSpeed.setMaximum(20);
        jSliderSpeed.setToolTipText(I18n.tr("mainWindow.tool.speed"));
        jSliderSpeed.setValue(10);
        jSliderSpeed.setEnabled(false);
        jSliderSpeed.setInverted(true);
        jSliderSpeed.setPreferredSize(new Dimension(150, 21));

        JToolBar jToolBarMenu = new JToolBar();
        jToolBarMenu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(147, 152, 161)));
        jToolBarMenu.setFloatable(false);
        jToolBarMenu.setRollover(true);
        jToolBarMenu.add(jButtonToolNew);
        jToolBarMenu.add(jButtonToolOpen);
        jToolBarMenu.add(jButtonToolSave);
        jToolBarMenu.addSeparator();
        jToolBarMenu.add(jButtonToolUndo);
        jToolBarMenu.add(jButtonToolRedo);
        JToolBar.Separator jSeparatorBeforeZoom = new JToolBar.Separator(new Dimension(14, 10));
        jSeparatorBeforeZoom.setEnabled(false);
        jToolBarMenu.add(jSeparatorBeforeZoom);
        jToolBarMenu.addSeparator();
        jToolBarMenu.add(jButtonToolZoomIn);
        jToolBarMenu.add(jButtonToolZoomOut);
        jToolBarMenu.addSeparator();
        jToolBarMenu.add(jButtonToolEdit);
        jToolBarMenu.addSeparator();
        jToolBarMenu.add(jButtonToolAnimation);
        jToolBarMenu.add(jButtonToolPlayPause);
        jToolBarMenu.add(jButtonToolPrevious);
        jToolBarMenu.add(jButtonToolNext);
        jToolBarMenu.add(jButtonToolStop);
        jToolBarMenu.addSeparator();
        jToolBarMenu.add(jButtonLaunch);
        JToolBar.Separator jSeparatorBeforeSpeed = new JToolBar.Separator();
        jSeparatorBeforeSpeed.setEnabled(false);
        jToolBarMenu.add(jSeparatorBeforeSpeed);
        jToolBarMenu.add(jSliderSpeed);
        return jToolBarMenu;
    }

    /**
     * Sets up a button of the main toolbar: its 24 px icon {@code /img/toolBar/24-<icon>.png}, tooltip (the key of
     * its text) and action command (null = none).
     */
    private static void toolBarButton(AbstractButton button, String icon, String toolTipKey, String actionCommand)
    {
        button.setIcon(new ImageIcon(MainWindow.class.getResource("/img/toolBar/24-" + icon + ".png")));
        button.setToolTipText(I18n.tr(toolTipKey));
        if (actionCommand != null) {
            button.setActionCommand(actionCommand);
        }
        button.setFocusable(false);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
    }

    /**
     * The status bar: the status text, and the zoom level with its slider.
     */
    private JPanel buildStatusBar()
    {
        jLabelStatus = new JLabel();
        jLabelZoom.setHorizontalAlignment(SwingConstants.RIGHT);
        jLabelZoom.setPreferredSize(new Dimension(32, 21));
        jSliderZoom.setMaximum(50);
        jSliderZoom.setMinimum(1);
        jSliderZoom.setToolTipText(I18n.tr("mainWindow.zoom"));
        jSliderZoom.setValue(10);
        jSliderZoom.setPreferredSize(new Dimension(150, 21));

        JPanel jPanelStatus = new JPanel();
        jPanelStatus.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(147, 152, 161)));
        jPanelStatus.setPreferredSize(new Dimension(200, 25));
        GroupLayout statusLayout = new GroupLayout(jPanelStatus);
        jPanelStatus.setLayout(statusLayout);
        statusLayout.setHorizontalGroup(statusLayout.createParallelGroup(Alignment.LEADING)
                .addGroup(Alignment.TRAILING, statusLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jLabelStatus, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(RELATED)
                        .addComponent(jLabelZoom, PREFERRED_SIZE, 35, PREFERRED_SIZE)
                        .addPreferredGap(RELATED)
                        .addComponent(jSliderZoom, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                        .addContainerGap()));
        statusLayout.setVerticalGroup(statusLayout.createSequentialGroup()
                .addGroup(statusLayout.createParallelGroup(Alignment.TRAILING, false)
                        .addComponent(jLabelZoom, Alignment.LEADING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jSliderZoom, Alignment.LEADING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLabelStatus, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));
        return jPanelStatus;
    }

    /**
     * The split pane: the edit panel (the tabs of the focused element and the toolbar of symbols) on the left, the
     * canvas on the right. In the animation mode the variables replace the edit panel (see {@link #setEditMode}).
     */
    private void buildSplitPane()
    {
        JPanel jPanelDetails = new JPanel();
        jPanelDetails.setBorder(null);
        jPanelDetails.setPreferredSize(new Dimension(188, 517));
        jTabbedPaneEdit.addTab(I18n.tr("mainWindow.tab.function"), buildFunctionTab());
        jTabbedPaneEdit.addTab(I18n.tr("mainWindow.tab.symbolText"), buildTextTab());
        GroupLayout detailsLayout = new GroupLayout(jPanelDetails);
        jPanelDetails.setLayout(detailsLayout);
        detailsLayout.setHorizontalGroup(detailsLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTabbedPaneEdit));
        detailsLayout.setVerticalGroup(detailsLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTabbedPaneEdit));

        // the buttons that add symbols are added by the constructor
        jToolBarSymbols.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 1, new Color(147, 152, 161)));
        jToolBarSymbols.setFloatable(false);
        jToolBarSymbols.setOrientation(SwingConstants.VERTICAL);
        jToolBarSymbols.setRollover(true);
        jToolBarSymbols.addSeparator();

        GroupLayout editLayout = new GroupLayout(jPanelEdit);
        jPanelEdit.setLayout(editLayout);
        editLayout.setHorizontalGroup(editLayout.createSequentialGroup()
                .addGap(0)
                .addComponent(jPanelDetails, DEFAULT_SIZE, 262, Short.MAX_VALUE)
                .addGap(0)
                .addComponent(jToolBarSymbols, PREFERRED_SIZE, 43, PREFERRED_SIZE)
                .addGap(0));
        editLayout.setVerticalGroup(editLayout.createSequentialGroup()
                .addGap(0)
                .addGroup(editLayout.createParallelGroup(Alignment.LEADING)
                        .addComponent(jToolBarSymbols, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanelDetails, Alignment.TRAILING, DEFAULT_SIZE, 615, Short.MAX_VALUE))
                .addGap(0));

        jPanelLeftSplit.setMinimumSize(new Dimension(231, 0));
        GroupLayout leftLayout = new GroupLayout(jPanelLeftSplit); // setEditMode swaps jPanelEdit and jPanelVariables
        jPanelLeftSplit.setLayout(leftLayout);
        leftLayout.setHorizontalGroup(leftLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelEdit, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        leftLayout.setVerticalGroup(leftLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelEdit, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));

        jSplitPane.setDividerLocation(306);
        jSplitPane.setLeftComponent(jPanelLeftSplit);
        jSplitPane.setRightComponent(buildCanvas());
    }

    /**
     * The window height at which the tallest symbol editor, Process with its examples, fits into the Function tab
     * without a scrollbar. It is measured with a Process editor of an unused symbol, laid out in the Function tab, so
     * it holds for every display scale, font and language.
     *
     * @return the window height
     */
    private int heightForTallestSymbolEditor()
    {
        // java.lang.Process has the same simple name
        cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.Process probe
                = new cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.Process(
                        new LayoutElement(null, EnumSymbol.PROCESS.getInstance(null)),
                flowchartEditManager, getMaxBalloonSizeCallback());
        Component view = jScrollPaneFunction.getViewport().getView();
        Dimension size = super.getSize();
        jScrollPaneFunction.setViewportView(probe);
        // tall enough that no scrollbar narrows the editor while it is measured
        super.setSize(size.width, PROBE_WINDOW_HEIGHT);
        // the symbol description wraps at the width the editor gets, which changes the editor's height, so it is laid
        // out again until its height settles
        int formHeight = -1;
        for (int pass = 0; pass < 5; pass++) {
            invalidateTree(probe);
            validate();
            int height = probe.getPreferredSize().height;
            if (height == formHeight) {
                break;
            }
            formHeight = height;
        }
        int aroundFunctionTab = super.getHeight() - jScrollPaneFunction.getViewport().getExtentSize().height;
        jScrollPaneFunction.setViewportView(view);
        super.setSize(size);
        validate();
        return aroundFunctionTab + formHeight;
    }

    private static void invalidateTree(Component component)
    {
        component.invalidate();
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                invalidateTree(child);
            }
        }
    }

    /**
     * The tab "Function": the function form of the focused element, or a note that the symbol has none.
     */
    private JPanel buildFunctionTab()
    {
        JLabel jLabelFunction = new JLabel(I18n.tr("mainWindow.function.none"), SwingConstants.CENTER);
        jPanelInnerFunction.setPreferredSize(new Dimension(0, 0));
        GroupLayout innerLayout = new GroupLayout(jPanelInnerFunction);
        jPanelInnerFunction.setLayout(innerLayout);
        innerLayout.setHorizontalGroup(innerLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelFunction, DEFAULT_SIZE, 170, Short.MAX_VALUE)
                .addContainerGap());
        innerLayout.setVerticalGroup(innerLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelFunction, DEFAULT_SIZE, 567, Short.MAX_VALUE)
                .addContainerGap());
        jScrollPaneFunction.setViewportView(jPanelInnerFunction);
        return scrollPaneTab(jScrollPaneFunction);
    }

    /**
     * The tab "Symbol text": "Default values", the text of the symbol and the texts
     * of its branches.
     */
    private JPanel buildTextTab()
    {
        jCheckBoxDefaultText.setToolTipText(I18n.tr("mainWindow.text.default.tooltip"));
        jCheckBoxDefaultText.setActionCommand("edit/defaultText");

        JPanel jPanelTextSymbol = new JPanel();
        jPanelTextSymbol.setBorder(BorderFactory.createTitledBorder(I18n.tr("mainWindow.text.symbol")));
        jScrollPaneTextSymbol.setViewportView(jTextAreaTextSymbol);
        GroupLayout symbolLayout = new GroupLayout(jPanelTextSymbol);
        jPanelTextSymbol.setLayout(symbolLayout);
        symbolLayout.setHorizontalGroup(symbolLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneTextSymbol));
        symbolLayout.setVerticalGroup(symbolLayout.createSequentialGroup()
                .addComponent(jScrollPaneTextSymbol, DEFAULT_SIZE, 170, Short.MAX_VALUE)
                .addContainerGap());

        jPanelTextSegment.setBorder(BorderFactory.createTitledBorder(I18n.tr("mainWindow.text.branches")));
        jComboBoxSegment.setActionCommand("edit/segmentText");
        GroupLayout segmentLayout = new GroupLayout(jPanelTextSegment);
        jPanelTextSegment.setLayout(segmentLayout);
        segmentLayout.setHorizontalGroup(segmentLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTextFieldTextSegment)
                .addComponent(jComboBoxSegment, 0, DEFAULT_SIZE, Short.MAX_VALUE));
        segmentLayout.setVerticalGroup(segmentLayout.createSequentialGroup()
                .addComponent(jTextFieldTextSegment, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jComboBoxSegment, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));

        jPanelInnerText.setPreferredSize(new Dimension(0, 0));
        GroupLayout innerLayout = new GroupLayout(jPanelInnerText);
        jPanelInnerText.setLayout(innerLayout);
        innerLayout.setHorizontalGroup(innerLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelTextSymbol, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelTextSegment, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(innerLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jCheckBoxDefaultText, DEFAULT_SIZE, 170, Short.MAX_VALUE)
                        .addContainerGap()));
        innerLayout.setVerticalGroup(innerLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jCheckBoxDefaultText)
                .addPreferredGap(RELATED)
                .addComponent(jPanelTextSymbol, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelTextSegment, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap(217, Short.MAX_VALUE));
        jScrollPaneText.setViewportView(jPanelInnerText);
        return scrollPaneTab(jScrollPaneText);
    }

    /**
     * A tab of the edit panel that holds only the given scroll pane.
     */
    private static JPanel scrollPaneTab(JScrollPane scrollPane)
    {
        JPanel tab = new JPanel();
        GroupLayout tabLayout = new GroupLayout(tab);
        tab.setLayout(tabLayout);
        tabLayout.setHorizontalGroup(tabLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(scrollPane, DEFAULT_SIZE, 188, Short.MAX_VALUE));
        tabLayout.setVerticalGroup(tabLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(scrollPane, DEFAULT_SIZE, 585, Short.MAX_VALUE));
        return tab;
    }

    /**
     * The canvas (plátno) in its scroll pane.
     */
    private JScrollPane buildCanvas()
    {
        jScrollPaneDiagram.setHorizontalScrollBar(new JScrollBarDiagram(JScrollBar.HORIZONTAL));
        jScrollPaneDiagram.setVerticalScrollBar(new JScrollBarDiagram(JScrollBar.VERTICAL));
        jScrollPaneDiagram.setMinimumSize(new Dimension(101, 20));
        jScrollPaneDiagram.setPreferredSize(new Dimension(690, 417));

        jPanelDiagram.setBackground(new Color(255, 255, 255));
        jPanelDiagram.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
        jPanelDiagram.setPreferredSize(new Dimension(0, 0));
        // the flowchart is painted, the canvas holds no components; the empty layout gives it no minimum size
        GroupLayout canvasLayout = new GroupLayout(jPanelDiagram);
        jPanelDiagram.setLayout(canvasLayout);
        canvasLayout.setHorizontalGroup(canvasLayout.createParallelGroup(Alignment.LEADING)
                .addGap(0, 0, Short.MAX_VALUE));
        canvasLayout.setVerticalGroup(canvasLayout.createParallelGroup(Alignment.LEADING)
                .addGap(0, 0, Short.MAX_VALUE));
        jScrollPaneDiagram.setViewportView(jPanelDiagram);
        return jScrollPaneDiagram;
    }

    /**
     * The menu bar: File, Edit, Algorithm library, Layouts, Settings, "Language / Jazyk", Help. The constructor fills
     * in the library and the layouts.
     */
    private JMenuBar buildMenuBar()
    {
        JMenu jMenuFile = new JMenu(I18n.tr("menu.file"));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.new", "16-New", ctrl(KeyEvent.VK_N), e -> newDiagram()));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.open", "16-Open", ctrl(KeyEvent.VK_O),
                e -> chooseAndOpenDiagram()));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.save", "16-Save", ctrl(KeyEvent.VK_S), e -> save()));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.saveAs", "16-SaveAs",
                KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.ALT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK),
                e -> saveAs()));
        jMenuFile.addSeparator();
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.exportImage", "16-Export_image", null,
                e -> exportImage()));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.exportPdf", "16-Export_pdf", null, e -> exportPdf()));
        jMenuFile.addSeparator();
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.importCode", "16-Import_Code", null,
                e -> showCodeImport()));
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.exportCode", "16-Export_Code", null,
                e -> showCodeExport()));
        jMenuFile.addSeparator();
        jMenuFile.add(menuItem(new JMenuItem(), "menu.file.exit", null, KeyStroke.getKeyStroke(KeyEvent.VK_F4,
                InputEvent.ALT_DOWN_MASK), e -> exit()));

        // the constructor copies these items into the symbol popup menu and adds the edit manager as their listener
        jMenuEdit.setText(I18n.tr("menu.edit"));
        jMenuEdit.setActionCommand("edit");
        jMenuEdit.addMenuListener(new MenuListener()
        {
            @Override
            public void menuSelected(MenuEvent e)
            {
                flowchartEditManager.updateEditMenuEnablers();
            }

            @Override
            public void menuDeselected(MenuEvent e)
            {
            }

            @Override
            public void menuCanceled(MenuEvent e)
            {
            }
        });
        jMenuEdit.add(menuItem(jMenuItemUndo, "menu.edit.undo", "16-Undo", ctrl(KeyEvent.VK_Z), e -> undo()));
        jMenuItemUndo.setEnabled(false);
        jMenuEdit.add(menuItem(jMenuItemRedo, "menu.edit.redo", "16-Redo", ctrl(KeyEvent.VK_Y), e -> redo()));
        jMenuItemRedo.setEnabled(false);
        jMenuEdit.addSeparator();
        jMenuEdit.add(menuItem(jMenuItemCut, "menu.edit.cut", "16-Cut", ctrl(KeyEvent.VK_X), null));
        jMenuItemCut.setActionCommand("edit/cut");
        jMenuEdit.add(menuItem(jMenuItemCopy, "menu.edit.copy", "16-Copy", ctrl(KeyEvent.VK_C), null));
        jMenuItemCopy.setActionCommand("edit/copy");
        jMenuEdit.add(menuItem(jMenuItemPaste, "menu.edit.paste", "16-Paste", ctrl(KeyEvent.VK_V), null));
        jMenuItemPaste.setActionCommand("edit/paste");
        jMenuEdit.addSeparator();
        jMenuEdit.add(menuItem(jMenuItemDelete, "menu.edit.delete", "16-Delete",
                KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), null));
        jMenuItemDelete.setActionCommand("edit/delete");

        jMenuAlgorithms.setText(I18n.tr("menu.library"));

        jMenuLayouts.setText(I18n.tr("menu.layouts"));
        jMenuLayouts.setActionCommand("layout");
        jMenuLayouts.addSeparator();
        jMenuLayoutSetting.setText(I18n.tr("menu.layouts.settings"));
        jMenuLayoutSetting.setActionCommand("layout/setting");
        jMenuLayouts.add(jMenuLayoutSetting);

        JMenu jMenuConfiguration = new JMenu(I18n.tr("menu.settings"));
        jMenuConfiguration.setActionCommand("settings");
        jMenuConfiguration.add(menuItem(new JMenuItem(), "menu.settings.options", "16-Settings", null,
                e -> showSettings()));

        JMenu jMenuHelp = new JMenu(I18n.tr("menu.help"));
        jMenuHelp.setActionCommand("help");
        jMenuHelp.add(menuItem(new JMenuItem(), "menu.help.guide", null, KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0),
                e -> openGuide()));
        jMenuHelp.addSeparator();
        jMenuHelp.add(menuItem(new JMenuItem(), "menu.help.update", null, null, e -> showUpdate()));
        jMenuHelp.addSeparator();
        jMenuHelp.add(menuItem(new JMenuItem(), "menu.help.about", null, null, e -> showAbout()));

        JMenuBar jMenuBar = new JMenuBar();
        jMenuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(147, 152, 161)));
        jMenuBar.add(jMenuFile);
        jMenuBar.add(jMenuEdit);
        jMenuBar.add(jMenuAlgorithms);
        jMenuBar.add(jMenuLayouts);
        jMenuBar.add(jMenuConfiguration);
        jMenuBar.add(buildLanguageMenu());
        jMenuBar.add(jMenuHelp);
        return jMenuBar;
    }

    /**
     * The menu "Language / Jazyk", always in both languages and in a menu of its own, so it is found whatever the UI
     * language: one item per language, each named in its own language, with the current UI language checked. A
     * choice is saved; a different language takes effect after a restart.
     */
    private JMenu buildLanguageMenu()
    {
        JMenu jMenuLanguage = new JMenu(I18n.tr("menu.language"));
        ButtonGroup languageGroup = new ButtonGroup();
        for (Language language : Language.values()) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(language.nativeName(),
                    language == UiLanguage.current());
            item.addActionListener(e -> languageChosen(language));
            languageGroup.add(item);
            jMenuLanguage.add(item);
        }
        return jMenuLanguage;
    }

    /**
     * Saves the chosen language. For a language other than the current one it offers a restart, in the chosen
     * language.
     */
    private void languageChosen(Language language)
    {
        SettingsHolder.settings.setLanguage(language);
        if (language == UiLanguage.current()) {
            return;
        }
        String title = I18n.trIn(language, "language.restart.title");
        if (!canRestart()) {
            MyJOptionPane.showMessageDialog(this, I18n.trIn(language, "language.restart.manual"), title,
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String restartNow = I18n.trIn(language, "language.restart.now");
        Object[] options = {restartNow, I18n.trIn(language, "language.restart.later")};
        int answer = MyJOptionPane.showOptionDialog(this, I18n.trIn(language, "language.restart.message"), title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, restartNow);
        if (answer == 0) {
            exit(true);
        }
    }

    /**
     * @return true when this instance can start a new one (Windows, running from the jar), as a restart
     * ({@link #exit(boolean)}) needs
     */
    private static boolean canRestart()
    {
        return GlobalFunctions.isWindows() && SettingsHolder.MY_FILE != null && SettingsHolder.MY_FILE.isFile();
    }

    /**
     * Sets up a menu item.
     *
     * @param item the item to set up
     * @param key the key of its text, where {@code &} marks the mnemonic
     * @param icon the name of its 16 px icon in {@code /img/menuitems/}, or null
     * @param accelerator its keyboard shortcut, or null
     * @param action its action, or null (the edit manager listens to the symbol items)
     * @return the item
     */
    private static JMenuItem menuItem(JMenuItem item, String key, String icon, KeyStroke accelerator,
            ActionListener action)
    {
        I18n.apply(item, key);
        if (icon != null) {
            item.setIcon(new ImageIcon(MainWindow.class.getResource("/img/menuitems/" + icon + ".png")));
        }
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
        if (action != null) {
            item.addActionListener(action);
        }
        return item;
    }

    private static KeyStroke ctrl(int keyCode)
    {
        return KeyStroke.getKeyStroke(keyCode, InputEvent.CTRL_DOWN_MASK);
    }

    private void showSettings()
    {
        jFrameSettings.setLocationRelativeTo(this);
        jFrameSettings.setVisible(true);
    }

    private void exportPdf()
    {
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.PDF, I18n.tr("mainWindow.exportPdf.title"),
                null);
        if (file != null) {
            int prevFlowchartPadding = layout.getFlowchartPadding();
            layout.setFlowchartPadding(SettingsHolder.settings.getExportFlowchartPadding());

            VectorGraphics graphics;
            try {
                graphics = new PDFGraphics2D(file, new Dimension((int) layout.getWidth(),
                        (int) layout.getHeight()));
            } catch (FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.exportPdf.error"),
                        I18n.tr("common.error"), JOptionPane.ERROR_MESSAGE);
                return;
            }
            graphics.startExport();

            layout.setEditMode(false);
            layout.paintFlowchart(graphics, true);
            layout.setEditMode(editMode);
            layout.setFlowchartPadding(prevFlowchartPadding);

            //TODO add metadata?
            graphics.endExport();
            graphics.dispose();
            UsageStats.count(UsageStats.EXPORT_PDF);

            setStatusText(I18n.tr("mainWindow.exported", file.getPath()), 8000);
        }
    }

    private void exportImage()
    {
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.IMAGE,
                I18n.tr("mainWindow.exportImage.title"), null);
        if (file != null) {
            int prevFlowchartPadding = layout.getFlowchartPadding();
            layout.setFlowchartPadding(SettingsHolder.settings.getExportFlowchartPadding());

            String extension = file.getName().substring(file.getName().lastIndexOf('.') + 1,
                    file.getName().length());
            BufferedImage img;
            int width = (int) (layout.getWidth() * jPanelDiagram.getScale());
            int height = (int) (layout.getHeight() * jPanelDiagram.getScale());
            switch (extension) {
                case "wbmp":
                    img = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);
                    break;
                case "gif":
                case "png":
                    if (SettingsHolder.settings.isExportTransparency()) {
                        img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                        break;
                    }
                default:
                    img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                    break;
            }
            Graphics2D g2d = img.createGraphics();
            if (!SettingsHolder.settings.isExportTransparency() || (!extension.equals("gif") && !extension.equals(
                    "png"))) {
                g2d.setColor(Color.WHITE);
                g2d.fill(new Rectangle((int) (layout.getWidth() * jPanelDiagram.getScale()),
                        (int) (layout.getHeight() * jPanelDiagram.getScale())));
            }
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.scale(jPanelDiagram.getScale(), jPanelDiagram.getScale());
            layout.setEditMode(false);
            layout.paintFlowchart(g2d, false);
            layout.setEditMode(editMode);
            layout.setFlowchartPadding(prevFlowchartPadding);
            g2d.dispose();

            try {
                if (!ImageIO.write(img, extension, file)) {
                    MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.exportImage.failed"),
                            I18n.tr("common.error"), JOptionPane.ERROR_MESSAGE);
                    return;
                }
                UsageStats.count(UsageStats.EXPORT_IMAGE);
            } catch (IOException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.exportImage.error"),
                        I18n.tr("common.error"), JOptionPane.ERROR_MESSAGE);
                return;
            }
            setStatusText(I18n.tr("mainWindow.exported", file.getPath()), 8000);
        }
    }

    private void chooseAndOpenDiagram()
    {
        File file = MyFileChooser.openFileDialog(MyFileChooser.FilterType.XML_AND_PSDIAGRAM,
                I18n.tr("mainWindow.open.title"));
        if (file != null) {
            openDiagram(file);
        }
    }

    private void save()
    {
        if (SettingsHolder.settings.getActualFlowchartFile() == null || SettingsHolder.settings.isDontSaveDirectly()) {
            saveAs();
        } else {
            try {
                if (SettingsHolder.settings.getActualFlowchartFile().getName().endsWith(".xml")) {
                    marshal(layout.getFlowchart(), SettingsHolder.settings.getActualFlowchartFile(), true);
                } else {
                    marshal(new FlowchartSaveContainer(layout.getFlowchart()),
                            SettingsHolder.settings.getActualFlowchartFile(), true);
                }
                flowchartCrashRecovery.updateSavedFlowchart();
                UsageStats.count(UsageStats.SAVE);
                setStatusText(I18n.tr("mainWindow.saved", SettingsHolder.settings.getActualFlowchartFile().getPath()),
                        3500);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.save.error"),
                        I18n.tr("mainWindow.save.error.title"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void newDiagram()
    {
        if (!checkIfSaved(true)) {
            return;
        }
        if (!editMode) {
            // switch to the edit mode
            flowchartEditManager.actionPerformed(new ActionEvent(jButtonToolEdit,
                    jButtonToolEdit.hashCode(), "mode/editMode"));
        }
        SettingsHolder.settings.setDontSaveDirectly(false);
        layout.setFlowchart(null);
        flowchartEditManager.loadMarkedSymbolText();
        flowchartEditManager.resetUndoManager();
        jPanelDiagram.repaint();
        SettingsHolder.settings.setActualFlowchartFile(null);
        flowchartCrashRecovery.updateSavedFlowchart();
        updateTitle();

        SwingUtilities.invokeLater(() -> {
            jScrollPaneDiagram.getVerticalScrollBar().setValue(0);
            jScrollPaneDiagram.getHorizontalScrollBar().setValue(0);
            jPanelDiagram.setTranslateX(0);
            jPanelDiagram.setTranslateY(0);
        });
    }

    private void saveAs()
    {
        String defaultName = null;
        if (SettingsHolder.settings.getActualFlowchartFile() != null) {
            defaultName = SettingsHolder.settings.getActualFlowchartFile().getName().replaceFirst(
                    "\\.[^\\" + File.separator + "]+$", "");
        }
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.PSDIAGRAM,
                I18n.tr("mainWindow.save.title"), defaultName);
        if (file != null) {
            try {
                marshal(new FlowchartSaveContainer(layout.getFlowchart()), file, true);

                SettingsHolder.settings.setDontSaveDirectly(false);
                SettingsHolder.settings.setActualFlowchartFile(file);
                flowchartCrashRecovery.updateSavedFlowchart();
                updateTitle();
                UsageStats.count(UsageStats.SAVE);

                setStatusText(I18n.tr("mainWindow.saved", SettingsHolder.settings.getActualFlowchartFile().getPath()),
                        3500);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.save.error"),
                        I18n.tr("mainWindow.save.error.title"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void undo()
    {
        if (jMenuItemUndo.isEnabled()) {
            flowchartEditManager.undo();
        }
    }

    private void redo()
    {
        if (jMenuItemRedo.isEnabled()) {
            flowchartEditManager.redo();
        }
    }

    private void showCodeImport()
    {
        jFrameCodeImport.setLocationRelativeTo(this);
        jFrameCodeImport.setVisible(true);
    }

    private void showCodeExport()
    {
        for (LayoutSegment segment : layout.getFlowchart()) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    if (!element.getSymbol().areCommandsValid()) {
                        MyJOptionPane.showMessageDialog(null, I18n.tr("mainWindow.codeExport.invalid"),
                                I18n.tr("mainWindow.codeExport.invalid.title"), JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                }
            }
        }

        jFrameCodeExport.setLocationRelativeTo(this);
        jFrameCodeExport.setVisible(true);
    }

    /**
     * Opens the user guide on the web in the browser. When no browser can be opened, a message shows the address.
     */
    private void openGuide()
    {
        String url = SettingsHolder.guideUrl();
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try {
                Desktop.getDesktop().browse(URI.create(url));
                return;
            } catch (IOException ex) {
                MyExceptionHandler.handle(ex);
            }
        }
        MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.guide.noBrowser", url),
                I18n.tr("mainWindow.guide.title"), JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAbout()
    {
        jFrameAbout.setLocationRelativeTo(this);
        jFrameAbout.setVisible(true);
    }

    private void showUpdate()
    {
        jFrameUpdate.setLocationRelativeTo(this);
        jFrameUpdate.setVisible(true);
    }

    /**
     * Starts the main window of the application. It takes no
     * parameters.
     * <p>
     * @param args
     */
    public static void main(final String args[])
    {
        /*
         * Create and display the form
         */
        SwingUtilities.invokeLater(() -> {
            Thread.currentThread().setUncaughtExceptionHandler(new MyExceptionHandler());

            File flowchartToOpen = null;
            if (args.length > 0 && new File(args[0]).isFile()) {
                flowchartToOpen = new File(args[0]);
            }

            new MainWindow(flowchartToOpen).setVisible(true);
            if (args.length > 0 && args[0].equals("-updated")) {
                MyJOptionPane.showMessageDialog(null,
                        I18n.tr("mainWindow.updated",
                                SettingsHolder.PSDIAGRAM_VERSION + "-" + SettingsHolder.PSDIAGRAM_BUILD),
                        I18n.tr("mainWindow.updated.title"), JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    /**
     * Shows the information text in the bottom left corner of the
     * application for the given number of milliseconds.
     *
     * @param text the information text to show
     * @param delay the time in milliseconds for which the information text should
     * be shown
     */
    public static void setStatusText(String text, int delay)
    {
        jLabelStatus.setText(text);
        statusTimer.setInitialDelay(delay);
        statusTimer.restart();
    }

    /**
     * Sets the edit mode of the application to the requested state.
     * This method should be synchronized with the FlowchartEditManager.
     *
     * @param editMode the requested state of the edit mode
     */
    public void setEditMode(boolean editMode)
    {
        if (this.editMode == editMode) {
            return;
        }
        if (editMode) {
            if (animationMode) {
                flowchartDebugManager.actionPerformed(new ActionEvent(jButtonToolAnimation,
                        jButtonToolAnimation.hashCode(), "mode/animationMode"));
            }
            try {
                jButtonToolEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource(
                        "/img/toolBar/24-Unlock.png")));
            } catch (NullPointerException e) {
                throw new Error("Error while loading toolbar image!");
            }
            jButtonToolEdit.setSelected(true);
            jPanelDiagram.addMouseListener(flowchartEditManager);
            jPanelDiagram.addMouseMotionListener(flowchartEditManager);
            jPanelDiagram.addKeyListener(flowchartEditManager);
            jTextAreaTextSymbol.addFocusListener(flowchartEditManager);
            jTextFieldTextSegment.addFocusListener(flowchartEditManager);

            if (jPanelVariables.isVisible()) {
                jPanelVariables.setVisible(false);
                ((GroupLayout) jPanelLeftSplit.getLayout()).replace(jPanelVariables, jPanelEdit);
                jPanelEdit.setVisible(true);
            }

            flowchartEditManager.updateUndoRedoEnablers();
            for (Component component : getAllComponents(jPanelLeftSplit)) {
                component.setEnabled(true);
            }

            // TODO tohle je priprava na shovavani leveho panelu v rezimu nahledu
//            jSplitPane.setLeftComponent(jPanelLeftSplit);
//            jSplitPane.setDividerLocation(jSplitPane.getLastDividerLocation());
//            jSplitPane.setDividerSize(new javax.swing.JSplitPane().getDividerSize());
//            jPanelDiagram.setTranslateX(jPanelDiagram.getTranslateX() - jSplitPane.getDividerLocation());
            jTextAreaTextSymbol.getDocument().addDocumentListener(flowchartEditManager);
            jTextFieldTextSegment.getDocument().addDocumentListener(flowchartEditManager);
            flowchartCrashRecovery.startPolling();
        } else {
            try {
                jButtonToolEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource(
                        "/img/toolBar/24-Lock.png")));
            } catch (NullPointerException e) {
                throw new Error("Error while loading toolbar image!");
            }
            jButtonToolEdit.setSelected(false);
            jPanelDiagram.removeMouseListener(flowchartEditManager);
            jPanelDiagram.removeMouseMotionListener(flowchartEditManager);
            jPanelDiagram.removeKeyListener(flowchartEditManager);
            jTextAreaTextSymbol.removeFocusListener(flowchartEditManager);
            jTextFieldTextSegment.removeFocusListener(flowchartEditManager);
            jTextAreaTextSymbol.getDocument().removeDocumentListener(flowchartEditManager);
            jTextFieldTextSegment.getDocument().removeDocumentListener(flowchartEditManager);
            jTextAreaTextSymbol.setText("");
            jTextFieldTextSegment.setText("");
            jButtonToolUndo.setEnabled(false);
            jButtonToolRedo.setEnabled(false);
            jMenuItemUndo.setEnabled(false);
            jMenuItemRedo.setEnabled(false);
            for (Component component : getAllComponents(jPanelLeftSplit)) {
                component.setEnabled(false);
            }

            // TODO tohle je priprava na shovavani leveho panelu v rezimu nahledu
//            jSplitPane.setLeftComponent(null);
//            jSplitPane.setDividerLocation(0);
//            jSplitPane.setDividerSize(0);
//            jPanelDiagram.setTranslateX(jPanelDiagram.getTranslateX() + jSplitPane.getLastDividerLocation());
            flowchartCrashRecovery.stopPolling();
        }
        layout.setEditMode(editMode);
        this.editMode = editMode;
    }

    /**
     * Sets the animation mode of the application to the requested state.
     * This method should be synchronized with the FlowchartAnimationManager.
     *
     * @param animationMode the requested state of the animation mode
     */
    public void setAnimationMode(boolean animationMode)
    {
        if (this.animationMode == animationMode) {
            return;
        }
        if (animationMode) {
            if (editMode) {
                flowchartEditManager.actionPerformed(new ActionEvent(jButtonToolEdit,
                        jButtonToolEdit.hashCode(), "mode/editMode"));
            }
            jMenuLayouts.setEnabled(false);
            jButtonToolAnimation.setSelected(true);
            jSliderZoom.addKeyListener(flowchartDebugManager); // so the playback shortcuts are available even when the slider has the focus
            jSliderSpeed.addKeyListener(flowchartDebugManager);
            jPanelDiagram.addKeyListener(flowchartDebugManager);
            jPanelDiagram.addMouseListener(flowchartDebugManager);
            jPanelDiagram.addMouseMotionListener(flowchartDebugManager);
            jButtonToolPlayPause.setEnabled(true);
            jButtonToolNext.setEnabled(true);
            jButtonToolStop.setEnabled(true);
            jButtonLaunch.setEnabled(true);
            jSliderSpeed.setEnabled(true);

            if (jPanelEdit.isVisible()) {
                jPanelEdit.setVisible(false);
                ((GroupLayout) jPanelLeftSplit.getLayout()).replace(jPanelEdit, jPanelVariables);
                jPanelVariables.setVisible(true);
            }

            for (Component component : getAllComponents(jPanelLeftSplit)) {
                component.setEnabled(true);
            }
        } else {
            jMenuLayouts.setEnabled(true);
            jButtonToolAnimation.setSelected(false);
            jSliderZoom.removeKeyListener(flowchartDebugManager);
            jSliderSpeed.removeKeyListener(flowchartDebugManager);
            jPanelDiagram.removeKeyListener(flowchartDebugManager);
            jPanelDiagram.removeMouseListener(flowchartDebugManager);
            jPanelDiagram.removeMouseMotionListener(flowchartDebugManager);
            jButtonToolPlayPause.setEnabled(false);
            jButtonToolPrevious.setEnabled(false);
            jButtonToolNext.setEnabled(false);
            jButtonToolStop.setEnabled(false);
            jButtonLaunch.setEnabled(false);
            jSliderSpeed.setEnabled(false);
            for (Component component : getAllComponents(jPanelLeftSplit)) {
                component.setEnabled(false);
            }
        }
        this.animationMode = animationMode;
    }

    /**
     * Returns the state of the edit mode of the application.
     *
     * @return the state of the edit mode of the application
     */
    public boolean getEditMode()
    {
        return editMode;
    }

    /**
     * Returns the state of the animation mode of the application.
     *
     * @return the state of the animation mode of the application
     */
    public boolean getAnimationMode()
    {
        return animationMode;
    }

    /**
     * Repaints the canvas on which the flowchart is
     * drawn.
     */
    public void repaintJPanelDiagram()
    {
        jPanelDiagram.repaint();
    }

    /*
     * public void dispatchKeyEventToSymbolTextArea(KeyEvent ke) {
     * if (!jTextAreaTextSymbol.requestFocusInWindow()
     * && (jTabbedPaneEdit.getSelectedIndex() != 0
     * || (jScrollPaneFunction.getViewport().getView() instanceof
     * AbstractSymbolFunctionForm &&
     * ((AbstractSymbolFunctionForm)jScrollPaneFunction.getViewport().getView()).hasCommandsToSet())))
     * {
     * // it wasn't possible to set the focus, the function tab is probably selected.. the text of the
     * symbol is inserted only if the symbol has no functions to set
     * return;
     * }
     * jTextAreaTextSymbol.setCaretPosition(jTextAreaTextSymbol.getDocument().getLength());
     * jTextAreaTextSymbol.dispatchEvent(ke);
     * }
     */
    /**
     * Sets the enabled parameter of the "Delete symbol" item in the "Edit" menu to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemDeleteEnabled(boolean enabled)
    {
        jMenuItemDelete.setEnabled(enabled);
    }

    /**
     * Sets the enabled parameter of the "Cut symbol" item in the "Edit" menu to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemCutEnabled(boolean enabled)
    {
        jMenuItemCut.setEnabled(enabled);
    }

    /**
     * Sets the enabled parameter of the "Copy symbol" item in the "Edit" menu
     * to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemCopyEnabled(boolean enabled)
    {
        jMenuItemCopy.setEnabled(enabled);
    }

    /**
     * Sets the enabled parameter of the "Paste symbol" item in the "Edit" menu to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemPasteEnabled(boolean enabled)
    {
        jMenuItemPaste.setEnabled(enabled);
    }

    /**
     * Requests the focus for the canvas with the flowchart.
     */
    public void setJPanelDiagramFocus()
    {
        jPanelDiagram.requestFocusInWindow();
    }

    /**
     * Sets the visible parameter of the text field for entering the segment text to the
     * requested state.
     *
     * @param visible the requested state of the text field
     */
    public void setJPanelTextSegmentVisible(boolean visible)
    {
        jPanelTextSegment.setVisible(visible);
    }

    /**
     * Returns true when the X coordinate of the flowchart transformation was changed
     * by the scrollbar.
     *
     * @return true when the X coordinate of the flowchart transformation was changed
     * by the scrollbar
     */
    public boolean graphicsXTransformedByScrollbar()
    {
        return graphicsXTransformedByScrollbar;
    }

    /**
     * Returns true when the Y coordinate of the flowchart transformation was changed
     * by the scrollbar.
     *
     * @return true when the Y coordinate of the flowchart transformation was changed
     * by the scrollbar
     */
    public boolean graphicsYTransformedByScrollbar()
    {
        return graphicsYTransformedByScrollbar;
    }

    /**
     * Returns the AffineTransform instance used to display the
     * flowchart.
     *
     * @return the AffineTransform instance used to display the
     * flowchart
     */
    public AffineTransform getAffineTransform()
    {
        return affineTransform;
    }

    /**
     * Returns the X value of the Translate function of the flowchart canvas.
     *
     * @return the X value of the Translate function of the flowchart canvas
     */
    public double getTranslateX()
    {
        return jPanelDiagram.getTranslateX();
    }

    /**
     * Returns the Y value of the Translate function of the flowchart canvas.
     *
     * @return the Y value of the Translate function of the flowchart canvas
     */
    public double getTranslateY()
    {
        return jPanelDiagram.getTranslateY();
    }

    /**
     * Sets the requested zoom of the flowchart.
     *
     * @param scale the requested zoom of the flowchart
     * @param anchorPoint
     */
    public void setScale(double scale, Point2D anchorPoint)
    {
        jPanelDiagram.setScale(scale, anchorPoint);
    }

    /**
     * Returns the current zoom of the flowchart.
     *
     * @return the current zoom of the flowchart
     */
    public double getScale()
    {
        return jPanelDiagram.getScale();
    }

    /**
     * Sets the requested text value of the zoom label.
     *
     * @param text the requested text value of the zoom label
     */
    public void setJLabelZoomText(String text)
    {
        jLabelZoom.setText(text);
    }

    /*
     * public void setJTextAreaSymbolTextText(String text) {
     * jTextAreaTextSymbol.setText(text);
     * }
     */
    /**
     * Sets the optimal size of the panel for editing the symbol/segment text.
     */
    public void packJPanelInnerText()
    {
        jPanelInnerText.setPreferredSize(jPanelInnerText.getLayout().minimumLayoutSize(
                jPanelInnerText));
        jScrollPaneText.revalidate();
    }

    /**
     * Returns the JTabbedPane that represents the form for editing a symbol.
     *
     * @return the JTabbedPane that represents the form for editing a symbol
     */
    public JTabbedPane getJTabbedPaneEdit()
    {
        return jTabbedPaneEdit;
    }

    /**
     * Sets the given form for setting its functions for the displayed symbol.
     * If null is given, information that the symbol function
     * can't be set is put in its place.
     *
     * @param component the form for setting the symbol function of the currently focused symbol
     */
    public void setJScrollPaneFunctionViewportView(Component component)
    {
        if (component == null) {
            jScrollPaneFunction.setViewportView(jPanelInnerFunction);
        } else {
            jScrollPaneFunction.setViewportView(component);
        }
    }

    /**
     * Returns the currently set form for setting the symbol function.
     *
     * @return the currently set form for setting the symbol function
     */
    public Component getJScrollPaneFunctionViewportView()
    {
        return jScrollPaneFunction.getViewport().getView();
    }

    /**
     * Returns the currently used layout of the flowchart.
     *
     * @return the currently used layout of the flowchart
     */
    public Layout getFlowchartLayout()
    {
        return layout;
    }

    /**
     * Returns the FlowchartOverlookManager, which takes care of the general user
     * manipulation of the canvas.
     *
     * @return the FlowchartOverlookManager instance in use
     */
    public FlowchartOverlookManager getFlowchartOverlookManager()
    {
        return flowchartOverlookManager;
    }

    public static void marshal(Object object, File file, boolean formated) throws JAXBException, FileNotFoundException
    {
        marshal(object, new FileOutputStream(file), formated);
    }

    public static void marshal(Object object, OutputStream os, boolean formated) throws JAXBException
    {
        Marshaller jAXBmarshaller = jAXBcontext.createMarshaller();
        jAXBmarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, formated);
        jAXBmarshaller.marshal(object, os);
    }

    public static Object unmarshal(File file) throws JAXBException, FileNotFoundException
    {
        return unmarshal(new FileInputStream(file));
    }

    public static Object unmarshal(InputStream is) throws JAXBException
    {
        Object object = jAXBcontext.createUnmarshaller().unmarshal(is);

        Flowchart<LayoutSegment, LayoutElement> flowchart = null;
        if (object instanceof FlowchartSaveContainer) {
            flowchart = ((FlowchartSaveContainer) object).flowchart;
        } else if (object instanceof FlowchartRecovery) {
            flowchart = ((FlowchartRecovery) object).flowchartSaveContainer.flowchart;
        } else if (object instanceof Flowchart) {
            flowchart = GlobalFunctions.unsafeCast(object);
        }
        if (flowchart != null) {
            ensureBackwardCompatibility(flowchart);
            DefaultTexts.localize(flowchart);
        }

        return object;
    }

    private static void ensureBackwardCompatibility(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    Map<String, String> commands = element.getSymbol().getCommands();
                    if (commands != null) {
                        for (String key : commands.keySet()) {
                            String command = commands.get(key);
                            if (command == null) {
                                continue;
                            }

                            // ignore everything inside quotes
                            String[] commandWithoutQ = RegexFunctions.splitString(command, "\"([^\"\\\\]|\\\\.)*\"?");
                            for (int i = 0; i < commandWithoutQ.length; i += 2) {
                                commandWithoutQ[i] = commandWithoutQ[i].replace("==", "=");
                            }

                            String cmnd = "";
                            for (String commandPart : commandWithoutQ) {
                                cmnd += commandPart;
                            }

                            commands.put(key, cmnd);
                        }
                    }
                }
            }
        }
    }

    /*
     * public void packJPanelInnerFunction() {
     * jPanelInnerFunction.setPreferredSize(jPanelInnerFunction.getLayout().minimumLayoutSize(jPanelInnerFunction));
     * jScrollPaneFunction.revalidate();
     * }
     */
 /*
     * public Graphics getJPanelDiagramGraphics() {
     * return jPanelDiagram.getGraphics();
     * }
     */
    private TransferHandler createTransferHandler()
    {
        return new TransferHandler()
        {
            @Override
            public boolean importData(TransferSupport ts)
            {
                try {
                    if (canImport(ts)) {
                        java.util.List<File> fileList = GlobalFunctions.unsafeCast(
                                ts.getTransferable().getTransferData(DataFlavor.javaFileListFlavor));
                        openDiagram(fileList.get(0));
                    }
                } catch (UnsupportedFlavorException | IOException e) {
                    throw new RuntimeException(e);
                }
                return true;
            }

            @Override
            public boolean canImport(TransferSupport ts)
            {
                if (ts.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    try {
                        java.util.List<File> fileList = GlobalFunctions.unsafeCast(
                                ts.getTransferable().getTransferData(DataFlavor.javaFileListFlavor));
                        if (fileList != null && fileList.size() == 1 && (fileList.get(0).getName().endsWith(
                                ".xml") || fileList.get(0).getName().endsWith(".psdiagram"))) {
                            return true;
                        }
                    } catch (InvalidDnDOperationException ex) {
                        return true; // for an unknown reason it throws an error on drop; it works with return true
                    } catch (UnsupportedFlavorException | IOException ex) {
                    }
                }

                return false;
            }
        };
    }

    private static JAXBContext createJAXBContext()
    {
        try {
            return JAXBContext.newInstance(FlowchartSaveContainer.class, FlowchartRecovery.class,
                    Flowchart.class,
                    LayoutSegment.class, LayoutElement.class, Comment.class, Decision.class,
                    Ellipsis.class, For.class, Goto.class, GotoLabel.class, IO.class, LoopEnd.class,
                    LoopStart.class,
                    cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Process.class,
                    StartEnd.class, SubRoutine.class, Switch.class);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
        return null;
    }

    /**
     * @return false if the flowchart is not saved and user didn't decide what to do with it
     */
    private boolean checkIfSaved(boolean askAboutIt)
    {
        Boolean userWantedToSave = null;
        boolean saved = false;

        if (layout.getFlowchart().getMainSegment().size() > 2) { // the flowchart is empty, there is no point in saving it.. even if it was not empty before
            if (SettingsHolder.settings.getActualFlowchartFile() == null) {
                if (askAboutIt) {
                    userWantedToSave = askAboutSavingAndSave();
                }
            } else {
                try (ByteArrayOutputStream baosCurrent = new ByteArrayOutputStream();
                        ByteArrayOutputStream baosSaved = new ByteArrayOutputStream();) {

                    if (SettingsHolder.settings.getActualFlowchartFile().getName().endsWith(".xml")) {
                        marshal(layout.getFlowchart(), baosCurrent, false);
                    } else {
                        marshal(new FlowchartSaveContainer(layout.getFlowchart()), baosCurrent, false);
                    }
                    // unmarshaling first in order to ensure backward compatibility is not breaking the matching below
                    marshal(unmarshal(SettingsHolder.settings.getActualFlowchartFile()), baosSaved, false);

                    if (!Arrays.equals(baosCurrent.toByteArray(), baosSaved.toByteArray())) {
                        if (askAboutIt) {
                            userWantedToSave = askAboutSavingAndSave();
                        }
                    } else {
                        saved = true;
                    }
                } catch (JAXBException | IOException ex) {
                    MyExceptionHandler.handle(ex);
                }
            }

            if (Boolean.TRUE.equals(userWantedToSave)) {
                saved = true;
            }

            return saved || userWantedToSave != null;
        } else {
            return true;
        }
    }

    private Boolean askAboutSavingAndSave()
    {
        int n = MyJOptionPane.showConfirmDialog(
                this,
                I18n.tr("mainWindow.unsaved"),
                I18n.tr("mainWindow.unsaved.title"),
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (n == JOptionPane.CANCEL_OPTION || n == JOptionPane.CLOSED_OPTION) {
            return null;
        } else if (n == JOptionPane.YES_OPTION) {
            save();
            return true;
        }
        return false;
    }

    /**
     * Loads the flowchart that was just generated.
     * 
     * @param flowchart the flowchart to load
     * @return true when the loading succeeded
     */
    public boolean openGeneratedDiagram(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        if (!checkIfSaved(true)) {
            return false;
        }
        // switch to the edit mode
        if (!editMode) {
            flowchartEditManager.actionPerformed(new ActionEvent(jButtonToolEdit,
                    jButtonToolEdit.hashCode(), "mode/editMode"));
        }

        SettingsHolder.settings.setDontSaveDirectly(false);
        layout.setFlowchart(flowchart);
        flowchartEditManager.loadMarkedSymbolText();
        flowchartEditManager.resetUndoManager();
        jPanelDiagram.repaint();

        SettingsHolder.settings.setActualFlowchartFile(null);
        flowchartCrashRecovery.updateSavedFlowchart();
        updateTitle();
        flowchartEditManager.revalidateSymbolCommands();

        setStatusText(I18n.tr("mainWindow.generated"), 8000);

        SwingUtilities.invokeLater(() -> {
            jScrollPaneDiagram.getVerticalScrollBar().setValue(0);
            jScrollPaneDiagram.getHorizontalScrollBar().setValue(0);
            jPanelDiagram.setTranslateX(0);
            jPanelDiagram.setTranslateY(0);
        });
        return true;
    }

    private void updateTitle()
    {
        if (SettingsHolder.settings.getActualFlowchartFile() == null) {
            super.setTitle(WINDOW_TITLE);
        } else {
            String fileName = SettingsHolder.settings.getActualFlowchartFile().getName();
            super.setTitle(fileName.substring(0, fileName.lastIndexOf('.')) + " - " + WINDOW_TITLE);
        }
    }

    private void openDiagram(File file)
    {
        if (!checkIfSaved(true)) {
            return;
        }
        try {
            Flowchart<LayoutSegment, LayoutElement> flowchart;
            if (file.getName().endsWith(".xml")) {
                flowchart = GlobalFunctions.unsafeCast(unmarshal(file));
            } else {
                FlowchartSaveContainer flowchartSaveContainer = GlobalFunctions.unsafeCast(unmarshal(file));
                flowchart = flowchartSaveContainer.flowchart;
            }
            openDiagram(flowchart, file);
        } catch (JAXBException | FileNotFoundException ex) {
            MyExceptionHandler.handle(ex);
            MyJOptionPane.showMessageDialog(this, I18n.tr("mainWindow.open.error"),
                    I18n.tr("mainWindow.open.error.title"), JOptionPane.ERROR_MESSAGE);
            if (SettingsHolder.settings.getActualFlowchartFile() != null
                    && SettingsHolder.settings.getActualFlowchartFile().equals(file)) {
                SettingsHolder.settings.setActualFlowchartFile(null);
                flowchartCrashRecovery.updateSavedFlowchart();
            }
        }
    }

    // Do not use this method unless you know what you are doing. openDiagram(File file) method is prefered.
    private void openDiagram(Flowchart<LayoutSegment, LayoutElement> flowchart, File file)
    {
        SettingsHolder.settings.setDontSaveDirectly(false);

        this.setJScrollPaneFunctionViewportView(null); // resets the form for setting the symbol function
        // switch to preview mode
        if (editMode) {
            flowchartEditManager.actionPerformed(new ActionEvent(jButtonToolEdit,
                    jButtonToolEdit.hashCode(), "mode/editMode"));
        } else if (animationMode) {
            flowchartDebugManager.actionPerformed(new ActionEvent(jButtonToolAnimation,
                    jButtonToolAnimation.hashCode(), "mode/animationMode"));
        }

        layout.setFlowchart(flowchart);
        flowchartEditManager.resetUndoManager();
        jPanelDiagram.repaint();

        SettingsHolder.settings.setActualFlowchartFile(file);
        flowchartCrashRecovery.updateSavedFlowchart();
        updateTitle();
        flowchartEditManager.revalidateSymbolCommands();

        if (file != null) {
            setStatusText(I18n.tr("mainWindow.opened", SettingsHolder.settings.getActualFlowchartFile().getPath()),
                    8000);
        }

        SwingUtilities.invokeLater(() -> {
            jScrollPaneDiagram.getVerticalScrollBar().setValue(0);
            jScrollPaneDiagram.getHorizontalScrollBar().setValue(0);
            jPanelDiagram.setTranslateX(0);
            jPanelDiagram.setTranslateY(0);
        });
    }

    private ArrayList<Component> getAllComponents(Container c)
    {
        Component[] comps = c.getComponents();
        ArrayList<Component> compList = new ArrayList<>();
        for (Component comp : comps) {
            compList.add(comp);
            if (comp instanceof Container) {
                compList.addAll(getAllComponents((Container) comp));
            }
        }
        return compList;
    }

    private void loadLayoutSettings()
    {
        ArrayList<JMenuItem> menuItems = layout.getSettings();
        if (menuItems == null || menuItems.isEmpty()) {
            jMenuLayoutSetting.setEnabled(false);
        } else {
            jMenuLayoutSetting.setEnabled(true);
            for (JMenuItem menuItem : menuItems) {
                /*
                 * menuItem.addActionListener(new ActionListener() {
                 * @Override
                 * public void actionPerformed(ActionEvent ae) {
                 * if (animationMode) {
                 * layoutSettingsChanged = true;
                 * }
                 * }
                 * });
                 */
                // an option can change the text of the focused symbol; later, after the layout has processed the click
                menuItem.addActionListener(ae -> SwingUtilities.invokeLater(() -> {
                    if (getEditMode()) {
                        flowchartEditManager.loadMarkedSymbolText();
                    }
                }));
                jMenuLayoutSetting.add(menuItem);
            }
        }
    }

    public MaxBalloonSizeCallback getMaxBalloonSizeCallback()
    {
        return new MaxBalloonSizeCallback()
        {
            @Override
            public Dimension getMaxBalloonSize()
            {
                return MainWindow.this.jSplitPane.getSize();
            }
        };
    }

    private void exit()
    {
        exit(false);
    }

    /**
     * Closes the window and ends this instance, after asking about an unsaved flowchart.
     *
     * @param restart true to start a new instance first, which opens the same flowchart
     */
    private void exit(boolean restart)
    {
        if (!checkIfSaved(true)) {
            return;
        }
        flowchartCrashRecovery.stopPolling();
        flowchartCrashRecovery.deleteBackup();
        SettingsHolder.saveWindowState(); // the last closed window's diagram opens at the next launch (other settings were saved when changed)
        if (restart) {
            runAnotherInstance(restartArgs());
        }

        jFrameAbout.setVisible(false);
        jFrameCodeExport.setVisible(false);
        jFrameCodeImport.setVisible(false);
        jFrameSettings.setVisible(false);
        jFrameUpdate.setVisible(false);
        this.setVisible(false);
        UsageStats.flushSession();
        // the windows are hidden already; send this session's usage counts, then exit (at most a few seconds)
        new Thread(() -> {
            try {
                LaunchPing.sendUsageOnClose();
            } finally {
                System.exit(0);
            }
        }, "PSD close ping").start();
    }

    /**
     * The arguments of the instance a restart starts. With "load the last flowchart" on, the new instance opens the
     * saved window state by itself (also a library flowchart, which keeps "save as"). Otherwise the flowchart file is
     * passed on, unless it is a library flowchart, whose file must not be saved over.
     */
    private static List<String> restartArgs()
    {
        File file = SettingsHolder.settings.getActualFlowchartFile();
        if (file == null || SettingsHolder.settings.isLoadLastFlowchart() || SettingsHolder.settings.isDontSaveDirectly()) {
            return Collections.emptyList();
        }
        return Collections.singletonList(file.getAbsolutePath());
    }

    private class JPanelDiagram extends JPanel
    {

        private double translateX = 0;
        private double translateY = 0;
        private double scale = 1;

        @Override
        protected void paintComponent(Graphics grphcs)
        {
            super.paintComponent(grphcs);
            if (grphcs instanceof Graphics2D) {
                Graphics2D grphcs2D = (Graphics2D) grphcs;
                grphcs2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                //grphcs2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                //grphcs2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                double transX = translateX;
                double transY = translateY;

                /*
                 * When the flowchart is moved to the left, the panel is set to the full width, but the flowchart
                 * always has to be drawn at the start of the panel.
                 */
                if (transX < 0) {
                    transX = 0;
                }
                if (transY < 0) {
                    transY = 0;
                }
                updateAffineTransform();
                grphcs2D.translate(transX, transY);
                grphcs2D.scale(scale, scale);
                if (animationMode) {
                    flowchartDebugManager.paintFlowchart(grphcs2D);
                } else {
                    layout.paintFlowchart(grphcs2D, false);
                }
                flowchartEditManager.paint(grphcs2D);
            } else {
                throw new Error("Parameter Graphics g is not instance of Graphics2D!");
            }
        }

        private void updateAffineTransform()
        {
            double transX = translateX;
            double transY = translateY;

            /*
             * When the flowchart is moved to the left, the panel is set to the full width, but the flowchart
             * always has to be drawn at the start of the panel.
             */
            if (transX < 0) {
                transX = 0;
            }
            if (transY < 0) {
                transY = 0;
            }
            affineTransform = AffineTransform.getTranslateInstance(transX, transY);
            affineTransform.scale(scale, scale);
        }

        /**
         * This method adjusts the size of the panel inside the scrollpane so that the size causes
         * the expected changes in the scrollbars (move to the right -> widen the canvas -> the
         * horizontal scrollbar appears).
         * <p>
         * @param dmnsn
         */
        @Override
        public void setPreferredSize(Dimension dmnsn)
        {
            Dimension dim = new Dimension((int) (dmnsn.width * scale),
                    (int) (dmnsn.height * scale));
            Dimension viewSize = ((JScrollBarDiagram) jScrollPaneDiagram.getHorizontalScrollBar()).getViewSize();

            if (translateX >= 0) {
                dim.width += translateX;
            } else if (dim.width <= viewSize.width) { // if the flowchart is smaller than the scrollable area
                dim.width = viewSize.width - (int) translateX;
            } else {
                int difference = viewSize.width - dim.width - (int) translateX;
                if (difference > 0) { // the flowchart is bigger than the scrollable area, and stretching the canvas is needed only when its edge already ends at the bottom
                    dim.width += difference;
                }
            }

            if (translateY >= 0) {
                dim.height += translateY;
            } else if (dim.height <= viewSize.height) { // if the flowchart is smaller than the scrollable area
                dim.height = viewSize.height - (int) translateY;
            } else {
                int difference = viewSize.height - dim.height - (int) translateY;
                if (difference > 0) { // the flowchart is bigger than the scrollable area, and stretching the canvas is needed only when its edge already ends at the bottom
                    dim.height += difference;
                }
            }

            super.setPreferredSize(dim);
            jPanelDiagram.revalidate();
            jScrollPaneDiagram.revalidate();
        }

        public void setTranslateX(double translateX)
        {
            if (this.translateX != translateX) {
                graphicsXTransformedByScrollbar = true;
            }
            this.translateX = translateX;
            this.setPreferredSize(new Dimension((int) layout.getWidth(), (int) layout.getHeight()));
        }

        public void setTranslateY(double translateY)
        {
            if (this.translateY != translateY) {
                graphicsYTransformedByScrollbar = true;
            }
            this.translateY = translateY;
            this.setPreferredSize(new Dimension((int) layout.getWidth(), (int) layout.getHeight()));
        }

        public double getTranslateX()
        {
            return translateX;
        }

        public double getTranslateY()
        {
            return translateY;
        }

        public void setScale(double scale, Point2D anchorPoint)
        {
            if (anchorPoint == null) {
                anchorPoint = jScrollPaneDiagram.getViewport().getViewPosition();
            }

            Point2D anchorTranslated = null;
            try {
                anchorTranslated = affineTransform.createInverse().transform(anchorPoint, null);
            } catch (NoninvertibleTransformException e) {
                throw new Error("Error while transforming coordnates!");
            }

            this.scale = scale;
            this.setPreferredSize(new Dimension((int) (layout.getWidth()),
                    (int) (layout.getHeight())));

            updateAffineTransform();
            Point2D anchorPostTranslated = null;
            try {
                anchorPostTranslated = affineTransform.createInverse().transform(anchorPoint, null);
            } catch (NoninvertibleTransformException e) {
                throw new Error("Error while transforming coordnates!");
            }
            if (anchorPostTranslated != null && anchorTranslated != null) {
                double changeX = (anchorTranslated.getX() - anchorPostTranslated.getX()) * scale;
                double changeY = (anchorTranslated.getY() - anchorPostTranslated.getY()) * scale;

                JScrollBar horizontalScrollbar = jScrollPaneDiagram.getHorizontalScrollBar();
                JScrollBar verticalScrollbar = jScrollPaneDiagram.getVerticalScrollBar();
                horizontalScrollbar.setValue(horizontalScrollbar.getValue() + (int) Math.round(
                        changeX));
                verticalScrollbar.setValue(verticalScrollbar.getValue() + (int) Math.round(
                        changeY));
            }
        }

        public double getScale()
        {
            return scale;
        }

        /*
         * public AffineTransform getAffineTransform() {
         * return affineTransform;
         * }
         */
    }

    private class JScrollBarDiagram extends JScrollBar
    {

        private int value;

        public JScrollBarDiagram(int orientation)
        {
            super(orientation);
        }

        @Override
        public int getMaximum()
        {
            int maximum = super.getMaximum();
            if (super.orientation == HORIZONTAL) {
                JScrollBar theOtherScrollBar = jScrollPaneDiagram.getVerticalScrollBar();
                if (jPanelDiagram != null && theOtherScrollBar.isVisible() && jPanelDiagram.getTranslateX() < 0) {
                    maximum -= theOtherScrollBar.getWidth();
                }
            } else {
                JScrollBar theOtherScrollBar = jScrollPaneDiagram.getHorizontalScrollBar();
                if (jPanelDiagram != null && theOtherScrollBar.isVisible() && jPanelDiagram.getTranslateY() < 0) {
                    maximum -= theOtherScrollBar.getHeight();
                }
            }
            return maximum;
        }

        public Dimension getViewSize()
        {
            Dimension dimension = jScrollPaneDiagram.getViewport().getExtentSize();
            if (super.orientation == HORIZONTAL) {
                JScrollBar theOtherScrollBar = jScrollPaneDiagram.getVerticalScrollBar();
                if (theOtherScrollBar.isVisible()) {
                    dimension.width += theOtherScrollBar.getWidth();
                }
                if (super.isVisible()) {
                    dimension.height += super.getHeight();
                }
            } else {
                JScrollBar theOtherScrollBar = jScrollPaneDiagram.getHorizontalScrollBar();
                if (theOtherScrollBar.isVisible()) {
                    dimension.height += theOtherScrollBar.getHeight();
                }
                if (super.isVisible()) {
                    dimension.width += super.getWidth();
                }
            }
            return dimension;
        }

        @Override
        public void setValue(int value)
        {
            if (super.getValueIsAdjusting()) {
                super.setValue(value);
                return;
            }

            if (super.orientation == HORIZONTAL) {
                graphicsXTransformedByScrollbar = false;
            } else {
                graphicsYTransformedByScrollbar = false;
            }

            int flowchartPadding = (int) (layout.getFlowchartPadding() * getScale());
            int diagramSize;
            int viewportSize;

            if (super.orientation == HORIZONTAL) {
                value = (int) Math.round(jPanelDiagram.getTranslateX()) + this.value - value;
                diagramSize = (int) (layout.getWidth() * jPanelDiagram.getScale());
                viewportSize = getViewSize().width;
            } else {
                value = (int) Math.round(jPanelDiagram.getTranslateY()) + this.value - value;
                diagramSize = (int) (layout.getHeight() * jPanelDiagram.getScale());
                viewportSize = getViewSize().height;
            }

            // protection against the flowchart escaping too far past the edge
            if (value > 0) {
                int maxValue = viewportSize - flowchartPadding;
                if (value > maxValue) {
                    value = maxValue;
                }
            } else if (value < 0) {
                int minValue = -diagramSize + flowchartPadding;
                if (value < minValue) {
                    value = minValue;
                }
            }

            if (super.orientation == HORIZONTAL) {
                jPanelDiagram.setTranslateX(value);
            } else {
                jPanelDiagram.setTranslateY(value);
            }

            if (value >= 0) { // move the flowchart right/down
                value = 0;
            } else { // move the flowchart left/up
                int jPanelDiagramSize;
                if (super.orientation == HORIZONTAL) {
                    jPanelDiagramSize = jPanelDiagram.getPreferredSize().width;
                } else {
                    jPanelDiagramSize = jPanelDiagram.getPreferredSize().height;
                }
                int diagramSizeDifference = jPanelDiagramSize - Math.abs(value) - viewportSize;
                value = jPanelDiagramSize - viewportSize; // max value
                if (diagramSizeDifference > 0) { // the flowchart is bigger than the canvas
                    value -= diagramSizeDifference;
                }
            }

            final int val = value;
            SwingUtilities.invokeLater(new Runnable()
            {
                @Override
                public void run()
                {
                    /*
                     * This is set through a thread, because when the scrollbar is just about to appear
                     * and its value should be at max, calling super.setValue wouldn't set the max
                     * because it doesn't know yet that it has such a max value (it isn't even
                     * visible yet)
                     */
                    JScrollBarDiagram.this.superSetValue(val);
                }
            });
            superSetValue(value); // for any later queries of the value
        }

        public void superSetValue(int value)
        {
            this.value = value;
            super.setValue(value);
            jPanelDiagram.repaint();
        }

        //        public boolean shouldBeVisible()
        //        {
        //            int currentDiagramPanelSize;
        //            int viewportSize;
        //            int theOtherDiagramPanelSize;
        //            int theOtherViewportSize;
        //            int theOtherScrollBarSize;
        ////            int theOtherScrollBarValue;
        //
        //            if (super.orientation == HORIZONTAL) {
        //                currentDiagramPanelSize = jPanelDiagram.getPreferredSize().width;
        //                viewportSize = jScrollPaneDiagram.getViewport().getWidth();
        //                theOtherDiagramPanelSize = jPanelDiagram.getPreferredSize().height;
        //                theOtherViewportSize = jScrollPaneDiagram.getViewport().getHeight();
        //                theOtherScrollBarSize = jScrollPaneDiagram.getVerticalScrollBar().getWidth();
        ////                theOtherScrollBarValue = jScrollPaneDiagram.getVerticalScrollBar().getValue();
        //            } else {
        //                currentDiagramPanelSize = jPanelDiagram.getPreferredSize().height;
        //                viewportSize = jScrollPaneDiagram.getViewport().getHeight();
        //                theOtherDiagramPanelSize = jPanelDiagram.getPreferredSize().width;
        //                theOtherViewportSize = jScrollPaneDiagram.getViewport().getWidth();
        //                theOtherScrollBarSize = jScrollPaneDiagram.getHorizontalScrollBar().getHeight();
        ////                theOtherScrollBarValue = jScrollPaneDiagram.getHorizontalScrollBar().getValue();
        //            }
        //
        ////                    int a = jScrollPaneDiagram.getVerticalScrollBar().getWidth();
        ////                    int b = jPanelDiagram.getPreferredSize().height;
        ////                    int c = jScrollPaneDiagram.getViewport().getHeight();
        ////                    int d = super.getHeight();
        //            return !(currentDiagramPanelSize <= viewportSize
        //                    || (currentDiagramPanelSize <= viewportSize + theOtherScrollBarSize
        //                    && theOtherDiagramPanelSize <= theOtherViewportSize + super.getHeight())); // the horizontal scrollbar is just disappearing
        ////            return currentDiagramPanelSize > viewportSize
        ////                    && (currentDiagramPanelSize > viewportSize + theOtherScrollBarSize
        ////                    || theOtherDiagramPanelSize > theOtherViewportSize + super.getHeight());
        //            /*
        //             * Top condition: the scrollbar disappears when the current flowchart canvas is
        //             * smaller than the viewing area of the scrollpane. This may move the
        //             * flowchart down (the previous calculation with the height of the viewing area is
        //             * now wrong, because its size changed when the scrollbar disappeared),
        //             * which this tries to prevent. In this case the width of the viewing
        //             * area can change too, because the vertical scrollbar can disappear at the same
        //             * time -> the second part of the condition handles this.
        //             */
        //        }
    }

}
