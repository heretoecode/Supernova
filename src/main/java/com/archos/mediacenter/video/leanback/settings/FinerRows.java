package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;
import androidx.preference.TwoStatePreference;

import com.archos.mediacenter.utils.introdb.IntroSegments;
import com.archos.mediacenter.video.leanback.EveningMode;
import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.LibraryChoices;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.PosterMarks;
import com.archos.mediacenter.video.leanback.details.ThemeTune;
import com.archos.mediacenter.video.player.PlayerChoices;
import com.archos.mediacenter.video.player.MainAudio;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.player.ShowSubtitles;
import com.archos.mediacenter.video.player.SubtitleManager;

/**
 * #367: the finer settings (`finer-settings-v1/tv/01`–`04`); the page's words are in SettingsLayout. Each row holds
 * its setting under its key, save for Play the next episode, which is the player's own play mode.
 */
final class FinerRows
{
    private static final int MARKS_WIDTH_DP = 380;

    private FinerRows()
    {
    }

    static void install(Context context, PreferenceGroup into)
    {
        playback(context, into);
        audio(context, into);
        subtitles(context, into);
        library(context, into);
        refresh(into);
    }

    private static void playback(Context context, PreferenceGroup into)
    {
        toggle(context, into, PlayerChoices.END_TIME, true);
        list(context, into, PlayerChoices.JUMP_BACK, PlayerChoices.JUMP_DEFAULT);
        list(context, into, PlayerChoices.JUMP_FORWARD, PlayerChoices.JUMP_DEFAULT);
        list(context, into, PlayWhichCopy.WHICH, PlayWhichCopy.ASK);
        list(context, into, PlayerChoices.WATCHED_AT, PlayerChoices.AT_THE_CREDITS);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SwitchPreferenceCompat next = new SwitchPreferenceCompat(context);
        next.setKey(PlayerChoices.NEXT_BY_ITSELF);
        next.setTitle(SettingsLayout.copy(PlayerChoices.NEXT_BY_ITSELF)[0]);
        next.setPersistent(false);
        next.setChecked(PlayerChoices.nextByItself(prefs));
        next.setOnPreferenceChangeListener((row, on) -> {
            PlayerChoices.setNextByItself(prefs, (Boolean) on);
            return true;
        });
        into.addPreference(next);
        toggle(context, into, PlayerChoices.NEXT_CARD, true);
        list(context, into, PlayerChoices.NEXT_BEFORE, PlayerChoices.NEXT_BEFORE_DEFAULT);
        toggle(context, into, SegmentSkippingPolicy.FILMS, false);
        for (IntroSegments.Type type : IntroSegments.Type.values())
        {
            list(context, into, SegmentSkippingPolicy.filmKey(type), SegmentSkippingPolicy.filmDefault(type).name());
        }
        list(context, into, PlayerChoices.RATE_PAUSE, "0");
        list(context, into, PlayerChoices.PICTURE_FORMAT, PlayerChoices.NORMAL);
    }

    private static void audio(Context context, PreferenceGroup into)
    {
        toggle(context, into, MainAudio.KEY, true);
        list(context, into, ThemeTune.KEY, ThemeTune.OFF);
    }

    private static void subtitles(Context context, PreferenceGroup into)
    {
        toggle(context, into, SubtitleManager.KEY_RISE, true);
        toggle(context, into, SubtitleManager.KEY_GENTLE, true);
        toggle(context, into, SubtitleManager.KEY_MY_STYLE, false);
    }

    private static void library(Context context, PreferenceGroup into)
    {
        LibraryPagesRows.install(context, into);
        toggle(context, into, LibraryChoices.HIDE_RATINGS, false);
        toggle(context, into, LibraryChoices.AGE_RATINGS, true);
        Preference marks = new Preference(context);
        marks.setKey(PosterMarks.ROW);
        marks.setTitle(SettingsLayout.copy(PosterMarks.ROW)[0]);
        marks.setPersistent(false);
        into.addPreference(marks);
        list(context, into, LibraryChoices.CONTINUE_OPENS, LibraryChoices.PLAYS);
        list(context, into, LibraryChoices.CONTINUE_PICTURE, LibraryChoices.STILL);
        list(context, into, LibraryChoices.CONTINUE_DROP, "0");
        toggle(context, into, LibraryChoices.RECENT_UNWATCHED, true);
        toggle(context, into, EveningMode.KEY, false);
        list(context, into, EveningMode.FROM, EveningMode.FROM_DEFAULT);
        list(context, into, EveningMode.UNTIL, EveningMode.UNTIL_DEFAULT);
        list(context, into, EveningMode.STRENGTH, EveningMode.GENTLE);
    }

