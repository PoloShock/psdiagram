/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui.managers;

import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import java.awt.Cursor;
import java.awt.Image;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.JScrollBar;
import javax.swing.JSlider;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

/**
 * <p>
 * This class is the top manager of the preview mode of the application. It is also
 * the listener of the events coming from the user interface, so it takes care of
 * passing the commands on to the main window of the application.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class FlowchartOverlookManager implements MouseListener, MouseMotionListener,
        MouseWheelListener, KeyListener, ChangeListener, ActionListener
{

    private MainWindow mainWindow;
    private JScrollBar horizontalScrollbar;
    private JScrollBar verticalScrollbar;
    private JSlider sliderZoom;
    private Cursor grab = null;
    private Integer pressedCursorX = null;
    private Integer pressedCursorY = null;
    private boolean horizontalScrolled = false;
    private Point2D zoomAnchorPoint = null;

    /**
     * Constructor that makes the basic connection with the key elements of the user
     * interface.
     *
     * @param mainWindow the main window of the application
     * @param horizontalScrollbar the horizontal scrollbar of the flowchart
     * canvas
     * @param verticalScrollbar the vertical scrollbar of the flowchart canvas
     * @param sliderZoom the slider used for zooming the flowchart
     */
    public FlowchartOverlookManager(MainWindow mainWindow, JScrollBar horizontalScrollbar,
            JScrollBar verticalScrollbar, JSlider sliderZoom)
    {
        this.mainWindow = mainWindow;
        this.horizontalScrollbar = horizontalScrollbar;
        this.verticalScrollbar = verticalScrollbar;
        this.sliderZoom = sliderZoom;

        Toolkit toolkit = Toolkit.getDefaultToolkit();
        try {
            Image image = ImageIO.read(getClass().getResource(
                    "/img/cursors/cursor_grab.png").openStream());
            grab = toolkit.createCustomCursor(image, new Point(0, 0), "grab");
        } catch (IOException e) {
            throw new Error("Error while loading cursor image!");
        }
    }

    // **********************ActionListener**********************
    /**
     * Receives the events concerning the preview of the flowchart.
     *
     * @param ae the new event
     */
    @Override
    public void actionPerformed(ActionEvent ae)
    {
        String[] action = ae.getActionCommand().split("/");
        switch (action[0]) {
            case "overlook":
                switch (action[1]) {
                    case "zoomIn": {
                        int zoomValue = sliderZoom.getValue();
                        if (zoomValue == sliderZoom.getMaximum()) {
                            return;
                        }
                        sliderZoom.setValue(zoomValue + 1);
                        break;
                    }
                    case "zoomOut": {
                        int zoomValue = sliderZoom.getValue();
                        if (zoomValue == sliderZoom.getMinimum()) {
                            return;
                        }
                        sliderZoom.setValue(zoomValue - 1);
                        break;
                    }
                }
                break;
        }
    }

    // **********************MouseListener**********************
    /**
     * Method with an empty body.
     * <p>
     * @param me
     */
    @Override
    public void mouseClicked(MouseEvent me)
    {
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
     * If the control key is pressed, dragging (moving) of the flowchart
     * with the mouse starts. The focus for the flowchart canvas is also
     * requested.
     *
     * @param me the new event
     */
    @Override
    public void mousePressed(MouseEvent me)
    {
        mainWindow.setJPanelDiagramFocus();
        if (!mainWindow.getEditMode() && !mainWindow.getAnimationMode()) {
            setStartDragGrab(me);
        }
    }

    /**
     * Resets the dragging.
     *
     * @param me the new event
     */
    @Override
    public void mouseReleased(MouseEvent me)
    {
        if (pressedCursorX != null || pressedCursorY != null) {
            resetVariables(me);
        }
    }

    // **********************MouseMotionListener**********************
    /**
     * If dragging is set, it moves the flowchart along the user's
     * cursor.
     *
     * @param me the new event
     */
    @Override
    public void mouseDragged(MouseEvent me)
    {
        if (pressedCursorX != null || pressedCursorY != null) {
            if (!me.getComponent().getCursor().equals(grab)) {
                me.getComponent().setCursor(grab);
            }
            //component.scrollRectToVisible(new Rectangle(me.getX(), me.getY(), 1, 1));

            int moveX = pressedCursorX - me.getXOnScreen();
            int moveY = pressedCursorY - me.getYOnScreen();

            horizontalScrollbar.setValue(horizontalScrollbar.getValue() + moveX);
            verticalScrollbar.setValue(verticalScrollbar.getValue() + moveY);

            if (mainWindow.graphicsXTransformedByScrollbar()) {
                pressedCursorX = me.getXOnScreen();
            }
            if (mainWindow.graphicsYTransformedByScrollbar()) {
                pressedCursorY = me.getYOnScreen();
            }
        }
    }

    /**
     * Resets the dragging.
     *
     * @param me the new event
     */
    @Override
    public void mouseMoved(MouseEvent me)
    {
        if (pressedCursorX != null || pressedCursorY != null) {
            resetVariables(me);
        }
    }

    // **********************MouseWheelListener**********************
    /**
     * If the ctrl key is pressed, it zooms the flowchart in/out.<br />
     * If not, it scrolls the flowchart canvas vertically, or horizontally if
     * the alt key is pressed.
     *
     * @param mwe the new event
     */
    @Override
    public void mouseWheelMoved(MouseWheelEvent mwe)
    {
        if (mwe.isControlDown()) { // zooming
            if (mwe.getWheelRotation() < 0) { // zoom-in
                int zoomValue = sliderZoom.getValue();
                if (zoomValue == sliderZoom.getMaximum()) {
                    return;
                }
                zoomAnchorPoint = mwe.getPoint();
                sliderZoom.setValue(zoomValue + 1);
            } else { // zoom-out
                int zoomValue = sliderZoom.getValue();
                if (zoomValue == sliderZoom.getMinimum()) {
                    return;
                }
                zoomAnchorPoint = mwe.getPoint();
                sliderZoom.setValue(zoomValue - 1);
            }
            return;
        }

        // scrolling
        int totalScrollAmount = mwe.getWheelRotation() * Math.abs(mwe.getUnitsToScroll());
        if (mwe.isAltDown() || mwe.isShiftDown()) {
            horizontalScrolled = true;
            totalScrollAmount *= horizontalScrollbar.getUnitIncrement();
            horizontalScrollbar.setValue(horizontalScrollbar.getValue() + totalScrollAmount);
        } else {
            totalScrollAmount *= verticalScrollbar.getUnitIncrement();
            verticalScrollbar.setValue(verticalScrollbar.getValue() + totalScrollAmount);
        }
    }

    // **********************KeyListener**********************
    /**
     * Method with an empty body.
     * <p>
     * @param ke
     */
    @Override
    public void keyPressed(KeyEvent ke)
    {
    }

    /**
     * If the alt key is released and there was horizontal scrolling, this event
     * is consumed to prevent the native function of focusing the application menu.
     *
     * @param ke the new event
     */
    @Override
    public void keyReleased(KeyEvent ke)
    {
        if (ke.getKeyCode() == KeyEvent.VK_ALT && horizontalScrolled) { // when scrolling with ALT, losing the focus has to be prevented
            horizontalScrolled = false;
            ke.consume();
        }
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

    // **********************ChangeListener**********************
    /**
     * Zooms the flowchart out/in based on the position of the zoom
     * slider.
     *
     * @param ce the new event
     */
    @Override
    public void stateChanged(ChangeEvent ce)
    {
        int value = sliderZoom.getValue();
        mainWindow.setJLabelZoomText((value * 10) + "%");
        mainWindow.setScale(value * 0.1, zoomAnchorPoint);
        zoomAnchorPoint = null;
    }

    protected void setStartDragGrab(MouseEvent me)
    {
        pressedCursorX = me.getXOnScreen();
        pressedCursorY = me.getYOnScreen();
    }

    // ***********************************************************
    // **********************PRIVATE METHODS**********************
    // ***********************************************************
    private void resetVariables(MouseEvent me)
    {
        pressedCursorX = null;
        pressedCursorY = null;
        if (me.getComponent().getCursor().equals(grab)) {
            me.getComponent().setCursor(Cursor.getDefaultCursor());
        }
    }

}
