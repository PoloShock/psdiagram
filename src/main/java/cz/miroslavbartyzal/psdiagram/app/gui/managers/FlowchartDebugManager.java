/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers;

import cz.miroslavbartyzal.psdiagram.app.debug.DebugAnimator;
import cz.miroslavbartyzal.psdiagram.app.debug.function.FunctionManager;
import cz.miroslavbartyzal.psdiagram.app.debug.function.variables.VariableModel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.Layout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.*;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;

/**
 * This class is the top manager of the animation mode of the application. It is also
 * the listener of the events coming from the user interface, so it takes care of
 * passing the commands on to the partial classes with specific purposes.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FlowchartDebugManager implements KeyListener, ActionListener,
        MouseMotionListener, MouseListener
{

    private final MainWindow mainWindow;
    private final JSlider jSliderSpeed;
    private final JButton jButtonToolPlayPause;
    private final JButton jButtonToolPrevious;
    private final JButton jButtonToolNext;
    private final JButton jButtonToolStop;
    private final JButton jButtonLaunch;
    private final JPopupMenu breakpointPopup;
    private final Layout layout;
    private final DebugAnimator animator;
    private final VariableModel variableModel;
    private final JPanel jPanelDiagram;
    private Symbol breakpointSymbol = null;
    private FunctionManager functionManager;
    private boolean easterEgg = false;
    private Point2D easterPoint;
    private final Set<String> usedInThisRun = new HashSet<>(); // statistics: controls used in this animation run

    /**
     * Constructor that makes the basic connection with the key elements of the user
     * interface.
     *
     * @param mainWindow the main window of the application
     * @param variableModel the visual manager of the variables
     * @param jPanelDiagram the canvas of the application
     * @param jSliderSpeed the slider that controls the speed of the animation of the pass through
     * the flowchart
     * @param jButtonToolPlayPause the button for starting/pausing the animation
     * @param jButtonToolPrevious the button for a step back
     * @param jButtonToolNext the button for a step forward
     * @param jButtonToolStop the button for stopping, resetting the animation
     * @param jButtonLaunch the button for a fast forward through the flowchart
     */
    public FlowchartDebugManager(MainWindow mainWindow, VariableModel variableModel,
            JPanel jPanelDiagram, JSlider jSliderSpeed, JButton jButtonToolPlayPause,
            JButton jButtonToolPrevious, JButton jButtonToolNext, JButton jButtonToolStop,
            JButton jButtonLaunch)
    {
        this.mainWindow = mainWindow;
        this.variableModel = variableModel;
        this.jPanelDiagram = jPanelDiagram;
        this.jSliderSpeed = jSliderSpeed;
        this.jButtonToolPlayPause = jButtonToolPlayPause;
        this.jButtonToolPrevious = jButtonToolPrevious;
        this.jButtonToolNext = jButtonToolNext;
        this.jButtonToolStop = jButtonToolStop;
        this.jButtonLaunch = jButtonLaunch;
        this.layout = mainWindow.getFlowchartLayout();
        this.functionManager = new FunctionManager(this.layout, jPanelDiagram, jSliderSpeed, this);
        this.animator = functionManager.getAnimator();

        breakpointPopup = new JPopupMenu();
        JMenuItem menuItem = new JMenuItem("Vložit/Smazat breakpoint         Poklepání",
                new javax.swing.ImageIcon(getClass().getResource(
                                "/img/menuitems/16-Breakpoint.png")));
        menuItem.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent ae)
            {
                toggleBreakpoint(breakpointSymbol);
                breakpointSymbol = null;
            }
        });
        breakpointPopup.add(menuItem);
    }

    // **********************ActionListener**********************
    /**
     * Receives the events concerning the animation of the flowchart.
     *
     * @param ae the new event
     */
    @Override
    public void actionPerformed(ActionEvent ae)
    {
        String[] action = ae.getActionCommand().split("/");
        switch (action[0]) {
            case "mode": {
                if (action[1].equals("animationMode")) {
                    if (!mainWindow.getAnimationMode()) { // the show begins
                        for (LayoutSegment segment : layout.getFlowchart()) {
                            if (segment != null) {
                                for (LayoutElement element : segment) {
                                    if (element != null && element.getSymbol() != null) {
                                        element.getSymbol().resetFontStyle(Font.BOLD);
                                    }
                                }
                            }
                        }

                        variableModel.clearVariables();
                        functionManager.entryAnimMode();
                        UsageStats.count(UsageStats.ANIMATION);
                        usedInThisRun.clear();
                    } else {
                        for (LayoutSegment segment : layout.getFlowchart()) {
                            if (segment != null) {
                                for (LayoutElement element : segment) {
                                    if (element != null && element.getSymbol() != null) {
                                        element.getSymbol().resetFontStyle(Font.PLAIN);
                                    }
                                }
                            }
                        }

                        functionManager.exitAnimMode();
                        exitAnimMode();
                    }
                    mainWindow.setAnimationMode(!mainWindow.getAnimationMode());
                }
                break;
            }
            case "animation": {
                // statistics: only what the user did (a button or a keyboard shortcut), not e.g. the automatic pause
                // of FunctionManager.globalPause()
                boolean byUser = ae.getSource() instanceof AbstractButton || ae.getSource() == this;
                switch (action[1]) {
                    case "play": {
                        countOncePerRun(UsageStats.RUN_PLAY, byUser);
                        functionManager.play();
                        play();
                        break;
                    }
                    case "pause": {
                        countOncePerRun(UsageStats.RUN_PAUSE, byUser);
                        pause();
                        jButtonToolPrevious.setEnabled(functionManager.pause());
                        break;
                    }
                    case "previous": {
                        countOncePerRun(UsageStats.RUN_PREVIOUS, byUser);
                        jButtonToolPrevious.setEnabled(functionManager.previous());
                        setForwardEnabled(true);
                        break;
                    }
                    case "next": {
                        countOncePerRun(UsageStats.RUN_NEXT, byUser);
                        if (!jButtonToolPlayPause.getActionCommand().equals("animation/pause")) {
                            jButtonToolPrevious.setEnabled(functionManager.next().stepBacksNotEmpty);
                        } else {
                            functionManager.next(); // a step back isn't possible while the ball animation runs
                        }
                        break;
                    }
                    case "stop": {
                        countOncePerRun(UsageStats.RUN_STOP, byUser);
                        functionManager.stop();
                        variableModel.clearVariables();
                        stop();
                        break;
                    }
                    case "launch": {
                        countOncePerRun(UsageStats.RUN_FAST_FORWARD, byUser);
                        launch();
                        functionManager.launch();
                        break;
                    }
                }
                break;
            }
        }
    }

    /**
     * Statistics: each animation control is counted at most once per run (= switching into the animation mode), so the report
     * can show in what percentage of runs it was used.
     */
    private void countOncePerRun(String key, boolean byUser)
    {
        if (byUser && usedInThisRun.add(key)) {
            UsageStats.count(key);
        }
    }

    /**
     * Sets/removes a breakpoint on a symbol (from the context menu or by double-clicking).
     */
    private void toggleBreakpoint(Symbol symbol)
    {
        countOncePerRun(UsageStats.RUN_BREAKPOINT, true);
        functionManager.toggleBreakpoint(symbol);
    }

    // TODO umožnit "snapshot" aktuálně zobrazeného diagramu?
    /**
     * Passes the command to draw the flowchart to the Animator class.
     *
     * @param g2d the Graphics2D instance to draw the flowchart with
     */
    public void paintFlowchart(Graphics2D g2d)
    {
        animator.paintFlowchart(g2d);
    }

    /**
     * This method is called when the pass through the flowchart has reached its end.
     * It sets the animation control buttons to the right states.
     *
     * @param prevButtonEnabled true when the "Krok zpět" (Step back) function can be used
     */
    public void animationDone(boolean prevButtonEnabled)
    {
        jSliderSpeed.setEnabled(true);
        setPlayPauseButton(true);
        setForwardEnabled(false);
        jButtonToolPrevious.setEnabled(prevButtonEnabled);
        jButtonToolStop.setEnabled(true);
    }

    /**
     * Returns the last batch of variables that was used to
     * update the visual presentation of the variables.
     *
     * @return the last batch of variables that was used to update
     * the visual presentation of the variables
     */
    public HashMap<String, String> getLastUpdateVars()
    {
        return variableModel.getLastUpdateVars();
    }

    /**
     * Passes the batch of variable updates to their visual presentation.
     *
     * @param updatedVariables the variables to update
     * @return the previous states of the variables that the update changed
     */
    public HashMap<String, String> updateVariables(HashMap<String, String> updatedVariables)
    {
        HashMap<String, String> updatedVarsWithoutAdditionalInfo = removeAdditionalInfoFromVariables(
                updatedVariables);
        return variableModel.updateVariables(updatedVarsWithoutAdditionalInfo);
    }

    // **********************MouseListener**********************
    /**
     * If it is a double click aimed at some symbol,
     * it marks/unmarks that symbol as a breakpoint.
     *
     * @param me the new click event
     */
    @Override
    public void mouseClicked(MouseEvent me)
    {
        if (me.getClickCount() % 2 == 0) {
            Symbol symbol = getNoCommentSymbolContaining(layout.getFlowchart(), getTransformedPoint(
                    me.getPoint(), new Point2D.Double()));
            if (symbol != null) {
                toggleBreakpoint(symbol);
            }
        }
    }

    /**
     * Method with an empty body.
     * <p>
     * @param me
     */
    @Override
    public void mouseEntered(MouseEvent me)
    {
    }

    /**
     * Method with an empty body.
     * <p>
     * @param me
     */
    @Override
    public void mouseExited(MouseEvent me)
    {
    }

    /**
     * If it is time to show a dialog according to the platform, it shows the dialog.<br />
     * If the flowchart animation is paused and the cursor is over
     * the ball that marks the pass through the flowchart, an easter egg activates that allows
     * moving that ball. :)
     *
     * @param me
     */
    @Override
    public void mousePressed(MouseEvent me)
    {
        maybeShowPopup(me);
        if (!easterEgg && !me.isControlDown()) {
            Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
            if (!animator.isPlaying() && animator.ballContains(p.getX(), p.getY())) {
                // easter-egg! :)
                easterEgg = true;
                easterPoint = animator.getBallCoordenates();
                jPanelDiagram.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(
                        new BufferedImage(3, 3, BufferedImage.TYPE_INT_ARGB), new Point(0, 0),
                        "null"));
                MainWindow.setStatusText("Easter-egg! :)", 2000);
            } else {
                // no easter egg
                mainWindow.getFlowchartOverlookManager().setStartDragGrab(me);
            }
        }
    }

    /**
     * If it is time to show a dialog according to the platform, it shows the dialog.<br />
     * It also deactivates the easter egg, if it is running.
     *
     * @param me
     */
    @Override
    public void mouseReleased(MouseEvent me)
    {
        maybeShowPopup(me);
        if (easterEgg) {
            easterEgg = false;
            animator.setBallToPos(easterPoint.getX(), easterPoint.getY());
            easterPoint = null;
            jPanelDiagram.setCursor(Cursor.getDefaultCursor());
        }
    }

    // **********************MouseMotionListener**********************
    /**
     * Handles the easter egg, if it is running.
     *
     * @param me
     */
    @Override
    public void mouseDragged(MouseEvent me)
    {
        if (easterEgg) {
            Point2D p = getTransformedPoint(me.getPoint(), new Point2D.Double());
            animator.setBallToPos(p.getX(), p.getY());
        }
    }

    /**
     * Handles the easter egg, if it is running.
     *
     * @param me
     */
    @Override
    public void mouseMoved(MouseEvent me)
    {
        if (easterEgg) {
            easterEgg = false;
            animator.setBallToPos(easterPoint.getX(), easterPoint.getY());
            easterPoint = null;
            jPanelDiagram.setCursor(Cursor.getDefaultCursor());
        }
    }

    // **********************KeyListener**********************
    /**
     * Provides the keyboard shortcuts for controlling the animation of the
     * flowchart.
     *
     * @param ke the new key press event
     */
    @Override
    public void keyPressed(KeyEvent ke)
    {
        if (ke.getKeyCode() == KeyEvent.VK_SPACE && jButtonToolPlayPause.isEnabled()) {
            if (jButtonToolPlayPause.getActionCommand().equals("animation/play")) {
                actionPerformed(new ActionEvent(this, this.hashCode(), "animation/play"));
            } else {
                actionPerformed(new ActionEvent(this, this.hashCode(), "animation/pause"));
            }
        } else if ((ke.getKeyCode() == KeyEvent.VK_LEFT || ke.getKeyCode() == KeyEvent.VK_UP) && ke.isControlDown() && jButtonToolPrevious.isEnabled()) {
            actionPerformed(new ActionEvent(this, this.hashCode(), "animation/previous"));
        } else if ((ke.getKeyCode() == KeyEvent.VK_RIGHT || ke.getKeyCode() == KeyEvent.VK_DOWN) && ke.isControlDown() && jButtonToolNext.isEnabled()) {
            actionPerformed(new ActionEvent(this, this.hashCode(), "animation/next"));
        }
    }

    /**
     * Method with an empty body.
     * <p>
     * @param ke
     */
    @Override
    public void keyReleased(KeyEvent ke)
    {
    }

    /**
     * Method with an empty body.
     * <p>
     * @param ke
     */
    @Override
    public void keyTyped(KeyEvent ke)
    {
    }

    // ***********************************************************
    // **********************PRIVATE METHODS**********************
    // ***********************************************************
    private HashMap<String, String> removeAdditionalInfoFromVariables(HashMap<String, String> updatedVariables)
    {
        HashMap<String, String> varsWithoutAdditionalInfo = new HashMap<>(updatedVariables);
        for (String varName : varsWithoutAdditionalInfo.keySet()) {
            String varValue = varsWithoutAdditionalInfo.get(varName);
            if (varValue.matches("^\\d+\\|.*$")) {
                int idx = varValue.indexOf('|');
                varsWithoutAdditionalInfo.put(varName, varValue.substring(idx + 1));
            }
        }
        return varsWithoutAdditionalInfo;
    }

    private Symbol getNoCommentSymbolContaining(Flowchart<LayoutSegment, LayoutElement> flowchart,
            Point2D p)
    {
        Symbol symbol;
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    symbol = element.getSymbol();
                    if (!(symbol instanceof Comment) && symbol.contains(p)) {
                        return symbol;
                    }
                }
            }
        }
        return null;
    }

    private boolean maybeShowPopup(MouseEvent me)
    {
        if (me.isPopupTrigger()) {
            breakpointSymbol = getNoCommentSymbolContaining(layout.getFlowchart(),
                    getTransformedPoint(me.getPoint(), new Point2D.Double()));
            if (breakpointPopup != null && breakpointSymbol != null) {
                breakpointPopup.show(me.getComponent(), me.getX(), me.getY());
            }
            return true;
        }
        return false;
    }

    private void exitAnimMode()
    {
        setPlayPauseButton(true);
        /*
         * jButtonToolPlayPause.setEnabled(false);
         * jButtonToolPrevious.setEnabled(false);
         * jButtonToolNext.setEnabled(false);
         * jButtonToolStop.setEnabled(false);
         * jButtonLaunch.setEnabled(false);
         */
    }

    private void play()
    {
        setPlayPauseButton(false);
        jButtonToolPrevious.setEnabled(false);
        jButtonLaunch.setEnabled(false);
    }

    private void pause()
    {
        jSliderSpeed.setEnabled(true);
        setPlayPauseButton(true);
        setForwardEnabled(true);
    }

    private void stop()
    {
        jSliderSpeed.setEnabled(true);
        setPlayPauseButton(true);
        setForwardEnabled(true);
        jButtonToolPrevious.setEnabled(false);
        jButtonToolStop.setEnabled(true);
    }

    private void launch()
    {
        jSliderSpeed.setEnabled(false);
        setForwardEnabled(false);
        setPlayPauseButton(false);
        jButtonToolPlayPause.setEnabled(true);
        jButtonToolStop.setEnabled(true);
        jButtonToolPrevious.setEnabled(false);
    }

    private void setPlayPauseButton(boolean play)
    {
        if (play) {
            jButtonToolPlayPause.setIcon(new javax.swing.ImageIcon(getClass().getResource(
                    "/img/toolBar/24-Play.png")));
            jButtonToolPlayPause.setToolTipText("<html>Spustit animaci<br />(mezerník)</html>");
            jButtonToolPlayPause.setActionCommand("animation/play");
        } else {
            jButtonToolPlayPause.setIcon(new javax.swing.ImageIcon(getClass().getResource(
                    "/img/toolBar/24-Pause.png")));
            jButtonToolPlayPause.setToolTipText("<html>Pozastavit animaci<br />(mezerník)</html>");
            jButtonToolPlayPause.setActionCommand("animation/pause");
        }
    }

    private void setForwardEnabled(boolean enabled)
    {
        jButtonToolPlayPause.setEnabled(enabled);
        jButtonToolNext.setEnabled(enabled);
        jButtonLaunch.setEnabled(enabled);
    }

    private Point2D getTransformedPoint(Point2D mousePoint, Point2D destPoint)
    {
        try {
            mainWindow.getAffineTransform().createInverse().transform(mousePoint, destPoint);
        } catch (NoninvertibleTransformException e) {
            throw new Error("Error while transforming coordnates!");
        } catch (NullPointerException e) {
        }
        return destPoint;
    }

}
