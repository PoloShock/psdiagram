package cz.miroslavbartyzal.psdiagram.app.filters;

import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.BooleanValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.ConstantFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.NoArrayVariableFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.NumericValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.ValueFilter;
import cz.miroslavbartyzal.psdiagram.app.gui.symbolFunctionForms.documentFilters.VariableFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/**
 * Every example of the symbol editors, in both languages, is valid input for the fields a click on it fills in. The
 * examples are read from the language files and split as the editors' ExamplesPanel splits them: one example per
 * line, the field values separated by " ¦ ", the last part a description; a {@code <br />} in a value only wraps it
 * in the list. Each value is checked by the document filter of its field in the editor.
 */
public class SymbolExamplesTest
{

    private static final String[] BUNDLES = {"/i18n/messages.properties", "/i18n/messages_cs.properties"};
    private static final String SEPARATOR = " ¦ ";
    private static final String BREAK = "<br />";

    private static final Predicate<String> BOOLEAN_VALUE = BooleanValueFilter::isValid;
    private static final Predicate<String> VALUE = ValueFilter::isValid;
    private static final Predicate<String> VARIABLE = VariableFilter::isValid;
    private static final Predicate<String> NO_ARRAY_VARIABLE = NoArrayVariableFilter::isValid;
    private static final Predicate<String> NUMERIC_VALUE = NumericValueFilter::isValid;
    private static final Predicate<String> CONSTANT = ConstantFilter::isValid;

    /**
     * The filters of the fields each examples key fills in, in the order of the fields (as the editors create their
     * ExamplesPanel). The Switch editor has a field per branch, all with the same filter: its last filter stands for
     * every further field.
     */
    private static final Map<String, List<Predicate<String>>> FIELDS = new LinkedHashMap<>();

    static {
        FIELDS.put("form.loopCondition.examples", List.of(BOOLEAN_VALUE)); // LoopStart, LoopEnd
        FIELDS.put("form.decision.examples", List.of(BOOLEAN_VALUE));
        FIELDS.put("form.process.examples", List.of(VARIABLE, VALUE));
        FIELDS.put("form.io.examples", List.of(VALUE)); // the output value
        FIELDS.put("form.switch.examples", List.of(VARIABLE, CONSTANT));
        FIELDS.put("form.for.examples", List.of(NO_ARRAY_VARIABLE, NUMERIC_VALUE, NUMERIC_VALUE, NUMERIC_VALUE));
        FIELDS.put("form.for.foreachExamples", List.of(NO_ARRAY_VARIABLE, VARIABLE));
    }

    /** the Switch examples have a variable and at least one branch value; the others fill all their fields */
    private static final String OPEN_ENDED = "form.switch.examples";

    @Test
    public void everyExamplesKeyIsChecked()
    {
        for (String bundle : BUNDLES) {
            TreeSet<String> keys = new TreeSet<>();
            for (String key : load(bundle).stringPropertyNames()) {
                // form.examples is the title "Examples:" above the lists
                if (key.startsWith("form.") && key.endsWith("xamples") && !key.equals("form.examples")) {
                    keys.add(key);
                }
            }
            assertEquals(bundle + ": examples keys without their fields in this test",
                    new TreeSet<>(FIELDS.keySet()), keys);
        }
    }

    @Test
    public void everyExampleIsValidInput()
    {
        List<String> failures = new ArrayList<>();
        for (String bundle : BUNDLES) {
            Properties texts = load(bundle);
            for (Map.Entry<String, List<Predicate<String>>> entry : FIELDS.entrySet()) {
                String key = entry.getKey();
                List<Predicate<String>> filters = entry.getValue();
                String examples = texts.getProperty(key);
                assertNotNull(bundle + ": missing " + key, examples);
                // as I18n.tr reads every text
                examples = new MessageFormat(examples).format(new Object[0]);
                for (String example : examples.split("\n")) {
                    if (example.trim().isEmpty()) {
                        continue;
                    }
                    String[] parts = example.split(SEPARATOR, -1);
                    int values = parts.length - 1;
                    boolean countOk = key.equals(OPEN_ENDED) ? values >= filters.size() : values == filters.size();
                    if (!countOk) {
                        failures.add(bundle + " " + key + ": " + values + " values instead of " + filters.size()
                                + " in: " + example);
                        continue;
                    }
                    for (int i = 0; i < values; i++) {
                        String value = parts[i].trim().replace(BREAK, "");
                        if (!filters.get(Math.min(i, filters.size() - 1)).test(value)) {
                            failures.add(bundle + " " + key + ": value " + (i + 1) + " is not valid input: " + value
                                    + "   (in: " + example + ")");
                        }
                    }
                }
            }
        }
        if (!failures.isEmpty()) {
            fail(failures.size() + " invalid example value(s):\n" + String.join("\n", failures));
        }
    }

    private static Properties load(String resource)
    {
        Properties texts = new Properties();
        try (InputStream in = SymbolExamplesTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing " + resource, in);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                texts.load(reader);
            }
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
        return texts;
    }

}
