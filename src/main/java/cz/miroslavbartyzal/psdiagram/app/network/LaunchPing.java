package cz.miroslavbartyzal.psdiagram.app.network;

import cz.miroslavbartyzal.psdiagram.app.global.LauncherStatus;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage;
import cz.miroslavbartyzal.psdiagram.app.global.UsageStats;
import java.awt.DisplayMode;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Server ping on application launch (the launch counter on psdiagram.cz).
 * <p>
 * The server and the monthly report recognise the request ({@code Accept: Date} + User-Agent {@code psdiagram-<version>(<build>)})
 * as an application launch. It carries the {@code psdiagram-info} header (as a query string,
 * schema {@code v=1}): a random installation ID, the computer-name hash, OS, Java and screen. It is sent on every launch.
 * <p>
 * The action counts ({@link UsageStats}) go separately to {@code POST /usage}: when the app closes, and whatever failed then
 * goes after the next launch ping. The user can turn only these off in the settings; the launch ping then carries
 * {@code usage=off}.
 * <p>
 * The ping runs in the background (it doesn't delay the app start) and only once per JVM run.
 *
 * @author Miroslav Bartyzal
 */
public final class LaunchPing
{

    static final String INFO_HEADER = "psdiagram-info";
    static final String SCHEMA = "1";
    /** the response header with which {@code POST /usage} confirms it stored the counts */
    static final String USAGE_CONFIRM_HEADER = "psdiagram-usage";
    private static final int TIMEOUT_MS = 15000;
    private static final int LAUNCH_USAGE_TIMEOUT_MS = 5000;
    // the app is already hidden; the close waits for a running launch send (<= 5 s + 5 s), then this connect + read
    // (DNS resolution is not covered by these timeouts)
    private static final int CLOSE_TIMEOUT_MS = 3000;
    private static final AtomicBoolean started = new AtomicBoolean(false);
    // one send at a time: the counts are taken out of the file for the request, so exit must not cut a send short
    private static final ReentrantLock sendLock = new ReentrantLock();
    // set when the app starts closing: from then on only the close sends (the JVM exits right after it)
    private static volatile boolean closing = false;

    private LaunchPing()
    {
    }

    /**
     * Starts the ping (at most once per run). Call it from the EDT after the main window is created.
     *
     * @param openedWithFile true if the app was started with a flowchart file (e.g. by double-clicking it)
     */
    public static void start(boolean openedWithFile)
    {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        // settings and AWT only here on the EDT; network and file reading in the background
        final boolean usageOn = SettingsHolder.settings.isSendUsageStats();
        final Map<String, String> fields = new LinkedHashMap<>();
        String lastRun = SettingsHolder.settings.getLastRunVersion();
        if (!SettingsHolder.PSDIAGRAM_VERSION.equals(lastRun)) {
            SettingsHolder.settings.setLastRunVersion(SettingsHolder.PSDIAGRAM_VERSION);
        }
        fields.put("id", SettingsHolder.settings.getInstallId());
        fields.putAll(environment());
        fields.put("ui", SettingsHolder.settings.getUiScale());
        if (SettingsHolder.SETTINGS_WERE_NEW) {
            fields.put("first", "1");
        } else if (!SettingsHolder.PSDIAGRAM_VERSION.equals(lastRun)) {
            fields.put("upd", lastRun == null ? "old" : lastRun); // "old" = previous version unknown
        }
        if (openedWithFile) {
            fields.put("file", "1");
        }
        if (!usageOn) {
            fields.put("usage", "off");
        }

        Thread thread = new Thread(() -> {
            String pc = pcHash(hostname());
            if (pc != null) {
                fields.put("pc", pc);
            }
            ping(SettingsHolder.PSDIAGRAM_SERVER, buildInfo(fields), TIMEOUT_MS);
            if (usageOn) {
                sendUsage(LAUNCH_USAGE_TIMEOUT_MS, false); // counts the last close couldn't send (fallback)
            }
        }, "PSD launch ping");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * When the app closes (the windows are already hidden; call it off the EDT, then {@code System.exit}): sends the action counts that
     * {@link UsageStats#flushSession()} just stored, so they arrive right away and not only at the next launch. If the ping
     * thread is sending right now, it waits for it. If the send fails, the counts stay stored and the next launch sends them. With
     * the usage statistics off, or without counts, it sends nothing.
     */
    public static void sendUsageOnClose()
    {
        closing = true;
        if (!SettingsHolder.settings.isSendUsageStats()) {
            return;
        }
        sendUsage(CLOSE_TIMEOUT_MS, true);
    }

    /**
     * Before the app exits without {@link #sendUsageOnClose()} (e.g. an update): no further send starts, and
     * it waits (at most {@code maxMs}) for the one in progress to finish, so that the exit doesn't cut it short.
     */
    public static void awaitIdle(long maxMs)
    {
        closing = true;
        try {
            if (sendLock.tryLock(maxMs, TimeUnit.MILLISECONDS)) {
                sendLock.unlock();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Takes the stored action counts from the file and sends them to {@code POST /usage}; when the server doesn't confirm them, it puts them back.
     */
    private static void sendUsage(int timeoutMs, boolean onClose)
    {
        sendLock.lock();
        try {
            if (closing && !onClose) {
                return; // the close sends them; this thread would be killed by System.exit mid-request
            }
            Map<String, Long> usage = UsageStats.claimStored();
            if (usage.isEmpty()) {
                return;
            }
            boolean sent = false;
            try {
                String body = buildUsage(SettingsHolder.settings.getInstallId(), usage);
                sent = post(SettingsHolder.PSDIAGRAM_SERVER + "/usage", body, timeoutMs);
            } finally {
                if (!sent) {
                    UsageStats.restore(usage);
                }
            }
        } finally {
            sendLock.unlock();
        }
    }

    /**
     * Builds the value of the {@code psdiagram-info} header of the launch ping.
     *
     * @param fields data about the environment (the order is kept; empty values are left out)
     */
    static String buildInfo(Map<String, String> fields)
    {
        StringBuilder sb = new StringBuilder("v=").append(SCHEMA);
        for (Map.Entry<String, String> e : fields.entrySet()) {
            if (e.getValue() != null && !e.getValue().isEmpty()) {
                sb.append('&').append(e.getKey()).append('=').append(encode(e.getValue()));
            }
        }
        return sb.toString();
    }

    /**
     * Builds the body of {@code POST /usage}: the schema, the installation ID and the non-zero action counts in the order of {@link UsageStats#KEYS}.
     */
    static String buildUsage(String installId, Map<String, Long> usage)
    {
        StringBuilder sb = new StringBuilder("v=").append(SCHEMA).append("&id=").append(encode(installId));
        for (String key : UsageStats.KEYS) {
            Long n = usage.get(key);
            if (n != null && n > 0) {
                sb.append('&').append(key).append('=').append(n);
            }
        }
        return sb.toString();
    }

    /**
     * The same computer-name hash that the server and the monthly report use: the first 10 hex characters of SHA-1 of the
     * lower-case name.
     */
    static String pcHash(String hostname)
    {
        if (hostname == null || hostname.trim().isEmpty()) {
            return null;
        }
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(
                    hostname.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                sb.append(String.format("%02x", d[i] & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            return null;
        }
    }

    private static String hostname()
    {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (IOException | RuntimeException ex) {
            String name = System.getenv("COMPUTERNAME");
            return name != null ? name : System.getenv("HOSTNAME");
        }
    }

    /**
     * The architecture of Windows itself, which {@code os.arch} doesn't give (that is the JVM's: a 32-bit JVM says x86
     * on 64-bit Windows too).
     *
     * @param w6432 {@code PROCESSOR_ARCHITEW6432}: set only in a 32-bit process on 64-bit Windows (AMD64 or ARM64)
     * @param arch {@code PROCESSOR_ARCHITECTURE}: the process's own architecture (x86, AMD64, ARM64)
     * @return e.g. "amd64", "x86", "arm64" (lower case, letters, digits and '_' only), or null when unknown
     */
    static String windowsArch(String w6432, String arch)
    {
        String value = w6432 != null && !w6432.trim().isEmpty() ? w6432 : arch;
        if (value == null) {
            return null;
        }
        value = value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        return value.isEmpty() ? null : value;
    }

    private static Map<String, String> environment()
    {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("os", System.getProperty("os.name"));
        env.put("osv", System.getProperty("os.version"));
        env.put("arch", System.getProperty("os.arch"));
        env.put("jvm", System.getProperty("sun.arch.data.model"));
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            env.put("osarch", windowsArch(System.getenv("PROCESSOR_ARCHITEW6432"),
                    System.getenv("PROCESSOR_ARCHITECTURE")));
        }
        env.put("java", System.getProperty("java.version"));
        env.put("jvend", System.getProperty("java.vendor"));
        env.put("jre", isBundledJre() ? "bundled" : "system");
        env.put("exe", LauncherStatus.current()); // left out when PS Diagram.exe works
        env.put("loc", Locale.getDefault().toLanguageTag());
        env.put("lang", UiLanguage.current().code());
        if (UiLanguage.isChosenByUser()) {
            env.put("langset", "1");
        }
        try {
            if (!GraphicsEnvironment.isHeadless()) {
                GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
                DisplayMode mode = screen.getDisplayMode();
                if (mode != null) {
                    env.put("scr", mode.getWidth() + "x" + mode.getHeight());
                }
                double scale = screen.getDefaultConfiguration().getDefaultTransform().getScaleX();
                env.put("scale", String.valueOf(Math.round(scale * 100)));
            }
        } catch (RuntimeException ex) {
            // without screen data
        }
        return env;
    }

    private static boolean isBundledJre()
    {
        try {
            String javaHome = new File(System.getProperty("java.home")).getCanonicalPath();
            String bundled = new File(SettingsHolder.MY_DIR, "jre").getCanonicalPath();
            return javaHome.equals(bundled) || javaHome.startsWith(bundled + File.separator);
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }

    private static String encode(String value)
    {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String version()
    {
        return SettingsHolder.PSDIAGRAM_VERSION + "(" + SettingsHolder.PSDIAGRAM_BUILD_NUMBER + ")";
    }

    /**
     * Launch ping: a GET with the {@code psdiagram-info} header.
     */
    private static void ping(String server, String info, int timeoutMs)
    {
        try {
            URLConnection conn = new URL(server).openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestProperty("accept", "Date");
            conn.setRequestProperty("user-agent", "psdiagram-" + version());
            conn.setRequestProperty("psdiagram-version", version());
            conn.setRequestProperty(INFO_HEADER, info);
            if (conn instanceof HttpURLConnection) {
                ((HttpURLConnection) conn).getResponseCode();
            } else {
                conn.connect();
            }
        } catch (IOException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    /**
     * @return true when the server answered HTTP 200 with the confirmation {@code psdiagram-usage: ok} (any other 200 answer, e.g.
     * the login page of a school network or a server without {@code /usage}, doesn't count as sent)
     */
    private static boolean post(String url, String body, int timeoutMs)
    {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("user-agent", "psdiagram-" + version());
            conn.setRequestProperty("content-type", "application/x-www-form-urlencoded; charset=UTF-8");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(bytes.length);
            try (java.io.OutputStream out = conn.getOutputStream()) {
                out.write(bytes);
            }
            return conn.getResponseCode() == HttpURLConnection.HTTP_OK
                    && "ok".equals(conn.getHeaderField(USAGE_CONFIRM_HEADER));
        } catch (IOException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
            return false;
        }
    }

}
