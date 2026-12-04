package cz.miroslavbartyzal.psdiagram.app.gui;

import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Runs code that needs JNA's native library, which can fail to load (see
 * {@link cz.miroslavbartyzal.psdiagram.app.global.JnaTempDir}).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
final class NativeCall
{

    private NativeCall()
    {
        throw new AssertionError();
    }

    /**
     * @param call code using JNA
     * @return its result, or empty when the native library is not available (the error is logged)
     */
    static Optional<Boolean> attempt(BooleanSupplier call)
    {
        try {
            return Optional.of(call.getAsBoolean());
        } catch (LinkageError ex) { // UnsatisfiedLinkError on the first use, NoClassDefFoundError afterwards
            MyExceptionHandler.handle(ex);
            return Optional.empty();
        }
    }

}
