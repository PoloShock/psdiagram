package cz.miroslavbartyzal.psdiagram.app.parser.psd;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.Token;

/**
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class PsdGrammarLexerTranslated extends PSDGrammarLexer
{

    public PsdGrammarLexerTranslated(CharStream input)
    {
        super(input);
    }

    @Override
    public String getErrorDisplay(int c)
    {
        String s = String.valueOf((char) c);
        switch (c) {
            case Token.EOF:
                s = I18n.tr("psd.token.endOfLine");
                break;
            case '\n':
                s = I18n.tr("psd.token.newLine");
                break;
            case '\t':
                s = I18n.tr("psd.token.tab");
                break;
            case '\r':
                s = "<\\r>";
                break;
        }
        return s;
    }

}
