package cz.miroslavbartyzal.psdiagram.app.codeImportExport;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.FlowchartElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Comment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Decision;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.For;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Goto;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.GotoLabel;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.IO;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.LoopStart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Process;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.StartEnd;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.SubRoutine;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Switch;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import cz.miroslavbartyzal.psdiagram.app.parser.ConversionResult;
import cz.miroslavbartyzal.psdiagram.app.parser.SourceCodeGenerator;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.AntlrPsdParser;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PSDGrammarLexer;
import cz.miroslavbartyzal.psdiagram.app.parser.psd.PSDGrammarParser;

import java.awt.HeadlessException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.swing.JOptionPane;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;

public final class Java implements SourceCodeGenerator
{

    private static final String LINE_SEP = System.lineSeparator();
    private final AntlrPsdParser psdToJavaParser = new AntlrPsdParser();
    private boolean errored;
    private boolean gotoUsage;
    private boolean missingCommandWarning;
    private Boolean scannerNeeded = false;
    private Set<String> usedNames = new HashSet<>();

    public static Flowchart<LayoutSegment, LayoutElement> getFlowchart(String code)
    {
        JavaToFlowchartConvertor javaToPsdConvertor = new JavaToFlowchartConvertor(5);
        ConversionResult conversionResult = javaToPsdConvertor.convertToPsd(code);
        if (conversionResult.isInputValid()) {
            return conversionResult.getFlowchart();
        }
    
        MyJOptionPane.showMessageDialog(null, conversionResult.getErrorMessage(), I18n.tr("code.import.error.title"),
                JOptionPane.ERROR_MESSAGE);
        return null;
    }
    
    public static String getSourceCode(Flowchart<LayoutSegment, LayoutElement> flowchart, String name,
            boolean blockScopeVariables)
    {
        Java instance = new Java();
        return instance.generateSourceCode(flowchart, name, blockScopeVariables);
    }
    
    private String generateSourceCode(Flowchart<LayoutSegment, LayoutElement> flowchart, String name,
            boolean blockScopeVariables)
    {
        errored = false;
        missingCommandWarning = false;
        scannerNeeded = false;
        gotoUsage = false;
        usedNames = findUsedNames(flowchart);
        // generate the header
        String sourceCode = "public class " + normalizeAsVariable(name) + LINE_SEP + "{" + LINE_SEP;
        sourceCode += "\t" + "public static void main(String[] args)" + LINE_SEP + "\t" + "{";
        
        Set<String> alreadyDeclaredVariables = new HashSet<>();
        if (!blockScopeVariables) {
            // find all variable identifiers in use
            Set<String> vars = new TreeSet<>();
            Set<String> arrayVars = new TreeSet<>();
            findAndSetVariables(flowchart, vars, arrayVars);
            sourceCode = addVariableDeclarations(sourceCode, vars, arrayVars, "\t\t", alreadyDeclaredVariables);
        }
        
        String mainSourceCode = generateSourceCode(flowchart.getMainSegment(), "\t\t", alreadyDeclaredVariables);
        
        if (scannerNeeded) {
            sourceCode = "import java.util.Scanner;" + LINE_SEP + LINE_SEP + sourceCode;
            sourceCode += LINE_SEP + "\t\t" + "Scanner scanner = new Scanner(System.in);" + LINE_SEP + "\t\t";
        }
        
        sourceCode += mainSourceCode;

        if (errored) {
            sourceCode = null;
        } else if (missingCommandWarning || gotoUsage) {
            String warnings = "<ul>";
            if (missingCommandWarning) {
                warnings += "<li>" + I18n.tr("code.export.warning.emptyFunction") + "</li>";
            }
            if (gotoUsage) {
                warnings += "<li>" + I18n.tr("code.export.warning.gotoJava") + "</li>";
            }
            warnings += "</ul>";
            
            JOptionPane.showMessageDialog(null, I18n.tr("code.export.warning.message", warnings),
                    I18n.tr("code.export.warning.title"), JOptionPane.WARNING_MESSAGE);
        }
        
        sourceCode += LINE_SEP + "}";
        
        return sourceCode;
    }

