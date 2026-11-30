package cz.miroslavbartyzal.psdiagram.app.global;

import java.util.Map;

/**
 * Test access to the package-private pure helpers of {@link UsageStats}.
 */
public final class UsageStatsTestAccess
{

    private UsageStatsTestAccess()
    {
    }

    public static Map<String, Long> add(Map<String, Long> base, Map<String, Long> delta, int sign)
    {
        return UsageStats.add(base, delta, sign);
    }

}
