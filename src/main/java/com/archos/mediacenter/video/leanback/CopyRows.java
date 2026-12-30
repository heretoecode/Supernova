package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.net.Uri;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.files.PlaceName;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * #315 (owner, 26 Dec 2026; `versions-315/01`): the rows of every list that chooses between copies of one title. What
 * the copy is on top; under it its size and where it lives; an icon for the place, never two alike; the copy on this
 * device first and the one ticked.
 */
public final class CopyRows
{
    public static final String HEADING = "— Choose a Copy";
    static final String HERE = "On this Shield";
    /** One after the other for copies in the same kind of place, so no two rows have the same icon. */
    private static final String[][] ICONS = {
        {"tv", "local", "folder"},
        {"usbdrive", "hard drive", "files"},
        {"network", "integration", "cloud"}
    };
    private static final String[] MORE_ICONS = {"layers", "files-stack", "video-file", "film", "shapes"};

    private CopyRows()
    {
    }

    /** The copies on this device itself first, each kind of place best first. */
    public static <V extends Video> List<V> order(List<V> copies, Comparator<? super V> bestFirst)
    {
        List<V> ordered = new ArrayList<>(copies);
        ordered.sort(bestFirst);
        ordered.sort(Comparator.comparingInt(copy -> here(copy.getFileUri()) ? 0 : 1));
        return ordered;
    }

    /** On this device itself, not on a drive that can be pulled out. */
    static boolean here(Uri file)
    {
        return kind(file) == 0;
    }

    private static int kind(Uri file)
    {
        String scheme = file == null ? "unknown" : file.getScheme();
        boolean local = scheme == null || scheme.equalsIgnoreCase("file") || scheme.equalsIgnoreCase("content");
        return !local ? 2 : PlaceName.onDrive(file) ? 1 : 0;
    }

    /** What tells its drive or its server from another; null for this device itself. */
    public static String drive(Uri file)
    {
        return kind(file) == 2 ? file.getScheme() + "://" + file.getAuthority() : PlaceName.drive(file);
    }

    /** Where each file lives: "On this Shield", a drive or a connection by its name. */
    public static List<String> places(Context context, List<Uri> files)
    {
        PlaceName names = new PlaceName(context);
        List<String> places = new ArrayList<>();
        for (Uri file : files)
        {
            places.add(place(names, file));
        }
        return places;
    }

    static String place(PlaceName names, Uri file)
    {
        return here(file) ? HERE : names.of(file);
    }

    /** An icon for each file's place, no two alike. */
    public static List<String> icons(List<Uri> files)
    {
        Set<String> taken = new HashSet<>();
        List<String> icons = new ArrayList<>();
        for (Uri file : files)
        {
            String icon = free(ICONS[kind(file)], taken);
            icon = icon == null ? free(MORE_ICONS, taken) : icon;
            icon = icon == null ? "film" : icon;
            taken.add(icon);
            icons.add(icon);
        }
        return icons;
    }

    private static String free(String[] icons, Set<String> taken)
    {
        for (String icon : icons)
        {
            if (!taken.contains(icon))
            {
                return icon;
            }
        }
        return null;
    }

    /** "0.9 GB · On this Shield". */
    public static String second(long bytes, String place)
    {
        String size = DeleteWarning.size(bytes);
        return size.isEmpty() ? place : size + " · " + place;
    }

    /** The labels of a menu's rows, two lines each. Two that would read alike also say which folder they are in. */
    public static List<String> labels(Context context, List<? extends Video> copies)
    {
        List<String> places = places(context, files(copies));
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < copies.size(); i++)
        {
            Video copy = copies.get(i);
            String facts = PreviewVariants.facts(copy);
            labels.add((facts.isEmpty() ? copy.getFilenameNonCryptic() : facts) + "\n"
                       + second(copy.getSize(), places.get(i)));
        }
        List<String> told = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++)
        {
            String label = labels.get(i);
            boolean twin = labels.indexOf(label) != labels.lastIndexOf(label);
            String folder = folder(copies.get(i).getFileUri());
            told.add(twin && !folder.isEmpty() ? label + " · " + folder : label);
        }
        return told;
    }

    public static List<Uri> files(List<? extends Video> copies)
    {
        List<Uri> files = new ArrayList<>();
        for (Video copy : copies)
        {
            files.add(copy.getFileUri());
        }
        return files;
    }

    /** The name of the folder it is in. */
    static String folder(Uri file)
    {
        List<String> path = file == null ? List.of() : file.getPathSegments();
        return path.size() < 2 ? "" : path.get(path.size() - 2);
    }
}
