/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */

 /*
 * MainWindow.java
 *
 * Created on 17.9.2011, 16:05:46
 */
package cz.miroslavbartyzal.psdiagram.app.gui;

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
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.RegexFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartDebugManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartEditUndoManager;
import cz.miroslavbartyzal.psdiagram.app.gui.managers.FlowchartOverlookManager;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.AbstractSymbolFunctionForm;
import cz.miroslavbartyzal.psdiagram.app.network.LaunchPing;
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
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.InvalidDnDOperationException;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.ButtonGroup;
import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollBar;
import javax.swing.JSeparator;
import javax.swing.JTabbedPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.TransferHandler.TransferSupport;
import javax.swing.event.MouseInputAdapter;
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
    private final FlowchartEditManager flowchartEditManager;
    private final FlowchartOverlookManager flowchartOverlookManager;
    private final FlowchartDebugManager flowchartDebugManager;
    private final JPanelDiagram jPnlDiagram;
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

    /**
     * Creates new form MainWindow
     */
    private MainWindow(final File flowchartToOpen)
    {
        System.setProperty("java.net.useSystemProxies", "true");
        initComponents();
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
//            rbMenuItem.addActionListener(
//                    new ActionListener()
//                    {
//
//                        @Override
//                        public void actionPerformed(ActionEvent ae) {
//                            JRadioButtonMenuItem rbMenuItem = (JRadioButtonMenuItem) ae.getSource();
//                            String enumLayoutname = rbMenuItem.getActionCommand().split("/")[1];
//                            if (!enumLayoutname.equals(SettingsHolder.settings.getSelectedLayout())) {
//                                rbMenuItem.setSelected(true);
//                                layout = EnumLayout.valueOf(enumLayoutname).getInstance(jPanelDiagram, null);
//                                loadLayoutSettings();
//                                SettingsHolder.settings.setSelectedLayout(enumLayoutname);
//                                flowchartEditManager.refreshComments(); // TODO is this necessary?
//                                jPanelDiagram.repaint();
//                            }
//                        }
//
//                    });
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

        // set the window size - among other things so it isn't bigger than the screen
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        if (super.getWidth() + 20 > screenSize.width) {
            super.setSize(screenSize.width - 20, super.getHeight());
        }
        if (super.getHeight() + 20 > screenSize.height) {
            super.setSize(super.getWidth(), screenSize.height - 20);
        }

//        super.setLocationRelativeTo(null); // same as below
//        super.setLocation(screenSize.width / 2 - super.getWidth() / 2,
//                screenSize.height / 2 - super.getHeight() / 2);
//        jFrameSettings.setLocation(screenSize.width / 2 - jFrameSettings.getWidth() / 2,
//                screenSize.height / 2 - jFrameSettings.getHeight() / 2);
//        jFrameCodeImport.setLocation(screenSize.width / 2 - jFrameCodeImport.getWidth() / 2,
//                screenSize.height / 2 - jFrameCodeImport.getHeight() / 2);
//        jFrameCodeExport.setLocation(screenSize.width / 2 - jFrameCodeExport.getWidth() / 2,
//                screenSize.height / 2 - jFrameCodeExport.getHeight() / 2);
//        jFrameAbout.setLocation(screenSize.width / 2 - jFrameAbout.getWidth() / 2,
//                screenSize.height / 2 - jFrameAbout.getHeight() / 2);
//        jFrameUpdate.setLocation(screenSize.width / 2 - jFrameUpdate.getWidth() / 2,
//                screenSize.height / 2 - jFrameUpdate.getHeight() / 2);
        // (the platform default location is used after all)
        jPnlDiagram = (JPanelDiagram) jPanelDiagram;

        // ping PS Diagram web server (launch count + anonymous usage statistics, in the background)
        LaunchPing.start(flowchartToOpen != null);
        
        /*
         * affineTransform = new AffineTransform();
         * affineTransform.setToTranslation(getTranslateX(), getTranslateY());
         * affineTransform.scale(getScale(), getScale());
         */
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
        jScrollPane1.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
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
                final JButton button = new JButton(new javax.swing.ImageIcon(getClass().getResource(
                        "/img/symbols/24-" + enumSymbol.name() + ".png")));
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

        startupFlowchartLoad(flowchartToOpen);

        updater.loadInfo(null, new Updater.InfoLoadListener()
        {
            @Override
            public void onInfoLoaded(Boolean newVersionAvailable)
            {
                if (Boolean.TRUE.equals(newVersionAvailable)) {
                    jMenuItemUpdateActionPerformed(null);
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
                super.setTitle(super.getTitle() + " (zotaveno)");
                setStatusText("Diagram byl po neočekávaném ukončení aplikace úspěšně zotaven.", 8000);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
            }

            String args[];
            if (flowchartToOpen != null) {
                args = new String[]{"\"" + flowchartToOpen.getAbsolutePath() + "\""};
            } else {
                args = new String[0];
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

    private void runAnotherInstance(String args[])
    {
        try {
            String command;
            if (SettingsHolder.JAVAW == null) {
                command = "start \"" + WINDOW_TITLE + "\" /d \"" + SettingsHolder.MY_DIR.getAbsolutePath() + "\""
                        + " \"" + SettingsHolder.MY_FILE.getAbsolutePath() + "\"";
            } else {
                command = "start \"" + WINDOW_TITLE + "\" /d \"" + SettingsHolder.MY_DIR.getAbsolutePath() + "\""
                        + " \"" + SettingsHolder.JAVAW.getAbsolutePath() + "\""
                        + " -jar \"" + SettingsHolder.MY_FILE.getAbsolutePath() + "\"";
            }
            for (String arg : args) {
                command += " \"" + arg + "\"";
            }
            Runtime.getRuntime().exec(new String[]{"cmd", "/s", "/c",
                "\"" + command + "\""});
        } catch (IOException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    /**
     * This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents()
    {

        jToolBarMenu = new javax.swing.JToolBar();
        jButtonToolNew = new javax.swing.JButton();
        jButtonToolOpen = new javax.swing.JButton();
        jButtonToolSave = new javax.swing.JButton();
        jSeparator1 = new javax.swing.JToolBar.Separator();
        jButtonToolUndo = new javax.swing.JButton();
        jButtonToolRedo = new javax.swing.JButton();
        jSeparator2 = new javax.swing.JToolBar.Separator();
        jSeparator9 = new javax.swing.JToolBar.Separator();
        jButtonToolZoomIn = new javax.swing.JButton();
        jButtonToolZoomOut = new javax.swing.JButton();
        jSeparator4 = new javax.swing.JToolBar.Separator();
        jButtonToolEdit = new javax.swing.JToggleButton();
        jSeparator3 = new javax.swing.JToolBar.Separator();
        jButtonToolAnimation = new javax.swing.JToggleButton();
        jButtonToolPlayPause = new javax.swing.JButton();
        jButtonToolPrevious = new javax.swing.JButton();
        jButtonToolNext = new javax.swing.JButton();
        jButtonToolStop = new javax.swing.JButton();
        jSeparator8 = new javax.swing.JToolBar.Separator();
        jButtonLaunch = new javax.swing.JButton();
        jSeparator13 = new javax.swing.JToolBar.Separator();
        jSliderSpeed = new javax.swing.JSlider();
        jPanelStatus = new javax.swing.JPanel();
        jSliderZoom = new javax.swing.JSlider();
        jLabelZoom = new javax.swing.JLabel();
        jLabelStatus = new javax.swing.JLabel();
        jSplitPane = new javax.swing.JSplitPane();
        jPanelLeftSplit = new javax.swing.JPanel();
        jPanelEdit = new javax.swing.JPanel();
        jPanelDetails = new javax.swing.JPanel();
        jTabbedPaneEdit = new javax.swing.JTabbedPane();
        jPanelOuterFunction = new javax.swing.JPanel();
        jScrollPaneFunction = new javax.swing.JScrollPane();
        jPanelInnerFunction = new javax.swing.JPanel();
        jLabelFunction = new javax.swing.JLabel();
        jPanelOuterText = new javax.swing.JPanel();
        jScrollPaneText = new javax.swing.JScrollPane();
        jPanelInnerText = new javax.swing.JPanel();
        jCheckBoxDefaultText = new javax.swing.JCheckBox();
        jPanelTextSymbol = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTextAreaTextSymbol = new javax.swing.JTextArea();
        jPanelTextSegment = new javax.swing.JPanel();
        jTextFieldTextSegment = new javax.swing.JTextField();
        jComboBoxSegment = new javax.swing.JComboBox<>();
        jToolBarSymbols = new javax.swing.JToolBar();
        jSeparator5 = new javax.swing.JToolBar.Separator();
        jScrollPaneDiagram = new javax.swing.JScrollPane();
        jPanelDiagram = new JPanelDiagram();
        jMenuBar1 = new javax.swing.JMenuBar();
        jMenuFile = new javax.swing.JMenu();
        jMenuItemNew = new javax.swing.JMenuItem();
        jMenuItemOpen = new javax.swing.JMenuItem();
        jMenuItemSave = new javax.swing.JMenuItem();
        jMenuItemSaveAs = new javax.swing.JMenuItem();
        jSeparator10 = new javax.swing.JPopupMenu.Separator();
        jMenuItemExportImage = new javax.swing.JMenuItem();
        jMenuItemExportPDF = new javax.swing.JMenuItem();
        jSeparator11 = new javax.swing.JPopupMenu.Separator();
        jMenuItemCodeImport = new javax.swing.JMenuItem();
        jMenuItemCodeExport = new javax.swing.JMenuItem();
        jSeparator14 = new javax.swing.JPopupMenu.Separator();
        jMenuItemExit = new javax.swing.JMenuItem();
        jMenuEdit = new javax.swing.JMenu();
        jMenuItemUndo = new javax.swing.JMenuItem();
        jMenuItemRedo = new javax.swing.JMenuItem();
        jSeparator12 = new javax.swing.JPopupMenu.Separator();
        jMenuItemCut = new javax.swing.JMenuItem();
        jMenuItemCopy = new javax.swing.JMenuItem();
        jMenuItemPaste = new javax.swing.JMenuItem();
        jSeparator6 = new javax.swing.JPopupMenu.Separator();
        jMenuItemDelete = new javax.swing.JMenuItem();
        jMenuAlgorithms = new javax.swing.JMenu();
        jMenuLayouts = new javax.swing.JMenu();
        jSeparator7 = new javax.swing.JPopupMenu.Separator();
        jMenuLayoutSetting = new javax.swing.JMenu();
        jMenuConfiguration = new javax.swing.JMenu();
        jMenuItemSettings = new javax.swing.JMenuItem();
        jMenuHelp = new javax.swing.JMenu();
        jMenuItemUpdate = new javax.swing.JMenuItem();
        jSeparator15 = new javax.swing.JPopupMenu.Separator();
        jMenuItemAbout = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle(WINDOW_TITLE);
        setIconImages(Arrays.asList(
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_16.png")),
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_32.png")),
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_48.png")),
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_64.png")),
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_128.png")),
            java.awt.Toolkit.getDefaultToolkit().createImage(getClass().getResource("/img/icon_256.png")))
    );
    setLocationByPlatform(true);
    setMinimumSize(new java.awt.Dimension(712, 550));

    jToolBarMenu.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(147, 152, 161)));
    jToolBarMenu.setFloatable(false);
    jToolBarMenu.setRollover(true);
    jToolBarMenu.setName(""); // NOI18N

    jButtonToolNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-New.png"))); // NOI18N
    jButtonToolNew.setToolTipText("<html>\nNový diagram<br />\n(Ctrl + N)\n</html>");
    jButtonToolNew.setFocusable(false);
    jButtonToolNew.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolNew.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jButtonToolNew.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemNewActionPerformed(evt);
        }
    });
    jToolBarMenu.add(jButtonToolNew);

    jButtonToolOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Open.png"))); // NOI18N
    jButtonToolOpen.setToolTipText("<html>\nOtevřít diagram<br />\n(Ctrl + O)\n</html>");
    jButtonToolOpen.setFocusable(false);
    jButtonToolOpen.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolOpen.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jButtonToolOpen.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemOpenActionPerformed(evt);
        }
    });
    jToolBarMenu.add(jButtonToolOpen);

    jButtonToolSave.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Save.png"))); // NOI18N
    jButtonToolSave.setToolTipText("<html>\nUložit diagram<br />\n(Ctrl + S)\n</html>");
    jButtonToolSave.setFocusable(false);
    jButtonToolSave.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolSave.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jButtonToolSave.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemSaveActionPerformed(evt);
        }
    });
    jToolBarMenu.add(jButtonToolSave);
    jToolBarMenu.add(jSeparator1);

    jButtonToolUndo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Undo.png"))); // NOI18N
    jButtonToolUndo.setToolTipText("<html>Zpět<br />(Ctrl + Z)</html>");
    jButtonToolUndo.setEnabled(false);
    jButtonToolUndo.setFocusable(false);
    jButtonToolUndo.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolUndo.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jButtonToolUndo.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemUndoActionPerformed(evt);
        }
    });
    jToolBarMenu.add(jButtonToolUndo);

    jButtonToolRedo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Redo.png"))); // NOI18N
    jButtonToolRedo.setToolTipText("<html>Znovu<br />(Ctrl + Y)</html>");
    jButtonToolRedo.setEnabled(false);
    jButtonToolRedo.setFocusable(false);
    jButtonToolRedo.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolRedo.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jButtonToolRedo.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemRedoActionPerformed(evt);
        }
    });
    jToolBarMenu.add(jButtonToolRedo);

    jSeparator2.setEnabled(false);
    jSeparator2.setSeparatorSize(new java.awt.Dimension(14, 10));
    jToolBarMenu.add(jSeparator2);
    jToolBarMenu.add(jSeparator9);

    jButtonToolZoomIn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-ZoomIn.png"))); // NOI18N
    jButtonToolZoomIn.setToolTipText("<html>\nPřiblížit<br />\n(Ctrl + kolečko myši)\n</html>");
    jButtonToolZoomIn.setActionCommand("overlook/zoomIn");
    jButtonToolZoomIn.setFocusable(false);
    jButtonToolZoomIn.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolZoomIn.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolZoomIn);

    jButtonToolZoomOut.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-ZoomOut.png"))); // NOI18N
    jButtonToolZoomOut.setToolTipText("<html>\nOddálit<br />\n(Ctrl + kolečko myši)\n</html>");
    jButtonToolZoomOut.setActionCommand("overlook/zoomOut");
    jButtonToolZoomOut.setFocusable(false);
    jButtonToolZoomOut.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolZoomOut.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolZoomOut);
    jToolBarMenu.add(jSeparator4);

    jButtonToolEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Unlock.png"))); // NOI18N
    jButtonToolEdit.setSelected(true);
    jButtonToolEdit.setToolTipText("Editační režim");
    jButtonToolEdit.setActionCommand("mode/editMode");
    jButtonToolEdit.setFocusable(false);
    jButtonToolEdit.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolEdit.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolEdit);
    jToolBarMenu.add(jSeparator3);

    jButtonToolAnimation.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-MagicWand.png"))); // NOI18N
    jButtonToolAnimation.setToolTipText("Animační režim");
    jButtonToolAnimation.setActionCommand("mode/animationMode");
    jButtonToolAnimation.setFocusable(false);
    jButtonToolAnimation.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolAnimation.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolAnimation);

    jButtonToolPlayPause.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Play.png"))); // NOI18N
    jButtonToolPlayPause.setToolTipText("<html>\nSpustit animaci<br />\n(Mezerník)\n</html>");
    jButtonToolPlayPause.setActionCommand("animation/play");
    jButtonToolPlayPause.setEnabled(false);
    jButtonToolPlayPause.setFocusable(false);
    jButtonToolPlayPause.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolPlayPause.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolPlayPause);

    jButtonToolPrevious.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Previous.png"))); // NOI18N
    jButtonToolPrevious.setToolTipText("<html>\nKrok zpět<br />\n(Ctrl+šipka doleva, nebo nahoru)\n</html>");
    jButtonToolPrevious.setActionCommand("animation/previous");
    jButtonToolPrevious.setEnabled(false);
    jButtonToolPrevious.setFocusable(false);
    jButtonToolPrevious.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolPrevious.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolPrevious);

    jButtonToolNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Next.png"))); // NOI18N
    jButtonToolNext.setToolTipText("<html>\nKrok vpřed<br />\n(Ctrl+šipka doprava, nebo dolu)\n</html>");
    jButtonToolNext.setActionCommand("animation/next");
    jButtonToolNext.setEnabled(false);
    jButtonToolNext.setFocusable(false);
    jButtonToolNext.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolNext.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolNext);

    jButtonToolStop.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Stop.png"))); // NOI18N
    jButtonToolStop.setToolTipText("Reset");
    jButtonToolStop.setActionCommand("animation/stop");
    jButtonToolStop.setEnabled(false);
    jButtonToolStop.setFocusable(false);
    jButtonToolStop.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonToolStop.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonToolStop);
    jToolBarMenu.add(jSeparator8);

    jButtonLaunch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/toolBar/24-Launch.png"))); // NOI18N
    jButtonLaunch.setToolTipText("<html>\nSpustit rychle<br />\n(zastaví na umístěném breakpointu)\n</html>");
    jButtonLaunch.setActionCommand("animation/launch");
    jButtonLaunch.setEnabled(false);
    jButtonLaunch.setFocusable(false);
    jButtonLaunch.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    jButtonLaunch.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jToolBarMenu.add(jButtonLaunch);

    jSeparator13.setEnabled(false);
    jToolBarMenu.add(jSeparator13);

    jSliderSpeed.setMaximum(20);
    jSliderSpeed.setToolTipText("Rychlost animace");
    jSliderSpeed.setValue(10);
    jSliderSpeed.setEnabled(false);
    jSliderSpeed.setInverted(true);
    jSliderSpeed.setPreferredSize(new java.awt.Dimension(150, 21));
    jToolBarMenu.add(jSliderSpeed);

    jPanelStatus.setBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, new java.awt.Color(147, 152, 161)));
    jPanelStatus.setPreferredSize(new java.awt.Dimension(200, 25));

    jSliderZoom.setMaximum(50);
    jSliderZoom.setMinimum(1);
    jSliderZoom.setToolTipText("Přiblížení");
    jSliderZoom.setValue(10);
    jSliderZoom.setPreferredSize(new java.awt.Dimension(150, 21));

    jLabelZoom.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
    jLabelZoom.setText("100%");
    jLabelZoom.setPreferredSize(new java.awt.Dimension(32, 21));

    javax.swing.GroupLayout jPanelStatusLayout = new javax.swing.GroupLayout(jPanelStatus);
    jPanelStatus.setLayout(jPanelStatusLayout);
    jPanelStatusLayout.setHorizontalGroup(
        jPanelStatusLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanelStatusLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabelStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jLabelZoom, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jSliderZoom, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap())
    );
    jPanelStatusLayout.setVerticalGroup(
        jPanelStatusLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelStatusLayout.createSequentialGroup()
            .addGroup(jPanelStatusLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                .addComponent(jLabelZoom, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jSliderZoom, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
    );

    jSplitPane.setDividerLocation(306);

    jPanelLeftSplit.setMinimumSize(new java.awt.Dimension(231, 0));

    jPanelDetails.setBorder(null);
    jPanelDetails.setPreferredSize(new java.awt.Dimension(188, 517));

    jPanelInnerFunction.setPreferredSize(new java.awt.Dimension(0, 0));

    jLabelFunction.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    jLabelFunction.setText("<html>\n<p style=\"text-align: center;\">\nTento symbol nemá možnost nastavení funkce.\n</p>\n</html>");

    javax.swing.GroupLayout jPanelInnerFunctionLayout = new javax.swing.GroupLayout(jPanelInnerFunction);
    jPanelInnerFunction.setLayout(jPanelInnerFunctionLayout);
    jPanelInnerFunctionLayout.setHorizontalGroup(
        jPanelInnerFunctionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelInnerFunctionLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabelFunction, javax.swing.GroupLayout.DEFAULT_SIZE, 170, Short.MAX_VALUE)
            .addContainerGap())
    );
    jPanelInnerFunctionLayout.setVerticalGroup(
        jPanelInnerFunctionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelInnerFunctionLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jLabelFunction, javax.swing.GroupLayout.DEFAULT_SIZE, 567, Short.MAX_VALUE)
            .addContainerGap())
    );

    jScrollPaneFunction.setViewportView(jPanelInnerFunction);

    javax.swing.GroupLayout jPanelOuterFunctionLayout = new javax.swing.GroupLayout(jPanelOuterFunction);
    jPanelOuterFunction.setLayout(jPanelOuterFunctionLayout);
    jPanelOuterFunctionLayout.setHorizontalGroup(
        jPanelOuterFunctionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jScrollPaneFunction, javax.swing.GroupLayout.DEFAULT_SIZE, 188, Short.MAX_VALUE)
    );
    jPanelOuterFunctionLayout.setVerticalGroup(
        jPanelOuterFunctionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jScrollPaneFunction, javax.swing.GroupLayout.DEFAULT_SIZE, 585, Short.MAX_VALUE)
    );

    jTabbedPaneEdit.addTab("Funkce", jPanelOuterFunction);

    jPanelInnerText.setPreferredSize(new java.awt.Dimension(0, 0));

    jCheckBoxDefaultText.setText("Výchozí hodnoty");
    jCheckBoxDefaultText.setToolTipText("Nastaví text symbolu, resp. jeho větví, na základě vyplněné funkce");
    jCheckBoxDefaultText.setActionCommand("edit/defaultText");

    jPanelTextSymbol.setBorder(javax.swing.BorderFactory.createTitledBorder("<html>Text symbolu</html>"));

    jScrollPane1.setViewportView(jTextAreaTextSymbol);

    javax.swing.GroupLayout jPanelTextSymbolLayout = new javax.swing.GroupLayout(jPanelTextSymbol);
    jPanelTextSymbol.setLayout(jPanelTextSymbolLayout);
    jPanelTextSymbolLayout.setHorizontalGroup(
        jPanelTextSymbolLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jScrollPane1)
    );
    jPanelTextSymbolLayout.setVerticalGroup(
        jPanelTextSymbolLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelTextSymbolLayout.createSequentialGroup()
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 170, Short.MAX_VALUE)
            .addContainerGap())
    );

    jPanelTextSegment.setBorder(javax.swing.BorderFactory.createTitledBorder("<html>Text větví symbolu</html>"));

    jComboBoxSegment.setActionCommand("edit/segmentText");

    javax.swing.GroupLayout jPanelTextSegmentLayout = new javax.swing.GroupLayout(jPanelTextSegment);
    jPanelTextSegment.setLayout(jPanelTextSegmentLayout);
    jPanelTextSegmentLayout.setHorizontalGroup(
        jPanelTextSegmentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jTextFieldTextSegment)
        .addComponent(jComboBoxSegment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );
    jPanelTextSegmentLayout.setVerticalGroup(
        jPanelTextSegmentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanelTextSegmentLayout.createSequentialGroup()
            .addComponent(jTextFieldTextSegment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jComboBoxSegment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
    );

    javax.swing.GroupLayout jPanelInnerTextLayout = new javax.swing.GroupLayout(jPanelInnerText);
    jPanelInnerText.setLayout(jPanelInnerTextLayout);
    jPanelInnerTextLayout.setHorizontalGroup(
        jPanelInnerTextLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jPanelTextSymbol, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        .addComponent(jPanelTextSegment, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        .addGroup(jPanelInnerTextLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jCheckBoxDefaultText, javax.swing.GroupLayout.DEFAULT_SIZE, 170, Short.MAX_VALUE)
            .addContainerGap())
    );
    jPanelInnerTextLayout.setVerticalGroup(
        jPanelInnerTextLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelInnerTextLayout.createSequentialGroup()
            .addContainerGap()
            .addComponent(jCheckBoxDefaultText)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jPanelTextSymbol, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
            .addComponent(jPanelTextSegment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addContainerGap(217, Short.MAX_VALUE))
    );

    jScrollPaneText.setViewportView(jPanelInnerText);

    javax.swing.GroupLayout jPanelOuterTextLayout = new javax.swing.GroupLayout(jPanelOuterText);
    jPanelOuterText.setLayout(jPanelOuterTextLayout);
    jPanelOuterTextLayout.setHorizontalGroup(
        jPanelOuterTextLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jScrollPaneText, javax.swing.GroupLayout.DEFAULT_SIZE, 188, Short.MAX_VALUE)
    );
    jPanelOuterTextLayout.setVerticalGroup(
        jPanelOuterTextLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jScrollPaneText, javax.swing.GroupLayout.DEFAULT_SIZE, 585, Short.MAX_VALUE)
    );

    jTabbedPaneEdit.addTab("Text symbolu", jPanelOuterText);

    javax.swing.GroupLayout jPanelDetailsLayout = new javax.swing.GroupLayout(jPanelDetails);
    jPanelDetails.setLayout(jPanelDetailsLayout);
    jPanelDetailsLayout.setHorizontalGroup(
        jPanelDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jTabbedPaneEdit)
    );
    jPanelDetailsLayout.setVerticalGroup(
        jPanelDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jTabbedPaneEdit)
    );

    jToolBarSymbols.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 1, 0, 1, new java.awt.Color(147, 152, 161)));
    jToolBarSymbols.setFloatable(false);
    jToolBarSymbols.setOrientation(javax.swing.SwingConstants.VERTICAL);
    jToolBarSymbols.setRollover(true);
    jToolBarSymbols.add(jSeparator5);

    javax.swing.GroupLayout jPanelEditLayout = new javax.swing.GroupLayout(jPanelEdit);
    jPanelEdit.setLayout(jPanelEditLayout);
    jPanelEditLayout.setHorizontalGroup(
        jPanelEditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelEditLayout.createSequentialGroup()
            .addGap(0, 0, 0)
            .addComponent(jPanelDetails, javax.swing.GroupLayout.DEFAULT_SIZE, 262, Short.MAX_VALUE)
            .addGap(0, 0, 0)
            .addComponent(jToolBarSymbols, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(0, 0, 0))
    );
    jPanelEditLayout.setVerticalGroup(
        jPanelEditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(jPanelEditLayout.createSequentialGroup()
            .addGap(0, 0, 0)
            .addGroup(jPanelEditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jToolBarSymbols, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelDetails, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 615, Short.MAX_VALUE))
            .addGap(0, 0, 0))
    );

    javax.swing.GroupLayout jPanelLeftSplitLayout = new javax.swing.GroupLayout(jPanelLeftSplit);
    jPanelLeftSplit.setLayout(jPanelLeftSplitLayout);
    jPanelLeftSplitLayout.setHorizontalGroup(
        jPanelLeftSplitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jPanelEdit, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );
    jPanelLeftSplitLayout.setVerticalGroup(
        jPanelLeftSplitLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jPanelEdit, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
    );

    jSplitPane.setLeftComponent(jPanelLeftSplit);

    jScrollPaneDiagram.setHorizontalScrollBar(new JScrollBarDiagram(JScrollBar.HORIZONTAL));
    jScrollPaneDiagram.setMinimumSize(new java.awt.Dimension(101, 20));
    jScrollPaneDiagram.setPreferredSize(new java.awt.Dimension(690, 417));
    jScrollPaneDiagram.setVerticalScrollBar(new JScrollBarDiagram(JScrollBar.VERTICAL));

    jPanelDiagram.setBackground(new java.awt.Color(255, 255, 255));
    jPanelDiagram.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
    jPanelDiagram.setPreferredSize(new java.awt.Dimension(0, 0));

    javax.swing.GroupLayout jPanelDiagramLayout = new javax.swing.GroupLayout(jPanelDiagram);
    jPanelDiagram.setLayout(jPanelDiagramLayout);
    jPanelDiagramLayout.setHorizontalGroup(
        jPanelDiagramLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGap(0, 659, Short.MAX_VALUE)
    );
    jPanelDiagramLayout.setVerticalGroup(
        jPanelDiagramLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGap(0, 609, Short.MAX_VALUE)
    );

    jScrollPaneDiagram.setViewportView(jPanelDiagram);

    jSplitPane.setRightComponent(jScrollPaneDiagram);

    jMenuBar1.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(147, 152, 161)));

    jMenuFile.setText("Soubor");

    jMenuItemNew.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_N, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-New.png"))); // NOI18N
    jMenuItemNew.setMnemonic('n');
    jMenuItemNew.setText("Nový");
    jMenuItemNew.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemNewActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemNew);

    jMenuItemOpen.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_O, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Open.png"))); // NOI18N
    jMenuItemOpen.setMnemonic('o');
    jMenuItemOpen.setText("Otevřít");
    jMenuItemOpen.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemOpenActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemOpen);

    jMenuItemSave.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_S, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemSave.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Save.png"))); // NOI18N
    jMenuItemSave.setMnemonic('u');
    jMenuItemSave.setText("Uložit");
    jMenuItemSave.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemSaveActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemSave);

    jMenuItemSaveAs.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_S, java.awt.event.InputEvent.ALT_MASK | java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemSaveAs.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-SaveAs.png"))); // NOI18N
    jMenuItemSaveAs.setMnemonic('j');
    jMenuItemSaveAs.setText("Uložit Jako");
    jMenuItemSaveAs.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemSaveAsActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemSaveAs);
    jMenuFile.add(jSeparator10);

    jMenuItemExportImage.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Export_image.png"))); // NOI18N
    jMenuItemExportImage.setText("Export do obrázku");
    jMenuItemExportImage.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemExportImageActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemExportImage);

    jMenuItemExportPDF.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Export_pdf.png"))); // NOI18N
    jMenuItemExportPDF.setText("Export do PDF");
    jMenuItemExportPDF.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemExportPDFActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemExportPDF);
    jMenuFile.add(jSeparator11);

    jMenuItemCodeImport.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Import_Code.png"))); // NOI18N
    jMenuItemCodeImport.setText("Import ze zdoj. kódu");
    jMenuItemCodeImport.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemCodeImportActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemCodeImport);

    jMenuItemCodeExport.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Export_Code.png"))); // NOI18N
    jMenuItemCodeExport.setText("Export do zdoj. kódu");
    jMenuItemCodeExport.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemCodeExportActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemCodeExport);
    jMenuFile.add(jSeparator14);

    jMenuItemExit.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F4, java.awt.event.InputEvent.ALT_MASK));
    jMenuItemExit.setText("Konec");
    jMenuItemExit.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemExitActionPerformed(evt);
        }
    });
    jMenuFile.add(jMenuItemExit);

    jMenuBar1.add(jMenuFile);

    jMenuEdit.setText("Úpravy");
    jMenuEdit.setActionCommand("edit");
    jMenuEdit.addMenuListener(new javax.swing.event.MenuListener()
    {
        public void menuCanceled(javax.swing.event.MenuEvent evt)
        {
        }
        public void menuDeselected(javax.swing.event.MenuEvent evt)
        {
        }
        public void menuSelected(javax.swing.event.MenuEvent evt)
        {
            jMenuEditMenuSelected(evt);
        }
    });

    jMenuItemUndo.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_Z, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemUndo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Undo.png"))); // NOI18N
    jMenuItemUndo.setText("Zpět");
    jMenuItemUndo.setEnabled(false);
    jMenuItemUndo.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemUndoActionPerformed(evt);
        }
    });
    jMenuEdit.add(jMenuItemUndo);

    jMenuItemRedo.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_Y, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemRedo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Redo.png"))); // NOI18N
    jMenuItemRedo.setText("Znovu");
    jMenuItemRedo.setEnabled(false);
    jMenuItemRedo.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemRedoActionPerformed(evt);
        }
    });
    jMenuEdit.add(jMenuItemRedo);
    jMenuEdit.add(jSeparator12);

    jMenuItemCut.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_X, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemCut.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Cut.png"))); // NOI18N
    jMenuItemCut.setText("Vyjmout symbol");
    jMenuItemCut.setActionCommand("edit/cut");
    jMenuEdit.add(jMenuItemCut);

    jMenuItemCopy.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_C, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemCopy.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Copy.png"))); // NOI18N
    jMenuItemCopy.setText("Kopírovat symbol");
    jMenuItemCopy.setActionCommand("edit/copy");
    jMenuEdit.add(jMenuItemCopy);

    jMenuItemPaste.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, java.awt.event.InputEvent.CTRL_MASK));
    jMenuItemPaste.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Copy.png"))); // NOI18N
    jMenuItemPaste.setText("Vložit symbol");
    jMenuItemPaste.setActionCommand("edit/paste");
    jMenuEdit.add(jMenuItemPaste);
    jMenuEdit.add(jSeparator6);

    jMenuItemDelete.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DELETE, 0));
    jMenuItemDelete.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Delete.png"))); // NOI18N
    jMenuItemDelete.setMnemonic('d');
    jMenuItemDelete.setText("Smazat symbol");
    jMenuItemDelete.setActionCommand("edit/delete");
    jMenuEdit.add(jMenuItemDelete);

    jMenuBar1.add(jMenuEdit);

    jMenuAlgorithms.setText("Knihovna algoritmů");
    jMenuBar1.add(jMenuAlgorithms);

    jMenuLayouts.setText("Layouty");
    jMenuLayouts.setActionCommand("layout");
    jMenuLayouts.add(jSeparator7);

    jMenuLayoutSetting.setText("Nastavení zvoleného");
    jMenuLayoutSetting.setActionCommand("layout/setting");
    jMenuLayouts.add(jMenuLayoutSetting);

    jMenuBar1.add(jMenuLayouts);

    jMenuConfiguration.setText("Nastavení");
    jMenuConfiguration.setActionCommand("settings");

    jMenuItemSettings.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/menuitems/16-Settings.png"))); // NOI18N
    jMenuItemSettings.setMnemonic('v');
    jMenuItemSettings.setText("  Volby");
    jMenuItemSettings.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemSettingsActionPerformed(evt);
        }
    });
    jMenuConfiguration.add(jMenuItemSettings);

    jMenuBar1.add(jMenuConfiguration);

    jMenuHelp.setText("Nápověda");
    jMenuHelp.setActionCommand("help");

    jMenuItemUpdate.setText("Kontrola aktualizací");
    jMenuItemUpdate.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemUpdateActionPerformed(evt);
        }
    });
    jMenuHelp.add(jMenuItemUpdate);
    jMenuHelp.add(jSeparator15);

    jMenuItemAbout.setText("O aplikaci");
    jMenuItemAbout.addActionListener(new java.awt.event.ActionListener()
    {
        public void actionPerformed(java.awt.event.ActionEvent evt)
        {
            jMenuItemAboutActionPerformed(evt);
        }
    });
    jMenuHelp.add(jMenuItemAbout);

    jMenuBar1.add(jMenuHelp);

    setJMenuBar(jMenuBar1);

    javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
    getContentPane().setLayout(layout);
    layout.setHorizontalGroup(
        layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addComponent(jToolBarMenu, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        .addComponent(jPanelStatus, javax.swing.GroupLayout.DEFAULT_SIZE, 908, Short.MAX_VALUE)
        .addComponent(jSplitPane, javax.swing.GroupLayout.DEFAULT_SIZE, 908, Short.MAX_VALUE)
    );
    layout.setVerticalGroup(
        layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
        .addGroup(layout.createSequentialGroup()
            .addComponent(jToolBarMenu, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addGap(0, 0, 0)
            .addComponent(jSplitPane)
            .addGap(0, 0, 0)
            .addComponent(jPanelStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
    );

    pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jMenuItemSettingsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemSettingsActionPerformed
        jFrameSettings.setLocationRelativeTo(this);
        jFrameSettings.setVisible(true);
    }//GEN-LAST:event_jMenuItemSettingsActionPerformed

    private void jMenuItemExportPDFActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemExportPDFActionPerformed
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.PDF, "Export PDF", null);
        if (file != null) {
            int prevFlowchartPadding = layout.getFlowchartPadding();
            layout.setFlowchartPadding(SettingsHolder.settings.getExportFlowchartPadding());

//            Document document = new Document(new com.itextpdf.text.Rectangle((float) layout.getWidth(), (float) layout.getHeight()));
//            PdfWriter writer;
//            try {
//                writer = PdfWriter.getInstance(document, new FileOutputStream(file));
//            } catch (DocumentException | FileNotFoundException ex) {
//                MyExceptionHandler.handle(ex);
//                MyJOptionPane.showMessageDialog(this, "Při vytváření PDF souboru nastala chyba!", "Chyba", JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//            document.open();
//            PdfContentByte cb = writer.getDirectContent();
//
//            Graphics2D g2d = new PdfGraphics2D(cb, (float) layout.getWidth(), (float) layout.getHeight());
//            layout.setEditMode(false);
//            layout.paintFlowchart(g2d, true);
//            layout.setEditMode(editMode);
//            layout.setFlowchartPadding(prevFlowchartPadding);
//            g2d.dispose();
//
//            //TODO add metadata?
//            document.close();
            VectorGraphics graphics;
            try {
                graphics = new PDFGraphics2D(file, new Dimension((int) layout.getWidth(),
                        (int) layout.getHeight()));
            } catch (FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, "Při vytváření PDF souboru nastala chyba!",
                        "Chyba", JOptionPane.ERROR_MESSAGE);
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

            setStatusText("Diagram byl úspěšně exportován do " + file.getPath(), 8000);
        }
    }//GEN-LAST:event_jMenuItemExportPDFActionPerformed

    private void jMenuItemExportImageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemExportImageActionPerformed
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.IMAGE, "Export obrázku",
                null);
        if (file != null) {
            int prevFlowchartPadding = layout.getFlowchartPadding();
            layout.setFlowchartPadding(SettingsHolder.settings.getExportFlowchartPadding());

            String extension = file.getName().substring(file.getName().lastIndexOf('.') + 1,
                    file.getName().length());
            BufferedImage img;
            int width = (int) (layout.getWidth() * jPnlDiagram.getScale());
            int height = (int) (layout.getHeight() * jPnlDiagram.getScale());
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
                g2d.fill(new Rectangle((int) (layout.getWidth() * jPnlDiagram.getScale()),
                        (int) (layout.getHeight() * jPnlDiagram.getScale())));
            }
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.scale(jPnlDiagram.getScale(), jPnlDiagram.getScale());
            layout.setEditMode(false);
            layout.paintFlowchart(g2d, false);
            layout.setEditMode(editMode);
            layout.setFlowchartPadding(prevFlowchartPadding);
            g2d.dispose();

            try {
                if (!ImageIO.write(img, extension, file)) {
                    MyJOptionPane.showMessageDialog(this, "Obrázek se nepodařilo vytvořit.", "Chyba",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                UsageStats.count(UsageStats.EXPORT_IMAGE);
            } catch (IOException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, "Při vytváření souboru obrázku nastala chyba!",
                        "Chyba", JOptionPane.ERROR_MESSAGE);
                return;
            }
            setStatusText("Diagram byl úspěšně exportován do " + file.getPath(), 8000);
        }
    }//GEN-LAST:event_jMenuItemExportImageActionPerformed

    private void jMenuItemOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemOpenActionPerformed
        File file = MyFileChooser.openFileDialog(MyFileChooser.FilterType.XML_AND_PSDIAGRAM,
                "Otevřít diagram");
        if (file != null) {
            openDiagram(file);
        }
    }//GEN-LAST:event_jMenuItemOpenActionPerformed

    private void jMenuItemSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemSaveActionPerformed
        if (SettingsHolder.settings.getActualFlowchartFile() == null || SettingsHolder.settings.isDontSaveDirectly()) {
            jMenuItemSaveAsActionPerformed(evt);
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
                setStatusText(
                        "Diagram byl úspěšně uložen do " + SettingsHolder.settings.getActualFlowchartFile().getPath(),
                        3500);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, "Při ukládání diagramu nastala chyba!",
                        "Diagram se nepodařilo uložit", JOptionPane.ERROR_MESSAGE);
            }
        }
    }//GEN-LAST:event_jMenuItemSaveActionPerformed

    private void jMenuItemNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemNewActionPerformed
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
            jPnlDiagram.setTranslateX(0);
            jPnlDiagram.setTranslateY(0);
        });
    }//GEN-LAST:event_jMenuItemNewActionPerformed

    private void jMenuItemSaveAsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemSaveAsActionPerformed
        String defaultName = null;
        if (SettingsHolder.settings.getActualFlowchartFile() != null) {
            defaultName = SettingsHolder.settings.getActualFlowchartFile().getName().replaceFirst(
                    "\\.[^\\" + File.separator + "]+$", "");
        }
        File file = MyFileChooser.saveFileDialog(MyFileChooser.FilterType.PSDIAGRAM,
                "Uložit diagram",
                defaultName);
        if (file != null) {
            try {
                marshal(new FlowchartSaveContainer(layout.getFlowchart()), file, true);

                SettingsHolder.settings.setDontSaveDirectly(false);
                SettingsHolder.settings.setActualFlowchartFile(file);
                flowchartCrashRecovery.updateSavedFlowchart();
                updateTitle();
                UsageStats.count(UsageStats.SAVE);

                setStatusText(
                        "Diagram byl úspěšně uložen do " + SettingsHolder.settings.getActualFlowchartFile().getPath(),
                        3500);
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
                MyJOptionPane.showMessageDialog(this, "Při ukládání diagramu nastala chyba!",
                        "Diagram se nepodařilo uložit", JOptionPane.ERROR_MESSAGE);
            }
        }
    }//GEN-LAST:event_jMenuItemSaveAsActionPerformed

    private void jMenuItemExitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemExitActionPerformed
        exit();
    }//GEN-LAST:event_jMenuItemExitActionPerformed

    private void jMenuItemUndoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemUndoActionPerformed
        if (jMenuItemUndo.isEnabled()) {
            flowchartEditManager.undo();
        }
    }//GEN-LAST:event_jMenuItemUndoActionPerformed

    private void jMenuItemRedoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemRedoActionPerformed
        if (jMenuItemRedo.isEnabled()) {
            flowchartEditManager.redo();
        }
    }//GEN-LAST:event_jMenuItemRedoActionPerformed

    private void jMenuItemCodeImportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemCodeImportActionPerformed
        jFrameCodeImport.setLocationRelativeTo(this);
        jFrameCodeImport.setVisible(true);
    }//GEN-LAST:event_jMenuItemCodeImportActionPerformed

    private void jMenuItemCodeExportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemCodeExportActionPerformed
        for (LayoutSegment segment : layout.getFlowchart()) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    if (!element.getSymbol().areCommandsValid()) {
                        MyJOptionPane.showMessageDialog(null,
                                "<html>Export diagramu do zdrojového kódu nelze provést, protože jeden nebo <br />"
                                + "více symbolů diagramu obsahuje chybu ve své funkci (symbol označen červeně).<br /><br />"
                                + "Odstraňte označené chyby a akci opakujte.</html>",
                                "Diagram obsahuje chyby", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                }
            }
        }

        jFrameCodeExport.setLocationRelativeTo(this);
        jFrameCodeExport.setVisible(true);
    }//GEN-LAST:event_jMenuItemCodeExportActionPerformed

    private void jMenuItemAboutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItemAboutActionPerformed
        jFrameAbout.setLocationRelativeTo(this);
        jFrameAbout.setVisible(true);
    }//GEN-LAST:event_jMenuItemAboutActionPerformed

    private void jMenuItemUpdateActionPerformed(java.awt.event.ActionEvent evt)//GEN-FIRST:event_jMenuItemUpdateActionPerformed
    {//GEN-HEADEREND:event_jMenuItemUpdateActionPerformed
        jFrameUpdate.setLocationRelativeTo(this);
        jFrameUpdate.setVisible(true);
    }//GEN-LAST:event_jMenuItemUpdateActionPerformed

    private void jMenuEditMenuSelected(javax.swing.event.MenuEvent evt)//GEN-FIRST:event_jMenuEditMenuSelected
    {//GEN-HEADEREND:event_jMenuEditMenuSelected
        flowchartEditManager.updateEditMenuEnablers();
    }//GEN-LAST:event_jMenuEditMenuSelected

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
                        "PS Diagram byl úspěšně aktualizován na verzi " + SettingsHolder.PSDIAGRAM_VERSION + "-" + SettingsHolder.PSDIAGRAM_BUILD + ".",
                        "Aktualizace proběhla v pořádku",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButtonLaunch;
    private javax.swing.JToggleButton jButtonToolAnimation;
    private javax.swing.JToggleButton jButtonToolEdit;
    private javax.swing.JButton jButtonToolNew;
    private javax.swing.JButton jButtonToolNext;
    private javax.swing.JButton jButtonToolOpen;
    private javax.swing.JButton jButtonToolPlayPause;
    private javax.swing.JButton jButtonToolPrevious;
    private javax.swing.JButton jButtonToolRedo;
    private javax.swing.JButton jButtonToolSave;
    private javax.swing.JButton jButtonToolStop;
    private javax.swing.JButton jButtonToolUndo;
    private javax.swing.JButton jButtonToolZoomIn;
    private javax.swing.JButton jButtonToolZoomOut;
    private javax.swing.JCheckBox jCheckBoxDefaultText;
    private javax.swing.JComboBox<String> jComboBoxSegment;
    private javax.swing.JLabel jLabelFunction;
    private static javax.swing.JLabel jLabelStatus;
    private javax.swing.JLabel jLabelZoom;
    private javax.swing.JMenu jMenuAlgorithms;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JMenu jMenuConfiguration;
    private javax.swing.JMenu jMenuEdit;
    private javax.swing.JMenu jMenuFile;
    private javax.swing.JMenu jMenuHelp;
    private javax.swing.JMenuItem jMenuItemAbout;
    private javax.swing.JMenuItem jMenuItemCodeExport;
    private javax.swing.JMenuItem jMenuItemCodeImport;
    private javax.swing.JMenuItem jMenuItemCopy;
    private javax.swing.JMenuItem jMenuItemCut;
    private javax.swing.JMenuItem jMenuItemDelete;
    private javax.swing.JMenuItem jMenuItemExit;
    private javax.swing.JMenuItem jMenuItemExportImage;
    private javax.swing.JMenuItem jMenuItemExportPDF;
    private javax.swing.JMenuItem jMenuItemNew;
    private javax.swing.JMenuItem jMenuItemOpen;
    private javax.swing.JMenuItem jMenuItemPaste;
    private javax.swing.JMenuItem jMenuItemRedo;
    private javax.swing.JMenuItem jMenuItemSave;
    private javax.swing.JMenuItem jMenuItemSaveAs;
    private javax.swing.JMenuItem jMenuItemSettings;
    private javax.swing.JMenuItem jMenuItemUndo;
    private javax.swing.JMenuItem jMenuItemUpdate;
    private javax.swing.JMenu jMenuLayoutSetting;
    private javax.swing.JMenu jMenuLayouts;
    private javax.swing.JPanel jPanelDetails;
    private javax.swing.JPanel jPanelDiagram;
    private javax.swing.JPanel jPanelEdit;
    private javax.swing.JPanel jPanelInnerFunction;
    private javax.swing.JPanel jPanelInnerText;
    private javax.swing.JPanel jPanelLeftSplit;
    private javax.swing.JPanel jPanelOuterFunction;
    private javax.swing.JPanel jPanelOuterText;
    private javax.swing.JPanel jPanelStatus;
    private javax.swing.JPanel jPanelTextSegment;
    private javax.swing.JPanel jPanelTextSymbol;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPaneDiagram;
    private javax.swing.JScrollPane jScrollPaneFunction;
    private javax.swing.JScrollPane jScrollPaneText;
    private javax.swing.JToolBar.Separator jSeparator1;
    private javax.swing.JPopupMenu.Separator jSeparator10;
    private javax.swing.JPopupMenu.Separator jSeparator11;
    private javax.swing.JPopupMenu.Separator jSeparator12;
    private javax.swing.JToolBar.Separator jSeparator13;
    private javax.swing.JPopupMenu.Separator jSeparator14;
    private javax.swing.JPopupMenu.Separator jSeparator15;
    private javax.swing.JToolBar.Separator jSeparator2;
    private javax.swing.JToolBar.Separator jSeparator3;
    private javax.swing.JToolBar.Separator jSeparator4;
    private javax.swing.JToolBar.Separator jSeparator5;
    private javax.swing.JPopupMenu.Separator jSeparator6;
    private javax.swing.JPopupMenu.Separator jSeparator7;
    private javax.swing.JToolBar.Separator jSeparator8;
    private javax.swing.JToolBar.Separator jSeparator9;
    private javax.swing.JSlider jSliderSpeed;
    private javax.swing.JSlider jSliderZoom;
    private javax.swing.JSplitPane jSplitPane;
    private javax.swing.JTabbedPane jTabbedPaneEdit;
    private javax.swing.JTextArea jTextAreaTextSymbol;
    private javax.swing.JTextField jTextFieldTextSegment;
    private javax.swing.JToolBar jToolBarMenu;
    private javax.swing.JToolBar jToolBarSymbols;
    // End of variables declaration//GEN-END:variables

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
//            jPnlDiagram.setTranslateX(jPnlDiagram.getTranslateX() - jSplitPane.getDividerLocation());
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
//            jPnlDiagram.setTranslateX(jPnlDiagram.getTranslateX() + jSplitPane.getLastDividerLocation());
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
     * Sets the enabled parameter of the "Vymazat symbol" (Delete symbol) item in the "Úpravy" (Edit) menu to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemDeleteEnabled(boolean enabled)
    {
        jMenuItemDelete.setEnabled(enabled);
    }

    /**
     * Sets the enabled parameter of the "Vyjmout symbol" (Cut symbol) item in the "Úpravy" (Edit) menu to the
     * requested state.
     *
     * @param enabled the requested state of the item
     */
    public void setjMenuItemCutEnabled(boolean enabled)
    {
        jMenuItemCut.setEnabled(enabled);
    }

    /**
     * Sets the enabled parameter of the "Kopírovat symbol" (Copy symbol) item in the "Úpravy" (Edit) menu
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
     * Sets the enabled parameter of the "Vložit symbol" (Paste symbol) item in the "Úpravy" (Edit) menu to the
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
        return jPnlDiagram.getTranslateX();
    }

    /**
     * Returns the Y value of the Translate function of the flowchart canvas.
     *
     * @return the Y value of the Translate function of the flowchart canvas
     */
    public double getTranslateY()
    {
        return jPnlDiagram.getTranslateY();
    }

    /**
     * Sets the requested zoom of the flowchart.
     *
     * @param scale the requested zoom of the flowchart
     * @param anchorPoint
     */
    public void setScale(double scale, Point2D anchorPoint)
    {
        jPnlDiagram.setScale(scale, anchorPoint);
    }

    /**
     * Returns the current zoom of the flowchart.
     *
     * @return the current zoom of the flowchart
     */
    public double getScale()
    {
        return jPnlDiagram.getScale();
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

        if (object instanceof FlowchartSaveContainer) {
            ensureBackwardCompatibility(((FlowchartSaveContainer) object).flowchart);
        } else if (object instanceof FlowchartRecovery) {
            ensureBackwardCompatibility(((FlowchartRecovery) object).flowchartSaveContainer.flowchart);
        } else if (object instanceof Flowchart) {
            ensureBackwardCompatibility(GlobalFunctions.unsafeCast(object));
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
                "<html>Diagram není uložen. Pokud jej neuložíte před jeho zavřením,<br />veškeré změny budou ztraceny.<br />Uložit nyní?</html>",
                "Diagram není uložen",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (n == JOptionPane.CANCEL_OPTION || n == JOptionPane.CLOSED_OPTION) {
            return null;
        } else if (n == JOptionPane.YES_OPTION) {
            jMenuItemSaveActionPerformed(null);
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

        setStatusText("Diagram byl úspěšně vygenerován ze zdrojového kódu", 8000);

        SwingUtilities.invokeLater(() -> {
            jScrollPaneDiagram.getVerticalScrollBar().setValue(0);
            jScrollPaneDiagram.getHorizontalScrollBar().setValue(0);
            jPnlDiagram.setTranslateX(0);
            jPnlDiagram.setTranslateY(0);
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
            MyJOptionPane.showMessageDialog(this, "Při načítání diagramu nastala chyba!",
                    "Diagram se nepodařilo otevřít", JOptionPane.ERROR_MESSAGE);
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
            setStatusText(
                    "Diagram " + SettingsHolder.settings.getActualFlowchartFile().getPath() + " byl úspěšně otevřen.",
                    8000);
        }

        SwingUtilities.invokeLater(() -> {
            jScrollPaneDiagram.getVerticalScrollBar().setValue(0);
            jScrollPaneDiagram.getHorizontalScrollBar().setValue(0);
            jPnlDiagram.setTranslateX(0);
            jPnlDiagram.setTranslateY(0);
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
        if (!checkIfSaved(true)) {
            return;
        }
        flowchartCrashRecovery.stopPolling();
        flowchartCrashRecovery.deleteBackup();
        SettingsHolder.saveWindowState(); // the last closed window's diagram opens at the next launch (other settings were saved when changed)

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
                if (jPnlDiagram != null && theOtherScrollBar.isVisible() && jPnlDiagram.getTranslateX() < 0) {
                    maximum -= theOtherScrollBar.getWidth();
                }
            } else {
                JScrollBar theOtherScrollBar = jScrollPaneDiagram.getHorizontalScrollBar();
                if (jPnlDiagram != null && theOtherScrollBar.isVisible() && jPnlDiagram.getTranslateY() < 0) {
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
                value = (int) Math.round(jPnlDiagram.getTranslateX()) + this.value - value;
                diagramSize = (int) (layout.getWidth() * jPnlDiagram.getScale());
                viewportSize = getViewSize().width;
            } else {
                value = (int) Math.round(jPnlDiagram.getTranslateY()) + this.value - value;
                diagramSize = (int) (layout.getHeight() * jPnlDiagram.getScale());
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
                jPnlDiagram.setTranslateX(value);
            } else {
                jPnlDiagram.setTranslateY(value);
            }

            if (value >= 0) { // move the flowchart right/down
                value = 0;
            } else { // move the flowchart left/up
                int jPanelDiagramSize;
                if (super.orientation == HORIZONTAL) {
                    jPanelDiagramSize = jPnlDiagram.getPreferredSize().width;
                } else {
                    jPanelDiagramSize = jPnlDiagram.getPreferredSize().height;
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
            jPnlDiagram.repaint();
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
        //                currentDiagramPanelSize = jPnlDiagram.getPreferredSize().width;
        //                viewportSize = jScrollPaneDiagram.getViewport().getWidth();
        //                theOtherDiagramPanelSize = jPnlDiagram.getPreferredSize().height;
        //                theOtherViewportSize = jScrollPaneDiagram.getViewport().getHeight();
        //                theOtherScrollBarSize = jScrollPaneDiagram.getVerticalScrollBar().getWidth();
        ////                theOtherScrollBarValue = jScrollPaneDiagram.getVerticalScrollBar().getValue();
        //            } else {
        //                currentDiagramPanelSize = jPnlDiagram.getPreferredSize().height;
        //                viewportSize = jScrollPaneDiagram.getViewport().getHeight();
        //                theOtherDiagramPanelSize = jPnlDiagram.getPreferredSize().width;
        //                theOtherViewportSize = jScrollPaneDiagram.getViewport().getWidth();
        //                theOtherScrollBarSize = jScrollPaneDiagram.getHorizontalScrollBar().getHeight();
        ////                theOtherScrollBarValue = jScrollPaneDiagram.getHorizontalScrollBar().getValue();
        //            }
        //
        ////                    int a = jScrollPaneDiagram.getVerticalScrollBar().getWidth();
        ////                    int b = jPnlDiagram.getPreferredSize().height;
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
