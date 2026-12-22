package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.PreviewAutoScanPolicy;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.leanback.onboarding.Onboarding;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Changes to what the library scans, made from Files (add a folder or connection, exclude, remove): the same
 * transaction the old browser used (library roots and exclusions, then NOVA's indexed folders), then a scan.
 */
public final class LibraryChanges
{
    private LibraryChanges()
    {
    }

    /** Applies one change; false when it could not be saved (nothing changes then). */
    public static boolean apply(Context context, Consumer<BrowserSelection> change)
    {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        BrowserSelection selection = new BrowserSelection(
            preferences.getStringSet(BrowserSelection.ROOTS, Collections.emptySet()),
            preferences.getStringSet(BrowserSelection.EXCLUSIONS, Collections.emptySet()));
        try
        {
            selection.seedExisting(existing(context));
            change.accept(selection);
        }
        catch (RuntimeException unusable)
        {
            return false;
        }
        if (!selection.changed())
        {
            finishSetUp(context);
            return true;
        }
        boolean written;
        try
        {
            written = ShortcutDbAdapter.VIDEO.applySupernovaRoots(
                context, selection.added(), selection.removed(),
                () -> preferences.edit()
                    .putStringSet(BrowserSelection.ROOTS, new LinkedHashSet<>(selection.roots))
                    .putStringSet(BrowserSelection.EXCLUSIONS, new LinkedHashSet<>(selection.exclusions))
                    .putBoolean("supernova_library_policy_initialized", true)
                    .commit());
        }
        catch (RuntimeException failed)
        {
            written = false;
        }
        if (written)
        {
            selection.applied();
            if (!Onboarding.holdsScanning() && !finishSetUp(context))
            {
                PreviewLibraryScan.requestAfterChanges(context);
            }
        }
        return written;
    }

    /**
     * R293: a library with a folder in it is set up, so scanning may start. Only the old browser's Save & Finish said
     * so, and on a fresh install the folders added in Files (or put back by a restore) were kept but never looked in.
     * True when this was the moment: the scan times are set and the first scan has been asked for. While Home's
     * steps are open nothing is scanned: Finish does that (ONBOARDING.md).
     */
    public static boolean finishSetUp(Context context)
    {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (Onboarding.holdsScanning() || SupernovaLibraryPolicy.configured(context)
            || preferences.getStringSet(BrowserSelection.ROOTS, Collections.emptySet()).isEmpty())
        {
            return false;
        }
        preferences.edit().putBoolean("supernova_onboarding_complete", true).commit();
        PreviewAutoScanPolicy.initialise(context);
        PreviewLibraryScan.requestAfterChanges(context);
        return true;
    }

    /** True when the library leaves this place out (it or a folder above it was excluded). */
    public static boolean excluded(Context context, Uri uri)
    {
        try
        {
            String key = BrowserSelection.canonical(uri);
            Set<String> exclusions = PreferenceManager.getDefaultSharedPreferences(context)
                .getStringSet(BrowserSelection.EXCLUSIONS, Collections.emptySet());
            for (String excluded : exclusions)
            {
                if (BrowserSelection.contains(excluded, key))
                {
                    return true;
                }
            }
        }
        catch (RuntimeException unusable)
        {
            return false;
        }
        return false;
    }

    /** P2: every place the library already holds (its roots and its indexed folders). */
    static List<Uri> inLibrary(Context context)
    {
        List<Uri> places = new ArrayList<>(existing(context));
        Set<String> roots = PreferenceManager.getDefaultSharedPreferences(context)
            .getStringSet(BrowserSelection.ROOTS, Collections.emptySet());
        for (String root : roots)
        {
            if (root != null && !root.isEmpty())
            {
                places.add(Uri.parse(root));
            }
        }
        return places;
    }

    private static List<Uri> existing(Context context)
    {
        List<Uri> locations = new ArrayList<>();
        try (Cursor cursor = ShortcutDbAdapter.VIDEO.queryAllShortcuts(context))
        {
            if (cursor == null)
            {
                return locations;
            }
            for (ShortcutDbAdapter.Shortcut shortcut : ShortcutDbAdapter.VIDEO.cursorToShortcutList(cursor))
            {
                if (shortcut.getUri() != null)
                {
                    locations.add(Uri.parse(shortcut.getUri()));
                }
            }
        }
        catch (RuntimeException unavailable)
        {
            // No indexed-folder table yet: only the roots already in the preferences count.
        }
        return locations;
    }
}
