package com.archos.mediacenter.video.leanback.scrapping;

import android.content.Context;

import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import com.archos.mediacenter.video.streaming.StreamingRepository;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

/**
 * What was meant when TMDB knows nothing of the words as they were typed (RULES §15): a title one letter out, the same
 * title but for its points, accents or "The", or the one a TVDB or Trakt number belongs to. Worker-only.
 */
final class MeantTitle
{
    /** {@link ForgivingMatchSearch}'s mark for one letter out; below it the title only shares some words. */
    private static final int ONE_LETTER_OUT = 85;

    final int tmdb;
    final String title;

    private MeantTitle(int tmdb, String title)
    {
        this.tmdb = tmdb;
        this.title = title;
    }

    /** Null when nothing comes close; {@code kind} is "movie" or "tv". */
    static MeantTitle by(String typed, String kind, ForgivingMatchSearch.Gateway gateway)
    {
        List<ForgivingMatchSearch.Hit> hits = ForgivingMatchSearch.search(typed, kind, gateway, () -> false);
        if (hits.isEmpty() || hits.get(0).score() < ONE_LETTER_OUT || !kind.equals(hits.get(0).kind()))
        {
            return null;
        }
        JSONObject found = hits.get(0).row();
        return new MeantTitle(found.optInt("id"), found.optString("movie".equals(kind) ? "title" : "name"));
    }

    static ForgivingMatchSearch.Gateway online(Context context)
    {
        Context app = context.getApplicationContext();
        return new ForgivingMatchSearch.Gateway()
        {
            @Override public JSONObject tmdb(String path, Map<String, String> parameters) throws Exception
            {
                return StreamingRepository.matchSearch(app, path, parameters);
            }

            @Override public JSONArray trakt(String path) throws Exception
            {
                return StreamingRepository.traktDiscovery(app, path, StreamingRepository.readOnlyNetworkClient());
            }
        };
    }
}
