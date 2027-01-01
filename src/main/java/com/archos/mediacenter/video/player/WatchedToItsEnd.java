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
 * A film watched to its end (R489). Trakt was told of it as a pause: refused at 100 % and put right by the next sync,
 * but taken as a mere pause when the film was left in its credits. Now the film is watched here at once, and waits in
 * the queue until Trakt has taken it; the pauses Trakt kept go with it. Nothing else tells Trakt of the same viewing.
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
        film.traktResume = 0;
        // No pause is left waiting, which the next sync would heal into a second viewing.
        ContentValues watched = watched();
        watched.put(VideoStore.Video.VideoColumns.ARCHOS_TRAKT_RESUME, 0);
        update(context, film.id, watched);
        boolean waiting = PlaybackWatched.queue(context.getContentResolver(), film, session,
                                                Trakt.playbackAccount(preferences));
        Diagnostics.event("trakt_watched", "waiting", waiting, "video_id", film.id);
        if (waiting)
            TraktService.playbackWatched(context.getApplicationContext());
    }

    /** Watched here, whoever else is told. */
    static void mark(Context context, long film)
    {
        update(context, film, watched());
    }

    private static ContentValues watched()
    {
        ContentValues watched = new ContentValues();
        watched.put(VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_MARKED);
        return watched;
    }

    private static void update(Context context, long film, ContentValues watched)
    {
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, watched,
                                            VideoStore.Video.VideoColumns._ID + " = ?",
                                            new String[] {Long.toString(film)});
    }
}
