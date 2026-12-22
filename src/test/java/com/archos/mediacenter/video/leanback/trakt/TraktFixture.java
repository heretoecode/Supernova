package com.archos.mediacenter.video.leanback.trakt;

import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.streaming.StreamingAnswers;
import com.archos.mediacenter.video.streaming.StreamingRepository;

import com.uwetrottmann.trakt5.entities.ListIds;
import com.uwetrottmann.trakt5.entities.TraktList;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Trakt and Where to watch, made up: lists by name, what is on them, and which service has which title. Nothing here
 * asks the network.
 */
public final class TraktFixture
{
    public static final int NETFLIX = 8;
    public static final int PRIME = 9;
    public static final int DISNEY = 337;

    /** What was asked of Trakt, in order. */
    public static final List<String> ASKED = new CopyOnWriteArrayList<>();
    private static final Map<String, String> ANSWERS = new ConcurrentHashMap<>();

    private static TraktLists.Yours real = TraktLists.signedIn;

    private TraktFixture()
    {
    }

    /** Three services chosen in the United Kingdom, Netflix first. */
    public static void yourServices(Context context)
    {
        Set<String> chosen = new HashSet<>();
        Collections.addAll(chosen, "" + NETFLIX, "" + PRIME, "" + DISNEY);
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putBoolean(StreamingRepository.ENABLED, true)
            .putString(StreamingRepository.COUNTRY, "GB")
            .putStringSet(StreamingRepository.PROVIDERS + "GB", chosen)
            .putString(StreamingRepository.PREFERRED + "GB", "" + NETFLIX)
            .commit();
    }

    public static void answering()
    {
        ASKED.clear();
        ANSWERS.clear();
        TraktLists.source = (context, path) -> {
            ASKED.add(path);
            String answer = ANSWERS.get(path);
            if (answer == null)
            {
                throw new IOException("Trakt answered 404");
            }
            return answer;
        };
    }

    public static void answer(String path, String words)
    {
        ANSWERS.put(path, words);
    }

    public static void forget()
    {
        TraktLists.source = StreamingRepository::traktText;
        TraktLists.signedIn = real;
        ANSWERS.clear();
    }

    /** Your own lists, once you are signed in; null when Trakt can't be reached. */
    public static void yours(Map<Long, String> names)
    {
        TraktLists.signedIn = (context, list) -> {
            if (names == null)
            {
                return Trakt.Result.getErrorNetwork();
            }
            List<TraktList> lists = new ArrayList<>();
            names.forEach((id, name) -> {
                TraktList one = new TraktList();
                one.ids = new ListIds();
                one.ids.trakt = id;
                one.name = name;
                one.item_count = 12;
                lists.add(one);
            });
            return new Trakt.Result(Trakt.Status.SUCCESS, lists, Trakt.Result.ObjectType.LIST);
        };
    }

    /** One list as Trakt writes it. */
    public static JSONObject list(long id, String name, String by, int titles) throws JSONException
    {
        return new JSONObject()
                   .put("name", name)
                   .put("item_count", titles)
                   .put("user", new JSONObject().put("username", by))
                   .put("ids", new JSONObject().put("trakt", id));
    }

    public static String lists(JSONObject... lists) throws JSONException
    {
        JSONArray rows = new JSONArray();
        for (JSONObject one : lists)
        {
            rows.put(new JSONObject().put("like_count", 5).put("list", one));
        }
        return rows.toString();
    }

    public static JSONObject film(long tmdb, String name, int year) throws JSONException
    {
        return entry("movie", tmdb, name, year);
    }

    public static JSONObject show(long tmdb, String name, int year) throws JSONException
    {
        return entry("show", tmdb, name, year);
    }

    private static JSONObject entry(String kind, long tmdb, String name, int year) throws JSONException
    {
        return new JSONObject()
                   .put("type", kind)
                   .put(kind, new JSONObject()
                                  .put("title", name)
                                  .put("year", year)
                                  .put("ids", new JSONObject().put("trakt", tmdb + 7).put("tmdb", tmdb)));
    }

    /** Says a title is on these services (none: nowhere), as if TMDB had been asked a moment ago. */
    public static void on(Context context, String kind, long tmdb, int... services) throws JSONException
    {
        JSONArray offers = new JSONArray();
        Set<String> ids = new HashSet<>();
        for (int service : services)
        {
            offers.put(new JSONObject().put("provider_id", service).put("provider_name", name(service)));
            ids.add("" + service);
        }
        String snapshot = new JSONObject()
                              .put("results", new JSONObject().put("GB", new JSONObject().put("flatrate", offers)))
                              .toString();
        StreamingAnswers.putAnswer(context, kind + ":" + tmdb + ":GB:-1", ids, snapshot, System.currentTimeMillis());
    }

    private static String name(int service)
    {
        return service == NETFLIX ? "Netflix" : service == PRIME ? "Prime Video" : "Disney Plus";
    }

    /** The window's and Home's list: 48 films and shows, 21 of them on your services. */
    public static void christmasClassics(Context context, long id) throws JSONException
    {
        JSONArray rows = new JSONArray();
        String[] names = {"The Snow Globe Heist", "Harbour Lights", "A Lantern for Odell", "The Last Post Before Christmas",
                          "Nine Ladies Dancing", "The Tinsel Conspiracy"};
        for (int i = 0; i < 48; i++)
        {
            String name = i < names.length ? names[i] : "Winter Tale " + (i + 1);
            boolean tv = i % 5 == 4;
            rows.put(tv ? show(9000 + i, name, 1990 + i % 30) : film(9000 + i, name, 1990 + i % 30));
            if (i < 9)
            {
                on(context, tv ? "tv" : "movie", 9000 + i, NETFLIX, PRIME);
            }
            else if (i < 16)
            {
                on(context, tv ? "tv" : "movie", 9000 + i, PRIME);
            }
            else if (i < 21)
            {
                on(context, tv ? "tv" : "movie", 9000 + i, DISNEY);
            }
            else
            {
                on(context, tv ? "tv" : "movie", 9000 + i);
            }
        }
        answer("lists/" + id + "/items/movie,show?page=1&limit=100", rows.toString());
    }

    /** The lists of the mock-up {@code tv-v4/01}–{@code 04}. */
    public static void lists(Context context) throws JSONException
    {
        answer("lists/trending?page=1&limit=20",
               lists(list(101, "Christmas Classics", "holly_j", 48), list(102, "Cosy Winter Films", "snowday", 36),
                     list(103, "Best of 2026 So Far", "filmdiary", 60)));
        answer("lists/popular?page=1&limit=20",
               lists(list(201, "Films to Watch Before You Die", "cinephile_88", 1001),
                     list(202, "Best Sitcoms Ever", "laughtrack", 75), list(103, "Best of 2026 So Far", "filmdiary", 60),
                     list(203, "Classic Film Noir", "darkcity", 90)));
        christmasClassics(context, 101);
    }

    /** What a row on Home holds, as its last check left it. */
    public static void kept(Context context, String row, TraktLists.Named list, int most) throws Exception
    {
        TraktRows.Found found = TraktRows.look(context, TraktLists.contents(context, list), Collections.emptySet(),
                                               List.of(), (at, of) -> {
                                               }, () -> false);
        List<TraktRows.Stream> shown = new ArrayList<>(found.streams().subList(0, Math.min(most, found.streams().size())));
        TraktRows.keep(context, row, TraktRows.asked(context, list.id(), most), found, shown,
                       System.currentTimeMillis());
    }
}
