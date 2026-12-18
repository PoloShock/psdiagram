package cz.miroslavbartyzal.psdiagram.app.codeImportExport;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.For;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Java export (flowchart to code): how the variables of the for and for-each loops are declared in the global and
 * the block variable scope. The flowcharts are made by the Java import, and the exported code is compiled.
 */
public class JavaTest
{

    private static final boolean GLOBAL_SCOPE = false;
    private static final boolean BLOCK_SCOPE = true;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void forLoopUsesTheListedVariableInGlobalScope() throws IOException
    {
        String code = export(GLOBAL_SCOPE,
                "for (int i = 1; i <= 3; i += 1) {",
                "  System.out.println(i);",
                "}",
                "System.out.println(i);");
        assertContains(code, variable("i"));
        assertContains(code, "for (i = 1; i <= 3; i += 1) {");
        assertCompiles(code);
    }

    @Test
    public void eachForLoopDeclaresItsVariableInBlockScope() throws IOException
    {
        String code = export(BLOCK_SCOPE,
                "for (int i = 1; i <= 3; i += 1) {",
                "  System.out.println(i);",
                "}",
                "for (int i = 3; i >= 1; i += -1) {",
                "  System.out.println(i);",
                "}");
        assertContains(code, "for (int i = 1; i <= 3; i += 1) {");
        assertContains(code, "for (int i = 3; i >= 1; i += -1) {");
        assertCompiles(code);
    }

    @Test
    public void forLoopUsesAVariableCreatedBeforeItInBlockScope() throws IOException
    {
        String code = export(BLOCK_SCOPE,
                "i = 0;",
                "for (int i = 1; i <= 3; i += 1) {",
                "  System.out.println(i);",
                "}",
                "System.out.println(i);");
        assertContains(code, "var i = 0;");
        assertContains(code, "for (i = 1; i <= 3; i += 1) {");
        assertCompiles(code);
    }

    @Test
    public void nestedForLoopsDeclareTheirVariables() throws IOException
    {
        String[] diagram = {
            "for (int i = 1; i <= 3; i += 1) {",
            "  for (int j = i; j <= 3; j += 1) {",
            "    System.out.println(i * j);",
            "  }",
            "}"};
        assertCompiles(export(GLOBAL_SCOPE, diagram));
        assertCompiles(export(BLOCK_SCOPE, diagram));
    }

    @Test
    public void forEachDeclaresAVariableUsedOnlyInItsLoops() throws IOException
    {
        String[] diagram = {
            "arr = new int[]{1, 2};",
            "for (int x : arr) {",
            "  x = x + 1;",
            "  System.out.println(x);",
            "}",
            "for (int x : arr) {",
            "  System.out.println(x);",
            "}"};
        for (boolean scope : new boolean[]{GLOBAL_SCOPE, BLOCK_SCOPE}) {
            String code = export(scope, diagram);
            Assert.assertFalse(code, code.contains(variable("x")));
            Assert.assertEquals(code, 2, count(code, "for (var x : arr) {"));
            assertCompiles(code);
        }
    }

    @Test
    public void forEachFillsAVariableCreatedBeforeItThroughAHelper() throws IOException
    {
        String[] diagram = {
            "arr = new int[]{1, 2};",
            "x = 0;",
            "for (int x : arr) {",
            "  System.out.println(x);",
            "}",
            "System.out.println(x);"};
        for (boolean scope : new boolean[]{GLOBAL_SCOPE, BLOCK_SCOPE}) {
            String code = export(scope, diagram);
            assertContains(code, "for (var item : arr) {\nx = item;\nSystem.out.println(x);\n}");
            assertCompiles(code);
        }
    }

    @Test
    public void forEachVariableOnlyReadAfterTheLoopIsListedInGlobalScope() throws IOException
    {
        String code = export(GLOBAL_SCOPE,
                "arr = new int[]{1, 2};",
                "for (int x : arr) {",
                "  System.out.println(\"-\");",
                "}",
                "System.out.println(x);");
        assertContains(code, variable("x"));
        assertContains(code, "for (var item : arr) {\nx = item;");
        // the array can be empty, so Java asks for a starting value, which the user adds together with the type
        assertCompiles(code.replace(variable("x"), "int x = 0;"));
    }

    @Test
    public void forEachVariableInAStringIsNotAUse() throws IOException
    {
        String code = export(GLOBAL_SCOPE,
                "arr = new int[]{1, 2};",
                "for (int x : arr) {",
                "  System.out.println(x);",
                "}",
                "System.out.println(\"x\");");
        assertContains(code, "for (var x : arr) {");
        assertCompiles(code);
    }

    @Test
    public void nestedForEachLoopsOverTheSameVariableUseAHelper() throws IOException
    {
        String[] diagram = {
            "arr = new int[]{1, 2};",
            "x = 0;",
            "for (int x : arr) {",
            "  for (int x : arr) {",
            "    System.out.println(x);",
            "  }",
            "}"};
        for (boolean scope : new boolean[]{GLOBAL_SCOPE, BLOCK_SCOPE}) {
            String code = export(scope, diagram);
            assertContains(code, "for (var item : arr) {\nx = item;\nfor (var item2 : arr) {\nx = item2;");
            assertCompiles(code);
        }
    }

