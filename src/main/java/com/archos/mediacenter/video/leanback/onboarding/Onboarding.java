package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewAutoScanPolicy;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import com.archos.mediacenter.video.people.People;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoStoreImportService;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Setting Supernova up (ONBOARDING.md): where the person is in the steps on Home, and what each step leads to. Kept
 * for as long as the app runs, so Files or Settings can be looked at half way and Home still shows the same step.
 *
 * <p>Nothing is scanned until it is finished. Closing the app half way leaves no library waiting for ever: a folder
 * already chosen is scanned from the next start ({@code LibraryChanges.finishSetUp}).
 */
public final class Onboarding
{
    /** The screens, in the page sheet's order ({@code onboarding-v5/tv/01}–{@code 10}). */
    public enum Screen
    {
        WELCOME(0),
        ACCESS(1),
        ADD_VIDEOS(2),
        WHO(3),
        LANGUAGES(4),
        CHOOSE_BACKUP(2),
        IN_THIS_BACKUP(2),
        RESTORING(3),
        RESTORED(3);

        final int step;

        Screen(int step)
        {
            this.step = step;
        }

        /** "Step 2 of 4" starting fresh, "Step 2 of 3" restoring; empty on Welcome. */
        String label(Path path)
        {
            if (step == 0)
            {
                return "";
            }
            int of = path == Path.RESTORE ? RESTORE_STEPS : FRESH_STEPS;
            return "Step " + step + " of " + of + (this == WHO ? " · optional" : "");
        }
    }

    enum Path
    {
        NONE,
        FRESH,
        RESTORE
    }

    static final int FRESH_STEPS = 4;
    static final int RESTORE_STEPS = 3;
    /** What the diagnostics report says about setting up, kept past a restart. */
    public static final String REPORT_PATH = "supernova_setup_path";
    public static final String REPORT_STEP = "supernova_setup_step";
    public static final String REPORT_FINISHED = "supernova_setup_finished_at";

    private static Onboarding current = new Onboarding();

    private Screen screen = Screen.WELCOME;
    private Path path = Path.NONE;
    private boolean askedForAccess;
    private boolean finished;
    private boolean metGuest;
    private long finishedAt;
    /** The servers signed in to, or added, on these pages (the rest were "Added in Files"). */
    final Set<String> addedHere = new LinkedHashSet<>();
    /** Where each server's folders were first looked for, so using fewer of them never hides the rest. */
    final Map<String, Uri> serverTops = new HashMap<>();
    /** The languages and country chosen on these pages (the rest were "Set in Settings"). */
    final Set<String> chosenHere = new LinkedHashSet<>();

    static Onboarding current()
    {
        return current;
    }

    /** For tests: as if the app had just started. */
    public static void restartForTest()
    {
        current = new Onboarding();
    }

    /** True while the steps are open: folders are kept as they are chosen, but nothing is scanned yet. */
    public static boolean holdsScanning()
    {
        return current.path != Path.NONE && !current.finished;
    }

    /** How long ago setting up was finished on these pages, in milliseconds; -1 when it wasn't since the app started. */
    public static long sinceFinished()
    {
        return current.finished ? android.os.SystemClock.elapsedRealtime() - current.finishedAt : -1;
    }

    Screen screen()
    {
        return screen;
    }

    Path path()
    {
        return path;
    }

    String label()
    {
        return screen.label(path);
    }

    /** Guest starts switched off when this device has nobody yet (`users-tags-v8/tv/18`). */
    void meetGuest(People people)
    {
        if (!metGuest && !people.several())
        {
            people.leaveGuestOut();
        }
        metGuest = true;
    }

    /** Start fresh, or Restore from a backup; access to the files is asked for first, unless it is there already. */
    void start(Context context, Path chosen, boolean accessAllowed)
    {
        path = chosen;
        finished = false;
        go(context, accessAllowed ? afterAccess() : Screen.ACCESS);
    }

