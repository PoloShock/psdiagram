package cz.miroslavbartyzal.psdiagram.app.codeImportExport;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import org.junit.Assert;
import org.junit.Test;

/**
 * Pascal import (code to flowchart) and export (flowchart to code). The import takes the
 * statements between "begin" and "end", as the import dialog asks.
 */
public class PascalTest
{

    private static final String CODE = String.join("\n",
            "{ first comment }",
            "a := 5; // line comment",
            "(* star comment with $1 *)",
            "if a > 3 then",
            "  b := 1 { inline }",
            "else",
            "  b := 2;",
            "writeln('text -- with {not a comment}');",
            "for i := 1 to 3 do",
            "  writeln(i);",
            "while a > 0 do",
            "begin",
            "  a := a - 1;",
            "end;",
            "repeat",
            "  b := b + 1;",
            "until b >= 10;",
            "readln(c);");

    @Test
    public void importAndExportKeepCommentsAndStructure()
    {
        String expected = String.join("\n",
                "// first comment",
                "a := 5; // line comment",
                "// star comment with $1",
                "if a > 3 then",
                "begin",
                "b := 1 // inline",
                "end else",
                "begin",
                "b := 2",
                "end;",
                "writeln('text -- with {not a comment}');",
                "for i := 1 to 3 do",
                "begin",
                "writeln(i)",
                "end;",
                "while a > 0 do",
                "begin",
                "a := a - 1",
                "end;",
                "repeat",
                "b := b + 1",
                "until b >= 10;",
                "readln(c)");
        Assert.assertEquals(expected, body(roundTrip(CODE)));
    }

    @Test
    public void exportedCodeImportsBackToTheSameCode()
    {
        String first = body(roundTrip(CODE));
        Assert.assertEquals(first, body(roundTrip(first)));
    }

    @Test
    public void commentLikeTextInStringsStaysInTheString()
    {
        Assert.assertEquals("writeln('--comment--')", body(roundTrip("writeln('--comment--');")));
        Assert.assertEquals("writeln('a // b { c } (* d *)')",
                body(roundTrip("writeln('a // b { c } (* d *)');")));
    }

    @Test
    public void operatorsInStringsStayInTheString()
    {
        Assert.assertEquals("writeln('Hello!')", body(roundTrip("writeln('Hello!');")));
        Assert.assertEquals("writeln('50% off, a && b || c, a != b, x[1][2]')",
                body(roundTrip("writeln('50% off, a && b || c, a != b, x[1][2]');")));
        Assert.assertEquals("writeln('it''s ok!')", body(roundTrip("writeln('it''s ok!');")));
    }

    @Test
    public void operatorsOutsideStringsAreConverted()
    {
        Assert.assertEquals(String.join("\n",
                "if (a mod 2 <> 0) and not (b div 2 = 1) or c then",
                "begin",
                "writeln('a!')",
                "end"),
                body(roundTrip(String.join("\n",
                        "if (a mod 2 <> 0) and not (b div 2 = 1) or c then",
                        "  writeln('a!');"))));
    }

    private static String roundTrip(String code)
    {
        Flowchart<LayoutSegment, LayoutElement> flowchart = Pascal.getFlowchart(code);
        Assert.assertNotNull("The import failed for:\n" + code, flowchart);
        return Pascal.getSourceCode(flowchart, "test");
    }

    /**
     * The statements between the program's "begin" and "end.", each trimmed, one per line.
     */
    private static String body(String program)
    {
        String[] lines = program.replace("\r", "").split("\n");
        int begin = -1;
        int end = -1;
        for (int i = 0; i < lines.length; i++) {
            if (begin == -1 && lines[i].trim().equals("begin")) {
                begin = i;
            }
            if (lines[i].trim().equals("end.")) {
                end = i;
            }
        }
        Assert.assertTrue("No program body in:\n" + program, begin >= 0 && end > begin);
        StringBuilder sb = new StringBuilder();
        for (int i = begin + 1; i < end; i++) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(lines[i].trim());
        }
        return sb.toString();
    }

}
