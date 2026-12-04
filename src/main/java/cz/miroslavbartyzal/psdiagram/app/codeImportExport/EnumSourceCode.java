/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.codeImportExport;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;

/**
 * Enum of all supported programming languages, which allow importing source
 * code into a flowchart and exporting a flowchart to source code.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public enum EnumSourceCode
{

    PASCAL
    {
        @Override
        public Flowchart<LayoutSegment, LayoutElement> getFlowchart(String code)
        {
            return Pascal.getFlowchart(code);
        }

        @Override
        public String getSourceCode(Flowchart<LayoutSegment, LayoutElement> flowchart, String programName, boolean blockScopeVariables)
        {
            return Pascal.getSourceCode(flowchart, programName);
        }

        @Override
        public String getUniqueTextValue()
        {
            return "Pascal";
        }

        @Override
        public String getGuideText()
        {
            return "vložte jen část mezi Begin a End.";
        }
    },
	
	JAVA
    {
        @Override
        public Flowchart<LayoutSegment, LayoutElement> getFlowchart(String code)
        {
            return Java.getFlowchart(code);
        }

        @Override
        public String getSourceCode(Flowchart<LayoutSegment, LayoutElement> flowchart, String programName, boolean blockScopeVariables)
        {
            return Java.getSourceCode(flowchart, programName, blockScopeVariables);
        }

        @Override
        public String getUniqueTextValue()
        {
            return "Java";
        }

        @Override
        public String getGuideText()
        {
            return "vložte jen tělo jedné funkce mezi složenými závorkami";
        }
    };

    /**
     * Returns the unique name of the programming language. It is used to generate
     * the JRadioButtons.
     *
     * @return the unique name of the programming language
     */
    public abstract String getUniqueTextValue();

    /**
     * Returns an optional additional text for the user about the import function.
     *
     * @return an optional additional text for the user about the import
     * function
     */
    public abstract String getGuideText();

    /**
     * Creates a Flowchart instance, i.e. a flowchart, from the given source
     * code.
     *
     * @param code the source code to generate the flowchart from
     * @return the generated flowchart
     */
    public abstract Flowchart<LayoutSegment, LayoutElement> getFlowchart(String code);

    /**
     * Creates source code from the given flowchart. The source code is
     * generated from the filled-in symbol functions, so the flowchart should
     * have them filled in completely.
     *
     * @param flowchart the flowchart to generate the source code from
     * @param programName the name of the program in the generated source code.
     * @return the generated source code
     */
    public abstract String getSourceCode(Flowchart<LayoutSegment, LayoutElement> flowchart,
            String programName, boolean blockScopeVariables);

}
