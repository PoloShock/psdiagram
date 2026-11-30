package cz.miroslavbartyzal.psdiagram.app.network;

import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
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
 * Ping serveru při spuštění aplikace (počítadlo spuštění na psdiagram.cz).
 * <p>
 * Request ({@code Accept: Date} + User-Agent {@code psdiagram-<verze>(<build>)}) server i měsíční report poznají
 * jako spuštění aplikace. Nese hlavičku {@code psdiagram-info} (jako query string,
 * schéma {@code v=1}): náhodné ID instalace, hash názvu počítače, OS, Javu a obrazovku. Když uživatel statistiky
 * vypne, posílá se jen verze a {@code v=1&stats=off}.
 * <p>
 * Počty akcí ({@link UsageStats}) jdou zvlášť na {@code POST /usage}: při zavření aplikace, a co se tehdy nepovedlo,
 * po příštím pingu při spuštění.
 * <p>
 * Ping běží na pozadí (nezdržuje start aplikace) a jen jednou za běh JVM.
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
     * Spustí ping (nejvýš jednou za běh). Volat z EDT po vytvoření hlavního okna.
     *
     * @param openedWithFile true, byla-li aplikace spuštěna se souborem diagramu (např. dvojklikem)
     */
    public static void start(boolean openedWithFile)
    {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        // nastavení a AWT jen tady na EDT; síť a čtení souboru až na pozadí
        final boolean statsOn = SettingsHolder.settings.isSendStatistics();
        final Map<String, String> fields = new LinkedHashMap<>();
        String lastRun = SettingsHolder.settings.getLastRunVersion();
        if (!SettingsHolder.PSDIAGRAM_VERSION.equals(lastRun)) {
            SettingsHolder.settings.setLastRunVersion(SettingsHolder.PSDIAGRAM_VERSION);
        }
        if (statsOn) {
            fields.put("id", SettingsHolder.settings.getInstallId());
            fields.putAll(environment());
            fields.put("ui", SettingsHolder.settings.getUiScale());
            if (SettingsHolder.SETTINGS_WERE_NEW) {
                fields.put("first", "1");
            } else if (!SettingsHolder.PSDIAGRAM_VERSION.equals(lastRun)) {
                fields.put("upd", lastRun == null ? "old" : lastRun); // "old" = předchozí verze neznámá
            }
            if (openedWithFile) {
                fields.put("file", "1");
            }
        }

        Thread thread = new Thread(() -> {
            if (statsOn) {
                String pc = pcHash(hostname());
                if (pc != null) {
                    fields.put("pc", pc);
                }
            }
            ping(SettingsHolder.PSDIAGRAM_SERVER, buildInfo(statsOn, fields), TIMEOUT_MS);
            if (statsOn) {
                sendUsage(LAUNCH_USAGE_TIMEOUT_MS, false); // counts the last close couldn't send (fallback)
            }
        }, "PSD launch ping");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Při zavírání aplikace (okna jsou už skrytá, volat mimo EDT, pak {@code System.exit}): pošle počty akcí, které
     * {@link UsageStats#flushSession()} právě uložil, aby dorazily hned a ne až při příštím spuštění. Posílá-li zrovna
     * vlákno pingu, počká na něj. Nepovede-li se to, počty zůstanou uložené a pošle je příští spuštění. Se
     * statistikami vypnutými nebo bez počtů neposílá nic.
     */
    public static void sendUsageOnClose()
    {
        closing = true;
        if (!SettingsHolder.settings.isSendStatistics()) {
            return;
        }
        sendUsage(CLOSE_TIMEOUT_MS, true);
    }

    /**
     * Před ukončením aplikace bez {@link #sendUsageOnClose()} (např. aktualizace): žádné další odesílání nezačne a
     * počká se (nejvýš {@code maxMs}), než doběhne právě probíhající, aby ho ukončení nepřerušilo.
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
     * Vezme uložené počty akcí ze souboru a pošle je na {@code POST /usage}; když je server nepotvrdí, vrátí je zpět.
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
     * Sestaví hodnotu hlavičky {@code psdiagram-info} pingu při spuštění.
     *
     * @param statsOn false = statistiky vypnuté: jen schéma a {@code stats=off}
     * @param fields údaje o prostředí (pořadí se zachová; prázdné hodnoty se vynechají)
     */
    static String buildInfo(boolean statsOn, Map<String, String> fields)
    {
        StringBuilder sb = new StringBuilder("v=").append(SCHEMA);
        if (!statsOn) {
            return sb.append("&stats=off").toString();
        }
        for (Map.Entry<String, String> e : fields.entrySet()) {
            if (e.getValue() != null && !e.getValue().isEmpty()) {
                sb.append('&').append(e.getKey()).append('=').append(encode(e.getValue()));
            }
        }
        return sb.toString();
    }

    /**
     * Sestaví tělo {@code POST /usage}: schéma, ID instalace a nenulové počty akcí v pořadí {@link UsageStats#KEYS}.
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
     * Stejný hash názvu počítače, jaký používá server a měsíční report: prvních 10 hex znaků SHA-1 z názvu malými
     * písmeny.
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

    private static Map<String, String> environment()
    {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("os", System.getProperty("os.name"));
        env.put("osv", System.getProperty("os.version"));
        env.put("arch", System.getProperty("os.arch"));
        env.put("jvm", System.getProperty("sun.arch.data.model"));
        env.put("java", System.getProperty("java.version"));
        env.put("jvend", System.getProperty("java.vendor"));
        env.put("jre", isBundledJre() ? "bundled" : "system");
        env.put("loc", Locale.getDefault().toLanguageTag());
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
            // bez údajů o obrazovce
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
     * Ping při spuštění: GET s hlavičkou {@code psdiagram-info}.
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
     * @return true, když server odpověděl HTTP 200 s potvrzením {@code psdiagram-usage: ok} (jiná odpověď 200, např.
     * přihlašovací stránka školní sítě nebo server bez {@code /usage}, se za odeslání nepočítá)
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