    private String addVariableDeclarations(String sourceCode, Set<String> vars, Set<String> arrayVars, String tabsDepth,
            Set<String> declaredVariables)
    {
        if (!vars.isEmpty() || !arrayVars.isEmpty()) {
            sourceCode += LINE_SEP + tabsDepth + "// " + I18n.tr("code.comment.addTypes");
            if (!vars.isEmpty()) {
                for (String variable : vars) {
                    sourceCode += LINE_SEP + tabsDepth;
                    sourceCode += "{" + I18n.tr("code.placeholder.variableType") + "} " + variable + ";";
                    addToDeclared(variable, declaredVariables);
                }
            }

            if (!arrayVars.isEmpty()) {
                for (String arrayVar : arrayVars) {
                    sourceCode += LINE_SEP + tabsDepth;
                    sourceCode += "{" + I18n.tr("code.placeholder.arrayType") + "}[] " + arrayVar + ";";
                    addToDeclared(arrayVar, declaredVariables);
                }
            }
            sourceCode += LINE_SEP + tabsDepth;
        }
        
        return sourceCode;
    }

    /**
     * Finds the variables to declare at the top of the program. A variable used only in the for-each loops over it is
     * left out, because the header of a Java for-each loop has to declare its variable.
     */
    private void findAndSetVariables(Flowchart<LayoutSegment, LayoutElement> flowchart, Set<String> vars,
            Set<String> arrayVars)
    {
        findAllVariables(flowchart, vars, arrayVars);
        Set<String> forEachOnlyVars = findForEachOnlyVariables(flowchart);
        vars.removeAll(forEachOnlyVars);
        arrayVars.removeAll(forEachOnlyVars);
        for (String forEachVar : findForEachVariables(flowchart)) {
            if (arrayVars.contains(forEachVar)) {
                // the items are arrays themselves
                vars.remove(forEachVar);
            }
        }
    }

