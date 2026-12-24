package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.browser.DeleteRun;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.utils.VideoUtils;
import com.archos.mediaprovider.video.MissingMediaActions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * R36 (owner, 10 Dec 2026): each delete first tried a Put.io WebDAV copy (refused: Put.io's message) and a second SFTP
 * source (sign-in refused) before the real connection deleted the file. Put.io was removed two or three weeks before,
 * and Files › Connections listed only the one SFTP connection, yet two SFTP sources were scanned every time. The
 * library still held records of connections the owner no longer has.
 *
 * Files › Connections is the list of the owner's connections. A network place or copy that no connection there holds
 * is stale: self-repair takes the place out of the scanned sources (so it is scanned no more) and removes its copies'
 * records from the library (never a file on a server), and a delete never tries such a copy. Nothing is done when the
 * connection list can't be read, so a passing read failure never empties the library.
 */
public final class StaleConnections
{
    static final Set<String> NETWORK = new HashSet<>(Arrays.asList(
        "sftp", "sshj", "smb", "smbj", "ftp", "ftps", "webdav", "webdavs"));

    private StaleConnections()
    {
    }

    /** True for a network address that none of these connections holds. Local and other addresses: false. Pure. */
    static boolean stale(Uri address, Collection<Uri> connections)
    {
        if (address == null || address.getScheme() == null || connections == null || connections.isEmpty())
            return false;
        if (!NETWORK.contains(address.getScheme().toLowerCase(Locale.ROOT)))
            return false;
        String key = ConnectionIdentity.key(address);
        for (Uri connection : connections)
        {
            String root = ConnectionIdentity.key(connection);
            if (root.isEmpty())
                continue;
            // The place is the connection, lies inside it, or (a server added at its top) holds it.
            if (key.equals(root) || key.startsWith(root + "/") || root.startsWith(key + "/"))
                return false;
        }
        return true;
    }

    /** The scanned sources that no connection holds (R36's Put.io WebDAV and hidden second SFTP). Pure. */
    static List<String> staleSources(Collection<String> sources, Collection<Uri> connections)
    {
        List<String> found = new ArrayList<>();
        if (sources == null)
            return found;
        for (String source : sources)
            if (source != null && !source.isEmpty() && stale(Uri.parse(source), connections))
                found.add(source);
        return found;
    }

    /**
     * R50: the scanner's folders that name a place another folder already names, spelt another way (sshj:// and
     * sftp://, port 22 written or not): the first spelling stays, the others are the hidden second source the
     * scanner went through (and whose sign-in failed). Order kept. Pure.
     */
    static List<String> duplicateScanRoots(Collection<String> rescan)
    {
        List<String> duplicates = new ArrayList<>();
        java.util.Map<String, String> first = new java.util.HashMap<>();
        if (rescan == null)
            return duplicates;
        for (String root : rescan)
        {
            if (root == null || root.isEmpty())
                continue;
            Uri address = Uri.parse(root);
            if (address.getScheme() == null || !NETWORK.contains(address.getScheme().toLowerCase(Locale.ROOT)))
                continue;
            String key = ConnectionIdentity.key(address);
            String kept = first.putIfAbsent(key, root);
            // The very same spelling twice is one record to the database: deleting it would take both.
            if (kept != null && !kept.equals(root) && !duplicates.contains(root))
                duplicates.add(root);
        }
        return duplicates;
    }

    /** R50: takes the duplicate folder records out of the scanner's list (records only). Worker thread only. */
    static int sweepScanner(Context context)
    {
        List<String> rescan = new ArrayList<>();
        for (Uri uri : ShortcutDbAdapter.VIDEO.getRescanUris(context))
            rescan.add(uri.toString());
        int removed = 0;
        for (String duplicate : duplicateScanRoots(rescan))
        {
            if (ShortcutDbAdapter.VIDEO.deleteShortcut(context, duplicate))
                removed++;
        }
        if (removed > 0)
            Diagnostics.event("scan_duplicate_sources_removed", "count", removed);
        return removed;
    }

    /** The owner's connections, as Files › Connections lists them; empty when they can't be read. */
    public static List<Uri> connections(Context context)
    {
        List<Uri> connections = new ArrayList<>();
        try (Cursor cursor = ShortcutDbAdapter.VIDEO.queryAllShortcuts(context))
        {
            if (cursor == null)
                return connections;
            for (ShortcutDbAdapter.Shortcut shortcut : ShortcutDbAdapter.VIDEO.cursorToShortcutList(cursor))
                if (shortcut.getUri() != null)
                    connections.add(Uri.parse(shortcut.getUri()));
        }
        catch (RuntimeException unavailable)
        {
            connections.clear();
        }
        return connections;
    }

    /** R36: the copies a delete should try: never one on a connection the owner no longer has. */
    public static <T> List<T> reachable(List<Uri> connections, List<T> copies,
                                        java.util.function.Function<T, Uri> address)
    {
        if (connections.isEmpty())
            return copies;
        List<T> kept = new ArrayList<>();
        for (T copy : copies)
            if (!stale(address.apply(copy), connections))
                kept.add(copy);
        return kept;
    }

    /**
     * R36: the same file recorded twice (the hidden second SFTP source names the same place another way) is deleted
     * once, through the copy whose address is spelt as the first connection that holds it (the one Files shows); the
     * other records go once the file is gone. Order kept. Pure.
     */
    public static List<Uri> oneCopyEach(List<Uri> copies, List<Uri> connections)
    {
        java.util.Map<String, Uri> chosen = new java.util.LinkedHashMap<>();
        for (Uri copy : copies)
        {
            String key = copy == null ? "" : ConnectionIdentity.key(copy);
            if (key.isEmpty() || copy.getScheme() == null
                || !NETWORK.contains(copy.getScheme().toLowerCase(Locale.ROOT)))
            {
                chosen.put("#" + chosen.size(), copy);
                continue;
            }
            Uri before = chosen.get(key);
            if (before == null || spelling(copy, connections) < spelling(before, connections))
                chosen.put(key, copy);
        }
        return new ArrayList<>(chosen.values());
    }

    /** The index of the first connection spelt like this copy (scheme, port, login) that holds it; else very large. */
    private static int spelling(Uri copy, List<Uri> connections)
    {
        String key = ConnectionIdentity.key(copy);
        for (int index = 0; index < connections.size(); index++)
        {
            Uri connection = connections.get(index);
            String root = ConnectionIdentity.key(connection);
            boolean holds = !root.isEmpty() && (key.equals(root) || key.startsWith(root + "/"));
            if (holds && same(copy.getScheme(), connection.getScheme()) && copy.getPort() == connection.getPort()
                && same(copy.getUserInfo(), connection.getUserInfo()))
                return index;
        }
        return Integer.MAX_VALUE;
    }

    private static boolean same(String a, String b)
    {
        return a == null ? b == null : a.equalsIgnoreCase(b);
    }

    /**
     * R36: once files are deleted, their other records (the same place spelt another way) leave the library too, so a
     * title doesn't stay behind on a hidden source. Worker thread only.
     */
    public static void forgetOtherRecords(Context context, Collection<Uri> deleted)
    {
        Set<String> places = new HashSet<>();
        for (Uri file : deleted)
        {
            places.add(ConnectionIdentity.key(file));
        }
        places.remove("");
        if (places.isEmpty())
        {
            return;
        }
        int removed = 0;
        try
        {
            for (MissingMediaActions.StoredFile file : MissingMediaActions.read(context))
            {
                Uri address = VideoUtils.getFileUriFromMediaLibPath(file.path());
                if (places.contains(ConnectionIdentity.key(address)))
                {
                    DeleteRun.forget(context, address);
                    removed++;
                }
            }
        }
        catch (Exception unavailable)
        {
            Diagnostics.event("library_other_records_skipped", "reason", unavailable.getClass().getSimpleName());
        }
        if (removed > 0)
        {
            Diagnostics.event("library_other_records_removed", "count", removed);
        }
    }

    /**
     * Self-repair, worker thread only: stale sources leave the scanned list, and stale copies leave the library.
     * Returns the number of copies removed.
     */
    static int sweep(Context context)
    {
        List<Uri> connections = connections(context);
        if (connections.isEmpty())
            return 0;
        try
        {
            sweepScanner(context);
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.event("scan_duplicate_sources_skipped", "reason", unavailable.getClass().getSimpleName());
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Set<String> sources = new LinkedHashSet<>(prefs.getStringSet(BrowserSelection.ROOTS, new HashSet<>()));
        List<String> staleSources = staleSources(sources, connections);
        Set<String> schemes = new TreeSet<>();
        if (!staleSources.isEmpty())
        {
            sources.removeAll(staleSources);
            prefs.edit().putStringSet(BrowserSelection.ROOTS, sources).apply();
            for (String source : staleSources)
                schemes.add(String.valueOf(Uri.parse(source).getScheme()));
        }
        int removed = 0;
        int failed = 0;
        try
        {
            for (MissingMediaActions.StoredFile file : MissingMediaActions.read(context))
            {
                Uri address = Uri.parse(file.path());
                if (!stale(address, connections))
                    continue;
                schemes.add(String.valueOf(address.getScheme()));
                try
                {
                    if (MissingMediaActions.remove(context, file))
                        removed++;
                }
                catch (Exception notRemoved)
                {
                    failed++;
                }
            }
        }
        catch (Exception unavailable)
        {
            Diagnostics.event("library_stale_connections_skipped", "reason", unavailable.getClass().getSimpleName());
            return removed;
        }
        if (!staleSources.isEmpty() || removed > 0 || failed > 0)
            Diagnostics.event("library_stale_connections", "sources_removed", staleSources.size(), "copies_removed",
                              removed, "copies_not_removed", failed, "kinds", String.join(",", schemes));
        return removed;
    }
}
