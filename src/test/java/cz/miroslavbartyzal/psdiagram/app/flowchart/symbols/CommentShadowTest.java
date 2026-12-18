package cz.miroslavbartyzal.psdiagram.app.flowchart.symbols;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * A comment is drawn without a shadow, the other symbols keep theirs.
 */
public class CommentShadowTest
{

    @Test
    public void commentHasNoShadow()
    {
        Symbol comment = EnumSymbol.COMMENT.getInstance("comment");
        assertFalse(comment.hasShadow());
        comment.setHasShadow(true); // the value a saved diagram may hold
        assertFalse(comment.hasShadow());
    }

    @Test
    public void processHasShadow()
    {
        assertTrue(EnumSymbol.PROCESS.getInstance("").hasShadow());
    }

}
