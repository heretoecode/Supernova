package com.archos.mediacenter.video.leanback.homescreen;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.OperationCanceledException;
import android.os.Process;
import android.os.SystemClock;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosFeatures;
import com.archos.mediacenter.utils.videodb.IndexHelper;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.people.Viewer;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Supernova on the Shield's own home screen (HOME_SCREEN_ROWS.md, `home-screen-rows-v1/tv/01`–`04`): rows of Home and,
 * in Android's Play Next, the titles that were started. This is when it is brought up to date: after a scan, after
 * something was watched, when another user takes over, on leaving Supernova if the library changed, and otherwise at
 * most every 30 minutes. Always on its own quiet worker, never while a video plays.
 */
public final class HomeScreen
{
    public static final String ON = "supernova_home_screen";
    public static final String PLAY_NEXT = "supernova_home_screen_play_next";
    public static final String ROWS = "supernova_home_screen_rows";
    public static final String FOR = "supernova_home_screen_for";
    /** "Rows for": whoever watched last. Any other value is a user's number. */
    public static final String WHOEVER = "0";
    /** The one row that is there without asking for it: Android lets an app have its first row unasked. */
    public static final String FIRST_ROW = "recent";

    /** Rows that have been on the home screen; one of them that is not there now was taken off on the Shield. */
    static final String SHOWN = "supernova_home_screen_shown";
    /** Whose started titles are in Play Next. */
    static final String OWNER = "supernova_home_screen_owner";
    /** Titles taken out of Play Next on the Shield, and when they were last watched then. */
    static final String TAKEN_OUT = "supernova_home_screen_taken_out";
    private static final String SECRET = "supernova_home_screen_secret";

    static final long OTHERWISE_MS = 30 * 60_000L;
    private static final long AFTER_READ_MS = 20_000;
    private static final long AFTER_SCAN_MS = 5000;
    private static final long AFTER_PLAY_MS = 3000;
    private static final long AFTER_LEAVING_MS = 1500;
    /** A setting is stored a moment after its switch has turned. */
    private static final long AFTER_SETTING_MS = 300;
    private static final long AGAIN_MS = 60_000;

    /** Reads the library, which takes a while with a big one, and brings the home screen up to date with it. */
    private static final ScheduledExecutorService UPDATES = worker("SupernovaHomeScreen");
    /** What somebody waits for in Settings: never queued behind the library being read. */
    private static final ScheduledExecutorService ANSWERS = worker("SupernovaHomeAnswers");
    /** Held by whoever changes the home screen, so two never do at once. */
    static final Object WRITES = new Object();
    /** The update that is booked; one that has begun is no longer here, so what changes meanwhile books another. */
    private static ScheduledFuture<?> next;
    /** The row Android is being asked about: nobody has said no to it yet. */
    static volatile String asking;
    private static volatile boolean changed;
    private static volatile long updatedAt = -OTHERWISE_MS;

    private HomeScreen()
    {
    }

    private static ScheduledExecutorService worker(String name)
    {
        return Executors.newSingleThreadScheduledExecutor(work -> {
            Thread worker = new Thread(() -> {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                work.run();
            }, name);
            worker.setDaemon(true);
            return worker;
        });
    }

    static SharedPreferences prefs(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    public static boolean on(Context context)
    {
        return prefs(context).getBoolean(ON, true);
    }

    /** The rows chosen in Settings; the caller may change its copy. */
    static Set<String> rows(SharedPreferences prefs)
    {
        return new HashSet<>(prefs.getStringSet(ROWS, Set.of(FIRST_ROW)));
    }

    /** Turns one row on or off, as its switch does. */
    static synchronized void choose(SharedPreferences prefs, String row, boolean on)
    {
        Set<String> rows = rows(prefs);
        if (on ? rows.add(row) : rows.remove(row))
        {
            prefs.edit().putStringSet(ROWS, rows).apply();
        }
    }

    /** What an update found: the rows that are there, and those that are to be off from now on. */
    static synchronized void choose(SharedPreferences prefs, Set<String> shown, Set<String> off)
    {
        prefs.edit().putStringSet(SHOWN, shown).apply();
        for (String row : off)
        {
            choose(prefs, row, false);
        }
    }

    /** Android TV's home screen takes rows from Android 8 on. */
    static boolean supported(Context context)
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ArchosFeatures.isAndroidTV(context);
    }

    /** Supernova started: the check that runs while it is closed is booked, and what is there is looked at once. */
    public static void started(Context context)
    {
        if (supported(context) && Diagnostics.mainProcess(context))
        {
            HomeScreenJob.book(context);
            soon(context, "start", AFTER_READ_MS);
        }
    }

    public static void scanned(Context context)
    {
        soon(context, "scan", AFTER_SCAN_MS);
    }

    /** What was watched is written once playback has ended, and so is this. */
    public static void played(Context context)
    {
        Context app = context.getApplicationContext();
        PlaybackWriteHold.write("home_screen", () -> soon(app, "playback", AFTER_PLAY_MS));
    }

