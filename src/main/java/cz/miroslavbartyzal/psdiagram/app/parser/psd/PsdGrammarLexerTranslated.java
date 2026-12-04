package cz.miroslavbartyzal.psdiagram.app.parser.psd;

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
                s = "<konec řádku>";
                break;
            case '\n':
                s = "<nový řádek>";
                break;
            case '\t':
                s = "<tabulátor>";
                break;
            case '\r':
                s = "<\\r>";
                break;
        }
        return s;
    }

}
