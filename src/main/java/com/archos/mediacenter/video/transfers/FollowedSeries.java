package com.archos.mediacenter.video.transfers;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.LinkedHashSet;
import java.util.Set;

/** A series with "Bring new episodes to this device" on (TRANSFERS.md, frame 07). */
public final class FollowedSeries
{
    /** The series' number at its information service. */
    public final long online;
    public final String name;
    public final String picture;
    /** "1x5": the episodes that were there when this was switched on, and those brought since. */
    final Set<String> known = new LinkedHashSet<>();
    /** "S1 E6", or empty while nothing has been brought yet. */
    public String last = "";
    public long lastAt;

    public FollowedSeries(long online, String name, String picture)
    {
        this.online = online;
        this.name = name;
        this.picture = picture == null ? "" : picture;
    }

    static String key(int season, int episode)
    {
        return season + "x" + episode;
    }

    FollowedSeries copy()
    {
        FollowedSeries copy = new FollowedSeries(online, name, picture);
        copy.known.addAll(known);
        copy.last = last;
        copy.lastAt = lastAt;
        return copy;
    }

    JSONObject write() throws JSONException
    {
        JSONObject kept = new JSONObject();
        kept.put("online", online);
        kept.put("name", name);
        kept.put("picture", picture);
        kept.put("known", new JSONArray(known));
        kept.put("last", last);
        kept.put("lastAt", lastAt);
        return kept;
    }

    static FollowedSeries read(JSONObject kept) throws JSONException
    {
        FollowedSeries series =
            new FollowedSeries(kept.getLong("online"), kept.getString("name"), kept.optString("picture"));
        JSONArray known = kept.optJSONArray("known");
        for (int index = 0; known != null && index < known.length(); index++)
        {
            series.known.add(known.getString(index));
        }
        series.last = kept.optString("last");
        series.lastAt = kept.optLong("lastAt");
        return series;
    }
}
