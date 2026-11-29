package cz.miroslavbartyzal.psdiagram.app.global;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UiScaleTest
{

    private static final String LINUX = "Linux";
    private static final String XRDB_192 = "*customization:\t-color\nXft.antialias:\t1\nXft.dpi:\t192\nXft.hinting:\t1\n";
    private static final String XRDB_96 = "Xft.antialias:\t1\nXft.dpi:\t96\n";

    private static Map<String, String> env(String... kv)
    {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    private static Supplier<String> xrdb(String output)
    {
        return () -> output;
    }

    private static String setting(String xml)
    {
        return UiScale.readSettingValue(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    // --- parsing xrdb -query output ---

    @Test
    public void parsesNormalXftDpi()
    {
        assertEquals(192.0, UiScale.parseXftDpi(XRDB_192), 0.0);
    }

    @Test
    public void parsesFractionalXftDpi()
    {
        assertEquals(120.5, UiScale.parseXftDpi("Xft.dpi: 120.5\n"), 0.0);
    }

    @Test
    public void missingXftDpiIsNull()
    {
        assertNull(UiScale.parseXftDpi("Xft.antialias:\t1\nXft.hinting:\t1\n"));
        assertNull(UiScale.parseXftDpi(""));
        assertNull(UiScale.parseXftDpi(null));
    }

    @Test
    public void garbageXftDpiIsNull()
    {
        assertNull(UiScale.parseXftDpi("Xft.dpi:\tabc\n"));
        assertNull(UiScale.parseXftDpi("Xft.dpi:\t192px\n"));
        assertNull(UiScale.parseXftDpi("MyXft.dpi:\t192\n"));
    }

    // --- rounding ---

    @Test
    public void roundsDpiToIntegerScale()
    {
        assertEquals(1, UiScale.scaleForDpi(96));
        assertEquals(1, UiScale.scaleForDpi(120));
        assertEquals(2, UiScale.scaleForDpi(144));
        assertEquals(2, UiScale.scaleForDpi(192));
        assertEquals(3, UiScale.scaleForDpi(288));
        assertEquals(1, UiScale.scaleForDpi(0));
        assertEquals(1, UiScale.scaleForDpi(-96));
        assertEquals(1, UiScale.scaleForDpi(Double.NaN));
    }

    // --- precedence ---

    @Test
    public void sysPropOverridesEverything()
    {
        UiScale.Decision d = UiScale.decide("1", null, env("GDK_SCALE", "2", "DISPLAY", ":0"), "200", LINUX,
                xrdb(XRDB_192));
        assertNull(d.scale);
        assertTrue(d.reason.startsWith("override"));
    }

    @Test
    public void uiScaleEnabledSysPropIsRespected()
    {
        UiScale.Decision d = UiScale.decide(null, "false", env("DISPLAY", ":0"), "auto", LINUX, xrdb(XRDB_192));
        assertNull(d.scale);
        assertTrue(d.reason.startsWith("override"));
    }

    @Test
    public void envOverridesSettingAndAuto()
    {
        for (String var : new String[]{"GDK_SCALE", "J2D_UISCALE"}) {
            UiScale.Decision d = UiScale.decide(null, null, env(var, "1", "DISPLAY", ":0"), "200", LINUX,
                    xrdb(XRDB_192));
            assertNull(var, d.scale);
            assertTrue(var, d.reason.contains(var));
        }
    }

    @Test
    public void emptyEnvValueIsNotAnOverride()
    {
        UiScale.Decision d = UiScale.decide(null, null, env("GDK_SCALE", "", "DISPLAY", ":0"), "auto", LINUX,
                xrdb(XRDB_192));
        assertEquals(Integer.valueOf(2), d.scale);
    }

    @Test
    public void settingOverridesAuto()
    {
        assertEquals(Integer.valueOf(1),
                UiScale.decide(null, null, env("DISPLAY", ":0"), "100", LINUX, xrdb(XRDB_192)).scale);
        assertEquals(Integer.valueOf(2),
                UiScale.decide(null, null, env("DISPLAY", ":0"), "200", LINUX, xrdb(XRDB_96)).scale);
    }

    @Test
    public void settingAppliesOnAnyOs()
    {
        assertEquals(Integer.valueOf(2),
                UiScale.decide(null, null, Collections.emptyMap(), "200", "Windows 11", xrdb(null)).scale);
    }

    @Test
    public void autoUsesXftDpiOnLinux()
    {
        UiScale.Decision d = UiScale.decide(null, null, env("DISPLAY", ":0"), "auto", LINUX, xrdb(XRDB_192));
        assertEquals(Integer.valueOf(2), d.scale);
        assertEquals("auto: Xft.dpi 192 -> 2", d.reason);
        assertEquals(Integer.valueOf(1),
                UiScale.decide(null, null, env("DISPLAY", ":0"), "auto", LINUX, xrdb(XRDB_96)).scale);
    }

    @Test
    public void autoIsNoOpOutsideLinux()
    {
        AtomicBoolean called = new AtomicBoolean();
        Supplier<String> spy = () -> {
            called.set(true);
            return XRDB_192;
        };
        for (String os : new String[]{"Windows 11", "Mac OS X"}) {
            assertNull(os, UiScale.decide(null, null, env("DISPLAY", ":0"), "auto", os, spy).scale);
        }
        assertFalse("xrdb must not run outside Linux", called.get());
    }

    @Test
    public void autoNeedsDisplay()
    {
        assertNull(UiScale.decide(null, null, Collections.emptyMap(), "auto", LINUX, xrdb(XRDB_192)).scale);
    }

    @Test
    public void autoFallsBackWhenXrdbFailsOrHasNoDpi()
    {
        assertNull(UiScale.decide(null, null, env("DISPLAY", ":0"), "auto", LINUX, xrdb(null)).scale);
        assertNull(UiScale.decide(null, null, env("DISPLAY", ":0"), "auto", LINUX, xrdb("Xft.hinting:\t1\n")).scale);
    }

    // --- reading the setting from settings.xml ---

    @Test
    public void readsSettingFromXml()
    {
        assertEquals("200", setting("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<settings>\n    <fps>25</fps>\n    <uiScale>200</uiScale>\n</settings>\n"));
        assertEquals("100", setting("<settings><uiScale> 100 </uiScale></settings>"));
    }

    @Test
    public void missingSettingIsAuto()
    {
        assertEquals("auto", setting("<settings><fps>25</fps></settings>"));
    }

    @Test
    public void invalidSettingIsAuto()
    {
        assertEquals("auto", setting("<settings><uiScale>150</uiScale></settings>"));
        assertEquals("auto", setting("<settings><uiScale></uiScale></settings>"));
        assertEquals("auto", setting("not xml at all"));
        assertEquals("auto", setting("<settings><uiScale>200"));
    }

    @Test
    public void nestedUiScaleElementIsIgnored()
    {
        assertEquals("auto", setting("<settings><other><uiScale>200</uiScale></other></settings>"));
    }

}
