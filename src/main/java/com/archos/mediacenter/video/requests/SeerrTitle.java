package com.archos.mediacenter.video.requests;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** #364: a film or show as Seerr tells of it: what it is, and where it stands. */
public final class SeerrTitle
{
    public static final String FILM = "movie";
    public static final String SHOW = "tv";

    /** {@link #FILM} or {@link #SHOW}. */
    public final String kind;
    public final long id;
    public final String name;
    public final LocalDate date;
    public final String backdrop;
    public final String poster;
    public final TitleState state;
    /** TMDB's rating out of ten, 0 for none yet; and its first genre, in small letters. */
    public final double rating;
    public final String genre;
    /** Of a show, without its specials; empty for a film, and in lists, which don't tell them. */
    public final List<Season> seasons = new ArrayList<>();
    /** What was asked for and hasn't come, newest first. */
    public final List<Integer> requests = new ArrayList<>();
    /** The same by season, for a show. */
    private final Map<Integer, List<Integer>> bySeason = new HashMap<>();
    /** TheTVDB's number of a show, by which Sonarr knows it; 0 when Seerr doesn't say. */
    public final long tvdb;
    /** What is being fetched now, by season; 0 where Seerr doesn't say which. */
    public final List<Integer> arriving = new ArrayList<>();

    /** One season of a show outside the library, or partly in it. */
    public static final class Season
    {
        public final int number;
        public final int episodes;
        public final LocalDate aired;
        /** 0 or 1 nobody asked, 2 waiting for approval, 3 asked for, 4 partly there, 5 there. */
        final int status;

        Season(int number, int episodes, LocalDate aired, int status)
        {
            this.number = number;
            this.episodes = episodes;
            this.aired = aired;
            this.status = status;
        }

        /** Nothing of it is on its way or there. */
        public boolean free()
        {
            return status < 2 || status > 5;
        }

        public boolean out(LocalDate today)
        {
            return aired != null && !aired.isAfter(today);
        }

        /** All of it is there, as far as Seerr knows. */
        public boolean there()
        {
            return status == 5;
        }

        /** "Requested" or "Waiting for approval"; empty for one that isn't on its way. */
        public String asked()
        {
            return status == 2 || status == 3 ? words() : "";
        }

        /** "Requested", "Waiting for approval", "Arrived", "Partly there"; empty when nobody asked. */
        public String words()
        {
            return free() ? "" : status == 2 ? "Waiting for approval" : status == 3 ? "Requested"
                : status == 4 ? "Partly there" : "Arrived";
        }
    }

    private SeerrTitle(String kind, JSONObject from, LocalDate today)
    {
        this.kind = kind;
        id = from.optLong("id");
        name = text(from, kind.equals(SHOW) ? "name" : "title");
        String released = text(from, kind.equals(SHOW) ? "firstAirDate" : "releaseDate");
        date = TitleState.date(released);
        backdrop = picture(from, "backdropPath");
        poster = picture(from, "posterPath");
        rating = from.optInt("voteCount", 1) > 0 ? from.optDouble("voteAverage", 0) : 0;
        genre = GenreNames.first(from.optJSONArray("genreIds"));
        JSONObject media = from.optJSONObject("mediaInfo");
        state = TitleState.of(media, released, today);
        JSONObject others = from.optJSONObject("externalIds");
        long known = others == null ? 0 : others.optLong("tvdbId");
        tvdb = known > 0 || media == null ? known : media.optLong("tvdbId");
        readSeasons(from.optJSONArray("seasons"), media);
        JSONArray asked = media == null ? null : media.optJSONArray("requests");
        for (int i = 0; asked != null && i < asked.length(); i++)
        {
            JSONObject request = asked.optJSONObject(i);
            int status = request == null ? 0 : request.optInt("status");
            if ((status == 1 || status == 2) && request.optInt("id") > 0 && !request.optBoolean("is4k"))
            {
                requests.add(request.optInt("id"));
                JSONArray of = request.optJSONArray("seasons");
                for (int s = 0; of != null && s < of.length(); s++)
                {
                    int season = of.optJSONObject(s) == null ? 0 : of.optJSONObject(s).optInt("seasonNumber");
                    bySeason.computeIfAbsent(season, none -> new ArrayList<>()).add(request.optInt("id"));
                }
            }
        }
        requests.sort(java.util.Comparator.reverseOrder());
        JSONArray coming = media == null ? null : media.optJSONArray("downloadStatus");
        for (int i = 0; coming != null && i < coming.length(); i++)
        {
            JSONObject episode = coming.optJSONObject(i) == null ? null : coming.optJSONObject(i).optJSONObject("episode");
            int season = episode == null ? 0 : episode.optInt("seasonNumber");
            if (!arriving.contains(season))
            {
                arriving.add(season);
            }
        }
    }