    /**
     * "Add your videos" on an empty library page (LIBRARY.md): the step that does it, or access to the files first
     * while that was never answered. A restore under way, or just done, is left as it is. False when nothing changed.
     */
    public static boolean toAddVideos(Context context)
    {
        return current.addVideosNext(context);
    }

    private boolean addVideosNext(Context context)
    {
        if (screen == Screen.RESTORING || screen == Screen.RESTORED || screen == Screen.ADD_VIDEOS)
        {
            return false;
        }
        if (path != Path.FRESH)
        {
            start(context, Path.FRESH, askedForAccess || FileAccess.allowed(context));
            return true;
        }
        if (screen == Screen.ACCESS)
        {
            return false;
        }
        go(context, Screen.ADD_VIDEOS);
        return true;
    }

    /** Allowed or not now: setting up carries on either way. */
    void accessAnswered(Context context)
    {
        askedForAccess = true;
        go(context, afterAccess());
    }

    private Screen afterAccess()
    {
        return path == Path.RESTORE ? Screen.CHOOSE_BACKUP : Screen.ADD_VIDEOS;
    }

    void go(Context context, Screen next)
    {
        Screen before = screen;
        screen = next;
        String words = name(next);
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(REPORT_PATH, name(path))
            .putString(REPORT_STEP, words)
            .remove(REPORT_FINISHED)
            .apply();
        Diagnostics.event("onboarding_step", "path", name(path), "step", words, "from", name(before));
    }

    /** Back: the screen before this one, or false on Welcome (and while a restore runs, which can't be left). */
    boolean back(Context context, boolean accessAllowed)
    {
        switch (screen)
        {
            case ACCESS:
                toWelcome(context);
                return true;
            case ADD_VIDEOS:
            case CHOOSE_BACKUP:
                if (accessAllowed || !askedForAccess)
                {
                    toWelcome(context);
                }
                else
                {
                    go(context, Screen.ACCESS);
                }
                return true;
            case WHO:
                go(context, Screen.ADD_VIDEOS);
                return true;
            case LANGUAGES:
                go(context, Screen.WHO);
                return true;
            case IN_THIS_BACKUP:
                go(context, Screen.CHOOSE_BACKUP);
                return true;
            default:
                return false;
        }
    }

    private void toWelcome(Context context)
    {
        go(context, Screen.WELCOME);
        path = Path.NONE;
    }

    /**
     * Finish: the library is set up and scanning starts. With nothing chosen there is nothing to scan, so Home goes
     * back to its welcome; false then.
     */
    boolean finish(Context context, boolean anythingChosen)
    {
        Diagnostics.event("onboarding_finished", "path", name(path), "step", name(screen), "anything_chosen",
                          anythingChosen);
        if (!anythingChosen)
        {
            toWelcome(context);
            return false;
        }
        finished = true;
        finishedAt = android.os.SystemClock.elapsedRealtime();
        android.content.SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preferences.edit()
            .putLong(REPORT_FINISHED, System.currentTimeMillis())
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        PreviewAutoScanPolicy.initialise(context);
        PreviewLibraryScan.requestAfterChanges(context);
        if (FileAccess.allowed(context))
        {
            startLocalImport(context);
        }
        return true;
    }

    /** What NOVA's permission screen did once access was given: the videos on this device are looked for. */
    private static void startLocalImport(Context context)
    {
        Intent import_ = new Intent(context, VideoStoreImportService.class)
                             .setAction(ArchosMediaIntent.ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED);
        try
        {
            context.startService(import_);
        }
        catch (IllegalStateException inBackground)
        {
            Diagnostics.error("onboarding_import_refused", inBackground);
        }
    }

    /** True until Supernova is set up: Home shows the steps in place of its hero and rows. */
    public static boolean neededOnHome(Context context)
    {
        return !SupernovaLibraryPolicy.configured(context);
    }

    private static String name(Enum<?> value)
    {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
