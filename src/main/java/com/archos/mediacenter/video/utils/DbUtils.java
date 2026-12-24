// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.utils;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.MarkedForTrakt;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;
import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * Marks titles as watched or not, and hides them, in the library's own database. Marking is written in the background
 * ({@link ViewingHistory#manualChange}); Trakt hears of it when it's on.
 */
public final class DbUtils
{
    private static final String A_FILE = "_id=?";
    private static final String A_SHOW = "_id IN (SELECT video_id FROM episode WHERE show_episode=?)";
    private static final String A_SEASON =
        "_id IN (SELECT video_id FROM episode WHERE show_episode=? AND season_episode=?)";

    private DbUtils()
    {
    }

    public static void markAsRead(Context context, Video video)
    {
        if (video.isIndexed())
        {
            PreviewSeriesJourney.explicitlyWatched(context, video);
            mark(context, A_FILE, id(video), true, traktKind(video));
        }
    }

    public static void markAsNotRead(Context context, Video video)
    {
        if (video.isIndexed())
        {
            mark(context, A_FILE, id(video), false, traktKind(video));
        }
    }

    /** Episodes of one show, in their order; the show goes on after the last of them. */
    public static void markAsRead(Context context, List<Episode> episodes)
    {
        if (episodes.isEmpty())
        {
            return;
        }
        PreviewSeriesJourney.explicitlyWatched(context, episodes.get(episodes.size() - 1));
        String ids = episodes.stream().map(episode -> Long.toString(episode.getId())).collect(Collectors.joining(","));
        mark(context, "_id IN (" + ids + ")", null, true, TraktService.FLAG_SYNC_SHOWS);
    }

    public static void markAsRead(Context context, Tvshow show)
    {
        mark(context, A_SHOW, id(show), true, TraktService.FLAG_SYNC_SHOWS);
    }

    public static void markAsNotRead(Context context, Tvshow show)
    {
        mark(context, A_SHOW, id(show), false, TraktService.FLAG_SYNC_SHOWS);
    }

    /** Whether it could be written; waiting for the answer is for workers only. */
    public static Future<Boolean> markAsRead(Context context, Season season)
    {
        return mark(context, A_SEASON, id(season), true, TraktService.FLAG_SYNC_SHOWS);
    }

    /** Whether it could be written; waiting for the answer is for workers only. */
    public static Future<Boolean> markAsNotRead(Context context, Season season)
    {
        return mark(context, A_SEASON, id(season), false, TraktService.FLAG_SYNC_SHOWS);
    }

    /** Everything in the library. */
    public static void markAsNotRead(Context context)
    {
        mark(context, null, null, false, TraktService.FLAG_SYNC_SHOWS | TraktService.FLAG_SYNC_MOVIES);
    }

    public static void markAsHiddenByUser(Context context, Video video)
    {
        ContentValues hidden = new ContentValues();
        hidden.put(VideoColumns.ARCHOS_HIDDEN_BY_USER, 1);
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, hidden, A_FILE, id(video));
    }

    /** Signed in and "Scrobble while watching" turned on: signing in alone tells Trakt nothing, nor does Private mode. */
    public static boolean tellsTrakt(Context context)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return !PrivateMode.isActive() && Trakt.isTraktV2Enabled(context, prefs)
            && Trakt.isLiveScrobblingEnabled(prefs);
    }

    private static Future<Boolean> mark(Context context, String where, String[] which, boolean watched, int traktKinds)
    {
        Context app = context.getApplicationContext();
        boolean trakt = tellsTrakt(app);
        ContentValues values = new ContentValues();
        if (watched)
        {
            values.put(VideoColumns.BOOKMARK, PlayerActivity.LAST_POSITION_END);
            values.put(VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_MARKED);
        }
        else
        {
            values.put(VideoColumns.BOOKMARK, PlayerActivity.LAST_POSITION_UNKNOWN);
            values.put(VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_UNMARK);
            values.put(VideoColumns.ARCHOS_LAST_TIME_PLAYED, 0);
        }
        return ViewingHistory.manualChange(app, values, where, which, watched, () -> {
            if (trakt && watched)
            {
                tellTrakt(app, where, which);
            }
            else if (trakt && traktKinds != 0)
            {
                int now = TraktService.FLAG_SYNC_TO_TRAKT_WATCHED | TraktService.FLAG_SYNC_NOW;
                new TraktService.Client(app, null, false).sync(now | traktKinds);
            }
        });
    }

    /** They count as watched here already; Trakt is told once it answers. */
    static void tellTrakt(Context app, String where, String[] which)
    {
        String account = Trakt.playbackAccount(PreferenceManager.getDefaultSharedPreferences(app));
        MarkedForTrakt.queue(app.getContentResolver(), where, which, account);
        TraktService.playbackWatched(app);
    }

    /** A video that is neither a film nor an episode is nothing Trakt knows. */
    private static int traktKind(Video video)
    {
        if (video instanceof Episode)
        {
            return TraktService.FLAG_SYNC_SHOWS;
        }
        return video instanceof Movie ? TraktService.FLAG_SYNC_MOVIES : 0;
    }

    private static String[] id(Video video)
    {
        return new String[] {Long.toString(video.getId())};
    }

    private static String[] id(Tvshow show)
    {
        return new String[] {Long.toString(show.getTvshowId())};
    }

    private static String[] id(Season season)
    {
        return new String[] {Long.toString(season.getShowId()), Integer.toString(season.getSeasonNumber())};
    }
}
