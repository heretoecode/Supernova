package com.archos.mediacenter.video.leanback;

import android.content.Context;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.utils.DbUtils;

/**
 * What a title's long-press menu does (page sheet LIBRARY.md) besides {@link Removal} and {@link Deletion}: mark a film
 * or a whole show as watched, and open Fix match for a show.
 */
public final class LibraryActions
{
    private LibraryActions()
    {
    }

    /** Marks a film, an episode or a whole show as watched or not: at once, and written in the background. */
    public static void markWatched(Context context, Object media, boolean watched)
    {
        if (media instanceof Video && watched)
        {
            DbUtils.markAsRead(context, (Video) media);
        }
        else if (media instanceof Video)
        {
            DbUtils.markAsNotRead(context, (Video) media);
        }
        else if (media instanceof Tvshow && watched)
        {
            DbUtils.markAsRead(context, (Tvshow) media);
        }
        else if (media instanceof Tvshow)
        {
            DbUtils.markAsNotRead(context, (Tvshow) media);
        }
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
