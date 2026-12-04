/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.gui;

import cz.miroslavbartyzal.psdiagram.app.global.SettingsHolder;
import cz.miroslavbartyzal.psdiagram.app.gui.dialog.MyJOptionPane;
import java.io.File;
import java.util.Iterator;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * <p>
 * This class represents a generic form for saving/opening files.</p>
 *
 * <p>
 * It holds an enum that describes the set of usable filters. These
 * filters can be applied when choosing a file or when saving it.<br />
 * For the user's comfort, the class automatically stores the last used directory via the SettingsHolder class,
 * so that it can use it as the default directory the next time the dialog is
 * invoked.</p>
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class MyFileChooser
{

    /**
     * An enum that describes the set of usable filters. These
     * filters can be applied when choosing a file or when saving it.
     */
    public static enum FilterType
    {

        IMAGE
                {
                    private final FileFilter[] filters;

                    {
                        TreeSet<String> formats = new TreeSet<>();
                        for (String format : ImageIO.getWriterFormatNames()) {
                            if (!format.toLowerCase().equals("wbmp")) {
                                formats.add(format.toLowerCase());
                            }
                        }
                        filters = new FileFilter[formats.size()];
                        int i = 0;
                        for (Iterator<String> it = formats.iterator(); it.hasNext(); i++) {
                            String format = it.next();
                            filters[i] = new FileNameExtensionFilter("*." + format, format);
                        }
                    }

                    @Override
                    FileFilter[] getFileFilters()
                    {
                        return filters;
                    }

                    @Override
                    FileFilter getDefaultFileFilter()
                    {
                        for (FileFilter fileFilter : filters) {
                            if (fileFilter.getDescription().equals("*.png")) {
                                return fileFilter;
                            }
                        }
                        return null;
                    }
                },
        PDF
                {
                    private final FileFilter[] filters = {
                        new FileNameExtensionFilter("*.pdf", "pdf")
                    };

                    @Override
                    FileFilter[] getFileFilters()
                    {
                        return filters;
                    }

                    @Override
                    FileFilter getDefaultFileFilter()
                    {
                        return filters[0];
                    }
                },
        XML
                {
                    private final FileFilter[] filters = {
                        new FileNameExtensionFilter("*.xml", "xml")
                    };

                    @Override
                    FileFilter[] getFileFilters()
                    {
                        return filters;
                    }

                    @Override
                    FileFilter getDefaultFileFilter()
                    {
                        return filters[0];
                    }
                },
        PSDIAGRAM
                {
                    private final FileFilter[] filters = {
                        new FileNameExtensionFilter("*.psdiagram", "psdiagram")
                    };

                    @Override
                    FileFilter[] getFileFilters()
                    {
                        return filters;
                    }

                    @Override
                    FileFilter getDefaultFileFilter()
                    {
                        return filters[0];
                    }
                },
        XML_AND_PSDIAGRAM
                {
                    private final FileFilter[] filters = {
                        new FileNameExtensionFilter("*.psdiagram, *.xml", "psdiagram", "xml")
                    };

                    @Override
                    FileFilter[] getFileFilters()
                    {
                        return filters;
                    }

                    @Override
                    FileFilter getDefaultFileFilter()
                    {
                        return filters[0];
                    }
                };

        abstract FileFilter[] getFileFilters();

        abstract FileFilter getDefaultFileFilter();

    }

    /**
     * Creates a dialog for saving files with the given parameters.
     * <p/>
     * @param filterType the type of filter to apply to the files
     * @param title the title of the save dialog
     * @param defaultFileName the default name of the saved file
     * @return the chosen location and name of the file to save
     */
    public static File saveFileDialog(FilterType filterType, String title, String defaultFileName)
    {
        if (defaultFileName == null || defaultFileName.equals("")) {
            defaultFileName = "Bez_názvu";
        }
        JFileChooser jFileChooser = new JFileChooser(SettingsHolder.settings.getLastDir())
        {
            @Override
            public void approveSelection()
            {
                File f = checkExtension(getSelectedFile(),
                        ((FileNameExtensionFilter) this.getFileFilter()).getExtensions()[0]);
                if (getDialogType() == SAVE_DIALOG && f.exists()) {
                    int result = MyJOptionPane.showConfirmDialog(this, "Soubor již existuje, přepsat?",
                            "Přepsat soubor?", JOptionPane.YES_NO_CANCEL_OPTION,
                            JOptionPane.WARNING_MESSAGE);
                    switch (result) {
                        case JOptionPane.YES_OPTION:
                            super.approveSelection();
                            return;
                        case JOptionPane.NO_OPTION:
                        case JOptionPane.CLOSED_OPTION:
                            return;
                        case JOptionPane.CANCEL_OPTION:
                            cancelSelection();
                            return;
                    }
                }
                super.approveSelection();
            }
        };
        jFileChooser.setDialogTitle(title);
        jFileChooser.setSelectedFile(new File(defaultFileName));
        jFileChooser.setAcceptAllFileFilterUsed(false);

        for (FileFilter fileFilter : filterType.getFileFilters()) {
            jFileChooser.addChoosableFileFilter(fileFilter);
        }
        jFileChooser.setFileFilter(filterType.getDefaultFileFilter());

        if (jFileChooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            SettingsHolder.settings.setLastDir(jFileChooser.getCurrentDirectory().getPath());
            return checkExtension(jFileChooser.getSelectedFile(),
                    ((FileNameExtensionFilter) jFileChooser.getFileFilter()).getExtensions()[0]);
        } else {
            return null;
        }
    }

    /**
     * Creates a dialog for opening files with the given parameters.
     * <p/>
     * @param filterType the type of filter to apply to the files
     * @param title the title of the open dialog
     * @return the chosen location and name of the file to open
     */
    public static File openFileDialog(FilterType filterType, String title)
    {
        JFileChooser jFileChooser = new JFileChooser(SettingsHolder.settings.getLastDir());
        jFileChooser.setDialogTitle(title);
        jFileChooser.setAcceptAllFileFilterUsed(false);

        for (FileFilter fileFilter : filterType.getFileFilters()) {
            jFileChooser.addChoosableFileFilter(fileFilter);
        }
        jFileChooser.setFileFilter(filterType.getDefaultFileFilter());

        if (jFileChooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            SettingsHolder.settings.setLastDir(jFileChooser.getCurrentDirectory().getPath());
            return jFileChooser.getSelectedFile();
        } else {
            return null;
        }
    }

    private static File checkExtension(File file, String extension)
    {
        if (file.getName().endsWith("." + extension)) {
            return file;
        } else {
            return new File(file.getPath() + "." + extension);
        }
    }

}
