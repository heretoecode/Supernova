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
import java.util.Map;
import java.util.function.Consumer;

/**
 * The one folder picker (RULES §7b), for backups, subtitle fonts and copies: a title that states the task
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
    /** The drives plugged in, folder to name: Up from a drive's own top leads to them. */
    private final Map<String, String> drives;

    private FolderChooser(Context context, String title, File current, Map<String, String> drives,
                          Consumer<File> chosen)
    {
        this.drives = drives;
        this.context = context;
        this.title = title;
        this.current = current;
        this.chosen = chosen;
    }

    /** {@code current} is the folder in use, or null when none is. */
    public static void show(Context context, String title, File current, Consumer<File> chosen)
    {
        show(context, title, current, Collections.emptyMap(), chosen);
    }

    /** The same picker where a folder on a plugged-in drive will do too ({@code drives}: folder to name). */
    public static void show(Context context, String title, File current, Map<String, String> drives,
                            Consumer<File> chosen)
    {
        File device = android.os.Environment.getExternalStorageDirectory();
        if (current == null)
        {
            new FolderChooser(context, title, device, drives, chosen).open(device);
            return;
        }
        File start = current.isDirectory() ? current.getParentFile() : nearest(current);
        // A drive that was pulled out leaves only /storage: begin on the device itself.
        boolean nowhere = start == null || start.getPath().equals("/storage") || start.getPath().equals("/");
        new FolderChooser(context, title, current, drives, chosen).open(nowhere ? device : start);
    }

    /** "This device › Movies", or "Holiday drive › Films" for a folder on a plugged-in drive. */
    public static String label(File folder, Map<String, String> drives)
    {
        for (Map.Entry<String, String> drive : drives.entrySet())
        {
            if ((folder.getPath() + "/").startsWith(drive.getKey() + "/"))
            {
                String inside = folder.getPath().substring(drive.getKey().length()).replaceAll("^/+", "");
                return inside.isEmpty() ? drive.getValue() : drive.getValue() + " › " + inside.replace("/", " › ");
            }
        }
        String place = BackupFolder.label(folder);
        String missing = "storage › ";
        if (place.startsWith(missing) && folder.getPath().startsWith("/storage/"))
        {
            String[] parts = place.split(" › ", 3);
            return "Drive not connected" + (parts.length > 2 ? " › " + parts[2] : "");
        }
        return "This device".equals(place) ? place : "This device › " + place;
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
        List<String> rows = new ArrayList<>();
        rows.add("— " + BackupFolder.label(at));
        rows.add("Use this folder");
        if (canGoUp)
        {
            rows.add("‹ Up");
        }
        for (File folder : folders)
        {
            boolean inUse = folder.getPath().equals(current.getPath());
            rows.add(PreviewDialog.name(folder.getName()) + (inUse ? " · Current" : "") + "   ›");
        }
        rows.add("— ");
        rows.add("New folder");
        return rows;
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
        File root = android.os.Environment.getExternalStorageDirectory();
        boolean top = at.getPath().equals(root.getPath()) || drives.containsKey(at.getPath());
        boolean canGoUp = top ? !drives.isEmpty() : at.getParentFile() != null;
        List<File> folders = folders(at);
        List<String> rows = rows(at, folders, current, canGoUp);
        if (!drives.isEmpty())
        {
            rows.set(0, "— " + label(at, drives));
        }
        int first = canGoUp ? 3 : 2;
        PreviewDialog.choose(context, title, rows.toArray(new String[0]), 1, Collections.emptySet(), index -> {
            String row = rows.get(index);
            if (row.equals("Use this folder"))
            {
                chosen.accept(at);
            }
            else if (row.equals("‹ Up") && top)
            {
                drives(root);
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

    /** This device and the drives plugged into it. */
    private void drives(File device)
    {
        List<String> places = new ArrayList<>(drives.keySet());
        places.add(0, device.getPath());
        String[] names = new String[places.size()];
        for (int index = 0; index < names.length; index++)
        {
            boolean inUse = (current.getPath() + "/").startsWith(places.get(index) + "/");
            String name = index == 0 ? "This device" : drives.get(places.get(index));
            names[index] = name + (inUse ? " · Current" : "") + "   ›";
        }
        PreviewDialog.choose(context, title, names, 0, Collections.emptySet(),
                             index -> open(new File(places.get(index))));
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
