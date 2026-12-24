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
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;

/** Marks titles as watched or not, and hides them, in the library's own database. Trakt hears of it when it's on. */
public final class DbUtils
{
    private static final String A_FILE = "_id=?";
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

    public static void markAsRead(Context context, Season season)
    {
        mark(context, A_SEASON, id(season), true, TraktService.FLAG_SYNC_SHOWS);
    }

    public static void markAsNotRead(Context context, Season season)
    {
        mark(context, A_SEASON, id(season), false, TraktService.FLAG_SYNC_SHOWS);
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

    private static void mark(Context context, String where, String[] which, boolean watched, int traktKinds)
    {
        boolean trakt = Trakt.isTraktV2Enabled(context, PreferenceManager.getDefaultSharedPreferences(context));
        ContentValues values = new ContentValues();
        if (watched)
        {
            values.put(VideoColumns.BOOKMARK, PlayerActivity.LAST_POSITION_END);
            if (!trakt)
            {
                // With Trakt on, its service writes this itself once Trakt knows
                values.put(VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_MARKED);
            }
        }
        else
        {
            values.put(VideoColumns.BOOKMARK, PlayerActivity.LAST_POSITION_UNKNOWN);
            values.put(VideoColumns.ARCHOS_TRAKT_SEEN, Trakt.TRAKT_DB_UNMARK);
            values.put(VideoColumns.ARCHOS_LAST_TIME_PLAYED, 0);
        }
        context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values, where, which);
        ViewingHistory.manualChange(context, where, which, watched);
        if (trakt && traktKinds != 0)
        {
            int now = TraktService.FLAG_SYNC_TO_TRAKT_WATCHED | TraktService.FLAG_SYNC_NOW;
            new TraktService.Client(context, null, false).sync(now | traktKinds);
        }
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

    private static String[] id(Season season)
    {
        return new String[] {Long.toString(season.getShowId()), Integer.toString(season.getSeasonNumber())};
    }
}
