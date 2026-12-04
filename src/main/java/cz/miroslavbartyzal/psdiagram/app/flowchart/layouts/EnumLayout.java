/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.flowchart.layouts;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import javax.swing.JComponent;

/**
 * This enum defines the available flowchart layouts.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public enum EnumLayout
{

    TBLRLayout
    {
        @Override
        public String getName()
        {
            return "Normový Layout";
        }

        @Override
        public Layout getInstance(JComponent canvas,
                Flowchart<LayoutSegment, LayoutElement> flowchart)
        {
            return new TBLRLayout(canvas, flowchart);
        }
//    },
//    LRTBLayout {
//        @Override
//        public String getName() {
//            return "LRTB Layout";
//        }
//
//        @Override
//        public Layout getInstance(JComponent canvas, Flowchart<LayoutSegment, LayoutElement> flowchart) {
//            return new LRTBLayout(canvas, flowchart);
//        }
    };

    /**
     * Returns the user-readable name of the specific layout.
     * <p/>
     * @return the user-readable name of the specific layout
     */
    public abstract String getName();

    /**
     * Returns an instance of the specific layout.
     * <p/>
     * @param canvas the canvas to draw the flowchart on
     * @param flowchart the flowchart to draw
     * @return an instance of the specific layout
     */
    public abstract Layout getInstance(JComponent canvas,
            Flowchart<LayoutSegment, LayoutElement> flowchart);

}
