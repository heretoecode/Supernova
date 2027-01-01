package com.archos.mediacenter.video.requests;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** #364: what the app asks of Seerr: titles, requests and their state. All of it off the main thread. */
public final class Seerr
{
    static final String NOTHING_LEFT = "There is nothing of it left to request";

    /** What became of a request: its number in Seerr, or in plain words why there is none. */
    public static final class Sent
    {
        public final int request;
        /** Somebody has to approve it first. */
        public final boolean waits;
        public final String problem;

        Sent(int request, boolean waits, String problem)
        {
            this.request = request;
            this.waits = waits;
            this.problem = problem;
        }

        public boolean good()
        {
            return problem == null;
        }
    }

    private Seerr()
    {
    }

    public static boolean connected(Context context)
    {
        return MediaServer.SEERR.connected(context);
    }

    private static ServerAnswer get(Context context, String path)
    {
        return ServerClient.get(context, MediaServer.SEERR, path);
    }

    /** One title with its seasons and requests; null when Seerr can't say. */
    public static SeerrTitle title(Context context, String kind, long id)
    {
        if (!connected(context) || id <= 0)
        {
            return null;
        }
        ServerAnswer answer = get(context, kind + "/" + id);
        return answer.good() ? SeerrTitle.of(kind, answer.object(), LocalDate.now()) : null;
    }

    /** Films and shows with those words in their name, as Seerr orders them. */
    public static List<SeerrTitle> search(Context context, String words)
    {
        return titles(get(context, "search?page=1&query=" + Uri.encode(words)), null);
    }

    public static List<SeerrTitle> trending(Context context)
    {
        return titles(get(context, "discover/trending?page=1"), null);
    }

    public static List<SeerrTitle> popular(Context context, String kind)
    {
        return titles(get(context, "discover/" + plural(kind) + "?page=1"), kind);
    }

    public static List<SeerrTitle> upcoming(Context context, String kind)
    {
        return titles(get(context, "discover/" + plural(kind) + "/upcoming?page=1"), kind);
    }

    /** The films of one story, oldest first. */
    public static List<SeerrTitle> collection(Context context, long id)
    {
        ServerAnswer answer = get(context, "collection/" + id);
        List<SeerrTitle> films = list(answer.object().optJSONArray("parts"), SeerrTitle.FILM);
        films.sort(java.util.Comparator.comparing(film -> film.date == null ? LocalDate.MAX : film.date));
        return films;
    }

    private static String plural(String kind)
    {
        return SeerrTitle.SHOW.equals(kind) ? "tv" : "movies";
    }

    private static List<SeerrTitle> titles(ServerAnswer answer, String kind)
    {
        return list(answer.object().optJSONArray("results"), kind);
    }

    /** {@code kind} null: each says for itself what it is. */
    static List<SeerrTitle> list(JSONArray found, String kind)
    {
        List<SeerrTitle> titles = new ArrayList<>();
        for (int i = 0; found != null && i < found.length(); i++)
        {
            JSONObject one = found.optJSONObject(i);
            SeerrTitle title =
                one == null ? null : SeerrTitle.of(kind == null ? one.optString("mediaType") : kind, one, LocalDate.now());
            if (title != null)
            {
                titles.add(title);
            }
        }
        return titles;
    }

    /** {@code seasons} for a show: those, or null for all of them; a film has none to choose. */
    public static Sent request(Context context, String kind, long id, Collection<Integer> seasons)
    {
        JSONObject body = new JSONObject();
        try
        {
            body.put("mediaType", kind).put("mediaId", id);
            if (SeerrTitle.SHOW.equals(kind))
            {
                body.put("seasons", seasons == null ? "all" : new JSONArray(seasons));
            }
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
        ServerAnswer answer = ServerClient.ask(context, MediaServer.SEERR, "POST", "request", body.toString());
        RequestedTitles.changed();
        if (answer.status == 409)
        {
            return new Sent(0, false, "It has been requested already");
        }
        if (!answer.good())
        {
            return new Sent(0, false, answer.problem);
        }
        int number = answer.object().optInt("id");
        return number > 0 ? new Sent(number, answer.object().optInt("status") == 1, null)
                          : new Sent(0, false, NOTHING_LEFT);
    }

    /**
     * The rest of a season that is partly there: Seerr first, and where it has nothing left to ask for, Sonarr itself.
     * Its number is 0 when Sonarr is looking: there is no request to take back.
     */
    public static Sent rest(Context context, SeerrTitle show, int season, Collection<Integer> episodes)
    {
        Sent sent = request(context, SeerrTitle.SHOW, show.id, java.util.Collections.singletonList(season));
        return NOTHING_LEFT.equals(sent.problem)
            ? new Sent(0, false, SonarrEpisodes.look(context, show, season, episodes)) : sent;
    }

    /** Takes requests back; null when they all went, else why one didn't. */
    public static String cancel(Context context, Collection<Integer> requests)
    {
        String problem = null;
        for (int request : requests)
        {
            ServerAnswer answer =
                ServerClient.ask(context, MediaServer.SEERR, "DELETE", "request/" + request, null);
            // Gone already is as good as cancelled.
            if (!answer.good() && answer.status != 404)
            {
                problem = answer.problem;
            }
        }
        RequestedTitles.changed();
        return problem;
    }
}