    /** Null when that is no film or show (Seerr's search finds people too). */
    static SeerrTitle of(String kind, JSONObject from, LocalDate today)
    {
        if (from == null || !FILM.equals(kind) && !SHOW.equals(kind) || from.optLong("id") <= 0)
        {
            return null;
        }
        SeerrTitle title = new SeerrTitle(kind, from, today);
        return title.name.isEmpty() ? null : title;
    }

    private void readSeasons(JSONArray all, JSONObject media)
    {
        JSONArray known = media == null ? null : media.optJSONArray("seasons");
        for (int i = 0; all != null && i < all.length(); i++)
        {
            JSONObject season = all.optJSONObject(i);
            int number = season == null ? 0 : season.optInt("seasonNumber");
            if (number > 0)
            {
                seasons.add(new Season(number, season.optInt("episodeCount"), TitleState.date(text(season, "airDate")),
                                       Math.max(status(known, number), asked(media, number))));
            }
        }
    }

    private static int status(JSONArray seasons, int number)
    {
        for (int i = 0; seasons != null && i < seasons.length(); i++)
        {
            JSONObject season = seasons.optJSONObject(i);
            if (season != null && season.optInt("seasonNumber") == number)
            {
                int status = season.optInt("status");
                return status > 5 ? 0 : status;
            }
        }
        return 0;
    }

    /** A season asked for a moment ago stands in its request before Seerr gives it a state of its own. */
    private static int asked(JSONObject media, int number)
    {
        JSONArray requests = media == null ? null : media.optJSONArray("requests");
        for (int i = 0; requests != null && i < requests.length(); i++)
        {
            JSONObject request = requests.optJSONObject(i);
            int status = request == null ? 0 : request.optInt("status");
            JSONArray of = request == null ? null : request.optJSONArray("seasons");
            for (int s = 0; (status == 1 || status == 2) && of != null && s < of.length(); s++)
            {
                if (of.optJSONObject(s) != null && of.optJSONObject(s).optInt("seasonNumber") == number)
                {
                    return status == 1 ? 2 : 3;
                }
            }
        }
        return 0;
    }

    static String text(JSONObject from, String key)
    {
        return from.isNull(key) ? "" : from.optString(key).trim();
    }

    /** "/abc.jpg" on TMDB's picture server, or nothing. */
    static String picture(JSONObject from, String key)
    {
        String path = text(from, key);
        return path.matches("/[A-Za-z0-9._-]+") ? path : "";
    }

    public boolean show()
    {
        return kind.equals(SHOW);
    }

    public int year()
    {
        return date == null ? 0 : date.getYear();
    }

    /** "movie:603": the same title wherever it stands. */
    public String key()
    {
        return kind + ":" + id;
    }

    /** The picture for a card, or the poster when there is no other. */
    public String artwork(int width)
    {
        String path = backdrop.isEmpty() ? poster : backdrop;
        return path.isEmpty() ? "" : "https://image.tmdb.org/t/p/w" + width + path;
    }

    /** The requests this season came with; cancelling one takes back every season in it. */
    public List<Integer> requestsOf(int season)
    {
        return bySeason.getOrDefault(season, new ArrayList<>());
    }

    public Season season(int number)
    {
        for (Season season : seasons)
        {
            if (season.number == number)
            {
                return season;
            }
        }
        return null;
    }
}
