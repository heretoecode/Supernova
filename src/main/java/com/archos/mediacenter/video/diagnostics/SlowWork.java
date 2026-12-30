package com.archos.mediacenter.video.diagnostics;

import android.os.Build;
import android.os.Looper;
import android.os.StrictMode;
import android.os.SystemClock;
import android.os.strictmode.DiskReadViolation;
import android.os.strictmode.DiskWriteViolation;
import android.os.strictmode.NetworkViolation;
import android.os.strictmode.Violation;

import androidx.annotation.RequiresApi;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 0.159.1 step 1 item 3 (ROADMAP (a), the slow-work catcher): file, database and network work done on the screen's own
 * thread is recorded, never punished. Android's StrictMode notices it in release builds too; each finding becomes a
 * "slow_work" event with the screen, the first Supernova call site and how long that piece of screen work took. The
 * report sums them under "Slow work on screen", worst first, so the speed build knows what to move off the screen.
 * Logging only: no crash, no pop-up, no flash.
 */
public final class SlowWork
{
    /** The same call site is written at most this often; the events in between are counted, not lost. */
    static final long SAME_SITE_GAP_MS = 10_000;
    private static final Map<String, long[]> SITES = new HashMap<>();
    private static volatile long messageStarted;
    private static volatile long lastMessageMs;
    private static boolean installed;
    /** The health check's debug build lists every finding with its whole trace (0.160.3); null in the app itself. */
    static volatile Consumer<Violation> everyFinding;

    private SlowWork()
    {
    }

    /** From Application.onCreate, on the main thread, once the diagnostics are installed. */
    public static synchronized void install()
    {
        if (installed || Build.VERSION.SDK_INT < Build.VERSION_CODES.P)
            return;
        if (Looper.myLooper() != Looper.getMainLooper())
            return;
        installed = true;
        // How long each piece of main-thread work takes: Android reports a finding after the work that caused it.
        Looper.getMainLooper().setMessageLogging(line -> {
            if (line.startsWith(">"))
            {
                messageStarted = SystemClock.uptimeMillis();
            }
            else if (line.startsWith("<"))
            {
                lastMessageMs = SystemClock.uptimeMillis() - messageStarted;
            }
        });
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
            .detectDiskReads()
            .detectDiskWrites()
            .detectNetwork()
            .detectCustomSlowCalls()
            .penaltyListener(Runnable::run, SlowWork::found)
            .build());
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private static void found(Violation violation)
    {
        try
        {
            Consumer<Violation> listener = everyFinding;
            if (listener != null)
                listener.accept(violation);
            if (!Diagnostics.enabled())
                return;
            StackTraceElement[] stack = violation.getStackTrace();
            String kind = kind(violation, stack);
            String site = site(stack);
            Busy.waitedFor(kind, site);
            long now = SystemClock.elapsedRealtime();
            long repeats;
            synchronized (SITES)
            {
                long[] seen = SITES.get(kind + "|" + site);
                if (seen != null && now - seen[0] < SAME_SITE_GAP_MS)
                {
                    seen[1]++;
                    return;
                }
                repeats = seen == null ? 0 : seen[1];
                SITES.put(kind + "|" + site, new long[] {now, 0});
            }
            Diagnostics.event("slow_work", "kind", kind, "site", site, "screen", Diagnostics.screenNow(), "ms",
                              lastMessageMs, "repeats", repeats);
        }
        catch (RuntimeException ignored)
        {
            // Diagnostics never stop the app.
        }
    }

    /** "database" when SQLite did it, else "file_read", "file_write", "network" or "slow_call". Pure, for tests. */
    @RequiresApi(Build.VERSION_CODES.P)
    static String kind(Violation violation, StackTraceElement[] stack)
    {
        for (StackTraceElement frame : stack)
        {
            if (frame.getClassName().startsWith("android.database.sqlite."))
                return "database";
        }
        if (violation instanceof DiskReadViolation)
            return "file_read";
        if (violation instanceof DiskWriteViolation)
            return "file_write";
        if (violation instanceof NetworkViolation)
            return "network";
        return "slow_call";
    }

    /** The first frame in Supernova's own code (not the diagnostics), as Class.method:line. Pure, for tests. */
    static String site(StackTraceElement[] stack)
    {
        for (StackTraceElement frame : stack)
        {
            String type = frame.getClassName();
            boolean ours = type.startsWith("com.archos.") || type.startsWith("app.supernova.");
            if (ours && !type.startsWith(SlowWork.class.getPackage().getName()))
            {
                String simple = type.substring(type.lastIndexOf('.') + 1);
                return simple + "." + frame.getMethodName() + ":" + frame.getLineNumber();
            }
        }
        return "android";
    }
}
