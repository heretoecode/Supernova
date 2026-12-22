package com.archos.mediacenter.video.leanback.trakt;

import android.content.Context;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.uwetrottmann.trakt5.entities.TraktList;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Trakt's public lists (page sheet TRAKT_ROW.md): the trending and popular ones, a search, one named by a pasted link,
 * and your own once you are signed in; and the films and shows on a list. Reading only: nothing about you or your
 * library is sent. Every call waits for the network, so all of them belong on a worker.
 */
public final class TraktLists
{
    /** How many lists each group asks for. */
    static final int GROUP = 20;
    static final int PAGE = 100;
    /** The longest list read: a longer one is read up to here, and the window says "of the first 300". */
    static final int MOST_TITLES = 300;
    private static final Pattern LINK = Pattern.compile(
        "(?:https?://)?(?:www\\.|app\\.)?trakt\\.tv/(?:users/([A-Za-z0-9_.-]{1,60})/lists/([A-Za-z0-9_-]{1,120})"
        + "|lists/(?:official/)?([A-Za-z0-9_-]{1,120}))(?:[/?#].*)?", Pattern.CASE_INSENSITIVE);

    /** One list: its number on Trakt, its name, who made it, how many titles, and whether it is one of yours. */
    public record Named(long id, String name, String by, int titles, boolean yours)
    {
        /** "by holly_j · 48 titles". */
        public String line()
        {
            String count = String.format(java.util.Locale.UK, "%,d title%s", titles, titles == 1 ? "" : "s");
            return by.isEmpty() ? count : "by " + by + " · " + count;
        }
    }

    /** One film or show on a list. {@code kind} is TMDB's word: "movie" or "tv". */
    public record Title(String kind, long tmdb, String name, int year)
    {
    }

    /** What is on a list: the titles that can be looked up, and how many the list has. */
    public record Contents(List<Title> titles, int all)
    {
    }

    /** Where answers come from: Trakt; a test puts its own in its place. */
    interface Source
    {
        String read(Context context, String path) throws Exception;
    }

    /** Your own lists ({@code list} 0), or what is on one of them; a test puts its own in its place. */
    interface Yours
    {
        Trakt.Result read(Context context, long list);
    }

    static volatile Source source = StreamingRepository::traktText;
    static volatile Yours signedIn = TraktLists::askAsYou;

    private TraktLists()
    {
    }

    public static List<Named> trending(Context context) throws Exception
    {
        return named(ask(context, "lists/trending?page=1&limit=" + GROUP));
    }

    public static List<Named> popular(Context context) throws Exception
    {
        return named(ask(context, "lists/popular?page=1&limit=" + GROUP));
    }

    /** Lists whose name has the words, or the one list a Trakt address names. */
    public static List<Named> search(Context context, String typed) throws Exception
    {
        String path = linked(typed);
        if (path != null)
        {
            Named one = named(new JSONObject(source.read(context, path)));
            return one == null ? List.of() : List.of(one);
        }
        String words = URLEncoder.encode(typed.trim(), "UTF-8");
        return named(ask(context, "search/list?query=" + words + "&page=1&limit=" + GROUP));
    }

    private static Trakt.Result askAsYou(Context context, long list)
    {
        Trakt trakt = new Trakt(context);
        return list == 0 ? trakt.getLists(0) : trakt.getListContent(0, list);
    }

    /** Your own lists, with the sign-in Settings › Services › Trakt keeps. */
    public static List<Named> yours(Context context) throws IOException
    {
        Trakt.Result answer = signedIn.read(context, 0);
        if (answer == null || answer.status != Trakt.Status.SUCCESS || !(answer.obj instanceof List))
        {
            throw new IOException("Your lists couldn't be read");
        }
        List<Named> found = new ArrayList<>();
        for (Object each : (List<?>) answer.obj)
        {
            TraktList list = (TraktList) each;
            if (list.ids != null && list.ids.trakt != null && list.name != null)
            {
                found.add(new Named(list.ids.trakt, list.name, "you", list.item_count == null ? 0 : list.item_count,
                                    true));
            }
        }
        return found;
    }

    public static Contents contents(Context context, Named list) throws Exception
    {
        return contents(context, list.id(), list.yours(), list.titles());
    }

