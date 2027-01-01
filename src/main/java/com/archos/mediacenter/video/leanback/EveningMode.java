package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.player.PlayerActivity;

import java.lang.ref.WeakReference;
import java.util.Calendar;

/**
 * Settings › Library › Evening mode (#367, F25; `finer-settings-v1/tv/12`; off): Supernova's pages and their panels a
 * little warmer and dimmer between two times of day. Every colour on the page is multiplied by one warm grey as the
 * window is drawn, so black stays black and nothing is drawn twice. The player, and any panel over it, never changes.
 */
public final class EveningMode implements Application.ActivityLifecycleCallbacks
{
    public static final String KEY = "supernova_evening_mode";
    public static final String FROM = "supernova_evening_from";
    public static final String UNTIL = "supernova_evening_until";
    public static final String STRENGTH = "supernova_evening_strength";
    public static final String FROM_DEFAULT = "21:00";
    public static final String UNTIL_DEFAULT = "07:00";
    public static final String GENTLE = "gentle";
    public static final String MEDIUM = "medium";
    public static final String STRONG = "strong";

    private static final int DAY = 24 * 60;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> front = new WeakReference<>(null);
    private static final Runnable TURN = EveningMode::refresh;

    private EveningMode()
    {
    }

    public static void install(Application app)
    {
        app.registerActivityLifecycleCallbacks(new EveningMode());
    }

    /** What the page's colours are multiplied by; 0 for a page as it is. */
    static int tint(SharedPreferences prefs, int minute)
    {
        if (!prefs.getBoolean(KEY, false) || !within(minute, minutes(prefs.getString(FROM, FROM_DEFAULT), 21 * 60),
                                                     minutes(prefs.getString(UNTIL, UNTIL_DEFAULT), 7 * 60)))
        {
            return 0;
        }
        switch (prefs.getString(STRENGTH, GENTLE))
        {
            case STRONG:
                return 0xFF96876C;
            case MEDIUM:
                return 0xFFB5A991;
            default:
                return 0xFFD0CABA;
        }
    }

    /** From nine till seven goes over midnight. */
    public static boolean within(int minute, int from, int until)
    {
        return from <= until ? minute >= from && minute < until : minute >= from || minute < until;
    }

    /** "21:00" in minutes of the day. */
    public static int minutes(String time, int otherwise)
    {
        if (time == null || !time.matches("([01]\\d|2[0-3]):[0-5]\\d"))
        {
            return otherwise;
        }
        return Integer.parseInt(time.substring(0, 2)) * 60 + Integer.parseInt(time.substring(3));
    }

    /** The page in front, again: a setting changed, or the time came. */
    public static void refresh()
    {
        MAIN.removeCallbacks(TURN);
        Activity page = front.get();
        if (page == null)
        {
            return;
        }
        dress(page, page.getWindow());
        for (Dialog open : PreviewDialog.open(page))
        {
            dress(page, open.getWindow());
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(page);
        if (prefs.getBoolean(KEY, false))
        {
            Calendar now = Calendar.getInstance();
            int minute = minute(now);
            int next = Math.min(until(minute, minutes(prefs.getString(FROM, FROM_DEFAULT), 21 * 60)),
                                until(minute, minutes(prefs.getString(UNTIL, UNTIL_DEFAULT), 7 * 60)));
            MAIN.postDelayed(TURN, next * 60_000L - now.get(Calendar.SECOND) * 1000L + 500);
        }
    }

    private static int until(int minute, int then)
    {
        int wait = (then - minute + DAY) % DAY;
        return wait == 0 ? DAY : wait;
    }

    private static int minute(Calendar now)
    {
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
    }

    static void dress(Context context, Window window)
    {
        if (window == null)
        {
            return;
        }
        int tint = overThePlayer(context) ? 0
            : tint(PreferenceManager.getDefaultSharedPreferences(context), minute(Calendar.getInstance()));
        View whole = window.getDecorView();
        Drawable now = whole.getForeground();
        if (now instanceof Warmth ? ((Warmth) now).tint == tint : tint == 0)
        {
            return;
        }
        whole.setForeground(tint == 0 ? null : new Warmth(tint));
    }

    private static boolean overThePlayer(Context context)
    {
        Context at = context;
        while (at instanceof ContextWrapper && !(at instanceof Activity))
        {
            at = ((ContextWrapper) at).getBaseContext();
        }
        return at instanceof PlayerActivity;
    }

    /** Multiplies what is drawn under it; where nothing is, as round a panel, nothing comes. */
    static final class Warmth extends Drawable
    {
        final int tint;

        Warmth(int tint)
        {
            this.tint = tint;
        }

        @Override
        public void draw(Canvas canvas)
        {
            canvas.drawColor(tint, PorterDuff.Mode.MULTIPLY);
        }

        @Override
        public void setAlpha(int alpha)
        {
        }

        @Override
        public void setColorFilter(ColorFilter filter)
        {
        }

        @SuppressWarnings("deprecation") // every Drawable must still have it
        @Override
        public int getOpacity()
        {
            return PixelFormat.TRANSLUCENT;
        }
    }

    @Override
    public void onActivityResumed(Activity activity)
    {
        front = new WeakReference<>(activity);
        refresh();
    }

    @Override
    public void onActivityPaused(Activity activity)
    {
        if (front.get() == activity)
        {
            front.clear();
            MAIN.removeCallbacks(TURN);
        }
    }

    /** Before its first picture, so a page never opens bright and then turns. */
    @Override
    public void onActivityStarted(Activity activity)
    {
        dress(activity, activity.getWindow());
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle saved)
    {
    }

    @Override
    public void onActivityStopped(Activity activity)
    {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle state)
    {
    }

    @Override
    public void onActivityDestroyed(Activity activity)
    {
    }
}
