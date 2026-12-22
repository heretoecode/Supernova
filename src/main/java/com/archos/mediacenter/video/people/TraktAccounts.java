package com.archos.mediacenter.video.people;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Each user's own Trakt account (USERS_TAGS.md). Whoever is watching has theirs in the app's settings, where Trakt's
 * own code reads it; everyone else's is put away with the rest of their settings and is never used meanwhile.
 */
public final class TraktAccounts
{
    private static final String OURS = "trakt_";

    private TraktAccounts()
    {
    }

    /** Null when this user has no account; empty when it is connected and its name isn't known. */
    public static String name(Context context, long user)
    {
        if (user == Viewer.id(context))
        {
            SharedPreferences now = PreferenceManager.getDefaultSharedPreferences(context);
            return said(Trakt.getAccessTokenFromPreferences(now), Trakt.getUserFromPreferences(now));
        }
        JSONObject kept = UserSwitch.kept(context, user);
        return said(value(kept, Trakt.KEY_TRAKT_ACCESS_TOKEN), value(kept, Trakt.KEY_TRAKT_USER));
    }

    private static String said(String token, String name)
    {
        return token == null ? null : name == null ? "" : name;
    }

    private static String value(JSONObject kept, String key)
    {
        JSONArray value = kept.optJSONArray(key);
        return value == null || value.isNull(1) ? null : value.optString(1, null);
    }

    /** Signed in for someone who isn't watching: theirs from the next time they are. Nothing is synced until then. */
    public static void keep(Context context, long user, Trakt.accessToken token)
    {
        try
        {
            JSONObject kept = UserSwitch.kept(context, user);
            if (kept.length() == 0)
            {
                kept = UserSwitch.fresh();
            }
            UserSwitch.put(kept, Trakt.signedInSettings(token));
            UserSwitch.keep(context, user, kept);
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    public static void signOut(Context context, long user)
    {
        if (user == Viewer.id(context))
        {
            Trakt.wipePreferences(PreferenceManager.getDefaultSharedPreferences(context), false);
            new TraktService.Client(context, null, false).wipe();
            return;
        }
        JSONObject kept = UserSwitch.kept(context, user);
        List<String> theirs = new ArrayList<>();
        for (Iterator<String> keys = kept.keys(); keys.hasNext();)
        {
            String key = keys.next();
            if (key.startsWith(OURS))
            {
                theirs.add(key);
            }
        }
        theirs.forEach(kept::remove);
        UserSwitch.keep(context, user, kept);
    }
}
