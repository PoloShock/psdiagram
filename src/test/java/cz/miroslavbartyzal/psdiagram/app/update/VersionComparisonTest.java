package cz.miroslavbartyzal.psdiagram.app.update;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Assert;
import org.junit.Test;

public class VersionComparisonTest
{

    private static final List<String> PUBLISHED = Arrays.asList("1.1", "1.1.8", "1.2", "1.2.1", "1.3", "1.3.2", "1.3.2.1",
            "1.3.2.2", "1.4", "1.4.0.1", "1.4.0.2", "1.4.0.3", "1.4.0.5", "1.4.0.6", "1.4.0.7", "1.4.1", "1.4.1.1",
            "1.4.2", "1.4.2.1", "1.4.2.2", "1.4.2.3", "1.4.3", "1.4.4", "1.4.4.1", "1.4.4.2", "1.4.5");

    @Test
    public void comparesByNumbers()
    {
        assertAscending(Arrays.asList("1.4.5", "1.4.5.1", "1.4.9", "1.4.10", "1.4.10.1", "1.5", "1.9", "1.10", "9.9", "10.0"));
    }

    @Test
    public void keepsTheOrderOfThePublishedVersions()
    {
        assertAscending(PUBLISHED);
    }

    @Test
    public void equalVersions()
    {
        Assert.assertEquals(0, ChangesCondenser.compareVersions("1.5", "1.5.0"));
        Assert.assertEquals(0, ChangesCondenser.compareVersions("1.4.10-SNAPSHOT", "1.4.10"));
    }

    @Test
    public void acceptsAnyText()
    {
        Assert.assertEquals(0, ChangesCondenser.compareVersions("", "abc"));
        Assert.assertTrue(ChangesCondenser.compareVersions("abc", "1.1") < 0);
        Assert.assertTrue(ChangesCondenser.compareVersions("1.99999999999999999999", "1.100000000000000000000") < 0);
    }

    @Test
    public void topBottomAndFraction()
    {
        ChangesCondenser condenser = condenser("1.4.10", "1.4.6", "1.4.9");
        Assert.assertEquals("1.4.10", condenser.getTopVersion());
        Assert.assertEquals("1.4.6", condenser.getBottomVersion());
        Assert.assertEquals(Arrays.asList("1.4.10", "1.4.9", "1.4.6"), new ArrayList<>(condenser.getAllVersions()));
        Assert.assertEquals(Collections.singleton("1.4.10"),
                condenser.getFractionCondenser("1.4.9").getHeadlines().keySet());
        Assert.assertTrue(condenser.getFractionCondenser("1.4.10").getHeadlines().isEmpty());
    }

    @Test
    public void notesFromXmlAreInVersionOrder() throws Exception
    {
        ByteArrayOutputStream xml = new ByteArrayOutputStream();
        JAXBUpdateContext.getMarshaller().marshal(condenser("1.4.10", "1.4.6", "1.4.9"), xml);
        ChangesCondenser read = ChangesCondenserTest.JAXBCondenserUnmarshal(new ByteArrayInputStream(xml.toByteArray()));
        Assert.assertEquals(Arrays.asList("1.4.6", "1.4.9", "1.4.10"), new ArrayList<>(read.getHeadlines().keySet()));
    }

    private static ChangesCondenser condenser(String... versions)
    {
        Map<String, String> headlines = new HashMap<>();
        for (String version : versions) {
            headlines.put(version, "headline " + version);
        }
        return new ChangesCondenser("http://some.url", null, null, headlines, null, null, null, null, null, null, null);
    }

    private static void assertAscending(List<String> versions)
    {
        for (int i = 0; i < versions.size(); i++) {
            for (int j = 0; j < versions.size(); j++) {
                Assert.assertEquals(versions.get(i) + " and " + versions.get(j), Integer.signum(Integer.compare(i, j)),
                        Integer.signum(ChangesCondenser.compareVersions(versions.get(i), versions.get(j))));
            }
        }
    }

}