    /** Marks on posters › (`finer-settings-v1/tv/05`): the three switches; {@code closed} says the row again. */
    static void marks(Context context, Runnable closed)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        FloatingPanel panel = new FloatingPanel(context, "Marks on posters");
        panel.fixedWidth(MARKS_WIDTH_DP);
        panel.dimPage();
        panel.onClosed(closed);
        panel.words("marks.title", "Marks on posters", 16, android.graphics.Color.WHITE, 9);
        String[] icons = {"tag", "done", "tv"};
        String[] lines = {"A small white corner on titles not started", "On titles you’ve finished",
                          "On shows: how many you haven’t watched"};
        for (int i = 0; i < PosterMarks.KEYS.length; i++)
        {
            String key = PosterMarks.KEYS[i];
            panel.toggle(key, icons[i], PosterMarks.NAMES[i], lines[i], PosterMarks.on(prefs, key),
                         on -> prefs.edit().putBoolean(key, on).apply());
        }
        panel.show(panel.first());
    }

    /** Off, Forced only or Always, kept as the player's own settings ({@link ShowSubtitles}). */
    static void showSubtitles(Context context, PreferenceGroup into, TwoStatePreference hidden)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        list(context, into, ShowSubtitles.ROW, ShowSubtitles.ALWAYS);
        ListPreference row = into.findPreference(ShowSubtitles.ROW);
        row.setPersistent(false);
        row.setValue(ShowSubtitles.of(prefs));
        row.setOnPreferenceChangeListener((p, chosen) -> {
            boolean hides = !ShowSubtitles.ALWAYS.equals(chosen);
            if (hides != hidden.isChecked() && !hidden.callChangeListener(hides))
            {
                return false;
            }
            hidden.setChecked(hides);
            ShowSubtitles.set(prefs, (String) chosen);
            return true;
        });
    }

    /** What waits for another setting: a film's own choices aren't there without it, the rest is dimmed. */
    static void refresh(PreferenceGroup within)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(within.getContext());
        boolean films = prefs.getBoolean(SegmentSkippingPolicy.FILMS, false);
        for (IntroSegments.Type type : IntroSegments.Type.values())
        {
            Preference row = within.findPreference(SegmentSkippingPolicy.filmKey(type));
            if (row != null)
            {
                row.setVisible(films);
            }
        }
        waits(within, PlayerChoices.RATE_PAUSE, prefs.getBoolean("supernova_match_frame_rate", false));
        boolean evening = prefs.getBoolean(EveningMode.KEY, false);
        for (String key : new String[] {EveningMode.FROM, EveningMode.UNTIL, EveningMode.STRENGTH})
        {
            waits(within, key, evening);
        }
        EveningMode.refresh();
        LibraryPagesRows.refresh(within);
        waits(within, PlayerChoices.NEXT_BEFORE, prefs.getBoolean(PlayerChoices.NEXT_CARD, true));
    }

    private static void waits(PreferenceGroup within, String key, boolean ready)
    {
        Preference row = within.findPreference(key);
        if (row != null)
        {
            row.setEnabled(ready);
        }
    }

    /** A value of another kind, from an old backup, is as good as none: Android would close the app over it. */
    private static void keptAs(Context context, String key, Class<?> kind)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Object kept = prefs.getAll().get(key);
        if (kept != null && !kind.isInstance(kept))
        {
            prefs.edit().remove(key).apply();
        }
    }

    private static void toggle(Context context, PreferenceGroup into, String key, boolean first)
    {
        keptAs(context, key, Boolean.class);
        SwitchPreferenceCompat toggle = new SwitchPreferenceCompat(context);
        toggle.setKey(key);
        toggle.setTitle(SettingsLayout.copy(key)[0]);
        toggle.setDefaultValue(first);
        into.addPreference(toggle);
    }

    private static void list(Context context, PreferenceGroup into, String key, String first)
    {
        keptAs(context, key, String.class);
        String[][] choices = SettingsLayout.choices(key);
        ListPreference list = new ListPreference(context);
        list.setKey(key);
        list.setTitle(SettingsLayout.copy(key)[0]);
        list.setEntries(choices[1]);
        list.setEntryValues(choices[0]);
        list.setDefaultValue(first);
        into.addPreference(list);
    }
}
