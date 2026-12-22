package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.leanback.files.ConnectionLine;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.leanback.files.LibraryChanges;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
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

    /** "Movies, TV Shows"; a whole drive is "The whole drive". */
    static String names(List<File> folders, File drive)
    {
        List<String> names = new ArrayList<>();
        for (File folder : folders)
        {
            names.add(folder.equals(drive) ? "The whole drive" : folder.getName());
        }
        return String.join(", ", names);
    }

    static boolean add(Context context, File folder)
    {
        return LibraryChanges.apply(context, selection -> selection.include(Uri.fromFile(folder)));
    }

    static boolean remove(Context context, File folder)
    {
        return LibraryChanges.apply(context, selection -> selection.remove(Uri.fromFile(folder)));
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
