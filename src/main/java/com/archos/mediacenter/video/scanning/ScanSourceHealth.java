package com.archos.mediacenter.video.scanning;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * R50 (11 Dec report): at 01:30 the background scanner went through two SFTP sources; the second failed its sign-in,
 * as it had on every scan. A source that fails sign-in three times in a row is now paused: the scanner no longer goes
 * through it (its automatic rescan is turned off) and Files › Connections shows "Needs a look" on its connection.
 * A scan that signs in clears the count; Test or Edit on the connection brings it back.
 */
public final class ScanSourceHealth
{
    /** Sign-in failures in a row that pause a source. */
    public static final int PAUSE_AFTER = 3;
    static final String PAUSED = "supernova_scan_sources_paused";
    private static final String FAILURES = "supernova_scan_signin_failures_";

    private ScanSourceHealth()
    {
    }

    /** The count after one more scan: one more on a sign-in failure, back to 0 on a scan that signed in. Pure. */
    static int next(int count, boolean signInFailed)
    {
        return signInFailed ? count + 1 : 0;
    }

    /** True once a source has failed sign-in three times in a row. Pure. */
    static boolean paused(int count)
    {
        return count >= PAUSE_AFTER;
    }

    /** One finished scan of a source (by its id, ScanSourceLabels.id of its address). */
    public static void scanned(Context context, String sourceId, boolean signInFailed, boolean signedIn)
    {
        if (context == null || sourceId == null || sourceId.isEmpty() || "local".equals(sourceId))
            return;
        if (!signInFailed && !signedIn)
            return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        int count = next(prefs.getInt(FAILURES + sourceId, 0), signInFailed);
        SharedPreferences.Editor edit = prefs.edit().putInt(FAILURES + sourceId, count);
        Set<String> paused = new HashSet<>(prefs.getStringSet(PAUSED, Collections.emptySet()));
        if (paused(count) && paused.add(sourceId))
        {
            edit.putStringSet(PAUSED, paused);
            edit.apply();
            stopRescanning(context, sourceId);
            Diagnostics.event("scan_source_paused", "source", sourceId, "sign_in_failures", count);
            return;
        }
        if (count == 0 && paused.remove(sourceId))
            edit.putStringSet(PAUSED, paused);
        edit.apply();
    }

    /** True when this place (a connection's folder) is paused: Files › Connections shows "Needs a look". */
    public static boolean paused(Context context, Uri folder)
    {
        if (context == null || folder == null)
            return false;
        Set<String> paused = PreferenceManager.getDefaultSharedPreferences(context)
            .getStringSet(PAUSED, Collections.emptySet());
        return !paused.isEmpty() && paused.contains(idOf(folder.toString()));
    }

    /** Test or Edit on a connection: its folders are tried again, with a fresh count. */
    public static void resume(Context context, Iterable<Uri> folders)
    {
        if (context == null || folders == null)
            return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Set<String> paused = new HashSet<>(prefs.getStringSet(PAUSED, Collections.emptySet()));
        SharedPreferences.Editor edit = prefs.edit();
        for (Uri folder : folders)
        {
            String id = idOf(String.valueOf(folder));
            if (paused.remove(id))
                setRescan(context, id, true);
            edit.remove(FAILURES + id);
        }
        edit.putStringSet(PAUSED, paused).apply();
    }

    private static void stopRescanning(Context context, String sourceId)
    {
        setRescan(context, sourceId, false);
    }

    /** Turns the scanner's automatic rescan off (or on) for the connection folder with this id. */
    private static void setRescan(Context context, String sourceId, boolean on)
    {
        try (Cursor cursor = ShortcutDbAdapter.VIDEO.queryAllShortcuts(context))
        {
            if (cursor == null)
                return;
            for (ShortcutDbAdapter.Shortcut shortcut : ShortcutDbAdapter.VIDEO.cursorToShortcutList(cursor))
            {
                if (shortcut.getUri() != null && sourceId.equals(idOf(shortcut.getUri())))
                    ShortcutDbAdapter.VIDEO.setRescanShortcut(context, on, shortcut.getName());
            }
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.event("scan_source_pause_skipped", "reason", unavailable.getClass().getSimpleName());
        }
    }

    static String idOf(String uri)
    {
        try
        {
            return ScanSourceLabels.id(uri);
        }
        catch (java.security.NoSuchAlgorithmException impossible)
        {
            return "";
        }
    }
}