    /** A title has gone from the library. */
    public static void removed(Context context)
    {
        soon(context, "removed", AFTER_SCAN_MS);
    }

    public static void userChanged(Context context)
    {
        soon(context, "user", AFTER_LEAVING_MS);
    }

    public static void settingChanged(Context context)
    {
        soon(context, "setting", AFTER_SETTING_MS);
    }

    /** The library was read again because something in it changed. */
    public static void libraryRead(Context context)
    {
        changed = true;
        long since = SystemClock.elapsedRealtime() - updatedAt;
        soon(context, "library", Math.max(AFTER_READ_MS, OTHERWISE_MS - since));
    }

    /** On the way to the home screen: what changed meanwhile is there when you arrive. */
    public static void left(Context context)
    {
        if (changed)
        {
            soon(context, "left", AFTER_LEAVING_MS);
        }
    }

    /** One update for everything that happened until then; one that is due sooner is kept. */
    static synchronized void soon(Context context, String why, long delayMs)
    {
        Context app = context.getApplicationContext();
        if (app == null || !supported(app) || !Diagnostics.mainProcess(app))
        {
            return;
        }
        if (next != null && !next.isDone())
        {
            if (next.getDelay(TimeUnit.MILLISECONDS) <= delayMs)
            {
                return;
            }
            next.cancel(false);
        }
        next = UPDATES.schedule(() -> {
            begun();
            now(app, why);
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private static synchronized void begun()
    {
        next = null;
    }

    /** Something somebody waits for in Settings: at most a write has to end first, never the library's read. */
    static void answer(Runnable work)
    {
        ANSWERS.execute(() -> {
            synchronized (WRITES)
            {
                work.run();
            }
        });
    }

    /** An update that goes by its own clock, on the worker of all others. */
    static void update(Runnable update)
    {
        UPDATES.execute(update);
    }

    /** Worker only. */
    static void now(Context app, String why)
    {
        try
        {
            HomeScreenStore store = new HomeScreenStore(app);
            if (!on(app))
            {
                synchronized (WRITES)
                {
                    clear(app, store);
                }
                return;
            }
            // Private mode and Guest leave no trace: what is there stays as it is.
            if (PlaybackWriteHold.playing() || PrivateMode.isActive() || Viewer.guest(app))
            {
                return;
            }
            IndexHelper.awaitWrites();
            ViewingHistory.awaitWrites();
            Snapshot library = library(app);
            if (library == null)
            {
                return;
            }
            // Whatever changes from here on is for the next update.
            changed = false;
            HomeScreenUpdate.run(app, store, library, why);
            updatedAt = SystemClock.elapsedRealtime();
        }
        catch (OperationCanceledException | androidx.core.os.OperationCanceledException moving)
        {
            soon(app, why, AGAIN_MS);
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
        catch (Exception failed)
        {
            // Some boxes have no such home screen, and Android may refuse: Supernova itself goes on as before.
            Diagnostics.error("home_screen_failed", failed);
        }
    }

    /** Off: every row and Play Next entry Supernova put there goes, and the pictures made for them. */
    private static void clear(Context app, HomeScreenStore store)
    {
        int gone = store.clear();
        HomeScreenPictures.keepOnly(app, Set.of());
        prefs(app).edit().remove(SHOWN).remove(OWNER).remove(TAKEN_OUT).apply();
        if (gone > 0)
        {
            Diagnostics.event("home_screen_cleared", "removed", gone);
        }
    }

    /** The library as Home reads it. Its reader is made and put away on the main thread, as Android asks. */
    private static Snapshot library(Context app) throws Exception
    {
        Handler main = new Handler(Looper.getMainLooper());
        FutureTask<PreviewLibraryLoader> made = new FutureTask<>(() -> new PreviewLibraryLoader(app));
        main.post(made);
        PreviewLibraryLoader loader = made.get(30, TimeUnit.SECONDS);
        try (Cursor rows = loader.loadInBackground())
        {
            return rows == null ? null : loader.snapshot;
        }
        finally
        {
            main.post(loader::reset);
        }
    }

    /** What makes an intent ours: another app can't play a title or change who is watching. */
    static synchronized String secret(Context context)
    {
        SharedPreferences prefs = prefs(context);
        String secret = prefs.getString(SECRET, null);
        if (secret == null)
        {
            secret = UUID.randomUUID().toString();
            prefs.edit().putString(SECRET, secret).apply();
        }
        return secret;
    }

    /**
     * A page or video opened from the home screen is closing: Back leads to the home screen, not to whatever page of
     * Supernova was open before it.
     */
    public static void closing(Activity page)
    {
        if (opened(page) && !page.isChangingConfigurations())
        {
            page.moveTaskToBack(true);
        }
    }

    /** Whether this page was opened from the home screen, so nothing of Supernova is behind it. */
    public static boolean opened(Activity page)
    {
        Intent intent = page.getIntent();
        return intent != null && intent.getBooleanExtra(HomeScreenOpen.FROM_HERE, false);
    }
}
