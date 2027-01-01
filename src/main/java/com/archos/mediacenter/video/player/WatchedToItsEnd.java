package com.archos.mediacenter.video.player;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.utils.videodb.PlaybackWatched;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediaprovider.video.VideoStore;

/**
 * A film watched to its end (R489). Trakt was told of it as a pause at 100 %, which it refuses, so it never heard. Now
 * the film is watched here at once, and waits in the queue until Trakt has taken it; the pauses Trakt kept go with it.
 */
final class WatchedToItsEnd
{
    private WatchedToItsEnd()
    {
    }

    /** The session is the viewing's own, so a viewing is told once. */
    static void tellTrakt(Context context, SharedPreferences preferences, VideoDbInfo film, String session)
    {
        film.traktSeen = Trakt.TRAKT_DB_MARKED;
        mark(context, film.id);
        boolean waiting = PlaybackWatched.queue(context.getContentResolver(), film, session,
                                                Trakt.playbackAccount(preferences));
        Diagnostics.event("trakt_watched", "waiting", waiting, "video_id", film.id);
        if (waiting)
            TraktService.playbackWatched(context.getApplicationContext());
    }

    /** Watched here, whoever else is told. */
    static void mark(Context context, long film)
    {
        ContentValues watched = new ContentValues(1);
        watched.put(VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_MARKED);
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, watched,
                                            VideoStore.Video.VideoColumns._ID + " = ?",
                                            new String[] {Long.toString(film)});
    }
}