    /** The films and shows on a list, in its order, each once; seasons, episodes and people are passed over. */
    static Contents contents(Context context, long id, boolean yours, int all) throws Exception
    {
        List<Title> titles = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        if (yours)
        {
            yours(context, id, titles, seen);
            return new Contents(titles, titles.size());
        }
        for (int page = 1; page <= MOST_TITLES / PAGE; page++)
        {
            JSONArray rows = ask(context, "lists/" + id + "/items/movie,show?page=" + page + "&limit=" + PAGE);
            for (int i = 0; i < rows.length(); i++)
            {
                add(title(rows.optJSONObject(i)), titles, seen);
            }
            if (rows.length() < PAGE)
            {
                return new Contents(titles, titles.size());
            }
        }
        return new Contents(titles, Math.max(all, titles.size()));
    }

    private static void yours(Context context, long id, List<Title> titles, Set<String> seen) throws IOException
    {
        Trakt.Result answer = signedIn.read(context, id);
        if (answer == null || answer.status != Trakt.Status.SUCCESS || !(answer.obj instanceof List))
        {
            throw new IOException("Your list couldn't be read");
        }
        for (Object each : (List<?>) answer.obj)
        {
            com.uwetrottmann.trakt5.entities.ListEntry entry = (com.uwetrottmann.trakt5.entities.ListEntry) each;
            if (entry.movie != null && entry.movie.ids != null && entry.movie.ids.tmdb != null)
            {
                add(new Title("movie", entry.movie.ids.tmdb, entry.movie.title,
                              entry.movie.year == null ? 0 : entry.movie.year), titles, seen);
            }
            else if (entry.show != null && entry.show.ids != null && entry.show.ids.tmdb != null)
            {
                add(new Title("tv", entry.show.ids.tmdb, entry.show.title,
                              entry.show.year == null ? 0 : entry.show.year), titles, seen);
            }
        }
    }

    private static void add(Title title, List<Title> titles, Set<String> seen)
    {
        if (title != null && titles.size() < MOST_TITLES && seen.add(title.kind() + ":" + title.tmdb()))
        {
            titles.add(title);
        }
    }

    /** One row of a list's titles; null for a season, an episode, a person or a title TMDB doesn't know. Pure. */
    static Title title(JSONObject row)
    {
        JSONObject movie = row == null ? null : row.optJSONObject("movie");
        JSONObject show = row == null ? null : row.optJSONObject("show");
        boolean episode = row != null && (row.has("episode") || row.opt("season") instanceof JSONObject);
        JSONObject value = movie != null ? movie : show;
        JSONObject ids = value == null ? null : value.optJSONObject("ids");
        long tmdb = ids == null ? 0 : ids.optLong("tmdb");
        if (tmdb <= 0 || episode || value.optString("title").isEmpty())
        {
            return null;
        }
        return new Title(movie != null ? "movie" : "tv", tmdb, value.optString("title"), value.optInt("year"));
    }

    /** The path that asks for the list a Trakt address names, or null when the words are not such an address. Pure. */
    static String linked(String typed)
    {
        Matcher link = LINK.matcher(typed == null ? "" : typed.trim());
        if (!link.matches())
        {
            return null;
        }
        return link.group(3) != null ? "lists/" + link.group(3)
                                     : "users/" + link.group(1) + "/lists/" + link.group(2);
    }

    /** The lists in an answer: each row holds one under "list", as trending, popular and search all answer. Pure. */
    static List<Named> named(JSONArray rows)
    {
        List<Named> found = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (int i = 0; i < rows.length(); i++)
        {
            JSONObject row = rows.optJSONObject(i);
            Named list = row == null ? null : named(row.has("list") ? row.optJSONObject("list") : row);
            if (list != null && seen.add(list.id()))
            {
                found.add(list);
            }
        }
        return found;
    }

    private static Named named(JSONObject list)
    {
        JSONObject ids = list == null ? null : list.optJSONObject("ids");
        long id = ids == null ? 0 : ids.optLong("trakt");
        String name = list == null ? "" : list.optString("name").trim();
        if (id <= 0 || name.isEmpty())
        {
            return null;
        }
        JSONObject user = list.optJSONObject("user");
        return new Named(id, name, user == null ? "" : user.optString("username"), list.optInt("item_count"), false);
    }

    private static JSONArray ask(Context context, String path) throws Exception
    {
        return new JSONArray(source.read(context, path));
    }
}
