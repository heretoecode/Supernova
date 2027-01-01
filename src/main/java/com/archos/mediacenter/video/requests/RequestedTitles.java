package com.archos.mediacenter.video.requests;

import android.content.Context;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * #364: everything asked for through Seerr, one entry a title (DISCOVER_REQUEST.md, `tv/09` and `tv/12`): what is on its
 * way, and what came in the last thirty days. Seerr's list names no titles, so each title is asked for once and kept.
 */
public final class RequestedTitles
{
    public static final int ARRIVED_DAYS = 30;
    private static final int MOST = 100;
    private static final AtomicInteger VERSION = new AtomicInteger();
    /** Names and pictures, which don't change; the state is always the one just read. */
    private static final LruCache<String, JSONObject> TITLES = new LruCache<>(200);

    /** One title asked for. */
    public static final class Asked
    {
        public final SeerrTitle title;
        /** The seasons asked for, lowest first; empty for a film. */
        public final List<Integer> seasons;
        public final List<Integer> requests;
        public final LocalDate when;
        public final LocalDate arrived;
        public final String by;

        Asked(SeerrTitle title, List<Integer> seasons, List<Integer> requests, LocalDate when, LocalDate arrived,
              String by)
        {
            this.title = title;
            this.seasons = seasons;
            this.requests = requests;
            this.when = when;
            this.arrived = arrived;
            this.by = by;
        }

        /** "Seasons 1–2 · requested 22 Dec by Alex", "Film · arrived 15 Dec". */
        public String line()
        {
            String what = (title.show() ? seasonsWords(seasons) : "Film") + " · ";
            String line;
            if (arrived != null)
            {
                line = "arrived " + day(arrived);
            }
            else
            {
                line = (when == null ? "requested" : "requested " + day(when)) + (by.isEmpty() ? "" : " by " + by);
            }
            return what + line;
        }
    }

    private RequestedTitles()
    {
    }

    /** Something was requested or cancelled from here: whoever shows requests asks again. */
    static void changed()
    {
        VERSION.incrementAndGet();
    }

    public static int version()
    {
        return VERSION.get();
    }

    private static String day(LocalDate date)
    {
        return date.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK));
    }

    /** "Season 2", "Seasons 1–3", "Seasons 1 and 4", "Seasons 1, 3 and 4". */
    public static String seasonsWords(List<Integer> seasons)
    {
        return seasons.isEmpty() ? "All seasons" : counted("Season", seasons);
    }

    /** "Episode 4", "Episodes 4–8", "Episodes 2, 5 and 6"; the numbers in order. */
    public static String counted(String one, List<Integer> numbers)
    {
        int count = numbers.size();
        if (count == 1)
        {
            return one + " " + numbers.get(0);
        }
        if (count > 2 && numbers.get(count - 1) - numbers.get(0) == count - 1)
        {
            return one + "s " + numbers.get(0) + "–" + numbers.get(count - 1);
        }
        StringBuilder words = new StringBuilder(one + "s ");
        for (int i = 0; i < count; i++)
        {
            words.append(i == 0 ? "" : i == count - 1 ? " and " : ", ").append(numbers.get(i));
        }
        return words.toString();
    }

    /** On their way first as Seerr lists them, then what came; null when Seerr doesn't answer. Off the main thread. */
    public static List<Asked> all(Context context)
    {
        ServerAnswer answer = ServerClient.get(context, MediaServer.SEERR,
                                               "request?take=" + MOST + "&skip=0&filter=all&sort=added");
        if (!answer.good())
        {
            return null;
        }
        JSONArray found = answer.object().optJSONArray("results");
        Map<String, List<JSONObject>> byTitle = new LinkedHashMap<>();
        for (int i = 0; found != null && i < found.length(); i++)
        {
            JSONObject request = found.optJSONObject(i);
            JSONObject media = request == null ? null : request.optJSONObject("media");
            int status = request == null ? 0 : request.optInt("status");
            // Declined, or failed: not on its way.
            if (media == null || media.optLong("tmdbId") <= 0 || status == 3 || status == 4 || request.optBoolean("is4k"))
            {
                continue;
            }
            String kind = request.optString("type", media.optString("mediaType"));
            byTitle.computeIfAbsent(kind + ":" + media.optLong("tmdbId"), none -> new ArrayList<>()).add(request);
        }
        List<Asked> coming = new ArrayList<>();
        List<Asked> arrived = new ArrayList<>();
        for (Map.Entry<String, List<JSONObject>> title : byTitle.entrySet())
        {
            Asked asked = asked(context, title.getKey(), title.getValue());
            if (asked != null)
            {
                (asked.arrived == null ? coming : arrived).add(asked);
            }
        }
        arrived.sort((a, b) -> b.arrived.compareTo(a.arrived));
        coming.addAll(arrived);
        return coming;
    }

    private static Asked asked(Context context, String key, List<JSONObject> requests)
    {
        JSONObject media = requests.get(0).optJSONObject("media");
        int status = media.optInt("status");
        boolean there = status == 5 || status == 4 && allDone(requests);
        LocalDate arrived = there ? date(media, "mediaAddedAt", "updatedAt") : null;
        if (there && (arrived == null || arrived.isBefore(LocalDate.now().minusDays(ARRIVED_DAYS))))
        {
            return null;
        }
        String kind = key.substring(0, key.indexOf(':'));
        JSONObject details = details(context, kind, media.optLong("tmdbId"));
        if (details == null)
        {
            return null;
        }
        TreeSet<Integer> seasons = new TreeSet<>();
        List<Integer> numbers = new ArrayList<>();
        for (JSONObject request : requests)
        {
            if (!there && request.optInt("status") == 5)
            {
                continue;
            }
            numbers.add(request.optInt("id"));
            JSONArray of = request.optJSONArray("seasons");
            for (int i = 0; of != null && i < of.length(); i++)
            {
                seasons.add(of.optJSONObject(i).optInt("seasonNumber"));
            }
        }
        JSONObject by = requests.get(0).optJSONObject("requestedBy");
        try
        {
            // The list's own word on where it stands, with the requests it stands for.
            JSONObject now = new JSONObject(media.toString()).put("requests", new JSONArray(requests));
            SeerrTitle title = SeerrTitle.of(kind, new JSONObject(details.toString()).put("mediaInfo", now),
                                             LocalDate.now());
            return title == null ? null : new Asked(title, new ArrayList<>(seasons), numbers,
                                                    date(requests.get(0), "createdAt"), arrived,
                                                    by == null ? "" : SeerrUser.name(by));
        }
        catch (org.json.JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }

    private static boolean allDone(List<JSONObject> requests)
    {
        return requests.stream().allMatch(request -> request.optInt("status") == 5);
    }

    private static JSONObject details(Context context, String kind, long id)
    {
        String key = kind + ":" + id;
        JSONObject kept = TITLES.get(key);
        if (kept != null)
        {
            return kept;
        }
        ServerAnswer answer = ServerClient.get(context, MediaServer.SEERR, kind + "/" + id);
        if (!answer.good())
        {
            return null;
        }
        JSONObject details = answer.object();
        TITLES.put(key, details);
        return details;
    }

    /** The day here of the first of those moments it knows. */
    private static LocalDate date(JSONObject from, String... keys)
    {
        for (String key : keys)
        {
            try
            {
                String moment = SeerrTitle.text(from, key);
                if (!moment.isEmpty())
                {
                    return Instant.parse(moment).atZone(ZoneId.systemDefault()).toLocalDate();
                }
            }
            catch (DateTimeParseException odd)
            {
                // The next one may be written better.
            }
        }
        return null;
    }
}
