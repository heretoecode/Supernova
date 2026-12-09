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

package com.archos.mediacenter.video.browser.loader;

import android.content.Context;

import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.EpisodeTags;

/**
 * Created by vapillon on 10/04/15.
 */
public class NextEpisodeLoader extends VideoLoader {

    private static final String TAG = "NextEpisodeLoader";

    private final long mShowId;
    private final int mSeasonNumber;
    private final int mEpisodeNumber;

    /**
     * Get next episode for a given episode
     * @param context
     * @param episodeTags the current episode
     */
    public NextEpisodeLoader(Context context, EpisodeTags episodeTags) {
        super(context);
        mShowId = episodeTags.getShowId();
        mSeasonNumber = episodeTags.getSeason();
        mEpisodeNumber = episodeTags.getEpisode()+1; // look for the next episode
        init();
    }

    /** R19: the rows of {@code new NextEpisodeLoader(context, tags)} as a plain read. */
    public static PlainQuery plain(EpisodeTags episodeTags) {
        long show = episodeTags.getShowId();
        int season = episodeTags.getSeason();
        int next = episodeTags.getEpisode() + 1;
        String[] args = {
            Long.toString(show),
            Integer.toString(season),
            Integer.toString(next),
            Integer.toString(season + 1),
            Integer.toString(1)
        };
        return new PlainQuery(VideoLoader.mProjection, nextSelection(VideoLoader.visibleSelection(false)), args,
            nextSortOrder());
    }

    private static String nextSortOrder() {
        return VideoStore.Video.VideoColumns.SCRAPER_E_SEASON + ", "
            + VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE + " LIMIT 1";
    }

    @Override
    public String getSortOrder() {
        // Optimized sort order using series_episode index
        return VideoStore.Video.VideoColumns.SCRAPER_E_SEASON + ", " + 
               VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE + " LIMIT 1";
    }

    @Override
    public String getSelection() {
        return nextSelection(super.getSelection());
    }

    private static String nextSelection(String common) {
        StringBuilder sb = new StringBuilder();
        sb.append(common); // get common selection from the parent

        if (sb.length()>0) { sb.append(" AND "); }
        sb.append(VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID + "=?");
        sb.append(" AND ( (");
        sb.append(VideoStore.Video.VideoColumns.SCRAPER_E_SEASON + "=?");
        sb.append(" AND ");
        sb.append(VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE + "=?");
        sb.append(" ) OR ( ");
        sb.append(VideoStore.Video.VideoColumns.SCRAPER_E_SEASON + "=?");
        sb.append(" AND ");
        sb.append(VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE + "=?");
        sb.append(" ) ) ");
        return sb.toString();
    }

    @Override
    public String[] getSelectionArgs() {
        return new String[] {
                Long.toString(mShowId),
                Integer.toString(mSeasonNumber),
                Integer.toString(mEpisodeNumber),
                Integer.toString(mSeasonNumber + 1),
                Integer.toString(1)
        };
    }
}