    @Test
    public void nestedForEachLoopsGoThroughAMatrix() throws IOException
    {
        String[] diagram = {
            "matrix = new int[][]{{1, 2}, {3}};",
            "for (int[] row : matrix) {",
            "  for (int x : row) {",
            "    System.out.println(x);",
            "  }",
            "}"};
        for (boolean scope : new boolean[]{GLOBAL_SCOPE, BLOCK_SCOPE}) {
            String code = export(scope, diagram);
            assertContains(code, "for (var row : matrix) {\nfor (var x : row) {");
            Assert.assertFalse(code, code.contains(" row;"));
            assertCompiles(code.replace(array("matrix"), "int[][] matrix;").replace(
                    "new " + arrayType() + "[][]", "new int[][]"));
        }
    }

    @Test
    public void anArrayReadAfterItsForEachLoopIsListedOnce() throws IOException
    {
        String code = export(GLOBAL_SCOPE,
                "matrix = new int[][]{{1, 2}, {3}};",
                "row = new int[]{0};",
                "for (int[] row : matrix) {",
                "  for (int x : row) {",
                "    System.out.println(x);",
                "  }",
                "}",
                "System.out.println(row[0]);");
        Assert.assertEquals(code, 1, count(code, " row;"));
        assertContains(code, array("row"));
        assertCompiles(code.replace(array("matrix"), "int[][] matrix;").replace(
                "new " + arrayType() + "[][]", "new int[][]"));
    }

    @Test
    public void theHelperGetsANameTheDiagramDoesNotUse() throws IOException
    {
        String[] diagram = {
            "arr = new int[]{1, 2};",
            "x = 0;",
            "for (int x : arr) {",
            "  item = x;",
            "  System.out.println(item);",
            "}",
            "item2 = x;"};
        for (boolean scope : new boolean[]{GLOBAL_SCOPE, BLOCK_SCOPE}) {
            String code = export(scope, diagram);
            assertContains(code, "for (var item3 : arr) {\nx = item3;");
            assertCompiles(code);
        }
    }

    @Test
    public void aHelperNameInAStringIsFree() throws IOException
    {
        String code = export(BLOCK_SCOPE,
                "arr = new int[]{1, 2};",
                "x = 0;",
                "for (int x : arr) {",
                "  System.out.println(\"item\");",
                "}");
        assertContains(code, "for (var item : arr) {");
        assertCompiles(code);
    }

    @Test
    public void forLoopWithoutATypeImportsBackAsAFor()
    {
        Flowchart<LayoutSegment, LayoutElement> flowchart = Java.getFlowchart(
                "for (i = 1; i <= 3; i += 1) {\n  System.out.println(i);\n}");
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("var", "i");
        expected.put("from", "1");
        expected.put("to", "3");
        expected.put("inc", "1");
        for (LayoutElement element : flowchart.getMainSegment()) {
            if (element.getSymbol() instanceof For) {
                Assert.assertEquals(expected, element.getSymbol().getCommands());
                return;
            }
        }
        Assert.fail("No For symbol was imported");
    }

    /**
     * The exported program, each line trimmed and without empty lines.
     */
    private static String export(boolean blockScopeVariables, String... code)
    {
        String joined = String.join("\n", code);
        Flowchart<LayoutSegment, LayoutElement> flowchart = Java.getFlowchart(joined);
        Assert.assertNotNull("The import failed for:\n" + joined, flowchart);
        StringBuilder sb = new StringBuilder();
        for (String line : Java.getSourceCode(flowchart, "Test", blockScopeVariables).split("\r?\n")) {
            if (!line.trim().isEmpty()) {
                sb.append(line.trim()).append('\n');
            }
        }
        return sb.toString();
    }

    private static String variable(String name)
    {
        return "{" + I18n.tr("code.placeholder.variableType") + "} " + name + ";";
    }

    private static String arrayType()
    {
        return "{" + I18n.tr("code.placeholder.arrayType") + "}";
    }

    private static String array(String name)
    {
        return arrayType() + "[] " + name + ";";
    }

    private static void assertContains(String code, String expected)
    {
        Assert.assertTrue("Expected:\n" + expected + "\nin:\n" + code, code.contains(expected));
    }

    private static int count(String code, String text)
    {
        return (code.length() - code.replace(text, "").length()) / text.length();
    }

    /**
     * Compiles the exported program with the type placeholders filled in, as the user does.
     */
    private void assertCompiles(String code) throws IOException
    {
        String filled = code.replace("{" + I18n.tr("code.placeholder.variableType") + "}", "int")
                .replace(arrayType(), "int");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        Assert.assertNotNull("The tests need a JDK", compiler);
        JavaFileObject source = new SimpleJavaFileObject(URI.create("string:///Test.java"), JavaFileObject.Kind.SOURCE)
        {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors)
            {
                return filled;
            }
        };
        File out = folder.newFolder();
        StringWriter errors = new StringWriter();
        boolean compiled = compiler.getTask(errors, null, null, Arrays.asList("-proc:none", "-d", out.getPath()), null,
                Collections.singletonList(source)).call();
        Assert.assertTrue(errors + "\nin:\n" + filled, compiled);
    }

}
