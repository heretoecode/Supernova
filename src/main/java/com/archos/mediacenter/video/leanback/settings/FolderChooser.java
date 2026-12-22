package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Settings' one folder picker (RULES §7b), for Backups folder and Custom fonts folder: a title that states the task
 * ("Choose a folder for backups"), the location under it, "Current" beside the folder in use; OK on a folder offers
 * Use this folder · Open; New folder at the foot. Android's folder picker never opens from Settings.
 */
public final class FolderChooser
{
    static final String BACKUPS = "Choose a folder for backups";
    public static final String FONTS = "Choose a folder for subtitle fonts";
    private final Context context;
    private final String title;
    private final File current;
    private final Consumer<File> chosen;
    /** Nothing above this folder is offered; its name in words, or null for this device's own storage. */
    private final File root;
    private final String rootName;

    private FolderChooser(Context context, String title, File current, Consumer<File> chosen)
    {
        this(context, title, current, chosen, android.os.Environment.getExternalStorageDirectory(), null);
    }

    private FolderChooser(Context context, String title, File current, Consumer<File> chosen, File root,
                          String rootName)
    {
        this.context = context;
        this.title = title;
        this.current = current;
        this.chosen = chosen;
        this.root = root;
        this.rootName = rootName;
    }

    /** Onboarding: the folders of one drive ("Media Drive › Films"), never above its top. */
    public static void showDrive(Context context, String title, File drive, String name, Consumer<File> chosen)
    {
        new FolderChooser(context, title, drive, chosen, drive, name).open(drive);
    }

    /** {@code current} is the folder in use, or null when none is. */
    public static void show(Context context, String title, File current, Consumer<File> chosen)
    {
        if (current == null)
        {
            File root = android.os.Environment.getExternalStorageDirectory();
            new FolderChooser(context, title, root, chosen).open(root);
            return;
        }
        File start = current.isDirectory() ? current.getParentFile() : nearest(current);
        new FolderChooser(context, title, current, chosen).open(start == null ? current : start);
    }

    /** A folder's place in plain words, as the rows under a setting show it. */
    public static String label(File folder)
    {
        return BackupFolder.label(folder);
    }

    private static File nearest(File folder)
    {
        File at = folder;
        while (at != null && !at.isDirectory())
        {
            at = at.getParentFile();
        }
        return at;
    }

    /** The rows for one folder: the location, Up, each folder inside (Current marked), then New folder. Pure. */
    static List<String> rows(File at, List<File> folders, File current, boolean canGoUp)
    {
        return rows(BackupFolder.label(at), folders, current, canGoUp);
    }

    private static List<String> rows(String place, List<File> folders, File current, boolean canGoUp)
    {
        List<String> rows = new ArrayList<>();
        rows.add("— " + place);
        rows.add("Use this folder");
        if (canGoUp)
        {
            rows.add("‹ Up");
        }
        for (File folder : folders)
        {
            boolean inUse = folder.getPath().equals(current.getPath());
            rows.add(folder.getName() + (inUse ? " · Current" : "") + "   ›");
        }
        rows.add("— ");
        rows.add("New folder");
        return rows;
    }

    private String place(File at)
    {
        if (rootName == null)
        {
            return BackupFolder.label(at);
        }
        String below = at.getPath().substring(root.getPath().length());
        return rootName + below.replace("/", " › ");
    }

    static List<File> folders(File at)
    {
        File[] inside = at.listFiles(File::isDirectory);
        if (inside == null)
        {
            return Collections.emptyList();
        }
        List<File> list = new ArrayList<>(Arrays.asList(inside));
        list.removeIf(file -> file.getName().startsWith("."));
        list.sort((a, b) -> a.getName().toLowerCase(Locale.ROOT).compareTo(b.getName().toLowerCase(Locale.ROOT)));
        return list;
    }

    private void open(File at)
    {
        boolean canGoUp = !at.getPath().equals(root.getPath()) && at.getParentFile() != null;
        List<File> folders = folders(at);
        List<String> rows = rows(place(at), folders, current, canGoUp);
        int first = canGoUp ? 3 : 2;
        PreviewDialog.choose(context, title, rows.toArray(new String[0]), 1, Collections.emptySet(), index -> {
            String row = rows.get(index);
            if (row.equals("Use this folder"))
            {
                chosen.accept(at);
            }
            else if (row.equals("‹ Up"))
            {
                open(at.getParentFile());
            }
            else if (row.equals("New folder"))
            {
                newFolder(at);
            }
            else if (index >= first && index - first < folders.size())
            {
                folderActions(folders.get(index - first), at);
            }
        });
    }

    /** OK on a folder: Use this folder · Open. */
    private void folderActions(File folder, File at)
    {
        String[] actions = {"Use this folder", "Open"};
        PreviewDialog.choose(context, folder.getName(), actions, 0, Collections.emptySet(), index -> {
            if (index == 0)
            {
                chosen.accept(folder);
            }
            else
            {
                open(folder);
            }
        });
    }

    private void newFolder(File at)
    {
        PreviewTextInput.show(context, "New folder", "", 60, name -> {
            String clean = name == null ? "" : name.trim().replace('/', ' ');
            File made = new File(at, clean);
            if (!clean.isEmpty() && (made.isDirectory() || made.mkdirs()))
            {
                open(made);
            }
            else
            {
                PreviewDialog.message(context, "New folder", "This folder could not be made here.", false,
                                      new String[] {"Close"}, 0, index -> {
                                      });
                open(at);
            }
        });
    }
}
