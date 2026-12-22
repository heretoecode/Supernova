package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SwitchPreferenceCompat;

import com.archos.mediacenter.video.leanback.screensaver.Screensaver;

/** Settings › System › Screensaver (`screensaver-v2/tv/01`): four rows; the page's words are in SettingsLayout. */
final class ScreensaverRows
{
    private ScreensaverRows()
    {
    }

    static void install(Context context, PreferenceCategory into)
    {
        Preference open = new Preference(context);
        open.setKey(Screensaver.OPEN);
        open.setTitle("Supernova screensaver");
        open.setPersistent(false);
        open.setOnPreferenceClickListener(p -> {
            Screensaver.openAndroidSettings(context);
            return true;
        });
        into.addPreference(open);
        into.addPreference(list(context, Screensaver.SHOWS, "Shows", Screensaver.SHOWS_LABELS,
                                Screensaver.SHOWS_VALUES, Screensaver.BOTH));
        into.addPreference(list(context, Screensaver.EVERY, "Change picture every", Screensaver.EVERY_LABELS,
                                Screensaver.EVERY_VALUES, Screensaver.EVERY_DEFAULT));
        SwitchPreferenceCompat words = new SwitchPreferenceCompat(context);
        words.setKey(Screensaver.WORDS);
        words.setTitle("Show the title and clock");
        words.setDefaultValue(true);
        into.addPreference(words);
    }

    private static ListPreference list(Context context, String key, String title, String[] labels, String[] values,
                                       String first)
    {
        ListPreference list = new ListPreference(context);
        list.setKey(key);
        list.setTitle(title);
        list.setEntries(labels);
        list.setEntryValues(values);
        list.setDefaultValue(first);
        return list;
    }
}
