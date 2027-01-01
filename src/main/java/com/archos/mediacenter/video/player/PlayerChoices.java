package com.archos.mediacenter.video.player;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.videodb.PlaybackWatched;

/**
 * #367 (`docs/design/FINER_SETTINGS.md` F2–F9): the finer choices of Settings › Playback, as the player reads them.
 * Each starts as Supernova has always played, except the Up Next card, which starts as it is drawn.
 */
public final class PlayerChoices
{
    /** F9: "Ends 21:50" beside the time. */
    public static final String END_TIME = "supernova_show_end_time";
    /** F3: how far one press of Left and of Right goes, in seconds. */
    public static final String JUMP_BACK = "supernova_jump_back";
    public static final String JUMP_FORWARD = "supernova_jump_forward";
    public static final String JUMP_DEFAULT = "10";
    /** F2: how much of a video is all of it: a share of it, or its end credits. */
    public static final String WATCHED_AT = "supernova_watched_at";
    public static final String AT_THE_CREDITS = "credits";
    /** F5: the next episode, by itself and as a card. The first is the play mode, which is kept as its number. */
    public static final String NEXT_BY_ITSELF = "supernova_play_next_episode";
    public static final String NEXT_CARD = "supernova_up_next_card";
    public static final String NEXT_BEFORE = "supernova_up_next_before";
    public static final String NEXT_BEFORE_DEFAULT = "30";
    public static final String PLAY_MODE = "pref_play_mode_int_key";
    static final int ONE_ONLY = 0;
    static final int ONE_AFTER_ANOTHER = 4;
    /** F4: how long the film waits once the TV has changed its refresh rate, in seconds. */
    public static final String RATE_PAUSE = "supernova_rate_pause";
    /** F7: the picture format a film or show starts in, until it has one of its own. */
    public static final String PICTURE_FORMAT = "supernova_picture_format";
    public static final String NORMAL = "0";
    public static final String ZOOM = "1";
    public static final String STRETCH = "2";

    private PlayerChoices()
    {
    }

    private static SharedPreferences prefs(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    private static int number(SharedPreferences prefs, String key, String otherwise)
    {
        try
        {
            return Integer.parseInt(prefs.getString(key, otherwise));
        }
        catch (ClassCastException | NumberFormatException damaged)
        {
            return Integer.parseInt(otherwise);
        }
    }

    public static boolean showsEndTime(Context context)
    {
        return prefs(context).getBoolean(END_TIME, true);
    }

    /** One press of Left (-1) or Right (1), in milliseconds. */
    public static int jumpMs(Context context, int way)
    {
        return number(prefs(context), way < 0 ? JUMP_BACK : JUMP_FORWARD, JUMP_DEFAULT) * 1000;
    }

    /** The share of a video that is all of it, in per cent, or 0 when its end credits decide. */
    static int watchedShare(SharedPreferences prefs)
    {
        String chosen = prefs.getString(WATCHED_AT, AT_THE_CREDITS);
        return AT_THE_CREDITS.equals(chosen) ? 0 : number(prefs, WATCHED_AT, "90");
    }

    /** For a player that isn't ours and knows nothing of credits: this much of it, in per cent, is watched. */
    public static boolean watchedElsewhere(Context context, int percent)
    {
        int share = watchedShare(prefs(context));
        return percent >= (share == 0 ? PlaybackWatched.FALLBACK_PERCENT : share);
    }

    public static boolean nextByItself(SharedPreferences prefs)
    {
        return prefs.getInt(PLAY_MODE, ONE_AFTER_ANOTHER) == ONE_AFTER_ANOTHER;
    }

    public static void setNextByItself(SharedPreferences prefs, boolean on)
    {
        prefs.edit().putInt(PLAY_MODE, on ? ONE_AFTER_ANOTHER : ONE_ONLY).apply();
    }

    static boolean nextCard(Context context)
    {
        return prefs(context).getBoolean(NEXT_CARD, true);
    }

    static long nextBeforeMs(Context context)
    {
        return number(prefs(context), NEXT_BEFORE, NEXT_BEFORE_DEFAULT) * 1000L;
    }

    static long ratePauseMs(Context context)
    {
        return number(prefs(context), RATE_PAUSE, "0") * 1000L;
    }

    static int pictureFormat(SharedPreferences prefs)
    {
        return number(prefs, PICTURE_FORMAT, NORMAL);
    }
}
