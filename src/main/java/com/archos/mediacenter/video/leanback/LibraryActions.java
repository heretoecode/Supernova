package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.database.Cursor;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediaprovider.video.VideoStore;
import java.util.TreeSet;

/**
 * What a title's long-press menu does (page sheet LIBRARY.md) besides {@link Removal} and {@link Deletion}: mark a film
 * or a whole show as watched, and open Fix match for a show.
 */
public final class LibraryActions
{
    private static final String SHOW_VIDEOS =
        "_id IN (SELECT video_id FROM episode e JOIN show s ON e.show_episode=s._id WHERE s._id=?)";

    private LibraryActions()
    {
    }

    /** Marks a film, or every episode of a show season by season (so Trakt hears of it), as watched or not. */
    public static void markWatched(Context context, Object media, boolean watched)
    {
        if (media instanceof Video)
        {
            if (watched)
            {
                DbUtils.markAsRead(context, (Video) media);
            }
            else
            {
                DbUtils.markAsNotRead(context, (Video) media);
            }
            return;
        }
        if (!(media instanceof Tvshow))
        {
            return;
        }
        Tvshow show = (Tvshow) media;
        for (int number : seasons(context, show.getTvshowId()))
        {
            Season season = new Season(show.getTvshowId(), show.getName(), show.getPosterUri(), number, 0, 0);
            if (watched)
            {
                DbUtils.markAsRead(context, season);
            }
            else
            {
                DbUtils.markAsNotRead(context, season);
            }
        }
    }

    private static TreeSet<Integer> seasons(Context context, long show)
    {
        TreeSet<Integer> numbers = new TreeSet<>();
        String[] projection = {VideoStore.Video.VideoColumns.SCRAPER_E_SEASON};
        try (Cursor cursor = context.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, projection, SHOW_VIDEOS,
                 new String[] {Long.toString(show)}, null))
        {
            while (cursor != null && cursor.moveToNext())
            {
                numbers.add(cursor.getInt(0));
            }
        }
        catch (RuntimeException unavailable)
        {
            return numbers;
        }
        return numbers;
    }

    /**
     * R108 (owner, 12 Dec): from a library page, Details or Search a show matches as a whole show (every episode in
     * one go), not as its first episode. A single episode is matched from Files or on that episode's own menu.
     */
    public static void openShowMatch(Context context, Tvshow show)
    {
        Class<?> page = com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity.class;
        android.content.Intent intent = new android.content.Intent(context, page);
        intent.putExtra(ShowMatch.NAME, show.getName());
        intent.putExtra(ShowMatch.ID, show.getTvshowId());
        android.net.Uri poster = show.getPosterUri();
        if (poster != null)
        {
            intent.putExtra(ShowMatch.POSTER, poster.toString());
        }
        context.startActivity(intent);
    }

    /** The whole-show Fix match page's extras (FixMatchActivity's names). */
    static final class ShowMatch
    {
        static final String NAME = com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity
            .EXTRA_TVSHOW_NAME;
        static final String ID = com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity
            .EXTRA_TVSHOW_ID;
        static final String POSTER = com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity
            .EXTRA_TVSHOW_POSTER;

        private ShowMatch()
        {
        }
    }
}
