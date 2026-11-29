package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Chooses the UI scale (HiDPI) before AWT/Java2D starts.
 * <p>
 * Java on Linux (X11 backend) supports only integer scales and doesn't read GNOME's Wayland scale. It reads only
 * {@code sun.java2d.uiScale}, {@code J2D_UISCALE}, {@code GDK_SCALE} or GNOME's integer {@code scaling-factor}. The
 * desktops (GNOME/Mutter, KDE, XFCE) publish the scale X11 apps should use as the X resource {@code Xft.dpi}, so on
 * Linux this class reads it via {@code xrdb -query} and sets {@code sun.java2d.uiScale} accordingly. Windows and macOS
 * scale Java apps themselves, so nothing is done there unless the user's setting asks for it.
 * <p>
 * {@link #apply()} must run as the very first thing in {@code main}, before any class touches AWT (e.g.
 * {@link SettingsHolder}, whose static block starts Java2D). Therefore this class must not reference
 * {@link SettingsHolder}, AWT or Swing; it reads its setting directly from {@code settings.xml}.
 */
public final class UiScale
{

    /** System property read by Java2D. */
    static final String PROP = "sun.java2d.uiScale";
    /** Setting values (element {@code uiScale} in settings.xml). */
    public static final String SETTING_AUTO = "auto";
    public static final String SETTING_100 = "100";
    public static final String SETTING_200 = "200";

    private static final Pattern XFT_DPI = Pattern.compile("(?m)^Xft\\.dpi:\\s*(\\d+(?:\\.\\d+)?)\\s*$");
    private static final long XRDB_TIMEOUT_MS = 2000;

    private static volatile String logLine = "UI scale: not evaluated";

    private UiScale()
    {
        throw new AssertionError();
    }

    /**
     * The outcome of {@link #decide}.
     */
    static final class Decision
    {

        /** Scale to set as {@code sun.java2d.uiScale}, or {@code null} to leave Java's default. */
        final Integer scale;
        /** Human readable reason, for the log. */
        final String reason;

        Decision(Integer scale, String reason)
        {
            this.scale = scale;
            this.reason = reason;
        }

        @Override
        public String toString()
        {
            return "UI scale: " + (scale == null ? "Java default" : scale + "x") + " (" + reason + ")";
        }
    }

    /**
     * Decides the UI scale and sets {@code sun.java2d.uiScale} when needed. Never throws.
     */
    public static void apply()
    {
        try {
            File settingsFile = new File(new File(System.getProperty("user.home"), ".psdiagram"), "settings.xml");
            String setting = SETTING_AUTO;
            if (settingsFile.isFile()) {
                try (InputStream in = Files.newInputStream(settingsFile.toPath())) {
                    setting = readSettingValue(in);
                } catch (IOException ex) {
                    setting = SETTING_AUTO;
                }
            }
            Decision decision = decide(System.getProperty(PROP), System.getProperty(PROP + ".enabled"),
                    System.getenv(), setting, System.getProperty("os.name", ""), UiScale::runXrdbQuery);
            if (decision.scale != null) {
                System.setProperty(PROP, Integer.toString(decision.scale));
            }
            logLine = decision.toString();
        } catch (RuntimeException ex) {
            logLine = "UI scale: Java default (detection failed: " + ex + ")";
        }
    }

    /**
     * @return a line describing what {@link #apply()} chose, for the log
     */
    public static String logLine()
    {
        return logLine;
    }

