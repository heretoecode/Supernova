package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SwitchPreferenceCompat;

import com.archos.mediacenter.video.requests.Requests;

/**
 * #363: Settings › Services › Requests, Coming to your library, and Sonarr and Radarr (`discover-request-v1/tv/10`,
 * `ideas-v1/tv/06`); the page's words are in SettingsLayout. The three servers' rows open {@link ServerPanel}.
 */
final class ServerRows
{
    private ServerRows()
    {
    }

    static void install(Context context, PreferenceCategory into)
    {
        for (String server : new String[] {Requests.SEERR, Requests.SONARR, Requests.RADARR})
        {
            Preference opens = new Preference(context);
            opens.setKey(server);
            opens.setTitle(Requests.server(server).label);
            opens.setPersistent(false);
            into.addPreference(opens);
        }
        for (String on : new String[] {Requests.IN_SEARCH, Requests.DISCOVER, Requests.MISSING_EPISODES,
                                       Requests.MISSING_FILMS, Requests.COMING})
        {
            SwitchPreferenceCompat toggle = new SwitchPreferenceCompat(context);
            toggle.setKey(on);
            toggle.setTitle(SettingsLayout.copy(on)[0]);
            toggle.setDefaultValue(true);
            into.addPreference(toggle);
        }
        into.addPreference(list(context, Requests.COMING_DAYS, "7"));
        into.addPreference(list(context, Requests.TELL, Requests.TELL_STOP));
        into.addPreference(list(context, Requests.SPACE_SAVER, Requests.SPACE_AT_THE_END));
        into.addPreference(list(context, Requests.REMOVE_WATCHED, Requests.NEVER));
        refresh(into);
    }

    /** What waits for a connection is dimmed and says which. */
    static void refresh(androidx.preference.PreferenceGroup within)
    {
        for (String key : new String[] {Requests.IN_SEARCH, Requests.DISCOVER, Requests.MISSING_EPISODES,
                                        Requests.MISSING_FILMS, Requests.COMING, Requests.COMING_DAYS,
                                        Requests.TELL})
        {
            Preference row = within.findPreference(key);
            if (row != null)
            {
                row.setEnabled(Requests.waitsFor(row.getContext(), key) == null);
            }
        }
    }

    private static ListPreference list(Context context, String key, String first)
    {
        String[][] choices = SettingsLayout.choices(key);
        ListPreference list = new ListPreference(context);
        list.setKey(key);
        list.setTitle(SettingsLayout.copy(key)[0]);
        list.setEntries(choices[1]);
        list.setEntryValues(choices[0]);
        list.setDefaultValue(first);
        return list;
    }
}
