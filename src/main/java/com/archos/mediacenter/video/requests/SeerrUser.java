package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** One of Seerr's users, for "Request as". */
public final class SeerrUser
{
    public final int id;
    public final String name;

    SeerrUser(int id, String name)
    {
        this.id = id;
        this.name = name;
    }

    /** All of them, or null when Seerr didn't say. Off the main thread. */
    public static List<SeerrUser> all(Context context)
    {
        ServerAnswer answer = ServerClient.get(context, MediaServer.SEERR, "user?take=200&sort=displayname");
        JSONArray found = answer.good() ? answer.object().optJSONArray("results") : null;
        if (found == null)
        {
            return null;
        }
        List<SeerrUser> users = new ArrayList<>();
        for (int i = 0; i < found.length(); i++)
        {
            JSONObject user = found.optJSONObject(i);
            if (user != null && user.optInt("id") > 0)
            {
                users.add(new SeerrUser(user.optInt("id"), name(user)));
            }
        }
        return users;
    }

    /** Never an email address: one with no other name goes by what comes before its @. */
    static String name(JSONObject user)
    {
        for (String key : new String[] {"displayName", "username", "plexUsername", "jellyfinUsername", "email"})
        {
            String name = user.isNull(key) ? "" : user.optString(key).trim();
            if (!name.isEmpty())
            {
                return name.indexOf('@') > 0 ? name.substring(0, name.indexOf('@')) : name;
            }
        }
        return "User " + user.optInt("id");
    }
}
