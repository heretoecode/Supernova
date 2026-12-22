package com.archos.mediacenter.video.leanback.settings;

import android.app.Activity;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SwitchPreferenceCompat;

import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenRowsPanel;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings › Library › Shield Home Screen (HOME_SCREEN_ROWS.md, `home-screen-rows-v1/tv/01`); the rows' words are in
 * SettingsLayout. "Rows for" is only there with more than one user.
 */
final class HomeScreenSettings
{
    private HomeScreenSettings()
    {
    }

    static void install(Activity page, PreferenceCategory into)
    {
        Preference on = toggle(page, HomeScreen.ON, "Supernova on the home screen");
        Preference playNext = tells(page, toggle(page, HomeScreen.PLAY_NEXT, "Continue Watching in Play Next"));
        Preference rows = new Preference(page);
        rows.setKey(HomeScreen.ROWS);
        rows.setTitle("Rows on the home screen");
        rows.setPersistent(false);
        Runnable counted = () -> rows.setSummary(HomeScreenRowsPanel.count(page));
        rows.setOnPreferenceClickListener(p -> {
            HomeScreenRowsPanel.show(page, counted);
            return true;
        });
        List<Preference> below = new ArrayList<>(List.of(playNext, rows));
        Preference who = who(page);
        if (who != null)
        {
            below.add(tells(page, who));
        }
        on.setOnPreferenceChangeListener((p, value) -> {
            boolean yes = Boolean.TRUE.equals(value);
            below.forEach(row -> row.setEnabled(yes));
            HomeScreenRowsPanel.turned(page, yes, counted);
            return true;
        });
        into.addPreference(on);
        for (Preference row : below)
        {
            row.setEnabled(HomeScreen.on(page));
            into.addPreference(row);
        }
    }

    /** Null with one user alone: then there is nothing to choose. */
    private static Preference who(Activity page)
    {
        List<String> names = new ArrayList<>(List.of("Whoever watched last"));
        List<String> values = new ArrayList<>(List.of(HomeScreen.WHOEVER));
        for (Person user : People.of(page).users())
        {
            if (!user.guest())
            {
                names.add(user.name);
                values.add(Long.toString(user.id));
            }
        }
        if (values.size() < 3)
        {
            return null;
        }
        ListPreference who = new ListPreference(page);
        who.setKey(HomeScreen.FOR);
        who.setTitle("Rows for");
        who.setEntries(names.toArray(new String[0]));
        who.setEntryValues(values.toArray(new String[0]));
        who.setDefaultValue(HomeScreen.WHOEVER);
        return who;
    }

    private static Preference toggle(Activity page, String key, String title)
    {
        SwitchPreferenceCompat toggle = new SwitchPreferenceCompat(page);
        toggle.setKey(key);
        toggle.setTitle(title);
        toggle.setDefaultValue(true);
        return toggle;
    }

    private static Preference tells(Activity page, Preference setting)
    {
        setting.setOnPreferenceChangeListener((p, value) -> {
            HomeScreen.settingChanged(page);
            return true;
        });
        return setting;
    }
}
