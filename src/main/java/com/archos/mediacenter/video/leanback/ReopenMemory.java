package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;

import androidx.preference.PreferenceManager;

/**
 * Remembers the page and the focused item while the app is open, so that when Android ends the app in the
 * background it reopens where the owner was (owner decision 23.2). A restart of the device, or leaving with Back,
 * starts again on Home. P55 (owner, 4 Dec 2026; RULES §16 Reopening): left more than 30 minutes ago, however it was
 * left (closed, ended by Android or only in the background), it opens on Home; within 30 minutes it returns where
 * the owner was.
 */
public final class ReopenMemory
{
    /** Two readings of the device's start time may differ slightly; a real restart differs by far more. */
    static final long BOOT_TOLERANCE_MS = 60_000L;

    private static final String TAB = "reopen_tab";
    private static final String CELL = "reopen_cell";
    private static final String CHILD = "reopen_child";
    private static final String POSITION = "reopen_position";
    private static final String INNER = "reopen_inner";
    private static final String BOOT = "reopen_boot_ms";
    private static final String LEFT = "reopen_left_ms";

    /** P55: away longer than this opens Home. */
    static final long AWAY_MS = 30 * 60_000L;

    /** P55: set when the app comes back after a long time away while it was still running; Home takes it. */
    private static volatile boolean homeNext;

    /** On Files, {@code position} is the row and {@code inner} the open tab of it. */
    public static final class Place
    {
        public final int tab;
        /** Null when the remote was never on the page itself. */
        public final String cell;
        public final String child;
        public final int position;
        public final int inner;

        public Place(int tab, String cell, String child, int position, int inner)
        {
            this.tab = tab;
            this.cell = cell;
            this.child = child;
            this.position = position;
            this.inner = inner;
        }
    }

    private ReopenMemory()
    {
    }

    static boolean sameBoot(long savedBootMs, long currentBootMs)
    {
        return savedBootMs > 0 && Math.abs(savedBootMs - currentBootMs) <= BOOT_TOLERANCE_MS;
    }

    static boolean validTab(int tab)
    {
        return tab >= 0 && tab < 4;
    }

    /** P55: true when the app was left (leftMs, wall clock; 0 for not known) more than 30 minutes before now. */
    static boolean awayTooLong(long leftMs, long nowMs)
    {
        return leftMs > 0 && nowMs - leftMs > AWAY_MS;
    }

    /** P55: the whole app went to the background (every page hidden): remember when. */
    public static void left(Context context, long nowMs)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        // R66: no setting written while a video plays; held until it ends.
        PlaybackWriteHold.write(LEFT, () -> prefs.edit().putLong(LEFT, nowMs).apply());
    }

    /**
     * P55: the app is in front again. If it was away too long while still running, Home is asked for (the page
     * takes it with {@link #takeHomeNext()}); the mark is cleared either way.
     */
    public static void back(Context context, long nowMs)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        long left = prefs.getLong(LEFT, 0);
        if (awayTooLong(left, nowMs))
            homeNext = true;
        if (left > 0)
            UserSwitch.back(context, nowMs - left, PlaybackWriteHold.playing());
        PlaybackWriteHold.write(LEFT, () -> prefs.edit().remove(LEFT).apply());
    }

    /**
     * P55, from every page's onCreate: Android brings back a page it had ended, and Supernova was left too long ago.
     * True when Home takes its place. The main screen sees to itself ({@link #load}), the player stays (J11), and
     * going from page to page within Supernova is no coming back.
     */
    public static boolean homeInstead(Activity page, Bundle saved)
    {
        if (saved == null || page instanceof MainActivityLeanback || CustomApplication.isForeground())
        {
            return false;
        }
        long left = PreferenceManager.getDefaultSharedPreferences(page).getLong(LEFT, 0);
        if (!awayTooLong(left, System.currentTimeMillis()))
        {
            return false;
        }
        page.startActivity(new Intent(page, MainActivityLeanback.class)
                               .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        page.finish();
        return true;
    }

    /** P55: true once after a long time away with the app still running. */
    public static boolean takeHomeNext()
    {
        boolean home = homeNext;
        homeNext = false;
        return home;
    }

    private static long bootMs()
    {
        return System.currentTimeMillis() - SystemClock.elapsedRealtime();
    }

    public static void save(Context context, Place place)
    {
        if (place == null || !validTab(place.tab))
        {
            return;
        }
        long boot = bootMs();
        PlaybackWriteHold.write(TAB, () -> {
            SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
            editor.putInt(TAB, place.tab);
            editor.putString(CELL, place.cell);
            editor.putString(CHILD, place.child);
            editor.putInt(POSITION, place.position);
            editor.putInt(INNER, place.inner);
            editor.putLong(BOOT, boot);
            editor.apply();
        });
    }

    /**
     * The remembered place, or null on a first launch, after a device restart, after leaving with Back, or when the
     * app was left more than 30 minutes ago (P55).
     */
    public static Place load(Context context)
    {
        return load(context, System.currentTimeMillis());
    }

    static Place load(Context context, long nowMs)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        int tab = prefs.getInt(TAB, -1);
        if (awayTooLong(prefs.getLong(LEFT, 0), nowMs))
        {
            return null;
        }
        if (!validTab(tab) || !sameBoot(prefs.getLong(BOOT, 0), bootMs()))
        {
            return null;
        }
        // R23 (owner, 8 Dec: Home opened scrolled down, the hero's top under the bar): a cold start onto Home always
        // opens it at its top with focus on Home in the bar (RULES §16 launch focus); only the other pages reopen
        // on their remembered item within 30 minutes.
        if (tab == 0)
        {
            return null;
        }
        return new Place(tab, prefs.getString(CELL, null), prefs.getString(CHILD, null), prefs.getInt(POSITION, 0),
                         prefs.getInt(INNER, 0));
    }

    public static void clear(Context context)
    {
        PlaybackWriteHold.write(TAB, () -> {
            SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
            editor.remove(TAB);
            editor.remove(CELL);
            editor.remove(CHILD);
            editor.remove(POSITION);
            editor.remove(INNER);
            editor.remove(BOOT);
            editor.apply();
        });
    }
}
