package cz.miroslavbartyzal.psdiagram.app.network;

import cz.miroslavbartyzal.psdiagram.app.global.UsageStatsTestAccess;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Assert;
import org.junit.Test;

/**
 * The {@code psdiagram-info} header of the launch ping. Only pure functions are tested here (no network and no
 * writes to the user's ~/.psdiagram).
 */
public class LaunchPingTest
{

    @Test
    public void usageOffKeepsLaunchFieldsAndAddsFlag()
    {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", "abc");
        fields.put("os", "Windows 11");
        fields.put("usage", "off");
        Assert.assertEquals("v=1&id=abc&os=Windows+11&usage=off", LaunchPing.buildInfo(fields));
    }

    @Test
    public void fieldsAreEncodedInOrderAndEmptyOnesSkipped()
    {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", "1b2c");
        fields.put("os", "Windows 11");
        fields.put("osv", "");
        fields.put("jre", null);
        fields.put("loc", "cs-CZ");
        fields.put("jvend", "a&b=c");
        Assert.assertEquals("v=1&id=1b2c&os=Windows+11&loc=cs-CZ&jvend=a%26b%3Dc",
                LaunchPing.buildInfo(fields));
    }

    @Test
    public void usageBodyHasIdAndCountersInKeyOrderWithoutZeros()
    {
        Map<String, Long> usage = new TreeMap<>();
        usage.put("u_pdf", 1L);
        usage.put("u_min", 42L);
        usage.put("u_save", 0L);
        usage.put("u_ses", 2L);
        usage.put("u_bp", 1L);
        usage.put("u_ffwd", 1L);
        usage.put("u_anim", 2L);
        usage.put("u_play", 1L);
        usage.put("u_next", 1L);
        Assert.assertEquals("v=1&id=x&u_min=42&u_ses=2&u_anim=2&u_play=1&u_next=1&u_ffwd=1&u_bp=1&u_pdf=1",
                LaunchPing.buildUsage("x", usage));
    }

    @Test
    public void windowsArchIsTheSystemsNotTheJvms()
    {
        // the bundled 32-bit JRE on 64-bit Windows (Intel/AMD and ARM)
        Assert.assertEquals("amd64", LaunchPing.windowsArch("AMD64", "x86"));
        Assert.assertEquals("arm64", LaunchPing.windowsArch("ARM64", "x86"));
        // a JVM of the system's own architecture: no PROCESSOR_ARCHITEW6432
        Assert.assertEquals("x86", LaunchPing.windowsArch(null, "x86"));
        Assert.assertEquals("amd64", LaunchPing.windowsArch(" ", "AMD64"));
        Assert.assertEquals("ia64", LaunchPing.windowsArch(null, "IA64"));
        Assert.assertEquals("amd64", LaunchPing.windowsArch(null, "AMD64 &=;|"));
        Assert.assertNull(LaunchPing.windowsArch(null, null));
        Assert.assertNull(LaunchPing.windowsArch(null, "&;"));
    }

    @Test
    public void pcHashMatchesTheServerAndTheReport()
    {
        // the same value as the web's PsdInfoParserTest and psd_monthly_report.pc_id()
        Assert.assertEquals("e0c8dd064a", LaunchPing.pcHash(" UCEBNA-PC05 "));
        Assert.assertNull(LaunchPing.pcHash("  "));
        Assert.assertNull(LaunchPing.pcHash(null));
    }

    @Test
    public void sentCountersAreSubtractedAndOthersKept()
    {
        Map<String, Long> stored = new TreeMap<>();
        stored.put("u_save", 5L);
        stored.put("u_min", 10L);
        Map<String, Long> sent = new TreeMap<>();
        sent.put("u_save", 5L);
        sent.put("u_min", 7L);
        Map<String, Long> expected = new TreeMap<>();
        expected.put("u_min", 3L); // another instance added 3 minutes meanwhile; u_save fully sent -> removed
        Assert.assertEquals(expected, UsageStatsTestAccess.add(stored, sent, -1));
        Assert.assertEquals(stored, UsageStatsTestAccess.add(new TreeMap<>(), stored, 1));
    }

}
