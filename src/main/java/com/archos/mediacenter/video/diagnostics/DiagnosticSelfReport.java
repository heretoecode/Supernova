package com.archos.mediacenter.video.diagnostics;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.provider.MediaStore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 0.160.6 item 4 (owner, 22 Dec 2026): after a crash, a freeze or a playback failure the report saves itself, so the
 * evidence is there even when nobody pressed "Save report". It waits until nothing plays and the remote has been still
 * for a while, so the save itself is never felt; at most one an hour. It is not the owner's report: the owner's next
 * one still covers everything since the owner's last.
 */
final class DiagnosticSelfReport
{
    /** At most one an hour. */
    static final long GAP_MS = 60L * 60 * 1000;
    /** The minute after the trouble belongs in the report too. */
    static final long SETTLE_MS = 60_000;
    /** The remote has been still this long. */
    static final long STILL_MS = 30_000;
    /** Never more than this many at once, however long "Keep diagnostics for" is. */
    static final int KEPT = 20;
    /** In the file's name, and how these are told apart from the owner's own saves. */
    static final String MARK = " - saved by itself after ";
    /** When the last one was saved, kept across starts (a crash at every start must not save every time). */
    static final String LAST = "self_report_utc";

    private static String after = "";
    /** When it happened, for the report's name: it may be saved an hour later (#285). */
    private static long afterUtc;
    private static long since;
    private static boolean saving;

    private DiagnosticSelfReport()
    {
    }

    /** What an event means for the report: "a crash", "a playback failure", "a freeze" or nothing. Pure. */
    static String trouble(String event, Object[] fields)
    {
        switch (event)
        {
            case "previous_session_unclean_exit":
                for (int i = 0; i + 1 < fields.length; i += 2)
                    if ("reason".equals(fields[i]) && "6".equals(String.valueOf(fields[i + 1])))
                        return "a freeze";
                return "a crash";
            case "player_error":
                return "a playback failure";
            case "main_thread_freeze":
                return "a freeze";
            default:
                return "";
        }
    }

    /** The worse trouble names the report when two came together. Pure. */
    static int rank(String trouble)
    {
        return trouble.equals("a crash") ? 3 : trouble.equals("a playback failure") ? 2 : trouble.isEmpty() ? 0 : 1;
    }

    static synchronized void heard(String event, Object[] fields, long now)
    {
        String trouble = trouble(event, fields);
        if (trouble.isEmpty())
            return;
        if (after.isEmpty())
            since = now;
        if (rank(trouble) > rank(after))
        {
            after = trouble;
            afterUtc = happened(fields);
        }
    }

    /** A crash is only known at the next start; Android says when it was. */
    private static long happened(Object[] fields)
    {
        for (int i = 0; i + 1 < fields.length; i += 2)
            if ("exit_utc_ms".equals(fields[i]) && fields[i + 1] instanceof Long utc)
                return utc;
        return System.currentTimeMillis();
    }

    /** "a freeze at 23-37": the time of the trouble, not of the save. */
    static synchronized String named(String trouble)
    {
        return trouble + new SimpleDateFormat("' at 'HH-mm", Locale.UK).format(new Date(afterUtc));
    }

    /**
     * Whether to save now, and after what: a trouble a minute ago or more, nothing playing, the remote still (or the
     * app off the screen) and an hour since the last. A clock set back never holds a report up. Pure but for the
     * waiting trouble.
     */
    static synchronized String due(long now, long utc, long lastUtc, boolean playing, boolean still)
    {
        boolean soon = utc >= lastUtc && utc - lastUtc < GAP_MS;
        if (after.isEmpty() || saving || playing || !still || now - since < SETTLE_MS || soon)
            return "";
        saving = true;
        return after;
    }

    /** Saves on a thread of its own: a report takes many seconds, and the freeze watch must keep running. */
    static void save(Context app, SharedPreferences state, String trouble, long keepMs)
    {
        Thread worker = new Thread(() -> {
            boolean saved = false;
            try
            {
                saved = DiagnosticReportSaver.write(app, MARK + named(trouble), false);
                trim(app.getContentResolver(), System.currentTimeMillis(), keepMs);
            }
            catch (Exception failure)
            {
                Diagnostics.error("diagnostic_self_report_failed", failure);
            }
            finally
            {
                finished(state, saved);
            }
        }, "SupernovaDiagnosticsReport");
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    /** Saved or not, the next try is an hour away: a full disk must not be tried every ten seconds. */
    private static synchronized void finished(SharedPreferences state, boolean saved)
    {
        saving = false;
        after = "";
        if (state != null)
            state.edit().putLong(LAST, System.currentTimeMillis()).apply();
        Diagnostics.event("self_report", "saved", saved);
    }

    /** Removes the reports saved by themselves that are older than "Keep diagnostics for"; never the owner's own. */
    static int trim(ContentResolver resolver, long utc, long keepMs)
    {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
            return 0;
        int removed = 0;
        String[] columns = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.DATE_ADDED};
        try (Cursor found = resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, columns,
                 MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?", new String[] {"Supernova Diagnostics - %" + MARK + "%"},
                 MediaStore.MediaColumns.DATE_ADDED + " DESC"))
        {
            for (int place = 0; found != null && found.moveToNext(); place++)
            {
                boolean ours = found.getString(1) != null && found.getString(1).contains(MARK);
                boolean old = utc - found.getLong(2) * 1000 > keepMs;
                if (!ours || !old && place < KEPT)
                    continue;
                removed += resolver.delete(
                    ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, found.getLong(0)), null, null);
            }
        }
        return removed;
    }

    /** Tests: nothing is waiting. */
    static synchronized void reset()
    {
        after = "";
        afterUtc = 0;
        since = 0;
        saving = false;
    }
}
