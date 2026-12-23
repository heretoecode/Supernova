package com.archos.mediacenter.video.people;

import android.content.Context;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tags shown as a row on Home, always or in their season (USERS_TAGS.md › Edit a tag, On Home). A tag with nothing
 * here for this user has no row; the newest title comes first, films and shows together.
 */
public final class TagRows
{
    /** As many as Recently Added shows. */
    private static final int MOST = 50;

    private TagRows()
    {
    }

    /** Today as a tag keeps its season: month × 100 + day. */
    public static int today()
    {
        Calendar now = Calendar.getInstance();
        return (now.get(Calendar.MONTH) + 1) * 100 + now.get(Calendar.DAY_OF_MONTH);
    }

    /** The rows for this day, in the tags' own order. {@code library} is what the present user sees. */
    public static Map<Tag, List<Entry>> of(Context context, Snapshot library, int day)
    {
        People people = People.of(context);
        Map<Tag, List<Entry>> rows = new LinkedHashMap<>();
        for (Tag tag : people.tags())
        {
            if (tag.onHome(day))
            {
                rows.put(tag, new ArrayList<>());
            }
        }
        if (rows.isEmpty())
        {
            return rows;
        }
        // One look at each title, however many tags have a row
        Map<Entry, Set<Long>> tagged = new LinkedHashMap<>();
        for (List<Entry> titles : List.of(library.movies, library.shows))
        {
            for (Entry entry : titles)
            {
                String title = Titles.of(entry);
                Set<Long> tags = title == null ? Collections.emptySet() : people.tagsOf(title);
                if (!tags.isEmpty())
                {
                    tagged.put(entry, tags);
                }
            }
        }
        List<Entry> newest = new ArrayList<>(tagged.keySet());
        newest.sort(Comparator.comparingLong((Entry entry) -> entry.added).reversed());
        for (Entry entry : newest)
        {
            for (Map.Entry<Tag, List<Entry>> row : rows.entrySet())
            {
                if (row.getValue().size() < MOST && tagged.get(entry).contains(row.getKey().id))
                {
                    row.getValue().add(entry);
                }
            }
        }
        rows.values().removeIf(List::isEmpty);
        return rows;
    }
}
