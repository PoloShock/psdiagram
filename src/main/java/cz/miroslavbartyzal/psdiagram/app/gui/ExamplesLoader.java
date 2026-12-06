package cz.miroslavbartyzal.psdiagram.app.gui;

import cz.miroslavbartyzal.psdiagram.app.flowchart.Flowchart;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutElement;
import cz.miroslavbartyzal.psdiagram.app.flowchart.layouts.LayoutSegment;
import cz.miroslavbartyzal.psdiagram.app.global.GlobalFunctions;
import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import cz.miroslavbartyzal.psdiagram.app.global.MyExceptionHandler;
import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.global.UiLanguage;
import cz.miroslavbartyzal.psdiagram.app.persistence.FlowchartSaveContainer;
import jakarta.xml.bind.JAXBException;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;
import javax.swing.JMenu;
import javax.swing.JMenuItem;

/**
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public class ExamplesLoader
{

    /**
     * The folder of the user's own algorithms, shown in every UI language.
     */
    public static final String EXAMPLES_DIR = "examples";
    /**
     * The folder of the algorithms shipped with PS Diagram in the UI language ("examples-cs", "examples-en"), next to
     * the jar.
     */
    public static final String SHIPPED_EXAMPLES_DIR = EXAMPLES_DIR + "-" + UiLanguage.current().code();
    public static final File MY_DIR_SHIPPED_EXAMPLES = new File(SettingsHolder.MY_DIR, SHIPPED_EXAMPLES_DIR);
    public static final File MY_WORKING_DIR_SHIPPED_EXAMPLES = new File(SettingsHolder.MY_WORKING_DIR,
            SHIPPED_EXAMPLES_DIR);
    public static final File WORKING_DIR_EXAMPLES = new File(SettingsHolder.WORKING_DIR,
            EXAMPLES_DIR);
    public static final File MY_DIR_EXAMPLES = new File(SettingsHolder.MY_DIR, EXAMPLES_DIR);
    public static final File MY_WORKING_DIR_EXAMPLES = new File(SettingsHolder.MY_WORKING_DIR,
            EXAMPLES_DIR);

    public static ArrayList<Component> getExamplesMenuItems(
            ExampleActionListener exampleActionListener)
    {
        TreeSet<File> examples = new TreeSet<>(new Comparator<File>()
        {
            @Override
            public int compare(File f1, File f2)
            {
                // the path inside its examples folder, so the shipped and the user's algorithms sort together
                String path1 = f1.getAbsolutePath().replaceFirst("^.+" + EXAMPLES_DIR + "(-[a-z]+)?", "");
                String path2 = f2.getAbsolutePath().replaceFirst("^.+" + EXAMPLES_DIR + "(-[a-z]+)?", "");
                String path1L = path1.toLowerCase(Locale.ENGLISH);
                String path2L = path2.toLowerCase(Locale.ENGLISH);
                if (!path1L.equals(path2L)) {
                    return path1L.compareTo(path2L); // measure to have 'b' immediately after capital 'B' :)
                } else {
                    return path1.compareTo(path2); // keep case sensitive sort though
                }
            }
        });
        examples.addAll(loadFiles());

        if (!examples.isEmpty()) {
            return loadExamples(examples, exampleActionListener);
        } else {
            ArrayList<Component> ret = new ArrayList<>();
            JMenuItem item = new JMenuItem(I18n.tr("library.empty"));
            item.setEnabled(false);
            item.setToolTipText(getExamplesLocationLoadToolTip());
            ret.add(item);
            return ret;
        }
    }

    public static ArrayList<File> loadFiles()
    {
        ArrayList<File> files = new ArrayList<>();
        if (MY_DIR_SHIPPED_EXAMPLES.exists()) {
            files.addAll(loadFiles(MY_DIR_SHIPPED_EXAMPLES));
        }
        if (!MY_DIR_SHIPPED_EXAMPLES.equals(MY_WORKING_DIR_SHIPPED_EXAMPLES)
                && MY_WORKING_DIR_SHIPPED_EXAMPLES.exists()) {
            files.addAll(loadFiles(MY_WORKING_DIR_SHIPPED_EXAMPLES));
        }
        if (WORKING_DIR_EXAMPLES.exists() || WORKING_DIR_EXAMPLES.mkdirs()) {
            files.addAll(loadFiles(WORKING_DIR_EXAMPLES));
        }
        if (MY_DIR_EXAMPLES.exists()) {
            files.addAll(loadFiles(MY_DIR_EXAMPLES));
        }
        if (!MY_DIR_EXAMPLES.equals(MY_WORKING_DIR_EXAMPLES) && MY_WORKING_DIR_EXAMPLES.exists()) {
            files.addAll(loadFiles(MY_WORKING_DIR_EXAMPLES));
        }
        return files;
    }

    public static ArrayList<File> loadFiles(File parentDirectory)
    {
        ArrayList<File> files = new ArrayList<>();
        for (File f : parentDirectory.listFiles()) {
            if (!f.isDirectory()) {
                if (isValidFlowchartFile(f, true)) {
                    files.add(f);
                }
            } else {
                ArrayList<File> subFiles = loadFiles(f);
                if (!subFiles.isEmpty()) {
                    files.add(f);
                    for (File file : subFiles) {
                        files.add(file);
                    }
                }
            }
        }
        return files;
    }

    private static ArrayList<Component> loadExamples(SortedSet<File> filesCollection,
            final ExampleActionListener exampleActionListener)
    {
        ArrayList<Component> jMenuItems = new ArrayList<>();
        int dirsAddedCount = 0;
        while (!filesCollection.isEmpty()) {
            File f = filesCollection.first();
            filesCollection.remove(f);
            if (!f.isDirectory()) {
                JMenuItem item = new JMenuItem(f.getName().substring(0, f.getName().lastIndexOf(
                        ".")));
                item.setToolTipText(f.getAbsolutePath());
                item.setActionCommand(f.getAbsolutePath());
                item.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent e)
                    {
                        exampleActionListener.exampleActionPerformed(e.getActionCommand());
                    }
                });
                item.setIcon(new javax.swing.ImageIcon(ExamplesLoader.class.getResource(
                        "/img/menuitems/16-File.png")));
                jMenuItems.add(item);
            } else {
                JMenu subMenu = new JMenu(f.getName());
                for (File toFile : filesCollection) {
                    if (!toFile.getAbsolutePath().startsWith(f.getAbsolutePath()) || toFile.equals(
                            filesCollection.last())) {
                        ArrayList<Component> subItems;
                        if (!toFile.getAbsolutePath().startsWith(f.getAbsolutePath())) {
                            subItems = loadExamples(filesCollection.headSet(toFile),
                                    exampleActionListener);
                        } else {
                            subItems = loadExamples(filesCollection, exampleActionListener);
                        }
                        for (Component component : subItems) {
                            subMenu.add(component);
                        }
                        break;
                    }
                }
                subMenu.setIcon(new javax.swing.ImageIcon(ExamplesLoader.class.getResource(
                        "/img/menuitems/16-Open.png")));
                jMenuItems.add(dirsAddedCount, subMenu);
                dirsAddedCount++;
            }
        }
        if (dirsAddedCount > 0) {
            jMenuItems.add(dirsAddedCount, new javax.swing.JPopupMenu.Separator());
        }
        return jMenuItems;
    }

    public static boolean isValidFlowchartFile(File file, boolean tryToLoadIt)
    {
        if (file.getName().endsWith(".xml") || file.getName().endsWith(".psdiagram")) {
            if (!tryToLoadIt) {
                return true;
            }
            try {
                if (file.getName().endsWith(".xml")) {
                    Flowchart<LayoutSegment, LayoutElement> flowchart = GlobalFunctions.unsafeCast(
                            MainWindow.unmarshal(file));
                } else {
                    FlowchartSaveContainer flowchartSaveContainer = GlobalFunctions.unsafeCast(
                            MainWindow.unmarshal(file));
                }
                return true;
            } catch (JAXBException | FileNotFoundException ex) {
                MyExceptionHandler.handle(ex);
            }
        }
        return false;
    }

    public static String getExamplesLocationLoadToolTip()
    {
        String folders = MY_DIR_SHIPPED_EXAMPLES + "<br />" + WORKING_DIR_EXAMPLES + "<br />" + MY_DIR_EXAMPLES;
        if (!MY_WORKING_DIR_EXAMPLES.equals(MY_DIR_EXAMPLES)) {
            folders += "<br />" + MY_WORKING_DIR_EXAMPLES;
        }
        return I18n.tr("library.locations", folders);
    }

    public interface ExampleActionListener
    {

        public void exampleActionPerformed(String examplePath);

    }

}
