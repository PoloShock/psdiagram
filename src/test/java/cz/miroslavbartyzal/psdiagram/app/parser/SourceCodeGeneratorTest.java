package cz.miroslavbartyzal.psdiagram.app.parser;

import org.junit.Assert;
import org.junit.Test;

/**
 * The name of the exported class or program, made from the name of the diagram.
 */
public class SourceCodeGeneratorTest
{

    private final SourceCodeGenerator generator = new SourceCodeGenerator()
    {
    };

    @Test
    public void aValidNameStays()
    {
        Assert.assertEquals("Factorial_2", generator.normalizeAsVariable("Factorial_2"));
    }

    @Test
    public void diacriticsAreRemoved()
    {
        Assert.assertEquals("Prilis_zlutoucky_kun", generator.normalizeAsVariable("P\u0159\u00edli\u0161 \u017elu\u0165ou\u010dk\u00fd k\u016f\u0148"));
    }

    @Test
    public void charactersANameCannotHaveBecomeUnderscores()
    {
        Assert.assertEquals("Factorial_en", generator.normalizeAsVariable("Factorial-en"));
        Assert.assertEquals("my_diagram__v1_5_", generator.normalizeAsVariable("my diagram (v1.5)"));
    }

    @Test
    public void aDigitAtTheBeginningGetsAnUnderscore()
    {
        Assert.assertEquals("_01_Sum", generator.normalizeAsVariable("01 Sum"));
    }

}