package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

import java.awt.Color;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.WindowConstants;

/**
 * This class represents the small undecorated window "Kontroluji aktualizace" (Checking for updates): a status
 * line, a progress bar and a button. The window can be dragged by any point.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class JFrameUpdateChild extends JFrame implements PropertyChangeListener
{

    private final JLabel jLabelState = new JLabel("stavová hlášení");
    private final JProgressBar jProgressBar = new JProgressBar();
    private final JButton jButton = new JButton("Zrušit");
    private Point mouseDownCompCoords;

    public JFrameUpdateChild()
    {
        buildWindow();
        jLabelState.setText(""); // after pack(), so the window has room for one line of status text

        MouseAdapter dragging = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                mouseDownCompCoords = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e)
            {
                mouseDownCompCoords = null;
            }

            @Override
            public void mouseDragged(MouseEvent e)
            {
                Point currCoords = e.getLocationOnScreen();
                setLocation(currCoords.x - mouseDownCompCoords.x,
                        currCoords.y - mouseDownCompCoords.y);
            }
        };
        super.addMouseListener(dragging);
        super.addMouseMotionListener(dragging);
    }

    public void setNoUpdateState()
    {
        if (!jButton.getText().equals("OK")) { // in an error state, don't claim to know the current version
            jProgressBar.setValue(100);
            jProgressBar.setIndeterminate(false);
            jLabelState.setText("PS Diagram je aktuální :)");
            jButton.setText("OK");
        }
    }

    private void buildWindow()
    {
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Kontroluji aktualizace");
        setAlwaysOnTop(true);
        setUndecorated(true);
        setResizable(false);
        setType(Window.Type.UTILITY);

        jProgressBar.setIndeterminate(true);
        jButton.addActionListener(e -> dispose());

        JPanel jPanelContent = new JPanel();
        jPanelContent.setBorder(BorderFactory.createTitledBorder("<html>Kontroluji aktualizace</html>"));
        GroupLayout contentLayout = new GroupLayout(jPanelContent);
        jPanelContent.setLayout(contentLayout);
        contentLayout.setHorizontalGroup(contentLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelState, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jProgressBar, DEFAULT_SIZE, 313, Short.MAX_VALUE)
                .addGroup(Alignment.TRAILING, contentLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(jButton)));
        contentLayout.setVerticalGroup(contentLayout.createSequentialGroup()
                .addComponent(jLabelState)
                .addGap(2)
                .addComponent(jProgressBar, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addGap(4)
                .addComponent(jButton, PREFERRED_SIZE, 25, PREFERRED_SIZE)
                .addGap(0));

        // the grey line around the undecorated window
        JPanel jPanelFrame = new JPanel();
        jPanelFrame.setBorder(BorderFactory.createLineBorder(new Color(153, 153, 153)));
        GroupLayout frameLayout = new GroupLayout(jPanelFrame);
        jPanelFrame.setLayout(frameLayout);
        frameLayout.setHorizontalGroup(frameLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelContent, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        frameLayout.setVerticalGroup(frameLayout.createSequentialGroup()
                .addGap(4)
                .addComponent(jPanelContent, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));

        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelFrame, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelFrame, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));

        pack();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt)
    {
        switch (evt.getPropertyName()) {
            case "status":
                jLabelState.setText((String) evt.getNewValue());
                break;
            case "error":
                jLabelState.setText((String) evt.getNewValue());
                jProgressBar.setIndeterminate(false);
                jProgressBar.setEnabled(false);
                jButton.setText("OK");
                break;
        }
    }

}
