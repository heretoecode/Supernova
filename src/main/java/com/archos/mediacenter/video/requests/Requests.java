package com.archos.mediacenter.video.requests;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** #363: what the owner's servers are used for, as chosen in Settings › Services. All of it waits for a connection. */
public final class Requests
{
    public static final String SEERR = "supernova_seerr";
    public static final String IN_SEARCH = "supernova_seerr_search";
    public static final String DISCOVER = "supernova_seerr_discover";
    public static final String MISSING_EPISODES = "supernova_seerr_missing_episodes";
    public static final String MISSING_FILMS = "supernova_seerr_missing_films";
    public static final String COMING = "supernova_coming_row";
    public static final String COMING_DAYS = "supernova_coming_days";
    public static final String SONARR = "supernova_sonarr";
    public static final String RADARR = "supernova_radarr";
    public static final String TELL = "supernova_removed_tell";
    public static final String SPACE_SAVER = "supernova_space_saver";
    /** Removes files by itself, so it is only ever switched on by hand: no backup holds it. */
    public static final String REMOVE_WATCHED = "supernova_remove_watched";

    public static final String TELL_STOP = "stop";
    public static final String TELL_NOTHING = "nothing";
    public static final String TELL_ASK = "ask";
    public static final String SPACE_AT_THE_END = "end";
    public static final String SPACE_IN_CARE = "care";
    public static final String SPACE_OFF = "off";
    public static final String NEVER = "0";

    private Requests()
    {
    }

    private static SharedPreferences prefs(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    /** One of the four switches under Requests, which mean nothing until Seerr is connected. */
    public static boolean on(Context context, String key)
    {
        return MediaServer.SEERR.connected(context) && prefs(context).getBoolean(key, true);
    }

    /** The server behind a row that opens its panel; null for any other row. */
    public static MediaServer server(String key)
    {
        if (key == null)
        {
            return null;
        }
        switch (key)
        {
            case SEERR:
                return MediaServer.SEERR;
            case SONARR:
                return MediaServer.SONARR;
            case RADARR:
                return MediaServer.RADARR;
            default:
                return null;
        }
    }

    /** What a row still waits for, in plain words; null when it can be used. */
    public static String waitsFor(Context context, String key)
    {
        switch (key)
        {
            case IN_SEARCH:
            case DISCOVER:
            case MISSING_EPISODES:
            case MISSING_FILMS:
                return MediaServer.SEERR.connected(context) ? null : "Connect Seerr first";
            case COMING:
            case COMING_DAYS:
                return MediaServer.any(context) ? null : "Connect Seerr, Sonarr or Radarr first";
            case TELL:
                return MediaServer.SONARR.connected(context) || MediaServer.RADARR.connected(context)
                    ? null : "Connect Sonarr or Radarr first";
            default:
                return null;
        }
    }

    /** The line under a server's row: "Connected · requesting as Me", "Connected · seedbox.example · TV shows". */
    public static String line(Context context, MediaServer server)
    {
        if (!server.connected(context))
        {
            return server == MediaServer.SEERR ? "Request films and shows that aren't in your library"
                : server == MediaServer.SONARR ? "Upcoming episodes, and told when you remove a show"
                                               : "Upcoming films, and told when you remove one";
        }
        if (server == MediaServer.SEERR)
        {
            return "Connected · requesting as " + server.requestAsName(context);
        }
        return "Connected · " + MediaServer.shortened(server.address(context))
            + (server == MediaServer.SONARR ? " · TV shows" : " · films");
    }

    /** At the right of a server's row: nothing when it is connected. */
    public static String state(Context context, MediaServer server)
    {
        if (server.connected(context))
        {
            return "";
        }
        return server.address(context).isEmpty() && !server.hasKey(context) ? "Not set up" : "Not connected";
    }
}
