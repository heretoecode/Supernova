package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Settings › System › Back up automatically (owner, 27 Nov 2026; decided for this run 3 Dec): Off · Every day · Every
 * week (default) · Every month. Keeps the last five automatic backups and never removes one made by hand: automatic
 * backups carry their own name, so only those are counted and pruned.
 */
public final class AutoBackup
{
    public static final String KEY = "supernova_backup_auto";
    static final String LAST = "supernova_backup_auto_last";
    /** R197: when one was last tried; {@link #LAST} is when one last finished. */
    static final String TRIED = "supernova_backup_auto_tried";
    static final long TRY_AGAIN_MS = 6L * 60 * 60 * 1000;
    /** #425: when a new install was first asked. */
    static final String SINCE = "supernova_backup_auto_since";
    static final long FIRST_MS = 24L * 60 * 60 * 1000;
    static final String PREFIX = "Supernova automatic backup ";
    static final String[] VALUES = {"off", "day", "week", "month"};
    static final String[] NAMES = {"Off", "Every day", "Every week", "Every month"};
    static final int KEEP = 5;
    private static final AtomicBoolean RUNNING = new AtomicBoolean();
    private static final AtomicBoolean STATED = new AtomicBoolean();

    private AutoBackup()
    {
    }

    /** How long between automatic backups, or 0 when off. Pure. */
    static long periodMs(String value)
    {
        long day = 24L * 60 * 60 * 1000;
        switch (value == null ? "week" : value)
        {
            case "off":
                return 0;
            case "day":
                return day;
            case "month":
                return 30 * day;
            default:
                return 7 * day;
        }
    }

    /** Whether one is due now. Pure. */
    static boolean due(String value, long last, long now)
    {
        long period = periodMs(value);
        return period > 0 && (last <= 0 || now - last >= period || now < last);
    }

    /**
     * R197 (0.158.25's report: none in 67 h): the time was written down before the backup ran, so one that failed or
     * was cut short by Android closing the app waited a whole period for its next chance. Now only a finished backup
     * counts, and one that didn't finish is tried again after six hours. Pure.
     */
    static boolean dueNow(String value, long last, long tried, long now)
    {
        boolean rested = tried <= 0 || now < tried || now - tried >= TRY_AGAIN_MS;
        return due(value, last, now) && rested;
    }

    /**
     * #425: a new install has nothing of its own yet. It backed that up within moments, and the empty backup stood on
     * top of the one that had come to be restored. Its first automatic backup waits a day.
     */
    static boolean tooNew(SharedPreferences prefs, long now)
    {
        if (prefs.getLong(LAST, 0) > 0 || prefs.getLong(TRIED, 0) > 0)
        {
            return false;
        }
        long since = prefs.getLong(SINCE, 0);
        if (since <= 0 || since > now)
        {
            prefs.edit().putLong(SINCE, now).apply();
            return true;
        }
        return now - since < FIRST_MS;
    }

    /** How long a backup is overdue; 0 when none is. Pure. */
    static long overdueMs(String value, long last, long now)
    {
        long period = periodMs(value);
        return period == 0 || last <= 0 ? 0 : Math.max(0, now - last - period);
    }

    /** "Supernova automatic backup 2026-12-03 1240.zip". Pure. */
    static String fileName(long time)
    {
        return PREFIX + new SimpleDateFormat("yyyy-MM-dd HHmm", Locale.ROOT).format(new Date(time)) + ".zip";
    }

    /** The automatic backups beyond the newest five; a backup made by hand is never in this list. */
    static List<File> surplus(List<File> newestFirst)
    {
        List<File> extra = new ArrayList<>();
        int automatic = 0;
        for (File backup : newestFirst)
        {
            if (!backup.getName().startsWith(PREFIX))
            {
                continue;
            }
            automatic++;
            if (automatic > KEEP)
            {
                extra.add(backup);
            }
        }
        return extra;
    }

    /** Called while the app is in front (the same check as the library's); runs at most one backup at a time. */
    public static void runIfDue(Context context)
    {
        if ("robolectric".equals(android.os.Build.FINGERPRINT))
        {
            // Under the test framework a backup thread outlives its test and opens a database already torn down,
            // which crashed the test machine (3 Dec). Tests call the pure parts directly.
            return;
        }
        Context app = context.getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
        long now = System.currentTimeMillis();
        String every = prefs.getString(KEY, "week");
        long last = prefs.getLong(LAST, 0);
        if (STATED.compareAndSet(false, true))
        {
            Diagnostics.event("backup_auto_state", "every", every, "last_ms", last, "overdue_ms",
                              overdueMs(every, last, now));
        }
        if (tooNew(prefs, now))
        {
            return;
        }
        if (!dueNow(every, last, prefs.getLong(TRIED, 0), now) || !RUNNING.compareAndSet(false, true))
        {
            return;
        }
        prefs.edit().putLong(TRIED, now).apply();
        new Thread(() -> {
            try
            {
                backUp(app, prefs, now);
            }
            finally
            {
                RUNNING.set(false);
            }
        }, "supernova-auto-backup").start();
    }

    private static void backUp(Context app, SharedPreferences prefs, long now)
    {
        File folder = BackupFolder.folder(app);
        File target = new File(folder, fileName(now));
        // Step 4 items 4 and 5: the backup's steps timed, and a second backup at once flagged.
        com.archos.mediacenter.video.diagnostics.DiagnosticJobs.Job job =
            com.archos.mediacenter.video.diagnostics.DiagnosticJobs.begin("Backup");
        try
        {
            Set<BackupCategory> selected = BackupFolder.selected(prefs);
            File archive = LogicalBackupExporter.preparePrivate(app, selected, () -> false);
            job.step("collect");
            VerifiedBackupPublication.Prepared prepared = VerifiedBackupPublication.prepare(archive, () -> false);
            VerifiedBackupPublication.publish(prepared, BackupFolder.destination(target), () -> false);
            job.step("write");
            if (!archive.delete())
            {
                archive.deleteOnExit();
            }
            for (File old : surplus(BackupFolder.backups(folder)))
            {
                if (!old.delete())
                {
                    Diagnostics.event("backup_auto_prune_failed", "reason", "delete_refused");
                }
            }
            String when = new SimpleDateFormat("d MMM · HH:mm", Locale.UK).format(new Date(now));
            prefs.edit().putLong(LAST, now).putString(BackupFolder.STATUS, "Last automatic backup " + when)
                .apply();
            Diagnostics.event("backup_auto_done", "bytes", target.length());
        }
        catch (Exception | LinkageError failed)
        {
            prefs.edit().putString(BackupFolder.STATUS, "The automatic backup didn't finish").apply();
            Diagnostics.event("backup_auto_failed", "reason", failed.getClass().getSimpleName());
        }
        finally
        {
            job.end();
        }
    }
}
