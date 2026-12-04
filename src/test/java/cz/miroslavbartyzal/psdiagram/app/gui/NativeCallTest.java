package cz.miroslavbartyzal.psdiagram.app.gui;

import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NativeCallTest
{

    @Test
    public void resultIsPassedThrough()
    {
        assertEquals(Optional.of(true), NativeCall.attempt(() -> true));
        assertEquals(Optional.of(false), NativeCall.attempt(() -> false));
    }

    @Test
    public void nativeLibraryThatDoesNotLoadMeansUnavailable()
    {
        // what JNA throws when jnidispatch.dll can't be loaded from a non-ANSI temp folder (issue #4)
        assertEquals(Optional.empty(), NativeCall.attempt(() -> {
            throw new UnsatisfiedLinkError("C:\\Users\\Bar?a Plassová\\AppData\\Local\\Temp\\jna-1\\jna2.dll: "
                    + "Can't find dependent libraries");
        }));
    }

    @Test
    public void laterUseAfterAFailedLoadMeansUnavailable()
    {
        assertEquals(Optional.empty(), NativeCall.attempt(() -> {
            throw new NoClassDefFoundError("Could not initialize class com.sun.jna.platform.win32.WinReg");
        }));
    }

    @Test(expected = IllegalStateException.class)
    public void otherErrorsAreNotHidden()
    {
        NativeCall.attempt(() -> {
            throw new IllegalStateException("registry error");
        });
    }

}
