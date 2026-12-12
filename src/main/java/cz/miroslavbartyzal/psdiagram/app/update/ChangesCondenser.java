package cz.miroslavbartyzal.psdiagram.app.update;

import cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters.MapChangesAdapter;
import cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters.MapChangesCalendarAdapter;
import cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters.MapListChangesAdapter;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.CollapsedStringAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import org.eclipse.persistence.oxm.annotations.XmlCDATA;

/**
 * In order to save bandwidth, only certain range of versions is included. This way if sent from
 * server, size of the class (or xml) is minimal.
 * 
 * @author Miroslav Bartyzal
 */
@XmlRootElement(name = "versionsinfo")
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "versionsinfo")
public class ChangesCondenser
{

    private String topVersion = null; // don't include it in JAXB
    private String bottomVersion = null; // don't include it in JAXB
    @XmlCDATA
    @XmlElement(name = "changelogurl")
    @XmlJavaTypeAdapter(CollapsedStringAdapter.class)
    private String changlelogURL;
    @XmlElement(name = "releasedates")
    @XmlJavaTypeAdapter(MapChangesCalendarAdapter.class)
    private Map<String, Calendar> releaseDates;
    @XmlElement(name = "releaseurl")
    @XmlJavaTypeAdapter(MapChangesAdapter.class)
    private Map<String, String> releaseURLs;
    @XmlElement(name = "headlines")
    @XmlJavaTypeAdapter(MapChangesAdapter.class)
    private Map<String, String> headlines;
    @XmlElement(name = "descriptions")
    @XmlJavaTypeAdapter(MapChangesAdapter.class)
    private Map<String, String> descriptions;
    @XmlElement(name = "features")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> features;
    @XmlElement(name = "enhancements")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> enhancements;
    @XmlElement(name = "extensions")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> extensions;
    @XmlElement(name = "changes")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> changes;
    @XmlElement(name = "fixes")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> fixes;
    @XmlElement(name = "others")
    @XmlJavaTypeAdapter(MapListChangesAdapter.class)
    private Map<String, List<String>> other;

    public ChangesCondenser()
    {
        this(null, null, null, null, null, null, null, null, null, null, null);
    }

    public ChangesCondenser(
            String changlelogURL,
            Map<String, Calendar> releaseDates,
            Map<String, String> releaseURLs,
            Map<String, String> headlines,
            Map<String, String> descriptions,
            Map<String, List<String>> features,
            Map<String, List<String>> enhancements,
            Map<String, List<String>> extensions,
            Map<String, List<String>> changes,
            Map<String, List<String>> fixes,
            Map<String, List<String>> other)
    {
        this.changlelogURL = changlelogURL;
        this.releaseDates = releaseDates;
        this.releaseURLs = releaseURLs;
        this.headlines = headlines;
        this.descriptions = descriptions;
        this.features = features;
        this.enhancements = enhancements;
        this.extensions = extensions;
        this.changes = changes;
        this.fixes = fixes;
        this.other = other;
    }

    public String getChanglelogURL()
    {
        return changlelogURL;
    }

    public Map<String, Calendar> getReleaseDates()
    {
        return releaseDates;
    }

    public Map<String, String> getReleaseURLs()
    {
        return releaseURLs;
    }

    public Map<String, String> getHeadlines()
    {
        return headlines;
    }

    public Map<String, String> getDescriptions()
    {
        return descriptions;
    }

    public Map<String, List<String>> getFeatures()
    {
        return features;
    }

    public Map<String, List<String>> getEnhancements()
    {
        return enhancements;
    }

    public Map<String, List<String>> getExtensions()
    {
        return extensions;
    }

    public Map<String, List<String>> getChanges()
    {
        return changes;
    }

    public Map<String, List<String>> getFixes()
    {
        return fixes;
    }

    public Map<String, List<String>> getOther()
    {
        return other;
    }

    /**
     *
     * @return version included as upper bound
     */
    public String getTopVersion()
    {
        if (topVersion == null) {
            setTopBottomVersions(); // load it lazily
        }
        return topVersion;
    }

    /**
     *
     * @return version included as lower bound
     */
    public String getBottomVersion()
    {
        if (bottomVersion == null) {
            setTopBottomVersions(); // load it lazily
        }
        return bottomVersion;
    }

    public ChangesCondenser getFractionCondenser(String afterVersion)
    {
        return new ChangesCondenser(changlelogURL, getFractionMap(afterVersion, releaseDates),
                getFractionMap(afterVersion, releaseURLs), getFractionMap(afterVersion, headlines),
                getFractionMap(afterVersion, descriptions), getFractionMap(afterVersion, features),
                getFractionMap(afterVersion, enhancements), getFractionMap(afterVersion, extensions),
                getFractionMap(afterVersion, changes), getFractionMap(afterVersion, fixes),
                getFractionMap(afterVersion, other));
    }

    private <E> Map<String, E> getFractionMap(String afterVersion, Map<String, E> map)
    {
        if (map == null) {
            return null;
        }
        HashMap<String, E> retMAP = new HashMap<>(map);
        retMAP.keySet().removeIf(version -> compareVersions(version, afterVersion) <= 0);
        return retMAP;
    }

    /**
     * Compares two versions by their numbers from the left: 1.4.10 is higher than 1.4.9. A missing number counts as 0
     * (1.5 equals 1.5.0), and anything but digits only separates the numbers, so a -SNAPSHOT suffix is ignored.
     * Accepts any text; one without digits counts as 0.
     *
     * @return negative, zero or positive when the first version is lower, equal or higher
     */
    public static int compareVersions(String version1, String version2)
    {
        String[] numbers1 = splitVersion(version1);
        String[] numbers2 = splitVersion(version2);
        for (int i = 0; i < Math.max(numbers1.length, numbers2.length); i++) {
            String number1 = i < numbers1.length ? numbers1[i] : "";
            String number2 = i < numbers2.length ? numbers2[i] : "";
            // without leading zeros, a number with more digits is higher; this works for any length
            int result = number1.length() != number2.length()
                    ? Integer.compare(number1.length(), number2.length()) : number1.compareTo(number2);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    /**
     * @return the version's numbers without leading zeros, 0 as an empty string
     */
    private static String[] splitVersion(String version)
    {
        String[] numbers = version.replaceFirst("^[^0-9]+", "").split("[^0-9]+");
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = numbers[i].replaceFirst("^0+", "");
        }
        return numbers;
    }

    /**
     * @return all versions, the highest first
     */
    public TreeSet<String> getAllVersions()
    {
        TreeSet<String> versions = new TreeSet<>((v1, v2) -> compareVersions(v2, v1));
        if (releaseDates != null) {
            versions.addAll(releaseDates.keySet());
        }
        if (releaseURLs != null) {
            versions.addAll(releaseURLs.keySet());
        }
        if (headlines != null) {
            versions.addAll(headlines.keySet());
        }
        if (descriptions != null) {
            versions.addAll(descriptions.keySet());
        }
        if (features != null) {
            versions.addAll(features.keySet());
        }
        if (enhancements != null) {
            versions.addAll(enhancements.keySet());
        }
        if (extensions != null) {
            versions.addAll(extensions.keySet());
        }
        if (changes != null) {
            versions.addAll(changes.keySet());
        }
        if (fixes != null) {
            versions.addAll(fixes.keySet());
        }
        if (other != null) {
            versions.addAll(other.keySet());
        }

        return versions;
    }

    private void setTopBottomVersions()
    {
        TreeSet<String> versions = getAllVersions();
        if (!versions.isEmpty()) {
            topVersion = versions.first();
            bottomVersion = versions.last();
        }
    }

}
