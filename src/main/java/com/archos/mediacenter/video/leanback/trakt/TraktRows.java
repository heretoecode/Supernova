package com.archos.mediacenter.video.leanback.trakt;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.streaming.StreamingLinks;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * What a Trakt list row holds (page sheet TRAKT_ROW.md): of a list's titles, the ones on your services and not in your
 * library, each with the service that has it (the top one of Your services when several do). Looked up when the row is
 * added and then once a day; what was found is kept, so Home shows the row at once and without a network.
 */
public final class TraktRows
{
    static final String STORE = "supernova_trakt_rows";
    /** Checked every day. */
    static final long DAY_MS = TimeUnit.DAYS.toMillis(1);
    /** A check that failed is tried again after an hour, not on every visit to Home. */
    static final long AGAIN_MS = TimeUnit.HOURS.toMillis(1);
    /** So many titles in a row without an answer: the connection has gone, and the rest aren't waited for one by one. */
    static final int GIVE_UP = 5;

    /** One title to stream. {@code kind} is "movie" or "tv"; {@code picture} is TMDB's backdrop path, or empty. */
    public record Stream(String kind, long tmdb, String name, int year, int service, String serviceName,
                         String logo, String picture)
    {
        public String key()
        {
            return "stream:" + kind + ":" + tmdb;
        }

        public String line()
        {
            return "tv".equals(kind) ? "TV show" : "Movie";
        }

        public String title()
        {
            return year > 0 ? name + " · " + year : name;
        }
    }

    /** What one list holds for you: how many of its titles were looked at, and the ones found, in the list's order. */
    public record Found(int looked, int all, List<Stream> streams)
    {
        /** "Netflix 9 · Prime Video 7 · Disney+ 5", the most first. */
        public String split()
        {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Stream stream : streams)
            {
                counts.merge(StreamingLinks.shown(stream.serviceName()), 1, Integer::sum);
            }
            List<Map.Entry<String, Integer>> order = new ArrayList<>(counts.entrySet());
            order.sort((a, b) -> b.getValue() - a.getValue());
            StringBuilder line = new StringBuilder();
            for (Map.Entry<String, Integer> each : order)
            {
                line.append(line.length() == 0 ? "" : " · ").append(each.getKey()).append(' ').append(each.getValue());
            }
            return line.toString();
        }

