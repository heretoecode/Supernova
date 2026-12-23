package com.archos.mediacenter.video.people;

import android.content.Context;
import android.database.Cursor;

import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Files about to be given another match (R349). Whose their title is, its tags and what its folders gave it are kept
 * under its match, so they go with it to the new one. A title the library already has keeps its own, and so does the
 * old one while another file still has it. Every change of a match goes through here, on the worker that saves it.
 */
public final class Rematch
{
    private final Context context;
    private final Set<Long> files;
    private final String before;

    /** The files of one title: a film's, or episodes of one show. */
    public Rematch(Context context, Collection<Long> files)
    {
        this.context = context.getApplicationContext();
        this.files = Set.copyOf(files);
        before = title();
    }

    /** One file's match, saved as given; answers whether it could be. */
    public static boolean save(Context context, long file, BooleanSupplier match)
    {
        Rematch title = new Rematch(context, List.of(file));
        if (!match.getAsBoolean())
        {
            return false;
        }
        title.saved();
        return true;
    }

    /** The new match is in the library. */
    public void saved()
    {
        String after = title();
        People people = People.of(context);
        if (before == null || after == null || after.equals(before) || !people.knows(before) || elsewhere(after))
        {
            return;
        }
        people.renamed(before, after, elsewhere(before));
    }

    private String title()
    {
        VideoDbInfo info = files.isEmpty() ? null
            : VideoDbInfo.fromId(context.getContentResolver(), files.iterator().next());
        return info == null ? null : Titles.of(info);
    }

    /** True when the library has another file of this title. */
    private boolean elsewhere(String title)
    {
        if (title.startsWith(Titles.FILM))
        {
            return another(title, VideoColumns.SCRAPER_M_ONLINE_ID + "=" + title.substring(Titles.FILM.length()));
        }
        if (title.startsWith(Titles.SHOW))
        {
            return another(title, VideoColumns.SCRAPER_S_ONLINE_ID + "=" + title.substring(Titles.SHOW.length()));
        }
        // A file without a match is its own title; a show without a number is known by its name.
        return Titles.show(title) && another(title, VideoColumns.SCRAPER_S_NAME + " IS NOT NULL AND ("
            + VideoColumns.SCRAPER_S_ONLINE_ID + " IS NULL OR " + VideoColumns.SCRAPER_S_ONLINE_ID + "<=0)");
    }

    private boolean another(String title, String where)
    {
        String[] columns = {VideoColumns._ID, VideoColumns.SCRAPER_S_NAME};
        boolean byName = !title.startsWith(Titles.FILM) && !title.startsWith(Titles.SHOW);
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                                                               where, null, null))
        {
            while (found != null && found.moveToNext())
            {
                if (!files.contains(found.getLong(0)) && (!byName || title.equals(Titles.show(0, found.getString(1)))))
                {
                    return true;
                }
            }
        }
        return false;
    }
}
