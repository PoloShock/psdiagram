package cz.miroslavbartyzal.psdiagram.app.gui.dialog;

import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage.Language;
import javax.swing.JOptionPane;

/**
 * On a Slovak system without a chosen language: asks once whether PS Diagram should be in Czech or English. The
 * question is in Slovak and English, so it needs no Czech; each button names its language in that language.
 */
public final class FirstStartLanguageDialog
{

    private FirstStartLanguageDialog()
    {
        throw new AssertionError();
    }

    /**
     * @return the chosen language; Czech when the dialog is closed without a choice
     */
    public static Language ask()
    {
        Language[] languages = Language.values();
        String[] options = new String[languages.length];
        for (int i = 0; i < languages.length; i++) {
            options[i] = languages[i].nativeName();
        }
        int choice = JOptionPane.showOptionDialog(null,
                "Vyberte jazyk aplikácie PS Diagram.\nChoose the language of PS Diagram.",
                "PS Diagram", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options,
                options[0]);
        return choice >= 0 ? languages[choice] : Language.CZECH;
    }

}
