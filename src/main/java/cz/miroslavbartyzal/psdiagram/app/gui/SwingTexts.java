package cz.miroslavbartyzal.psdiagram.app.gui;

import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import javax.swing.JComponent;
import javax.swing.UIManager;

/**
 * The texts of Swing's own dialogs (the buttons of JOptionPane, the whole JFileChooser) in the UI language.
 * <p>
 * Swing picks them by the locale of the component, so every component gets the UI locale (see {@link #apply});
 * otherwise a German
 * system would show German buttons in the English UI. The JDK has no Czech texts, so for Czech they come from
 * {@code i18n/swing_cs.properties}.
 */
public final class SwingTexts
{

    private static final String CZECH_TEXTS = "/i18n/swing_cs.properties";
    private static final String TEXT_AND_MNEMONIC = ".textAndMnemonic";
    private static final String TITLE_AND_MNEMONIC = ".titleAndMnemonic";

    private SwingTexts()
    {
        throw new AssertionError();
    }

    /**
     * Call it after the look and feel is set and before any window is built.
     *
     * @param language the UI language
     */
    public static void apply(Language language)
    {
        // Swing's base bundles are English and the JDK has no "_en" ones, so a lookup for English would fall back to
        // the system locale first (German buttons on a German system); the root locale gets the base bundles
        Locale locale = language == Language.ENGLISH ? Locale.ROOT : language.locale();
        JComponent.setDefaultLocale(locale);
        UIManager.getDefaults().setDefaultLocale(locale);
        UIManager.getLookAndFeelDefaults().setDefaultLocale(locale);
        if (language == Language.CZECH) {
            putAll(load(CZECH_TEXTS));
        }
    }

    private static Properties load(String resource)
    {
        Properties texts = new Properties();
        try (InputStream in = SwingTexts.class.getResourceAsStream(resource);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            texts.load(reader);
        } catch (IOException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
        }
        return texts;
    }

    /**
     * Puts the texts into the UI defaults, expanding the keys the way the JDK expands its own resource bundles.
     */
    private static void putAll(Properties texts)
    {
        for (String key : texts.stringPropertyNames()) {
            String value = texts.getProperty(key);
            if (key.endsWith(TEXT_AND_MNEMONIC)) {
                putTextAndMnemonic(key.substring(0, key.length() - TEXT_AND_MNEMONIC.length()), "Text", value);
            } else if (key.endsWith(TITLE_AND_MNEMONIC)) {
                putTextAndMnemonic(key.substring(0, key.length() - TITLE_AND_MNEMONIC.length()), "Title", value);
            } else {
                UIManager.put(key, value);
            }
        }
    }

    /**
     * @param base e.g. {@code OptionPane.yesButton}
     * @param suffix {@code Text} or {@code Title}
     * @param value the text, where {@code &} marks the mnemonic letter
     */
    private static void putTextAndMnemonic(String base, String suffix, String value)
    {
        int index = value.indexOf('&');
        if (index < 0 || index == value.length() - 1) {
            UIManager.put(base + suffix, value);
            return;
        }
        String text = value.substring(0, index) + value.substring(index + 1);
        UIManager.put(base + suffix, text);
        UIManager.put(base + "Mnemonic", Integer.toString(KeyEvent.getExtendedKeyCodeForChar(text.charAt(index))));
        UIManager.put(base + "DisplayedMnemonicIndex", Integer.toString(index));
    }

}
