package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Application;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Process;
import android.os.SystemClock;

/**
 * P46 (owner approved, 30 Nov 2026): anything that would crash shows a small message, "Something went wrong · Back to
 * Home", records why in the diagnostics (D19's crash record, written first) and returns to Home. It never hides a
 * fault: the crash stays in the next report. A second crash soon after a return is left to Android, so a fault on
 * Home itself can never loop.
 */
public final class CrashSafetyNet
{
    public static final String STORE = "supernova_crash_safety_net";
    static final String PENDING = "notice_pending";
    static final String LAST_RETURN = "last_return_wall_ms";
    /** A crash within this long of the last return to Home is not caught again. */
    static final long LOOP_GUARD_MS = 60_000;
    public static final String MESSAGE = "Something went wrong · Back to Home";

    private CrashSafetyNet()
    {
    }

    /** Installed before Diagnostics.install, so the diagnostics handler records the crash and then calls this one. */
    public static void install(Application app)
    {
        Thread.UncaughtExceptionHandler system = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            boolean returned = false;
            try
            {
                returned = returnHome(app, System.currentTimeMillis());
            }
            catch (RuntimeException ignored)
            {
                returned = false;
            }
            if (returned)
                endProcess();
            else if (system != null)
                system.uncaughtException(thread, error);
        });
    }

    /**
     * Ends the process after a crash, unless it is already ending. A crash inside a shutdown hook (a library closing
     * its connections) that called System.exit would wait forever for the exit already under way: the 0.158.21
     * conformance run hung for 40 minutes on exactly that.
     */
    public static void endProcess()
    {
        if (shuttingDown())
            return;
        Process.killProcess(Process.myPid());
        System.exit(10);
    }

    /** Whether the process is already ending (no shutdown hook can be added any more). */
    static boolean shuttingDown()
    {
        Thread probe = new Thread(() -> {
        });
        try
        {
            Runtime.getRuntime().addShutdownHook(probe);
            Runtime.getRuntime().removeShutdownHook(probe);
            return false;
        }
        catch (IllegalStateException ending)
        {
            return true;
        }
    }

    /** Whether a crash at {@code now} may return to Home (false within the loop guard of the last return). */
    static boolean mayReturn(long lastReturn, long now)
    {
        return lastReturn <= 0 || now - lastReturn > LOOP_GUARD_MS || now < lastReturn;
    }

    static boolean returnHome(Context context, long now)
    {
        SharedPreferences store = store(context);
        if (!mayReturn(store.getLong(LAST_RETURN, 0), now))
            return false;
        // commit(): the process ends right after this.
        store.edit().putBoolean(PENDING, true).putLong(LAST_RETURN, now).commit();
        Intent home = new Intent(context, MainActivityLeanback.class)
                          .putExtra("preview_tab", 0)
                          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pending = PendingIntent.getActivity(
            context, 46, home, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null)
            return false;
        alarms.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 300, pending);
        return true;
    }

    /** Home shows the message once after a return (also when the owner opens the app by hand instead). */
    public static boolean consumeNotice(Activity home)
    {
        SharedPreferences store = store(home);
        if (!store.getBoolean(PENDING, false))
            return false;
        store.edit().putBoolean(PENDING, false).apply();
        PreviewNotice.show(home, MESSAGE, true);
        return true;
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }
}
