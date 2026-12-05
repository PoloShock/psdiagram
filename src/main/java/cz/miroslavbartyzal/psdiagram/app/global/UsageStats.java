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
 * Usage statistics: only counts of actions (saves, animations, exports...).
 * <p>
 * The counts of the running session are kept in memory, and when the app closes they are added to the file
 * {@code (user.home)/.psdiagram/usage.properties} (under a file lock, because several instances can run at once).
 * {@code LaunchPing} sends them to the server right away (a request on close): before sending, it takes them out of the
 * file ({@link #claimStored}), and when the send fails, it puts them back ({@link #restore}); the next launch then sends them.
 * When the user turns the usage statistics off, nothing is counted or stored, and the stored counts are deleted (the
 * launch ping is not affected).
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class UsageStats
{

    public static final String MINUTES = "u_min";
    public static final String SESSIONS = "u_ses";
    public static final String SAVE = "u_save";
    /** start of the animation mode (= the number of animation "runs") */
    public static final String ANIMATION = "u_anim";
    // animation controls: the number of animation runs in which the control was used (at most once per run)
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

    /** all the keys, in the order they are sent in */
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
        return SettingsHolder.settings.isSendUsageStats();
    }

    /**
     * Counts one action of this session (nothing when the statistics are off).
     */
    public static synchronized void count(String key)
    {
        if (enabled()) {
            session.merge(key, 1L, Long::sum);
        }
    }

    /**
     * When the app closes: adds the counts of this session (including its length in minutes) to the file.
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
     * Before sending: takes the stored counts from the file (the file stays empty), so another instance can't send them
     * a second time. If the send fails, {@link #restore} puts them back.
     *
     * @return the stored counts (empty when there are none or the statistics are off; the file isn't created then)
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
     * After a failed send, puts the counts from {@link #claimStored} back into the file (another instance may have added
     * more in the meantime). If the user turned the statistics off in the meantime, the counts are dropped.
     */
    public static synchronized void restore(final Map<String, Long> claimed)
    {
        if (!enabled() || claimed.isEmpty()) {
            return;
        }
        update(stored -> add(stored, claimed, 1));
    }

    /**
     * When the usage statistics are turned off: drops the counts of this session and the stored counts.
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
     * Reads the file, changes it and writes it back, all under the file lock.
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
                    // corrupted value: drop it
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