        /** "21 of 48", or "64 of the first 300" for a list longer than is looked through. */
        public String count()
        {
            return streams.size() + (all > looked ? " of the first " : " of ") + looked;
        }
    }

    /** Says how far a check has got: titles looked at, of how many. */
    public interface Progress
    {
        void at(int looked, int of);
    }

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaTraktRows");
        thread.setDaemon(true);
        return thread;
    });
    private static final Set<String> CHECKING = new HashSet<>();

    private TraktRows()
    {
    }

    /**
     * Looks a list's titles up on your services. {@code owned} holds "movie:603" and "tv:1399" for what is in the
     * library. A title that can't be looked up just now stays as it was in {@code before} (what the row holds now);
     * so do the rest once the connection has gone. When none of them can be, the check fails. Null when stopped.
     */
    public static Found look(Context context, TraktLists.Contents list, Set<String> owned, List<Stream> before,
                      Progress progress, BooleanSupplier stopped) throws Exception
    {
        String country = StreamingRepository.country(context);
        Set<String> services = StreamingRepository.selected(context);
        String first = StreamingRepository.preferred(context);
        List<Stream> found = new ArrayList<>();
        int looked = 0;
        int answered = 0;
        int unanswered = 0;
        Exception last = null;
        for (TraktLists.Title title : list.titles())
        {
            if (stopped.getAsBoolean())
            {
                return null;
            }
            progress.at(looked++, list.titles().size());
            if (owned.contains(title.kind() + ":" + title.tmdb()))
            {
                continue;
            }
            if (unanswered >= GIVE_UP)
            {
                asItWas(title, before, found);
                continue;
            }
            try
            {
                List<StreamingRepository.Offer> offers = StreamingRepository.filter(
                    StreamingRepository.load(context, title.kind(), title.tmdb(), country), services, first);
                answered++;
                unanswered = 0;
                if (!offers.isEmpty())
                {
                    StreamingRepository.Provider service = offers.get(0).provider;
                    found.add(new Stream(title.kind(), title.tmdb(), title.name(), title.year(), service.id,
                                         service.name, service.logo == null ? "" : service.logo, ""));
                }
            }
            catch (Exception notNow)
            {
                unanswered++;
                last = notNow;
                asItWas(title, before, found);
            }
        }
        if (last != null && answered == 0)
        {
            throw last;
        }
        return new Found(looked, list.all(), found);
    }

    private static void asItWas(TraktLists.Title title, List<Stream> before, List<Stream> found)
    {
        for (Stream each : before)
        {
            if (each.tmdb() == title.tmdb() && each.kind().equals(title.kind()))
            {
                found.add(each);
            }
        }
    }

    /** The first {@code most} titles, each with its picture. A title without one keeps its name on a plain card. */
    static List<Stream> pictured(Context context, List<Stream> streams, int most, BooleanSupplier stopped)
    {
        List<Stream> shown = new ArrayList<>();
        int unanswered = 0;
        for (Stream stream : streams.subList(0, Math.min(most, streams.size())))
        {
            if (stopped.getAsBoolean())
            {
                return null;
            }
            String picture = "";
            try
            {
                if (unanswered < GIVE_UP)
                {
                    picture = StreamingRepository.metadata(context, stream.kind(), stream.tmdb(), "")
                                  .optString("backdrop_path");
                    unanswered = 0;
                }
            }
            catch (Exception notNow)
            {
                // The next day's check asks again.
                unanswered++;
            }
            shown.add(new Stream(stream.kind(), stream.tmdb(), stream.name(), stream.year(), stream.service(),
                                 stream.serviceName(), stream.logo(),
                                 picture.matches("/[A-Za-z0-9._-]+") ? picture : ""));
        }
        return shown;
    }

    /** What the row held at its last check; null before the first one. */
    public static Found kept(Context context, String row)
    {
        String saved = store(context).getString(row, null);
        if (saved == null)
        {
            return null;
        }
        try
        {
            JSONObject value = new JSONObject(saved);
            List<Stream> streams = new ArrayList<>();
            JSONArray rows = value.getJSONArray("streams");
            for (int i = 0; i < rows.length(); i++)
            {
                JSONObject each = rows.getJSONObject(i);
                streams.add(new Stream(each.getString("kind"), each.getLong("tmdb"), each.getString("name"),
                                       each.optInt("year"), each.getInt("service"), each.getString("serviceName"),
                                       each.optString("logo"), each.optString("picture")));
            }
            return new Found(value.getInt("looked"), value.getInt("all"), streams);
        }
        catch (JSONException damaged)
        {
            return null;
        }
    }

    /** Keeps what a check found: {@code found} counts every title, {@code shown} are the row's cards. */
    static void keep(Context context, String row, String asked, Found found, List<Stream> shown, long now)
        throws JSONException
    {
        JSONArray rows = new JSONArray();
        for (Stream each : shown)
        {
            rows.put(new JSONObject()
                         .put("kind", each.kind())
                         .put("tmdb", each.tmdb())
                         .put("name", each.name())
                         .put("year", each.year())
                         .put("service", each.service())
                         .put("serviceName", each.serviceName())
                         .put("logo", each.logo())
                         .put("picture", each.picture()));
        }
        JSONObject value = new JSONObject()
                               .put("at", now)
                               .put("asked", asked)
                               .put("looked", found.looked())
                               .put("all", found.all())
                               .put("found", found.streams().size())
                               .put("streams", rows);
        store(context).edit().putString(row, value.toString()).remove("tried:" + row).apply();
    }

    /** How many of the list's titles are on your services; the row's cards may be fewer (Maximum items). */
    public static int onYourServices(Context context, String row)
    {
        try
        {
            return new JSONObject(store(context).getString(row, "{}")).optInt("found");
        }
        catch (JSONException damaged)
        {
            return 0;
        }
    }

    /** Forgets what rows no longer on Home held. */
    public static void forgetAllBut(Context context, Collection<String> rows)
    {
        SharedPreferences store = store(context);
        SharedPreferences.Editor change = store.edit();
        for (String key : store.getAll().keySet())
        {
            if (!rows.contains(key.startsWith("tried:") ? key.substring(6) : key))
            {
                change.remove(key);
            }
        }
        change.apply();
    }

    /** What a check depends on besides the list's own titles: your country, your services and the row's length. */
    static String asked(Context context, long list, int most)
    {
        return StreamingRepository.country(context) + "|" + new TreeSet<>(StreamingRepository.selected(context)) + "|"
            + StreamingRepository.preferred(context) + "|" + list + "|" + most;
    }

    /**
     * True when the row's day is over, it has never been checked, or your services have changed since (and it wasn't
     * tried within the hour).
     */
    static boolean due(Context context, String row, String asked, long now)
    {
        SharedPreferences store = store(context);
        long tried = store.getLong("tried:" + row, 0);
        if (tried > 0 && now >= tried && now - tried < AGAIN_MS)
        {
            return false;
        }
        try
        {
            JSONObject kept = new JSONObject(store.getString(row, "{}"));
            long at = kept.optLong("at");
            return at <= 0 || now < at || now - at >= DAY_MS || !asked.equals(kept.optString("asked"));
        }
        catch (JSONException damaged)
        {
            return true;
        }
    }

    /**
     * Checks a row when it is due, on a worker; {@code changed} runs on the main thread when its titles are new. The
     * row keeps what it had when the check fails.
     */
    public static void check(Context given, String row, long list, boolean yours, int most, Set<String> owned,
                             Runnable changed)
    {
        Context context = given.getApplicationContext();
        String asked = asked(context, list, most);
        if (!StreamingRepository.enabled(context) || !due(context, row, asked, System.currentTimeMillis()))
        {
            return;
        }
        synchronized (CHECKING)
        {
            if (!CHECKING.add(row))
            {
                return;
            }
        }
        Handler main = new Handler(Looper.getMainLooper());
        WORKER.execute(() -> {
            try
            {
                String before = store(context).getString(row, "");
                Found earlier = kept(context, row);
                Found found = look(context, TraktLists.contents(context, list, yours, 0), owned,
                                   earlier == null ? List.of() : earlier.streams(), (at, of) -> {
                                   }, () -> false);
                keep(context, row, asked, found, pictured(context, found.streams(), most, () -> false),
                     System.currentTimeMillis());
                Diagnostics.event("trakt_row_checked", "looked", found.looked(), "found", found.streams().size());
                if (!streams(before).equals(streams(store(context).getString(row, ""))))
                {
                    main.post(changed);
                }
            }
            catch (Exception failed)
            {
                store(context).edit().putLong("tried:" + row, System.currentTimeMillis()).apply();
                Diagnostics.event("trakt_row_failed", "reason", failed.getClass().getSimpleName());
            }
            finally
            {
                synchronized (CHECKING)
                {
                    CHECKING.remove(row);
                }
            }
        });
    }

    /**
     * A row just added (or changed) from the window, whose list has been looked through already: its titles are kept
     * at once, so Home shows it straight away, and their pictures follow.
     */
    public static void begin(Context given, String row, long list, int most, Found found, Runnable changed)
    {
        Context context = given.getApplicationContext();
        String asked = asked(context, list, most);
        List<Stream> first = found.streams().subList(0, Math.min(most, found.streams().size()));
        try
        {
            keep(context, row, asked, found, first, System.currentTimeMillis());
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
        Handler main = new Handler(Looper.getMainLooper());
        WORKER.execute(() -> {
            try
            {
                keep(context, row, asked, found, pictured(context, first, most, () -> false),
                     System.currentTimeMillis());
                main.post(changed);
            }
            catch (JSONException impossible)
            {
                throw new IllegalStateException(impossible);
            }
        });
    }

    /** The titles in what is kept, without the time it was found. */
    private static String streams(String kept)
    {
        int from = kept.indexOf("\"looked\"");
        return from < 0 ? "" : kept.substring(from);
    }

    /** Worker only: what the rows hold is in memory before Home asks for it. */
    public static void prepare(Context context)
    {
        store(context).contains("");
    }

    static SharedPreferences store(Context context)
    {
        return context.getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }
}
