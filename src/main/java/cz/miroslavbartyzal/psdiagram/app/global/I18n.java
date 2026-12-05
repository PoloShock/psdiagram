package cz.miroslavbartyzal.psdiagram.app.global;

import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import java.awt.event.KeyEvent;
import java.text.MessageFormat;
import java.util.EnumMap;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import javax.swing.AbstractButton;

/**
 * The texts of the user interface, from the bundles {@code i18n/messages.properties} (English) and
 * {@code i18n/messages_cs.properties} (Czech), in the language of {@link UiLanguage}.
 * <p>
 * Every text goes through {@link MessageFormat}, with or without arguments, so a literal apostrophe is written
 * {@code ''} everywhere and {@code {0}} marks an argument. In a text for a button or menu item, {@code &} marks the
 * mnemonic letter ({@link #apply}).
 */
public final class I18n
{

    private static final String BUNDLE = "i18n.messages";
    private static final Map<Language, ResourceBundle> BUNDLES = new EnumMap<>(Language.class);

    private I18n()
    {
        throw new AssertionError();
    }

    /**
     * @param key the key in the bundle
     * @param args the values of {@code {0}}, {@code {1}}, …
     * @return the text in the UI language; {@code ⟦key⟧} when the key is missing (also logged)
     */
    public static String tr(String key, Object... args)
    {
        return trIn(UiLanguage.current(), key, args);
    }

    /**
     * Like {@link #tr}, in the given language (e.g. the restart prompt in the newly chosen language).
     */
    public static String trIn(Language language, String key, Object... args)
    {
        String pattern;
        try {
            pattern = bundle(language).getString(key);
        } catch (MissingResourceException ex) {
            System.err.println("Missing UI text: " + key + " (" + language.code() + ")");
            return "⟦" + key + "⟧";
        }
        return new MessageFormat(pattern, language.locale()).format(args);
    }

    /**
     * Sets the text of a button or menu item, with the letter after {@code &} as its mnemonic.
     *
     * @param button the button or menu item
     * @param key the key in the bundle
     * @param args the values of {@code {0}}, {@code {1}}, …
     */
    public static void apply(AbstractButton button, String key, Object... args)
    {
        setTextWithMnemonic(button, tr(key, args));
    }

    /**
     * @param button the button or menu item
     * @param text the text, where {@code &} marks the mnemonic letter (none without {@code &})
     */
    public static void setTextWithMnemonic(AbstractButton button, String text)
    {
        int index = text.indexOf('&');
        if (index < 0 || index == text.length() - 1) {
            button.setText(text);
            return;
        }
        String plain = text.substring(0, index) + text.substring(index + 1);
        button.setText(plain);
        button.setMnemonic(KeyEvent.getExtendedKeyCodeForChar(plain.charAt(index))); // also for letters outside A-Z
        button.setDisplayedMnemonicIndex(index);
    }

    private static synchronized ResourceBundle bundle(Language language)
    {
        return BUNDLES.computeIfAbsent(language, l -> ResourceBundle.getBundle(BUNDLE, l.locale(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)));
    }

}
