package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

/**
 * Anonymní statistiky používání: jen počty akcí (uložení, animace, exporty...).
 * <p>
 * Počty běžícího sezení se drží v paměti a při ukončení aplikace se přičtou do souboru
 * {@code (user.home)/.psdiagram/usage.properties} (pod zámkem souboru, protože může běžet víc instancí najednou).
 * {@code LaunchPing} je hned pošle na server (požadavek při zavření): před odesláním je ze souboru vezme
 * ({@link #claimStored}) a když se odeslání nepovede, vrátí je zpět ({@link #restore}); ty pak pošle příští spuštění.
 * Když uživatel statistiky vypne, nic se nepočítá ani neukládá a uložené počty se smažou.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class UsageStats
{

    public static final String MINUTES = "u_min";
    public static final String SESSIONS = "u_ses";
    public static final String SAVE = "u_save";
    /** spuštění animačního režimu (= počet "běhů" animace) */
    public static final String ANIMATION = "u_anim";
    // ovládání animace: počet běhů animace, v nichž bylo dané ovládání použito (nejvýš 1× za běh)
    public static final String RUN_PLAY = "u_play";
    public static final String RUN_PAUSE = "u_pause";
    public static final String RUN_NEXT = "u_next";
    public static final String RUN_PREVIOUS = "u_prev";
    public static final String RUN_FAST_FORWARD = "u_ffwd";
    public static final String RUN_STOP = "u_stop";
    public static final String RUN_BREAKPOINT = "u_bp";
    public static final String IMPORT_PASCAL = "u_impP";
    public static final String IMPORT_JAVA = "u_impJ";
    public static final String EXPORT_PASCAL = "u_expP";
    public static final String EXPORT_JAVA = "u_expJ";
    public static final String EXPORT_IMAGE = "u_img";
    public static final String EXPORT_PDF = "u_pdf";

    /** všechny klíče v pořadí, v jakém se posílají */
    public static final String[] KEYS = {MINUTES, SESSIONS, SAVE, ANIMATION, RUN_PLAY, RUN_PAUSE, RUN_NEXT,
        RUN_PREVIOUS, RUN_FAST_FORWARD, RUN_STOP, RUN_BREAKPOINT, IMPORT_PASCAL, IMPORT_JAVA, EXPORT_PASCAL,
        EXPORT_JAVA, EXPORT_IMAGE, EXPORT_PDF};

    private static final File FILE = new File(SettingsHolder.WORKING_DIR, "usage.properties");
    private static final Map<String, Long> session = new TreeMap<>();
    private static final long sessionStart = System.currentTimeMillis();

    private UsageStats()
    {
    }

    private static boolean enabled()
    {
        return SettingsHolder.settings.isSendStatistics();
    }

    /**
     * Započítá jednu akci tohoto sezení (nic, když jsou statistiky vypnuté).
     */
    public static synchronized void count(String key)
    {
        if (enabled()) {
            session.merge(key, 1L, Long::sum);
        }
    }

    /**
     * Při ukončení aplikace: přičte počty tohoto sezení (včetně délky v minutách) do souboru.
     */
    public static synchronized void flushSession()
    {
        if (!enabled()) {
            return;
        }
        long minutes = (System.currentTimeMillis() - sessionStart + 59_999) / 60_000;
        session.merge(MINUTES, minutes, Long::sum);
        session.merge(SESSIONS, 1L, Long::sum);
        final Map<String, Long> toAdd = new TreeMap<>(session);
        session.clear();
        update(stored -> add(stored, toAdd, 1));
    }

    /**
     * Před odesláním: vezme uložené počty ze souboru (soubor zůstane prázdný), takže je jiná instance nemůže poslat
     * podruhé. Nepovede-li se odeslání, vrátí je {@link #restore}.
     *
     * @return uložené počty (prázdné, když nic není nebo jsou statistiky vypnuté; soubor se pak nevytváří)
     */
    public static synchronized Map<String, Long> claimStored()
    {
        final Map<String, Long> result = new TreeMap<>();
        if (!enabled() || !FILE.exists()) {
            return result;
        }
        update(stored -> {
            result.putAll(stored);
            return new TreeMap<>();
        });
        return result;
    }

    /**
     * Po neúspěšném odeslání vrátí počty z {@link #claimStored} do souboru (mezitím mohla jiná instance přičíst
     * další). Když uživatel statistiky mezitím vypnul, počty zahodí.
     */
    public static synchronized void restore(final Map<String, Long> claimed)
    {
        if (!enabled() || claimed.isEmpty()) {
            return;
        }
        update(stored -> add(stored, claimed, 1));
    }

    /**
     * Při vypnutí statistik: zahodí počty tohoto sezení i uložené počty.
     */
    public static synchronized void clear()
    {
        session.clear();
        if (FILE.exists() && !FILE.delete()) {
            update(stored -> new TreeMap<>());
        }
    }

    static Map<String, Long> add(Map<String, Long> base, Map<String, Long> delta, int sign)
    {
        Map<String, Long> out = new TreeMap<>(base);
        for (Map.Entry<String, Long> e : delta.entrySet()) {
            long v = out.getOrDefault(e.getKey(), 0L) + sign * e.getValue();
            if (v > 0) {
                out.put(e.getKey(), v);
            } else {
                out.remove(e.getKey());
            }
        }
        return out;
    }

    /**
     * Přečte soubor, změní ho a zapíše zpět, celé pod zámkem souboru.
     */
    private static void update(UnaryOperator<Map<String, Long>> change)
    {
        if (!SettingsHolder.WORKING_DIR.exists() && !SettingsHolder.WORKING_DIR.mkdirs()) {
            return;
        }
        try (RandomAccessFile raf = new RandomAccessFile(FILE, "rw");
                FileChannel channel = raf.getChannel();
                FileLock lock = channel.lock()) {
            byte[] bytes = new byte[(int) Math.min(channel.size(), 64 * 1024)];
            channel.read(ByteBuffer.wrap(bytes), 0);
            Map<String, Long> before = parse(bytes);
            Map<String, Long> after = change.apply(before);
            if (!after.equals(before)) {
                byte[] out = format(after);
                channel.truncate(0);
                channel.write(ByteBuffer.wrap(out), 0);
            }
        } catch (IOException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    private static Map<String, Long> parse(byte[] bytes) throws IOException
    {
        Properties p = new Properties();
        p.load(new ByteArrayInputStream(bytes));
        Map<String, Long> out = new TreeMap<>();
        for (String key : KEYS) {
            String v = p.getProperty(key);
            if (v != null) {
                try {
                    long n = Long.parseLong(v.trim());
                    if (n > 0) {
                        out.put(key, n);
                    }
                } catch (NumberFormatException ex) {
                    // poškozená hodnota: zahodit
                }
            }
        }
        return out;
    }

    private static byte[] format(Map<String, Long> values)
    {
        StringBuilder sb = new StringBuilder("# PS Diagram usage statistics (action counts only), sent when the app closes or at the next launch\n");
        for (Map.Entry<String, Long> e : values.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

}