    /**
     * Pure decision logic.
     *
     * @param sysProp        current value of {@code sun.java2d.uiScale} (null if not set)
     * @param sysPropEnabled current value of {@code sun.java2d.uiScale.enabled} (null if not set)
     * @param env            environment variables
     * @param settingValue   the user's setting ({@code auto}, {@code 100}, {@code 200})
     * @param osName         {@code os.name}
     * @param xrdbOutput     supplies the output of {@code xrdb -query}, or null when it can't be run
     * @return the decision
     */
    static Decision decide(String sysProp, String sysPropEnabled, Map<String, String> env, String settingValue,
            String osName, Supplier<String> xrdbOutput)
    {
        if (sysProp != null) {
            return new Decision(null, "override: -D" + PROP + "=" + sysProp);
        }
        if (sysPropEnabled != null) {
            return new Decision(null, "override: -D" + PROP + ".enabled=" + sysPropEnabled);
        }
        for (String var : new String[]{"J2D_UISCALE", "GDK_SCALE"}) {
            String value = env.get(var);
            if (value != null && !value.trim().isEmpty()) {
                return new Decision(null, "override: " + var + "=" + value);
            }
        }
        String setting = normalizeSetting(settingValue);
        if (SETTING_100.equals(setting)) {
            return new Decision(1, "setting 100 %");
        }
        if (SETTING_200.equals(setting)) {
            return new Decision(2, "setting 200 %");
        }
        if (osName == null || !osName.toLowerCase(Locale.ROOT).contains("linux")) {
            return new Decision(null, "auto: not Linux, no-op");
        }
        String display = env.get("DISPLAY");
        if (display == null || display.trim().isEmpty()) {
            return new Decision(null, "auto: DISPLAY not set, no-op");
        }
        String output = xrdbOutput.get();
        if (output == null) {
            return new Decision(null, "auto: xrdb not available, fallback 1x");
        }
        Double dpi = parseXftDpi(output);
        if (dpi == null) {
            return new Decision(null, "auto: no Xft.dpi, fallback 1x");
        }
        int scale = scaleForDpi(dpi);
        return new Decision(scale, "auto: Xft.dpi " + formatDpi(dpi) + " -> " + scale);
    }

    /**
     * @param xrdbOutput output of {@code xrdb -query}
     * @return the {@code Xft.dpi} value, or null when missing
     */
    static Double parseXftDpi(String xrdbOutput)
    {
        if (xrdbOutput == null) {
            return null;
        }
        Matcher m = XFT_DPI.matcher(xrdbOutput);
        if (!m.find()) {
            return null;
        }
        try {
            return Double.valueOf(m.group(1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * @param dpi an {@code Xft.dpi} value
     * @return the integer scale (96 dpi = 1), at least 1
     */
    static int scaleForDpi(double dpi)
    {
        if (!(dpi > 0) || Double.isInfinite(dpi)) {
            return 1;
        }
        return (int) Math.max(1, Math.round(dpi / 96.0));
    }

    /**
     * Reads the {@code uiScale} element directly under the {@code settings} root.
     *
     * @param settingsXml content of settings.xml
     * @return the normalized setting; {@code auto} when missing, invalid or unreadable
     */
    static String readSettingValue(InputStream settingsXml)
    {
        try {
            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            XMLStreamReader reader = factory.createXMLStreamReader(settingsXml);
            try {
                int depth = 0;
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        depth++;
                        if (depth == 2 && "uiScale".equals(reader.getLocalName())) {
                            return normalizeSetting(reader.getElementText());
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT) {
                        depth--;
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException | RuntimeException ex) {
            return SETTING_AUTO;
        }
        return SETTING_AUTO;
    }

    /**
     * @param value a setting value
     * @return {@code 100}, {@code 200} or {@code auto} (anything else)
     */
    public static String normalizeSetting(String value)
    {
        if (value == null) {
            return SETTING_AUTO;
        }
        String v = value.trim();
        if (SETTING_100.equals(v) || SETTING_200.equals(v)) {
            return v;
        }
        return SETTING_AUTO;
    }

    private static String formatDpi(double dpi)
    {
        return dpi == Math.rint(dpi) ? Long.toString((long) dpi) : Double.toString(dpi);
    }

    /**
     * Runs {@code xrdb -query}.
     *
     * @return its stdout, or null when it can't be run, fails or times out
     */
    private static String runXrdbQuery()
    {
        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder("xrdb", "-query");
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            pb.redirectInput(ProcessBuilder.Redirect.from(new File("/dev/null")));
            process = pb.start();
            final Process p = process;
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            Thread reader = new Thread(() -> {
                try (InputStream in = p.getInputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        synchronized (out) {
                            out.write(buf, 0, n);
                        }
                    }
                } catch (IOException ex) {
                    // ignore; the process result decides
                }
            }, "xrdb-reader");
            reader.setDaemon(true);
            reader.start();
            if (!process.waitFor(XRDB_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return null;
            }
            reader.join(XRDB_TIMEOUT_MS);
            if (process.exitValue() != 0) {
                return null;
            }
            synchronized (out) {
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException ex) {
            return null;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            return null;
        }
    }

}
