package cz.miroslavbartyzal.psdiagram.app.debug.function;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Decision;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.For;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Goto;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.IO;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopStart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Switch;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.RegexFunctions;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.EnhancedJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.AbstractSymbolFunctionForm;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.AntlrPsdParser;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PSDGrammarParser;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.EcmaError;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.ScriptableObject;

/**
 * <p>
 * This class is a kind of "black box", or "cradle", in which all the
 * symbol functions are executed. It uses Javascript for this
 * (Rhino), which is part of the Java JDK.</p>
 * <p>
 * <p>
 * The symbol function is executed, and then all the variables are
 * checked for modifications and for variables that have just been
 * created.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class ElementFunctionBed
{

    private static final AntlrPsdParser parser = new AntlrPsdParser();

    private static final String scriptStart = ""
            + "var updateVariables = \"{"
            + "var _locals = (function(){}).__parent__;"
            + "for (var _i in _locals) {"
            + "if (/_locals/(_i) || /_i/(_i) || _i.equals('arguments') || _i.equals('_variables_') || _i.equals('_updatedVars_') || _i.equals('_extraRet_') || myUneval(_locals[_i])=== 'undefined'"
            + "|| (_variables_.containsKey(_i) && _variables_.get(_i).equals(myUneval(_locals[_i])))) continue;"
            + "_updatedVars_.put(_i, myUneval(_locals[_i]));"
            + "}"
            + "}\";"
            + "function script(_variables_, _updatedVars_, _extraRet_) {" // the JS function uses only global variables (without 'var') for side calculations, because local variables go to the output (with 'var')
            + "entries = _variables_.entrySet().toArray();"
            + "for (entry in entries) {"
            + "eval(\"var \" + entries[entry].getKey() + \" = \" + entries[entry].getValue() + \";\");"
            + "}";
    private static final String scriptEnd = ""
            + "eval(updateVariables);"
            + "}"
            + "function myUneval(s, parents) {"
            + "if (s instanceof Array) {" // uneval writes a null item as an empty one, so the items are written here
            + "  parents = parents || [];"
            + "  if (parents.indexOf(s) >= 0) return '[]';" // the array contains itself
            + "  parents.push(s);"
            + "  var items = '';"
            + "  for (var i = 0; i < s.length; i++) {"
            + "    items += (i > 0 ? ', ' : '') + (s[i] === undefined ? '' : myUneval(s[i], parents));"
            + "  }"
            + "  parents.pop();"
            + "  return '[' + items + (s.length > 0 && s[s.length - 1] === undefined ? ', ' : '') + ']';" // an empty last item needs its own comma
            + "}"
            // solution found on http://stackoverflow.com/questions/7885096/how-do-i-decode-a-string-with-escaped-unicode
            + "return uneval(s).replace(/\\\\(?:\\\\|u([\\da-f]{4})|x([\\da-f]{2}))/gi, function (match, u, x) {" // an escaped backslash is matched too, so that the "\\u" of "C:\\users" isn't taken for a character code
            + "  return (u || x) ? String.fromCharCode(parseInt(u || x, 16)) : match;"
            + "});"
            + "}";

// ***disabled because of the antivirus***
//    /**
//     * Executes any Javascript.
//     *
//     * @param script the script to execute
//     * @return the result of the last operation executed in the script
//     */
//    public static Object executeCustomJavaScript(String script) {
//        try {
//            return getJavaScriptEngine().eval(script);
//
//            //System.out.println(JSENGINE.getFactory().getEngineVersion());
//        } catch (ScriptException ex) {
//            MyExceptionHandler.handle(ex);
//            return null;
//        }
//    }
    private static HashMap<String, String> extractAdditionalInfoFromVariables(HashMap<String, String> variables)
    {
        HashMap<String, String> additionalInfos = new HashMap<>();
        for (String varName : variables.keySet()) {
            String varValue = variables.get(varName);
            if (varValue.matches("^\\d+\\|.*$")) {
                int idx = varValue.indexOf('|');
                additionalInfos.put(varName, varValue.substring(0, idx));
                variables.put(varName, varValue.substring(idx + 1));
            }
        }
        return additionalInfos;
    }

    /**
     * Processes the symbol function and returns the FunctionResult instance
     * that represents its result.
     *
     * @param actualElement the element whose symbol's function should be
     * processed
     * @param variables the currently valid variables that the symbol function
     * can use
     * @param running true during Play and Fast forward (the dialogs then offer "Stop"), false during a single step
     * @return the FunctionResult instance that represents the result of
     * processing the symbol function
     */
    public static FunctionResult getResult(LayoutElement actualElement,
            HashMap<String, String> variables, boolean running)
    {
        try {
            return processSymbol(actualElement, variables, running);
        } catch (RuntimeException ex) {
            MyExceptionHandler.handle(ex);
            MyJOptionPane.showMessageDialog(null, getErrorMessage(ex, actualElement.getSymbol().getCommands()),
                    I18n.tr("debug.functionInvalid.title"), JOptionPane.ERROR_MESSAGE);
            FunctionResult result = new FunctionResult();
            result.notExecuted = true;
            result.haltDebug = true;
            return result;
        }
    }

    /**
     * Returns the message that tells the user why the symbol function can't be evaluated.
     *
     * @param ex the exception thrown by the evaluation
     * @param commands the commands of the symbol, can be null
     */
    static String getErrorMessage(RuntimeException ex, Map<String, String> commands)
    {
        if (ex instanceof EcmaError && ((EcmaError) ex).getName().equals("ReferenceError")) {
            // Rhino gives the name only in the text of the error, in quotes in all its languages
            Matcher matcher = Pattern.compile("\"([^\"]+)\"").matcher(((EcmaError) ex).getErrorMessage());
            if (matcher.find() && !isCalled(matcher.group(1), commands)) {
                return I18n.tr("debug.variableWithoutValue.message", matcher.group(1));
            }
        }
        return I18n.tr("debug.evaluationFailed.message");
    }

    /**
     * Finds out whether the commands use the name as a function, e.g. foo(1).
     */
    private static boolean isCalled(String name, Map<String, String> commands)
    {
        if (commands == null) {
            return false;
        }
        Pattern call = Pattern.compile("(?<![\\w$.])" + Pattern.quote(name) + "\\s*\\(");
        return commands.values().stream().anyMatch(command -> command != null && call.matcher(command).find());
    }

    private static FunctionResult processSymbol(LayoutElement actualElement,
            HashMap<String, String> variables, boolean running)
    {
        FunctionResult result = new FunctionResult();
        HashMap<String, String> additionalInfos = extractAdditionalInfoFromVariables(variables);

        if (!EnumSymbol.getEnumSymbol(actualElement.getSymbol().getClass()).areAllCommandsPresent(
                actualElement)) {
            MyJOptionPane.showMessageDialog(null, I18n.tr("debug.functionMissing.message"),
                    I18n.tr("debug.functionMissing.title"), JOptionPane.ERROR_MESSAGE);
            return result;
        } else if (!actualElement.getSymbol().areCommandsValid()) {
            MyJOptionPane.showMessageDialog(null, I18n.tr("debug.functionInvalid.message"),
                    I18n.tr("debug.functionInvalid.title"), JOptionPane.ERROR_MESSAGE);
            return result;
        }

        LayoutSegment actualSegment = actualElement.getParentSegment();
        Symbol symbol = actualElement.getSymbol();
        if (symbol instanceof StartEnd && (actualSegment.getParentElement() != null
                || actualSegment.indexOfElement(actualElement) > 1 || (actualSegment.indexOfElement(
                actualElement) == 1 && !(actualSegment.getElement(0).getSymbol() instanceof Comment)))) { // > 1 because the 0th can be a comment
            return result;
        }

        if ((symbol instanceof Goto || symbol instanceof GotoLabel)
                && (symbol.getValue() == null || symbol.getValue().matches("\\s*"))) {
            MyJOptionPane.showMessageDialog(null, I18n.tr("debug.gotoTextMissing.message"),
                    I18n.tr("debug.gotoTextMissing.title"), JOptionPane.ERROR_MESSAGE);
            return result;
        }

        HashMap<String, String> commandsOriginal = null;
        HashMap<String, String> commandsProcessed = null;
        if (symbol.getCommands() != null) {
            commandsOriginal = new HashMap<>(symbol.getCommands());
            setRandoms(commandsOriginal);
            commandsProcessed = new HashMap<>(commandsOriginal);
            translateToJavaScript(commandsProcessed);
        }

        int innerSegment = -1;

        if (symbol instanceof Switch) {
            innerSegment = caseSetProgAndUpVars(result, commandsProcessed, variables);
        } else if (symbol instanceof Decision) {
            innerSegment = decisionSetProgAndUpVars(result, commandsProcessed, commandsOriginal, variables);
        } else if (symbol instanceof For) {
            innerSegment = forSetProgAndUpVars(result, commandsProcessed, variables, additionalInfos);
        } else if (symbol instanceof IO) {
            innerSegment = ioSetProgAndUpVars(result, commandsProcessed, variables, running);
            if (result.notExecuted) {
                return result;
            }
        } else if (symbol instanceof cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Process) {
            innerSegment = processSetProgAndUpVars(result, commandsProcessed, commandsOriginal, variables);
        } else if (symbol instanceof LoopEnd) {
            innerSegment = 1;
            LayoutElement pairElement = null;
            for (int i = actualSegment.indexOfElement(actualElement) - 1; i >= 0; i--) {
                pairElement = actualSegment.getElement(i);
                if (pairElement.getSymbol() instanceof LoopStart) {
                    if (!pairElement.getSymbol().isOverHang()) {
                        innerSegment = decisionSetProgAndUpVars(result, commandsProcessed, commandsOriginal, variables);
                        if (innerSegment == 0) {
                            actualElement = pairElement;
                            innerSegment = -1;
                        }
                    }
                    break;
                }
            }
            if (innerSegment == 1) { // go to the top of the loop the usual way
                result.nextElement = pairElement;
                result.paths = new Path2D[]{actualElement.getPathToNextSymbol()};
                return result;
            }
        } else if (symbol instanceof LoopStart) {
            if (symbol.isOverHang()) {
                innerSegment = decisionSetProgAndUpVars(result, commandsProcessed, commandsOriginal, variables);
                if (innerSegment == 0) {
                    innerSegment = -1;
                }
            } else {
                innerSegment = 1;
            }
        } else if (symbol instanceof Goto) {
            if (commandsProcessed.get("mode").equals("break") || commandsProcessed.get("mode").equals(
                    "continue")) {
                // find the parent element of the loop
                LayoutElement parentLoop = actualElement;
                do {
                    parentLoop = parentLoop.getParentSegment().getParentElement();
                    if (parentLoop == null) {
                        MyJOptionPane.showMessageDialog(null,
                                I18n.tr("debug.loopNotFound.message", commandsProcessed.get("mode")),
                                I18n.tr("debug.loopNotFound.title"), JOptionPane.ERROR_MESSAGE);
                        return result;
                    }
                } while (!(parentLoop.getSymbol() instanceof For) && !(parentLoop.getSymbol() instanceof LoopStart));

                if (commandsProcessed.get("mode").equals("continue")) {
                    if (!parentLoop.getSymbol().isOverHang()) {
                        do {
                            parentLoop = parentLoop.getParentSegment().getElement(
                                    parentLoop.getParentSegment().indexOfElement(parentLoop) + 1);
                        } while (!(parentLoop.getSymbol() instanceof LoopEnd));
                    }
                    result.nextElement = parentLoop;
                    return result;
                } else {
                    innerSegment = -1;
                    actualElement = parentLoop;
                    actualSegment = actualElement.getParentSegment();
                }
            } else {
                // Goto
                // find the root segment
                while (actualSegment.getParentElement() != null) {
                    actualSegment = actualSegment.getParentElement().getParentSegment();
                }

                ArrayList<LayoutSegment> segments = new ArrayList<>();
                segments.add(actualSegment);
                LayoutElement myGotoLabel = null;
                while (!segments.isEmpty()) {
                    LayoutSegment segment = segments.remove(0);
                    for (LayoutElement element : segment) {
                        if (element.getInnerSegmentsCount() > 0) {
                            for (LayoutSegment sgmnt : element.getInnerSegments()) {
                                if (sgmnt != null) {
                                    segments.add(sgmnt);
                                }
                            }
                        } else if (element.getSymbol() instanceof GotoLabel && element.getSymbol().getValue().equals(
                                actualElement.getSymbol().getValue())) {
                            if (myGotoLabel != null) {
                                MyJOptionPane.showMessageDialog(null, I18n.tr("debug.gotoAmbiguous.message"),
                                        I18n.tr("debug.gotoAmbiguous.title"), JOptionPane.ERROR_MESSAGE);
                                return result;
                            }
                            myGotoLabel = element;
//                            actualSegment = segment;
                        }
                    }
                }
                if (myGotoLabel == null) {
                    MyJOptionPane.showMessageDialog(null, I18n.tr("debug.gotoLabelMissing.message"),
                            I18n.tr("debug.gotoLabelMissing.title"), JOptionPane.ERROR_MESSAGE);
                    return result;
                }
                result.nextElement = myGotoLabel;
                //result.updateSegment = actualSegment;
                return result;
            }
        }

        ArrayList<Path2D> paths = new ArrayList<>();
        if (innerSegment > -1) {
            actualSegment = actualElement.getInnerSegment(innerSegment);
            if (actualSegment.getDescriptionLayout() != null) {
                result.segmentDesc = actualSegment.getDescriptionLayout();
            }
            if (!actualSegment.getPathToThisSegment().getPathIterator(null).isDone()) {
                paths.add(actualSegment.getPathToThisSegment());
            }
        }

        setNextElSegAndPaths(result, paths, actualElement, actualSegment,
                actualSegment.indexOfElement(actualElement));

        return result;
    }

    /**
     * Runs the script with the given variables.
     *
     * @param variables the variables the script can use
     * @param symbolScript the script to run
     * @param extraReturn the array the script can write further results into, can be null
     * @param silently true - an error of the script is ignored<br />false - it is thrown as a RuntimeException
     * @return the variables that the script added or changed
     */
    static HashMap<String, String> doSymbolScript(HashMap<String, String> variables,
            String symbolScript, String[] extraReturn, boolean silently)
    {
        HashMap<String, String> updatedVariables = new HashMap<>();
        Context context = Context.enter();
        try {
            ScriptableObject scope = context.initSafeStandardObjects();
            context.evaluateString(scope, scriptStart + symbolScript + scriptEnd, "symbol-script", 1, null);
            Function fct = (Function) scope.get("script", scope);
            fct.call(context, scope, scope, new Object[]{variables, updatedVariables, extraReturn});
        } catch (RuntimeException ex) {
            if (!silently) {
                throw ex;
            }
        } finally {
            Context.exit();
        }
        /*
         * for (String key: updatedVariables.keySet()) {
         * System.out.println(key + " = " + updatedVariables.get(key));
         * }
         */
        return updatedVariables;
    }

    private static void setNextElSegAndPaths(FunctionResult result, ArrayList<Path2D> paths,
            LayoutElement actualElement, LayoutSegment actualSegment, int actualElIndex)
    {
        if (!paths.isEmpty() && actualElIndex > -1 && actualElement.getSymbol() instanceof For) { // if the pass came to the for from a nested one
            // For has to be returned to directly, not to the next one
            result.nextElement = actualElement;
            result.paths = paths.toArray(new Path2D[0]);
            //result.updateSegment = actualSegment;
            return;
        }
        for (int i = actualElIndex + 1; i < actualSegment.size(); i++) {
            LayoutElement element = actualSegment.getElement(i);
            if (!(element.getSymbol() instanceof Comment) && (!paths.isEmpty() || !(actualElement.getSymbol() instanceof LoopStart) || !(element.getSymbol() instanceof LoopEnd))) {
                result.nextElement = element;
                if (actualElIndex > -1 && !(element.getSymbol() instanceof LoopEnd)) {
                    paths.add(actualElement.getPathToNextSymbol());
                }
                result.paths = paths.toArray(new Path2D[0]);
                //if (paths.size() > 1 || actualElIndex == -1) { // if there is only one path, the pass is still in the same segment.. unless it is at the start of an inner segment
                //result.updateSegment = actualSegment;
                //}
                return;
            }
        }
        // now the end of the segment is reached, so go one level up...
        paths.add(actualSegment.getPathFromThisSegment());
        actualElement = actualSegment.getParentElement();
        actualSegment = actualElement.getParentSegment();
        actualElIndex = actualSegment.indexOfElement(actualElement);
        setNextElSegAndPaths(result, paths, actualElement, actualSegment, actualElIndex);
    }

    /**
     * To show the resulting random number correctly in the text above the symbol, the Math.random() command and its
     * variants have to be replaced with the resulting values right now. Otherwise the text above the symbol would show
     * a different random number than the one actually used, because the function generating the text above the symbol
     * runs separately from the real variable values that are remembered.
     * <p>
     * @param commands
     */
    private static void setRandoms(HashMap<String, String> commands)
    {
        for (String key : commands.keySet()) {
            if (commands.get(key).matches(".*Math.random\\(.*")) { // if random is present
                String command = commands.get(key);
                String[] commandSplit = RegexFunctions.splitString(command,
                        "\"([^\"\\\\]|\\\\.)*\"?"); // if quotes are present, they have to be removed first - random may also be only inside them

                for (int i = 0; i < commandSplit.length; i += 2) {
                    while (commandSplit[i].matches(".*Math.random\\([^\\)]*\\).*")) {
                        commandSplit[i] = commandSplit[i].replaceFirst(
                                "Math.random\\([^\\)]*\\)", String.valueOf(Math.random()));
                    }
                }
                command = "";
                for (String commandPart : commandSplit) {
                    command += commandPart;
                }
                commands.put(key, command);
            }
        }
    }

    private static void translateToJavaScript(HashMap<String, String> commands)
    {
        for (String key : commands.keySet()) {
            String value = parser.translatePSDToJavaScript(commands.get(key), PSDGrammarParser::solo_Expression);
            commands.put(key, value);
        }
    }

    //*************************************************************************
    //*******************SYMBOLS PROGRESS AND UPDATEVARS SET*******************
    //*************************************************************************
    /**
     * @param originalCommand has to be in form before translation into JS (ex. no '==' but '=')
     */
    private static String getCompiledProgressDesc(HashMap<String, String> variables, String originalCommand)
    {
//        String functionRegex = "([a-zA-Z\\_\\$][a-zA-Z0-9\\_\\$]*\\.)*[a-zA-Z\\_\\$][a-zA-Z0-9\\_\\$]*\\([^\\(\\)]*\\)";

        // even indexes are commands, odd ones are quotes
        String[] commandsWithoutQ = RegexFunctions.splitString(originalCommand, "\"([^\"\\\\]|\\\\.)*\"?");
        for (int i = 0; i < commandsWithoutQ.length; i += 2) {
//            Matcher matcher = Pattern.compile(functionRegex).matcher(commandsWithoutQ[i]);
//            while (matcher.find()) { // if the command contains function calls (x.x(x)), they have to be processed first
//                String[] extraRet = new String[1];
//                doSymbolScript(variables, "_extraRet_[0] = " + matcher.group() + ";", extraRet, true);
//                commandsWithoutQ[i] = commandsWithoutQ[i].replaceFirst(functionRegex, extraRet[0]);
//                matcher = Pattern.compile(functionRegex).matcher(commandsWithoutQ[i]); // handle nested functions too
//            }
            String[] methodsSplit = RegexFunctions.splitByMethods(commandsWithoutQ[i]);
            commandsWithoutQ[i] = "";
            for (int j = 0; j < methodsSplit.length; j++) {
                if (j % 2 == 1) {
                    String[] extraRet = new String[1];
                    doSymbolScript(variables,
                            "_extraRet_[0] = myUneval(" + methodsSplit[j] + ");",
                            extraRet, true);
                    methodsSplit[j] = extraRet[0];
                }
                commandsWithoutQ[i] += methodsSplit[j];
            }
        }
        originalCommand = "";
        for (String commandPart : commandsWithoutQ) {
            originalCommand += commandPart;
        }

        // even indexes are variables
        String[] commandSplit = RegexFunctions.splitStringIgnoreQuotesInsides(originalCommand,
                "[^a-zA-Z0-9\\_\\.]+|[a-zA-Z\\_\\$][\\w\\$]*\\[");
        for (int i = 0; i < commandSplit.length; i++) {
            if (i % 2 == 1) {
                commandSplit[i] = AbstractSymbolFunctionForm.convertToPSDDisplayCommands(
                        commandSplit[i]);
            } else if (!commandSplit[i].equals("") && !commandSplit[i].matches("^\\s+$")) {
                // replace the variable with its value
                String[] extraRet = new String[1];
                //doSymbolScript(variables, "_extraRet_[0] = " + commandSplit[i] + ";", extraRet);
                //doSymbolScript(variables, "_extraRet_[0] = " + commandSplit[i] + ".toSource();", extraRet);
                doSymbolScript(variables,
                        "_extraRet_[0] = myUneval(" + commandSplit[i] + ");", extraRet, true);

                if (extraRet[0] != null) {
                    commandSplit[i] = extraRet[0];
                }
            }
        }
        originalCommand = "";
        for (String commandPart : commandSplit) {
            originalCommand += commandPart;
        }

        return originalCommand;
    }

    private static int caseSetProgAndUpVars(FunctionResult result, HashMap<String, String> commands,
            HashMap<String, String> variables)
    {
        String[] extraRet = new String[]{"-1", ""};
        String script = ""
                + "_extraRet_[1] = myUneval(" + commands.get("conditionVar") + ");"
                + "switch (" + commands.get("conditionVar") + ") {";
        for (String key : commands.keySet()) {
            if (!key.equals("conditionVar")) {
                for (String cs : commands.get(key).split("\\,\\s*")) {
                    script += "case " + cs + ":";
                }
                script += "_extraRet_[0] = " + key + ";";
                script += "break;";
            }
        }
        script += ""
                + "default:"
                + "_extraRet_[0] = 0;"
                + "break;"
                + "}";

        // unfortunately switch doesn't treat new Number(1) and 1, or new String("ahoj") and "ahoj", as equal
        // every "key" value would have to go through the script's toSource() method - it is better to replace the switch with if else..
        /*
         * String script = ""
         * + "_extraRet_[0] = " + commands.get("conditionVar") + ";"
         * + "if (false){}";
         * for (String key: commands.keySet()) {
         * if (!key.equals("conditionVar")) {
         * String[] splitted = commands.get(key).split("\\,\\s*");
         * script += "else if (" + commands.get("conditionVar") + " == " +
         * splitted[0];
         * for (int i = 1; i < splitted.length; i++) {
         * script += " || " + commands.get("conditionVar") + " == " +
         * splitted[i];
         * }
         * script += ") {"
         * + "_extraRet_[1] = " + key + ";"
         * + "}";
         * }
         * }
         * script += "else {"
         * + "_extraRet_[1] = 0;"
         * + "}";
         */
        result.updatedVariables = doSymbolScript(variables, script, extraRet, false);
        result.progressDesc = extraRet[1];
        return Integer.parseInt(extraRet[0]);
    }

    private static int decisionSetProgAndUpVars(FunctionResult result,
            HashMap<String, String> commands, HashMap<String, String> originalCommands,
            HashMap<String, String> variables)
    {
        String[] extraRet = new String[]{"-1"};
        String script = ""
                + "if (" + commands.get("condition") + ") {"
                + "_extraRet_[0] = 1;"
                + "} else {"
                + "_extraRet_[0] = 0;"
                + "}";

        result.updatedVariables = doSymbolScript(variables, script, extraRet, false);
        result.progressDesc = getCompiledProgressDesc(variables, originalCommands.get("condition"));
        return Integer.parseInt(extraRet[0]);
    }

    private static int forSetProgAndUpVars(FunctionResult result, HashMap<String, String> commands,
            HashMap<String, String> variables, HashMap<String, String> additionalInfos)
    {
        String varName = commands.get("var");
        String arrayName = commands.get("array");

        String[] extraRet = new String[]{null, "-1"};
        String script = "if ((" + commands.get("inc") + " > 0 && " + varName + " > " + commands.get(
                "to") + ") || (" + commands.get("inc") + " < 0 && " + varName + " < " + commands.get(
                "to") + ")) {";
        if (variables.containsKey(varName)) {
            // the initialization already happened
            if (commands.containsKey("array")) {
                script = ""
                        + "idx = " + additionalInfos.get(varName) + " + 1;"
                        + "if (idx < " + arrayName + ".length) {"
                        + "var " + varName + " = " + arrayName + "[idx];"
                        + "_extraRet_[0] = myUneval(" + varName + ");"
                        + "_extraRet_[1] = 1;"
                        + "} else {"
                        + "_extraRet_[1] = -1;"
                        + "}";
            } else {
                script = ""
                        + "var " + varName + " = " + varName + " + " + commands.get(
                                "inc") + ";"
                        + script
                        + "_extraRet_[1] = -1;"
                        + "} else {"
                        + "_extraRet_[1] = 1;"
                        + "}"
                        + "_extraRet_[0] = myUneval(" + varName + ");";
            }
        } else {
            // initialization needed
            if (variables.containsKey("0" + varName)) {
                /*
                 * agreed signal for initializing the loop (the loop variable is kept rather than deleted, because
                 * someone may use it to initialize something)
                 */
                variables.put(varName, variables.remove("0" + varName));
            }

            if (commands.containsKey("array")) {
                additionalInfos.put(varName, "-1");
                script = ""
                        + "if (" + arrayName + ".length > 0) {"
                        + "var " + varName + " = " + arrayName + "[0];"
                        + "_extraRet_[0] = myUneval(" + varName + ");"
                        + "_extraRet_[1] = 1;"
                        + "} else {"
                        + "_extraRet_[1] = -1;"
                        + "}";
            } else {
                script = ""
                        + "var " + varName + " = " + commands.get("from") + ";"
                        + script
                        + "_extraRet_[1] = -1;"
                        + "} else {"
                        + "_extraRet_[1] = 1;"
                        + "}"
                        + "_extraRet_[0] = myUneval(" + varName + ");";
            }
        }

        result.updatedVariables = doSymbolScript(variables, script, extraRet, false);

        if (!commands.containsKey("array") || !extraRet[1].equals("-1")) {
            // on initialization, the initialization variable has to be pointed out (highlighted in the variable list)
            addVarToResultIfNotPresent(varName.split("\\[.*")[0], variables, result.updatedVariables);
        }
        if (commands.containsKey("array") && result.updatedVariables.containsKey(varName)) {
            // in case of for-each loop, prepend the current index
            int idx = Integer.valueOf(additionalInfos.get(varName)) + 1;
            result.updatedVariables.put(varName, idx + "|" + result.updatedVariables.get(varName));
        }

        if (extraRet[0] != null) {
            result.progressDesc = varName + " ← " + extraRet[0];
        }
        return Integer.parseInt(extraRet[1]);
    }

    private static int ioSetProgAndUpVars(FunctionResult result, HashMap<String, String> commands,
            HashMap<String, String> variables, boolean running)
    {
        String ok = I18n.tr("common.ok");
        String[] buttons = running ? new String[]{ok, I18n.tr("debug.button.stop")} : new String[]{ok};
        String script;
        if (commands.containsKey("var")) { // input
            String var = "";
            String[] splitBrackets = RegexFunctions.varBracketsInsides(commands.get("var"));
            for (int i = 0; i < splitBrackets.length; i++) {
                if (i % 2 == 0) {
                    var += splitBrackets[i];
                } else {
                    String[] extraRet = new String[1];
                    doSymbolScript(variables,
                            "_extraRet_[0] = myUneval(" + splitBrackets[i] + ");",
                            extraRet, true);
                    var += extraRet[0];
                }
            }

            String input = EnhancedJOptionPane.showInputDialog(null, I18n.tr("debug.input.message", var),
                    I18n.tr("debug.input.title"), JOptionPane.QUESTION_MESSAGE, buttons, ok);
            if (input == null) {
                result.notExecuted = true;
                result.haltDebug = true;
                return -1;
            }

            String[] storedValue = new String[1];
            script = getInputScript(commands.get("var"), input);
            result.updatedVariables = doSymbolScript(variables, script, storedValue, false);
            addVarToResultIfNotPresent(commands.get("var").split("\\[.*")[0], variables,
                    result.updatedVariables);
            result.progressDesc = var + " ← " + storedValue[0];
        } else { // output
            String[] extraRet = new String[1];
            script = "_extraRet_[0] = myUneval(" + commands.get("value") + ");";
            result.updatedVariables = doSymbolScript(variables, script, extraRet, false);

            int dialogResult = MyJOptionPane.showOptionDialog(null, getOutputText(extraRet[0]), I18n.tr("debug.output.title"),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.INFORMATION_MESSAGE, null, buttons, ok);
            if (dialogResult != JOptionPane.OK_OPTION) {
                result.notExecuted = true;
                result.haltDebug = true;
                return -1;
            }
            result.progressDesc = extraRet[0] + " →";
        }

        return -1;
    }

    /**
     * Returns the script that stores the typed input in the variable and returns the stored value as the first item of
     * the extra return array.
     *
     * @param var the variable (or an array item) to store the input in
     * @param input the text the user typed into the input dialog
     */
    static String getInputScript(String var, String input)
    {
        return (var.contains("[") ? "" : "var ") + var + " = " + InputValue.toJavaScript(input) + ";"
                + "_extraRet_[0] = myUneval(" + var + ");";
    }

    /**
     * Returns the text that the output dialog shows for a value: without the quotes around a string and with the escape
     * sequences replaced by their characters.
     *
     * @param value the value as returned by the myUneval script function
     */
    static String getOutputText(String value)
    {
        if (value.length() > 1 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        StringBuilder text = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '\\' && i < value.length() - 1) {
                i++;
                int escape = "tbnrf'\"\\".indexOf(value.charAt(i));
                if (escape >= 0) {
                    ch = "\t\b\n\r\f'\"\\".charAt(escape);
                } else {
                    text.append(ch);
                    ch = value.charAt(i);
                }
            }
            text.append(ch);
        }
        return text.toString();
    }

    private static int processSetProgAndUpVars(FunctionResult result,
            HashMap<String, String> commands, HashMap<String, String> originalCommands,
            HashMap<String, String> variables)
    {
        String var = "";
        String[] splitBrackets = RegexFunctions.varBracketsInsides(commands.get("var"));
        for (int i = 0; i < splitBrackets.length; i++) {
            if (i % 2 == 0) {
                var += splitBrackets[i];
            } else {
                String[] extraRet = new String[1];
                doSymbolScript(variables, "_extraRet_[0] = myUneval(" + splitBrackets[i] + ");",
                        extraRet, true);
                var += extraRet[0];
            }
        }

        String script;
        if (!commands.get("var").contains("[")) {
            script = "var " + commands.get("var") + " = " + commands.get("value") + ";";
        } else {
            script = commands.get("var") + " = " + commands.get("value") + ";";
        }

        result.updatedVariables = doSymbolScript(variables, script, null, false);
        addVarToResultIfNotPresent(commands.get("var").split("\\[.*")[0], variables,
                result.updatedVariables);
        result.progressDesc = var + " ← " + getCompiledProgressDesc(variables, originalCommands.get("value"));
        return -1;
    }

    /**
     * Additionally adds a variable to the map of changed variables.
     * This is because even though the value itself doesn't change when the same
     * value is assigned to the variable, the variable should still be bold,
     * so it is clear that the program did overwrite the value. If the variable
     * weren't bold, i.e. not added to the changed ones, it could look as if the computer doesn't overwrite variables.
     * <p/>
     * @param variable the name of the variable to add
     * @param variables the map of the existing variables
     * @param updatedVariables the map of the changed variables
     * @return whether the variable was added to the map of changed variables
     */
    private static boolean addVarToResultIfNotPresent(String variable,
            HashMap<String, String> variables, HashMap<String, String> updatedVariables)
    {
        if (updatedVariables.containsKey(variable) || !variables.containsKey(variable)) {
            return false;
        }
        updatedVariables.put(variable, variables.get(variable));
        return true;
    }

}
