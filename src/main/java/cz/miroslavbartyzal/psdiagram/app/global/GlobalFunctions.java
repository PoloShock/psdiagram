/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.global;

/**
 * This class holds the global functions for the whole PS Diagram project.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class GlobalFunctions
{

    /**
     * Performs an unchecked cast of the given object.<br />
     * This method is used only as a last resort, when a checked cast
     * isn't possible - for example on the output of the JAXB unmarshaller.
     *
     * @param <T> the requested type of the object
     * @param o the object to cast
     * @return the cast object
     */
    @SuppressWarnings("unchecked")
    public static <T> T unsafeCast(Object o)
    {
        if (o == null) {
            return null;
        }
        return (T) o;
    }

    public static boolean isWindows()
    {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    public static boolean isLinux()
    {
        return System.getProperty("os.name").toLowerCase().contains("linux");
    }

    public static int getJavaVersion()
    {
        String version = System.getProperty("java.version");
        if (version.startsWith("1.")) {
            version = version.substring(2, 3);
        } else {
            int dot = version.indexOf('.');
            if (dot != -1) {
                version = version.substring(0, dot);
            }
        }
        return Integer.parseInt(version);
    }

}
