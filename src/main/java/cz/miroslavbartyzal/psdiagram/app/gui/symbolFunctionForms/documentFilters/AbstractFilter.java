package cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.StringFunctions;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.MaxBalloonSizeCallback;
import cz.miroslavbartyzal.psdiagram.app.gui.balloonToolTip.PSDBalloonToolTip;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.BadSyntaxJTextFieldBorder;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.SquiggleHighlighter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.UnknownSyntaxJTextFieldBorder;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.ValidationListener;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.EnumRule;
import cz.miroslavbartyzal.psdiagram.app.parser.ParseError;
import cz.miroslavbartyzal.psdiagram.app.parser.ParseResult;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PsdParser;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PsdParserListener;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.AntlrPsdParser;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * <p>
 * This abstract class represents a generic filter of a text field for editing the
 * symbol function.</p>
 *
 * The filters are applied to prevent unwanted syntax errors on the
 * user's side. They should make the user's work more pleasant and more precise
 * when setting the symbol function.
 * <p>
 * The filters are implemented with a grammar.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public abstract class AbstractFilter extends DocumentFilter
{

    private static final int MAX_CHARS = 800;
    private final PSDBalloonToolTip balloonToolTip;
    private final JTextField parentJTextField;
    private final ValidationListener validationListener;
    private final Border validBorder;
    private final Border errorBorder;
    private final UnknownSyntaxJTextFieldBorder unknownSyntaxBorder;
    private Border currentBorder;
    private final List<Object> highlighterTags = new ArrayList<>();
    private final PsdParserListener syntaxErrorListener = new SyntaxErrorListener();
    private final PsdParser PARSER = new AntlrPsdParser();

    public AbstractFilter(JTextField parentJTextField, ValidationListener validationListener,
            MaxBalloonSizeCallback maxBalloonSizeCallback)
    {
        this.parentJTextField = parentJTextField;
        this.validationListener = validationListener;

        validBorder = parentJTextField.getBorder();
        currentBorder = validBorder;
        errorBorder = new BadSyntaxJTextFieldBorder((AbstractBorder) validBorder);
        unknownSyntaxBorder = new UnknownSyntaxJTextFieldBorder((AbstractBorder) validBorder);

        balloonToolTip = new PSDBalloonToolTip(parentJTextField, maxBalloonSizeCallback);
    }

    protected static boolean parseInput(String input, EnumRule rule)
    {
        if (input.matches("^\\s*$")) {
            return true;
        }

        return rule.parse(new AntlrPsdParser(), input);
    }

    public void parseInputAndUpdateGUI()
    {
        parseInputAndUpdateGUI(parentJTextField.getText());
    }

    protected void parseInputAndUpdateGUI(String input)
    {
        discardParseErrorInfos();

        boolean isEmpty = input.matches("^\\s*$");
        if (!isEmpty) {
            getRule().parseReportErrors(PARSER, input, syntaxErrorListener);
        } else {
            PARSER.stopParsing();
            syntaxErrorListener.onValidationComplete(true);
        }
    }

    private class SyntaxErrorListener implements PsdParserListener
    {

        @Override
        public void onValidationComplete(boolean isValid)
        {
            if (isValid) {
                refreshSyntaxInfo(isValid, false);
            } else {
                refreshSyntaxInfo(isValid, true);
            }
        }

        @Override
        public void onRecoveryFinished(ParseResult parseResult)
        {
            refreshSyntaxInfo(false, false);
            underlineParseErrors(parseResult);
            showParseErrorsAsBalloonInfo(parseResult);
        }

    }

    /**
     * If inserting the string wouldn't cause a syntax error, the string is inserted.
     * A double space (which doesn't pass the filter either) shouldn't prevent the insertion,
     * because all double spaces in the inserted text are replaced with one
     * space.
     * <p>
     * @param text
     */
    @Override
    public void insertString(DocumentFilter.FilterBypass fb, int offset, String text,
            AttributeSet attr)
    {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(fb.getDocument().getText(0, fb.getDocument().getLength()));
            sb.insert(offset, text);
            if (sb.length() > MAX_CHARS) {
                balloonToolTip.showTemporaryMessage(
                        I18n.tr("form.filter.maxLength"), 2000);
                return;
            }
            parseInputAndUpdateGUI(sb.toString());

            fb.insertString(offset, text, attr);
        } catch (BadLocationException ex) {
        }
    }

    /**
     * If deleting the string wouldn't cause a syntax error, the string is deleted.
     * A double space (which doesn't pass the filter either) shouldn't prevent the deletion,
     * because all double spaces are eliminated after the text is removed.
     * <p>
     * @param length
     * @param offset
     */
    @Override
    public void remove(FilterBypass fb, int offset, int length)
    {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(fb.getDocument().getText(0, fb.getDocument().getLength()));
            sb.delete(offset, offset + length);
            parseInputAndUpdateGUI(sb.toString());

            fb.remove(offset, length);
        } catch (BadLocationException ex) {
        }
    }

    /**
     * If replacing the string wouldn't cause a syntax error, the string is replaced.
     * A double space (which doesn't pass the filter either) shouldn't prevent the replacement,
     * because all double spaces are eliminated after the text is replaced.
     * <p>
     * @param attrs
     */
    @Override
    public void replace(DocumentFilter.FilterBypass fb, int offset, int length, String text,
            AttributeSet attrs)
    {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(fb.getDocument().getText(0, fb.getDocument().getLength()));
            sb.replace(offset, offset + length, text);
            if (sb.length() > MAX_CHARS) {
                balloonToolTip.showTemporaryMessage(
                        I18n.tr("form.filter.maxLength"), 2000);
                return;
            }
            parseInputAndUpdateGUI(sb.toString());

            fb.replace(offset, length, text, attrs);
        } catch (BadLocationException ex) {
        }
    }

    protected final void refreshSyntaxInfo(boolean isValid, boolean parsingInProgress)
    {
        if (isValid) {
            if (!parsingInProgress) {
                if (currentBorder != validBorder) {
                    parentJTextField.setBorder(validBorder);
                    currentBorder = validBorder;
                }
            } else {
                if (currentBorder != unknownSyntaxBorder || unknownSyntaxBorder.getDefaultBorder() != validBorder) {
                    unknownSyntaxBorder.setDefaultBorder((AbstractBorder) validBorder,
                            parentJTextField, true);
                    parentJTextField.setBorder(unknownSyntaxBorder);
                    currentBorder = unknownSyntaxBorder;
                } else {
                    unknownSyntaxBorder.initFadeIn();
                }
            }
        } else {
            if (!parsingInProgress) {
                if (currentBorder != errorBorder) {
                    parentJTextField.setBorder(errorBorder);
                    currentBorder = errorBorder;
                }
            } else if (currentBorder != unknownSyntaxBorder || unknownSyntaxBorder.getDefaultBorder() != errorBorder) {
                unknownSyntaxBorder.setDefaultBorder((AbstractBorder) errorBorder,
                        parentJTextField,
                        false);
                parentJTextField.setBorder(unknownSyntaxBorder);
                currentBorder = unknownSyntaxBorder;
            }
        }

        // the validity info has to be stored even when the filters aren't in use right now, because of undo/redo actions (what if the functions were turned off, someone did undo, turned them on and then redo?...)
        if (!parsingInProgress) {
            Boolean commandValidProperty = (Boolean) parentJTextField.getDocument().getProperty(
                    "commandValid");
            if (commandValidProperty == null || commandValidProperty != isValid) {
                parentJTextField.getDocument().putProperty("commandValid", isValid);
                validationListener.validationStateChanged();
            }
        }
    }

    private void underlineParseErrors(ParseResult parseResult)
    {
        if (!highlighterTags.isEmpty()) {
            for (Object highlighterTag : highlighterTags) {
                parentJTextField.getHighlighter().removeHighlight(highlighterTag);
            }
            highlighterTags.clear();
        }
        if (parseResult != null) {
            for (ParseError errorInfo : parseResult.getParseErrors()) {
                if (errorInfo.getStartIndex() >= 0 && errorInfo.getEndIndex() >= errorInfo.getStartIndex()) {
                    try {
                        SquiggleHighlighter squiggler = new SquiggleHighlighter(Color.RED,
                                errorInfo.getStartIndex(), errorInfo.getEndIndex());
                        highlighterTags.add(parentJTextField.getHighlighter().addHighlight(
                                squiggler.getP0(), squiggler.getP1(), squiggler));
                    } catch (BadLocationException ex) {
                        MyExceptionHandler.handle(ex);
                    }
                }
            }
        }

    }

    private void showParseErrorsAsBalloonInfo(ParseResult parseResult)
    {
        balloonToolTip.dismiss();
        if (parseResult == null || parseResult.isInputValid()) {
            balloonToolTip.wipeMessage();
            return;
        }

        List<String> messagesAndCommands = new ArrayList<>();
        for (Iterator<ParseError> it = parseResult.getParseErrors().iterator(); it.hasNext();) {
            ParseError errorInfo = it.next();
            String message = "<html>";
            if (errorInfo.getErrorMessage() == null || errorInfo.getErrorMessage().length() == 0) {
                message += I18n.tr("form.filter.syntaxError");
            } else {
                message += StringFunctions.escapeHTML(errorInfo.getErrorMessage())
                        //.replaceAll(" ", "&nbsp;") <- don't use &nbsp; because it disables multiline handling when string is too long to fit container
                        .replaceAll("\\n", "<br/>");
            }
            String command = parseResult.getInput();
            message += "<br/>&gt;&nbsp;&nbsp;";
            if (errorInfo.getStartIndex() >= 0 && errorInfo.getEndIndex() >= errorInfo.getStartIndex()) {
                message += StringFunctions.escapeHTML(
                        command.substring(0, errorInfo.getStartIndex()));
                message += "<span style=\"color: #ff0000;";
                if (errorInfo.getStartIndex() == errorInfo.getEndIndex()) {
                    message += " font-family: PSDSpecialSymbols; font-size: 18px;\">\u02F0"; // use the app's special font, so it squeezes better between the surrounding characters
                } else {
                    message += " font-weight: bold;\">" + StringFunctions.escapeHTML(command.substring(
                            errorInfo.getStartIndex(), errorInfo.getEndIndex()));
                }
                message += "</span>";
                message += StringFunctions.escapeHTML(command.substring(errorInfo.getEndIndex()));
            } else {
                message += StringFunctions.escapeHTML(command);
            }
            if (it.hasNext()) {
                message += "<br/><br/>"; // make some space between messages
            }
            message += "</html>";
            messagesAndCommands.add(message);
        }

        balloonToolTip.showMessages(messagesAndCommands, -1);
    }

    private void discardParseErrorInfos()
    {
        refreshSyntaxInfo(true, true);
        underlineParseErrors(null);
        balloonToolTip.wipeMessage();
    }

    abstract EnumRule getRule();

}
