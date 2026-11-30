/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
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
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * <p>
 * Tato třída nese globální nastavení aplikace.</p>
 * <p>
 * Nastavení je po jeho změně automaticky ihned ukládáno na pevný disk do
 * složky (user.home)/.psdiagram/settings.xml. Z tohoto umístění je také po
 * spuštění aplikace automaticky načteno. Není-li nastavení k dispozici,
 * aktivuje se nastavení defaultní.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class SettingsHolder
{

    /**
     * Konstanta udržující aktuální instanci třídy Settings, reprezentující
     * nastavení aplikace.
     */
    public static final Settings settings;
    private static final JAXBContext jAXBcontext;
    private static final Marshaller jAXBmarshaller; // Marshaller se bude vyuzivat frekventovane
    public static final File WORKING_DIR = new File(System.getProperty("user.home"), ".psdiagram");
    public static final File MY_FILE;
    public static final File MY_DIR;
    public static final File MY_WORKING_DIR; // dir in which this instance of PS Diagram was launched at
    private static final File settingsFile = new File(WORKING_DIR, "settings.xml");
    /**
     * true, když při spuštění ještě neexistoval soubor nastavení (první spuštění v tomto uživatelském profilu).
     */
    public static final boolean SETTINGS_WERE_NEW = !settingsFile.exists();
    // zámek pro čtení a zápis settings.xml (může běžet víc instancí najednou)
    private static final File settingsLockFile = new File(WORKING_DIR, "settings.lock");
    /**
     * Stav okna, ne volba uživatele: diagram tohoto okna (a jeho vlastnosti) a naposledy použitá složka. Zapisuje se
     * při ukončení ({@link #saveWindowState()}), takže platí naposledy zavřené okno, a {@link #reload()} ho nemění.
     */
    private static final Set<String> WINDOW_STATE = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "actualFlowchartFile", "dontSaveDirectly", "lastDir", "selectedLayout")));

    // automaticke loadovani nastaveni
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

    private SettingsHolder()
    {
        throw new AssertionError();
    }
    /**
     * Konstanta udržuje font, používaný pro text uvnitř symbolů. Je-li v
     * systému přítomen font Consolas, je použit ten, jinak je použit font
     * LiberationMono-Regular, který je přibalen v této aplikaci.
     */
    public static final Font CODEFONT = getCodeFont(13f);
    /**
     * Konstanta udržuje font, používaný pro text segmentů vývojového diagramu.
     */
    public static final Font SMALL_CODEFONT = getCodeFont(10f);
    /**
     * Tento font se používá pro popisky pod grafickou reprezentací symbolu ve
     * formuláři pro nastavení funkce symbolu.
     */
    public static final Font SMALLFONT_SYMBOLDESC = new Font("sansserif", Font.PLAIN, 10); // pouziva se k popisku symbolu v vkladani funkce
    /**
     * Instance FontRenderContext, která se má používat pro vytvoření instancí
     * třídy TextLayout.
     */
    public static final FontRenderContext FONTRENDERCONTEXT = new FontRenderContext(null,
            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB,
            RenderingHints.VALUE_FRACTIONALMETRICS_DEFAULT);

    public static final String PSDIAGRAM_SERVER = ResourceBundle.getBundle("application").getString(
            "psdiagramWebUrl");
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
     * Uloží celé aktuální nastavení do souboru (user.home)/.psdiagram/settings.xml. Jen pro první vytvoření souboru;
     * změny ukládá {@link #update}, aby jedna instance nepřepsala změny jiné, souběžně běžící instance.
     */
    public static synchronized void saveSettings()
    {
        if (jAXBcontext == null || jAXBmarshaller == null) {
            return; // nelze vytvořit xml :(
        }
        if (!WORKING_DIR.exists()) {
            if (!WORKING_DIR.mkdir()) {
                return; // nelze vytvořit složku :(
            }
        }
        try {
            jAXBmarshaller.marshal(settings, settingsFile);
        } catch (JAXBException ex) {
            MyExceptionHandler.handle(ex);
        }
    }

    /**
     * Změní nastavení v paměti a v souboru: pod zámkem souboru načte aktuální settings.xml (mohla ho mezitím změnit
     * jiná běžící instance), provede na něm změnu a zapíše ho zpět. Ostatní hodnoty v souboru zůstanou, jak jsou,
     * takže u každého nastavení platí poslední změna, ne poslední zavřená instance.
     *
     * @param change změna; provede se na nastavení v paměti i na kopii ze souboru
     * @return kopie nastavení ze souboru po změně, nebo null, když soubor nešel načíst (pak se zapíše celé nastavení
     * z paměti)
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
     * Načte do paměti aktuální nastavení ze souboru (např. při otevření okna Nastavení), kromě stavu tohoto okna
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
     * Při ukončení aplikace: zapíše stav tohoto okna ({@link #WINDOW_STATE}), aby se při příštím spuštění otevřel
     * diagram naposledy zavřeného okna. Ostatní nastavení se už uložila při své změně.
     */
    public static void saveWindowState()
    {
        final Settings mine = settings;
        update(s -> copyFields(mine, s, true));
    }

    /**
     * @return nastavení ze souboru, nebo null, když soubor neexistuje nebo nejde načíst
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
     * Zkopíruje ukládané hodnoty (pole s {@link XmlElement}): s {@code windowState} jen stav okna
     * ({@link #WINDOW_STATE}), jinak všechno ostatní.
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
            if (fontFamily.toLowerCase().equals("consolas")) { // je-li dostupny Consolas font, uprednostnim ten
                return new Font("consolas", Font.PLAIN, (int) size);
            }
        }
        //return getMyFont(size, "LiberationMono-Regular.ttf");
        return getMyFont(size, "DejaVuSansMono.ttf");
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
                        font = font.deriveFont(Font.PLAIN, size - 2); // DejaVuSansMono.ttf je vetsi
                    } else {
                        font = font.deriveFont(Font.PLAIN, size - 1); // DejaVuSansMono.ttf je vetsi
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
     * Tato třída reprezentuje nastavení aplikace.
     */
    @XmlRootElement(name = "settings")
    @XmlAccessorType(XmlAccessType.NONE)
    @XmlType(name = "settings")
    public final static class Settings
    {

        // nastavený layout
        @XmlElement(name = "selectedLayout")
        private String selectedLayout = EnumLayout.TBLRLayout.name();
        // nastavení proměnných
        @XmlElement(name = "blockScopeVariables")
        private boolean blockScopeVariables = false;
        // nastavení animace
        @XmlElement(name = "ballShine")
        private boolean ballShine = true;
        @XmlElement(name = "ballShineRadius")
        private int ballShineRadius = 200;
        @XmlElement(name = "fps")
        private int fps = 25;
        // poslední použitý adresář - informace pro nacitani/ukladani
        @XmlElement(name = "lastDir")
        private String lastDir;
        @XmlElement(name = "loadLastFlowchart")
        private boolean loadLastFlowchart = true;
        // aktuální, uložený soubor diagramu - slouží také k načtení při příštím spuštění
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
        // velikost rozhraní (HiDPI): auto / 100 / 200; čte ji také UiScale, ještě před načtením této třídy
        @XmlElement(name = "uiScale")
        private String uiScale = UiScale.SETTING_AUTO;
        // anonymní statistiky používání (LaunchPing, UsageStats)
        @XmlElement(name = "sendStatistics")
        private Boolean sendStatistics;
        // náhodné ID této instalace (uživatelského profilu), jen pro statistiky
        @XmlElement(name = "installId")
        private String installId;
        // verze při posledním spuštění (zjištění aktualizace)
        @XmlElement(name = "lastRunVersion")
        private String lastRunVersion;

        /**
         * @return true, mají-li se odesílat anonymní statistiky používání (výchozí stav)
         */
        public boolean isSendStatistics()
        {
            return sendStatistics == null || sendStatistics;
        }

        /**
         * Zapne/vypne odesílání anonymních statistik používání. Při vypnutí se smažou dosud nasbírané počty.
         *
         * @param sendStatistics true, mají-li se statistiky odesílat
         */
        public void setSendStatistics(boolean sendStatistics)
        {
            update(s -> s.sendStatistics = sendStatistics);
            if (!sendStatistics) {
                UsageStats.clear();
            }
        }

        /**
         * @return náhodné ID této instalace; při prvním volání se vytvoří a uloží
         */
        public String getInstallId()
        {
            if (installId == null || installId.isEmpty()) {
                final String newId = UUID.randomUUID().toString();
                // jiná běžící instance ho mohla mezitím vytvořit: pak platí to ze souboru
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
         * Vrátí, zda má animační kulička zářit, či nikoliv.
         *
         * @return true, když má animační kulička zářit
         */
        public boolean isBallShine()
        {
            return ballShine;
        }

        /**
         * Nastaví, zda má animační kulička zářit, či nikoliv.
         *
         * @param ballShine požadovaný stav záře animační kuličky
         */
        public void setBallShine(boolean ballShine)
        {
            update(s -> s.ballShine = ballShine);
        }

        /**
         * Vrátí nastavený radius dosvitu animační kuličky.
         *
         * @return nastavený radius dosvitu animační kuličky
         */
        public int getBallShineRadius()
        {
            return ballShineRadius;
        }

        /**
         * Nastaví radius dosvitu animační kuličky.
         *
         * @param ballShineRadius požadovaný radius dosvitu kuličky.
         */
        public void setBallShineRadius(int ballShineRadius)
        {
            update(s -> s.ballShineRadius = ballShineRadius);
        }

        /**
         * Vrátí, zda má být použit blokobý přístup k proměnným.
         *
         * @return true, když má být použit blokový přístup k proměnným
         */
        public boolean isBlockScopeVariables()
        {
            return blockScopeVariables;
        }

        /**
         * Nastaví, zda má být použit blokobý přístup k proměnným.
         *
         * @param blockScopeVariables true, má-li být použit blokobý přístup k
         * proměnným
         */
        public void setBlockScopeVariables(boolean blockScopeVariables)
        {
            update(s -> s.blockScopeVariables = blockScopeVariables);
        }

        /**
         * Vrátí nastavené odsazení vývojového diagramu při exportu.
         *
         * @return nastavené odsazení vývojového diagramu při exportu
         */
        public int getExportFlowchartPadding()
        {
            return exportFlowchartPadding;
        }

        /**
         * Nastaví odsazení vývojového diagramu při exportu.
         *
         * @param exportFlowchartPadding požadované odsazení vývojového diagramu
         * při exportu
         */
        public void setExportFlowchartPadding(int exportFlowchartPadding)
        {
            update(s -> s.exportFlowchartPadding = exportFlowchartPadding);
        }

        /**
         * Vrátí, zda je nastaveno transparentní pozadí pro export vývojového
         * diagramu.
         *
         * @return true, když je transparentní pozadí při exportu nastaveno
         */
        public boolean isExportTransparency()
        {
            return exportTransparency;
        }

        /**
         * Nastaví, zda má být použita při exportu vývojového diagramu
         * transparentní barva pozadí.
         *
         * @param exportTransparency true, když má být použita při exportu
         * vývojového diagramu transparentní barva pozadí
         */
        public void setExportTransparency(boolean exportTransparency)
        {
            update(s -> s.exportTransparency = exportTransparency);
        }

        /**
         * Vrátí poslední použitý adresář při otevíracím/ukládacím dialogu.
         *
         * @return poslední použitý adresář při otevíracím/ukládacím dialogu
         */
        public String getLastDir()
        {
            return lastDir;
        }

        /**
         * Nastaví poslední použitý adresář při otevíracím/ukládacím dialogu.
         *
         * @param lastDir poslední použitý adresář při otevíracím/ukládacím
         * dialogu
         */
        public void setLastDir(String lastDir)
        {
            update(s -> s.lastDir = lastDir);
        }

        /**
         * Vrátí umístění souboru aktuálně načteného vývojového diagramu.
         *
         * @return umístění souboru aktuálně načteného vývojového diagramu,
         * null, když vývojový diagram není uložen
         */
        public File getActualFlowchartFile()
        {
            return actualFlowchartFile;
        }

        /**
         * Nastaví umístění souboru aktuálně načteného vývojového diagramu
         *
         * @param actualFlowchartFile umístění souboru aktuálně načteného
         * vývojového diagramu
         */
        public void setActualFlowchartFile(File actualFlowchartFile)
        {
            update(s -> s.actualFlowchartFile = actualFlowchartFile);
        }

        /**
         * Vrátí true, je-li nastaveno načtení posledního diagramu po spuštění
         * aplikace.
         *
         * @return true, je-li nastaveno načtení posledního diagramu po spuštění
         * aplikace
         */
        public boolean isLoadLastFlowchart()
        {
            return loadLastFlowchart;
        }

        /**
         * Nastaví, zda se má po spuštění aplikace načítat poslední uložený
         * vývojový diagram
         *
         * @param loadLastFlowchart true, když se má po spuštění aplikace
         * načítat poslední uložený vývojový diagram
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
         * Vrátí textovou reprezentaci layoutu, který je právě vybrán, nebo má
         * být vybrán.
         *
         * @return textovou reprezentaci layoutu, který je právě vybrán, nebo má
         * být vybrán
         */
        public String getSelectedLayout()
        {
            return selectedLayout;
        }

        /**
         * Nastaví textovou reprezentaci layoutu, který je právě vybrán, nebo má
         * být vybrán.
         *
         * @param selectedLayout textová reprezentaci layoutu, který je právě
         * vybrán, nebo má být vybrán
         */
        public void setSelectedLayout(String selectedLayout)
        {
            update(s -> s.selectedLayout = selectedLayout);
        }

        /**
         * Vrátí hodnotu FPS, kterou má být obnovována animace.
         * <p/>
         * @return hodnota FPS, kterou má být obnovována animace
         */
        public int getFps()
        {
            return fps;
        }

        /**
         * Nastaví hodnotu FPS, kterou má být obnovována animace.
         * <p/>
         * @param fps hodnota FPS, kterou má být obnovována animace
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
         * Vrátí nastavenou velikost rozhraní (projeví se po restartu).
         *
         * @return "auto", "100" nebo "200"
         */
        public String getUiScale()
        {
            return UiScale.normalizeSetting(uiScale);
        }

        /**
         * Nastaví velikost rozhraní (projeví se po restartu).
         *
         * @param uiScale "auto", "100" nebo "200"; jiná hodnota znamená "auto"
         */
        public void setUiScale(String uiScale)
        {
            update(s -> s.uiScale = UiScale.normalizeSetting(uiScale));
        }

    }

}
