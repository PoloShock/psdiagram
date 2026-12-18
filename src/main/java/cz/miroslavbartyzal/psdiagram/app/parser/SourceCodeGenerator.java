package cz.miroslavbartyzal.psdiagram.app.parser;

import java.text.Normalizer;

/**
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public interface SourceCodeGenerator
{
    
    /**
     * Makes a name of a class or a program from the name of a diagram: without diacritics, with an underscore for every
     * character that a name can't have, and in front of a digit at the beginning.
     */
    default String normalizeAsVariable(String name)
    {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\p{L}\\p{Nd}_]", "_")
                .replaceAll("^(?=\\p{Nd})", "_");
    }
    
}