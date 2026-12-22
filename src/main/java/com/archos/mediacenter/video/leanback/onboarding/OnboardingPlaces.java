package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.leanback.files.ConnectionLine;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.leanback.files.FoldersPicker;
import com.archos.mediacenter.video.leanback.files.LibraryChanges;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** The places chosen for the library so far: folders on this device and its drives, and servers. */
final class OnboardingPlaces
{
    final List<File> folders = new ArrayList<>();
    final List<FilesPage.Connection> servers;

    private OnboardingPlaces(Set<String> roots, Context context)
    {
        List<FilesPage.Connection> network = new ArrayList<>();
        for (String root : new TreeSet<>(roots))
        {
            Uri place = Uri.parse(root);
            if (place.getScheme() == null || "file".equalsIgnoreCase(place.getScheme()))
            {
                folders.add(new File(String.valueOf(place.getPath())));
            }
            else
            {
                String given = FilesPageData.givenName(context, place);
                network.add(new FilesPage.Connection(given != null ? given : place.getHost(), place, null, 0, 0));
            }
        }
        servers = FilesPageData.byServer(network);
    }

    static OnboardingPlaces read(Context context)
    {
        return new OnboardingPlaces(PreferenceManager.getDefaultSharedPreferences(context)
                                        .getStringSet(BrowserSelection.ROOTS, Collections.emptySet()), context);
    }

    boolean any()
    {
        return !folders.isEmpty() || !servers.isEmpty();
    }

    /** The chosen folders on one drive; null means this device, which has everything not on one of the drives. */
    List<File> on(File drive, List<File> drives)
    {
        List<File> found = new ArrayList<>();
        for (File folder : folders)
        {
            File home = null;
            for (File one : drives)
            {
                home = inside(folder, one) ? one : home;
            }
            if (drive == null ? home == null : drive.equals(home))
            {
                found.add(folder);
            }
        }
        return found;
    }

    private static boolean inside(File folder, File drive)
    {
        return folder.equals(drive) || folder.getPath().startsWith(drive.getPath() + "/");
    }

    /** "2 folders", "Whole drive"; empty while none is chosen. */
    static String count(List<File> folders, File drive)
    {
        if (folders.isEmpty())
        {
            return "";
        }
        if (folders.contains(drive))
        {
            return "Whole drive";
        }
        return folders.size() + (folders.size() == 1 ? " folder" : " folders");
    }

    static List<Uri> places(List<File> folders)
    {
        List<Uri> places = new ArrayList<>();
        for (File folder : folders)
        {
            places.add(Uri.fromFile(folder));
        }
        return places;
    }

    /** What the picker brought back, in place of what was used there before; false when it could not be kept. */
    static boolean use(Context context, List<Uri> before, List<Uri> now)
    {
        return LibraryChanges.apply(context, selection -> {
            Set<String> stay = new HashSet<>();
            for (Uri place : now)
            {
                stay.add(BrowserSelection.canonical(place));
            }
            for (Uri place : before)
            {
                if (!stay.contains(BrowserSelection.canonical(place)))
                {
                    selection.remove(place);
                }
            }
            for (Uri place : now)
            {
                selection.include(place);
            }
        });
    }

    /**
     * Where a server's folders are looked for: the address it was signed in to, when everything used is inside it;
     * else the nearest folder that holds them all.
     */
    static Uri top(FilesPage.Connection server)
    {
        List<Uri> used = used(server);
        try
        {
            NetworkCredentialsDatabase.Credential login =
                NetworkCredentialsDatabase.getInstance().getCredential(server.root.toString());
            Uri address = login == null ? null : Uri.parse(login.getUriString());
            if (address != null && holds(address, used))
            {
                return address;
            }
        }
        catch (RuntimeException unavailable)
        {
            // No saved sign-ins to ask: the folders themselves say where to look.
        }
        Uri top = used.get(0);
        while (!holds(top, used) && !top.getPathSegments().isEmpty())
        {
            top = FoldersPicker.parent(top);
        }
        return top;
    }

    static List<Uri> used(FilesPage.Connection server)
    {
        List<Uri> used = new ArrayList<>(server.folders);
        used.removeIf(folder -> folder == null);
        if (used.isEmpty())
        {
            used.add(server.root);
        }
        return used;
    }

    private static boolean holds(Uri top, List<Uri> folders)
    {
        String key = BrowserSelection.canonical(top);
        for (Uri folder : folders)
        {
            if (!BrowserSelection.contains(key, BrowserSelection.canonical(folder)))
            {
                return false;
            }
        }
        return true;
    }

    /** "SFTP". */
    static String kind(Uri server)
    {
        return ConnectionLine.kind(server.getScheme());
    }

    /** The server alone, however its folders are spelt. */
    static String key(Uri server)
    {
        return (kind(server) + "://" + server.getHost() + ":" + server.getPort()).toLowerCase(Locale.ROOT);
    }

    static boolean signedIn(Uri server)
    {
        try
        {
            return NetworkCredentialsDatabase.getInstance().getCredential(server.toString()) != null;
        }
        catch (RuntimeException unavailable)
        {
            return false;
        }
    }
}
