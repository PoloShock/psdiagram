package cz.miroslavbartyzal.psdiagram.app.gui;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;
import static javax.swing.LayoutStyle.ComponentPlacement.RELATED;
import static javax.swing.LayoutStyle.ComponentPlacement.UNRELATED;

import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.network.DownloadStatus;
import cz.miroslavbartyzal.psdiagram.app.update.ChangesCondenser;
import cz.miroslavbartyzal.psdiagram.app.update.Updater;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Calendar;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.GroupLayout.Alignment;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;

/**
 * This class represents the window "PS Diagram update": the new version, its news and
 * the download and install. When no newer version is known yet, {@link #setVisible} first checks for one in a
 * {@link JFrameUpdateChild}.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class JFrameUpdate extends JFrame implements PropertyChangeListener
{

    private final Updater updater;
    private String fileSize;
    private boolean downloadInProgress;
    private final Updater.BeforeExitListener beforeExitListener;

    // versions and download progress (sample texts that size the window, see buildWindow; never shown)
    private final JLabel jLabelOldVersion = new JLabel("1.0.2.5 (25.6.2013)");
    private final JLabel jLabelNewVersion = new JLabel("1.1.0.3 (10.9.2013)");
    private final JLabel jLabelSpeed = new JLabel("30 KB/s");
    private final JLabel jLabelSizes = new JLabel("5 KB / 2.1 MB");
    private final JProgressBar jProgressBar = new JProgressBar();
    private final JLabel jLabelStatus = new JLabel(I18n.tr("download.error.downloadFile"));
    private final JButton jButtonDoIn = new JButton(I18n.tr("update.downloadAndInstall"));
    // news (sample texts that size the window; never shown)
    private final JScrollPane jScrollPaneNews = new JScrollPane();
    private final JLabel jLabelIntro = new JLabel(I18n.tr("update.changelogIntro"));
    private final JButton jButtonWebIntro = new JButton("<html> <FONT color=\\\"#000099\\\"><U>www.psdiagram.cz/changelog</U></FONT> </html>");
    private final JLabel jLabelHeading = new JLabel("Ať žijí aktualizace!");
    private final JLabel jLabelDescription = new JLabel("<html> Konečně jsme se dočkali. Nová verze PS Diagramu přináší funkci automatických aktualizací. Nejen že je aplikace schopna sama detekovat přítomnost nových verzí, umí je dokonce stahnout a sama nainstalovat.\n<br /><br />\nPS: užijte si to :)\n</html>");
    private final JPanel jPanelChanges = new JPanel();
    private final JTextPane jTextPaneNews = new JTextPane();

    public JFrameUpdate(Updater updater, Updater.BeforeExitListener beforeExitListener)
    {
        this.updater = updater;
        this.beforeExitListener = beforeExitListener;
        super.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);

        buildWindow();
        jScrollPaneNews.getVerticalScrollBar().setUnitIncrement(10);
        jScrollPaneNews.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // prevents glitches (http://andrewtill.blogspot.cz/2012/06/jscrollpane-repainting-problems.html)
    }

    @Override
    public void setVisible(boolean visibility)
    {
        if (visibility && !super.isVisible()) {
            if (!updater.hasNewerVersion()) {
                final JFrameUpdateChild child = new JFrameUpdateChild();
                child.setLocationRelativeTo(this);
                child.setVisible(true);
                updater.loadInfo(child, new Updater.InfoLoadListener()
                {
                    @Override
                    public void onInfoLoaded(Boolean newVersionAvailable)
                    {
                        if (child.isVisible()) { // = if process wasn't canceled
                            if (Boolean.TRUE.equals(newVersionAvailable)) {
                                child.dispose();
                                setVisible(true); // call to 'self'
                            } else {
                                child.setNoUpdateState();
                            }
                        }
                    }
                });

                return;
            } else {
                setInfo(updater.getChangesCondenser()); // all is prepared -> load it
            }
        }

        super.setVisible(visibility);
    }

    private void setInfo(ChangesCondenser condenser)
    {
        String newVersion = condenser.getTopVersion();
        String ov = cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder.PSDIAGRAM_VERSION;
        String nv = newVersion;
        if (condenser.getReleaseDates() != null) {
            if (condenser.getReleaseDates().get(ov) != null) {
                ov += " (" + condenser.getReleaseDates().get(ov).get(Calendar.DAY_OF_MONTH)
                        + "." + (condenser.getReleaseDates().get(ov).get(Calendar.MONTH) + 1) // Months are 0-based
                        + "." + condenser.getReleaseDates().get(ov).get(Calendar.YEAR)
                        + ")";
            } else {
                ov += " (" + cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder.PSDIAGRAM_BUILD_DATE + ")";
            }
            if (condenser.getReleaseDates().get(nv) != null) {
                nv += " (" + condenser.getReleaseDates().get(nv).get(Calendar.DAY_OF_MONTH)
                        + "." + (condenser.getReleaseDates().get(nv).get(Calendar.MONTH) + 1) // Months are 0-based
                        + "." + condenser.getReleaseDates().get(nv).get(Calendar.YEAR)
                        + ")";
            }
        }
        jLabelOldVersion.setText(ov);
        jLabelNewVersion.setText(nv);

        resetProgress();

        int newVersionsCount = condenser.getAllVersions().size();
        if (newVersionsCount == 1 && condenser.getReleaseURLs() != null && condenser.getReleaseURLs().get(newVersion) != null) {
            setUrlAnchor(I18n.tr("update.releaseIntro"), condenser.getReleaseURLs().get(newVersion),
                    "www.psdiagram.cz");
        } else if (newVersionsCount > 1 && condenser.getChanglelogURL() != null) {
            setUrlAnchor(I18n.tr("update.changelogIntro"), condenser.getChanglelogURL(), null);
        } else {
            jLabelIntro.setText(null);
            jButtonWebIntro.setText(null);
            jButtonWebIntro.setToolTipText(null);
        }
        jButtonWebIntro.requestFocus();
        if (newVersionsCount == 1 && condenser.getHeadlines() != null && condenser.getDescriptions() != null) {
            // display heading and description only if there is a single (not merged) update
            String headline = condenser.getHeadlines().get(newVersion);
            String description = condenser.getDescriptions().get(newVersion);
            if (headline == null && description != null) {
                jLabelHeading.setText(newVersion); // set default heading if description follows
            } else {
                jLabelHeading.setText(headline);
            }
            jLabelDescription.setText(description);
        } else {
            jLabelHeading.setText(null);
            jLabelDescription.setText(null);
        }
        jTextPaneNews.setText(updater.getChangesHTML());

        // jPanelChanges needs to be resized acording to its content (it wont resize automatically)
        jPanelChanges.revalidate();
        SwingUtilities.invokeLater(() -> jScrollPaneNews.getVerticalScrollBar().setValue(0));
    }

    private void setUrlAnchor(String text, String url, String urlText)
    {
        jLabelIntro.setText(text);
        if (urlText == null || urlText.isEmpty()) {
            urlText = url.replaceAll("^http\\:\\/\\/", "");
        }
        jButtonWebIntro.setText(
                "<html><font color=\"#000099\"><u>" + urlText + "</u></font></html>");
        jButtonWebIntro.setToolTipText(url);
        jButtonWebIntro.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                if (Desktop.isDesktopSupported()) {
                    try {
                        Desktop.getDesktop().browse(URI.create(url));
                    } catch (IOException ex) {
                        MyExceptionHandler.handle(ex);
                    }
                } else {
                    // TODO: error handling
                }
            }
        });
    }

    private void resetProgress()
    {
        jLabelSpeed.setText(" "); // don't fold layout
        jLabelSizes.setText(" "); // don't fold layout
        jProgressBar.setIndeterminate(false);
        jProgressBar.setValue(0);
        jProgressBar.setStringPainted(false);
        jProgressBar.setEnabled(true);
        jButtonDoIn.setText(I18n.tr("update.downloadAndInstall"));
        jLabelStatus.setText(null);
    }

    /**
     * Builds the window: the title, the versions, the download progress with the
     * "Download and install" button, and below it the scrollable news.
     * <p/>
     * The labels start with sample texts, which give the window its packed size; {@link #setInfo} and
     * {@link #resetProgress} replace them before the window shows.
     */
    private void buildWindow()
    {
        setTitle(I18n.tr("update.title"));
        setAlwaysOnTop(true);
        setMinimumSize(new Dimension(500, 500));
        setResizable(false);
        setType(Window.Type.UTILITY);

        JLabel jLabelTitle = new JLabel(I18n.tr("update.headline"), SwingConstants.CENTER);
        jLabelTitle.setFont(new Font("sansserif", Font.BOLD, 24));
        JLabel jLabelOldVersionTitle = new JLabel(I18n.tr("update.currentVersion"), SwingConstants.RIGHT);
        JLabel jLabelNewVersionTitle = new JLabel(I18n.tr("update.availableVersion"), SwingConstants.RIGHT);
        jLabelOldVersion.setFont(new Font("sansserif", Font.PLAIN, 11));

        jButtonDoIn.addActionListener(e -> downloadOrCancel());
        jProgressBar.setValue(20);
        jProgressBar.setStringPainted(true);
        jLabelSizes.setHorizontalAlignment(SwingConstants.RIGHT);
        jLabelSizes.setVerticalAlignment(SwingConstants.BOTTOM);

        jScrollPaneNews.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        jScrollPaneNews.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPaneNews.setViewportView(buildNewsBlock());

        JPanel jPanelMain = new JPanel();
        jPanelMain.setBorder(BorderFactory.createTitledBorder(""));
        GroupLayout mainLayout = new GroupLayout(jPanelMain);
        jPanelMain.setLayout(mainLayout);
        mainLayout.setHorizontalGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jScrollPaneNews, PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addGroup(mainLayout.createSequentialGroup()
                        .addGroup(mainLayout.createParallelGroup(Alignment.LEADING, false)
                                .addComponent(jLabelOldVersionTitle, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabelNewVersionTitle, DEFAULT_SIZE, 237, Short.MAX_VALUE))
                        .addPreferredGap(RELATED)
                        .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                                .addComponent(jLabelNewVersion, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabelOldVersion, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(mainLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                                .addComponent(jLabelTitle, DEFAULT_SIZE, 474, Short.MAX_VALUE)
                                .addGroup(mainLayout.createSequentialGroup()
                                        .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                                                .addGroup(mainLayout.createSequentialGroup()
                                                        .addComponent(jLabelStatus, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addPreferredGap(RELATED)
                                                        .addComponent(jButtonDoIn))
                                                .addComponent(jProgressBar, Alignment.TRAILING, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                                .addGroup(mainLayout.createSequentialGroup()
                                                        .addComponent(jLabelSpeed, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addPreferredGap(RELATED)
                                                        .addComponent(jLabelSizes, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)))
                                        .addContainerGap()))));
        mainLayout.setVerticalGroup(mainLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelTitle)
                .addGap(18)
                .addGroup(mainLayout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelOldVersionTitle)
                        .addComponent(jLabelOldVersion))
                .addPreferredGap(RELATED)
                .addGroup(mainLayout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelNewVersionTitle)
                        .addComponent(jLabelNewVersion))
                .addPreferredGap(RELATED)
                .addGroup(mainLayout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelSizes)
                        .addComponent(jLabelSpeed))
                .addGap(0)
                .addComponent(jProgressBar, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(RELATED)
                .addGroup(mainLayout.createParallelGroup(Alignment.LEADING)
                        .addComponent(jButtonDoIn)
                        .addComponent(jLabelStatus))
                .addPreferredGap(UNRELATED)
                .addComponent(jScrollPaneNews, DEFAULT_SIZE, 392, Short.MAX_VALUE)
                .addContainerGap());

        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(Alignment.LEADING)
                .addComponent(jPanelMain, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addGap(1)
                .addComponent(jPanelMain, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE));

        pack();
    }

    /**
     * The scrollable news: the link to the release page or changelog, the headline and description of a single new
     * version, and the list of changes in "More information".
     */
    private JPanel buildNewsBlock()
    {
        jLabelIntro.setToolTipText("");
        jButtonWebIntro.setAlignmentY(0.0F);
        jButtonWebIntro.setBorder(null);
        jButtonWebIntro.setBorderPainted(false);
        jButtonWebIntro.setContentAreaFilled(false);
        jButtonWebIntro.setCursor(new Cursor(Cursor.HAND_CURSOR));
        jButtonWebIntro.setHorizontalAlignment(SwingConstants.LEFT);
        jLabelHeading.setFont(new Font("sansserif", Font.PLAIN, 18));

        jTextPaneNews.setEditable(false);
        jTextPaneNews.setBorder(null);
        jTextPaneNews.setContentType("text/html");
        jTextPaneNews.setText("<html>\n<style type=\"text/css\">\nbody { background-color:D6D9DF; }\nh2 { font-size: 19;\nmargin: 0;\nmargin-left: 2; \nmargin-top: 5; \npadding: 0;  }\nul { margin-left: 30;\nmargin-bottom: 10; }\nli { margin-bottom: 2; }\n</style>\n<h2>Nové funkce</h2>\n<ul>\n<li>automatické aktualizace</li>\n<li>další položka</li>\n</ul>\n<h2>Vylepšení</h2>\n<lu>\n<li>dlouhá položka dlouhá položka dlouhá položka dlouhá položka dlouhá položka dlouhá položka dlouhá položka dlouhá položka dlouhá položka</li>\n<li>položka</li>\n</lu>\n</html>");
        jPanelChanges.setBorder(BorderFactory.createTitledBorder(I18n.tr("update.moreInformation")));
        GroupLayout changesLayout = new GroupLayout(jPanelChanges);
        jPanelChanges.setLayout(changesLayout);
        changesLayout.setHorizontalGroup(changesLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jTextPaneNews, PREFERRED_SIZE, 405, PREFERRED_SIZE)
                .addContainerGap(DEFAULT_SIZE, Short.MAX_VALUE));
        changesLayout.setVerticalGroup(changesLayout.createParallelGroup(Alignment.LEADING)
                .addComponent(jTextPaneNews, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE));

        JPanel jPanelNews = new JPanel();
        GroupLayout layout = new GroupLayout(jPanelNews);
        jPanelNews.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(Alignment.LEADING)
                        .addGroup(layout.createParallelGroup(Alignment.LEADING, false)
                                .addComponent(jLabelHeading, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabelDescription, PREFERRED_SIZE, 0, Short.MAX_VALUE)
                                .addComponent(jPanelChanges, DEFAULT_SIZE, DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabelIntro)
                                .addPreferredGap(RELATED)
                                .addComponent(jButtonWebIntro, PREFERRED_SIZE, 255, PREFERRED_SIZE)))
                .addContainerGap(158, Short.MAX_VALUE));
        layout.setVerticalGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(Alignment.BASELINE)
                        .addComponent(jLabelIntro)
                        .addComponent(jButtonWebIntro, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE))
                .addPreferredGap(RELATED)
                .addComponent(jLabelHeading)
                .addPreferredGap(RELATED)
                .addComponent(jLabelDescription, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addPreferredGap(UNRELATED)
                .addComponent(jPanelChanges, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE)
                .addContainerGap());
        return jPanelNews;
    }

    private void downloadOrCancel()
    {
        if (!GlobalFunctions.isWindows()) {
            // html content
            JEditorPane ep = new JEditorPane("text/html", I18n.tr("update.unsupportedOs",
                    "<a href=\"" + SettingsHolder.PSDIAGRAM_SERVER + "\">psdiagram.cz</a>"));
            // handle link events
            ep.addHyperlinkListener((HyperlinkEvent e) -> {
                if (e.getEventType().equals(HyperlinkEvent.EventType.ACTIVATED)) {
                    try {
                        try {
                            Desktop.getDesktop().browse(e.getURL().toURI());
                        } catch (URISyntaxException ex) {
                        }
                    } catch (IOException ex) {
                    }
                }
            });
            ep.setEditable(false);
            ep.setBackground(new Color(0, 0, 0, 0));
            // show
            MyJOptionPane.showMessageDialog(null, ep, I18n.tr("update.unsupportedOs.title"),
                    JOptionPane.WARNING_MESSAGE);
            
            return;
        }

        if (!downloadInProgress) {
            resetProgress();
            downloadInProgress = true;
            jButtonDoIn.setText(I18n.tr("update.cancel"));
            fileSize = null;
            updater.downloadAndInstallUdate(this, beforeExitListener);
            jProgressBar.setIndeterminate(true);
        } else {
            updater.cancelDownloadAndInstallUdate();
            jProgressBar.setEnabled(false);
            jButtonDoIn.setText(I18n.tr("update.downloadAndInstall"));
//            resetProgreess(); (the state is kept for the user to examine)
            downloadInProgress = false;
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt)
    {
        String propertyName = evt.getPropertyName();
        String message;

        if (downloadInProgress) {
            switch (propertyName) {
                case "status":
                    DownloadStatus status = (DownloadStatus) evt.getNewValue();
                    switch (status) {
                        case DOWNLOADING:
                            jProgressBar.setIndeterminate(false);
                            jProgressBar.setStringPainted(true);
                            break;
                        case VERIFYING_CHECKSUM:
                            jLabelSpeed.setText(" "); // don't fold layout
                            jProgressBar.setStringPainted(false);
                            jProgressBar.setValue(100);
                            jProgressBar.setIndeterminate(true);
                            break;
                        default:
                            break;
                    }
                    jLabelStatus.setText(status.text());
                    break;
                case "speed":
                    float speed = (int) evt.getNewValue();
                    DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance();
                    symbols.setGroupingSeparator(' ');
                    DecimalFormat df = new DecimalFormat("###,##0.#", symbols);
                    df.setRoundingMode(RoundingMode.HALF_UP);
                    jLabelSpeed.setText(df.format(speed / 1000) + " KB/s");
                    break;
                case "currentsize":
                    long currentSize = (long) evt.getNewValue();
                    jLabelSizes.setText(getProperFileSize(currentSize));
                    if (fileSize != null && !fileSize.equals("")) {
                        jLabelSizes.setText(jLabelSizes.getText() + " / " + fileSize);
                    }
                    break;
                case "progress":
                    jProgressBar.setValue((int) evt.getNewValue());
                    break;
                case "filesize":
                    fileSize = getProperFileSize((long) evt.getNewValue());
                    break;
                case "error":
                    message = (String) evt.getNewValue();
                    jLabelStatus.setText(message);
                    jProgressBar.setIndeterminate(false);
                    jProgressBar.setEnabled(false);
                    jButtonDoIn.setText(I18n.tr("update.retry"));
                    downloadInProgress = false;
                    break;
            }
        } else if (propertyName.equals("status") && evt.getNewValue() == DownloadStatus.CANCELLED) {
            jLabelStatus.setText(DownloadStatus.CANCELLED.text());
        }
    }

    private String getProperFileSize(long sizeInBytes)
    {
        if (sizeInBytes < 1000) {
            return sizeInBytes + "B";
        }
        int exp = (int) (Math.log(sizeInBytes) / Math.log(1000));
        DecimalFormat df = new DecimalFormat("0.#");
        df.setRoundingMode(RoundingMode.HALF_UP);

        return df.format(sizeInBytes / Math.pow(1000, exp)) + "KMGTPE".charAt(exp - 1) + "B";
    }

}
