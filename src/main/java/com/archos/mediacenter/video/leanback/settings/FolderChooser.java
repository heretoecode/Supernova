package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.leanback.files.SystemFolders;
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
 * ("Choose a folder for backups"), the location under it, "Current" beside the folder in use. OK on a folder opens it
 * (#332); Use this folder stands at the top of each one, New folder at the foot, and Back goes up again as far as where
 * the picker opened. Android's folder picker never opens from Settings.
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
    /** How many folders have been opened since the picker was; Back leaves them one by one. */
    private int deeper;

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

    static List<File> folders(File at)
    {
        File[] inside = at.listFiles(File::isDirectory);
        if (inside == null)
        {
            return Collections.emptyList();
        }
        List<File> list = new ArrayList<>(Arrays.asList(inside));
        list.removeIf(file -> SystemFolders.hides(file.getName(), true));
        list.sort((a, b) -> a.getName().toLowerCase(Locale.ROOT).compareTo(b.getName().toLowerCase(Locale.ROOT)));
        return list;
    }

    /** Films and TV keep the icons they have everywhere else; any other folder is a folder. Pure. */
    static String icon(String folder)
    {
        String name = folder.toLowerCase(Locale.ROOT);
        if (name.matches("(.*\\b)?(movies?|films?)"))
        {
            return "film";
        }
        return name.matches("tv( shows?| series)?|(.*\\b)?tv shows") ? "tv" : "folder";
    }

    /** What one row of the list says, shows and does. */
    private static final class Row
    {
        final String label;
        final String icon;
        final Runnable action;

        Row(String label, String icon, Runnable action)
        {
            this.label = label;
            this.icon = icon;
            this.action = action;
        }
    }

    private void open(File at)
    {
        open(at, null);
    }

    /** {@code from}: the folder just left with Up or Back, where the remote stays. */
    private void open(File at, File from)
    {
        File root = android.os.Environment.getExternalStorageDirectory();
        boolean top = at.getPath().equals(root.getPath()) || drives.containsKey(at.getPath());
        List<Row> rows = new ArrayList<>();
        rows.add(new Row("— " + (drives.isEmpty() ? BackupFolder.label(at) : label(at, drives)), null, null));
        rows.add(new Row("Use this folder", "check", () -> chosen.accept(at)));
        Runnable up = top ? drives.isEmpty() ? null : () -> drives(root, at)
            : at.getParentFile() == null ? null : () -> open(at.getParentFile(), at);
        if (up != null)
        {
            rows.add(new Row("Up", "arrow-up", up));
        }
        int focus = 1;
        for (File folder : folders(at))
        {
            boolean inUse = folder.getPath().equals(current.getPath());
            focus = folder.equals(from) ? rows.size() : focus;
            rows.add(new Row(PreviewDialog.name(folder.getName()) + (inUse ? " · Current" : "") + "   ›",
                             icon(folder.getName()), () -> {
                deeper++;
                open(folder);
            }));
        }
        rows.add(new Row("— ", null, null));
        rows.add(new Row("New folder", "folder-plus", () -> newFolder(at)));
        Dialog shown = choose(rows, focus);
        if (shown != null && deeper > 0 && up != null)
        {
            shown.setOnCancelListener(back -> {
                deeper--;
                up.run();
            });
        }
    }

    private Dialog choose(List<Row> rows, int focus)
    {
        String[] labels = new String[rows.size()];
        String[] icons = new String[rows.size()];
        for (int index = 0; index < labels.length; index++)
        {
            labels[index] = rows.get(index).label;
            icons[index] = rows.get(index).icon;
        }
        return PreviewDialog.choose(context, title, labels, icons, focus, index -> rows.get(index).action.run());
    }

    /** This device and the drives plugged into it. */
    private void drives(File device, File from)
    {
        List<Row> rows = new ArrayList<>();
        List<String> places = new ArrayList<>(drives.keySet());
        places.add(0, device.getPath());
        for (String place : places)
        {
            boolean inUse = (current.getPath() + "/").startsWith(place + "/");
            boolean here = place.equals(device.getPath());
            rows.add(new Row((here ? "This device" : drives.get(place)) + (inUse ? " · Current" : "") + "   ›",
                             here ? "tv" : "usbdrive", () -> {
                deeper++;
                open(new File(place));
            }));
        }
        choose(rows, Math.max(0, places.indexOf(from.getPath())));
    }

    private void newFolder(File at)
    {
        PreviewTextInput.show(context, "New folder", "", 60, name -> {
            String clean = name == null ? "" : name.trim().replace('/', ' ');
            File made = new File(at, clean);
            if (!clean.isEmpty() && (made.isDirectory() || made.mkdirs()))
            {
                deeper++;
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
