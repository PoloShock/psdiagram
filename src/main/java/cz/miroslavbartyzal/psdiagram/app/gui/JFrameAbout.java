package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;

import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.Window;
import java.io.IOException;
import java.net.URI;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;

/**
 * This class represents the About window "O aplikaci PS Diagram" (About PS Diagram): the logo, the author's
 * contacts and links, the version and build, and a short note.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class JFrameAbout extends JFrame
{

    final URI webUri = URI.create(SettingsHolder.PSDIAGRAM_SERVER);
    final URI githubUri = URI.create("https://github.com/PoloShock/psdiagram");
    final URI facebookUri = URI.create("http://facebook.com/psdiagram");

    private final JLabel jLabelVersion = new JLabel("Verze: ");
    private final JLabel jLabelBuild = new JLabel("Build: ");

    // TODO email dat jako selectable
    /**
     * Creates a new JFrameAbout window.
     */
    public JFrameAbout()
    {
        buildWindow();
        // after pack(): the window keeps the width it has without the numbers
        jLabelVersion.setText(jLabelVersion.getText() + SettingsHolder.PSDIAGRAM_VERSION);
        jLabelBuild.setText(jLabelBuild.getText() + SettingsHolder.PSDIAGRAM_BUILD);
    }

    private void buildWindow()
    {
        setTitle("O aplikaci PS Diagram");
        setAlwaysOnTop(true);
        setResizable(false);
        setType(Window.Type.UTILITY);

        JLabel jLabelLogo = new JLabel("", new ImageIcon(getClass().getResource("/img/about.png")),
                SwingConstants.CENTER);
        JLabel jLabelTitle = new JLabel("PS Diagram");
        jLabelTitle.setFont(new Font("sansserif", Font.BOLD, 24));
        jLabelTitle.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel jPanelContactsCentered = new JPanel(); // FlowLayout centres the contacts block
        jPanelContactsCentered.add(buildContactsBlock());
        JPanel jPanelNote = buildNoteBlock();

        JPanel jPanelMain = new JPanel();
        jPanelMain.setBorder(BorderFactory.createTitledBorder(""));
        GroupLayout mainLayout = new GroupLayout(jPanelMain);
        jPanelMain.setLayout(mainLayout);
        mainLayout.setHorizontalGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jLabelLogo, DEFAULT_SIZE, 378, Short.MAX_VALUE)
                .addComponent(jLabelTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelNote, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanelContactsCentered, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        mainLayout.setVerticalGroup(mainLayout.createSequentialGroup()
                .addComponent(jLabelLogo)
                .addGap(0)
                .addComponent(jLabelTitle)
                .addGap(18)
                .addComponent(jPanelContactsCentered, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addComponent(jPanelNote, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));

        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelMain, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addGap(1)
                .addComponent(jPanelMain, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addGap(31));

        pack();
    }

    /**
     * The author, e-mail, web/GitHub/Facebook links, version and build.
     */
    private JPanel buildContactsBlock()
    {
        JLabel jLabelAuthor = new JLabel("Autor: Miroslav Bartyzal");
        JLabel jLabelEmail = new JLabel("Email: miroslavbartyzal@gmail.com");
        JLabel jLabelWeb = new JLabel("Web: ");
        JButton jButtonWeb = linkButton("http://psdiagram.cz", webUri);
        JLabel jLabelGit = new JLabel("GitHub: ");
        JButton jButtonGitWeb = linkButton("https://github.com/PoloShock/psdiagram", githubUri);
        JLabel jLabelFb = new JLabel("Facebook: ");
        JButton jButtonFbWeb = linkButton("http://facebook.com/psdiagram", facebookUri);

        JPanel jPanelContacts = new JPanel();
        GroupLayout layout = new GroupLayout(jPanelContacts);
        jPanelContacts.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(Alignment.LEADING, false)
                        .addComponent(jLabelBuild, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(Alignment.LEADING)
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabelWeb)
                                                .addGap(0)
                                                .addComponent(jButtonWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabelGit)
                                                .addGap(0)
                                                .addComponent(jButtonGitWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabelFb)
                                                .addGap(0)
                                                .addComponent(jButtonFbWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)))
                                .addContainerGap())
                        .addComponent(jLabelAuthor, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLabelVersion, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jLabelEmail, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelAuthor)
                .addPreferredGap(RELATED)
                .addComponent(jLabelEmail)
                .addPreferredGap(RELATED)
                .addGroup(layout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelWeb)
                        .addComponent(jButtonWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                .addPreferredGap(RELATED)
                .addGroup(layout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelGit)
                        .addComponent(jButtonGitWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                .addPreferredGap(RELATED)
                .addGroup(layout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelFb)
                        .addComponent(jButtonFbWeb, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                .addPreferredGap(RELATED)
                .addComponent(jLabelVersion)
                .addPreferredGap(RELATED)
                .addComponent(jLabelBuild)
                .addContainerGap());
        return jPanelContacts;
    }

    /**
     * The block "Další informace" (More information) with a short note about the app.
     */
    private JPanel buildNoteBlock()
    {
        JTextPane jTextPaneNote = new JTextPane();
        jTextPaneNote.setEditable(false);
        jTextPaneNote.setBorder(null);
        jTextPaneNote.setContentType("text/html");
        jTextPaneNote.setText("<html>\n<head>\n<style type=\"text/css\">\nbody { background-color:D6D9DF; }\n</style>\n</head>\n<body>\nAplikace vznikla jako bakalářská práce v roce 2011-2012.<br /><br />\nMáte-li jakékoliv dotazy, připomínky nebo nápady na vylepšení, neváhejte mne prosím kontaktovat na výše uvedeném emailu, GitHubu nebo Facebooku.\n</body>\n</html>");

        JPanel jPanelNote = new JPanel();
        jPanelNote.setBorder(BorderFactory.createTitledBorder("<html>Další informace</html>"));
        GroupLayout layout = new GroupLayout(jPanelNote);
        jPanelNote.setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTextPaneNote, PREFERRED_SIZE, 0, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTextPaneNote, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));
        return jPanelNote;
    }

    /**
     * A borderless button that looks like a hyperlink and opens the URI in the browser.
     */
    private static JButton linkButton(String text, URI uri)
    {
        JButton button = new JButton("<html>\n<FONT color=\\\"#000099\\\"><U>" + text + "</U></FONT>\n</html>");
        button.setAlignmentY(0.0F);
        button.setBorder(null);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setToolTipText(uri.toString());
        button.addActionListener(e -> {
            if (Desktop.isDesktopSupported()) {
                try {
                    Desktop.getDesktop().browse(uri);
                } catch (IOException ex) {
                    MyExceptionHandler.handle(ex);
                }
            } else {
                // TODO: error handling
            }
        });
        return button;
    }

}
