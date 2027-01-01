package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.view.View;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import java.util.ArrayList;
import java.util.List;

/** Opens PreviewSearch's package-level helpers to tests in other packages. */
public final class PreviewSearchTestAccess
{
    public static String details(String kind, int minutes, String quality, String genres)
    {
        return PreviewSearch.details(kind, minutes, quality, genres);
    }

    public static CharSequence highlighted(String title, String typed)
    {
        return PreviewSearch.highlighted(title, typed);
    }

    public static void remember(Context context, String value)
    {
        PreviewSearch.remember(context, value);
    }

    public static List<String> recent(Context context)
    {
        return PreviewSearch.recent(context);
    }

    /** The genres of Search's landing, read as the page reads them, with their counts. */
    public static java.util.Map<String, Integer> genreCounts(Context context)
    {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (SearchLanding.Card genre : SearchLanding.load(context).genres)
        {
            counts.put(genre.name, genre.titles);
        }
        return counts;
    }

    /** Puts a made-up landing in place: {name, titles, artwork} per genre and per person. */
    public static void landing(PreviewSearch search, String[][] genres, String[][] people)
    {
        List<SearchLanding.Card> g = new ArrayList<>();
        for (String[] genre : genres)
        {
            g.add(new SearchLanding.Card(genre[0], Integer.parseInt(genre[1]), genre[2]));
        }
        List<SearchLanding.Card> p = new ArrayList<>();
        for (String[] person : people)
        {
            p.add(new SearchLanding.Card(person[0], Integer.parseInt(person[1]), person[2]));
        }
        org.robolectric.util.ReflectionHelpers.setField(search, "landing", new SearchLanding(g, p));
        search.bindLanding();
    }

    /** Nothing is looked up for what was just typed: on a busy machine its own answer came before the test's. */
    public static void withoutLookingUp(PreviewSearch search)
    {
        android.os.Handler main = org.robolectric.util.ReflectionHelpers.getField(search, "main");
        Runnable pending = org.robolectric.util.ReflectionHelpers.getField(search, "pending");
        main.removeCallbacks(pending);
    }

    /** Whether a search for what was typed is waiting to run. */
    public static boolean lookingUp(PreviewSearch search)
    {
        android.os.Handler main = org.robolectric.util.ReflectionHelpers.getField(search, "main");
        Runnable pending = org.robolectric.util.ReflectionHelpers.getField(search, "pending");
        return pending != null && main.hasCallbacks(pending);
    }

    /** Shows results as a finished search would: films, episodes and shows; a reason makes it a person match. */
    public static void results(PreviewSearch search, String typed, List<Object> media, List<String> reasons)
        throws Exception
    {
        Class<?> type = Class.forName(PreviewSearch.class.getName() + "$Result");
        java.lang.reflect.Constructor<?> forVideo = type.getDeclaredConstructor(Video.class, String.class);
        java.lang.reflect.Constructor<?> forShow = type.getDeclaredConstructor(Tvshow.class, String.class);
        forVideo.setAccessible(true);
        forShow.setAccessible(true);
        List found = new ArrayList<>();
        for (int i = 0; i < media.size(); i++)
        {
            Object item = media.get(i);
            Object result = item instanceof Tvshow ? forShow.newInstance(item, "") : forVideo.newInstance(item, "");
            String reason = reasons == null || i >= reasons.size() ? "" : reasons.get(i);
            org.robolectric.util.ReflectionHelpers.setField(result, "reason", reason);
            org.robolectric.util.ReflectionHelpers.setField(result, "people", !reason.isEmpty());
            found.add(result);
        }
        int newer = search.generation() + 1;
        org.robolectric.util.ReflectionHelpers.setField(search, "generation", newer);
        search.present(found, typed, null, newer);
    }

    /** Adds the streaming group's "Looking on your services" row under its heading. */
    public static void loading(PreviewSearch search, String heading) throws Exception
    {
        Class<?> type = Class.forName(PreviewSearch.class.getName() + "$Result");
        java.lang.reflect.Constructor<?> forStream =
            type.getDeclaredConstructor(SearchStreaming.Title.class, String.class);
        forStream.setAccessible(true);
        Object waiting = forStream.newInstance(null, heading);
        org.robolectric.util.ReflectionHelpers.setField(waiting, "loading", true);
        List items = org.robolectric.util.ReflectionHelpers.getField(search, "items");
        items.add(waiting);
        // R153: the streaming rows have their own list below the library's.
        org.robolectric.util.ReflectionHelpers.callInstanceMethod(search, "streamingChanged");
    }

    /** Titles to stream under their heading, as the services' answer puts them there. */
    public static void streams(PreviewSearch search, String heading, String service, String... names)
    {
        List<SearchStreaming.Title> titles = new ArrayList<>();
        for (String name : names)
        {
            titles.add(new SearchStreaming.Title(900 + titles.size(), name, 2018, "sequel", service, "", ""));
        }
        org.robolectric.util.ReflectionHelpers.callInstanceMethod(
            search, "fetchOnline",
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(int.class, search.generation()),
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(String.class, "related_titles"),
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(
                java.util.function.Supplier.class,
                (java.util.function.Supplier<SearchStreaming.Group>) () -> new SearchStreaming.Group(heading, titles)));
    }

    /** The rows of a list that stand whole, by their place in it; none is drawn in part (#309). */
    public static List<Integer> wholeRows(View list)
    {
        WholeRowList rows = (WholeRowList) list;
        List<Integer> whole = new ArrayList<>();
        for (int i = 0; i < rows.getChildCount(); i++)
        {
            if (rows.whole(rows.getChildAt(i)))
            {
                whole.add(rows.getChildAdapterPosition(rows.getChildAt(i)));
            }
        }
        java.util.Collections.sort(whole);
        return whole;
    }

    public static boolean more(View list, boolean above)
    {
        return ((WholeRowList) list).more(above);
    }

    /** The services answer the search on show, on their own thread: with nothing, or with no answer at all. */
    public static void answered(PreviewSearch search, boolean reached)
    {
        java.util.function.Supplier<SearchStreaming.Group> answer =
            () -> reached ? new SearchStreaming.Group("", new ArrayList<>()) : null;
        org.robolectric.util.ReflectionHelpers.callInstanceMethod(
            search, "fetchOnline",
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(int.class, search.generation()),
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(String.class, "related_titles"),
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(java.util.function.Supplier.class, answer));
    }

    public static void listening(PreviewSearch search, boolean on)
    {
        search.showListening(on);
    }

    public static String[] nothingWords(String typed, boolean streaming)
    {
        return PreviewSearch.nothingWords(typed, streaming);
    }

    public static String heading(String title, boolean nonFiction)
    {
        return SearchStreaming.heading(title, nonFiction);
    }

    private PreviewSearchTestAccess()
    {
    }
}
