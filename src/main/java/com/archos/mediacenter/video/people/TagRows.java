package com.archos.mediacenter.video.people;

import android.content.Context;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        Map<Tag, List<Entry>> rows = new LinkedHashMap<>();
        People people = People.of(context);
        List<Entry> all = new ArrayList<>();
        for (Tag tag : people.tags())
        {
            if (!tag.onHome(day))
            {
                continue;
            }
            if (all.isEmpty())
            {
                all.addAll(library.movies);
                all.addAll(library.shows);
                all.sort(Comparator.comparingLong((Entry entry) -> entry.added).reversed());
            }
            List<Entry> tagged = new ArrayList<>();
            for (Entry entry : all)
            {
                String title = tagged.size() < MOST ? Titles.of(entry) : null;
                if (title != null && people.tagsOf(title).contains(tag.id))
                {
                    tagged.add(entry);
                }
            }
            if (!tagged.isEmpty())
            {
                rows.put(tag, tagged);
            }
        }
        return rows;
    }
}
