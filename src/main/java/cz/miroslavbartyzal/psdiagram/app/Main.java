package cz.miroslavbartyzal.psdiagram.app;

import cz.miroslavbartyzal.psdiagram.app.global.JnaTempDir;
import cz.miroslavbartyzal.psdiagram.app.global.LaunchArgs;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.PrintStreamWithTimestamp;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import cz.miroslavbartyzal.psdiagram.app.global.UiScale;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import cz.miroslavbartyzal.psdiagram.app.gui.SwingTexts;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.FirstStartLanguageDialog;
import java.awt.Color;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;

/**
 * The main class holds the main method, which starts the main window of the
 * application.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class Main
{

    /**
     * Starts the main window of the application. It takes no
     * parameters.
     * <p>
     * @param args
     */
    public static void main(String[] args)
    {
        // must run before anything touches AWT/Java2D (SettingsHolder does), the scale can't change afterwards
        UiScale.apply();
        UiLanguage.init();

        // no exclusive file logging in development mode.. (the console is better there)
        if (!SettingsHolder.IS_DEVELOPMENT_BUILD) {
            initFileLogging();
        }
        System.out.println(UiScale.logLine());

        JnaTempDir.configure(); // before anything uses JNA (the file association in the settings window)

        initLookAndFeel();
        initLanguage();

        ToolTipManager.sharedInstance().setDismissDelay(12000); // tooltips stay visible for 12 seconds
        UIManager.put("info", Color.WHITE);

        MainWindow.main(LaunchArgs.resolve(args));
    }

    private static void initFileLogging()
    {
        setupGlobalExceptionHandling();

        Path logFile = Paths.get(System.getProperty("user.home"), ".psdiagram", "psdiagram.log");
        try {
            PrintStream outputFileStream = new PrintStreamWithTimestamp(Files.newOutputStream(logFile),
                    true, StandardCharsets.UTF_8.toString());
            System.setOut(outputFileStream);
            System.setErr(outputFileStream);
        } catch (IOException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    private static void setupGlobalExceptionHandling()
    {
        Thread.setDefaultUncaughtExceptionHandler(new MyExceptionHandler());
    }

    /**
     * Asks for the language on the first start on a Slovak system, then sets the texts of Swing's own dialogs.
     */
    private static void initLanguage()
    {
        if (UiLanguage.needsFirstStartChoice()) {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    Language choice = FirstStartLanguageDialog.ask();
                    UiLanguage.chooseAtFirstStart(choice);
                    SettingsHolder.settings.setLanguage(choice);
                });
            } catch (InterruptedException | InvocationTargetException ex) {
                MyExceptionHandler.handle(ex);
            }
        }
        System.out.println(UiLanguage.logLine());
        SwingTexts.apply(UiLanguage.current());
    }

    private static void initLookAndFeel()
    {
        /*
         * Set the Nimbus look and feel
         *
         * If Nimbus (introduced in Java SE 6) is not available, stay with the
         * default look and feel.
         * For details see
         * http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

}