    private Set<String> findForEachVariables(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        Set<String> forEachVars = new HashSet<>();
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    if (isForEach(element.getSymbol())) {
                        addToDeclared(element.getSymbol().getCommands().get("var"), forEachVars);
                    }
                }
            }
        }
        return forEachVars;
    }

    private Set<String> findForEachOnlyVariables(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        Set<String> forEachOnlyVars = findForEachVariables(flowchart);
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    for (String name : findNames(element.getSymbol(), false)) {
                        if (!isInsideForEachOver(name, segment)) {
                            forEachOnlyVars.remove(name);
                        }
                    }
                }
            }
        }
        return forEachOnlyVars;
    }

    private Set<String> findUsedNames(Flowchart<LayoutSegment, LayoutElement> flowchart)
    {
        Set<String> names = new HashSet<>();
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (LayoutElement element : segment) {
                    names.addAll(findNames(element.getSymbol(), true));
                }
            }
        }
        return names;
    }

    /**
     * Finds the names in the function of the symbol, or in the text of a SubRoutine symbol.
     *
     * @param includeForEachVariable whether the variable declared by a for-each loop itself is included
     */
    private Set<String> findNames(Symbol symbol, boolean includeForEachVariable)
    {
        Set<String> names = new HashSet<>();
        if (symbol instanceof SubRoutine) {
            addNames(symbol.getValue(), names);
        } else if (symbol.getCommands() != null && !(symbol instanceof Goto)) {
            for (Map.Entry<String, String> command : symbol.getCommands().entrySet()) {
                if (includeForEachVariable || !isForEach(symbol) || !command.getKey().equals("var")) {
                    addNames(command.getValue(), names);
                }
            }
        }
        return names;
    }

    private void addNames(String expression, Set<String> names)
    {
        if (expression == null) {
            return;
        }
        PSDGrammarLexer lexer = new PSDGrammarLexer(CharStreams.fromString(expression));
        lexer.removeErrorListeners();
        int previousType = Token.INVALID_TYPE;
        for (Token token : lexer.getAllTokens()) {
            // a name after a dot is a property or a method
            if (token.getType() == PSDGrammarLexer.INDENTIFIER && previousType != PSDGrammarLexer.DOT) {
                names.add(token.getText());
            }
            previousType = token.getType();
        }
    }

    private boolean isForEach(Symbol symbol)
    {
        return symbol instanceof For && symbol.getCommands() != null && symbol.getCommands().containsKey("array");
    }

    private boolean isInsideForEachOver(String variable, LayoutSegment segment)
    {
        LayoutElement parent = segment.getParentElement();
        while (parent != null) {
            if (isForEach(parent.getSymbol()) && parent.getSymbol().getCommands().get("var").equals(variable)) {
                return true;
            }
            parent = parent.getParentSegment().getParentElement();
        }
        return false;
    }

    private void findAllVariables(Flowchart<LayoutSegment, LayoutElement> flowchart, Set<String> vars,
            Set<String> arrayVars)
    {
        for (LayoutSegment segment : flowchart) {
            if (segment != null) {
                for (FlowchartElement<?, ?> element : segment) {
                    Symbol symbol = element.getSymbol();
                    if (symbol.getCommands() != null) {
                        if (symbol instanceof Process 
                                || (symbol instanceof IO && symbol.getCommands().containsKey("var"))) {
                            if (symbol.getCommands().get("var").contains("[") 
                                    || (symbol.getCommands().containsKey("value") && symbol.getCommands().get(
                                    "value").startsWith("["))) {
                                String variable = symbol.getCommands().get("var");
                                addToDeclared(variable, arrayVars);
                            } else {
                                String variable = symbol.getCommands().get("var");
                                addToDeclared(variable, vars);
                            }
                        } else if (symbol instanceof For) {
                            addToDeclared(symbol.getCommands().get("var"), vars);
                            if (symbol.getCommands().containsKey("array")) {
                                addToDeclared(symbol.getCommands().get("array"), arrayVars);
                            }
                        }
                    }
                }
            }
        }
    }

    private String generateSourceCode(LayoutSegment segment, String tabsDepth, Set<String> alreadyDeclaredVariables)
    {
        Set<String> declaredVariables = new HashSet<>(alreadyDeclaredVariables);
        
        String pairedCommentText = null;
        boolean lastWasPairedComment = false;
        String sourceCode = "";

        int index = -1;
        for (LayoutElement element : segment) {
            index++;
            Symbol symbol = element.getSymbol();
            try {
                boolean isElseIf = isElseIf(segment);
                if (!isElseIf) {
                    // indent for the next symbol
                    sourceCode += LINE_SEP + tabsDepth;
                }
//#####################################PROCESS############################################################################

                if (symbol instanceof Process) {
                    if (symbol.getCommands() != null) {
                        String variable = symbol.getCommands().get("var");
                        variable = psdToJavaParser.translatePSDToJava(variable, PSDGrammarParser::solo_Expression);
                        String processValue = symbol.getCommands().get("value");
                        processValue =
                                psdToJavaParser.translatePSDToJava(processValue, PSDGrammarParser::solo_Expression);
                        if (isNotDeclaredYet(variable, declaredVariables)) {
                            sourceCode += "var ";
                            addToDeclared(variable, declaredVariables);
                        }
                        sourceCode += variable + " = " + processValue + ";";
                    } else {
                        sourceCode += "{" + I18n.tr("code.placeholder.emptyProcess") + "}";
                        missingCommandWarning = true;
                    }
//################################INPUT##OUTPUT#############################################################################
                } else if (symbol instanceof IO) {
                    if (symbol.getCommands() != null) {
//####################################INPUT#################################################################################
                        if (symbol.getCommands().containsKey("var")) {
                            scannerNeeded = true;
                            String variable = symbol.getCommands().get("var");
                            variable = psdToJavaParser.translatePSDToJava(variable, PSDGrammarParser::solo_Expression);
                            if (isNotDeclaredYet(variable, declaredVariables)) {
                                sourceCode += "var ";
                                addToDeclared(variable, declaredVariables);
                            }
                            sourceCode += variable + " = scanner.next/*{data type}*/();";
//##################################OUTPUT#################################################################################
                        } else {
                            String value = symbol.getCommands().get("value");
                            value = psdToJavaParser.translatePSDToJava(value, PSDGrammarParser::solo_Expression);
                            sourceCode += "System.out.println(" + value + ");";
                        }
                    } else {
                        sourceCode += "{" + I18n.tr("code.placeholder.emptyIo") + "}";
                        missingCommandWarning = true;
                    }
//##################################SWITCH####################################################################################
                } else if (symbol instanceof Switch) {
                    if (symbol.getCommands() != null) {
                        String conditionVar = symbol.getCommands().get("conditionVar");
                        conditionVar =
                                psdToJavaParser.translatePSDToJava(conditionVar, PSDGrammarParser::solo_Expression);
                        sourceCode += "switch (" + conditionVar + ") {";
                    } else {
                        sourceCode += "switch ({" + I18n.tr("code.placeholder.emptyFunction") + "}) {";
                        missingCommandWarning = true;
                    }
                    if (pairedCommentText != null) {
                        sourceCode += pairedCommentText; // append the paired comment
                        pairedCommentText = null;
                    }
                    for (int i = 1; i < element.getInnerSegmentsCount(); i++) {
                        if (symbol.getCommands() != null) {
                            String switchCase = symbol.getCommands().get(String.valueOf(i));
                            switchCase = psdToJavaParser.translatePSDToJava(switchCase,
                                    PSDGrammarParser::solo_ListOf_Constants);
                            switchCase = switchCase.replaceAll(LINE_SEP, LINE_SEP + tabsDepth + "\t");
                            sourceCode += LINE_SEP + tabsDepth + "\t" + switchCase;
                        } else {
                            sourceCode +=
                                    LINE_SEP + tabsDepth + "\t" + "case {" + I18n.tr("code.placeholder.emptySwitchBranch") + "}:";
                        }

                        sourceCode +=
                                generateSourceCode(element.getInnerSegment(i), tabsDepth + "\t\t", declaredVariables);
                        sourceCode += LINE_SEP + tabsDepth + "\t\t" + "break;";
                    }
                    if (containsFunctionalSymbols(element.getInnerSegment(0), -1)) {
                        sourceCode += LINE_SEP + tabsDepth + "\t" + "default:";
                        sourceCode +=
                                generateSourceCode(element.getInnerSegment(0), tabsDepth + "\t\t", declaredVariables);
                        sourceCode += LINE_SEP + tabsDepth + "\t\t" + "break;";
                    }
                    sourceCode += LINE_SEP + tabsDepth + "}";

//####################################DECISION########################################################################
                } else if (symbol instanceof Decision) {
                    if (symbol.getCommands() != null) {
                        String condition = symbol.getCommands().get("condition");
                        condition = psdToJavaParser.translatePSDToJava(condition, PSDGrammarParser::solo_Expression);
                        sourceCode += "if (" + condition + ") {";
                    } else {
                        sourceCode += "if ({" + I18n.tr("code.placeholder.emptyFunction") + "}) {";
                        missingCommandWarning = true;
                    }
                    if (pairedCommentText != null) {
                        sourceCode += pairedCommentText; // append the paired comment
                        pairedCommentText = null;
                    }
                    sourceCode += generateSourceCode(element.getInnerSegment(1), tabsDepth + "\t", declaredVariables);
                    sourceCode += LINE_SEP + tabsDepth + "}";
                    if (containsFunctionalSymbols(element.getInnerSegment(0), -1)) {
                        sourceCode += " else ";
                        if (isElseIf(element.getInnerSegment(0))) {
                            sourceCode += generateSourceCode(element.getInnerSegment(0), tabsDepth, declaredVariables);
                        } else {
                            sourceCode += "{" + generateSourceCode(element.getInnerSegment(0), tabsDepth + "\t",
                                    declaredVariables);
                            sourceCode += LINE_SEP + tabsDepth + "}";
                        }
                    }

//############################################FOR#######################################################################################
                } else if (symbol instanceof For) {
                    // the variable declared by the header exists only in the loop body
                    Set<String> bodyVariables = new HashSet<>(declaredVariables);
                    String helperAssignment = "";
                    if (symbol.getCommands() != null) {
                        String variable = symbol.getCommands().get("var");
                        variable = psdToJavaParser.translatePSDToJava(variable, PSDGrammarParser::solo_Expression);
                        if (symbol.getCommands().containsKey("inc")) {
                            String from = symbol.getCommands().get("from");
                            from = psdToJavaParser.translatePSDToJava(from, PSDGrammarParser::solo_Expression);
                            String to = symbol.getCommands().get("to");
                            to = psdToJavaParser.translatePSDToJava(to, PSDGrammarParser::solo_Expression);
                            String inc = symbol.getCommands().get("inc");
                            inc = psdToJavaParser.translatePSDToJava(inc, PSDGrammarParser::solo_Expression);
                        
                            if (isNumeric(inc)) {
                                if (Double.parseDouble(inc) < 0) {
                                    sourceCode += makeForHeader(variable, from, to, inc, ">=", declaredVariables);
                                } else {
                                    sourceCode += makeForHeader(variable, from, to, inc, "<=", declaredVariables);
                                }
                            } else if (isNumeric(from) && isNumeric(to)) {
                                if (Double.parseDouble(from) > Double.parseDouble(to)) {
                                    sourceCode += makeForHeader(variable, from, to, inc, ">=", declaredVariables);
                                } else {
                                    sourceCode += makeForHeader(variable, from, to, inc, "<=", declaredVariables);
                                }
                            } else {
                                // everything is set via variables, so nothing is known. Just make it `<=`
                                sourceCode += makeForHeader(variable, from, to, inc, "<=", declaredVariables);
                            }
                        } else {
                            String array = symbol.getCommands().get("array");
                            array = psdToJavaParser.translatePSDToJava(array, PSDGrammarParser::solo_Expression);
                            String itemVariable = variable;
                            if (!isNotDeclaredYet(variable, declaredVariables)) {
                                // a Java for-each loop can't use an existing variable, so a helper passes the item to it
                                itemVariable = findFreeName("item", declaredVariables);
                                helperAssignment =
                                        LINE_SEP + tabsDepth + "\t" + variable + " = " + itemVariable + ";";
                                addToDeclared(itemVariable, bodyVariables);
                            }
                            sourceCode += String.format("for (var %s : %s) {", itemVariable, array);
                        }
                        addToDeclared(variable, bodyVariables);
                    } else {
                        sourceCode += "for ({" + I18n.tr("code.placeholder.emptyFunction") + "}) {";
                        missingCommandWarning = true;
                    }
                    if (pairedCommentText != null) {
                        sourceCode += pairedCommentText; // append the paired comment
                        pairedCommentText = null;
                    }
                    sourceCode += helperAssignment;
                    sourceCode += generateSourceCode(element.getInnerSegment(1), tabsDepth + "\t", bodyVariables);
                    sourceCode += LINE_SEP + tabsDepth + "}";

//#########################################WHILE################################################################################# 
                } else if (symbol instanceof LoopStart) {
                    if (symbol.isOverHang()) {
                        // while
                        if (symbol.getCommands() != null) {
                            String condition = symbol.getCommands().get("condition");
                            condition =
                                    psdToJavaParser.translatePSDToJava(condition, PSDGrammarParser::solo_Expression);
                            sourceCode += "while (" + condition + ") { ";
                        } else {
                            sourceCode += "while ({" + I18n.tr("code.placeholder.emptyFunction") + "}) {";
                            missingCommandWarning = true;
                        }
                        if (pairedCommentText != null) {
                            sourceCode += pairedCommentText; // append the paired comment
                            pairedCommentText = null;
                        }

                        sourceCode +=
                                generateSourceCode(element.getInnerSegment(1), tabsDepth + "\t ", declaredVariables);
                        sourceCode += LINE_SEP + tabsDepth + "} ";
                    } else {
                        // repeat
                        String condition = null;
                        for (int i = index + 1; i < segment.size(); i++) {
                            if (segment.getElement(i).getSymbol() instanceof LoopEnd) {
                                if (segment.getElement(i).getSymbol().getCommands() != null) {
                                    condition = segment.getElement(i).getSymbol().getCommands().get("condition");
                                    condition = psdToJavaParser.translatePSDToJava(condition,
                                            PSDGrammarParser::solo_Expression);
                                } else {
                                    condition = "{" + I18n.tr("code.placeholder.emptyFunction") + "}";
                                    missingCommandWarning = true;
                                }
                                break;
                            }
                        }
                        if (condition != null) {
                            sourceCode += "do {";
                            if (pairedCommentText != null) {
                                sourceCode += pairedCommentText; // append the paired comment
                                pairedCommentText = null;
                            }
                            sourceCode +=
                                    generateSourceCode(element.getInnerSegment(1), tabsDepth + "\t", declaredVariables);
                            sourceCode += LINE_SEP + tabsDepth + "} while ( " + condition + ");";
                        }
                    }
                } else if (symbol instanceof Comment) {
                    if (symbol.hasPairSymbol() && !(segment.getElement(index + 1).getSymbol() instanceof StartEnd)) {
                        pairedCommentText = " " + getSourceCommentText(symbol.getValue(), tabsDepth, true);
                        lastWasPairedComment = true;
                        if (!isElseIf) {
                            sourceCode = removeLastNewLine(tabsDepth, sourceCode);
                        }
                    } else {
                        sourceCode += getSourceCommentText(symbol.getValue(), tabsDepth, false);
                    }
                } else if (symbol instanceof Goto) {
                    if (symbol.getCommands() != null) {
                        switch (symbol.getCommands().get("mode")) {
                            case "break":
                                sourceCode += "break;";
                                break;
                            case "continue":
                                sourceCode += "continue;";
                                break;
                            case "goto":
                                sourceCode += "// {goto " + symbol.getValue() + "}";
                                gotoUsage = true;
                                break;
                        }
                    } else {
                        sourceCode += "{" + I18n.tr("code.placeholder.emptyGoto") + "}";
                        missingCommandWarning = true;
                    }
                } else if (symbol instanceof GotoLabel) {
                    sourceCode += "// {label " + symbol.getValue() + "}";
                    gotoUsage = true;
                } else if (symbol instanceof SubRoutine) {
                    if (symbol.getValue() != null && !symbol.getValue().isEmpty()) {
                        String subroutine = symbol.getValue();
                        subroutine = psdToJavaParser.translatePSDToJava(subroutine, PSDGrammarParser::solo_Expression);
                        sourceCode += subroutine + ";";
                    } else {
                        sourceCode += "{" + I18n.tr("code.placeholder.emptySubroutine") + "}";
                        missingCommandWarning = true;
                    }
                } else if (symbol instanceof StartEnd) {
                    if (segment.getParentElement() == null && (index == 0 || (index == 1 && segment.getElement(
                            0).getSymbol() instanceof Comment))) {
                        // first begin
                        sourceCode = removeLastNewLine(tabsDepth, sourceCode);
                    } else if (segment.getParentElement() == null && index == segment.size() - 1) {
                        //last symbol - end.
                        if (scannerNeeded) {
                            sourceCode += LINE_SEP + tabsDepth + "scanner.close();" + LINE_SEP + tabsDepth;
                        }
                        sourceCode = sourceCode.substring(0, sourceCode.length() - 1) + "}";
                    } else if (segment.getParentElement() != null || index > 1 || index == 1 && !(segment.getElement(0)
                            .getSymbol() instanceof Comment)) {
                        sourceCode += "System.exit(0);";
                    }
                } else {
                    sourceCode = removeLastNewLine(tabsDepth, sourceCode);
                }

                if (pairedCommentText != null) {
                    if (!lastWasPairedComment) {
                        // append the paired comment
                        sourceCode += pairedCommentText;
                        pairedCommentText = null;
                    } else {
                        lastWasPairedComment = false;
                    }
                }
            } catch (NumberFormatException | HeadlessException e) {
                JOptionPane.showMessageDialog(null, I18n.tr("code.export.error.symbol", symbol.getValue()),
                        I18n.tr("code.export.error.title"), JOptionPane.ERROR_MESSAGE);
                errored = true;
            }
            if (errored) {
                break;
            }
        }

        return sourceCode;
    }

    private boolean isNotDeclaredYet(String variable, Set<String> declaredVariables) {
        String variableWithoutArrayIndexing = stripVariableOfArrayIndexing(variable);
        return !declaredVariables.contains(variableWithoutArrayIndexing);
    }
    
    private void addToDeclared(String variable, Set<String> declaredVariables) {
        String variableWithoutArrayIndexing = stripVariableOfArrayIndexing(variable);
        declaredVariables.add(stripVariableOfArrayIndexing(variableWithoutArrayIndexing));
    }
    
    private String stripVariableOfArrayIndexing(String variable) {
        if (variable.contains("[")) {
            return variable.substring(0, variable.indexOf('['));
        } else {
            return variable;
        }
    }

    /**
     * Returns the given name, or the name with a number (from 2 up), that neither the flowchart nor the generated code
     * around uses.
     */
    private String findFreeName(String name, Set<String> declaredVariables)
    {
        String freeName = name;
        for (int i = 2; usedNames.contains(freeName) || declaredVariables.contains(freeName); i++) {
            freeName = name + i;
        }
        return freeName;
    }

    private String removeLastNewLine(String tabsDepth, String sourceCode)
    {
        return sourceCode.replaceFirst("\\s*$", "");
    }
    
    private String makeForHeader(String variable, String from, String to, String inc, String conditionOperator, Set<String> alreadyDeclaredVariables) {
        String result;
        if (!isNotDeclaredYet(variable, alreadyDeclaredVariables)) {
            result = String.format("for (%s = %s; %s %s %s; %s += %s) {", variable, from, variable, conditionOperator,
                    to, variable, inc);
        } else {
            String initVariableType;
            if (isNumeric(from) && isNumeric(inc)) {
                if (isInteger(from) && isInteger(inc)) {
                    initVariableType = "int";
                } else {
                    initVariableType = "double";
                }
            } else {
                initVariableType = "var";
            }
            result = String.format("for (%s %s = %s; %s %s %s; %s += %s) {", initVariableType, variable, from, variable,
                    conditionOperator, to, variable, inc);
        }
        return result;
    }

    private boolean isElseIf(LayoutSegment segment)
    {
        if (segment.getParentElement() != null
                && isDecisionAndNotSwitch(segment.getParentElement())
                && segment.getParentElement().indexOfInnerSegment(segment) == 0
                && ((segment.size() == 1 && isDecisionAndNotSwitch(segment.getElement(0)))
                || (segment.size() == 2 && isPairedComment(segment.getElement(0)) && isDecisionAndNotSwitch(
                segment.getElement(1))))) {
            return true;
        }
        return false;
    }

    private boolean isDecisionAndNotSwitch(LayoutElement element) {
        return element.getSymbol() instanceof Decision && !(element.getSymbol() instanceof Switch);
    }
    
    private boolean isPairedComment(LayoutElement element) {
        return element.getSymbol() instanceof Comment && element.getSymbol().hasPairSymbol();
    }

    private boolean containsFunctionalSymbols(LayoutSegment segment, int actualElementIndex)
    {
        for (int i = actualElementIndex + 1; i < segment.size(); i++) {
            Symbol symbol = segment.getElement(i).getSymbol();
            if (symbol instanceof Process || symbol instanceof IO || symbol instanceof Decision || symbol instanceof For || symbol instanceof LoopStart || symbol instanceof Comment || symbol instanceof SubRoutine || symbol instanceof Goto || symbol instanceof GotoLabel
                    || (symbol instanceof StartEnd && (segment.getParentElement() != null || i < segment.size() - 1))) {
                return true;
            }
        }
        return false;
    }

    private String getSourceCommentText(String commentText, String tabsDepth, boolean isPaired)
    {
        String additionalTabs = "";
        if (isPaired) {
            additionalTabs = "\t";
        }
        commentText = commentText.replaceAll("\r?\n", LINE_SEP + tabsDepth + additionalTabs);
        if (commentText.contains("\n") || commentText.contains("\r")) {
            if (isPaired) {
                return "/*" + commentText + "*/";
            } else {
                return "/*" + LINE_SEP + tabsDepth + commentText + LINE_SEP + tabsDepth + "*/";
            }
        } else {
            return "//" + commentText;
        }
    }
    
    private boolean isNumeric(String str)
    {
        return isDouble(str);
    }
    
    private boolean isDouble(String str)
    {
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    private boolean isInteger(String str)
    {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

}
