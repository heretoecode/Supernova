package com.archos.mediacenter.video.player;

import android.content.SharedPreferences;

import com.archos.mediacenter.video.leanback.EveningMode;

import java.util.Calendar;
import java.util.Locale;

/**
 * #369, player › Audio › For Quiet Evenings (ARR_SPACE_NIGHT.md, i03): Night mode, which can also come on by itself
 * after a time and goes again in the morning, and Clearer dialogue. What they do to the sound is the engine's
 * (audio_boost.h and audio_dialogue.h), and both reach it as one number.
 */
public final class NightSound
{
    /** Night mode, switched on by hand: on until it is switched off. */
    public static final String NIGHT = "pref_audio_filt_night_int_key";
    /** 0 to 3: Off, Low, Medium, High. */
    public static final String DIALOGUE = "supernova_clearer_dialogue";
    /** "22:00", or "" for never. */
    public static final String FROM = "supernova_night_mode_from";
    /** Switched off during a night it had come on by itself: it stays off until this moment. */
    static final String OFF_UNTIL = "supernova_night_mode_off_until";

    static final String[] LEVELS = {"Off", "Low", "Medium", "High"};
    static final String MORNING = "07:00";

    private static final int FIRST = 19 * 60;
    private static final int STEP = 30;
    private static final int TIMES = 13;
    private static final int DAY = 24 * 60;

    private NightSound()
    {
    }

    static boolean on(SharedPreferences prefs, long now)
    {
        return prefs.getBoolean(NIGHT, false) || byItself(prefs, now) && now >= prefs.getLong(OFF_UNTIL, 0);
    }

    static void set(SharedPreferences prefs, boolean on, long now)
    {
        SharedPreferences.Editor editor = prefs.edit();
        if (!byItself(prefs, now))
        {
            editor.putBoolean(NIGHT, on);
        }
        else if (on)
        {
            editor.remove(OFF_UNTIL);
        }
        else
        {
            editor.putBoolean(NIGHT, false).putLong(OFF_UNTIL, after(MORNING, now));
        }
        editor.apply();
    }

    static int dialogue(SharedPreferences prefs)
    {
        return Math.max(0, Math.min(LEVELS.length - 1, prefs.getInt(DIALOGUE, 0)));
    }

    /** What the engine is told beside the boost's level: Night mode is the lowest bit, the dialogue the next two. */
    static int forEngine(boolean night, int dialogue)
    {
        return (night ? 1 : 0) | dialogue << 1;
    }

    static String from(SharedPreferences prefs)
    {
        return prefs.getString(FROM, "");
    }

    /** Off, then every half-hour from 19:00 to 01:00. */
    static void stepFrom(SharedPreferences prefs, int direction)
    {
        int now = 0;
        for (int i = 1; i <= TIMES; i++)
        {
            if (time(i).equals(from(prefs)))
            {
                now = i;
            }
        }
        int next = Math.floorMod(now + direction, TIMES + 1);
        prefs.edit().putString(FROM, next == 0 ? "" : time(next)).remove(OFF_UNTIL).apply();
    }

    /** Milliseconds until Night mode may have to come on or go by itself; -1 when it never does. */
    static long untilNextLook(SharedPreferences prefs, long now)
    {
        String from = from(prefs);
        return from.isEmpty() ? -1 : Math.min(after(from, now), after(MORNING, now)) - now;
    }

    private static String time(int step)
    {
        int minutes = (FIRST + (step - 1) * STEP) % DAY;
        return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }

    private static boolean byItself(SharedPreferences prefs, long now)
    {
        String from = from(prefs);
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(now);
        int minute = at.get(Calendar.HOUR_OF_DAY) * 60 + at.get(Calendar.MINUTE);
        return !from.isEmpty()
            && EveningMode.within(minute, EveningMode.minutes(from, 0), EveningMode.minutes(MORNING, 0));
    }

    /** The next time the clock says {@code time}. */
    private static long after(String time, long now)
    {
        int minutes = EveningMode.minutes(time, 0);
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(now);
        at.set(Calendar.HOUR_OF_DAY, minutes / 60);
        at.set(Calendar.MINUTE, minutes % 60);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if (at.getTimeInMillis() <= now)
        {
            at.add(Calendar.DAY_OF_MONTH, 1);
        }
        return at.getTimeInMillis();
    }
}
