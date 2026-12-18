package cz.miroslavbartyzal.psdiagram.app.global;

import cz.miroslavbartyzal.psdiagram.app.Main;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.AbstractLayout;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.EnumLayout;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * <p>
 * This class holds the global settings of the application.</p>
 * <p>
 * After a change, the settings are immediately saved automatically to the hard disk, into
 * the folder (user.home)/.psdiagram/settings.xml. They are also loaded automatically from this place
 * when the application starts. If no settings are available,
 * the default settings are used.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class SettingsHolder
{

    /**
     * Constant holding the current instance of the Settings class, which represents
     * the settings of the application.
     */
    public static final Settings settings;
    private static final JAXBContext jAXBcontext;
    private static final Marshaller jAXBmarshaller; // the Marshaller is used frequently
    public static final File WORKING_DIR = new File(System.getProperty("user.home"), ".psdiagram");
    public static final File MY_FILE;
    public static final File MY_DIR;
    public static final File MY_WORKING_DIR; // dir in which this instance of PS Diagram was launched at
    private static final String BUNDLED_FONT_FAMILY = "DejaVu Sans Mono";
    private static final File settingsFile = new File(WORKING_DIR, "settings.xml");
    /**
     * true when the settings file didn't exist yet at startup (the first launch in this user profile).
     */
    public static final boolean SETTINGS_WERE_NEW = !settingsFile.exists();
    // lock for reading and writing settings.xml (several instances can run at once)
    private static final File settingsLockFile = new File(WORKING_DIR, "settings.lock");
    /**
     * Window state, not a user choice: the flowchart of this window (and its properties) and the last used folder. It is
     * written on exit ({@link #saveWindowState()}), so the last closed window wins, and {@link #reload()} doesn't change it.
     */
    private static final Set<String> WINDOW_STATE = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "actualFlowchartFile", "dontSaveDirectly", "lastDir", "selectedLayout")));

    // load the settings automatically
    static {
        try {
            GraphicsEnvironment ge
                    = GraphicsEnvironment.getLocalGraphicsEnvironment();
            Font font = Font.createFont(Font.TRUETYPE_FONT, Settings.class.getResourceAsStream(
                    "/fonts/PSDSpecialSymbols.ttf"));
            ge.registerFont(font);
        } catch (IOException | FontFormatException ex) {
            MyExceptionHandler.handle(ex);
        }

        JAXBContext context = null;
        Marshaller marshaller = null;
        try {
            context = JAXBContext.newInstance(Settings.class);
            marshaller = context.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
        jAXBcontext = context;
        jAXBmarshaller = marshaller;
        if (jAXBcontext != null && settingsFile.exists()) {
            Settings stngs;
            boolean settingsAreNew = false;
            try {
                stngs = (Settings) jAXBcontext.createUnmarshaller().unmarshal(settingsFile);
                if (!stngs.loadLastFlowchart || (stngs.actualFlowchartFile != null && !stngs.actualFlowchartFile.exists())) {
                    stngs.actualFlowchartFile = null;
                }
            } catch (JAXBException ex) {
                MyExceptionHandler.handle(ex);
                stngs = new Settings();
                settingsAreNew = true;
            }
            settings = stngs;
            if (settingsAreNew) {
                saveSettings();
            }
        } else {
            settings = new Settings();
            saveSettings();
        }

        // resolve self location
        File myFile = null;
        try {
            myFile = new File(
                    Main.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath());
        } catch (URISyntaxException ex) {
            MyExceptionHandler.handle(ex);
        }
        MY_FILE = myFile;
        MY_WORKING_DIR = Paths.get("").toAbsolutePath().toFile();
        if (MY_FILE != null) {
            MY_DIR = MY_FILE.getParentFile();
        } else {
            MY_DIR = MY_WORKING_DIR; // assign at least working dir so MY_DIR is not null
        }
    }

    /**
     * The address of the web's home page in the UI language, for links the user opens in a browser. Requests to the
     * server use {@link #PSDIAGRAM_SERVER}. The language can still change at the first start, after this class loads.
     *
     * @return the address of the Czech or English home page
     */
    public static String webUrl()
    {
        return UiLanguage.current() == UiLanguage.Language.ENGLISH ? PSDIAGRAM_WEB_EN : PSDIAGRAM_SERVER;
    }

    /**
     * The name of the web in the UI language, as the text of a link to {@link #webUrl()}.
     *
     * @return the domain of the Czech or English web
     */
    public static String webName()
    {
        return UiLanguage.current() == UiLanguage.Language.ENGLISH ? "psdiagram.com" : "psdiagram.cz";
    }

    /**
     * The address of the user guide on the web, in the UI language.
     *
     * @return the address of the Czech or English user guide
     */
    public static String guideUrl()
    {
        return webUrl() + (UiLanguage.current() == UiLanguage.Language.ENGLISH ? "/guide" : "/pruvodce");
    }

    private SettingsHolder()
    {
        throw new AssertionError();
    }
    /**
     * Constant holding the font used for the text inside the symbols. If the
     * Consolas font is present in the system, it is used, otherwise the
     * DejaVu Sans Mono font bundled with this application is used.
     */
    public static final Font CODEFONT = getCodeFont(13f);
    /**
     * Constant holding the font used for the text of the flowchart segments.
     */
    public static final Font SMALL_CODEFONT = getCodeFont(10f);
    /**
     * This font is used for the labels under the graphical representation of a symbol in
     * the form for setting the symbol function.
     */
    public static final Font SMALLFONT_SYMBOLDESC = new Font("sansserif", Font.PLAIN, 10); // used for the symbol label when entering the function
    /**
     * The FontRenderContext instance to use for creating instances
     * of the TextLayout class.
     */
    public static final FontRenderContext FONTRENDERCONTEXT = new FontRenderContext(null,
            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB,
            RenderingHints.VALUE_FRACTIONALMETRICS_DEFAULT);
    /**
     * The bold variant of {@link #CODEFONT} for the text inside the symbols in the animation mode. Its text is never
     * wider than the same text in CODEFONT, so it fits into a symbol measured with CODEFONT.
     */
    public static final Font BOLD_CODEFONT = fitAdvance(getBoldCodeFont(CODEFONT), CODEFONT);

    public static final String PSDIAGRAM_SERVER = ResourceBundle.getBundle("application").getString(
            "psdiagramWebUrl");
    private static final String PSDIAGRAM_WEB_EN = ResourceBundle.getBundle("application").getString(
            "psdiagramWebUrlEn");
    public static final String PSDIAGRAM_VERSION = ResourceBundle.getBundle("application").getString(
            "version");
    public static final String PSDIAGRAM_BUILD = ResourceBundle.getBundle("application").getString(
            "buildInfo");
    public static final String PSDIAGRAM_BUILD_NUMBER = PSDIAGRAM_BUILD.replaceAll("\\s.*$", "");
    public static final String PSDIAGRAM_BUILD_DATE = PSDIAGRAM_BUILD.replaceAll("^[\\d\\s]+\\(", "").replaceAll(
            "\\)$", "");
    public static final String BUILD_PROFILE = ResourceBundle.getBundle("application").getString(
            "buildProfile");
    public static final boolean IS_DEVELOPMENT_BUILD = !BUILD_PROFILE.equals("release");
    public static final File JAVAW = getJavaw();

    /**
     * Saves all the current settings to the file (user.home)/.psdiagram/settings.xml. Only for the first creation of the file;
     * changes are saved by {@link #update}, so that one instance doesn't overwrite the changes of another instance running at the same time.
     */
    public static synchronized void saveSettings()
    {
        if (jAXBcontext == null || jAXBmarshaller == null) {
            return; // can't create the xml :(
        }
        if (!WORKING_DIR.exists()) {
            if (!WORKING_DIR.mkdir()) {
                return; // can't create the folder :(
            }
        }
        try {
            jAXBmarshaller.marshal(settings, settingsFile);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    /**
     * Changes the settings in memory and in the file: under the file lock it loads the current settings.xml (another
     * running instance may have changed it in the meantime), applies the change to it and writes it back. The other values in the file stay as they are,
     * so for each setting the last change wins, not the last closed instance.
     *
     * @param change the change; it is applied to the settings in memory and to the copy from the file
     * @return the copy of the settings from the file after the change, or null when the file couldn't be loaded (then all the settings
     * from memory are written)
     */
    static synchronized Settings update(Consumer<Settings> change)
    {
        change.accept(settings);
        if (jAXBcontext == null || jAXBmarshaller == null) {
            return null;
        }
        if (!WORKING_DIR.exists() && !WORKING_DIR.mkdirs()) {
            return null;
        }
        try (RandomAccessFile raf = new RandomAccessFile(settingsLockFile, "rw");
                FileChannel channel = raf.getChannel();
                FileLock lock = channel.lock()) {
            Settings onDisk = readFromDisk();
            if (onDisk == null) {
                jAXBmarshaller.marshal(settings, settingsFile);
                return null;
            }
            change.accept(onDisk);
            jAXBmarshaller.marshal(onDisk, settingsFile);
            return onDisk;
        } catch (IOException | JAXBException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
            return null;
        }
    }

    /**
     * Loads the current settings from the file into memory (e.g. when the Settings window opens), except the state of this window
     * ({@link #WINDOW_STATE}).
     */
    public static synchronized void reload()
    {
        if (jAXBcontext == null || !settingsFile.exists()) {
            return;
        }
        Settings onDisk;
        try (RandomAccessFile raf = new RandomAccessFile(settingsLockFile, "rw");
                FileChannel channel = raf.getChannel();
                FileLock lock = channel.lock()) {
            onDisk = readFromDisk();
        } catch (IOException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
            return;
        }
        if (onDisk != null) {
            copyFields(onDisk, settings, false);
        }
    }

    /**
     * When the app closes: writes the state of this window ({@link #WINDOW_STATE}), so that the next launch opens
     * the flowchart of the last closed window. The other settings were already saved when they changed.
     */
    public static void saveWindowState()
    {
        final Settings mine = settings;
        update(s -> copyFields(mine, s, true));
    }

    /**
     * @return the settings from the file, or null when the file doesn't exist or can't be loaded
     */
    private static Settings readFromDisk()
    {
        if (!settingsFile.exists()) {
            return null;
        }
        try {
            return (Settings) jAXBcontext.createUnmarshaller().unmarshal(settingsFile);
        } catch (JAXBException | RuntimeException ex) {
            MyExceptionHandler.handle(ex);
            return null;
        }
    }

    /**
     * Copies the saved values (the fields with {@link XmlElement}): with {@code windowState} only the window state
     * ({@link #WINDOW_STATE}), otherwise everything else.
     */
    private static void copyFields(Settings from, Settings to, boolean windowState)
    {
        if (from == to) {
            return;
        }
        try {
            for (Field field : Settings.class.getDeclaredFields()) {
                if (field.isAnnotationPresent(XmlElement.class)
                        && WINDOW_STATE.contains(field.getName()) == windowState) {
                    field.setAccessible(true);
                    field.set(to, field.get(from));
                }
            }
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Font getCodeFont(float size)
    {
        String[] fontFamilies = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String fontFamily : fontFamilies) {
            if (fontFamily.toLowerCase().equals("consolas")) { // if the Consolas font is available, prefer it
                return new Font("consolas", Font.PLAIN, (int) size);
            }
        }
        //return getMyFont(size, "LiberationMono-Regular.ttf");
        return getMyFont(size, "DejaVuSansMono.ttf");
    }

    /**
     * Some Java versions (e.g. 17 on Linux) widen a bold font that they derive from a regular one, so the bundled
     * font has its own bold file.
     */
    static Font getBoldCodeFont(Font codeFont)
    {
        if (codeFont.getFamily(Locale.ROOT).equals(BUNDLED_FONT_FAMILY)) {
            try (InputStream file = Settings.class.getResourceAsStream("/fonts/DejaVuSansMono-Bold.ttf")) {
                // the style stays PLAIN: the file itself is bold, and Java would embolden it once more
                return Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(Font.PLAIN, codeFont.getSize2D());
            } catch (IOException | FontFormatException ex) {
                MyExceptionHandler.handle(ex);
            }
        }
        return codeFont.deriveFont(Font.BOLD);
    }

    /**
     * Makes the font smaller until its text isn't wider than the same text in the reference font.
     *
     * @return the font in a size that fits, or the reference font when the font would have to be too small
     */
    static Font fitAdvance(Font font, Font reference)
    {
        float maxAdvance = measureAdvance(reference);
        for (float size = font.getSize2D(); size >= font.getSize2D() * 0.7f; size -= 0.25f) {
            Font fitted = font.deriveFont(size);
            if (measureAdvance(fitted) <= maxAdvance) {
                return fitted;
            }
        }
        return reference;
    }

    private static float measureAdvance(Font font)
    {
        return new TextLayout("The quick brown fox: i <- (a[0] + 1) * 2", font, FONTRENDERCONTEXT).getAdvance();
    }

    private static Font getMyFont(float size, String fontName)
    {
        try {
            //Returned font is of pt size 1
            Font font = Font.createFont(Font.TRUETYPE_FONT, Settings.class.getResourceAsStream("/fonts/" + fontName));
            //Derive and return a desired pt version:
            //Need to use float otherwise
            //it would be interpreted as style
            switch (fontName) {
                case "DejaVuSansMono.ttf":
                    if (size > 10) {
                        font = font.deriveFont(Font.PLAIN, size - 2); // DejaVuSansMono.ttf is bigger
                    } else {
                        font = font.deriveFont(Font.PLAIN, size - 1); // DejaVuSansMono.ttf is bigger
                    }
                    break;
                case "LiberationMono-Regular.ttf":
                    font = font.deriveFont(Font.PLAIN, size - 1);
                    break;
                default:
                    font = font.deriveFont(Font.PLAIN, size);
                    break;
            }
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(font);
            return font;
        } catch (IOException | FontFormatException e) {
            //if (fontName.equals("Anonymous Pro Minus.ttf")) {
            return new Font("monospaced", Font.PLAIN, (int) size);
            /*
             * } else {
             * return new Font("sansserif", Font.PLAIN, (int) size);
             * }
             */
        }
    }

    private static File getJavaw()
    {
        File file = new File(MY_DIR, "jre/bin");
        if (!file.exists()) {
            file = new File(System.getProperty("java.home"), "bin");
        }
        if (isWindows()) {
            file = new File(file, "javaw.exe");
        } else {
            file = new File(file, "javaw");
        }
        if (file.exists()) {
            return file;
        } else {
            return null;
        }
    }

    private static boolean isWindows()
    {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    /**
     * This class represents the settings of the application.
     */
    @XmlRootElement(name = "settings")
    @XmlAccessorType(XmlAccessType.NONE)
    @XmlType(name = "settings")
    public final static class Settings
    {

        // the selected layout
        @XmlElement(name = "selectedLayout")
        private String selectedLayout = EnumLayout.TBLRLayout.name();
        // the options of the layout
        @XmlElement(name = "sizeTrimming")
        private boolean sizeTrimming = false;
        @XmlElement(name = "expandMultiSegment")
        private boolean expandMultiSegment = false;
        @XmlElement(name = "wrapDefaultTexts")
        private boolean wrapDefaultTexts = true;
        // variable settings
        @XmlElement(name = "blockScopeVariables")
        private boolean blockScopeVariables = false;
        // animation settings
        @XmlElement(name = "ballShine")
        private boolean ballShine = true;
        @XmlElement(name = "ballShineRadius")
        private int ballShineRadius = 200;
        @XmlElement(name = "fps")
        private int fps = 25;
        // the last used directory - for loading/saving
        @XmlElement(name = "lastDir")
        private String lastDir;
        @XmlElement(name = "loadLastFlowchart")
        private boolean loadLastFlowchart = true;
        // the current, saved flowchart file - also used for loading at the next launch
        @XmlElement(name = "actualFlowchartFile")
        private File actualFlowchartFile;
        //Used when diagram from library or backup is opened so it is not saved in its original file destination.
        @XmlElement(name = "dontSaveDirectly")
        private boolean dontSaveDirectly = false;
        @XmlElement(name = "exportTransparency")
        private boolean exportTransparency = true;
        @XmlElement(name = "exportFlowchartPadding")
        private int exportFlowchartPadding = AbstractLayout.flowchartPadding;
        @XmlElement(name = "proxyHost", defaultValue = "")
        private String proxyHost = "";
        @XmlElement(name = "proxyPort")
        private int proxyPort = -1;
        @XmlElement(name = "associateExtension")
        private Boolean associateExtension;
        // UI size (HiDPI): auto / 100 / 200; UiScale also reads it, before this class is loaded
        @XmlElement(name = "uiScale")
        private String uiScale = UiScale.SETTING_AUTO;
        // UI language: cs / en, missing until the user picks one; UiLanguage reads it before this class is loaded
        @XmlElement(name = "language")
        private String language;
        // usage statistics: the action counts (UsageStats, POST /usage in LaunchPing)
        @XmlElement(name = "sendUsageStats")
        private Boolean sendUsageStats;
        // random ID of this installation (user profile), only for the statistics
        @XmlElement(name = "installId")
        private String installId;
        // the version at the last launch (to detect an update)
        @XmlElement(name = "lastRunVersion")
        private String lastRunVersion;

        /**
         * @return true if the usage statistics (action counts) should be counted and sent (the default)
         */
        public boolean isSendUsageStats()
        {
            return sendUsageStats == null || sendUsageStats;
        }

        /**
         * Turns counting and sending the usage statistics (action counts) on/off. Turning it off deletes the counts
         * collected so far. The launch ping is sent either way.
         *
         * @param sendUsageStats true if the action counts should be sent
         */
        public void setSendUsageStats(boolean sendUsageStats)
        {
            update(s -> s.sendUsageStats = sendUsageStats);
            if (!sendUsageStats) {
                UsageStats.clear();
            }
        }

        /**
         * @return the random ID of this installation; it is created and saved on the first call
         */
        public String getInstallId()
        {
            if (installId == null || installId.isEmpty()) {
                final String newId = UUID.randomUUID().toString();
                // another running instance may have created it in the meantime: then the one from the file wins
                Settings onDisk = update(s -> {
                    if (s.installId == null || s.installId.isEmpty()) {
                        s.installId = newId;
                    }
                });
                if (onDisk != null && onDisk.installId != null && !onDisk.installId.isEmpty()) {
                    installId = onDisk.installId;
                }
            }
            return installId;
        }

        public String getLastRunVersion()
        {
            return lastRunVersion;
        }

        public void setLastRunVersion(String lastRunVersion)
        {
            update(s -> s.lastRunVersion = lastRunVersion);
        }

        /**
         * Returns whether the animation ball should shine or not.
         *
         * @return true when the animation ball should shine
         */
        public boolean isBallShine()
        {
            return ballShine;
        }

        /**
         * Sets whether the animation ball should shine or not.
         *
         * @param ballShine the requested state of the shine of the animation ball
         */
        public void setBallShine(boolean ballShine)
        {
            update(s -> s.ballShine = ballShine);
        }

        /**
         * Returns the set radius of the shine of the animation ball.
         *
         * @return the set radius of the shine of the animation ball
         */
        public int getBallShineRadius()
        {
            return ballShineRadius;
        }

        /**
         * Sets the radius of the shine of the animation ball.
         *
         * @param ballShineRadius the requested radius of the shine of the ball.
         */
        public void setBallShineRadius(int ballShineRadius)
        {
            update(s -> s.ballShineRadius = ballShineRadius);
        }

        /**
         * @return true when the layout should pack the symbols tighter ("Shrinking")
         */
        public boolean isSizeTrimming()
        {
            return sizeTrimming;
        }

        /**
         * @param sizeTrimming true if the layout should pack the symbols tighter ("Shrinking")
         */
        public void setSizeTrimming(boolean sizeTrimming)
        {
            update(s -> s.sizeTrimming = sizeTrimming);
        }

        /**
         * @return true when each branch of a Switch symbol should have its own line at the end ("Expand the Switch symbol")
         */
        public boolean isExpandMultiSegment()
        {
            return expandMultiSegment;
        }

        /**
         * @param expandMultiSegment true if each branch of a Switch symbol should have its own line at the end ("Expand
         * the Switch symbol")
         */
        public void setExpandMultiSegment(boolean expandMultiSegment)
        {
            update(s -> s.expandMultiSegment = expandMultiSegment);
        }

        /**
         * @return true when the long default texts of the symbols should get line breaks
         */
        public boolean isWrapDefaultTexts()
        {
            return wrapDefaultTexts;
        }

        /**
         * @param wrapDefaultTexts true if the long default texts of the symbols should get line breaks
         */
        public void setWrapDefaultTexts(boolean wrapDefaultTexts)
        {
            update(s -> s.wrapDefaultTexts = wrapDefaultTexts);
        }

        /**
         * Returns whether block scope access to variables should be used.
         *
         * @return true when block scope access to variables should be used
         */
        public boolean isBlockScopeVariables()
        {
            return blockScopeVariables;
        }

        /**
         * Sets whether block scope access to variables should be used.
         *
         * @param blockScopeVariables true if block scope access to
         * variables should be used
         */
        public void setBlockScopeVariables(boolean blockScopeVariables)
        {
            update(s -> s.blockScopeVariables = blockScopeVariables);
        }

        /**
         * Returns the set padding of the flowchart on export.
         *
         * @return the set padding of the flowchart on export
         */
        public int getExportFlowchartPadding()
        {
            return exportFlowchartPadding;
        }

        /**
         * Sets the padding of the flowchart on export.
         *
         * @param exportFlowchartPadding the requested padding of the flowchart
         * on export
         */
        public void setExportFlowchartPadding(int exportFlowchartPadding)
        {
            update(s -> s.exportFlowchartPadding = exportFlowchartPadding);
        }

        /**
         * Returns whether a transparent background is set for the flowchart
         * export.
         *
         * @return true when a transparent background is set for the export
         */
        public boolean isExportTransparency()
        {
            return exportTransparency;
        }

        /**
         * Sets whether a transparent background color should be used when exporting
         * the flowchart.
         *
         * @param exportTransparency true when a transparent background color should be used
         * when exporting the flowchart
         */
        public void setExportTransparency(boolean exportTransparency)
        {
            update(s -> s.exportTransparency = exportTransparency);
        }

        /**
         * Returns the last directory used in the open/save dialog.
         *
         * @return the last directory used in the open/save dialog
         */
        public String getLastDir()
        {
            return lastDir;
        }

        /**
         * Sets the last directory used in the open/save dialog.
         *
         * @param lastDir the last directory used in the open/save
         * dialog
         */
        public void setLastDir(String lastDir)
        {
            update(s -> s.lastDir = lastDir);
        }

        /**
         * Returns the location of the file of the currently loaded flowchart.
         *
         * @return the location of the file of the currently loaded flowchart,
         * null when the flowchart isn't saved
         */
        public File getActualFlowchartFile()
        {
            return actualFlowchartFile;
        }

        /**
         * Sets the location of the file of the currently loaded flowchart
         *
         * @param actualFlowchartFile the location of the file of the currently loaded
         * flowchart
         */
        public void setActualFlowchartFile(File actualFlowchartFile)
        {
            update(s -> s.actualFlowchartFile = actualFlowchartFile);
        }

        /**
         * Returns true if loading the last flowchart after the application starts
         * is set.
         *
         * @return true if loading the last flowchart after the application starts
         * is set
         */
        public boolean isLoadLastFlowchart()
        {
            return loadLastFlowchart;
        }

        /**
         * Sets whether the last saved flowchart should be loaded after the
         * application starts
         *
         * @param loadLastFlowchart true when the last saved flowchart should be loaded
         * after the application starts
         */
        public void setLoadLastFlowchart(boolean loadLastFlowchart)
        {
            update(s -> s.loadLastFlowchart = loadLastFlowchart);
        }

        public boolean isDontSaveDirectly()
        {
            return dontSaveDirectly;
        }

        public void setDontSaveDirectly(boolean dontSaveDirectly)
        {
            update(s -> s.dontSaveDirectly = dontSaveDirectly);
        }

        /**
         * Returns the text representation of the layout that is selected, or should
         * be selected.
         *
         * @return the text representation of the layout that is selected, or should
         * be selected
         */
        public String getSelectedLayout()
        {
            return selectedLayout;
        }

        /**
         * Sets the text representation of the layout that is selected, or should
         * be selected.
         *
         * @param selectedLayout the text representation of the layout that is
         * selected, or should be selected
         */
        public void setSelectedLayout(String selectedLayout)
        {
            update(s -> s.selectedLayout = selectedLayout);
        }

        /**
         * Returns the FPS value at which the animation should be refreshed.
         * <p/>
         * @return the FPS value at which the animation should be refreshed
         */
        public int getFps()
        {
            return fps;
        }

        /**
         * Sets the FPS value at which the animation should be refreshed.
         * <p/>
         * @param fps the FPS value at which the animation should be refreshed
         */
        public void setFps(int fps)
        {
            update(s -> s.fps = fps);
        }

        public String getProxyHost()
        {
            return proxyHost;
        }

        public void setProxyHost(String proxyHost)
        {
            update(s -> s.proxyHost = proxyHost);
        }

        public int getProxyPort()
        {
            return proxyPort;
        }

        public void setProxyPort(int proxyPort)
        {
            update(s -> s.proxyPort = proxyPort);
        }

        public Boolean getAssociateExtension()
        {
            return associateExtension;
        }

        public void setAssociateExtension(Boolean associateExtension)
        {
            update(s -> s.associateExtension = associateExtension);
        }

        /**
         * Returns the set UI size (takes effect after a restart).
         *
         * @return "auto", "100" or "200"
         */
        public String getUiScale()
        {
            return UiScale.normalizeSetting(uiScale);
        }

        /**
         * Sets the UI size (takes effect after a restart).
         *
         * @param uiScale "auto", "100" or "200"; any other value means "auto"
         */
        public void setUiScale(String uiScale)
        {
            update(s -> s.uiScale = UiScale.normalizeSetting(uiScale));
        }

        /**
         * Saves the user's choice of the UI language; it takes effect after a restart (see {@link UiLanguage}).
         *
         * @param language the chosen language
         */
        public void setLanguage(UiLanguage.Language language)
        {
            update(s -> s.language = language.code());
        }

    }

}
