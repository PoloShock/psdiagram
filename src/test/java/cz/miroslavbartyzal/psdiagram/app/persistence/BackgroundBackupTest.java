package cz.miroslavbartyzal.psdiagram.app.persistence;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.EnumSymbol;
import cz.miroslavbartyzal.psdiagram.app.flowchart.symbols.Symbol;
import cz.miroslavbartyzal.psdiagram.app.gui.MainWindow;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

/**
 * The crash recovery saves the flowchart on its own thread while the user edits it, so saving mustn't change the symbols
 * or their automatic line breaks.
 */
public class BackgroundBackupTest
{

    private static final String TEXT = "numberOfItems > 100 || numberOfItems < 50 || numberOfItems = 75";

    @Test(timeout = 60_000)
    public void savingDoesntChangeTheEditedSymbol() throws Exception
    {
        String[] texts = new String[20];
        String[] expected = new String[texts.length];
        double[] expectedWidths = new double[texts.length];
        for (int i = 0; i < texts.length; i++) {
            texts[i] = TEXT + i;
            Symbol symbol = EnumSymbol.PROCESS.getInstance("");
            symbol.setDefaultValue(texts[i]);
            expected[i] = symbol.getDefaultValue();
            symbol.setValueAndSize(expected[i]);
            expectedWidths[i] = symbol.getWidth();
        }

        Symbol edited = EnumSymbol.PROCESS.getInstance("");
        LayoutElement element = new LayoutElement(null, edited);
        AtomicBoolean finished = new AtomicBoolean();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread backup = new Thread(() -> {
            try {
                while (!finished.get()) {
                    MainWindow.marshal(element, new ByteArrayOutputStream(), false);
                }
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        backup.start();
        try {
            for (int i = 0; i < 2000; i++) {
                int index = i % texts.length;
                edited.setDefaultValue(texts[index]);
                edited.setValueAndSize(edited.getDefaultValue());
                assertEquals(expected[index], edited.getDefaultValue());
                assertEquals(expected[index], edited.getValue());
                assertEquals(expectedWidths[index], edited.getWidth(), 1);
            }
        } finally {
            finished.set(true);
            backup.join();
        }
        assertNull(failure.get());
    }

}
