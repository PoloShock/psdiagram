package cz.miroslavbartyzal.psdiagram.app.global;

import java.util.Locale;

/**
 * The language of the user interface, Czech or English. It is decided once at startup and stays until the app
 * restarts.
 * <p>
 * The order of precedence:
 * <ol>
 * <li>the system property {@value #PROPERTY} ({@code cs} or {@code en}; development runs and tests),</li>
 * <li>the user's choice, the setting {@code language} in settings.xml,</li>
 * <li>the system's display language: Czech and Slovak give Czech, anything else gives English. On a Slovak system
 * {@code Main} asks once which language to use ({@link #needsFirstStartChoice()}).</li>
 * </ol>
 * Only the display locale follows the UI language; number and date formats stay the system's. Like {@link UiScale},
 * this class runs before {@link SettingsHolder} loads, so it reads its setting straight from settings.xml.
 */
public final class UiLanguage
{

    /**
     * The system property that overrides the language: {@code cs} or {@code en}.
     */
    public static final String PROPERTY = "psdiagram.lang";

    /**
     * The languages of the user interface.
     */
    public enum Language
    {
        CZECH("cs", "Čeština"),
        ENGLISH("en", "English");

        private final String code;
        private final String nativeName;

        private Language(String code, String nativeName)
        {
            this.code = code;
            this.nativeName = nativeName;
        }

        /**
         * @return the ISO 639 code, which settings.xml and the launch ping use
         */
        public String code()
        {
            return code;
        }

        /**
         * @return the name of the language in the language itself, as the language menu shows it
         */
        public String nativeName()
        {
            return nativeName;
        }

        public Locale locale()
        {
            return Locale.forLanguageTag(code);
        }

        /**
         * @param code a language code, e.g. from settings.xml
         * @return the language, or null for an unknown or missing code
         */
        public static Language fromCode(String code)
        {
            if (code != null) {
                for (Language language : values()) {
                    if (language.code.equals(code.trim().toLowerCase(Locale.ROOT))) {
                        return language;
                    }
                }
            }
            return null;
        }
    }

    /**
     * Where the language comes from.
     */
    enum Source
    {
        PROPERTY, SETTING, SYSTEM
    }

    /**
     * The outcome of {@link #resolve}.
     */
    static final class Resolution
    {

        final Language language;
        final Source source;
        /**
         * true on a Slovak system without a chosen language: the user picks one at startup.
         */
        final boolean askAtStart;

        Resolution(Language language, Source source, boolean askAtStart)
        {
            this.language = language;
            this.source = source;
            this.askAtStart = askAtStart;
        }

        @Override
        public String toString()
        {
            return "UI language: " + language.code + " (" + source.name().toLowerCase(Locale.ROOT)
                    + (askAtStart ? ", asking at start" : "") + ")";
        }
    }

    private static volatile Resolution resolution;

    private UiLanguage()
    {
        throw new AssertionError();
    }

    /**
     * Decides the language and makes it the default display locale. {@code Main} calls it at startup, right after
     * {@link UiScale#apply()}.
     */
    public static void init()
    {
        resolution = resolveNow();
        applyDisplayLocale();
    }

    /**
     * Sets the language the user picked at the first start (see {@link #needsFirstStartChoice()}). The caller saves
     * the choice in the settings.
     *
     * @param language the picked language
     */
    public static void chooseAtFirstStart(Language language)
    {
        resolution = new Resolution(language, Source.SETTING, false);
        applyDisplayLocale();
    }

    /**
     * @return the language of the user interface
     */
    public static Language current()
    {
        return resolution().language;
    }

    /**
     * @return true when the user chose the language (the setting), false when it follows the system or a property
     */
    public static boolean isChosenByUser()
    {
        return resolution().source == Source.SETTING;
    }

    /**
     * @return true on a Slovak system where no language was chosen yet: {@code Main} asks before the main window
     * opens
     */
    public static boolean needsFirstStartChoice()
    {
        return resolution().askAtStart;
    }

    /**
     * @return a line describing the language and where it came from, for the log
     */
    public static String logLine()
    {
        return resolution().toString();
    }

    /**
     * Pure decision logic.
     *
     * @param property the value of {@value #PROPERTY}, or null
     * @param setting the setting {@code language} from settings.xml, or null
     * @param systemDisplay the system's display locale
     * @return the language and its source
     */
    static Resolution resolve(String property, String setting, Locale systemDisplay)
    {
        Language fromProperty = Language.fromCode(property);
        if (fromProperty != null) {
            return new Resolution(fromProperty, Source.PROPERTY, false);
        }
        Language fromSetting = Language.fromCode(setting);
        if (fromSetting != null) {
            return new Resolution(fromSetting, Source.SETTING, false);
        }
        String system = systemDisplay == null ? "" : systemDisplay.getLanguage();
        if ("cs".equals(system)) {
            return new Resolution(Language.CZECH, Source.SYSTEM, false);
        }
        if ("sk".equals(system)) {
            return new Resolution(Language.CZECH, Source.SYSTEM, true);
        }
        return new Resolution(Language.ENGLISH, Source.SYSTEM, false);
    }

    /**
     * Before {@link #init()} (e.g. in tests) the language is resolved without changing the display locale.
     */
    private static Resolution resolution()
    {
        Resolution r = resolution;
        if (r == null) {
            r = resolveNow();
            resolution = r;
        }
        return r;
    }

    private static Resolution resolveNow()
    {
        return resolve(System.getProperty(PROPERTY), SettingsXml.readTopLevel("language"),
                Locale.getDefault(Locale.Category.DISPLAY));
    }

    private static void applyDisplayLocale()
    {
        Locale.setDefault(Locale.Category.DISPLAY, current().locale());
    }

}
