package cz.miroslavbartyzal.versioninfo;

import org.eclipse.persistence.oxm.annotations.XmlCDATA;
import cz.miroslavbartyzal.versioninfo.xmlAdapters.MapChangesAdapter;
import cz.miroslavbartyzal.versioninfo.xmlAdapters.MapChangesCalendarAdapter;
import cz.miroslavbartyzal.versioninfo.xmlAdapters.MapListChangesAdapter;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.adapters.CollapsedStringAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

/**
 * In order to save bandwidth, only certain range of versions is included. This way if sent from
 * server, size of the class (or xml) is minimal.
 * <p/>
 * @author Miroslav Bartyzal
 */
@XmlRootElement(name = "versionsinfo")
@XmlAccessorType(XmlAccessType.NONE)
public class ChangesCondenser
{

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

    public void setChanglelogURL(String changlelogURL)
    {
        this.changlelogURL = changlelogURL;
    }

    public void setReleaseDates(Map<String, Calendar> releaseDates)
    {
        this.releaseDates = releaseDates;
    }

    public void setReleaseURLs(Map<String, String> releaseURLs)
    {
        this.releaseURLs = releaseURLs;
    }

    public void setHeadlines(Map<String, String> headlines)
    {
        this.headlines = headlines;
    }

    public void setDescriptions(Map<String, String> descriptions)
    {
        this.descriptions = descriptions;
    }

    public void setFeatures(Map<String, List<String>> features)
    {
        this.features = features;
    }

    public void setEnhancements(Map<String, List<String>> enhancements)
    {
        this.enhancements = enhancements;
    }

    public void setExtensions(Map<String, List<String>> extensions)
    {
        this.extensions = extensions;
    }

    public void setChanges(Map<String, List<String>> changes)
    {
        this.changes = changes;
    }

    public void setFixes(Map<String, List<String>> fixes)
    {
        this.fixes = fixes;
    }

    public void setOther(Map<String, List<String>> other)
    {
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

}
